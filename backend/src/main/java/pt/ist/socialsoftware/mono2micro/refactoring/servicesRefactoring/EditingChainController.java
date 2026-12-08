package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring;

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
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDtoFactory;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.HashMap;
import java.util.Map;

/**
 * The editing chain's endpoints: manual operations, undo and redo, the snapshot, and deleting a chain. A chain is addressed by the id of any of
 * its positions, its root's as the card's {@code chainId} holds it; edit, undo and redo answer with the new current position, whose id the view reads with.
 *
 * <p>They live here, not beside the cluster representation's other endpoints, because {@code representation/} never imports the operations
 * (D-016).
 */
@RestController
@RequestMapping(value = "/mono2micro")
public class EditingChainController {

	private static final Logger logger = LoggerFactory.getLogger(EditingChainController.class);

	@Autowired
	EditingChainService editingChainService;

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
			Map<String, Boolean> canUndoRedo = new HashMap<>();
			canUndoRedo.put("undo", editingChainService.canUndo(clusterRepresentationId));
			canUndoRedo.put("redo", editingChainService.canRedo(clusterRepresentationId));
			return new ResponseEntity<>(canUndoRedo, HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** Copies the chain's current position into a new chain: the Snapshot button. The request is the one the button sent before ticket 12. */
	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/snapshotClusterRepresentation")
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
