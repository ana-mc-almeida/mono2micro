package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.characterization;

import org.springframework.test.util.ReflectionTestUtils;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordRepository;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.ChainEdit;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.ChainEditRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.EditingChainService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.Operation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.OperationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.SnapshotOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.SnapshotOperationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.representation.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationFixture;
import pt.ist.socialsoftware.mono2micro.softwareSystem.AvailabilityContexts;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;
import pt.ist.socialsoftware.mono2micro.fixtures.InMemoryGridFsService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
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
 * <p>The repositories the service reads are mocks backed by three maps, representations and
 * operations by id and metrics records by their representation's id, so a test can see what was
 * saved and what was deleted. A save stores the
 * object itself, not a copy, which is why "the input is unchanged" is checked on the object a
 * test holds. The software system holds no representation: a manual operation requires only its
 * input's kind. Deleting goes through the real {@code ClusterRepresentationService}, over the
 * same maps.
 */
final class ManualEditing {

	private final Map<String, ClusterRepresentation> representations = new LinkedHashMap<>();
	private final Map<String, Operation> operations = new LinkedHashMap<>();
	private final Map<String, MetricsRecord> metricsRecords = new LinkedHashMap<>();
	private final EditingChainService service = new EditingChainService();
	private final String rootId;

	/**
	 * The chain of {@code root}, whose metrics record is {@code rootMetrics}, as the algorithm run or the expert import saved it, and whose
	 * functionalities' redesigns {@code functionalityService} holds.
	 */
	ManualEditing(ClusterRepresentation root, MetricsRecord rootMetrics, FunctionalityService functionalityService) {
		this.rootId = root.getId();
		representations.put(rootId, root);
		metricsRecords.put(rootId, rootMetrics);

		ClusterRepresentationRepository clusterRepresentationRepository = mock(ClusterRepresentationRepository.class);
		doAnswer(invocation -> Optional.ofNullable(representations.get(invocation.<String>getArgument(0)))
				.orElseThrow(() -> new IllegalStateException("No cluster representation " + invocation.getArgument(0))))
				.when(clusterRepresentationRepository).getById(anyString());
		doAnswer(invocation -> {
			ClusterRepresentation representation = invocation.getArgument(0);
			representations.put(representation.getId(), representation);
			return representation;
		}).when(clusterRepresentationRepository).save(any());
		doAnswer(invocation -> representations.remove(invocation.<String>getArgument(0))).when(clusterRepresentationRepository).deleteById(anyString());

		OperationRepository operationRepository = mock(OperationRepository.class);
		doAnswer(invocation -> {
			Operation operation = invocation.getArgument(0);
			operations.put(operation.getId(), operation);
			return operation;
		}).when(operationRepository).save(any());
		doAnswer(invocation -> operations.remove(invocation.<String>getArgument(0))).when(operationRepository).deleteById(anyString());

		ChainEditRepository chainEditRepository = mock(ChainEditRepository.class);
		doAnswer(invocation -> edits().stream()
				.filter(operation -> operation.getOutput().getId().equals(invocation.getArgument(0)))
				.map(ManualOperation::getChainRootId)
				.findFirst().orElse(invocation.getArgument(0)))
				.when(chainEditRepository).rootIdOf(anyString());
		doAnswer(invocation -> edits().stream()
				.filter(operation -> invocation.<Collection<String>>getArgument(0).contains(operation.getChainRootId()))
				.map(operation -> new ChainEdit(operation.getId(), operation.getInput().getId(), operation.getOutput().getId(), operation.isUndone()))
				.collect(Collectors.toList()))
				.when(chainEditRepository).editsOfChains(any());
		doAnswer(invocation -> {
			ReflectionTestUtils.setField(operations.get(invocation.<String>getArgument(0)), "undone", invocation.<Boolean>getArgument(1));
			return null;
		}).when(chainEditRepository).setUndone(anyString(), anyBoolean());

		SnapshotOperationRepository snapshotOperationRepository = mock(SnapshotOperationRepository.class);
		doAnswer(invocation -> operations.values().removeIf(operation -> operation instanceof SnapshotOperation
				&& ((SnapshotOperation) operation).getOriginal().getId().equals(invocation.getArgument(0))))
				.when(snapshotOperationRepository).deleteByOriginal_Id(anyString());

		MetricsRecordRepository metricsRecordRepository = mock(MetricsRecordRepository.class);
		doAnswer(invocation -> Optional.ofNullable(metricsRecords.get(invocation.<String>getArgument(0))))
				.when(metricsRecordRepository).findByClusterRepresentation_Id(anyString());
		doAnswer(invocation -> {
			MetricsRecord record = invocation.getArgument(0);
			metricsRecords.put(record.getClusterRepresentation().getId(), record);
			return record;
		}).when(metricsRecordRepository).save(any());
		doAnswer(invocation -> metricsRecords.remove(invocation.<String>getArgument(0)))
				.when(metricsRecordRepository).deleteByClusterRepresentation_Id(anyString());

		MetricsRecordService metricsRecordService = new MetricsRecordService();
		ReflectionTestUtils.setField(metricsRecordService, "metricsRecordRepository", metricsRecordRepository);
		ReflectionTestUtils.setField(metricsRecordService, "clusterRepresentationRepository", clusterRepresentationRepository);

		ClusterRepresentationService clusterRepresentationService = new ClusterRepresentationService();
		ReflectionTestUtils.setField(clusterRepresentationService, "clusterRepresentationRepository", clusterRepresentationRepository);
		ReflectionTestUtils.setField(clusterRepresentationService, "metricsRecordService", metricsRecordService);
		ReflectionTestUtils.setField(clusterRepresentationService, "functionalityService", functionalityService);
		GridFsService gridFsService = new InMemoryGridFsService();
		ReflectionTestUtils.setField(clusterRepresentationService, "gridFsService", gridFsService);

		ReflectionTestUtils.setField(service, "clusterRepresentationRepository", clusterRepresentationRepository);
		ReflectionTestUtils.setField(service, "operationRepository", operationRepository);
		ReflectionTestUtils.setField(service, "chainEditRepository", chainEditRepository);
		ReflectionTestUtils.setField(service, "snapshotOperationRepository", snapshotOperationRepository);
		RepresentationRepository representationRepository = mock(RepresentationRepository.class);
		ReflectionTestUtils.setField(service, "representationRepository", representationRepository);
		ReflectionTestUtils.setField(service, "availabilityContexts", new AvailabilityContexts(representationRepository));
		ReflectionTestUtils.setField(service, "clusterRepresentationService", clusterRepresentationService);
		ReflectionTestUtils.setField(service, "metricsRecordService", metricsRecordService);
		ReflectionTestUtils.setField(service, "functionalityService", functionalityService);
		ReflectionTestUtils.setField(service, "gridFsService", gridFsService);
	}

	ManualEditing merge(String cluster1, String cluster2, String newName) {
		return apply(ManualOperationFixture.merge(cluster1, cluster2, newName));
	}

	/** {@code entities} is the comma-separated ID list the request carries, e.g. {@code "1,2"}. */
	ManualEditing split(String originalCluster, String newCluster, String entities) {
		return apply(ManualOperationFixture.split(originalCluster, newCluster, entities));
	}

	/** {@code entities} is the comma-separated ID list the request carries, e.g. {@code "1,2"}. */
	ManualEditing transfer(String fromCluster, String toCluster, String entities) {
		return apply(ManualOperationFixture.transfer(fromCluster, toCluster, entities));
	}

	ManualEditing rename(String clusterName, String newClusterName) {
		return apply(ManualOperationFixture.rename(clusterName, newClusterName));
	}

	/** {@code entities} maps each source cluster to the entity IDs taken from it. */
	ManualEditing formCluster(String newCluster, Map<String, List<Short>> entities) {
		return apply(ManualOperationFixture.formCluster(newCluster, entities));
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
		return service.canUndoRedo(rootId).get("undo");
	}

	boolean canRedo() {
		return service.canUndoRedo(rootId).get("redo");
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

	/** The metrics record stored for the representation, or null when none is. */
	MetricsRecord metricsOf(ClusterRepresentation representation) {
		return metricsRecords.get(representation.getId());
	}

	/** Every metrics record stored, by its representation's id. */
	Map<String, MetricsRecord> metricsRecords() {
		return metricsRecords;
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

	/** The edit made from the representation, if any. */
	private Optional<ManualOperation> editFrom(String representationId) {
		return atMostOne(edits().stream()
				.filter(operation -> operation.getInput().getId().equals(representationId))
				.collect(Collectors.toList()));
	}

	/** Every manual operation stored. */
	private List<ManualOperation> edits() {
		return operations.values().stream()
				.filter(ManualOperation.class::isInstance)
				.map(ManualOperation.class::cast)
				.collect(Collectors.toList());
	}

	/** Fails when more than one matches: a chain has at most one edit from each position (D-016). */
	private static <T> Optional<T> atMostOne(List<T> matches) {
		if (matches.size() > 1)
			throw new IllegalStateException("Expected at most one, found " + new ArrayList<>(matches));
		return matches.stream().findFirst();
	}
}
