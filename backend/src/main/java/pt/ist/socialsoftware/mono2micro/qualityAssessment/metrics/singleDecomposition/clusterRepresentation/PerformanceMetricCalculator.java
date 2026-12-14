package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static pt.ist.socialsoftware.mono2micro.representation.domain.Representation.ACCESSES_TYPE;

public class PerformanceMetricCalculator extends ClusterRepresentationMetricCalculator { // the average of the number of hops between clusters for all traces
	public static final String PERFORMANCE = "Performance";

	@Override
	public String getType() {
		return PERFORMANCE;
	}

	@Override
	public Double calculateMetric(ClusterRepresentation clusterRepresentation, MetricsRecord record) {
		AccessesInformation accessesInformation = (AccessesInformation) clusterRepresentation.getRepresentationInformationByType(ACCESSES_TYPE);
		double performance = 0;

		for (Functionality functionality : accessesInformation.getFunctionalities().values()) {
			Double performanceMetric = (Double) record.functionalityMetric(functionality.getName(), PERFORMANCE);
			performance += performanceMetric;
		}

		int graphFunctionalitiesAmount = accessesInformation.getFunctionalities().size();

		return BigDecimal.valueOf(performance / graphFunctionalitiesAmount)
				.setScale(3, RoundingMode.HALF_UP)
				.doubleValue();
	}
}