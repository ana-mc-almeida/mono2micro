package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition;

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
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The metrics a card shows, read on their own (D-047): for a whole list of cards at once, and brought up to date by Update Metrics. */
@RestController
@RequestMapping(value = "/mono2micro")
public class ClusterRepresentationMetricsController {
	private static final Logger logger = LoggerFactory.getLogger(ClusterRepresentationMetricsController.class);

	@Autowired
	ClusterRepresentationService clusterRepresentationService;

	/**
	 * The metrics of each of the cluster representations, by id, as stored: an outdated one is shown as outdated, not recomputed, so the card can
	 * offer Update Metrics. The ids are the cards' own, each its chain's current position.
	 */
	@GetMapping(value = "/clusterRepresentations/metrics")
	public ResponseEntity<Map<String, ClusterRepresentationMetricsDto>> getClusterRepresentationsMetrics(
			@RequestParam List<String> ids
	) {
		logger.debug("getClusterRepresentationsMetrics");

		try {
			Map<String, ClusterRepresentationMetricsDto> metrics = new LinkedHashMap<>();
			for (String id : ids)
				metrics.put(id, dtoOf(clusterRepresentationService.getClusterRepresentationById(id)));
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
			return new ResponseEntity<>(dtoOf(clusterRepresentationService.updateClusterRepresentation(clusterRepresentationId)), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	private static ClusterRepresentationMetricsDto dtoOf(ClusterRepresentation clusterRepresentation) {
		return new ClusterRepresentationMetricsDto(clusterRepresentation.getMetrics(), clusterRepresentation.isOutdated());
	}
}
