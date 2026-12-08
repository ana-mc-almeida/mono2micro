package pt.ist.socialsoftware.mono2micro.operation.characterization;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.operation.ClusterRepresentationFixture;
import pt.ist.socialsoftware.mono2micro.operation.ClusterRepresentationSnapshot;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.FunctionalityRedesign;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.LocalTransaction;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.softwareSystem.domain.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.utils.Constants;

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
 * of the entities the operation reports as affected, and otherwise drops it, deleting its redesigns, and marks the output outdated. An outdated
 * cluster representation recomputes its missing functionalities from the traces when {@code ClusterRepresentationService.updateClusterRepresentation}
 * next runs on it, which is not reached offline; "outdated" is what promises it here.
 *
 * <p><b>Undo restores what the edit dropped</b> (D-023). Before ticket 12, undo replayed the inverse operation on the one cluster representation,
 * which dropped functionalities again rather than restoring them; tests named "today, …" pinned that defect, and a {@code @Disabled} twin of each
 * asserted the fix. Ticket 12 enabled the twins ({@code undoRestoresDroppedFunctionalities} and {@code redoRestoresWhatTheSplitKept}) and deleted the
 * "today" tests. See {@code ../implementation/docs/gap-analysis.md}, Gap 7.
 */
@DisplayName("Manual operations, as the architect sees them")
class ManualOperationCharacterizationTest {

	private static final String ORIGINAL_CLUSTERS = "{C1=[1, 2], C2=[3, 4], C3=[5]}";

	private static final String F12 = "F12 {C1=[1], C2=[3]} [1: C1, 2: C2]";
	private static final String F1 = "F1 {C1=[2]} [1: C1]";
	private static final String F3 = "F3 {C3=[5]} [1: C3]";
	private static final String F23 = "F23 {C2=[4], C3=[5]} [1: C2, 2: C3]";

	private InMemoryFunctionalityService functionalityService;
	private PartitionsClusterRepresentation root;
	private ManualEditing editing;

	@BeforeEach
	void setUp() throws IOException {
		functionalityService = new InMemoryFunctionalityService();
		StubContextManager.install(functionalityService, mock(GridFsService.class));

		Similarity similarity = mock(Similarity.class);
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
				.similarity(similarity)
				.representationInformation(accessesInformation)
				.noHistory()
				.build();
		accessesInformation.setClusterRepresentationId(root.getId());
		editing = new ManualEditing(root);
	}

	@AfterEach
	void tearDown() {
		StubContextManager.uninstall();
	}

	@Test
	@DisplayName("the starting point")
	void startingPoint() {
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
			assertThat(editing.current().isOutdated()).isTrue();
			assertEveryRedesignIsOwned();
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
		@DisplayName("redo merges again")
		void redo() {
			editing.undo().redo();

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
			assertThat(editing.current().isOutdated()).isTrue();
			assertEveryRedesignIsOwned();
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
			assertThat(editing.current().isOutdated()).isTrue();
			assertEveryRedesignIsOwned();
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

		private static final String RENAMED = "{C1=[1, 2], C3=[5], R=[3, 4]}";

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
			assertThat(editing.current().isOutdated()).isFalse();
			assertEveryRedesignIsOwned();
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
			assertThat(editing.current().isOutdated()).isFalse();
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
			assertThat(editing.current().isOutdated()).isTrue();
			assertEveryRedesignIsOwned();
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
		@DisplayName("a new edit after undo discards the undone edits")
		void newEditDiscardsUndoneBranch() {
			editing.split("C1", "N", "2").transfer("C2", "C3", "4").undo();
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
		}

		@Test
		@DisplayName("a new edit after undoing everything starts the history again")
		void newEditAfterUndoingEverything() {
			editing.split("C1", "N", "2").transfer("C2", "C3", "4").undo().undo();
			assertPosition(0, 2);

			editing.rename("C3", "R");

			assertThat(clusters()).isEqualTo(AFTER_RENAME);
			assertPosition(1, 1);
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
	}

	/**
	 * Asserts the current position has every functionality of the starting point, redesigns included, and is up to date, and that the store holds
	 * no redesign that no stored representation owns.
	 */
	private void assertOriginalFunctionalities() {
		assertThat(functionalities()).containsExactly(F1, F12, F23, F3);
		assertThat(editing.current().isOutdated()).isFalse();
		assertEveryRedesignIsOwned();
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
