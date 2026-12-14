package pt.ist.socialsoftware.mono2micro.representation.service;

import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.recommendation.service.RecommendationService;
import pt.ist.socialsoftware.mono2micro.similarity.service.SimilarityService;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.ProfileRepository;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation.ID_TO_ENTITY;

/**
 * Reads and deletes monolith representations, the model's Monolith Type (D-048). It refuses a cluster representation, which has endpoints of its
 * own and is deleted through its editing chain. Monolith representations come in through the import entry.
 */
@Service
public class MonolithRepresentationService {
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

	/**
	 * @throws IllegalArgumentException
	 * if the software system has no representation of that kind, or if it is a cluster representation
	 */
	public MonolithRepresentation getSoftwareSystemRepresentation(String softwareSystemId, String representationType) {
		return monolithRepresentation(representationRepository.findBySoftwareSystemIdAndType(softwareSystemId, representationType)
				.orElseThrow(() -> new IllegalArgumentException(
						"No representation of kind " + representationType + " in software system " + softwareSystemId + ".")));
	}

	/**
	 * @throws IllegalArgumentException
	 * if it is a cluster representation
	 */
	public MonolithRepresentation getRepresentationById(String representationId) {
		return monolithRepresentation(representationRepository.getById(representationId));
	}

	private static MonolithRepresentation monolithRepresentation(Representation representation) {
		if (!(representation instanceof MonolithRepresentation))
			throw new IllegalArgumentException("Representation " + representation.getId() + " is a cluster representation, not a monolith representation.");
		return (MonolithRepresentation) representation;
	}

	/**
	 * Deletes a monolith representation, with the Similarities and recommendations that read it, its profiles and its file. A software system's
	 * delete calls it too, once it has deleted its Similarities and recommendations, so for it they find nothing.
	 *
	 * @throws IllegalArgumentException
	 * if it is a cluster representation, which is deleted through its editing chain
	 */
	public void deleteRepresentation(String representationId) {
		MonolithRepresentation representation = getRepresentationById(representationId);
		similarityService.deleteSimilaritiesReading(representationId);
		recommendationService.deleteRecommendationsReading(representationId);

		profileRepository.deleteByRepresentationId(representationId);
		gridFsService.deleteFile(representation.getId());
		representationRepository.deleteById(representationId);
	}

	/** The software system's ID-to-entity map, as its {@code IDToEntity} representation's file holds it. */
	public String getIdToEntity(String softwareSystemId) throws IOException {
		MonolithRepresentation representation = getSoftwareSystemRepresentation(softwareSystemId, ID_TO_ENTITY);
		return IOUtils.toString(gridFsService.getFile(representation.getId()), StandardCharsets.UTF_8);
	}
}
