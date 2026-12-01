package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.MetricCalculator;

public abstract class ClusterRepresentationMetricCalculator extends MetricCalculator {
	public abstract Object calculateMetric(ClusterRepresentation clusterRepresentation);
}
