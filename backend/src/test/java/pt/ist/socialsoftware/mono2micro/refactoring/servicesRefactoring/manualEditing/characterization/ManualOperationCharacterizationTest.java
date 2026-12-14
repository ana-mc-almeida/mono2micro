package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.characterization;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.FunctionalityRedesign;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.LocalTransaction;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.SciPyOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.SnapshotOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ClusterRepresentationFixture;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ClusterRepresentationSnapshot;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.softwareSystem.domain.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.utils.Constants;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static pt.ist.socialsoftware.mono2micro.representation.domain.Representation.ACCESSES_TYPE;

/**
 * What each manual operation does to a cluster representation, and what undo and redo give back, pinned as the architect sees it: the resulting
 * clusters, the functionalities and their redesigns, and where the editing chain stands.
 *
 * <p>Characterization for tickets 05, 11 and 12, which replaced everything behind these calls. The tests go through {@link ManualEditing}, which
 * issues requests the way the controller does, so nothing here names an operation class. The per-operation {@code *PartitionsHandlerTest}
 * classes pin the cluster arithmetic in more detail, coupling dependencies included; this class pins one worked example per operation end to end.
 *
 * <p>Since ticket 12 every edit goes through the editing chain (D-010, D-016): it produces a new cluster representation and leaves its input
 * unchanged, undo makes the input current again, and redo the output. Assertions read the chain's current position, which is what the architect
 * sees. The cluster and position assertions are ticket 03's, unchanged.
 *
 * <p>Every test starts from the same cluster representation, the chain's root, with the real {@code AccessesInformation} attached (its hooks run
 * offline through {@link StubContextManager} and {@link InMemoryFunctionalityService}):
 *
 * <pre>
 * C1 = {1, 2} C2 = {3, 4} C3 = {5}
 *
 * F12 touches 1 (C1) and 3 (C2)
 * F1 touches 2 (C1)
 * F3 touches 5 (C3)
 * F23 touches 4 (C2) and 5 (C3)
 * </pre>
 *
 * <p>Each functionality has one redesign, the default one, with a local transaction per cluster it touches.
 *
 * <p><b>The functionality rule.</b> Rename edits functionalities: the renamed cluster's key in {@code entitiesPerCluster} and every local
 * transaction in that cluster, in every redesign, on the output's copies. Every other operation keeps a functionality untouched if it touches none
 * of the entities the operation reports as affected, and otherwise drops it, deleting its redesigns. An outdated cluster representation
 * recomputes its missing functionalities from the traces when {@code MetricsRecordService.upToDateMetricsOf} next runs on it, which is not
 * reached offline; its metrics record's "outdated" is what promises it here.
 *
 * <p><b>Undo restores what the edit dropped</b> (D-023). Before ticket 12, undo replayed the inverse operation on the one cluster representation,
 * which dropped functionalities again rather than restoring them; tests named "today, …" pinned that defect, and a {@code @Disabled} twin of each
 * asserted the fix. Ticket 12 enabled the twins ({@code undoRestoresDroppedFunctionalities} and {@code redoRestoresWhatTheSplitKept}) and deleted the
 * "today" tests. See {@code ../implementation/docs/gap-analysis.md}, Gap 7.
 *
 * <p>Ticket 11's tests of the chain itself are here too: the input is unchanged, the output's functionalities and redesigns are deep copies with
 * new ids, undo and redo delete nothing, a new edit deletes the undone branch, and a refused edit leaves nothing behind. So are ticket 12's: the
 * Snapshot button's copy, and deleting a chain. And ticket 13's: each position's metrics record, which an edit copies from its input's (D-041).
 */
@DisplayName("Manual operations, as the architect sees them")
class ManualOperationCharacterizationTest {

	private static final String ROOT_NAME = "Root";

	private static final String ORIGINAL_CLUSTERS = "{C1=[1, 2], C2=[3, 4], C3=[5]}";
	/** Which entities of other clusters each cluster reaches, as F12 and F23 imply. */
	private static final String ORIGINAL_DEPENDENCIES = "{C1={C2=[3]}, C2={C3=[5]}, C3={}}";
	private static final String METRIC = "Cohesion";
	private static final String FUNCTIONALITY_METRIC = "Complexity";
	private static final double SILHOUETTE_SCORE = 0.25;

	private static final String F12 = "F12 {C1=[1], C2=[3]} [1: C1, 2: C2]";
	private static final String F1 = "F1 {C1=[2]} [1: C1]";
	private static final String F3 = "F3 {C3=[5]} [1: C3]";
	private static final String F23 = "F23 {C2=[4], C3=[5]} [1: C2, 2: C3]";

	private InMemoryFunctionalityService functionalityService;
	private Similarity similarity;
	private PartitionsClusterRepresentation root;
	/** The root's metrics record, as an algorithm run saved it: with a Silhouette Score, each cluster's metrics and each functionality's. */
	private MetricsRecord rootMetrics;
	/** The root's functionality ids, taken before any edit. */
	private Set<String> rootFunctionalityIds;
	private ManualEditing editing;

	@BeforeEach
	void setUp() throws IOException {
		functionalityService = new InMemoryFunctionalityService();
		StubContextManager.install(functionalityService, mock(GridFsService.class));

		similarity = mock(Similarity.class);
		when(similarity.getSoftwareSystem()).thenReturn(new SoftwareSystem("System"));
		when(similarity.informationBlocks()).thenAnswer(invocation -> new ArrayList<>(Collections.singletonList(new AccessesInformation())));

		AccessesInformation accessesInformation = new AccessesInformation();
		addFunctionality(accessesInformation, "F12", "C1", 1, "C2", 3);
		addFunctionality(accessesInformation, "F1", "C1", 2);
		addFunctionality(accessesInformation, "F3", "C3", 5);
		addFunctionality(accessesInformation, "F23", "C2", 4, "C3", 5);

		root = ClusterRepresentationFixture.with()
				.cluster("C1", 1, 2)
				.cluster("C2", 3, 4)
				.cluster("C3", 5)
				.dependency("C1", "C2", 3)
				.dependency("C2", "C3", 5)
				.similarity(similarity)
				.representationInformation(accessesInformation)
				.build();
		root.setName(ROOT_NAME);
		accessesInformation.setClusterRepresentationId(root.getId());
		rootMetrics = new MetricsRecord(root, Collections.singletonMap(SciPyOperation.SILHOUETTE_SCORE, SILHOUETTE_SCORE));
		rootMetrics.addMetric(METRIC, 0.5);
		rootMetrics.addClusterMetric("C1", METRIC, 0.7);
		rootMetrics.addClusterMetric("C2", METRIC, 0.6);
		rootMetrics.addClusterMetric("C3", METRIC, 0.9);
		for (String functionality : Arrays.asList("F12", "F1", "F3", "F23"))
			rootMetrics.addFunctionalityMetric(functionality, FUNCTIONALITY_METRIC, (double) functionality.length());
		rootFunctionalityIds = functionalityIds(root);
		editing = new ManualEditing(root, rootMetrics);
	}

	@AfterEach
	void tearDown() {
		StubContextManager.uninstall();
	}

	@Test
	@DisplayName("the starting point")
	void startingPoint() {
		assertThat(editing.current()).isSameAs(root);
		assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
		assertOriginalFunctionalities();
		assertPosition(0, 0);
	}

	@Nested
	@DisplayName("merge C1 and C2 into M")
	class Merge {

		private static final String MERGED = "{C3=[5], M=[1, 2, 3, 4]}";

		@BeforeEach
		void merge() {
			editing.merge("C1", "C2", "M");
		}

		@Test
		@DisplayName("one cluster holds both clusters' entities")
		void resultingClusters() {
			assertThat(clusters()).isEqualTo(MERGED);
		}

		@Test
		@DisplayName("drops every functionality touching the merged cluster, and its redesigns")
		void resultingFunctionalities() {
			assertThat(functionalities()).containsExactly(F3);
			assertThat(outdated()).isTrue();
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("leaves its input unchanged")
		void inputUnchanged() {
			assertRootUnchanged();
		}

		@Test
		@DisplayName("is one step of history")
		void historyPosition() {
			assertPosition(1, 1);
		}

		@Test
		@DisplayName("undo makes the input current again, so the clusters are restored")
		void undo() {
			editing.undo();

			assertThat(editing.current()).isSameAs(root);
			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			assertPosition(0, 1);
		}

		@Test
		@DisplayName("undo restores the dropped functionalities and their redesigns")
		void undoRestoresDroppedFunctionalities() {
			editing.undo();

			assertOriginalFunctionalities();
		}

		@Test
		@DisplayName("redo makes the output current again")
		void redo() {
			ClusterRepresentation output = editing.current();

			editing.undo().redo();

			assertThat(editing.current()).isSameAs(output);
			assertThat(clusters()).isEqualTo(MERGED);
			assertThat(functionalities()).containsExactly(F3);
			assertPosition(1, 1);
		}
	}

	@Nested
	@DisplayName("split entity 2 off C1 into N")
	class Split {

		private static final String SPLIT = "{C1=[1], C2=[3, 4], C3=[5], N=[2]}";

		@BeforeEach
		void split() {
			editing.split("C1", "N", "2");
		}

		@Test
		@DisplayName("the new cluster holds the entities split off")
		void resultingClusters() {
			assertThat(clusters()).isEqualTo(SPLIT);
		}

		@Test
		@DisplayName("drops every functionality touching the new cluster, and its redesigns")
		void resultingFunctionalities() {
			assertThat(functionalities()).containsExactly(F12, F23, F3);
			assertThat(outdated()).isTrue();
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("leaves its input unchanged")
		void inputUnchanged() {
			assertRootUnchanged();
		}

		@Test
		@DisplayName("is one step of history")
		void historyPosition() {
			assertPosition(1, 1);
		}

		@Test
		@DisplayName("undo restores the clusters")
		void undo() {
			editing.undo();

			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			assertPosition(0, 1);
		}

		@Test
		@DisplayName("undo restores the dropped functionalities and their redesigns")
		void undoRestoresDroppedFunctionalities() {
			editing.undo();

			assertOriginalFunctionalities();
		}

		@Test
		@DisplayName("redo splits again")
		void redo() {
			editing.undo().redo();

			assertThat(clusters()).isEqualTo(SPLIT);
			assertPosition(1, 1);
		}

		@Test
		@DisplayName("redo restores what the split kept")
		void redoRestoresWhatTheSplitKept() {
			editing.undo().redo();

			assertThat(functionalities()).containsExactly(F12, F23, F3);
		}
	}

	@Nested
	@DisplayName("transfer entity 4 from C2 to C3")
	class Transfer {

		private static final String TRANSFERRED = "{C1=[1, 2], C2=[3], C3=[4, 5]}";

		@BeforeEach
		void transfer() {
			editing.transfer("C2", "C3", "4");
		}

		@Test
		@DisplayName("the entity moves to the target cluster")
		void resultingClusters() {
			assertThat(clusters()).isEqualTo(TRANSFERRED);
		}

		@Test
		@DisplayName("drops every functionality touching a transferred entity, and its redesigns")
		void resultingFunctionalities() {
			assertThat(functionalities()).containsExactly(F1, F12, F3);
			assertThat(outdated()).isTrue();
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("leaves its input unchanged")
		void inputUnchanged() {
			assertRootUnchanged();
		}

		@Test
		@DisplayName("is one step of history")
		void historyPosition() {
			assertPosition(1, 1);
		}

		@Test
		@DisplayName("undo restores the clusters")
		void undo() {
			editing.undo();

			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			assertPosition(0, 1);
		}

		@Test
		@DisplayName("undo restores the dropped functionalities and their redesigns")
		void undoRestoresDroppedFunctionalities() {
			editing.undo();

			assertOriginalFunctionalities();
		}

		@Test
		@DisplayName("redo transfers again")
		void redo() {
			editing.undo().redo();

			assertThat(clusters()).isEqualTo(TRANSFERRED);
			assertThat(functionalities()).containsExactly(F1, F12, F3);
			assertPosition(1, 1);
		}
	}

	@Nested
	@DisplayName("rename C2 to R")
	class Rename {

		static final String RENAMED = "{C1=[1, 2], C3=[5], R=[3, 4]}";

		private static final String F12_RENAMED = "F12 {C1=[1], R=[3]} [1: C1, 2: R]";
		private static final String F23_RENAMED = "F23 {C3=[5], R=[4]} [1: R, 2: C3]";

		@BeforeEach
		void rename() {
			editing.rename("C2", "R");
		}

		@Test
		@DisplayName("the cluster keeps its entities under the new name")
		void resultingClusters() {
			assertThat(clusters()).isEqualTo(RENAMED);
		}

		@Test
		@DisplayName("keeps every functionality, renaming the cluster in them and in their redesigns")
		void resultingFunctionalities() {
			assertThat(functionalities()).containsExactly(F1, F12_RENAMED, F23_RENAMED, F3);
			assertThat(outdated()).isFalse();
			assertEveryRedesignIsOwned();
		}

		/** Rename edits functionalities and redesigns in place: on the output's copies, never on the input's. */
		@Test
		@DisplayName("leaves its input unchanged, functionalities and redesigns included")
		void inputUnchanged() {
			assertRootUnchanged();
		}

		@Test
		@DisplayName("is one step of history")
		void historyPosition() {
			assertPosition(1, 1);
		}

		@Test
		@DisplayName("undo restores the clusters and the functionalities")
		void undo() {
			editing.undo();

			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			assertThat(functionalities()).containsExactly(F1, F12, F23, F3);
			assertThat(outdated()).isFalse();
			assertPosition(0, 1);
		}

		@Test
		@DisplayName("redo renames again")
		void redo() {
			editing.undo().redo();

			assertThat(clusters()).isEqualTo(RENAMED);
			assertThat(functionalities()).containsExactly(F1, F12_RENAMED, F23_RENAMED, F3);
			assertPosition(1, 1);
		}
	}

	/** Taking every entity of C2 empties it, and an emptied source cluster is removed. */
	@Nested
	@DisplayName("form F from entity 2 of C1 and entities 3 and 4 of C2")
	class FormCluster {

		private static final String FORMED = "{C1=[1], C3=[5], F=[2, 3, 4]}";

		@BeforeEach
		void formCluster() {
			Map<String, List<Short>> entities = new TreeMap<>();
			entities.put("C1", Arrays.asList((short) 2));
			entities.put("C2", Arrays.asList((short) 3, (short) 4));
			editing.formCluster("F", entities);
		}

		@Test
		@DisplayName("the new cluster holds the entities, and the emptied source is gone")
		void resultingClusters() {
			assertThat(clusters()).isEqualTo(FORMED);
		}

		@Test
		@DisplayName("drops every functionality touching a moved entity, and its redesigns")
		void resultingFunctionalities() {
			assertThat(functionalities()).containsExactly(F3);
			assertThat(outdated()).isTrue();
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("leaves its input unchanged")
		void inputUnchanged() {
			assertRootUnchanged();
		}

		@Test
		@DisplayName("is one step of history")
		void historyPosition() {
			assertPosition(1, 1);
		}

		@Test
		@DisplayName("undo restores the clusters, the removed one included")
		void undo() {
			editing.undo();

			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			assertPosition(0, 1);
		}

		@Test
		@DisplayName("undo restores the dropped functionalities and their redesigns")
		void undoRestoresDroppedFunctionalities() {
			editing.undo();

			assertOriginalFunctionalities();
		}

		@Test
		@DisplayName("redo forms the cluster again")
		void redo() {
			editing.undo().redo();

			assertThat(clusters()).isEqualTo(FORMED);
			assertThat(functionalities()).containsExactly(F3);
			assertPosition(1, 1);
		}
	}

	@Nested
	@DisplayName("the output")
	class Output {

		@Test
		@DisplayName("is a new representation with its input's name and Similarity")
		void newRepresentation() {
			editing.rename("C2", "R");

			ClusterRepresentation output = editing.current();
			assertThat(output.getId()).isNotEqualTo(root.getId());
			assertThat(output.getName()).isEqualTo(ROOT_NAME);
			assertThat(output.getSimilarity()).isSameAs(similarity);
			assertThat(editing.representations()).containsExactlyInAnyOrder(root, output);
		}

		@Test
		@DisplayName("has its own clusters, even those the edit did not touch")
		void ownClusters() {
			editing.rename("C2", "R");

			ClusterRepresentation output = editing.current();
			assertThat(output.getCluster("C1")).isNotSameAs(root.getCluster("C1"));
			assertThat(output.getCluster("C1").getElements()).isNotSameAs(root.getCluster("C1").getElements());
		}

		@Test
		@DisplayName("has its own information block, with copies of the functionalities and redesigns, under new ids")
		void deepCopies() {
			editing.rename("C2", "R");

			ClusterRepresentation output = editing.current();
			AccessesInformation copied = accessesOf(output);
			assertThat(copied).isNotSameAs(accessesOf(root));
			assertThat(copied.getClusterRepresentationId()).isEqualTo(output.getId());
			assertThat(functionalityIds(output)).hasSize(4).doesNotContainAnyElementsOf(rootFunctionalityIds);
			assertThat(redesignFiles(output)).hasSize(4).doesNotContainAnyElementsOf(redesignFiles(root));
		}

		/** The graph layout is view state: the view draws an edit's output afresh, and undo shows the input's saved layout again. */
		@Test
		@DisplayName("starts with no graph layout, and the input keeps its own")
		void noGraphLayout() {
			root.setGraphLayout("{\"nodes\": []}");

			editing.rename("C2", "R");

			assertThat(editing.current().getGraphLayout()).isNull();
			assertThat(root.getGraphLayout()).isEqualTo("{\"nodes\": []}");
		}

		@Test
		@DisplayName("is linked on the operation, with its input")
		void linkedOnTheOperation() {
			editing.merge("C1", "C2", "M");

			assertThat(editing.operations()).hasSize(1);
			ManualOperation operation = (ManualOperation) editing.operations().iterator().next();
			assertThat(operation.getInput()).isSameAs(root);
			assertThat(operation.getOutput()).isSameAs(editing.current());
			assertThat(operation.isUndone()).isFalse();
		}
	}

	@Nested
	@DisplayName("history")
	class EditHistory {

		private static final String AFTER_SPLIT = Split.SPLIT;
		private static final String AFTER_SPLIT_AND_RENAME = "{C1=[1], C2=[3, 4], N=[2], R=[5]}";
		private static final String AFTER_RENAME = "{C1=[1, 2], C2=[3, 4], R=[5]}";

		@Test
		@DisplayName("undo and redo walk several edits in order")
		void walksSeveralEdits() {
			editing.split("C1", "N", "2").rename("C3", "R");
			assertThat(clusters()).isEqualTo(AFTER_SPLIT_AND_RENAME);
			assertPosition(2, 2);

			editing.undo();
			assertThat(clusters()).isEqualTo(AFTER_SPLIT);
			assertPosition(1, 2);

			editing.undo();
			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			assertPosition(0, 2);

			editing.redo().redo();
			assertThat(clusters()).isEqualTo(AFTER_SPLIT_AND_RENAME);
			assertPosition(2, 2);
		}

		@Test
		@DisplayName("undo and redo delete nothing")
		void undoDeletesNothing() {
			editing.split("C1", "N", "2").rename("C3", "R").undo().undo();

			assertThat(editing.representations()).hasSize(3);
			assertThat(editing.operations()).hasSize(2).allMatch(operation -> ((ManualOperation) operation).isUndone());
		}

		@Test
		@DisplayName("a new edit after undo discards the undone edits")
		void newEditDiscardsUndoneBranch() {
			editing.split("C1", "N", "2").transfer("C2", "C3", "4");
			ClusterRepresentation transferred = editing.current();
			editing.undo();
			assertPosition(1, 2);

			editing.rename("C3", "R");

			assertThat(clusters()).isEqualTo(AFTER_SPLIT_AND_RENAME);
			assertPosition(2, 2);

			// Walking back and forward again never reaches the transfer.
			editing.undo().undo();
			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			editing.redo().redo();
			assertThat(clusters()).isEqualTo(AFTER_SPLIT_AND_RENAME);
			assertPosition(2, 2);

			// The transfer's output is deleted, its functionalities and redesigns with it.
			assertThat(editing.representations()).hasSize(3).doesNotContain(transferred);
			assertThat(editing.operations()).hasSize(2);
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("a new edit after undoing everything starts the history again, deleting the undone edits recursively")
		void newEditAfterUndoingEverything() {
			editing.split("C1", "N", "2").transfer("C2", "C3", "4").undo().undo();
			assertPosition(0, 2);

			editing.rename("C3", "R");

			assertThat(clusters()).isEqualTo(AFTER_RENAME);
			assertPosition(1, 1);
			assertThat(editing.representations()).containsExactlyInAnyOrder(root, editing.current());
			assertThat(editing.operations()).hasSize(1);
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("undo with nothing applied fails and changes nothing")
		void undoAtStartFails() {
			assertThatThrownBy(editing::undo).hasMessage("No more operations to undo");

			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			assertPosition(0, 0);
		}

		@Test
		@DisplayName("redo with nothing undone fails and changes nothing")
		void redoAtEndFails() {
			editing.rename("C3", "R");

			assertThatThrownBy(editing::redo).hasMessage("No more operations to redo");

			assertThat(clusters()).isEqualTo(AFTER_RENAME);
			assertPosition(1, 1);
		}

		@Test
		@DisplayName("a refused edit saves nothing, keeps what can be redone, and leaves no copied redesigns behind")
		void refusedEdit() {
			editing.split("C1", "N", "2").undo();

			assertThatThrownBy(() -> editing.merge("C1", "C2", "C3")).isInstanceOf(KeyAlreadyExistsException.class);

			assertThat(editing.current()).isSameAs(root);
			assertPosition(0, 1);
			assertThat(editing.representations()).hasSize(2);
			assertEveryRedesignIsOwned();
		}

		/** {@code ClusterRepresentation.getCluster} throws {@code java.lang.Error}, not an exception, for a cluster that does not exist. */
		@Test
		@DisplayName("an edit naming a missing cluster saves nothing and leaves no copied redesigns behind")
		void editNamingAMissingCluster() {
			assertThatThrownBy(() -> editing.merge("C1", "Missing", "M")).hasMessage("Cluster with name: Missing not found");

			assertThat(editing.current()).isSameAs(root);
			assertPosition(0, 0);
			assertThat(editing.representations()).containsExactly(root);
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("any representation of the chain leads to the same root and current position")
		void anyRepresentationOfTheChain() {
			editing.split("C1", "N", "2");
			ClusterRepresentation split = editing.current();
			editing.rename("C3", "R").undo();

			assertThat(editing.rootOf(split.getId())).isSameAs(root);
			assertThat(editing.currentPositionOf(split.getId())).isSameAs(split);
		}
	}

	/**
	 * Each position's metrics record (ticket 13, D-041). An edit copies its input's record: every metric but Silhouette Score, each cluster's whose
	 * entities it did not change, under the cluster's new name, and each functionality's it kept. The copy is outdated unless the edit changed no
	 * cluster's entities and dropped no functionality, and its input's was up to date. Snapshot copies its original's as it is, and deleting a
	 * position deletes its record.
	 */
	@Nested
	@DisplayName("the metrics records")
	class MetricsRecords {

		@Test
		@DisplayName("a rename copies every metric but Silhouette Score, each cluster's under its new name, and is up to date")
		void aRenameKeepsTheMetrics() {
			editing.rename("C2", "R");

			MetricsRecord renamed = editing.metricsOf(editing.current());
			assertThat(renamed).isNotSameAs(rootMetrics);
			assertThat(renamed.getMetrics()).containsOnly(entry(METRIC, 0.5));
			assertThat(renamed.clusterMetrics("C1")).containsExactly(entry(METRIC, 0.7));
			assertThat(renamed.clusterMetrics("R")).containsExactly(entry(METRIC, 0.6));
			assertThat(renamed.clusterMetrics("C2")).isEmpty();
			assertThat(renamed.functionalityMetrics("F12")).containsExactly(entry(FUNCTIONALITY_METRIC, 3.0));
			assertThat(renamed.isOutdated()).isFalse();
		}

		@Test
		@DisplayName("a merge keeps the metrics of the cluster and the functionality it did not touch, and is outdated")
		void aMergeKeepsWhatItDidNotTouch() {
			editing.merge("C1", "C2", "M");

			MetricsRecord merged = editing.metricsOf(editing.current());
			assertThat(merged.getMetrics()).as("shown as outdated until a read recomputes them").containsOnly(entry(METRIC, 0.5));
			assertThat(merged.clusterMetrics("C3")).containsExactly(entry(METRIC, 0.9));
			assertThat(merged.clusterMetrics("M")).isEmpty();
			assertThat(merged.functionalityMetrics("F3")).containsExactly(entry(FUNCTIONALITY_METRIC, 2.0));
			for (String dropped : Arrays.asList("F12", "F1", "F23"))
				assertThat(merged.functionalityMetrics(dropped)).as(dropped).isEmpty();
			assertThat(merged.isOutdated()).isTrue();
		}

		@Test
		@DisplayName("an edit of an outdated position is outdated, even a rename")
		void anEditOfAnOutdatedPositionIsOutdated() {
			editing.merge("C1", "C2", "M").rename("C3", "R");

			assertThat(outdated()).isTrue();
		}

		/** Transfer drops the functionalities touching every entity it was asked for, moved or not (see {@code RecordingRepresentationInformation}). */
		@Test
		@DisplayName("a transfer that moves nothing but drops functionalities is outdated, so a read creates them again")
		void aTransferThatMovesNothing() {
			editing.transfer("C1", "C2", "5");

			assertThat(clusters()).isEqualTo(ORIGINAL_CLUSTERS);
			assertThat(functionalities()).containsExactly(F1, F12);
			assertThat(outdated()).isTrue();
		}

		@Test
		@DisplayName("undo and redo leave every record as it was")
		void undoAndRedoChangeNoRecord() {
			editing.merge("C1", "C2", "M");
			MetricsRecord merged = editing.metricsOf(editing.current());

			editing.undo();
			assertThat(editing.metricsOf(editing.current())).isSameAs(rootMetrics);
			assertThat(outdated()).isFalse();

			editing.redo();
			assertThat(editing.metricsOf(editing.current())).isSameAs(merged);
			assertThat(outdated()).isTrue();
		}

		@Test
		@DisplayName("a snapshot copies its original's record as it is, Silhouette Score included")
		void aSnapshotKeepsEveryMetric() {
			ClusterRepresentation copy = editing.snapshot();

			MetricsRecord copied = editing.metricsOf(copy);
			assertThat(copied).isNotSameAs(rootMetrics);
			assertThat(copied.getMetrics()).isEqualTo(rootMetrics.getMetrics()).containsEntry(SciPyOperation.SILHOUETTE_SCORE, SILHOUETTE_SCORE);
			assertThat(copied.clusterMetrics("C2")).isEqualTo(rootMetrics.clusterMetrics("C2"));
			assertThat(copied.functionalityMetrics("F23")).isEqualTo(rootMetrics.functionalityMetrics("F23"));
			assertThat(copied.isOutdated()).isFalse();
		}

		@Test
		@DisplayName("a new edit after undo deletes the undone positions' records, recursively")
		void aNewEditDeletesTheUndoneRecords() {
			editing.split("C1", "N", "2").transfer("C2", "C3", "4").undo().undo();

			editing.rename("C3", "R");

			assertThat(editing.metricsRecords()).containsOnlyKeys(root.getId(), editing.current().getId());
		}

		@Test
		@DisplayName("deleting the chain deletes every position's record, undone ones included, and keeps the snapshot's")
		void deletingTheChainDeletesItsRecords() {
			ClusterRepresentation copy = editing.rename("C2", "R").snapshot();
			editing.merge("C1", "R", "M").undo();

			editing.deleteChain();

			assertThat(editing.metricsRecords()).containsOnlyKeys(copy.getId());
		}

		@Test
		@DisplayName("a refused edit saves no record")
		void aRefusedEditSavesNoRecord() {
			assertThatThrownBy(() -> editing.merge("C1", "C2", "C3")).isInstanceOf(KeyAlreadyExistsException.class);

			assertThat(editing.metricsRecords()).containsOnlyKeys(root.getId());
		}
	}

	/** The Snapshot button: a copy of the current position, as a chain of its own (ticket 12). */
	@Nested
	@DisplayName("a snapshot")
	class Snapshot {

		private static final String RENAMED = Rename.RENAMED;
		private static final String LAYOUT = "{\"nodes\": [\"R\"]}";

		private ClusterRepresentation renamed;
		private ClusterRepresentation copy;

		@BeforeEach
		void snapshot() {
			renamed = editing.rename("C2", "R").current();
			renamed.setGraphLayout(LAYOUT);
			copy = editing.snapshot();
		}

		@Test
		@DisplayName("copies the current position's clusters, functionalities, metrics and graph layout, under the name SNAPSHOT")
		void copiesTheCurrentPosition() {
			assertThat(copy.getId()).isNotIn(root.getId(), renamed.getId());
			assertThat(copy.getName()).isEqualTo(ROOT_NAME + " SNAPSHOT");
			assertThat(clustersOf(copy)).isEqualTo(RENAMED);
			assertThat(functionalitiesOf(copy)).isEqualTo(functionalitiesOf(renamed));
			assertThat(functionalityIds(copy)).doesNotContainAnyElementsOf(functionalityIds(renamed));
			assertThat(editing.metricsOf(copy).getMetrics()).isEqualTo(editing.metricsOf(renamed).getMetrics());
			assertThat(copy.getGraphLayout()).isEqualTo(LAYOUT);
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("is the root of a chain of its own, and leaves the chain it copied where it was")
		void aChainOfItsOwn() {
			assertThat(editing.rootOf(copy.getId())).isSameAs(copy);
			assertThat(editing.currentPositionOf(copy.getId())).isSameAs(copy);
			assertThat(editing.current()).isSameAs(renamed);
			assertPosition(1, 1);
		}

		@Test
		@DisplayName("is recorded as an operation from the position it copied, which is not an edit")
		void recordedAsAnOperation() {
			List<SnapshotOperation> snapshots = editing.operations().stream()
					.filter(SnapshotOperation.class::isInstance)
					.map(SnapshotOperation.class::cast)
					.collect(Collectors.toList());
			assertThat(snapshots).hasSize(1);
			assertThat(snapshots.get(0).getOriginal()).isSameAs(renamed);
			assertThat(snapshots.get(0).getOutput()).isSameAs(copy);
		}
	}

	/** The card's delete button: only a chain's root can be deleted, and it takes the whole chain with it (ticket 12). */
	@Nested
	@DisplayName("deleting")
	class Deletion {

		@Test
		@DisplayName("the root deletes every position on every branch, undone ones included, with their functionalities and redesigns")
		void theRootDeletesTheWholeChain() {
			editing.split("C1", "N", "2").transfer("C2", "C3", "4").undo();

			editing.deleteChain();

			assertThat(editing.representations()).isEmpty();
			assertThat(editing.operations()).isEmpty();
			assertThat(functionalityService.redesignFileNames()).isEmpty();
		}

		@Test
		@DisplayName("a position that is not the root is refused, and nothing is deleted")
		void aPositionThatIsNotTheRootIsRefused() {
			ClusterRepresentation split = editing.split("C1", "N", "2").current();

			assertThatThrownBy(() -> editing.deleteChain(split.getId())).isInstanceOf(IllegalArgumentException.class);

			assertThat(editing.representations()).containsExactlyInAnyOrder(root, split);
			assertThat(editing.operations()).hasSize(1);
			assertEveryRedesignIsOwned();
		}

		@Test
		@DisplayName("the root keeps the snapshots taken from the chain, each a chain of its own")
		void keepsTheSnapshots() {
			ClusterRepresentation copy = editing.rename("C2", "R").snapshot();

			editing.deleteChain();

			assertThat(editing.representations()).containsExactly(copy);
			assertThat(editing.operations()).isEmpty();
			assertThat(clustersOf(copy)).isEqualTo(Rename.RENAMED);
			assertEveryRedesignIsOwned();
		}
	}

	/**
	 * Asserts the current position has every functionality of the starting point, redesigns included, and is up to date, and that the store holds
	 * no redesign that no stored representation owns.
	 */
	private void assertOriginalFunctionalities() {
		assertThat(functionalities()).containsExactly(F1, F12, F23, F3);
		assertThat(outdated()).isFalse();
		assertEveryRedesignIsOwned();
	}

	/** Asserts the root, an edit's input, is as it was: its clusters, its functionalities by id and content, and their redesigns. */
	private void assertRootUnchanged() {
		assertThat(clustersOf(root)).isEqualTo(ORIGINAL_CLUSTERS);
		assertThat(ClusterRepresentationSnapshot.of(root).dependencies()).hasToString(ORIGINAL_DEPENDENCIES);
		assertThat(editing.metricsOf(root)).isSameAs(rootMetrics);
		assertThat(rootMetrics.getMetrics()).containsOnly(entry(METRIC, 0.5), entry(SciPyOperation.SILHOUETTE_SCORE, SILHOUETTE_SCORE));
		assertThat(rootMetrics.clusterMetrics("C1")).containsExactly(entry(METRIC, 0.7));
		assertThat(rootMetrics.isOutdated()).isFalse();
		assertThat(functionalityIds(root)).isEqualTo(rootFunctionalityIds);
		assertThat(functionalitiesOf(root)).containsExactly(F1, F12, F23, F3);
		assertThat(functionalityService.redesignFileNames()).containsAll(redesignFiles(root));
	}

	/** Asserts every stored redesign belongs to a functionality of a stored representation: a dropped or deleted one left no file behind. */
	private void assertEveryRedesignIsOwned() {
		Set<String> owned = new TreeSet<>();
		editing.representations().forEach(representation -> owned.addAll(redesignFiles(representation)));
		assertThat(functionalityService.redesignFileNames()).containsExactlyInAnyOrderElementsOf(owned);
	}

	/** Asserts the history position: edits applied, and edits reachable by redo. */
	private void assertPosition(int applied, int reachable) {
		assertThat(editing.position()).as("edits applied").isEqualTo(applied);
		assertThat(editing.reachable()).as("edits reachable").isEqualTo(reachable);
		assertThat(editing.canUndo()).as("can undo").isEqualTo(applied > 0);
		assertThat(editing.canRedo()).as("can redo").isEqualTo(applied < reachable);
	}

	private String clusters() {
		return clustersOf(editing.current());
	}

	/** Whether the current position's metrics record is outdated. */
	private boolean outdated() {
		return editing.metricsOf(editing.current()).isOutdated();
	}

	/** Cluster name → entity IDs, sorted, as one string so a failure reads as a diff. */
	private static String clustersOf(ClusterRepresentation representation) {
		return ClusterRepresentationSnapshot.of(representation).clusters().toString();
	}

	private List<String> functionalities() {
		return functionalitiesOf(editing.current());
	}

	/**
	 * One line per functionality, sorted by name: its name, its entities per cluster, and the names of its default redesign's local transactions
	 * (the root excluded), read back from the store.
	 */
	private List<String> functionalitiesOf(ClusterRepresentation representation) {
		return accessesOf(representation).getFunctionalities().values().stream()
				.map(this::describe)
				.sorted()
				.collect(Collectors.toList());
	}

	private String describe(Functionality functionality) {
		Map<String, Set<Short>> entitiesPerCluster = new TreeMap<>();
		functionality.getEntitiesPerCluster().forEach((cluster, entities) -> entitiesPerCluster.put(cluster, new TreeSet<>(entities)));

		List<String> localTransactions;
		try {
			localTransactions = functionalityService.getFunctionalityRedesign(functionality, Constants.DEFAULT_REDESIGN_NAME)
					.getRedesign().stream()
					.filter(localTransaction -> localTransaction.getId() != 0)
					.map(LocalTransaction::getName)
					.collect(Collectors.toList());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}

		return functionality.getName() + " " + entitiesPerCluster + " " + localTransactions;
	}

	private static AccessesInformation accessesOf(ClusterRepresentation representation) {
		return (AccessesInformation) representation.getRepresentationInformationByType(ACCESSES_TYPE);
	}

	private static Set<String> functionalityIds(ClusterRepresentation representation) {
		return accessesOf(representation).getFunctionalities().values().stream().map(Functionality::getId).collect(Collectors.toCollection(TreeSet::new));
	}

	private static Set<String> redesignFiles(ClusterRepresentation representation) {
		return accessesOf(representation).getFunctionalities().values().stream()
				.flatMap(functionality -> functionality.getFunctionalityRedesigns().values().stream())
				.collect(Collectors.toCollection(TreeSet::new));
	}

	/**
	 * Adds a functionality touching the given entities, each in the cluster named before it, with a default redesign holding one local transaction
	 * per cluster in the order given.
	 *
	 * @param clustersAndEntities
	 * alternating cluster name and {@code int} entity ID, e.g. {@code "C1", 1, "C2", 3}
	 */
	private void addFunctionality(AccessesInformation accessesInformation, String name, Object... clustersAndEntities) throws IOException {
		Functionality functionality = new Functionality(name);
		FunctionalityRedesign redesign = new FunctionalityRedesign(Constants.DEFAULT_REDESIGN_NAME);

		LocalTransaction rootTransaction = new LocalTransaction(0, "-1");
		rootTransaction.setName(name);
		rootTransaction.setRemoteInvocations(new ArrayList<>());
		redesign.getRedesign().add(rootTransaction);

		for (int i = 0; i < clustersAndEntities.length; i += 2) {
			String cluster = (String) clustersAndEntities[i];
			short entity = (short) (int) clustersAndEntities[i + 1];
			functionality.addEntity(entity, (byte) 1);
			functionality.getEntitiesPerCluster().computeIfAbsent(cluster, key -> new TreeSet<>()).add(entity);

			int id = i / 2 + 1;
			LocalTransaction localTransaction = new LocalTransaction(id, cluster);
			localTransaction.setName(id + ": " + cluster);
			localTransaction.setRemoteInvocations(new ArrayList<>());
			rootTransaction.addRemoteInvocations(id);
			redesign.getRedesign().add(localTransaction);
		}

		functionality.setFunctionalityRedesignNameUsedForMetrics(redesign.getName());
		functionality.addFunctionalityRedesign(redesign.getName(), functionality.getId() + redesign.getName());
		functionalityService.saveFunctionalityRedesign(functionality, redesign);
		accessesInformation.addFunctionality(functionality);
	}
}
