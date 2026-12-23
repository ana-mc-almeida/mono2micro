package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord;
import pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.AlgorithmOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationDtoFactory;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityService;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystemService;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.List;
import java.util.Map;

/**
 * The editing chain's endpoints: the cards that show each chain, the algorithm operations that start one, manual operations, undo and redo, the
 * snapshot, and deleting a chain. A chain is addressed by the id of any of its positions, its root's as the card's {@code chainId} holds it; edit,
 * undo and redo answer with the new current position, whose id the view reads with.
 *
 * <p>They live here, not beside the cluster representation's, the Similarity's and the software system's other endpoints, because what they answer
 * is about chains, and because {@code representation/} (D-016) and {@code domainKnowledge/} (D-054) never import {@code servicesRefactoring/}.
 */
@RestController
@RequestMapping(value = "/mono2micro")
public class EditingChainController {

	private static final Logger logger = LoggerFactory.getLogger(EditingChainController.class);

	@Autowired
	EditingChainService editingChainService;

	@Autowired
	SimilarityService similarityService;

	@Autowired
	SoftwareSystemService softwareSystemService;

	/**
	 * The cluster representations measured with the Similarity, those its operations produced and those imported with it (D-015): one card per
	 * editing chain, its current position under its root's id.
	 */
	@GetMapping(value = "/similarities/{similarityId}/clusterRepresentations")
	public ResponseEntity<List<ClusterRepresentationDto>> getClusterRepresentations(
			@PathVariable String similarityId
	) {
		logger.debug("getClusterRepresentations");

		try {
			return new ResponseEntity<>(
					editingChainService.chainCards(similarityService.getClusterRepresentations(similarityId)),
					HttpStatus.OK
			);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** The software system's cluster representations, whatever Similarity measured them: one card per editing chain, as for a Similarity. */
	@GetMapping(value = "/softwareSystems/{softwareSystemId}/getSoftwareSystemClusterRepresentations")
	public ResponseEntity<List<ClusterRepresentationDto>> getSoftwareSystemClusterRepresentations(
			@PathVariable String softwareSystemId
	) {
		logger.debug("getSoftwareSystemClusterRepresentations");

		try {
			return new ResponseEntity<>(editingChainService.chainCards(softwareSystemService.getClusterRepresentations(softwareSystemId)), HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** Every manual operation, offered or withheld for the representation as input: the derivation record (D-013). */
	@GetMapping(value = "/representations/{representationId}/operations/available")
	public ResponseEntity<DerivationRecord> getAvailableManualOperations(
			@PathVariable String representationId
	) {
		logger.debug("getAvailableManualOperations");

		try {
			return new ResponseEntity<>(editingChainService.getAvailableManualOperations(representationId), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** Every algorithm operation, offered or withheld for the Similarity, with what each failed: the derivation record (D-013). */
	@GetMapping(value = "/similarities/{similarityId}/operations/available")
	public ResponseEntity<DerivationRecord> getAvailableOperations(
			@PathVariable String similarityId
	) {
		logger.debug("getAvailableOperations");

		try {
			return new ResponseEntity<>(editingChainService.getAvailableAlgorithmOperations(similarityId), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/**
	 * Runs an algorithm operation on the Similarity and returns its output. The body's {@code type} picks the operation, found by self-registration,
	 * so a new algorithm needs no endpoint of its own. An operation the Similarity does not offer is rejected with 422 before anything is computed
	 * (D-003, D-013).
	 */
	@PostMapping(value = "/similarities/{similarityId}/operations")
	public ResponseEntity<ClusterRepresentationDto> runOperation(
			@PathVariable String similarityId,
			@RequestBody AlgorithmOperation operation
	) {
		logger.debug("runOperation");

		try {
			return new ResponseEntity<>(
					ClusterRepresentationDtoFactory.getClusterRepresentationDto(editingChainService.runAlgorithmOperation(similarityId, operation)),
					HttpStatus.CREATED);
		} catch (UnavailableFeatureException e) {
			logger.debug(e.getMessage());
			return new ResponseEntity<>(HttpStatus.UNPROCESSABLE_ENTITY);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** The chain's current position, which the view reads with. */
	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/currentPosition")
	public ResponseEntity<ClusterRepresentationDto> getCurrentPosition(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("getCurrentPosition");

		try {
			return new ResponseEntity<>(
					ClusterRepresentationDtoFactory.getClusterRepresentationDto(editingChainService.currentPosition(clusterRepresentationId)),
					HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/**
	 * Applies one manual operation, whichever it is, to the chain's current position, and answers with its output, the new current position. The
	 * body's {@code type} picks the {@link ManualOperation}, and the operation finds its handler (D-014), so a new manual operation needs no
	 * endpoint of its own. A cluster name already taken is 401, as before; an operation the input does not offer is 422 (D-003, D-013).
	 */
	@PostMapping(value = "/clusterRepresentation/{clusterRepresentationId}/operations")
	public ResponseEntity<ClusterRepresentationDto> applyManualOperation(
			@PathVariable String clusterRepresentationId,
			@RequestBody ManualOperation operation
	) {
		logger.debug("applyManualOperation {}", operation.getOperationType());

		try {
			return new ResponseEntity<>(
					ClusterRepresentationDtoFactory.getClusterRepresentationDto(editingChainService.applyManualOperation(clusterRepresentationId, operation)),
					HttpStatus.OK);
		} catch (KeyAlreadyExistsException e) {
			return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
		} catch (UnavailableFeatureException e) {
			logger.debug(e.getMessage());
			return new ResponseEntity<>(HttpStatus.UNPROCESSABLE_ENTITY);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** Undoes the edit that produced the current position, and answers with the new current position; 400 when there is none to undo. */
	@PostMapping(value = "/clusterRepresentation/{clusterRepresentationId}/undo")
	public ResponseEntity<ClusterRepresentationDto> undo(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("undo");

		try {
			return new ResponseEntity<>(ClusterRepresentationDtoFactory.getClusterRepresentationDto(editingChainService.undo(clusterRepresentationId)),
					HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** Redoes the edit undone at the current position, and answers with the new current position; 400 when there is none to redo. */
	@PostMapping(value = "/clusterRepresentation/{clusterRepresentationId}/redo")
	public ResponseEntity<ClusterRepresentationDto> redo(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("redo");

		try {
			return new ResponseEntity<>(ClusterRepresentationDtoFactory.getClusterRepresentationDto(editingChainService.redo(clusterRepresentationId)),
					HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** {@code {"undo": bool, "redo": bool}}. */
	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/canUndoRedo")
	public ResponseEntity<Map<String, Boolean>> canUndoRedo(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("canUndoRedo");

		try {
			return new ResponseEntity<>(editingChainService.canUndoRedo(clusterRepresentationId), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** Copies the chain's current position into a new chain: the Snapshot button. A {@code POST}, as it creates a cluster representation. */
	@PostMapping(value = "/clusterRepresentation/{clusterRepresentationId}/snapshot")
	public ResponseEntity<HttpStatus> snapshot(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("snapshot");

		try {
			editingChainService.snapshot(clusterRepresentationId);
			return new ResponseEntity<>(HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** Deletes the chain whose root this is, every position with it; 400 for a position that is not the root. */
	@DeleteMapping(value = "/clusterRepresentation/{clusterRepresentationId}/delete")
	public ResponseEntity<HttpStatus> deleteChain(
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("deleteChain");

		try {
			editingChainService.deleteChain(clusterRepresentationId);
			return new ResponseEntity<>(HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}
}
