package pt.ist.socialsoftware.mono2micro.representation.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.recommendation.service.RecommendationService;
import pt.ist.socialsoftware.mono2micro.similarity.service.SimilarityService;
import org.springframework.web.multipart.MultipartFile;
import pt.ist.socialsoftware.mono2micro.softwareSystem.domain.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.softwareSystem.repository.SoftwareSystemRepository;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.ProfileRepository;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.representation.domain.RepresentationFactory;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RepresentationService {
	@Autowired
	SoftwareSystemRepository softwareSystemRepository;

	@Autowired
	RepresentationRepository representationRepository;

	@Autowired
	ProfileRepository profileRepository;

	@Autowired
	GridFsService gridFsService;

	@Autowired
	SimilarityService similarityService;

	@Autowired
	RecommendationService recommendationService;

	// FIXME (ticket 14): removed in slice 2; RepresentationFileImporter reads the files instead
	public void addRepresentations(String softwareSystemId, String representationInfoType, List<String> representationTypes, List<Object> representations)
			throws Exception {
		SoftwareSystem softwareSystem = softwareSystemRepository.getById(softwareSystemId);

		if (representationTypes == null && representations == null) { // representations already added
			return;
		}
		if (representationTypes == null || representations == null || representationTypes.size() != representations.size())
			throw new RuntimeException("Number of representations is different from the number of representation types.");

		// A software system holds at most one collected representation per kind.
		List<String> availableRepresentationsTypes = representationRepository.findBySoftwareSystemId(softwareSystemId).stream().map(Representation::getType)
				.collect(Collectors.toList());

		for (String representationType : representationTypes)
			if (availableRepresentationsTypes.contains(representationType))
				throw new RuntimeException("Re-sending representations is not allowed.");

		for (int i = 0; i < representationTypes.size(); i++) {
			String representationType = representationTypes.get(i);
			byte[] representationFileStream = ((MultipartFile) representations.get(i)).getBytes();
			MonolithRepresentation representation = RepresentationFactory.getRepresentation(representationType);
			String fileName = representation.init(softwareSystem, representationFileStream);
			gridFsService.saveFile(new ByteArrayInputStream(representationFileStream), fileName);
			representationRepository.save(representation);
		}
	}

	public Representation getSoftwareSystemRepresentation(String softwareSystemId, String representationType) {
		return representationRepository.findBySoftwareSystemIdAndType(softwareSystemId, representationType)
				.orElseThrow(() -> new RuntimeException("No representation with type" + representationType));
	}

	public Representation getRepresentationById(String representationId) {
		return representationRepository.getById(representationId);
	}

	public void deleteRepresentation(String representationId) {
		Representation representation = getRepresentationById(representationId);
		profileRepository.deleteByRepresentationId(representationId);
		gridFsService.deleteFile(representation.getId());
		representationRepository.deleteById(representationId);
	}

	// FIXME (ticket 36): deletes monolith representations only; ticket 36 decides whether it moves to a monolith representation's service
	/**
	 * Deletes a monolith representation, with the Similarities and recommendations that read it.
	 *
	 * @throws IllegalArgumentException
	 * if it is a cluster representation
	 */
	public void deleteSingleRepresentation(String representationId) {
		Representation representation = getRepresentationById(representationId);
		if (!(representation instanceof MonolithRepresentation))
			throw new IllegalArgumentException("Representation " + representationId + " is a cluster representation, so it is not deleted here.");
		similarityService.deleteSimilaritiesReading(representationId);
		recommendationService.deleteRecommendationsReading(representationId);

		profileRepository.deleteByRepresentationId(representationId);
		gridFsService.deleteFile(representation.getId());
		representationRepository.deleteById(representationId);
	}
}