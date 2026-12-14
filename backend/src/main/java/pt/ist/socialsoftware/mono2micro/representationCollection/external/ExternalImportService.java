package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The one import entry (D-018): it sends each request to the importer that reads its kinds, and serves the upload screen's groups.
 */
@Service
public class ExternalImportService {

	private final RepresentationRepository representationRepository;

	private final Map<String, ExternalImporter> importersByKind = new HashMap<>();

	/**
	 * @throws IllegalStateException
	 * if two importers read the same kind, which stops the boot
	 */
	@Autowired
	public ExternalImportService(List<ExternalImporter> importers, RepresentationRepository representationRepository) {
		this.representationRepository = representationRepository;
		for (ExternalImporter importer : importers)
			for (String kind : importer.kinds()) {
				ExternalImporter previous = importersByKind.putIfAbsent(kind, importer);
				if (previous != null)
					throw new IllegalStateException(previous.getClass().getName() + " and " + importer.getClass().getName() + " both read \"" + kind
							+ "\".");
			}
	}

	/**
	 * @throws IllegalArgumentException
	 * if a kind is read by no importer, or the request's kinds are read by more than one
	 */
	public void importFiles(ExternalImportRequest request) throws Exception {
		ExternalImporter importer = null;
		for (String kind : request.getKinds()) {
			ExternalImporter reader = importersByKind.get(kind);
			if (reader == null)
				throw new IllegalArgumentException("No importer reads files of the kind \"" + kind + "\".");
			if (importer != null && importer != reader)
				throw new IllegalArgumentException("One request imports the kinds of one importer, and " + request.getKinds() + " are read by more than one.");
			importer = reader;
		}
		if (importer != null) // a request with no files imports nothing
			importer.importFiles(request);
	}

	/** The upload groups whose every kind the software system has uploaded. */
	public List<String> getSoftwareSystemUploadGroups(String softwareSystemId) {
		return UploadGroups.satisfiedBy(representationRepository.findMonolithKindsBySoftwareSystemId(softwareSystemId));
	}
}
