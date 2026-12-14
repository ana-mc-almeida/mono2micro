package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;

public class CouplingMetricCalculator extends ClusterRepresentationMetricCalculator {
	public static final String COUPLING = "Coupling";

	@Override
	public String getType() {
		return COUPLING;
	}

	@Override
	public Double calculateMetric(ClusterRepresentation clusterRepresentation, MetricsRecord record) {
		int graphClustersAmount = clusterRepresentation.getClusters().size();
		double coupling = 0;

		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			PartitionCluster partitionCluster = (PartitionCluster) cluster;
			double clusterCoupling = 0;
			Map<String, Set<Short>> couplingDependencies = partitionCluster.getCouplingDependencies();

			for (Map.Entry<String, Set<Short>> entry : couplingDependencies.entrySet())
				clusterCoupling += (double) entry.getValue().size() / clusterRepresentation.getCluster(entry.getKey()).getElements().size();

			clusterCoupling = graphClustersAmount == 1 ? 0 : clusterCoupling / (graphClustersAmount - 1);
			clusterCoupling = BigDecimal.valueOf(clusterCoupling)
					.setScale(3, RoundingMode.HALF_UP)
					.doubleValue();

			record.addClusterMetric(partitionCluster.getName(), COUPLING, clusterCoupling);

			coupling += clusterCoupling;
		}

		return BigDecimal.valueOf(coupling / graphClustersAmount)
				.setScale(3, RoundingMode.HALF_UP)
				.doubleValue();
	}
}
