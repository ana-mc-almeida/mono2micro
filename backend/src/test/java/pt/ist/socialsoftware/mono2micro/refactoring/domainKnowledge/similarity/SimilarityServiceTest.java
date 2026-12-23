package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.ProfileService;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AuthorRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.CodeEmbeddingsRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.CommitRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.StructureRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.EntityToIDRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.representation.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesAndRepositoryKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.ClassVectorizationKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.RepositoryKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AccessesCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.RepositoryCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.StructureCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.StructureKind;
import pt.ist.socialsoftware.mono2micro.softwareSystem.AvailabilityContexts;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.utils.Constants.TraceType;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyAccessesAndRepositoryDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyStructureDto;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Which representations a Similarity reads, at the {@link SimilarityService#resolveRepresentations} seam (D-016), and which requests
 * {@link SimilarityService#createSimilarity} refuses, or answers with an existing Similarity, before computing anything. No Spring and no Mongo:
 * the software system's representations and Similarities come from mocked repositories.
 */
public class SimilarityServiceTest {
	private static final String SYSTEM = "system";

	@Mock
	private RepresentationRepository representationRepository;

	@Mock
	private SimilarityRepository similarityRepository;

	@Mock
	private ProfileService profileService;

	@InjectMocks
	private SimilarityService similarityService;

	private final IDToEntityRepresentation idToEntity = new IDToEntityRepresentation();
	private final EntityToIDRepresentation entityToId = new EntityToIDRepresentation();
	private final AccessesRepresentation accesses = new AccessesRepresentation();
	private final AuthorRepresentation author = new AuthorRepresentation();
	private final CommitRepresentation commit = new CommitRepresentation();
	private final CodeEmbeddingsRepresentation codeEmbeddings = new CodeEmbeddingsRepresentation();
	private final StructureRepresentation structure = new StructureRepresentation();

	@BeforeEach
	public void initMocks() {
		MockitoAnnotations.initMocks(this);
		similarityService.availabilityContexts = new AvailabilityContexts(representationRepository);
	}

	/** The family's shared requirements come first, then the kind's own, whatever order the software system holds them in. */
	@Test
	public void aSimilarityReadsTheRepresentationsItsKindRequires() {
		when(representationRepository.findBySoftwareSystemId(SYSTEM))
				.thenReturn(Arrays.asList(structure, codeEmbeddings, commit, author, accesses, entityToId, idToEntity));

		assertThat(similarityService.resolveRepresentations(new AccessesKind(), SYSTEM)).containsExactly(idToEntity, accesses);
		assertThat(similarityService.resolveRepresentations(new RepositoryKind(), SYSTEM)).containsExactly(idToEntity, accesses, author, commit);
		assertThat(similarityService.resolveRepresentations(new AccessesAndRepositoryKind(), SYSTEM))
				.containsExactly(idToEntity, accesses, author, commit);
		assertThat(similarityService.resolveRepresentations(new StructureKind(), SYSTEM))
				.containsExactly(idToEntity, accesses, entityToId, structure);
		assertThat(similarityService.resolveRepresentations(new ClassVectorizationKind(), SYSTEM))
				.containsExactly(idToEntity, accesses, entityToId, codeEmbeddings);
	}

	/** A kind missing one of its representations is refused, never resolved to the ones that are there. */
	@Test
	public void aKindMissingARepresentationIsRefused() {
		when(representationRepository.findBySoftwareSystemId(SYSTEM)).thenReturn(Arrays.asList(idToEntity, accesses, author, structure));

		assertThatThrownBy(() -> similarityService.resolveRepresentations(new RepositoryKind(), SYSTEM))
				.isInstanceOf(UnavailableFeatureException.class);
	}

	/** A kind fixes its criteria (D-013), so weights for another kind's criteria are refused, not computed under the wrong name. */
	@Test
	public void weightsTheKindIsNotComputedWithAreRefused() {
		SimilarityScipyAccessesAndRepositoryDto request = new SimilarityScipyAccessesAndRepositoryDto();
		request.setKindName(AccessesKind.ACCESSES);
		request.setAggregationCriteria(Collections.singletonList(new RepositoryCriterion()));

		assertThatThrownBy(() -> similarityService.createSimilarity(SYSTEM, request))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("The Accesses kind is computed with the criteria [ACCESSES_CRITERION], not [REPOSITORY_CRITERION].");
	}

	@Test
	public void theWeightsOfAnotherKindOfTheSameTypeAreRefused() {
		SimilarityScipyAccessesAndRepositoryDto request = new SimilarityScipyAccessesAndRepositoryDto();
		request.setKindName(AccessesAndRepositoryKind.ACCESSES_AND_REPOSITORY);
		request.setAggregationCriteria(Collections.singletonList(new AccessesCriterion()));

		assertThatThrownBy(() -> similarityService.createSimilarity(SYSTEM, request)).isInstanceOf(IllegalArgumentException.class);
	}

	/** A setting the kind does not declare would be ignored, so the request is refused rather than answered with something else (D-054). */
	@Test
	public void aSettingTheKindDoesNotDeclareIsRefused() {
		SimilarityScipyStructureDto request = new SimilarityScipyStructureDto();
		request.setKindName(StructureKind.STRUCTURE);
		request.setAggregationCriteria(Collections.singletonList(new StructureCriterion()));
		request.setSettings(Collections.singletonMap(SimilaritySetting.MAX_DEPTH, 3));

		assertThatThrownBy(() -> similarityService.createSimilarity(SYSTEM, request))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("The Structure kind takes the settings [TRACE_TYPE], not [MAX_DEPTH].");
	}

	/**
	 * A request that leaves its settings out gets the kind's defaults, so it reuses the Similarity that was computed with them, not the one beside
	 * it that differs in a setting. Nothing is computed.
	 *
	 * <p><b>A behavior change of the restructure (D-054).</b> Before, an Accesses request with no trace type was refused with a 400.
	 */
	@Test
	public void aRequestWithoutSettingsReusesTheSimilarityWithTheDefaults() throws Exception {
		SoftwareSystem softwareSystem = new SoftwareSystem();
		List<Representation> representations = Arrays.asList(idToEntity, accesses);
		representations.forEach(representation -> representation.setSoftwareSystem(softwareSystem));
		Similarity longestTraces = accessesSimilarity(representations, 0, TraceType.LONGEST);
		Similarity tenTraces = accessesSimilarity(representations, 10, TraceType.ALL);
		Similarity defaults = accessesSimilarity(representations, 0, TraceType.ALL);
		when(representationRepository.findBySoftwareSystemId(SYSTEM)).thenReturn(representations);
		when(similarityRepository.findByRepresentationsIn(representations)).thenReturn(Arrays.asList(longestTraces, tenTraces, defaults));

		assertThat(similarityService.createSimilarity(SYSTEM, accessesRequest())).isSameAs(defaults);
	}

	/** An empty string is no number, so a number setting sent as one gets its default, like a setting left out. */
	@Test
	public void anEmptyNumberSettingGetsItsDefault() {
		SimilarityScipyAccessesAndRepositoryDto request = accessesRequest();
		request.setSettings(Collections.singletonMap(SimilaritySetting.TRACES_MAX_LIMIT, ""));

		assertThat(request.getSettings()).isEmpty();
		assertThat(new AccessesKind().settingsFor(request.getSettings())).containsEntry(SimilaritySetting.TRACES_MAX_LIMIT, 0);
	}

	@Test
	public void aTypeTheKindIsNotComputedByIsRefused() {
		SimilarityScipyStructureDto request = new SimilarityScipyStructureDto();
		request.setKindName(AccessesKind.ACCESSES);

		assertThatThrownBy(() -> similarityService.createSimilarity(SYSTEM, request))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageStartingWith("The Accesses kind is computed by ");
	}

	@Test
	public void anUnknownKindIsRefused() {
		SimilarityScipyStructureDto request = new SimilarityScipyStructureDto();
		request.setKindName("Accesses and Structure");

		assertThatThrownBy(() -> similarityService.createSimilarity(SYSTEM, request)).isInstanceOf(IllegalArgumentException.class);
	}

	private static Similarity accessesSimilarity(List<Representation> representations, int tracesMaxLimit, TraceType traceType) {
		Map<SimilaritySetting, Object> settings = new EnumMap<>(SimilaritySetting.class);
		settings.put(SimilaritySetting.TRACES_MAX_LIMIT, tracesMaxLimit);
		settings.put(SimilaritySetting.TRACE_TYPE, traceType);
		SimilarityScipyAccessesAndRepositoryDto request = accessesRequest();
		request.setSettings(settings);
		return request.newSimilarity(representations);
	}

	private static SimilarityScipyAccessesAndRepositoryDto accessesRequest() {
		SimilarityScipyAccessesAndRepositoryDto request = new SimilarityScipyAccessesAndRepositoryDto();
		request.setKindName(AccessesKind.ACCESSES);
		request.setLinkageType("average");
		request.setAggregationCriteria(Collections.singletonList(new AccessesCriterion(25, 25, 25, 25)));
		return request;
	}
}
