package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures.Fixture;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyAccessesAndRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyAccessesAndRepositoryDto;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityRepository;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The expert importer's refusals (D-015), each before anything is saved. A successful import reads the entity names through
 * {@code ContextManager} (ticket 18), so it stays with the stack tests.
 */
@DisplayName("The expert-clustering importer")
class ClusterRepresentationImporterTest {

	private static final String EXPERT = "expert";
	private static final byte[] CLUSTERS = "{\"clusters\": {}}".getBytes(StandardCharsets.UTF_8);

	private final Fixture system = SoftwareSystemFixtures.accessesBased();
	private final Similarity similarity = new SimilarityScipyAccessesAndRepository(AccessesKind.ACCESSES, system.getRepresentations(), "Accesses",
			new SimilarityScipyAccessesAndRepositoryDto());
	private final ClusterRepresentationRepository clusterRepresentationRepository = mock(ClusterRepresentationRepository.class);
	private final ClusterRepresentationService clusterRepresentationService = mock(ClusterRepresentationService.class);
	private final ClusterRepresentationImporter importer = new ClusterRepresentationImporter();

	@BeforeEach
	void setUp() {
		SimilarityRepository similarityRepository = mock(SimilarityRepository.class);
		when(similarityRepository.getById(similarity.getId())).thenReturn(similarity);
		when(clusterRepresentationRepository.findNamesBySimilarityId(similarity.getId())).thenReturn(Collections.emptySet());

		importer.similarityRepository = similarityRepository;
		importer.clusterRepresentationRepository = clusterRepresentationRepository;
		importer.clusterRepresentationService = clusterRepresentationService;
	}

	@Test
	@DisplayName("A request without the expert's name is refused")
	void aRequestWithoutANameIsRefused() throws Exception {
		assertRefused(request(system.getId(), similarity.getId(), null, 1), IllegalArgumentException.class);
	}

	@Test
	@DisplayName("A request without a Similarity is refused")
	void aRequestWithoutASimilarityIsRefused() throws Exception {
		assertRefused(request(system.getId(), null, EXPERT, 1), IllegalArgumentException.class);
	}

	@Test
	@DisplayName("A request with no file is refused")
	void aRequestWithNoFileIsRefused() throws Exception {
		assertRefused(request(system.getId(), similarity.getId(), EXPERT, 0), IllegalArgumentException.class);
	}

	@Test
	@DisplayName("A request with two files is refused")
	void aRequestWithTwoFilesIsRefused() throws Exception {
		assertRefused(request(system.getId(), similarity.getId(), EXPERT, 2), IllegalArgumentException.class);
	}

	@Test
	@DisplayName("A Similarity of another software system is refused")
	void aSimilarityOfAnotherSoftwareSystemIsRefused() throws Exception {
		assertRefused(request("another system", similarity.getId(), EXPERT, 1), IllegalArgumentException.class);
	}

	@Test
	@DisplayName("A name the Similarity already has is refused")
	void aNameTheSimilarityHasIsRefused() throws Exception {
		when(clusterRepresentationRepository.findNamesBySimilarityId(similarity.getId()))
				.thenReturn(Collections.singleton(similarity.getName() + " " + EXPERT));

		assertRefused(request(system.getId(), similarity.getId(), EXPERT, 1), KeyAlreadyExistsException.class);
	}

	private void assertRefused(ExternalImportRequest request, Class<? extends Exception> refusal) throws Exception {
		assertThatThrownBy(() -> importer.importFiles(request)).isInstanceOf(refusal);

		verify(clusterRepresentationService, never()).setupClusterRepresentation(any(), any());
	}

	private static ExternalImportRequest request(String softwareSystemId, String similarityId, String name, int fileCount) {
		List<String> kinds = new ArrayList<>();
		List<byte[]> contents = new ArrayList<>();
		for (int i = 0; i < fileCount; i++) {
			kinds.add(ClusterRepresentationImporter.EXPERT_CLUSTERING);
			contents.add(CLUSTERS);
		}
		return new ExternalImportRequest(softwareSystemId, kinds, contents, similarityId, name);
	}
}
