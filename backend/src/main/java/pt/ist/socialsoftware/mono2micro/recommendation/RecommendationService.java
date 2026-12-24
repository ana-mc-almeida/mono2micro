package pt.ist.socialsoftware.mono2micro.recommendation;

import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.ProfileService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.EditingChainService;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RecommendationService {
	@Autowired
	RecommendationRepository recommendationRepository;

	@Autowired
	SimilarityService similarityService;

	@Autowired
	ProfileService profileService;

	@Autowired
	GridFsService gridFsService;

	@Autowired
	EditingChainService editingChainService;

	@Autowired
	FunctionalityRepository functionalityRepository;

	@Autowired
	ScriptsService scriptsService;

	/**
	 * Returns the new recommendation of the requested kind on the software system, or the existing one equal to the request.
	 *
	 * @throws IllegalArgumentException
	 * if no kind has the requested name, or the request's criteria are not the ones its kind is computed with
	 * @throws pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException
	 * if the software system's representations do not offer the requested kind
	 */
	public RecommendationDto createRecommendation(RecommendationDto recommendationDto) {
		String softwareSystemId = recommendationDto.getSoftwareSystemId();
		SimilarityKind kind = SimilarityKind.getByName(recommendationDto.getKindName());
		kind.requireCriteria(recommendationDto.criteriaTypes());
		List<Representation> representations = similarityService.resolveRepresentations(kind, softwareSystemId);

		List<Recommendation> softwareSystemRecommendations = recommendationRepository.findBySoftwareSystemId(softwareSystemId);
		Recommendation existingRecommendation = softwareSystemRecommendations.stream()
				.filter(recommendation -> recommendation.equalsDto(recommendationDto)).findFirst().orElse(null);
		if (existingRecommendation != null)
			return RecommendationDtoFactory.getRecommendationDto(existingRecommendation);

		Recommendation recommendation = recommendationDto.newRecommendation(representations);
		recommendation.setName(firstFreeName(recommendation.getKindName(), softwareSystemRecommendations));
		recommendation.setProfile(profileService.getScopingProfile(recommendationDto.getProfileId(), softwareSystemId, kind));
		recommendationRepository.save(recommendation);

		recommendation.generateRecommendation(gridFsService, recommendationRepository, functionalityRepository, scriptsService);
		return RecommendationDtoFactory.getRecommendationDto(recommendation);
	}

	/** The kind's name and the first number none of the software system's recommendations has. */
	private static String firstFreeName(String kindName, List<Recommendation> softwareSystemRecommendations) {
		Set<String> takenNames = softwareSystemRecommendations.stream().map(Recommendation::getName).collect(Collectors.toSet());
		int i = 0;
		String name;
		do {
			name = kindName + " |  Recommendation " + ++i;
		} while (takenNames.contains(name));
		return name;
	}

	/**
	 * Saves the chosen candidates, each as a SciPy operation and its output on the Similarity of its weights, found among the software system's
	 * of the same kind or created (D-016).
	 */
	public void createClusterRepresentations(String recommendationId, List<String> clusterRepresentationNames) throws Exception {
		Recommendation recommendation = getRecommendationById(recommendationId);
		recommendation.createClusterRepresentations(
				similarityService.getSimilaritiesOfKind(recommendation.getSoftwareSystem().getId(), recommendation.getKindName()), clusterRepresentationNames,
				gridFsService, editingChainService, scriptsService);
	}

	public List<Recommendation> getRecommendations(String softwareSystemId) {
		return recommendationRepository.findBySoftwareSystemId(softwareSystemId);
	}

	/** Deletes the recommendations whose Similarities read the representation, as deleting a representation must. */
	public void deleteRecommendationsReading(String representationId) {
		for (Recommendation recommendation : recommendationRepository.findByRepresentations_Id(representationId))
			deleteRecommendation(recommendation);
	}

	public void deleteRecommendation(Recommendation recommendation) {
		recommendation.deleteProperties(gridFsService);
		gridFsService.deleteFile(recommendation.getRecommendationResultName());
		recommendationRepository.delete(recommendation);
	}

	public String getRecommendationResult(String recommendationId) throws IOException {
		Recommendation recommendation = getRecommendationById(recommendationId);
		return IOUtils.toString(gridFsService.getFile(recommendation.getRecommendationResultName()), StandardCharsets.UTF_8);
	}

	private Recommendation getRecommendationById(String recommendationId) {
		return recommendationRepository.getById(recommendationId);
	}
}