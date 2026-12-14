package pt.ist.socialsoftware.mono2micro.representation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures.Fixture;
import pt.ist.socialsoftware.mono2micro.recommendation.service.RecommendationService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.ProfileRepository;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.StructureRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.similarity.service.SimilarityService;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

/**
 * The monolith representation's service (D-048), offline: the software system's representations are a fixture's, served by a mocked
 * repository. A cluster representation is of the same software system, as {@code ClusterRepresentationSaveCheck} requires, so each refusal is
 * the service's own, not a lookup that misses.
 */
public class MonolithRepresentationServiceTest {

	@Mock
	private RepresentationRepository representationRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private GridFsService gridFsService;
	@Mock
	private SimilarityService similarityService;
	@Mock
	private RecommendationService recommendationService;

	@InjectMocks
	private MonolithRepresentationService service;

	private Fixture system;
	private AccessesRepresentation accesses;
	private PartitionsClusterRepresentation clusterRepresentation;

	@BeforeEach
	public void givenASoftwareSystemWithAClusterRepresentation() {
		MockitoAnnotations.initMocks(this);
		system = SoftwareSystemFixtures.accessesBased();
		accesses = (AccessesRepresentation) system.getRepresentations().stream().filter(AccessesRepresentation.class::isInstance).findFirst().get();
		clusterRepresentation = new PartitionsClusterRepresentation();
		clusterRepresentation.setSoftwareSystem(system.getSoftwareSystem());
		system.getRepresentations().add(clusterRepresentation);
		SoftwareSystemFixtures.stubbed(representationRepository, system);
		doAnswer(invocation -> system.getRepresentations().stream()
				.filter(representation -> representation.getId().equals(invocation.getArgument(0)))
				.findFirst()
				.orElseThrow(() -> new RuntimeException("No representation " + invocation.getArgument(0) + " found.")))
				.when(representationRepository).getById(anyString());
	}

	@Test
	public void getsAMonolithRepresentationById() {
		Representation representation = service.getRepresentationById(accesses.getId());

		assertThat(representation).isSameAs(accesses);
	}

	@Test
	public void refusesAClusterRepresentationById() {
		assertThatThrownBy(() -> service.getRepresentationById(clusterRepresentation.getId())).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	public void getsAMonolithRepresentationByKind() {
		Representation representation = service.getSoftwareSystemRepresentation(system.getId(), AccessesRepresentation.ACCESSES);

		assertThat(representation).isSameAs(accesses);
	}

	@Test
	public void refusesAClusterRepresentationByKind() {
		assertThatThrownBy(() -> service.getSoftwareSystemRepresentation(system.getId(), PartitionsClusterRepresentation.PARTITIONS_CLUSTER_REPRESENTATION))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	public void refusesAKindTheSoftwareSystemHasNoRepresentationOf() {
		assertThatThrownBy(() -> service.getSoftwareSystemRepresentation(system.getId(), StructureRepresentation.STRUCTURE))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("No representation of kind Structure in software system " + system.getId() + ".");
	}

	@Test
	public void deletingAMonolithRepresentationDeletesWhatReadsItAndWhatItHolds() {
		service.deleteRepresentation(accesses.getId());

		verify(similarityService).deleteSimilaritiesReading(accesses.getId());
		verify(recommendationService).deleteRecommendationsReading(accesses.getId());
		verify(profileRepository).deleteByRepresentationId(accesses.getId());
		verify(gridFsService).deleteFile(accesses.getId());
		verify(representationRepository).deleteById(accesses.getId());
	}

	@Test
	public void refusesToDeleteAClusterRepresentationAndDeletesNothing() {
		assertThatThrownBy(() -> service.deleteRepresentation(clusterRepresentation.getId())).isInstanceOf(IllegalArgumentException.class);

		verifyZeroInteractions(similarityService, recommendationService, profileRepository, gridFsService);
		verify(representationRepository, never()).deleteById(anyString());
		verify(representationRepository, never()).delete(any());
	}

	@Test
	public void theIdToEntityMapIsTheSoftwareSystemsIdToEntityFile() throws Exception {
		String idToEntity = system.getRepresentations().stream().filter(IDToEntityRepresentation.class::isInstance).findFirst().get().getId();
		when(gridFsService.getFile(idToEntity)).thenReturn(new ByteArrayInputStream("{\"1\": \"Quiz\"}".getBytes(StandardCharsets.UTF_8)));

		assertThat(service.getIdToEntity(system.getId())).isEqualTo("{\"1\": \"Quiz\"}");
	}
}
