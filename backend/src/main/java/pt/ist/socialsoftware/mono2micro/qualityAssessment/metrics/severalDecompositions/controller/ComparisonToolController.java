package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.dto.ComparisonToolResponseFactory;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.dto.ComparisonToolResponse;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;

@RestController
@RequestMapping(value = "/mono2micro")
public class ComparisonToolController {
	private static final Logger logger = LoggerFactory.getLogger(ComparisonToolController.class);

	@Autowired
	ClusterRepresentationService clusterRepresentationService;

	@Autowired
	MetricsRecordService metricsRecordService;

	@PostMapping(value = "/comparison/{clusterRepresentation1Id}/{clusterRepresentation2Id}")
	public ResponseEntity<ComparisonToolResponse> getAnalysis(
			@PathVariable String clusterRepresentation1Id,
			@PathVariable String clusterRepresentation2Id
	) {
		logger.debug("getAnalysis");

		try {
			ClusterRepresentation clusterRepresentation1 = clusterRepresentationService.getClusterRepresentationById(clusterRepresentation1Id);
			ClusterRepresentation clusterRepresentation2 = clusterRepresentationService.getClusterRepresentationById(clusterRepresentation2Id);

			ComparisonToolResponse comparisonToolResponse = ComparisonToolResponseFactory.getComparisonToolResponse(
					clusterRepresentation1,
					metricsRecordService.upToDateMetricsOf(clusterRepresentation1),
					clusterRepresentation2,
					metricsRecordService.upToDateMetricsOf(clusterRepresentation2));
			return new ResponseEntity<>(comparisonToolResponse, HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}
}
