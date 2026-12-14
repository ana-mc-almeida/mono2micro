package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;
import pt.ist.socialsoftware.mono2micro.utils.Utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CohesionMetricCalculator extends ClusterRepresentationMetricCalculator {
	public static final String COHESION = "Cohesion";

	@Override
	public String getType() {
		return COHESION;
	}

	@Override
	public Double calculateMetric(ClusterRepresentation clusterRepresentation, MetricsRecord record) {
		// It might be extended to adapt for other kinds of cluster representations without functionalities
		Map<String, List<Functionality>> clustersFunctionalities = Utils.getClustersFunctionalities(clusterRepresentation);
		return calculateMetric(clusterRepresentation, clustersFunctionalities, record);
	}

	public Double calculateMetric(ClusterRepresentation clusterRepresentation, Map<String, List<Functionality>> clustersFunctionalities, MetricsRecord record) {
		double totalCohesion = 0;

		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			List<Functionality> functionalitiesThatAccessThisCluster = clustersFunctionalities.get(cluster.getName());

			double clusterCohesion = 0;

			for (Functionality functionality : functionalitiesThatAccessThisCluster) {
				double numberEntitiesTouched = 0;

				Set<Short> functionalityEntities = functionality.getEntities().keySet();

				for (short entityID : functionalityEntities)
					if (cluster.containsElement(entityID))
						numberEntitiesTouched++;

				clusterCohesion += numberEntitiesTouched / cluster.getElements().size();
			}

			if (!functionalitiesThatAccessThisCluster.isEmpty())
				clusterCohesion /= functionalitiesThatAccessThisCluster.size();
			clusterCohesion = BigDecimal.valueOf(clusterCohesion).setScale(3, RoundingMode.HALF_UP).doubleValue();
			record.addClusterMetric(cluster.getName(), COHESION, clusterCohesion);
			totalCohesion += clusterCohesion;
		}

		int graphClustersAmount = clusterRepresentation.getClusters().size();

		return BigDecimal.valueOf(totalCohesion / graphClustersAmount)
				.setScale(3, RoundingMode.HALF_UP)
				.doubleValue();
	}
}