package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.dto;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.MoJoFM;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.Purity;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDtoFactory;

public class DefaultComparisonToolResponse extends ComparisonToolResponse {
	/** Compares the two cluster representations, each shown as its card, with its metrics beside it (D-047). */
	public DefaultComparisonToolResponse(ClusterRepresentation clusterRepresentation1, ClusterRepresentation clusterRepresentation2) throws Exception {
		this.clusterRepresentation1 = ClusterRepresentationDtoFactory.getClusterRepresentationDto(clusterRepresentation1);
		this.clusterRepresentation1Metrics = clusterRepresentation1.getMetrics();
		this.clusterRepresentation2 = ClusterRepresentationDtoFactory.getClusterRepresentationDto(clusterRepresentation2);
		this.clusterRepresentation2Metrics = clusterRepresentation2.getMetrics();

		this.addAnalysis(new MoJoFM(clusterRepresentation1, clusterRepresentation2));
		this.addAnalysis(new Purity(clusterRepresentation1, clusterRepresentation2));
	}
}
