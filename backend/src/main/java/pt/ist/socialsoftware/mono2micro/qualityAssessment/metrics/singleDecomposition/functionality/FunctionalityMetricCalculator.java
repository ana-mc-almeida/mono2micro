package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.functionality;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.Functionality;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricCalculator;

public abstract class FunctionalityMetricCalculator extends MetricCalculator {
	public abstract Object calculateMetric(
			AccessesInformation accessesInformation,
			ClusterRepresentation clusterRepresentation,
			Functionality functionality
	) throws Exception;
}
