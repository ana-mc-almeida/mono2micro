package pt.ist.socialsoftware.mono2micro.recommendation.scipy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyFunctionalityVectorizationByCallGraph;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AccessesCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyAccessesAndRepositoryDto;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.FunctionalityVectorizationCallGraphKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.ClassVectorizationKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.StructureKind;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.utils.Constants;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

/**
 * A recommendation builds the request for each candidate's Similarity itself, as the frontend builds a Similarity request (D-029 item 10): of the
 * type that computes its kind, with its kind, representations and settings and the candidate's weights. The run builds one for every kind, the
 * vectorization kinds included; only saving their candidates is refused (D-027).
 */
class CandidateRequestTest {

	@ParameterizedTest(name = "{0}: a recommendation describes its candidates with a request of the type that computes the kind")
	@MethodSource("kindNames")
	void theRequestIsOfTheTypeThatComputesTheKind(String kindName) {
		RecommendMatrixSciPy recommendation = recommendation(kindName);

		SimilarityDto request = recommendation.candidateRequest(Collections.emptyList());

		assertThat(request.getType()).isEqualTo(SimilarityKind.getByName(kindName).similarityType());
		assertThat(request.getKindName()).isEqualTo(kindName);
		assertThat(request.getRepresentationIds()).isEqualTo(recommendation.getRepresentationIds());
		assertThat(request.getSoftwareSystemId()).isEqualTo(recommendation.getSoftwareSystem().getId());
		assertThat(request.getProfileId()).isNull();
	}

	@ParameterizedTest(name = "an Accesses recommendation's request carries its settings and the candidate's weights")
	@MethodSource("accesses")
	void theRequestCarriesTheSettingsAndTheCandidatesWeights(String kindName) {
		RecommendMatrixSciPyDto recommendationRequest = requestOf(kindName);
		recommendationRequest.setLinkageType("average");
		recommendationRequest.setTraceType(Constants.TraceType.LONGEST);
		recommendationRequest.setTracesMaxLimit(7);
		List<AggregationCriterion> criteria = Collections.singletonList(new AccessesCriterion(10, 20, 30, 40));

		SimilarityScipyAccessesAndRepositoryDto request = (SimilarityScipyAccessesAndRepositoryDto) recommendation(recommendationRequest)
				.candidateRequest(criteria);

		assertThat(request.getLinkageType()).isEqualTo("average");
		assertThat(request.getSettings()).containsOnly(entry(SimilaritySetting.TRACES_MAX_LIMIT, 7), entry(SimilaritySetting.TRACE_TYPE, "LONGEST"));
		assertThat(request.getAggregationCriteria()).isEqualTo(criteria);
	}

	/** The recommendation's form asks for both trace settings whatever the kind, and a request with one its kind does not declare is refused (D-054). */
	@Test
	void theRequestLeavesOutTheSettingsItsKindDoesNotDeclare() {
		assertThat(settingsOfACandidate(StructureKind.STRUCTURE)).containsOnly(entry(SimilaritySetting.TRACE_TYPE, "LONGEST"));
		assertThat(settingsOfACandidate(ClassVectorizationKind.CLASS_VECTORIZATION)).isEmpty();
	}

	private static Map<SimilaritySetting, Object> settingsOfACandidate(String kindName) {
		RecommendMatrixSciPyDto recommendationRequest = requestOf(kindName);
		recommendationRequest.setTraceType(Constants.TraceType.LONGEST);
		recommendationRequest.setTracesMaxLimit(7);
		return recommendation(recommendationRequest).candidateRequest(Collections.emptyList()).getSettings();
	}

	/**
	 * Upstream built a call-graph recommendation's Similarity from the recommendation, which has no depth, so it ran with the class default of 2.
	 * The candidate's Similarity keeps that depth, or the run never walks the call graph and computes other candidates.
	 */
	@Test
	@DisplayName("a call-graph recommendation's candidates are computed with upstream's depth of 2")
	void aCallGraphCandidateKeepsUpstreamsDepth() {
		RecommendMatrixSciPy recommendation = recommendation(FunctionalityVectorizationCallGraphKind.FUNCTIONALITY_VECTORIZATION_CALLGRAPH);

		SimilarityScipyFunctionalityVectorizationByCallGraph candidate = (SimilarityScipyFunctionalityVectorizationByCallGraph) recommendation
				.candidateRequest(Collections.emptyList()).newSimilarity(recommendation.getRepresentations());

		assertThat(candidate.getMaxDepth()).isEqualTo(2);
	}

	static Stream<String> kindNames() {
		return SelfRegistration.prototypes(SimilarityKind.class).keySet().stream();
	}

	static Stream<String> accesses() {
		return Stream.of(AccessesKind.ACCESSES);
	}

	private static RecommendMatrixSciPy recommendation(String kindName) {
		return recommendation(requestOf(kindName));
	}

	private static RecommendMatrixSciPyDto requestOf(String kindName) {
		RecommendMatrixSciPyDto request = new RecommendMatrixSciPyDto();
		request.setKindName(kindName);
		return request;
	}

	private static RecommendMatrixSciPy recommendation(RecommendMatrixSciPyDto request) {
		SoftwareSystem softwareSystem = new SoftwareSystem("system");
		List<Representation> representations = Arrays.asList(new IDToEntityRepresentation(), new AccessesRepresentation());
		representations.forEach(representation -> representation.setSoftwareSystem(softwareSystem));
		return new RecommendMatrixSciPy(request, representations);
	}
}
