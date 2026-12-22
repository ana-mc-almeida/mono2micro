package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricCalculator;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;

public abstract class ClusterRepresentationMetricCalculator extends MetricCalculator {
	/**
	 * The cluster representation's metric. A calculator that also measures each cluster writes those values into {@code record}, which also holds
	 * the functionalities' metrics it may read.
	 */
	public abstract Object calculateMetric(ClusterRepresentation clusterRepresentation, MetricsRecord record);
}
