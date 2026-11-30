package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;

public abstract class Analysis {
	public abstract String getType();

	public abstract void analyse(
			ClusterRepresentation clusterRepresentation1,
			ClusterRepresentation clusterRepresentation2
	) throws Exception;
}
