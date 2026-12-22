package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;

import java.util.Map;

/** Each cluster's metrics, which only the views' metric table shows, so the clusters themselves are sent without them (D-044). */
@RestController
@RequestMapping(value = "/mono2micro")
public class ClusterMetricsController {
	private static final Logger logger = LoggerFactory.getLogger(ClusterMetricsController.class);

	@Autowired
	MetricsRecordService metricsRecordService;

	/** The metrics of each of the cluster representation's clusters, by cluster name: {@link MetricsRecordService#clusterMetricsOf}. */
	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/clusterMetrics")
	public ResponseEntity<Map<String, Map<String, Object>>> getClusterMetrics(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("getClusterMetrics");

		try {
			return new ResponseEntity<>(metricsRecordService.clusterMetricsOf(clusterRepresentationId), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}
}
