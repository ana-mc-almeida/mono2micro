package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.unit;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ClusterRepresentationFixture;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationHandlers;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ClusterRepresentationSnapshot;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationFixture.merge;

/**
 * {@code MergePartitionsHandler} — combining two clusters into one.
 *
 * <p>The finding here that matters more than the rest: <b>the merged cluster loses its outgoing
 * coupling dependencies.</b> {@code merge} rewrites dependencies in a loop over
 * {@code getClusters().values()} and only then adds the merged cluster
 * ({@code MergePartitionsHandler.merge}), which is besides a fresh {@code PartitionCluster}.
 * Dependencies the two inputs held are therefore dropped rather than carried over. Undo gives them
 * back since ticket 12, because it makes the merge's unchanged input current again. Since the
 * thesis minimizes exactly this quantity, it is recorded as a defect — see
 * {@link CouplingDependencies#mergePreservesOutgoingDependencies()}.
 */
@DisplayName("Merge operation")
class MergePartitionsHandlerTest {

	@Nested
	@DisplayName("merging")
	class Merging {

		@Test
		@DisplayName("combines both clusters under a new name")
		void mergesIntoNewName() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("C2", 3)
					.cluster("Bystander", 9)
					.build();

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			assertThat(clusterRepresentation.getClusters()).containsOnlyKeys("M", "Bystander");
			assertThat(clusterRepresentation.getCluster("M").getElementsIDs())
					.containsExactlyInAnyOrder((short) 1, (short) 2, (short) 3);
		}

		@ParameterizedTest(name = "keeping the name \"{0}\"")
		@CsvSource({ "C1", "C2" })
		@DisplayName("may keep either input's name")
		void mergesIntoAnInputName(String newName) {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("C2", 3)
					.build();

			apply(merge("C1", "C2", newName), clusterRepresentation);

			assertThat(clusterRepresentation.getClusters()).containsOnlyKeys(newName);
			assertThat(clusterRepresentation.getCluster(newName).getElementsIDs())
					.containsExactlyInAnyOrder((short) 1, (short) 2, (short) 3);
		}

		/**
		 * {@code merge} builds a fresh {@code PartitionCluster} rather than growing one of the inputs,
		 * so any metrics already computed for either input are discarded. Recorded in the gap
		 * analysis; {@link ClusterRepresentationSnapshot} deliberately ignores metrics so that this does
		 * not fail every merge round-trip for an unrelated reason.
		 */
		@Test
		@DisplayName("discards the metrics of both inputs")
		void discardsInputMetrics() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.build();
			clusterRepresentation.getCluster("C1").addMetric("cohesion", 0.5);
			clusterRepresentation.getCluster("C2").addMetric("cohesion", 0.25);

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("M").getMetrics()).isEmpty();
		}
	}

	@Nested
	@DisplayName("coupling dependencies")
	class CouplingDependencies {

		@Test
		@DisplayName("redirects a third party's dependencies onto the merged name")
		void redirectsThirdPartyDependencies() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 3)
					.cluster("C3", 5)
					.dependency("C3", "C1", 1)
					.dependency("C3", "C2", 3)
					.build();

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			// Both source keys collapse into one, since both now name the same cluster.
			assertThat(dependenciesOf(clusterRepresentation, "C3"))
					.containsOnlyKeys("M")
					.containsEntry("M", setOf((short) 1, (short) 3));
		}

		@Test
		@DisplayName("leaves a third party's unrelated dependencies alone")
		void leavesUnrelatedDependencies() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 3)
					.cluster("C3", 5)
					.cluster("C4", 9)
					.dependency("C3", "C1", 1)
					.dependency("C3", "C4", 9)
					.build();

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C3"))
					.containsOnlyKeys("M", "C4")
					.containsEntry("C4", Collections.singleton((short) 9));
		}

		/**
		 * <b>The defect, asserted as it should behave.</b> Disabled so the suite stays green;
		 * enable it the day {@code merge} is fixed.
		 *
		 * <p>C1 reaches entity 9 in the untouched cluster C4. After merging C1 and C2 into M,
		 * M ought to inherit that reach — the entity is still in another cluster, so it is still
		 * a distributed transaction. Instead {@code merge} constructs a fresh {@code PartitionCluster}
		 * and runs its transfer loop before adding it to the cluster representation, so the dependency is
		 * silently dropped and the cluster representation under-reports its own coupling.
		 *
		 * <p>See {@code ../implementation/docs/gap-analysis.md}. The companion test below pins
		 * what the code does today, so either a fix or a regression shows up as a red test.
		 */
		@Test
		@Disabled("Known defect: merge() drops the merged cluster's outgoing coupling "
				+ "dependencies. See ../implementation/docs/gap-analysis.md")
		@DisplayName("carries the inputs' outgoing dependencies onto the merged cluster")
		void mergePreservesOutgoingDependencies() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 3)
					.cluster("C4", 9)
					.dependency("C1", "C4", 9)
					.build();

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "M"))
					.containsEntry("C4", Collections.singleton((short) 9));
		}

		/** Documents the current, lossy output of the case above. Not an endorsement. */
		@Test
		@DisplayName("in fact drops the inputs' outgoing dependencies")
		void mergeDropsOutgoingDependencies() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 3)
					.cluster("C4", 9)
					.dependency("C1", "C4", 9)
					.build();

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "M")).isEmpty();
		}

		/**
		 * The same loss, for a dependency between the two clusters being merged. Here it is
		 * arguably the right outcome — an intra-cluster reach is no longer a distributed
		 * transaction — but it is reached by accident rather than by the self-edge suppression
		 * in {@code PartitionCluster.transferCouplingDependencies}, which never gets to run for the
		 * merged cluster.
		 */
		@Test
		@DisplayName("drops a dependency between the two merged clusters")
		void dropsDependencyBetweenMergedClusters() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 3)
					.dependency("C1", "C2", 3)
					.build();

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "M")).isEmpty();
		}
	}

	@Nested
	@DisplayName("guards")
	class Guards {

		@Test
		@DisplayName("rejects a merged name belonging to a third cluster, changing nothing")
		void rejectsExistingThirdClusterName() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.cluster("C3", 3)
					.dependency("C3", "C1", 1)
					.build();
			ClusterRepresentationSnapshot before = ClusterRepresentationSnapshot.of(clusterRepresentation);

			assertThatThrownBy(() -> apply(merge("C1", "C2", "C3"), clusterRepresentation))
					.isInstanceOf(KeyAlreadyExistsException.class)
					.hasMessageContaining("C3");

			ClusterRepresentationSnapshot after = ClusterRepresentationSnapshot.of(clusterRepresentation);
			assertThat(after.clusters()).isEqualTo(before.clusters());
			assertThat(after.dependencies()).isEqualTo(before.dependencies());
		}

		@ParameterizedTest(name = "merging {0} and {1}")
		@CsvSource({ "Absent,C2", "C1,Absent" })
		@DisplayName("fails with Error when either cluster does not exist")
		void failsOnUnknownCluster(String cluster1, String cluster2) {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.build();

			assertThatThrownBy(() -> apply(merge(cluster1, cluster2, "M"), clusterRepresentation))
					.isInstanceOf(Error.class)
					.hasMessageContaining("Absent");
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

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			assertThat(clusterRepresentation.getClusters()).containsOnlyKeys("M");
		}

		/** Merge reports the whole merged cluster, including entities that never moved. */
		@Test
		@DisplayName("reports every entity in the merged cluster")
		void reportsWholeMergedCluster() {
			RecordingRepresentationInformation recorder = new RecordingRepresentationInformation();
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("C2", 3)
					.representationInformation(recorder)
					.build();

			apply(merge("C1", "C2", "M"), clusterRepresentation);

			assertThat(recorder.onlyRemovedEntityIDs())
					.containsExactly((short) 1, (short) 2, (short) 3);
		}
	}

	private static Map<String, Set<Short>> dependenciesOf(
			PartitionsClusterRepresentation clusterRepresentation, String clusterName) {
		return ((PartitionCluster) clusterRepresentation.getCluster(clusterName)).getCouplingDependencies();
	}

	private static Set<Short> setOf(short... ids) {
		Set<Short> set = new java.util.TreeSet<>();
		for (short id : ids)
			set.add(id);
		return set;
	}

	/** Runs the operation's handler on the cluster representation in place, as the editing chain does on its copy. */
	private static void apply(ManualOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers.scanned().apply(operation, clusterRepresentation);
	}
}
