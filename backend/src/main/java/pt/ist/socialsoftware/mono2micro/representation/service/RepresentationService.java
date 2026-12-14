package pt.ist.socialsoftware.mono2micro.representation.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.recommendation.service.RecommendationService;
import pt.ist.socialsoftware.mono2micro.similarity.service.SimilarityService;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.ProfileRepository;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

@Service
public class RepresentationService {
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