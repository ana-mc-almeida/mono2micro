package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation.ClusterRepresentationMetricCalculator;

import java.util.List;
import java.util.Set;

public abstract class RepresentationInformation {
	String clusterRepresentationId;

	public abstract String getType();

	public abstract void deleteProperties();

	public abstract void setup(ClusterRepresentation clusterRepresentation) throws Exception;

	public abstract void update(ClusterRepresentation clusterRepresentation) throws Exception;

	public abstract void snapshot(ClusterRepresentation snapshotClusterRepresentation, ClusterRepresentation clusterRepresentation) throws Exception;

	public abstract List<ClusterRepresentationMetricCalculator> getClusterRepresentationMetrics();

	public abstract List<String> getParameters();

	public void renameClusterInFunctionalities(String clusterName, String newName) {}

	public void removeFunctionalitiesWithEntityIDs(ClusterRepresentation clusterRepresentation, Set<Short> elements) {}

	public abstract String getEdgeWeights(ClusterRepresentation clusterRepresentation) throws Exception;

	public abstract String getSearchItems(ClusterRepresentation clusterRepresentation) throws Exception;

	public String getClusterRepresentationId() {
		return clusterRepresentationId;
	}

	public void setClusterRepresentationId(String clusterRepresentationId) {
		this.clusterRepresentationId = clusterRepresentationId;
	}
}
