package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.unit;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationHandler;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationHandlers;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.formCluster.FormClusterOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.merge.MergeOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.rename.RenameOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.split.SplitOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.transfer.TransferOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * The handler registry (D-014): a manual operation finds its code by (operation, cluster representation kind), a kind without a handler falls back to its
 * superclass's, and the boot check fails when some pair is covered neither way.
 *
 * <p>The cluster representation kinds and handlers here are inner classes, which the self-registration scan skips, so they never reach the real registry.
 */
public class ManualOperationHandlersTest {

	/** A cluster representation kind with no handlers of its own. */
	class ChildPartitions extends PartitionsClusterRepresentation {
	}

	/** Records which (operation, cluster representation) pairs it was asked to apply. */
	class RecordingHandler<CR extends ClusterRepresentation> implements ManualOperationHandler<RenameOperation, CR> {
		private final Class<CR> kind;
		final List<String> calls = new ArrayList<>();

		RecordingHandler(Class<CR> kind) {
			this.kind = kind;
		}

		@Override
		public Class<RenameOperation> operation() {
			return RenameOperation.class;
		}

		@Override
		public Class<CR> clusterRepresentationKind() {
			return kind;
		}

		@Override
		public void apply(RenameOperation operation, CR clusterRepresentation, FunctionalityService functionalityService) {
			calls.add("apply " + operation.getClusterName() + " on " + clusterRepresentation.getClass().getSimpleName());
		}
	}

	private final FunctionalityService functionalityService = mock(FunctionalityService.class);

	private static RenameOperation rename(String clusterName) {
		RenameOperation operation = new RenameOperation();
		operation.setClusterName(clusterName);
		return operation;
	}

	@Test
	public void aKindWithItsOwnHandlerUsesIt() {
		RecordingHandler<PartitionsClusterRepresentation> partitions = new RecordingHandler<>(PartitionsClusterRepresentation.class);
		RecordingHandler<ChildPartitions> child = new RecordingHandler<>(ChildPartitions.class);
		ManualOperationHandlers registry = new ManualOperationHandlers(Arrays.asList(partitions, child));

		registry.apply(rename("C1"), new ChildPartitions(), functionalityService);
		registry.apply(rename("C2"), new PartitionsClusterRepresentation(), functionalityService);

		assertThat(child.calls).containsExactly("apply C1 on ChildPartitions");
		assertThat(partitions.calls).containsExactly("apply C2 on PartitionsClusterRepresentation");
	}

	@Test
	public void aKindWithoutAHandlerFallsBackToItsSuperclasssHandler() {
		RecordingHandler<PartitionsClusterRepresentation> partitions = new RecordingHandler<>(PartitionsClusterRepresentation.class);
		ManualOperationHandlers registry = new ManualOperationHandlers(Collections.singletonList(partitions));

		registry.apply(rename("C1"), new ChildPartitions(), functionalityService);

		assertThat(partitions.calls).containsExactly("apply C1 on ChildPartitions");
	}

	@Test
	public void anOperationWithNoHandlerUpTheHierarchyIsRefused() {
		ManualOperationHandlers registry = new ManualOperationHandlers(Collections.singletonList(new RecordingHandler<>(ChildPartitions.class)));

		assertThatThrownBy(() -> registry.apply(rename("C1"), new PartitionsClusterRepresentation(), functionalityService))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("RenameOperation")
				.hasMessageContaining("PartitionsClusterRepresentation");
	}

	@Test
	public void twoHandlersForOnePairAreRefused() {
		List<RecordingHandler<PartitionsClusterRepresentation>> twins = Arrays.asList(
				new RecordingHandler<>(PartitionsClusterRepresentation.class), new RecordingHandler<>(PartitionsClusterRepresentation.class));

		assertThatThrownBy(() -> new ManualOperationHandlers(twins))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("RenameOperation");
	}

	@Test
	public void theCheckFailsWhenAnOperationHasNoHandlerForAKind() {
		ManualOperationHandlers registry = new ManualOperationHandlers(
				Collections.singletonList(new RecordingHandler<>(PartitionsClusterRepresentation.class)));

		assertThatThrownBy(() -> registry.verify(Arrays.asList(RenameOperation.class, MergeOperation.class), kinds(PartitionsClusterRepresentation.class)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("MergeOperation")
				.hasMessageContaining("PartitionsClusterRepresentation");
	}

	@Test
	public void theCheckAcceptsAKindCoveredByFallback() {
		ManualOperationHandlers registry = new ManualOperationHandlers(
				Collections.singletonList(new RecordingHandler<>(PartitionsClusterRepresentation.class)));

		assertThatCode(() -> registry.verify(Collections.singletonList(RenameOperation.class),
				kinds(PartitionsClusterRepresentation.class, ChildPartitions.class)))
				.doesNotThrowAnyException();
	}

	@Test
	public void theScannedHandlersCoverEveryManualOperationForEveryClusterRepresentationKind() {
		assertThat(SelfRegistration.types(ManualOperation.class)).containsExactlyInAnyOrder(
				FormClusterOperation.class, MergeOperation.class, RenameOperation.class, SplitOperation.class, TransferOperation.class);

		assertThatCode(
				() -> ManualOperationHandlers.scanned().verify(SelfRegistration.types(ManualOperation.class),
						SelfRegistration.types(ClusterRepresentation.class)))
				.doesNotThrowAnyException();
	}

	@SafeVarargs
	private static List<Class<? extends ClusterRepresentation>> kinds(Class<? extends ClusterRepresentation>... kinds) {
		return Arrays.asList(kinds);
	}
}
