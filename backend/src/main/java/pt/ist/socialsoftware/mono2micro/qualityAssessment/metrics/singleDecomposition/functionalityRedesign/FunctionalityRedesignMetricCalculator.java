package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.functionalityRedesign;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.Functionality;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRedesign;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricCalculator;

public abstract class FunctionalityRedesignMetricCalculator extends MetricCalculator {
	public abstract Object calculateMetric(
			ClusterRepresentation clusterRepresentation,
			AccessesInformation info,
			Functionality functionality,
			FunctionalityRedesign functionalityRedesign) throws Exception;
}
