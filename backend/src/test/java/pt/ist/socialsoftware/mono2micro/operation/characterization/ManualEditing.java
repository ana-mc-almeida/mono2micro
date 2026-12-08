package pt.ist.socialsoftware.mono2micro.operation.characterization;

import org.springframework.test.util.ReflectionTestUtils;
import pt.ist.socialsoftware.mono2micro.history.service.HistoryService;
import pt.ist.socialsoftware.mono2micro.operation.formCluster.FormClusterOperation;
import pt.ist.socialsoftware.mono2micro.operation.merge.MergeOperation;
import pt.ist.socialsoftware.mono2micro.operation.rename.RenameOperation;
import pt.ist.socialsoftware.mono2micro.operation.split.SplitOperation;
import pt.ist.socialsoftware.mono2micro.operation.transfer.TransferOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.EditingChainService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.ManualOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.ManualOperationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.Operation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.OperationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.SnapshotOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.SnapshotOperationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

/**
 * The architect's side of a manual edit: the five operation requests, undo, redo, and where the
 * editing chain stands, issued the way the REST controller issues them, to the
 * {@link EditingChainService} methods it calls, for the chain of one root cluster representation.
 *
 * <p>Each request is the {@code *Operation} the controller binds from JSON, so a test written
 * against this says what an edit does to a cluster representation and never which class did it.
 * Tickets 05, 11 and 12 replaced the code behind these calls (the double dispatch, then the whole
 * {@code History}), and the tests built on this are how they showed that nothing changed but what
 * D-023 allows. When the entry points move, this class is the one place to follow them.
 *
 * <p>The repositories the service reads are mocks backed by two maps, representations and
 * operations by id, so a test can see what was saved and what was deleted. A save stores the
 * object itself, not a copy, which is why "the input is unchanged" is checked on the object a
 * test holds. The software system holds no representation: a manual operation requires only its
 * input's kind. Deleting goes through the real {@code ClusterRepresentationService}, over the
 * same maps; the root has no {@code History} to delete, so its service is a mock.
 */
final class ManualEditing {

	private final Map<String, ClusterRepresentation> representations = new LinkedHashMap<>();
	private final Map<String, Operation> operations = new LinkedHashMap<>();
	private final EditingChainService service = new EditingChainService();
	private final String rootId;

	ManualEditing(ClusterRepresentation root) {
		this.rootId = root.getId();
		representations.put(rootId, root);

		ClusterRepresentationRepository clusterRepresentationRepository = mock(ClusterRepresentationRepository.class);
		doAnswer(invocation -> Optional.ofNullable(representations.get(invocation.<String>getArgument(0)))
				.orElseThrow(() -> new IllegalStateException("No cluster representation " + invocation.getArgument(0))))
				.when(clusterRepresentationRepository).getById(anyString());
		doAnswer(invocation -> {
			ClusterRepresentation representation = invocation.getArgument(0);
			representations.put(representation.getId(), representation);
			return representation;
		}).when(clusterRepresentationRepository).save(any());
		doAnswer(invocation -> representations.remove(invocation.<ClusterRepresentation>getArgument(0).getId()))
				.when(clusterRepresentationRepository).delete(any());
		doAnswer(invocation -> representations.remove(invocation.<String>getArgument(0))).when(clusterRepresentationRepository).deleteById(anyString());

		OperationRepository operationRepository = mock(OperationRepository.class);
		doAnswer(invocation -> {
			Operation operation = invocation.getArgument(0);
			operations.put(operation.getId(), operation);
			return operation;
		}).when(operationRepository).save(any());
		doAnswer(invocation -> operations.remove(invocation.<Operation>getArgument(0).getId())).when(operationRepository).delete(any());
		doAnswer(invocation -> atMostOne(operations.values().stream()
				.filter(operation -> operation.getOutput() != null && operation.getOutput().getId().equals(invocation.getArgument(0)))
				.collect(Collectors.toList())))
				.when(operationRepository).findByOutput_Id(anyString());

		ManualOperationRepository manualOperationRepository = mock(ManualOperationRepository.class);
		doAnswer(invocation -> editFrom(invocation.<String>getArgument(0))).when(manualOperationRepository).findByInput_Id(anyString());

		SnapshotOperationRepository snapshotOperationRepository = mock(SnapshotOperationRepository.class);
		doAnswer(invocation -> operations.values().removeIf(operation -> operation instanceof SnapshotOperation
				&& ((SnapshotOperation) operation).getOriginal().getId().equals(invocation.getArgument(0))))
				.when(snapshotOperationRepository).deleteByOriginal_Id(anyString());

		ClusterRepresentationService clusterRepresentationService = new ClusterRepresentationService();
		ReflectionTestUtils.setField(clusterRepresentationService, "clusterRepresentationRepository", clusterRepresentationRepository);
		ReflectionTestUtils.setField(clusterRepresentationService, "historyService", mock(HistoryService.class));

		ReflectionTestUtils.setField(service, "clusterRepresentationRepository", clusterRepresentationRepository);
		ReflectionTestUtils.setField(service, "operationRepository", operationRepository);
		ReflectionTestUtils.setField(service, "manualOperationRepository", manualOperationRepository);
		ReflectionTestUtils.setField(service, "snapshotOperationRepository", snapshotOperationRepository);
		ReflectionTestUtils.setField(service, "representationRepository", mock(RepresentationRepository.class));
		ReflectionTestUtils.setField(service, "clusterRepresentationService", clusterRepresentationService);
	}

	ManualEditing merge(String cluster1, String cluster2, String newName) {
		MergeOperation request = new MergeOperation();
		request.setCluster1Name(cluster1);
		request.setCluster2Name(cluster2);
		request.setNewName(newName);
		return apply(request);
	}

	/** {@code entities} is the comma-separated ID list the request carries, e.g. {@code "1,2"}. */
	ManualEditing split(String originalCluster, String newCluster, String entities) {
		SplitOperation request = new SplitOperation();
		request.setOriginalCluster(originalCluster);
		request.setNewCluster(newCluster);
		request.setEntities(entities);
		return apply(request);
	}

	/** {@code entities} is the comma-separated ID list the request carries, e.g. {@code "1,2"}. */
	ManualEditing transfer(String fromCluster, String toCluster, String entities) {
		TransferOperation request = new TransferOperation();
		request.setFromCluster(fromCluster);
		request.setToCluster(toCluster);
		request.setEntities(entities);
		return apply(request);
	}

	ManualEditing rename(String clusterName, String newClusterName) {
		RenameOperation request = new RenameOperation();
		request.setClusterName(clusterName);
		request.setNewClusterName(newClusterName);
		return apply(request);
	}

	/** {@code entities} maps each source cluster to the entity IDs taken from it. */
	ManualEditing formCluster(String newCluster, Map<String, List<Short>> entities) {
		FormClusterOperation request = new FormClusterOperation();
		request.setNewCluster(newCluster);
		request.setEntities(entities);
		return apply(request);
	}

	ManualEditing undo() {
		service.undo(rootId);
		return this;
	}

	ManualEditing redo() {
		service.redo(rootId);
		return this;
	}

	/** Takes a snapshot of the chain's current position, as the Snapshot button does, and returns the copy. */
	ClusterRepresentation snapshot() {
		try {
			return service.snapshot(rootId);
		} catch (RuntimeException e) {
			throw e;
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	/** Deletes the chain, as the card's delete button does with the root's id. */
	void deleteChain() {
		deleteChain(rootId);
	}

	/** Deletes the chain {@code representationId} is the root of, or refuses to. */
	void deleteChain(String representationId) {
		service.deleteChain(representationId);
	}

	/** The representation the architect sees: the chain's current position. */
	ClusterRepresentation current() {
		return service.currentPosition(rootId);
	}

	/** How many edits are applied: those from the root up to the first undone one. 0 before the first, and after undoing them all. */
	int position() {
		int applied = 0;
		for (ManualOperation operation : chain()) {
			if (operation.isUndone())
				break;
			applied++;
		}
		return applied;
	}

	/** How many edits can be reached by redo from the root, the applied ones included. */
	int reachable() {
		return chain().size();
	}

	boolean canUndo() {
		return service.canUndo(rootId);
	}

	boolean canRedo() {
		return service.canRedo(rootId);
	}

	/** The root of the chain {@code representationId} belongs to. */
	ClusterRepresentation rootOf(String representationId) {
		return service.rootOf(representationId);
	}

	/** The current position of the chain {@code representationId} belongs to. */
	ClusterRepresentation currentPositionOf(String representationId) {
		return service.currentPosition(representationId);
	}

	/** Every cluster representation stored, the root included. */
	Collection<ClusterRepresentation> representations() {
		return representations.values();
	}

	/** Every operation stored. */
	Collection<Operation> operations() {
		return operations.values();
	}

	private ManualEditing apply(ManualOperation request) {
		try {
			service.applyManualOperation(rootId, request);
		} catch (RuntimeException e) {
			throw e;
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
		return this;
	}

	/** The edits from the root, in order: each one's input is the previous one's output. */
	private List<ManualOperation> chain() {
		List<ManualOperation> chain = new ArrayList<>();
		for (Optional<ManualOperation> next = editFrom(rootId); next.isPresent(); next = editFrom(next.get().getOutput().getId()))
			chain.add(next.get());
		return chain;
	}

	/** The edit made from the representation, if any: what the mocked {@code ManualOperationRepository.findByInput_Id} returns too. */
	private Optional<ManualOperation> editFrom(String representationId) {
		return atMostOne(operations.values().stream()
				.filter(ManualOperation.class::isInstance)
				.map(ManualOperation.class::cast)
				.filter(operation -> operation.getInput().getId().equals(representationId))
				.collect(Collectors.toList()));
	}

	/** What a Spring Data query returning {@code Optional} does: fail when more than one matches. */
	private static <T> Optional<T> atMostOne(List<T> matches) {
		if (matches.size() > 1)
			throw new IllegalStateException("Expected at most one, found " + new ArrayList<>(matches));
		return matches.stream().findFirst();
	}
}
