package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ClusterRepresentationFixture;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationHandlers;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ClusterRepresentationSnapshot;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationFixture.rename;

/**
 * {@code RenamePartitionsHandler} — renaming a cluster and the dependencies pointing at it.
 *
 * <p>The simplest of the five operations, and the one whose quirk matters most elsewhere:
 * renaming a cluster to the name it already has is <b>allowed</b>, because the duplicate-name
 * guard carries {@code && !clusterName.equals(newClusterName)}
 * ({@code RenamePartitionsHandler.rename}). Merge's undo depended on it until ticket 12 removed
 * the handlers' undo; see {@link SelfRename} below.
 *
 * <p>Runs entirely in memory: no Spring context, no Mongo, no Docker. See
 * {@link ClusterRepresentationFixture} for why that is possible.
 */
@DisplayName("Rename operation")
class RenamePartitionsHandlerTest {

	@Nested
	@DisplayName("renaming")
	class Renaming {

		@Test
		@DisplayName("moves the cluster to its new name, keeping the same instance")
		void renamesClusterKeyAndName() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("C2", 3)
					.build();
			Cluster original = clusterRepresentation.getCluster("C1");

			apply(rename("C1", "Renamed"), clusterRepresentation);

			assertThat(clusterRepresentation.getClusters()).containsOnlyKeys("Renamed", "C2");
			assertThat(clusterRepresentation.getCluster("Renamed").getElementsIDs())
					.containsExactlyInAnyOrder((short) 1, (short) 2);

			// rename() re-inserts the very object it removed rather than rebuilding it, so the
			// map key and cluster.getName() stay in step. Unlike merge, which builds a fresh
			// PartitionCluster and drops the metrics of both inputs.
			assertThat(clusterRepresentation.getCluster("Renamed")).isSameAs(original);
			assertThat(original.getName()).isEqualTo("Renamed");
		}

		@Test
		@DisplayName("leaves the other clusters untouched")
		void leavesOtherClustersAlone() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2, 3)
					.build();

			apply(rename("C1", "Renamed"), clusterRepresentation);

			assertThat(clusterRepresentation.getCluster("C2").getElementsIDs())
					.containsExactlyInAnyOrder((short) 2, (short) 3);
		}
	}

	@Nested
	@DisplayName("coupling dependencies")
	class CouplingDependencies {

		@Test
		@DisplayName("rewrites the keys of dependencies pointing at the renamed cluster")
		void rewritesDependencyKeys() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.cluster("C3", 3)
					.dependency("C2", "C1", 1)
					.dependency("C3", "C1", 1)
					.build();

			apply(rename("C1", "Renamed"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C2"))
					.containsOnlyKeys("Renamed")
					.containsEntry("Renamed", Collections.singleton((short) 1));
			assertThat(dependenciesOf(clusterRepresentation, "C3")).containsOnlyKeys("Renamed");
		}

		@Test
		@DisplayName("leaves dependencies pointing elsewhere alone")
		void leavesUnrelatedDependencies() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.cluster("C3", 3)
					.dependency("C3", "C1", 1)
					.dependency("C3", "C2", 2)
					.build();

			apply(rename("C1", "Renamed"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C3"))
					.containsOnlyKeys("Renamed", "C2")
					.containsEntry("C2", Collections.singleton((short) 2));
		}

		/**
		 * A dependency key can outlive the cluster it names — see
		 * {@link SplitPartitionsHandlerTest} on per-cluster dependency ownership — so renaming
		 * onto a stale key has to merge rather than overwrite.
		 *
		 * <p>This is also the one place {@code addCouplingDependencies}' {@code containsKey}
		 * branch is reached from production code. Its other branch stores the caller's
		 * {@code Set} by reference; {@code rename} is safe only
		 * because the set it hands over is one it has just orphaned, which is worth knowing
		 * before writing a second caller.
		 */
		@Test
		@DisplayName("merges into an existing dependency key rather than replacing it")
		void mergesIntoExistingDependencyKey() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.dependency("C2", "C1", 1)
					.dependency("C2", "Stale", 9)
					.build();

			// No cluster is named "Stale", so the guard permits the rename.
			apply(rename("C1", "Stale"), clusterRepresentation);

			assertThat(dependenciesOf(clusterRepresentation, "C2"))
					.containsOnlyKeys("Stale")
					.containsEntry("Stale", new java.util.HashSet<>(java.util.Arrays.asList((short) 9, (short) 1)));
		}
	}

	@Nested
	@DisplayName("renaming a cluster to its own name")
	class SelfRename {

		/**
		 * Permitted: the {@code !clusterName.equals(...)} half of the guard in
		 * {@code RenamePartitionsHandler.rename} lets it through. Merge's undo relied on it until
		 * ticket 12 removed the handlers' undo.
		 */
		@Test
		@DisplayName("is allowed and changes nothing")
		void selfRenameIsANoOp() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("C2", 3)
					.dependency("C2", "C1", 1)
					.build();
			ClusterRepresentationSnapshot before = ClusterRepresentationSnapshot.of(clusterRepresentation);

			apply(rename("C1", "C1"), clusterRepresentation);

			ClusterRepresentationSnapshot after = ClusterRepresentationSnapshot.of(clusterRepresentation);
			assertThat(after.clusters()).isEqualTo(before.clusters());
			assertThat(after.dependencies()).isEqualTo(before.dependencies());
		}

	}

	@Nested
	@DisplayName("guards")
	class Guards {

		@Test
		@DisplayName("rejects renaming onto another existing cluster, changing nothing")
		void rejectsExistingName() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.cluster("C2", 2)
					.dependency("C2", "C1", 1)
					.build();
			ClusterRepresentationSnapshot before = ClusterRepresentationSnapshot.of(clusterRepresentation);

			assertThatThrownBy(() -> apply(rename("C1", "C2"), clusterRepresentation))
					.isInstanceOf(KeyAlreadyExistsException.class)
					.hasMessageContaining("C2");

			// The guard runs before any mutation.
			ClusterRepresentationSnapshot after = ClusterRepresentationSnapshot.of(clusterRepresentation);
			assertThat(after.clusters()).isEqualTo(before.clusters());
			assertThat(after.dependencies()).isEqualTo(before.dependencies());
		}

		/**
		 * {@code ClusterRepresentation.removeCluster} throws {@code java.lang.Error} rather than an
		 * exception. {@code ClusterRepresentationController}
		 * catches {@code Exception}, so this reaches the client as a 500 rather than a 400 —
		 * recorded in the gap analysis, pinned here so the behaviour is not changed by accident.
		 */
		@Test
		@DisplayName("fails with Error when the cluster does not exist")
		void failsOnUnknownCluster() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.build();

			assertThatThrownBy(() -> apply(rename("Absent", "Renamed"), clusterRepresentation))
					.isInstanceOf(Error.class)
					.hasMessageContaining("Absent");
		}
	}

	@Nested
	@DisplayName("representation information hook")
	class RepresentationInformationHook {

		/**
		 * The production default, and the reason this suite can exist at all: with no
		 * representation information attached, the handler's {@code forEach} body
		 * never runs, so {@code AccessesInformation.renameClusterInFunctionalities} — which
		 * opens with {@code ContextManager.get().getBean(FunctionalityService.class)} — is never
		 * reached. A cluster representation carrying a real {@code AccessesInformation} could not be unit
		 * tested at all.
		 */
		@Test
		@DisplayName("does nothing when no representation information is attached")
		void noRepresentationInformation() {
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.build();

			assertThat(clusterRepresentation.getRepresentationInformations()).isEmpty();

			apply(rename("C1", "Renamed"), clusterRepresentation);

			assertThat(clusterRepresentation.getClusters()).containsOnlyKeys("Renamed");
		}

		@Test
		@DisplayName("passes the old and new names downstream")
		void passesNamesDownstream() {
			RecordingRepresentationInformation recorder = new RecordingRepresentationInformation();
			PartitionsClusterRepresentation clusterRepresentation = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.representationInformation(recorder)
					.build();

			apply(rename("C1", "Renamed"), clusterRepresentation);

			assertThat(recorder.renames()).containsExactly("C1 -> Renamed");
			assertThat(recorder.removedEntityIDs()).isEmpty();
		}
	}

	private static java.util.Map<String, java.util.Set<Short>> dependenciesOf(
			PartitionsClusterRepresentation clusterRepresentation, String clusterName) {
		return ((PartitionCluster) clusterRepresentation.getCluster(clusterName)).getCouplingDependencies();
	}

	/** Runs the operation's handler on the cluster representation in place, as the editing chain does on its copy. */
	private static void apply(ManualOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers.scanned().apply(operation, clusterRepresentation);
	}
}
