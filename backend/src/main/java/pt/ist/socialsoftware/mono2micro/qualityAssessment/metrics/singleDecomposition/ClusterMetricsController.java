package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;

import java.util.HashMap;
import java.util.Map;

/** Each cluster's metrics, which only the views' metric table shows, so it reads them here on their own (D-044). */
@RestController
@RequestMapping(value = "/mono2micro")
public class ClusterMetricsController {
	private static final Logger logger = LoggerFactory.getLogger(ClusterMetricsController.class);

	@Autowired
	ClusterRepresentationService clusterRepresentationService;

	/** The metrics of each of the cluster representation's clusters, by cluster name, recalculated first if an edit made them outdated. */
	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/clusterMetrics")
	public ResponseEntity<Map<String, Map<String, Object>>> getClusterMetrics(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("getClusterMetrics");

		try {
			ClusterRepresentation clusterRepresentation = clusterRepresentationService.updateClusterRepresentation(clusterRepresentationId);
			Map<String, Map<String, Object>> clusterMetrics = new HashMap<>();
			for (Cluster cluster : clusterRepresentation.getClusters().values())
				clusterMetrics.put(cluster.getName(), cluster.getMetrics());
			return new ResponseEntity<>(clusterMetrics, HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}
}
