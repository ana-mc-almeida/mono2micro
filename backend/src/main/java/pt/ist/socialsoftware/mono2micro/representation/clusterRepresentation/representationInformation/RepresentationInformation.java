package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation.ClusterRepresentationMetricCalculator;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.List;
import java.util.Set;

public abstract class RepresentationInformation {
	String clusterRepresentationId;

	public abstract String getType();

	public abstract void deleteProperties(GridFsService gridFsService, FunctionalityService functionalityService);

	public abstract void setup(
			ClusterRepresentation clusterRepresentation,
			GridFsService gridFsService,
			FunctionalityRepository functionalityRepository
	) throws Exception;

	public abstract void update(
			ClusterRepresentation clusterRepresentation,
			GridFsService gridFsService,
			FunctionalityRepository functionalityRepository
	) throws Exception;

	public abstract void snapshot(
			ClusterRepresentation snapshotClusterRepresentation,
			ClusterRepresentation clusterRepresentation,
			FunctionalityService functionalityService
	) throws Exception;

	public abstract List<ClusterRepresentationMetricCalculator> getClusterRepresentationMetrics();

	public abstract List<String> getParameters();

	public void renameClusterInFunctionalities(String clusterName, String newName, FunctionalityService functionalityService) {}

	public void removeFunctionalitiesWithEntityIDs(Set<Short> elements, FunctionalityService functionalityService) {}

	public abstract String getEdgeWeights(ClusterRepresentation clusterRepresentation, GridFsService gridFsService) throws Exception;

	public abstract String getSearchItems(ClusterRepresentation clusterRepresentation) throws Exception;

	public String getClusterRepresentationId() {
		return clusterRepresentationId;
	}

	public void setClusterRepresentationId(String clusterRepresentationId) {
		this.clusterRepresentationId = clusterRepresentationId;
	}
}
