package pt.ist.socialsoftware.mono2micro.softwareSystem;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentationService;
import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.recommendation.RecommendationService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityService;
import pt.ist.socialsoftware.mono2micro.representation.RepresentationRepository;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SoftwareSystemService {

	@Autowired
	MonolithRepresentationService monolithRepresentationService;

	@Autowired
	SoftwareSystemRepository softwareSystemRepository;

	@Autowired
	RepresentationRepository representationRepository;

	@Autowired
	SimilarityService similarityService;

	@Autowired
	RecommendationService recommendationService;

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	public SoftwareSystem createSoftwareSystem(String softwareSystemName) {
		if (softwareSystemRepository.existsByName(softwareSystemName))
			throw new KeyAlreadyExistsException();
		return softwareSystemRepository.save(new SoftwareSystem(softwareSystemName));
	}

	public List<SoftwareSystem> getSoftwareSystems() {
		return softwareSystemRepository.getSoftwareSystems();
	}

	public SoftwareSystem getSoftwareSystemById(String softwareSystemId) {
		return softwareSystemRepository.getById(softwareSystemId);
	}

	public List<MonolithRepresentationDto> getRepresentationTypes(String softwareSystemId) {
		return getRepresentations(softwareSystemId).stream().map(MonolithRepresentationDto::new).collect(Collectors.toList());
	}

	/** The software system's monolith representations; its cluster representations are listed by Similarity. */
	public List<MonolithRepresentation> getRepresentations(String softwareSystemId) {
		return representationRepository.findMonolithRepresentationsBySoftwareSystemId(softwareSystemId);
	}

	/** The cluster representations of the software system: those of its Similarities. */
	public List<ClusterRepresentation> getClusterRepresentations(String softwareSystemId) {
		return similarityService.getSimilarities(softwareSystemId).stream()
				.flatMap(similarity -> clusterRepresentationRepository.findBySimilarityId(similarity.getId()).stream())
				.collect(Collectors.toList());
	}

	public void deleteSoftwareSystem(String softwareSystemId) {
		SoftwareSystem softwareSystem = getSoftwareSystemById(softwareSystemId);
		for (Similarity similarity : similarityService.getSimilarities(softwareSystemId))
			similarityService.deleteSimilarity(similarity);
		for (Recommendation recommendation : recommendationService.getRecommendations(softwareSystemId))
			recommendationService.deleteRecommendation(recommendation);
		// Its cluster representations went with its Similarities: ClusterRepresentationSaveCheck saves none without one (D-048)
		for (MonolithRepresentation representation : getRepresentations(softwareSystemId))
			monolithRepresentationService.deleteRepresentation(representation.getId());
		softwareSystemRepository.delete(softwareSystem);
	}
}
