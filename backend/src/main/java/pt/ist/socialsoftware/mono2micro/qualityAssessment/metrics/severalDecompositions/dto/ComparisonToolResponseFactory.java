package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.dto;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;

public class ComparisonToolResponseFactory {
	public static ComparisonToolResponse getComparisonToolResponse(
			ClusterRepresentation clusterRepresentation1,
			MetricsRecord record1,
			ClusterRepresentation clusterRepresentation2,
			MetricsRecord record2
	) throws Exception {
		switch (clusterRepresentation1.getType() + clusterRepresentation2.getType()) { // Compare two cluster representations based on their type
		default:
			return new DefaultComparisonToolResponse(clusterRepresentation1, record1, clusterRepresentation2, record2);
		}
	}
}
