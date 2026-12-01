package pt.ist.socialsoftware.mono2micro.operation.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.operation.ClusterRepresentationFixture;
import pt.ist.socialsoftware.mono2micro.operation.ClusterRepresentationSnapshot;
import pt.ist.socialsoftware.mono2micro.operation.split.SplitOperation;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@code SplitPartitionsHandler} — moving entities out of a cluster into a new one.
 *
 * <p>Two behaviours here are worth knowing before changing anything:
 *
 * <ul>
 * <li><b>An emptied origin cluster is left in place.</b> {@code split} never removes it,
 * while {@code formCluster} removes sources it empties
 * ({@code FormClusterPartitionsHandler.formCluster}). The inconsistency is not free to
 * fix: {@code undo} merges the new cluster back into the origin <em>by name</em>, so if
 * split removed the empty cluster, undo would throw. See {@link Undo}.
 * <li><b>Dependencies stay with the origin cluster, not with the entities.</b> The new
 * cluster is added to the cluster representation only after the dependency-transfer loop
 * ({@code SplitPartitionsHandler.split}), so it never receives outgoing
 * dependencies of its own. Ownership is per-cluster, not per-entity. See
 * {@link CouplingDependencies}.
 * </ul>
 *
 * <p>Runs entirely in memory — see {@link ClusterRepresentationFixture}.
 */
@DisplayName("Split operation")
class SplitPartitionsHandlerTest {

	@Nested
	@DisplayName("splitting")
	class Splitting {

		@Test
		@DisplayName("moves the listed entities into the new cluster")
		void movesListedEntities() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2, 3)
					.build();
			Element entity1 = clusterRepresentation.getCluster("C1").getElementByID((short) 1);

			new SplitOperation("C1", "C2", "1,2").executeOperation(clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("C1").getElementsIDs()).containsExactly((short) 3);
			assertThat(clusterRepresentation.getCluster("C2").getElementsIDs())
					.containsExactlyInAnyOrder((short) 1, (short) 2);

			// Moved, not copied.
			assertThat(clusterRepresentation.getCluster("C2").getElementByID((short) 1)).isSameAs(entity1);
		}

		/**
		 * {@code if (entity != null)} in {@code SplitPartitionsHandler.split} makes a
		 * mistyped entity ID a no-op rather than an error, so a request naming entities that
		 * are not in the origin cluster half-succeeds.
		 */
		@Test
		@DisplayName("silently skips entity IDs absent from the origin cluster")
		void silentlySkipsAbsentEntities() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("Other", 9)
					.build();

			new SplitOperation("C1", "C2", "1,99,9").executeOperation(clusterRepresentation);

			// 99 does not exist; 9 exists but lives in another cluster. Both are ignored.
			assertThat(clusterRepresentation.getCluster("C2").getElementsIDs()).containsExactly((short) 1);
			assertThat(clusterRepresentation.getCluster("C1").getElementsIDs()).containsExactly((short) 2);
			assertThat(clusterRepresentation.getCluster("Other").getElementsIDs()).containsExactly((short) 9);
		}

		/**
		 * Pins the inconsistency with {@code formCluster}, which removes a source it empties.
		 * Load-bearing for {@link Undo#undoAfterFullSplitRestoresOriginal()}.
		 */
		@Test
		@DisplayName("leaves the origin cluster in place when every entity moves out")
		void leavesEmptyOriginCluster() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.build();

			new SplitOperation("C1", "C2", "1,2").executeOperation(clusterRepresentation);

			assertThat(clusterRepresentation.getClusters()).containsOnlyKeys("C1", "C2");
			assertThat(clusterRepresentation.getCluster("C1").getElements()).isEmpty();
		}

		@Test
		@DisplayName("splitting off nothing still creates an empty cluster")
		void splitOffNothingCreatesEmptyCluster() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.build();

			new SplitOperation("C1", "C2", "99").executeOperation(clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("C2").getElements()).isEmpty();
			assertThat(clusterRepresentation.getCluster("C1").getElementsIDs()).containsExactly((short) 1);
		}
	}

	@Nested
	@DisplayName("coupling dependencies")
	class CouplingDependencies {

		@Test
		@DisplayName("retargets a third party's dependency on the moved entities")
		void retargetsThirdPartyDependency() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 3)
					.cluster("C3", 5)
					.dependency("C3", "C1", 1, 3)
					.build();

			new SplitOperation("C1", "C2", "1").executeOperation(clusterRepresentation);

			// Entity 1 moved to C2, entity 3 stayed — so the origin key survives alongside.
			assertThat(dependenciesOf(clusterRepresentation, "C3"))
					.containsOnlyKeys("C1", "C2")
					.containsEntry("C1", Collections.singleton((short) 3))
					.containsEntry("C2", Collections.singleton((short) 1));
		}

		@Test
		@DisplayName("drops the origin key when every entity it named moves out")
		void dropsOriginKeyWhenFullyMoved() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C3", 5)
					.dependency("C3", "C1", 1)
					.build();

			new SplitOperation("C1", "C2", "1").executeOperation(clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C3")).containsOnlyKeys("C2");
		}

		/**
		 * Dependency ownership is per-cluster, not per-entity. The new cluster is created at
		 * the start of {@code SplitPartitionsHandler.split} but only added to the cluster representation at its end, after the
		 * transfer loop has walked {@code getClusters().values()} — so it is never a
		 * candidate to receive dependencies, and the origin keeps every outgoing dependency
		 * even when the entity that justified it has moved away.
		 *
		 * <p>Documented current behaviour, recorded in the gap analysis. Under the thesis'
		 * coupling metric this misattributes the reach of the split halves.
		 */
		@Test
		@DisplayName("leaves the origin's outgoing dependencies behind, even for moved entities")
		void newClusterReceivesNoOutgoingDependencies() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C4", 7)
					.dependency("C1", "C4", 7)
					.build();

			new SplitOperation("C1", "C2", "1").executeOperation(clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C1"))
					.as("the origin keeps the dependency")
					.containsEntry("C4", Collections.singleton((short) 7));
			assertThat(dependenciesOf(clusterRepresentation, "C2"))
					.as("the new cluster gets none")
					.isEmpty();
		}
	}

	@Nested
	@DisplayName("guards")
	class Guards {

		@Test
		@DisplayName("rejects a new cluster name that already exists, changing nothing")
		void rejectsExistingNewClusterName() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("C2", 3)
					.dependency("C2", "C1", 1)
					.build();
			ClusterRepresentationSnapshot before = ClusterRepresentationSnapshot.of(clusterRepresentation);

			assertThatThrownBy(() -> new SplitOperation("C1", "C2", "1").executeOperation(clusterRepresentation))
					.isInstanceOf(KeyAlreadyExistsException.class)
					.hasMessageContaining("C2");

			ClusterRepresentationSnapshot after = ClusterRepresentationSnapshot.of(clusterRepresentation);
			assertThat(after.clusters()).isEqualTo(before.clusters());
			assertThat(after.dependencies()).isEqualTo(before.dependencies());
		}

		@Test
		@DisplayName("fails with Error when the origin cluster does not exist")
		void failsOnUnknownOriginCluster() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.build();

			assertThatThrownBy(() -> new SplitOperation("Absent", "C2", "1").executeOperation(clusterRepresentation))
					.isInstanceOf(Error.class)
					.hasMessageContaining("Absent");
		}

		/**
		 * {@code Short.parseShort} in {@code SplitPartitionsHandler.split} is unguarded, so a malformed entity list
		 * escapes as {@code NumberFormatException}. {@code ClusterRepresentationController} catches
		 * {@code Exception}, so this one does reach the client as a 400 — unlike the
		 * {@code Error} thrown for an unknown cluster name.
		 */
		@ParameterizedTest(name = "entities=\"{0}\"")
		@ValueSource(strings = { "abc", "1,abc", "", "1,,2", "99999" })
		@DisplayName("fails on a malformed entity list")
		void rejectsMalformedEntityIds(String entities) {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.build();

			assertThatThrownBy(() -> new SplitOperation("C1", "C2", entities).executeOperation(clusterRepresentation))
					.isInstanceOf(NumberFormatException.class);
		}
	}

	@Nested
	@DisplayName("undo")
	class Undo {

		@Test
		@DisplayName("restores the original clusters and dependencies")
		void undoRestoresOriginal() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2, 3)
					.cluster("C3", 5)
					.dependency("C3", "C1", 1, 3)
					.build();
			ClusterRepresentationSnapshot before = ClusterRepresentationSnapshot.of(clusterRepresentation);

			SplitOperation operation = new SplitOperation("C1", "C2", "1");
			operation.executeOperation(clusterRepresentation);
			operation.undo(clusterRepresentation);

			ClusterRepresentationSnapshot after = ClusterRepresentationSnapshot.of(clusterRepresentation);
			assertThat(after.clusters()).isEqualTo(before.clusters());
			assertThat(after.dependencies()).isEqualTo(before.dependencies());
		}

		/**
		 * Holds only because {@code split} left the emptied origin cluster in place:
		 * {@code undo} delegates to {@code MergePartitionsHandler} with {@code MergeOperation(origin, new, origin)}, whose
		 * {@code merge} opens with {@code clusterRepresentation.getCluster(origin)}. Remove the empty
		 * cluster in {@code split} and this throws {@code Error}.
		 */
		@Test
		@DisplayName("restores the original after every entity was split off")
		void undoAfterFullSplitRestoresOriginal() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.build();
			ClusterRepresentationSnapshot before = ClusterRepresentationSnapshot.of(clusterRepresentation);

			SplitOperation operation = new SplitOperation("C1", "C2", "1,2");
			operation.executeOperation(clusterRepresentation);
			operation.undo(clusterRepresentation);

			assertThat(clusterRepresentation.getClusters()).containsOnlyKeys("C1");
			assertThat(ClusterRepresentationSnapshot.of(clusterRepresentation).clusters()).isEqualTo(before.clusters());
		}

		@Test
		@DisplayName("round-trips again after a redo")
		void redoThenUndoRestoresOriginal() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2, 3)
					.cluster("C3", 5)
					.dependency("C3", "C1", 1)
					.build();
			ClusterRepresentationSnapshot before = ClusterRepresentationSnapshot.of(clusterRepresentation);

			SplitOperation operation = new SplitOperation("C1", "C2", "1");
			operation.execute(clusterRepresentation);
			ClusterRepresentationSnapshot split = ClusterRepresentationSnapshot.of(clusterRepresentation);

			operation.undo(clusterRepresentation);
			assertThat(ClusterRepresentationSnapshot.of(clusterRepresentation).clusters()).isEqualTo(before.clusters());

			operation.redo(clusterRepresentation);
			assertThat(ClusterRepresentationSnapshot.of(clusterRepresentation).clusters()).isEqualTo(split.clusters());
			assertThat(ClusterRepresentationSnapshot.of(clusterRepresentation).dependencies()).isEqualTo(split.dependencies());

			operation.undo(clusterRepresentation);
			assertThat(ClusterRepresentationSnapshot.of(clusterRepresentation).clusters()).isEqualTo(before.clusters());
			assertThat(ClusterRepresentationSnapshot.of(clusterRepresentation).dependencies()).isEqualTo(before.dependencies());
		}
	}

	@Nested
	@DisplayName("representation information hook")
	class RepresentationInformationHook {

		@Test
		@DisplayName("does nothing when no representation information is attached")
		void noRepresentationInformation() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.build();

			assertThat(clusterRepresentation.getRepresentationInformations()).isEmpty();

			new SplitOperation("C1", "C2", "1").executeOperation(clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("C2").getElementsIDs()).containsExactly((short) 1);
		}

		/** Split reports the <em>new</em> cluster's membership, so a skipped ID is not reported. */
		@Test
		@DisplayName("reports the new cluster's entities, not the requested ones")
		void reportsNewClusterMembership() {
			RecordingRepresentationInformation recorder = new RecordingRepresentationInformation();
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.representationInformation(recorder)
					.build();

			new SplitOperation("C1", "C2", "1,99").executeOperation(clusterRepresentation);

			assertThat(recorder.onlyRemovedEntityIDs()).containsExactly((short) 1);
			assertThat(recorder.renames()).isEmpty();
		}
	}

	private static Map<String, Set<Short>> dependenciesOf(
			PartitionsClusterRepresentation clusterRepresentation, String clusterName) {
		return ((PartitionCluster) clusterRepresentation.getCluster(clusterName)).getCouplingDependencies();
	}
}
