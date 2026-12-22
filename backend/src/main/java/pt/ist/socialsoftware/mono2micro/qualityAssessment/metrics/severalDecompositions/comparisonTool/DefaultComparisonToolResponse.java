package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.comparisonTool;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationDtoFactory;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.MoJoFM;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.Purity;

public class DefaultComparisonToolResponse extends ComparisonToolResponse {
	/**
	 * Compares the cluster representations of the two metrics records, each shown as its card, with its record's metrics beside it (D-047). Each
	 * record points to its own cluster representation, so the two cannot be paired with the wrong record.
	 */
	public DefaultComparisonToolResponse(MetricsRecord record1, MetricsRecord record2) throws Exception {
		ClusterRepresentation clusterRepresentation1 = record1.getClusterRepresentation();
		ClusterRepresentation clusterRepresentation2 = record2.getClusterRepresentation();

		this.clusterRepresentation1 = ClusterRepresentationDtoFactory.getClusterRepresentationDto(clusterRepresentation1);
		this.clusterRepresentation1Metrics = record1.getMetrics();
		this.clusterRepresentation2 = ClusterRepresentationDtoFactory.getClusterRepresentationDto(clusterRepresentation2);
		this.clusterRepresentation2Metrics = record2.getMetrics();

		this.addAnalysis(new MoJoFM(clusterRepresentation1, clusterRepresentation2));
		this.addAnalysis(new Purity(clusterRepresentation1, clusterRepresentation2));
	}
}
