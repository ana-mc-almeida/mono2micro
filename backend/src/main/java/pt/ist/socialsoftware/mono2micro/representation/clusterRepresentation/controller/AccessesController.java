package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.AccessesClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.utils.Utils;

import java.util.*;

@RestController
@RequestMapping(value = "/mono2micro")
public class AccessesController {
	private static final Logger logger = LoggerFactory.getLogger(AccessesController.class);

	@Autowired
	AccessesClusterRepresentationService accessesClusterRepresentationService;

	@GetMapping(value = "/accesses/{clusterRepresentationId}/getLocalTransactionsGraphForFunctionality")
	public ResponseEntity<Utils.GetSerializableLocalTransactionsGraphResult> getLocalTransactionsGraphForFunctionality(
			@PathVariable String clusterRepresentationId,
			@RequestParam String functionalityName
	) {
		logger.debug("getLocalTransactionsGraphForFunctionality");

		try {
			return new ResponseEntity<>(
					accessesClusterRepresentationService.getLocalTransactionGraphForFunctionality(clusterRepresentationId, functionalityName),
					HttpStatus.OK
			);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/accesses/{clusterRepresentationId}/getFunctionalitiesAndFunctionalitiesClusters")
	public ResponseEntity<Map<String, Object>> getFunctionalitiesAndFunctionalitiesClusters(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("getFunctionalitiesAndFunctionalitiesClusters");

		try {

			return new ResponseEntity<>(
					accessesClusterRepresentationService.getFunctionalitiesAndFunctionalitiesClusters(clusterRepresentationId),
					HttpStatus.OK
			);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/accesses/{clusterRepresentationId}/getClustersAndClustersFunctionalities")
	public ResponseEntity<Map<String, Object>> getClustersAndClustersFunctionalities(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("getClustersAndClustersFunctionalities");

		try {
			return new ResponseEntity<>(
					accessesClusterRepresentationService.getClustersAndClustersFunctionalities(clusterRepresentationId),
					HttpStatus.OK
			);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}
}