package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.comparisonTool;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;

public class ComparisonToolResponseFactory {
	/** Compares the cluster representations of the two metrics records, each of which points to its own. */
	public static ComparisonToolResponse getComparisonToolResponse(
			MetricsRecord record1,
			MetricsRecord record2
	) throws Exception {
		// Compare two cluster representations based on their type
		switch (record1.getClusterRepresentation().getType() + record2.getClusterRepresentation().getType()) {
		default:
			return new DefaultComparisonToolResponse(record1, record2);
		}
	}
}
