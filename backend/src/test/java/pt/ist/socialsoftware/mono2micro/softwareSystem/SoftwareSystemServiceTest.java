package pt.ist.socialsoftware.mono2micro.softwareSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures.Fixture;
import pt.ist.socialsoftware.mono2micro.recommendation.service.RecommendationService;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.service.MonolithRepresentationService;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.similarity.service.SimilarityService;
import pt.ist.socialsoftware.mono2micro.softwareSystem.repository.SoftwareSystemRepository;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A software system's delete, offline (D-048): it deletes each of its Similarities, and with them their cluster representations, then each of
 * its monolith representations through the monolith representation's one delete. Every cluster representation has a Similarity of its software
 * system ({@code ClusterRepresentationSaveCheck}), so the delete never hands one to the monolith representation's service.
 */
public class SoftwareSystemServiceTest {

	@Mock
	private MonolithRepresentationService monolithRepresentationService;
	@Mock
	private SoftwareSystemRepository softwareSystemRepository;
	@Mock
	private RepresentationRepository representationRepository;
	@Mock
	private SimilarityService similarityService;
	@Mock
	private RecommendationService recommendationService;
	@Mock
	private ClusterRepresentationRepository clusterRepresentationRepository;

	@InjectMocks
	private SoftwareSystemService service;

	private Fixture system;
	private PartitionsClusterRepresentation clusterRepresentation;
	private Similarity similarity;

	@BeforeEach
	public void givenASoftwareSystemWithAClusterRepresentation() {
		MockitoAnnotations.initMocks(this);
		system = SoftwareSystemFixtures.accessesBased();
		clusterRepresentation = new PartitionsClusterRepresentation();
		clusterRepresentation.setSoftwareSystem(system.getSoftwareSystem());
		system.getRepresentations().add(clusterRepresentation);
		SoftwareSystemFixtures.stubbed(representationRepository, system);
		when(softwareSystemRepository.getById(system.getId())).thenReturn(system.getSoftwareSystem());
		similarity = mock(Similarity.class);
		when(similarityService.getSimilarities(system.getId())).thenReturn(Collections.singletonList(similarity));
		when(recommendationService.getRecommendations(anyString())).thenReturn(Collections.emptyList());
	}

	@Test
	public void deletesItsClusterRepresentationsWithItsSimilarities() {
		service.deleteSoftwareSystem(system.getId());

		verify(similarityService).deleteSimilarity(similarity);
	}

	@Test
	public void deletesEachMonolithRepresentationThroughTheMonolithRepresentationsDelete() {
		service.deleteSoftwareSystem(system.getId());

		for (Representation representation : system.getRepresentations())
			if (representation instanceof MonolithRepresentation)
				verify(monolithRepresentationService).deleteRepresentation(representation.getId());
		verify(monolithRepresentationService, never()).deleteRepresentation(clusterRepresentation.getId());
		verify(softwareSystemRepository).delete(system.getSoftwareSystem());
	}
}
