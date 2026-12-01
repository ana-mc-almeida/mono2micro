package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.dto;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.MoJoFM;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.Purity;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDtoFactory;

public class DefaultComparisonToolResponse extends ComparisonToolResponse {
	public DefaultComparisonToolResponse(ClusterRepresentation clusterRepresentation1, ClusterRepresentation clusterRepresentation2) throws Exception {
		this.clusterRepresentation1 = ClusterRepresentationDtoFactory.getClusterRepresentationDto(clusterRepresentation1);
		this.clusterRepresentation2 = ClusterRepresentationDtoFactory.getClusterRepresentationDto(clusterRepresentation2);

		this.addAnalysis(new MoJoFM(clusterRepresentation1, clusterRepresentation2));
		this.addAnalysis(new Purity(clusterRepresentation1, clusterRepresentation2));
	}
}
