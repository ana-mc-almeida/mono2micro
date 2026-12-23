package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepositoryInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.StructureInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.StructureCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesAndRepositoryKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.ClassVectorizationKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.EntityVectorizationKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.FunctionalityVectorizationCallGraphKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.FunctionalityVectorizationSequenceOfAccessesKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.RepositoryKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.StructureKind;

/**
 * What each Similarity kind declares besides its requirements: the class that computes it, the information blocks of what is clustered from
 * it (D-019 point 5), and the weights it is computed with (D-013).
 */
class SimilarityKindTest {

	/** Each kind's information blocks, one per representation group it reads; Code Embeddings has no block of its own. */
	@ParameterizedTest(name = "{0}")
	@MethodSource("informationBlocksPerKind")
	void eachKindGetsTheInformationBlocksOfTheGroupsItReads(String kind, List<Class<?>> blocks) {
		assertThat(SimilarityKind.getByName(kind).informationBlocks().stream().<Class<?>>map(RepresentationInformation::getClass).collect(Collectors.toList()))
				.containsExactlyElementsOf(blocks);
	}

	static Stream<Arguments> informationBlocksPerKind() {
		return Stream.of(
				Arguments.of(AccessesKind.ACCESSES, Arrays.asList(AccessesInformation.class)),
				Arguments.of(RepositoryKind.REPOSITORY, Arrays.asList(AccessesInformation.class, RepositoryInformation.class)),
				// Accesses and Repository is its own kind (D-026)
				Arguments.of(AccessesAndRepositoryKind.ACCESSES_AND_REPOSITORY, Arrays.asList(AccessesInformation.class, RepositoryInformation.class)),
				Arguments.of(StructureKind.STRUCTURE, Arrays.asList(AccessesInformation.class, StructureInformation.class)),
				Arguments.of(ClassVectorizationKind.CLASS_VECTORIZATION, Arrays.asList(AccessesInformation.class)),
				Arguments.of(EntityVectorizationKind.ENTITY_VECTORIZATION, Arrays.asList(AccessesInformation.class)),
				Arguments.of(FunctionalityVectorizationCallGraphKind.FUNCTIONALITY_VECTORIZATION_CALLGRAPH, Arrays.asList(AccessesInformation.class)),
				Arguments.of(FunctionalityVectorizationSequenceOfAccessesKind.FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES,
						Arrays.asList(AccessesInformation.class)));
	}

	/** The weights each kind's form sends, as in upstream (upstream {@code WeightsFactory.ts}); the two kinds without a weights type send none. */
	@ParameterizedTest(name = "{0}")
	@MethodSource("weightsPerKind")
	void eachKindIsComputedWithTheWeightsItsFormSends(String kind, List<String> weights) {
		assertThat(SimilarityKind.getByName(kind).criteriaTypes()).containsExactlyElementsOf(weights);
	}

	static Stream<Arguments> weightsPerKind() {
		return Stream.of(
				Arguments.of(AccessesKind.ACCESSES, Arrays.asList("ACCESSES_CRITERION")),
				Arguments.of(RepositoryKind.REPOSITORY, Arrays.asList("REPOSITORY_CRITERION")),
				Arguments.of(AccessesAndRepositoryKind.ACCESSES_AND_REPOSITORY, Arrays.asList("ACCESSES_CRITERION", "REPOSITORY_CRITERION")),
				Arguments.of(StructureKind.STRUCTURE, Arrays.asList("STRUCTURE_CRITERION")),
				Arguments.of(ClassVectorizationKind.CLASS_VECTORIZATION, Collections.emptyList()),
				Arguments.of(EntityVectorizationKind.ENTITY_VECTORIZATION, Collections.emptyList()),
				Arguments.of(FunctionalityVectorizationCallGraphKind.FUNCTIONALITY_VECTORIZATION_CALLGRAPH,
						Arrays.asList("FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION")),
				Arguments.of(FunctionalityVectorizationSequenceOfAccessesKind.FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES,
						Arrays.asList("FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION")));
	}

	/** The default weights each kind's form starts from: the values upstream's form starts from (upstream {@code WeightsFactory.ts}). */
	@ParameterizedTest(name = "{0}")
	@MethodSource("defaultCriteriaPerKind")
	void eachKindStartsFromItsDefaultWeights(String kind, List<String> defaultCriteria) {
		assertThat(SimilarityKind.getByName(kind).defaultCriteria().stream()
				.map(criterion -> criterion.getType() + Arrays.toString(criterion.getWeights())).collect(Collectors.toList()))
				.containsExactlyElementsOf(defaultCriteria);
	}

	static Stream<Arguments> defaultCriteriaPerKind() {
		return Stream.of(
				Arguments.of(AccessesKind.ACCESSES, Arrays.asList("ACCESSES_CRITERION[25.0, 25.0, 25.0, 25.0]")),
				Arguments.of(RepositoryKind.REPOSITORY, Arrays.asList("REPOSITORY_CRITERION[50.0, 50.0]")),
				Arguments.of(AccessesAndRepositoryKind.ACCESSES_AND_REPOSITORY,
						Arrays.asList("ACCESSES_CRITERION[17.0, 17.0, 17.0, 17.0]", "REPOSITORY_CRITERION[16.0, 16.0]")),
				Arguments.of(StructureKind.STRUCTURE, Arrays.asList("STRUCTURE_CRITERION[33.0, 33.0, 34.0]")),
				Arguments.of(ClassVectorizationKind.CLASS_VECTORIZATION, Collections.emptyList()),
				Arguments.of(EntityVectorizationKind.ENTITY_VECTORIZATION, Collections.emptyList()),
				Arguments.of(FunctionalityVectorizationCallGraphKind.FUNCTIONALITY_VECTORIZATION_CALLGRAPH,
						Arrays.asList("FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION[25.0, 25.0, 25.0, 25.0]")),
				Arguments.of(FunctionalityVectorizationSequenceOfAccessesKind.FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES,
						Arrays.asList("FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION[50.0, 50.0]")));
	}

	/** The settings each kind's form shows besides the linkage type, the profile and the weights: the ones upstream's form for the kind shows. */
	@ParameterizedTest(name = "{0}")
	@MethodSource("settingsPerKind")
	void eachKindTakesTheSettingsUpstreamsFormShows(String kind, List<SimilaritySetting> settings) {
		assertThat(SimilarityKind.getByName(kind).settings()).containsExactlyElementsOf(settings);
	}

	static Stream<Arguments> settingsPerKind() {
		List<SimilaritySetting> traces = Arrays.asList(SimilaritySetting.TRACES_MAX_LIMIT, SimilaritySetting.TRACE_TYPE);
		return Stream.of(
				Arguments.of(AccessesKind.ACCESSES, traces),
				Arguments.of(RepositoryKind.REPOSITORY, traces),
				Arguments.of(AccessesAndRepositoryKind.ACCESSES_AND_REPOSITORY, traces),
				Arguments.of(StructureKind.STRUCTURE, Arrays.asList(SimilaritySetting.TRACE_TYPE)),
				Arguments.of(ClassVectorizationKind.CLASS_VECTORIZATION, Collections.emptyList()),
				Arguments.of(EntityVectorizationKind.ENTITY_VECTORIZATION, Collections.emptyList()),
				Arguments.of(FunctionalityVectorizationCallGraphKind.FUNCTIONALITY_VECTORIZATION_CALLGRAPH, Arrays.asList(SimilaritySetting.MAX_DEPTH)),
				Arguments.of(FunctionalityVectorizationSequenceOfAccessesKind.FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES, Collections.emptyList()));
	}

	/** Each call returns new objects, since a form edits the weights it is given. */
	@Test
	void theDefaultWeightsAreNotShared() {
		SimilarityKind kind = SimilarityKind.getByName(AccessesKind.ACCESSES);
		assertThat(kind.defaultCriteria().get(0)).isNotSameAs(kind.defaultCriteria().get(0));
	}

	@Test
	void everyKindNamesAWeightsTypeThatExists() {
		for (SimilarityKind kind : SelfRegistration.prototypes(SimilarityKind.class).values())
			assertThat(SelfRegistration.prototypes(AggregationCriterion.class)).containsKeys(kind.criteriaTypes().toArray(new String[0]));
	}

	@Test
	void everyKindIsComputedByASimilarityTypeARequestCanName() {
		for (SimilarityKind kind : SelfRegistration.prototypes(SimilarityKind.class).values())
			assertThat(SelfRegistration.prototypes(SimilarityDto.class)).containsKey(kind.similarityType());
	}

	/**
	 * The criteria checkboxes allowed Accesses+Structure, which threw while its matrix was built, and Repository+Structure, in which
	 * Structure added nothing (D-013, O-12). A kind's criteria are its weights, so no kind may weigh Structure together with anything else.
	 */
	@Test
	void noKindCombinesStructureWithOtherCriteria() {
		for (SimilarityKind kind : SelfRegistration.prototypes(SimilarityKind.class).values())
			if (kind.criteriaTypes().contains(StructureCriterion.STRUCTURE_CRITERION))
				assertThat(kind.criteriaTypes()).as(SelfRegistration.nameOf(kind)).containsExactly(StructureCriterion.STRUCTURE_CRITERION);
	}

	@Test
	void aKindIsFoundByItsName() {
		assertThat(SimilarityKind.getByName("Structure")).isInstanceOf(StructureKind.class);
	}

	@Test
	void anUnknownKindIsRefused() {
		assertThatThrownBy(() -> SimilarityKind.getByName("Accesses and Structure"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("No Similarity kind is named \"Accesses and Structure\"");
	}
}
