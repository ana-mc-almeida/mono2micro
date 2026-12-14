package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.softwareSystem.domain.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.softwareSystem.repository.SoftwareSystemRepository;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

import java.io.ByteArrayInputStream;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Imports the representation files a software system uploads, of every {@link MonolithRepresentation} kind the scan finds (D-042), so a new kind
 * needs no change here. A software system holds at most one representation per kind.
 */
@Component
public class RepresentationFileImporter implements ExternalImporter {

	@Autowired
	SoftwareSystemRepository softwareSystemRepository;

	@Autowired
	RepresentationRepository representationRepository;

	@Autowired
	GridFsService gridFsService;

	@Override
	public Set<String> kinds() {
		return Collections.unmodifiableSet(new LinkedHashSet<>(SelfRegistration.prototypes(MonolithRepresentation.class).keySet()));
	}

	/**
	 * @throws IllegalArgumentException
	 * if the software system holds a representation of one of the kinds already; nothing is imported then
	 */
	@Override
	public void importFiles(ExternalImportRequest request) throws Exception {
		SoftwareSystem softwareSystem = softwareSystemRepository.getById(request.getSoftwareSystemId());

		Set<String> heldKinds = representationRepository.findMonolithKindsBySoftwareSystemId(softwareSystem.getId());
		for (String kind : request.getKinds())
			if (heldKinds.contains(kind))
				throw new IllegalArgumentException("Re-sending representations is not allowed.");

		for (ExternalFile file : request.getFiles()) {
			MonolithRepresentation representation = SelfRegistration.newMember(MonolithRepresentation.class, file.getKind());
			String fileName = representation.init(softwareSystem, file.getContent());
			gridFsService.saveFile(new ByteArrayInputStream(file.getContent()), fileName);
			representationRepository.save(representation);
		}
	}
}
