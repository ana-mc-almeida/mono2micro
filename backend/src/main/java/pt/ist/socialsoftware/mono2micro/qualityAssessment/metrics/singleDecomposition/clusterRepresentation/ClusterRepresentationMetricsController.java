package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The endpoints for a cluster representation's metrics, which its own responses are sent without: the metrics each card shows, read for a whole
 * list of cards at once and brought up to date by Update Metrics (D-047), and the metrics of each cluster, which only the views' metric table
 * shows (D-044).
 */
@RestController
@RequestMapping(value = "/mono2micro")
public class ClusterRepresentationMetricsController {
	private static final Logger logger = LoggerFactory.getLogger(ClusterRepresentationMetricsController.class);

	@Autowired
	MetricsRecordService metricsRecordService;

	@Autowired
	ClusterRepresentationService clusterRepresentationService;

	/**
	 * The metrics of each of the cluster representations, by id, as their records hold them: an outdated one is shown as outdated, not recomputed,
	 * so the card can offer Update Metrics. The ids are the cards' own, each its chain's current position.
	 */
	@GetMapping(value = "/clusterRepresentations/metrics")
	public ResponseEntity<Map<String, ClusterRepresentationMetricsDto>> getClusterRepresentationsMetrics(
			@RequestParam List<String> ids
	) {
		logger.debug("getClusterRepresentationsMetrics");

		try {
			Map<String, ClusterRepresentationMetricsDto> metrics = new LinkedHashMap<>();
			for (String id : ids)
				metrics.put(id, new ClusterRepresentationMetricsDto(metricsRecordService.recordOf(id)));
			return new ResponseEntity<>(metrics, HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/**
	 * The Update Metrics button: the cluster representation's metrics, recomputed first if an edit left them outdated. A {@code POST}, as it saves
	 * what it computes (D-041, point 6).
	 */
	@PostMapping(value = "/clusterRepresentation/{clusterRepresentationId}/updateMetrics")
	public ResponseEntity<ClusterRepresentationMetricsDto> updateMetrics(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("updateMetrics");

		try {
			return new ResponseEntity<>(new ClusterRepresentationMetricsDto(metricsRecordService.upToDateMetricsOf(
					clusterRepresentationService.getClusterRepresentationById(clusterRepresentationId))), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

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
