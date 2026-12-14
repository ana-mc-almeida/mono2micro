package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;
import pt.ist.socialsoftware.mono2micro.utils.Utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

import static pt.ist.socialsoftware.mono2micro.representation.domain.Representation.ACCESSES_TYPE;

public class ComplexityMetricCalculator extends ClusterRepresentationMetricCalculator {
	public static final String COMPLEXITY = "Complexity";

	@Override
	public String getType() {
		return COMPLEXITY;
	}

	@Override
	public Double calculateMetric(ClusterRepresentation clusterRepresentation, MetricsRecord record) {
		Map<String, List<Functionality>> clustersFunctionalities = Utils.getClustersFunctionalities(clusterRepresentation);
		return calculateMetric(clusterRepresentation, clustersFunctionalities, record);
	}

	public static Double calculateMetric(ClusterRepresentation clusterRepresentation, Map<String, List<Functionality>> clustersFunctionalities,
			MetricsRecord record) {
		AccessesInformation accessesInformation = (AccessesInformation) clusterRepresentation.getRepresentationInformationByType(ACCESSES_TYPE);
		double complexity;

		// Set cluster complexity
		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			List<Functionality> functionalitiesThatAccessThisCluster = clustersFunctionalities.get(cluster.getName());

			complexity = 0;

			for (Functionality functionality : functionalitiesThatAccessThisCluster) {
				Object complexityMetric = record.functionalityMetric(functionality.getName(), COMPLEXITY);
				complexity += (Double) complexityMetric;
			}

			if (!functionalitiesThatAccessThisCluster.isEmpty())
				complexity /= functionalitiesThatAccessThisCluster.size();
			complexity = BigDecimal.valueOf(complexity).setScale(3, RoundingMode.HALF_UP).doubleValue();

			record.addClusterMetric(cluster.getName(), COMPLEXITY, complexity);
		}

		// Return overall complexity
		complexity = 0;

		for (Functionality functionality : accessesInformation.getFunctionalities().values()) {
			Double complexityMetric = (Double) record.functionalityMetric(functionality.getName(), COMPLEXITY);
			complexity += complexityMetric;
		}

		return BigDecimal.valueOf(complexity / accessesInformation.getFunctionalities().size())
				.setScale(3, RoundingMode.HALF_UP)
				.doubleValue();
	}
}
