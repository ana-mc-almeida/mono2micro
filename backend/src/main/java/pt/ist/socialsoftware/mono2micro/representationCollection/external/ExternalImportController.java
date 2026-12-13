package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(value = "/mono2micro")
public class ExternalImportController {

	private static final Logger logger = LoggerFactory.getLogger(ExternalImportController.class);

	@Autowired
	ExternalImportService externalImportService;

	/**
	 * Imports files into the software system: {@code representationTypes[i]} is the kind of {@code representations[i]}. The upload group in the
	 * path is not read.
	 */
	@PostMapping(value = "/softwareSystems/{softwareSystemId}/addRepresentations/{representationInfoType}")
	public ResponseEntity<HttpStatus> importFiles(
			@PathVariable String softwareSystemId,
			@Nullable @RequestParam List<String> representationTypes,
			@Nullable @RequestParam List<MultipartFile> representations
	) {
		logger.debug("importFiles");

		try {
			externalImportService.importFiles(new ExternalImportRequest(softwareSystemId, representationTypes, contents(representations)));
			return new ResponseEntity<>(HttpStatus.CREATED);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	@GetMapping(value = "/softwareSystems/getRepresentationGroups")
	public ResponseEntity<Map<String, List<String>>> getUploadGroups() {
		logger.debug("getUploadGroups");

		return new ResponseEntity<>(UploadGroups.GROUPS, HttpStatus.OK);
	}

	@GetMapping(value = "/softwareSystems/{softwareSystemId}/getSoftwareSystemRepresentationGroups")
	public ResponseEntity<List<String>> getSoftwareSystemUploadGroups(@PathVariable String softwareSystemId) {
		logger.debug("getSoftwareSystemUploadGroups");

		try {
			return new ResponseEntity<>(externalImportService.getSoftwareSystemUploadGroups(softwareSystemId), HttpStatus.OK);

		} catch (Exception e) {
			e.printStackTrace();
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}
	}

	private static List<byte[]> contents(List<MultipartFile> files) throws IOException {
		if (files == null)
			return null;
		List<byte[]> contents = new ArrayList<>();
		for (MultipartFile file : files)
			contents.add(file.getBytes());
		return contents;
	}
}
