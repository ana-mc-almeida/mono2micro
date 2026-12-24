package pt.ist.socialsoftware.mono2micro.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.recommendation.scipy.RecommendMatrixSciPy;
import pt.ist.socialsoftware.mono2micro.recommendation.scipy.RecommendMatrixSciPyDto;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AccessesCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.RepositoryCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.ProfileService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;

/**
 * Which recommendation requests {@link RecommendationService#createRecommendation} refuses before computing anything, and how it names a new
 * recommendation. No Spring, no Mongo.
 */
class RecommendationServiceTest {
	private static final String SYSTEM = "system";

	@Mock
	private SimilarityService similarityService;

	@Mock
	private ProfileService profileService;

	@Mock
	private RecommendationRepository recommendationRepository;

	@InjectMocks
	private RecommendationService recommendationService;

	@BeforeEach
	void initMocks() {
		MockitoAnnotations.initMocks(this);
	}

	/** A kind fixes its criteria (D-013), so weights for another kind's criteria are refused. */
	@Test
	void weightsTheKindIsNotComputedWithAreRefused() {
		RecommendMatrixSciPyDto request = request("Accesses");
		request.setAggregationCriteria(Collections.singletonList(new RepositoryCriterion()));

		assertThatThrownBy(() -> recommendationService.createRecommendation(request))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("The Accesses kind is computed with the criteria [ACCESSES_CRITERION], not [REPOSITORY_CRITERION].");
		verifyZeroInteractions(recommendationRepository);
	}

	@Test
	void aRequestWithoutWeightsIsRefusedForAKindThatHasThem() {
		assertThatThrownBy(() -> recommendationService.createRecommendation(request("Structure"))).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void anUnknownKindIsRefused() {
		assertThatThrownBy(() -> recommendationService.createRecommendation(request("Accesses and Structure")))
				.isInstanceOf(IllegalArgumentException.class);
	}

	/** The same check that withholds the kind refuses the request (D-003), before anything is saved. */
	@Test
	void aKindTheSoftwareSystemDoesNotOfferIsRefused() {
		RecommendMatrixSciPyDto request = request("Accesses");
		request.setAggregationCriteria(Collections.singletonList(new AccessesCriterion()));
		when(similarityService.resolveRepresentations(any(SimilarityKind.class), eq(SYSTEM)))
				.thenThrow(new UnavailableFeatureException("Accesses", Collections.singletonList("requires an Accesses representation")));

		assertThatThrownBy(() -> recommendationService.createRecommendation(request)).isInstanceOf(UnavailableFeatureException.class);
		verifyZeroInteractions(recommendationRepository);
	}

	@Test
	void aNewRecommendationTakesTheFirstFreeNumberOfItsKind() {
		assertThat(nameOfANewAccessesRecommendationBeside()).isEqualTo("Accesses |  Recommendation 1");
		assertThat(nameOfANewAccessesRecommendationBeside("Accesses |  Recommendation 1", "Accesses |  Recommendation 3"))
				.isEqualTo("Accesses |  Recommendation 2");
		assertThat(nameOfANewAccessesRecommendationBeside("Structure |  Recommendation 1")).isEqualTo("Accesses |  Recommendation 1");
	}

	private String nameOfANewAccessesRecommendationBeside(String... takenNames) {
		AccessesRepresentation accesses = new AccessesRepresentation();
		accesses.setSoftwareSystem(new SoftwareSystem(SYSTEM));
		when(similarityService.resolveRepresentations(any(SimilarityKind.class), eq(SYSTEM))).thenReturn(Collections.singletonList(accesses));
		when(recommendationRepository.findBySoftwareSystemId(SYSTEM))
				.thenReturn(Arrays.stream(takenNames).map(RecommendationServiceTest::named).collect(Collectors.toList()));

		RecommendMatrixSciPyDto request = new RequestThatRunsNothing();
		request.setSoftwareSystemId(SYSTEM);
		request.setKindName("Accesses");
		request.setAggregationCriteria(Collections.singletonList(new AccessesCriterion()));
		return recommendationService.createRecommendation(request).getName();
	}

	private static Recommendation named(String name) {
		Recommendation recommendation = new RecommendMatrixSciPy();
		recommendation.setName(name);
		return recommendation;
	}

	/** Its recommendation computes no candidates, which would need the files and the Python service. */
	private static class RequestThatRunsNothing extends RecommendMatrixSciPyDto {
		@Override
		public Recommendation newRecommendation(List<Representation> representations) {
			return new RecommendMatrixSciPy(this, representations) {
				@Override
				public void generateRecommendation(GridFsService gridFsService, RecommendationRepository recommendationRepository,
						FunctionalityRepository functionalityRepository, ScriptsService scriptsService) {}
			};
		}
	}

	private static RecommendMatrixSciPyDto request(String kindName) {
		RecommendMatrixSciPyDto request = new RecommendMatrixSciPyDto();
		request.setSoftwareSystemId(SYSTEM);
		request.setKindName(kindName);
		return request;
	}
}
