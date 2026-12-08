package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDtoFactory;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.operation.Operation;

import javax.management.openmbean.KeyAlreadyExistsException;
import javax.servlet.http.HttpServletResponse;
import java.nio.file.NoSuchFileException;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping(value = "/mono2micro")
public class ClusterRepresentationController {

	private static final Logger logger = LoggerFactory.getLogger(ClusterRepresentationController.class);

	@Autowired
	ClusterRepresentationService clusterRepresentationService;

	@PostMapping(value = "/similarity/{similarityId}/createExpertClusterRepresentation")
	public ResponseEntity<HttpStatus> createExpertClusterRepresentation(
			@PathVariable String similarityId,
			@RequestParam String expertName,
			@RequestParam Optional<MultipartFile> expertFile
	) {
		logger.debug("createExpertClusterRepresentation");

		try {
			clusterRepresentationService.createExpertClusterRepresentation(similarityId, expertName, expertFile);
			return new ResponseEntity<>(HttpStatus.OK);

		} catch (KeyAlreadyExistsException e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}")
	public ResponseEntity<ClusterRepresentationDto> getClusterRepresentation(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("getClusterRepresentation");

		try {
			return new ResponseEntity<>(
					ClusterRepresentationDtoFactory
							.getClusterRepresentationDto(clusterRepresentationService.getClusterRepresentationById(clusterRepresentationId)),
					HttpStatus.OK
			);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/getClusters")
	public ResponseEntity<Map<String, Cluster>> getClusters(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("getClusters");

		try {
			return new ResponseEntity<>(clusterRepresentationService.getClusterRepresentationById(clusterRepresentationId).getClusters(), HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/export")
	public void exportClusterRepresentation(
			HttpServletResponse response,
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("exportClusterRepresentation");

		try {
			response.setHeader("Content-Disposition", "attachment; filename=m2m_decomposition_data.zip");
			response.setContentType("application/zip");
			clusterRepresentationService.exportClusterRepresentationToContextMapper(clusterRepresentationId, new ZipOutputStream(response.getOutputStream()));
			response.setStatus(HttpServletResponse.SC_OK);
			response.flushBuffer();

		} catch (NoSuchFileException e) {
			e.printStackTrace();
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
		} catch (Exception e) {
			e.printStackTrace();
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
		}
	}

	/** The graph layout saved for this cluster representation, or 404 when none was (D-016). */
	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/graphLayout")
	public ResponseEntity<String> getGraphLayout(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("getGraphLayout");

		try {
			String graphLayout = clusterRepresentationService.getGraphLayout(clusterRepresentationId);
			if (graphLayout == null)
				return new ResponseEntity<>(HttpStatus.NOT_FOUND);
			return new ResponseEntity<>(graphLayout, HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** Saves the graph layout of this cluster representation, replacing the one it had. */
	@PutMapping(value = "/clusterRepresentation/{clusterRepresentationId}/graphLayout")
	public ResponseEntity<HttpStatus> saveGraphLayout(
			@PathVariable String clusterRepresentationId,
			@RequestBody String graphLayout
	) {
		logger.debug("saveGraphLayout");

		try {
			clusterRepresentationService.saveGraphLayout(clusterRepresentationId, graphLayout);
			return new ResponseEntity<>(HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/**
	 * Applies one manual operation, whichever it is: the body's {@code type} picks the {@link Operation} subclass, and the operation finds its
	 * handler (D-014), so a new manual operation needs no endpoint of its own.
	 */
	@PostMapping(value = "/clusterRepresentation/{clusterRepresentationId}/operations")
	public ResponseEntity<Map<String, Cluster>> applyOperation(
			@PathVariable String clusterRepresentationId,
			@RequestBody Operation operation
	) {
		logger.debug("applyOperation {}", operation.getOperationType());
		try {
			clusterRepresentationService.applyOperation(clusterRepresentationId, operation);
			return new ResponseEntity<>(HttpStatus.OK);

		} catch (KeyAlreadyExistsException e) {
			return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/snapshotClusterRepresentation")
	public ResponseEntity<HttpStatus> snapshotClusterRepresentation(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("snapshotClusterRepresentation");

		try {
			clusterRepresentationService.snapshotClusterRepresentation(clusterRepresentationId);
			return new ResponseEntity<>(HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/{representationInfo}/getEdgeWeights")
	public ResponseEntity<String> getEdgeWeights(
			@PathVariable String clusterRepresentationId,
			@PathVariable String representationInfo
	) {
		logger.debug("getEdgeWeights");

		try {
			return new ResponseEntity<>(clusterRepresentationService.getEdgeWeights(clusterRepresentationId, representationInfo), HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/{representationInfo}/getSearchItems")
	public ResponseEntity<String> getSearchItems(
			@PathVariable String clusterRepresentationId,
			@PathVariable String representationInfo
	) {
		logger.debug("getSearchItems");

		try {
			return new ResponseEntity<>(clusterRepresentationService.getSearchItems(clusterRepresentationId, representationInfo), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/update")
	public ResponseEntity<ClusterRepresentationDto> update(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("update");

		try {
			return new ResponseEntity<>(ClusterRepresentationDtoFactory.getClusterRepresentationDto(
					clusterRepresentationService.updateClusterRepresentation(clusterRepresentationId)), HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}
}