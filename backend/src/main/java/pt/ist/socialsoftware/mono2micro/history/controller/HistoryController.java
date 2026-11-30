package pt.ist.socialsoftware.mono2micro.history.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.history.service.HistoryService;

import java.util.Map;

@RestController
@RequestMapping(value = "/mono2micro/history/{clusterRepresentationId}")
public class HistoryController {
	@Autowired
	HistoryService historyService;

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	private static final Logger logger = LoggerFactory.getLogger(HistoryController.class);

	@GetMapping(value = "/undoOperation")
	public ResponseEntity<HttpStatus> undoOperation(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("undoOperation");

		try {
			historyService.undoOperation(clusterRepresentationRepository.getById(clusterRepresentationId));
			return new ResponseEntity<>(HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/redoOperation")
	public ResponseEntity<HttpStatus> redoOperation(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("redoOperation");

		try {
			historyService.redoOperation(clusterRepresentationRepository.getById(clusterRepresentationId));
			return new ResponseEntity<>(HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/canUndoRedo")
	public ResponseEntity<Map<String, Boolean>> canUndoRedo(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("canUndoRedo");

		try {
			return new ResponseEntity<>(historyService.canUndoRedo(clusterRepresentationRepository.getById(clusterRepresentationId)), HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}
}