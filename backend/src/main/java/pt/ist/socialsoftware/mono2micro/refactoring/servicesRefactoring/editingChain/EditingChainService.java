package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.feature.AvailabilityCheck;
import pt.ist.socialsoftware.mono2micro.feature.AvailabilityContext;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord;
import pt.ist.socialsoftware.mono2micro.feature.FeatureFamilies;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.OperationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.SnapshotOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.SnapshotOperationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.AlgorithmOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDtoFactory;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.similarity.repository.SimilarityRepository;
import pt.ist.socialsoftware.mono2micro.softwareSystem.domain.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Runs operations: it applies an operation to its input, saves the output and links it on the operation (D-012, D-016, D-018).
 *
 * <p>Manual operations make an <em>editing chain</em>: what the architect sees as one cluster representation is the chain of edits from its
 * root, the representation no manual operation produced. The chain is known by its root's id, which the cluster representation's card and the
 * view's address hold, and the view reads its <em>current position</em>, reached from the root by following the operations that are not undone.
 * Undo marks the operation that produced the current position as undone, and redo clears it; nothing is deleted. A new edit from a position
 * deletes the undone branch that starts there (D-016).
 *
 * <p>Every method that takes a representation's id accepts the id of any position of the chain, and acts on the chain.
 */
@Service
public class EditingChainService {

	@Autowired
	OperationRepository operationRepository;

	@Autowired
	SimilarityRepository similarityRepository;

	@Autowired
	RepresentationRepository representationRepository;

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	@Autowired
	ClusterRepresentationService clusterRepresentationService;

	@Autowired
	ManualOperationRepository manualOperationRepository;

	@Autowired
	SnapshotOperationRepository snapshotOperationRepository;

	@Autowired
	MetricsRecordService metricsRecordService;

	/** Every algorithm operation, offered or withheld for the Similarity, with what each failed: the derivation record (D-013). */
	public DerivationRecord getAvailableAlgorithmOperations(String similarityId) {
		Similarity similarity = similarityRepository.getById(similarityId);
		return AvailabilityCheck.derive(SelfRegistration.prototypes(AlgorithmOperation.class).values(),
				contextOf(similarity.getSoftwareSystem(), similarity));
	}

	/** Every manual operation, offered or withheld for the representation as input, with what each failed: the derivation record (D-013). */
	public DerivationRecord getAvailableManualOperations(String representationId) {
		Representation representation = representationRepository.getById(representationId);
		return AvailabilityCheck.derive(SelfRegistration.prototypes(ManualOperation.class).values(),
				contextOf(representation.getSoftwareSystem(), representation));
	}

	/**
	 * Runs {@code operation} on the Similarity and returns its saved output.
	 *
	 * @throws pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException
	 * if the operation is not available for the Similarity, before anything is computed (D-003)
	 */
	public ClusterRepresentation runAlgorithmOperation(String similarityId, AlgorithmOperation operation) throws Exception {
		return run(operation, similarityRepository.getById(similarityId));
	}

	/**
	 * Applies {@code operation} to {@code input}, then sets up and saves its output under a name its Similarity's other cluster representations do
	 * not use, with its metrics record, which keeps what the run measured itself (D-011), and saves the operation linked to it. {@code input} need
	 * not be saved yet: a recommendation's candidate may run on a new Similarity, which the set-up saves.
	 *
	 * @throws pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException
	 * if the operation is not available for {@code input}, before anything is computed (D-003); every run is checked here, so no caller can skip it
	 */
	public ClusterRepresentation run(AlgorithmOperation operation, Similarity input) throws Exception {
		AvailabilityCheck.requireAvailable(operation, contextOf(input.getSoftwareSystem(), input));
		ClusterRepresentation output = operation.apply(input);
		output.setName(uniqueName(output.getName(), clusterRepresentationRepository.findNamesBySimilarityId(input.getId())));
		clusterRepresentationService.setupClusterRepresentation(output, operation.measuredByTheRun());

		operation.setSimilarity(input);
		operation.setOutput(output);
		operationRepository.save(operation);
		return output;
	}

	/**
	 * Applies {@code operation} to the current position of the chain {@code representationId} belongs to, and saves its output, which becomes the
	 * new current position, with a copy of its input's metrics record (D-041). The undone branch that started at the old position is deleted after
	 * the edit is applied, so a refused edit leaves redo as it was, and before the output and the operation are saved, so the chain never holds two
	 * edits from one position. There is no transaction: if a save fails, redo is lost and the functionalities and redesigns the edit copied are left
	 * behind.
	 *
	 * @throws pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException
	 * if the operation is not available for the current position, before anything is copied (D-003)
	 */
	public ClusterRepresentation applyManualOperation(String representationId, ManualOperation operation) throws Exception {
		ClusterRepresentation input = currentPosition(representationId);
		AvailabilityCheck.requireAvailable(operation, contextOf(input.getSoftwareSystem(), input));
		MetricsRecord inputMetrics = metricsRecordService.recordOf(input.getId());
		ClusterRepresentation output = operation.apply(input);
		MetricsRecord outputMetrics = inputMetrics.copyFor(output);

		undoneFrom(input).ifPresent(this::deleteBranch);
		clusterRepresentationRepository.save(output);
		metricsRecordService.save(outputMetrics);
		operation.setInput(input);
		operation.setOutput(output);
		operation.setChainRootId(rootOf(input.getId()).getId());
		operationRepository.save(operation);
		return output;
	}

	/**
	 * Undoes the edit that produced the chain's current position, so its input is current again, and returns it.
	 *
	 * @throws IllegalStateException
	 * if the current position is the root
	 */
	public ClusterRepresentation undo(String representationId) {
		ManualOperation operation = producerOf(currentPosition(representationId))
				.orElseThrow(() -> new IllegalStateException("No more operations to undo"));
		operation.setUndone(true);
		operationRepository.save(operation);
		return operation.getInput();
	}

	/**
	 * Redoes the edit undone at the chain's current position, so its output is current again, and returns it.
	 *
	 * @throws IllegalStateException
	 * if no edit was undone there
	 */
	public ClusterRepresentation redo(String representationId) {
		ManualOperation operation = undoneFrom(currentPosition(representationId))
				.orElseThrow(() -> new IllegalStateException("No more operations to redo"));
		operation.setUndone(false);
		operationRepository.save(operation);
		return operation.getOutput();
	}

	/** Whether the chain's current position can be undone and redone, as {@code {"undo": bool, "redo": bool}}. */
	public Map<String, Boolean> canUndoRedo(String representationId) {
		ClusterRepresentation current = currentPosition(representationId);
		Map<String, Boolean> canUndoRedo = new HashMap<>();
		canUndoRedo.put("undo", producerOf(current).isPresent());
		canUndoRedo.put("redo", undoneFrom(current).isPresent());
		return canUndoRedo;
	}

	/**
	 * Copies the chain's current position, after recomputing what an edit left outdated, into a new cluster representation named
	 * "{@code <name> SNAPSHOT}", unique among its Similarity's, with a copy of its metrics record, Silhouette Score included (D-041), and returns
	 * the copy. The copy is the root of its own chain, and a {@link SnapshotOperation} links it to what it copied.
	 */
	public ClusterRepresentation snapshot(String representationId) throws Exception {
		ClusterRepresentation original = currentPosition(representationId);
		MetricsRecord originalMetrics = metricsRecordService.upToDateMetricsOf(original);
		SnapshotOperation operation = new SnapshotOperation();
		ClusterRepresentation copy = operation.apply(original);
		copy.setName(uniqueName(copy.getName(), clusterRepresentationRepository.findNamesBySimilarityId(original.getSimilarity().getId())));

		clusterRepresentationRepository.save(copy);
		metricsRecordService.save(originalMetrics.snapshotFor(copy));
		operation.setOriginal(original);
		operation.setOutput(copy);
		operationRepository.save(operation);
		return copy;
	}

	/**
	 * Deletes the chain whose root is {@code representationId}: every position on every branch, undone ones included, with the manual operations
	 * between them, their information blocks and their metrics records. The operation that produced the root goes with it. The snapshots taken of
	 * any position lose their operation but stay, each the root of its own chain.
	 *
	 * @throws IllegalArgumentException
	 * if {@code representationId} is not a chain's root
	 */
	public void deleteChain(String representationId) {
		ClusterRepresentation root = clusterRepresentationRepository.getById(representationId);
		if (producerOf(root).isPresent())
			throw new IllegalArgumentException("Cluster representation " + representationId + " is not the root of its editing chain.");
		manualOperationRepository.findByInput_Id(root.getId()).ifPresent(this::deleteBranch);
		snapshotOperationRepository.deleteByOriginal_Id(root.getId());
		clusterRepresentationService.deleteClusterRepresentation(root);
	}

	/**
	 * What the architect sees of {@code representations}: one card per editing chain among them, in the order their roots come. A card is the
	 * chain's current position, with its root's id as {@code chainId}, which stays the same across edits. A representation a manual operation
	 * produced gets no card of its own.
	 */
	public List<ClusterRepresentationDto> chainCards(List<ClusterRepresentation> representations) {
		List<ClusterRepresentationDto> cards = new ArrayList<>();
		for (ClusterRepresentation representation : representations)
			if (!producerOf(representation).isPresent()) {
				ClusterRepresentationDto card = ClusterRepresentationDtoFactory.getClusterRepresentationDto(currentPositionFrom(representation));
				card.setChainId(representation.getId());
				cards.add(card);
			}
		return cards;
	}

	/** The root of the chain {@code representationId} belongs to: the representation reached by walking back through the manual operations. */
	public ClusterRepresentation rootOf(String representationId) {
		ClusterRepresentation representation = clusterRepresentationRepository.getById(representationId);
		for (Optional<ManualOperation> producer = producerOf(representation); producer.isPresent(); producer = producerOf(representation))
			representation = producer.get().getInput();
		return representation;
	}

	/** The current position of the chain {@code representationId} belongs to: from its root, the end of the operations that are not undone. */
	public ClusterRepresentation currentPosition(String representationId) {
		return currentPositionFrom(rootOf(representationId));
	}

	/** Whether the representation was collected: no operation has it as output (D-016). Otherwise an operation produced it. */
	public boolean isCollected(Representation representation) {
		return !operationRepository.existsByOutput_Id(representation.getId());
	}

	/** {@code name}, or the first of "name(2)", "name(3)", … that is not among {@code taken}. */
	static String uniqueName(String name, Set<String> taken) {
		if (!taken.contains(name))
			return name;
		int i = 2;
		while (taken.contains(name + "(" + i + ")"))
			i++;
		return name + "(" + i + ")";
	}

	private ClusterRepresentation currentPositionFrom(ClusterRepresentation root) {
		ClusterRepresentation representation = root;
		for (Optional<ManualOperation> live = liveFrom(representation); live.isPresent(); live = liveFrom(representation))
			representation = live.get().getOutput();
		return representation;
	}

	/** The manual operation that produced the representation, if one did. An algorithm operation's output, or a snapshot, is a chain's root. */
	private Optional<ManualOperation> producerOf(ClusterRepresentation representation) {
		return operationRepository.findByOutput_Id(representation.getId())
				.filter(ManualOperation.class::isInstance)
				.map(ManualOperation.class::cast);
	}

	private Optional<ManualOperation> liveFrom(ClusterRepresentation representation) {
		return manualOperationRepository.findByInput_Id(representation.getId()).filter(operation -> !operation.isUndone());
	}

	private Optional<ManualOperation> undoneFrom(ClusterRepresentation representation) {
		return manualOperationRepository.findByInput_Id(representation.getId()).filter(ManualOperation::isUndone);
	}

	/**
	 * Deletes {@code operation}, its output with its metrics record, and every edit made from that output, recursively, with the snapshot operations
	 * taken of each output. Similarities and snapshot copies are kept (D-016).
	 */
	private void deleteBranch(ManualOperation operation) {
		ClusterRepresentation output = operation.getOutput();
		manualOperationRepository.findByInput_Id(output.getId()).ifPresent(this::deleteBranch);
		snapshotOperationRepository.deleteByOriginal_Id(output.getId());
		operationRepository.delete(operation);
		clusterRepresentationService.deleteClusterRepresentation(output);
	}

	/** The context of the software system, with {@code input} as input. */
	private AvailabilityContext contextOf(SoftwareSystem softwareSystem, Object input) {
		return FeatureFamilies.scanned().contextFor(representationRepository.findBySoftwareSystemId(softwareSystem.getId())).withInput(input);
	}
}
