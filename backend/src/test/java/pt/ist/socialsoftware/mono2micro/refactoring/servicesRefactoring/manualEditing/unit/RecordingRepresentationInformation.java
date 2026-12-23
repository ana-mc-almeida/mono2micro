package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.unit;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation.ClusterRepresentationMetricCalculator;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * A {@link RepresentationInformation} that records the two hooks the operations call, and does
 * nothing else.
 *
 * <p>Every handler's {@code apply} ends by walking
 * {@code clusterRepresentation.getRepresentationInformations()} and calling either
 * {@code removeFunctionalitiesWithEntityIDs} or {@code renameClusterInFunctionalities}. Both are
 * <b>empty non-abstract</b> methods on the base class
 * {@code RepresentationInformation}, and only {@code AccessesInformation} overrides
 * them — {@code RepositoryInformation} and {@code StructureInformation} inherit the no-ops. So
 * the call site can be exercised by a subclass that records its arguments. What
 * {@code AccessesInformation} does with them is {@code ManualOperationCharacterizationTest}'s.
 *
 * <p>This is a <b>recorder, not a stand-in</b>: it captures what each operation reports
 * downstream and makes no attempt to reproduce {@code AccessesInformation}'s semantics of
 * deleting functionalities. What it pins is the contract
 * — which entity IDs each operation considers affected — and that contract is not uniform.
 * {@code TransferPartitionsHandler} reports the IDs it was <em>asked</em> to move, including
 * any it silently skipped, while merge and split report actual cluster membership.
 */
class RecordingRepresentationInformation extends RepresentationInformation {

	static final String RECORDING = "RECORDING";

	private final List<Set<Short>> removedEntityIDs = new ArrayList<>();
	private final List<String> renames = new ArrayList<>();

	@Override
	public void removeFunctionalitiesWithEntityIDs(Set<Short> elements, FunctionalityService functionalityService) {
		// Sorted and copied: the caller's set is built from live cluster state.
		removedEntityIDs.add(new TreeSet<>(elements));
	}

	@Override
	public void renameClusterInFunctionalities(String clusterName, String newName, FunctionalityService functionalityService) {
		renames.add(clusterName + " -> " + newName);
	}

	/** One entry per call, in call order. */
	List<Set<Short>> removedEntityIDs() {
		return removedEntityIDs;
	}

	/** One {@code "old -> new"} entry per call, in call order. */
	List<String> renames() {
		return renames;
	}

	/** The entity IDs of the single call the operations under test make. */
	Set<Short> onlyRemovedEntityIDs() {
		if (removedEntityIDs.size() != 1)
			throw new AssertionError("Expected exactly one call, got " + removedEntityIDs);
		return removedEntityIDs.get(0);
	}

	@Override
	public String getType() {
		return RECORDING;
	}

	@Override
	public void deleteProperties(GridFsService gridFsService, FunctionalityService functionalityService) {
	}

	@Override
	public void setup(ClusterRepresentation clusterRepresentation, GridFsService gridFsService, FunctionalityRepository functionalityRepository) {
	}

	@Override
	public void update(ClusterRepresentation clusterRepresentation, GridFsService gridFsService, FunctionalityRepository functionalityRepository) {
	}

	@Override
	public void snapshot(
			ClusterRepresentation snapshotClusterRepresentation,
			ClusterRepresentation clusterRepresentation,
			FunctionalityService functionalityService
	) {
	}

	@Override
	public List<ClusterRepresentationMetricCalculator> getClusterRepresentationMetrics() {
		return Collections.emptyList();
	}

	@Override
	public List<String> getParameters() {
		return Collections.emptyList();
	}

	@Override
	public String getEdgeWeights(ClusterRepresentation clusterRepresentation, GridFsService gridFsService) {
		return "{}";
	}

	@Override
	public String getSearchItems(ClusterRepresentation clusterRepresentation) {
		return "{}";
	}
}
