package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord;
import pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException;

import javax.servlet.http.HttpServletResponse;
import java.nio.file.NoSuchFileException;
import java.util.zip.ZipOutputStream;

/** The exports' derivation record and the export to Context Mapper (D-019 point 6, D-051). */
@RestController
@RequestMapping(value = "/mono2micro")
public class ExportController {

	private static final Logger logger = LoggerFactory.getLogger(ExportController.class);

	@Autowired
	ExportService exportService;

	/** Every export, offered or withheld for the representation as input: the derivation record (D-013). */
	@GetMapping(value = "/representations/{representationId}/exports/available")
	public ResponseEntity<DerivationRecord> getAvailableExports(
			@PathVariable String representationId
	) {
		logger.debug("getAvailableExports");

		try {
			return new ResponseEntity<>(exportService.getAvailableExports(representationId), HttpStatus.OK);
		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	/** The Context Mapper export as a zip: 422 when it is withheld, and 404 when the functionalities have not been refactored. */
	@GetMapping(value = "/clusterRepresentation/{clusterRepresentationId}/export")
	public void exportClusterRepresentation(
			HttpServletResponse response,
			@PathVariable String clusterRepresentationId
	) {
		logger.debug("exportClusterRepresentation");

		try {
			response.setHeader("Content-Disposition", "attachment; filename=m2m_decomposition_data.zip");
			response.setContentType("application/zip");
			exportService.exportToContextMapper(clusterRepresentationId, new ZipOutputStream(response.getOutputStream()));
			response.setStatus(HttpServletResponse.SC_OK);
			response.flushBuffer();

		} catch (UnavailableFeatureException e) {
			logger.debug(e.getMessage());
			response.setStatus(HttpStatus.UNPROCESSABLE_ENTITY.value());
		} catch (NoSuchFileException e) {
			e.printStackTrace();
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
		} catch (Exception e) {
			e.printStackTrace();
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
		}
	}
}
