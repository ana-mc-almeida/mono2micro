package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.RepositoryInformation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static pt.ist.socialsoftware.mono2micro.representation.domain.Representation.REPOSITORY_TYPE;

public class TSRMetricCalculator extends ClusterRepresentationMetricCalculator {
	public static final String TSR = "TSR"; // Team Size Reduction Ratio

	@Override
	public String getType() {
		return TSR;
	}

	@Override
	public Double calculateMetric(ClusterRepresentation clusterRepresentation, MetricsRecord record) {
		RepositoryInformation repositoryInformation = (RepositoryInformation) clusterRepresentation.getRepresentationInformationByType(REPOSITORY_TYPE);
		double authorsPerClusterSum = 0;
		double cpm;

		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			Set<String> contributorsInThisCluster = new HashSet<>();
			for (Element element : cluster.getElements()) {
				List<String> authorsFromId = repositoryInformation.getAuthorsFromId(element.getId());
				if (authorsFromId != null)
					contributorsInThisCluster.addAll(authorsFromId);
			}
			authorsPerClusterSum += contributorsInThisCluster.size();
		}
		cpm = authorsPerClusterSum / clusterRepresentation.getClusters().size();

		return BigDecimal.valueOf(cpm / repositoryInformation.getTotalAuthors())
				.setScale(3, RoundingMode.HALF_UP)
				.doubleValue();
	}
}
