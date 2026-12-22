package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import java.util.Map;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;

/** What a card shows of its metrics record: the cluster representation's own metrics, and whether an edit left them outdated (D-047). */
public class ClusterRepresentationMetricsDto {
	private final Map<String, Object> metrics;
	private final boolean outdated;

	public ClusterRepresentationMetricsDto(MetricsRecord record) {
		this.metrics = record.getMetrics();
		this.outdated = record.isOutdated();
	}

	public Map<String, Object> getMetrics() {
		return metrics;
	}

	public boolean isOutdated() {
		return outdated;
	}
}
