package pt.ist.socialsoftware.mono2micro.representation.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pt.ist.socialsoftware.mono2micro.representation.dto.MonolithRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.dto.RepresentationDtoFactory;
import pt.ist.socialsoftware.mono2micro.representation.service.MonolithRepresentationService;

/** The monolith representation's endpoints (D-048). Get by kind, get by id and delete answer 400 for a cluster representation. */
@RestController
@RequestMapping(value = "/mono2micro")
public class MonolithRepresentationController {

	private static final Logger logger = LoggerFactory.getLogger(MonolithRepresentationController.class);

	@Autowired
	MonolithRepresentationService monolithRepresentationService;

	@GetMapping(value = "/softwareSystems/{softwareSystemId}/representation/{representationType}/getSoftwareSystemRepresentation")
	public ResponseEntity<MonolithRepresentationDto> getSoftwareSystemRepresentation(
			@PathVariable String softwareSystemId,
			@PathVariable String representationType
	) {
		logger.debug("getSoftwareSystemRepresentation");

		try {
			return new ResponseEntity<>(
					RepresentationDtoFactory.getFactory()
							.getRepresentationDto(monolithRepresentationService.getSoftwareSystemRepresentation(softwareSystemId, representationType)),
					HttpStatus.OK
			);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@DeleteMapping(value = "/representation/{representationId}/delete")
	public ResponseEntity<HttpStatus> deleteRepresentation(@PathVariable String representationId) {
		logger.debug("deleteRepresentation");

		try {
			monolithRepresentationService.deleteRepresentation(representationId);
			return new ResponseEntity<>(HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/representation/{representationId}/getRepresentation")
	public ResponseEntity<MonolithRepresentationDto> getRepresentation(@PathVariable String representationId) {
		logger.debug("getRepresentation");

		try {
			return new ResponseEntity<>(
					RepresentationDtoFactory.getFactory().getRepresentationDto(monolithRepresentationService.getRepresentationById(representationId)),
					HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/softwareSystems/{softwareSystemId}/getIdToEntity")
	public ResponseEntity<String> getIdToEntity(@PathVariable String softwareSystemId) {
		logger.debug("getIdToEntity");

		try {
			return new ResponseEntity<>(monolithRepresentationService.getIdToEntity(softwareSystemId), HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}
}
