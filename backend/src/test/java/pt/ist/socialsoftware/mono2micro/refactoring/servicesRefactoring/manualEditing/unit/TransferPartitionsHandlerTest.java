package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ClusterRepresentationFixture;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationHandlers;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationFixture.transfer;
import static org.mockito.Mockito.mock;

/**
 * {@code TransferPartitionsHandler} — moving entities between two existing clusters.
 *
 * <p>The simplest operation by membership arithmetic, and the one with the sharpest
 * dependency-bookkeeping problem. {@code PartitionCluster.transferCouplingDependencies} suppresses a
 * dependency that would point at the partition itself, which is
 * right going forward — once the entity lives in the cluster that reached for it, there is no
 * distributed transaction left. Nothing records that the dependency <em>was</em> there, so the
 * handlers' undo could not bring it back; since ticket 12, undo makes the transfer's unchanged
 * input current again, so it can.
 *
 * <p>A second, smaller asymmetry: membership changes and dependency changes are driven from
 * different inputs. Entities are moved only if they are actually in the source cluster
 * ({@code TransferPartitionsHandler.transfer}), while the dependency loop runs over the
 * <em>parsed request</em> regardless. An ID that did not move still has its dependencies retargeted.
 *
 * <p>Runs entirely in memory — see {@link ClusterRepresentationFixture}.
 */
@DisplayName("Transfer operation")
class TransferPartitionsHandlerTest {

	@Nested
	@DisplayName("transferring")
	class Transferring {

		@Test
		@DisplayName("moves the listed entities to the target cluster")
		void movesListedEntities() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2, 3)
					.cluster("C2", 4)
					.build();
			Element entity1 = clusterRepresentation.getCluster("C1").getElementByID((short) 1);

			apply(transfer("C1", "C2", "1,2"), clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("C1").getElementsIDs()).containsExactly((short) 3);
			assertThat(clusterRepresentation.getCluster("C2").getElementsIDs())
					.containsExactlyInAnyOrder((short) 1, (short) 2, (short) 4);
			assertThat(clusterRepresentation.getCluster("C2").getElementByID((short) 1)).isSameAs(entity1);
		}

		@Test
		@DisplayName("silently skips entities absent from the source cluster")
		void silentlySkipsAbsentEntities() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 4)
					.build();

			apply(transfer("C1", "C2", "1,99"), clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("C2").getElementsIDs())
					.containsExactlyInAnyOrder((short) 1, (short) 4);
		}

		@Test
		@DisplayName("leaves the source cluster in place when every entity moves out")
		void leavesEmptySourceCluster() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 4)
					.build();

			apply(transfer("C1", "C2", "1"), clusterRepresentation);

			assertThat(clusterRepresentation.getClusters()).containsOnlyKeys("C1", "C2");
			assertThat(clusterRepresentation.getCluster("C1").getElements()).isEmpty();
		}

		/**
		 * The membership half and the dependency half disagree about what the request means:
		 * entity 4 is already in the target, so nothing moves, but its dependencies are
		 * retargeted anyway because the dependency loop in {@code transfer} uses the parsed request.
		 */
		@Test
		@DisplayName("retargets dependencies for an entity that did not move")
		void retargetsDependenciesForUnmovedEntity() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 4)
					.cluster("C3", 5)
					.dependency("C3", "C1", 4)
					.build();

			// Entity 4 lives in C2 already; the transfer moves nothing.
			apply(transfer("C1", "C2", "4"), clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("C2").getElementsIDs()).containsExactly((short) 4);
			assertThat(dependenciesOf(clusterRepresentation, "C3"))
					.as("retargeted despite no entity moving")
					.containsOnlyKeys("C2");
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
					.cluster("C2", 4)
					.cluster("C3", 5)
					.dependency("C3", "C1", 1, 3)
					.build();

			apply(transfer("C1", "C2", "1"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C3"))
					.containsOnlyKeys("C1", "C2")
					.containsEntry("C1", Collections.singleton((short) 3))
					.containsEntry("C2", Collections.singleton((short) 1));
		}

		/**
		 * The self-edge suppression in {@code PartitionCluster.transferCouplingDependencies}. C2 reached entity 1 while it
		 * lived in C1; once the entity moves into C2, the reach is internal and is dropped
		 * rather than becoming {@code C2 -> C2}.
		 */
		@Test
		@DisplayName("drops the dependency when the entity moves into the cluster that reached it")
		void dropsDependencyOnSelf() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 4)
					.dependency("C2", "C1", 1)
					.build();

			apply(transfer("C1", "C2", "1"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C2"))
					.as("no self-loop, and no leftover key")
					.isEmpty();
		}

		@Test
		@DisplayName("leaves dependencies naming other clusters alone")
		void leavesUnrelatedDependencies() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 4)
					.cluster("C3", 5)
					.cluster("C4", 9)
					.dependency("C3", "C1", 1)
					.dependency("C3", "C4", 9)
					.build();

			apply(transfer("C1", "C2", "1"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C3"))
					.containsOnlyKeys("C2", "C4")
					.containsEntry("C4", Collections.singleton((short) 9));
		}
	}

	@Nested
	@DisplayName("guards")
	class Guards {

		@Test
		@DisplayName("fails with Error when the source cluster does not exist")
		void failsOnUnknownSource() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.build();

			assertThatThrownBy(() -> apply(transfer("Absent", "C1", "1"), clusterRepresentation))
					.isInstanceOf(Error.class)
					.hasMessageContaining("Absent");
		}

		@Test
		@DisplayName("fails with Error when the target cluster does not exist")
		void failsOnUnknownTarget() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.build();

			assertThatThrownBy(() -> apply(transfer("C1", "Absent", "1"), clusterRepresentation))
					.isInstanceOf(Error.class)
					.hasMessageContaining("Absent");
		}

		@ParameterizedTest(name = "entities=\"{0}\"")
		@ValueSource(strings = { "abc", "1,abc", "", "1,,2" })
		@DisplayName("fails on a malformed entity list")
		void rejectsMalformedEntityIds(String entities) {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.build();

			assertThatThrownBy(() -> apply(transfer("C1", "C2", entities), clusterRepresentation))
					.isInstanceOf(NumberFormatException.class);
		}
	}

	@Nested
	@DisplayName("representation information hook")
	class RepresentationInformationHook {

		@Test
		@DisplayName("does nothing when no representation information is attached")
		void noRepresentationInformation() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.build();

			assertThat(clusterRepresentation.getRepresentationInformations()).isEmpty();

			apply(transfer("C1", "C2", "1"), clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("C2").getElementsIDs())
					.containsExactlyInAnyOrder((short) 1, (short) 2);
		}

		/**
		 * Transfer reports the parsed request rather than what moved, so a skipped ID still
		 * reaches representation information — unlike merge and split, which report actual
		 * cluster membership.
		 */
		@Test
		@DisplayName("reports the requested entities, including ones that did not move")
		void reportsRequestedEntitiesNotMovedOnes() {
			RecordingRepresentationInformation recorder = new RecordingRepresentationInformation();
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.representationInformation(recorder)
					.build();

			apply(transfer("C1", "C2", "1,99"), clusterRepresentation);

			assertThat(recorder.onlyRemovedEntityIDs()).containsExactly((short) 1, (short) 99);
			assertThat(recorder.renames()).isEmpty();
		}
	}

	private static Map<String, Set<Short>> dependenciesOf(
			PartitionsClusterRepresentation clusterRepresentation, String clusterName) {
		return ((PartitionCluster) clusterRepresentation.getCluster(clusterName)).getCouplingDependencies();
	}

	/** Runs the operation's handler on the cluster representation in place, as the editing chain does on its copy. */
	private static void apply(ManualOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers.scanned().apply(operation, clusterRepresentation, mock(FunctionalityService.class));
	}
}
