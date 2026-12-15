package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord.FeatureAvailability;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures.Fixture;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.StructureRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.similarity.kind.AccessesKind;
import pt.ist.socialsoftware.mono2micro.similarity.kind.StructureKind;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The export to Context Mapper is offered when the cluster representation was clustered from a Structure Similarity, which is when the frontend
 * showed its button, and its software system still holds the Structure representation (D-051).
 */
public class ExportServiceTest {

	private static final String CLUSTER_REPRESENTATION = "clusterRepresentation";
	private static final String STRUCTURE_FILE = "structureFile";

	private final Fixture system = SoftwareSystemFixtures.structureBased();
	private final ExportService service = new ExportService();
	private RepresentationRepository representationRepository;
	private PartitionsClusterRepresentation clusterRepresentation;

	@BeforeEach
	public void setUp() {
		system.representation(StructureRepresentation.class).setId(STRUCTURE_FILE);
		clusterRepresentation = system.addClusterRepresentation();
		clusterRepresentation.setId(CLUSTER_REPRESENTATION);
		representationRepository = SoftwareSystemFixtures.repositoryServing(system);
		doReturn(clusterRepresentation).when(representationRepository).getById(CLUSTER_REPRESENTATION);

		service.representationRepository = representationRepository;
	}

	@Test
	public void theContextMapperExportIsOfferedForAClusterRepresentationOfAStructureSimilarity() {
		clusterRepresentation.setSimilarity(similarityOf(StructureKind.STRUCTURE));

		assertThat(service.getAvailableExports(CLUSTER_REPRESENTATION).availableNames()).containsExactly(ContextMapperExport.CONTEXT_MAPPER);
	}

	/** The failure names the kind it needs, generated from the requirement (D-025 point 6); there is no custom message. */
	@Test
	public void itIsWithheldForAnotherSimilarityKindNamingTheStructureKind() {
		clusterRepresentation.setSimilarity(similarityOf(AccessesKind.ACCESSES));

		DerivationRecord record = service.getAvailableExports(CLUSTER_REPRESENTATION);

		assertThat(record.getFeatures()).extracting(FeatureAvailability::getName).containsExactly(ContextMapperExport.CONTEXT_MAPPER);
		assertThat(record.getFeatures().get(0).getFailedRequirements()).containsExactly("requires a Structure Similarity kind as input");
	}

	/** The Structure kind required the Structure representation when the Similarity was made; deleted since, the export is withheld (D-051). */
	@Test
	public void itIsWithheldWhenTheStructureRepresentationWasDeletedNamingIt() {
		clusterRepresentation.setSimilarity(similarityOf(StructureKind.STRUCTURE));
		system.getRepresentations().remove(system.representation(StructureRepresentation.class));

		assertThat(service.getAvailableExports(CLUSTER_REPRESENTATION).getFeatures().get(0).getFailedRequirements())
				.containsExactly("requires a Structure representation");
	}

	/** A monolith representation has no Similarity, so nothing it could be exported as is offered. */
	@Test
	public void itIsWithheldForAMonolithRepresentation() {
		StructureRepresentation structure = system.representation(StructureRepresentation.class);
		doReturn(structure).when(representationRepository).getById(STRUCTURE_FILE);

		assertThat(service.getAvailableExports(STRUCTURE_FILE).availableNames()).isEmpty();
	}

	/** A Similarity of the software system, as a cluster representation's must be (D-015). */
	private Similarity similarityOf(String kindName) {
		Similarity similarity = mock(Similarity.class);
		when(similarity.getKindName()).thenReturn(kindName);
		when(similarity.getSoftwareSystem()).thenReturn(system.getSoftwareSystem());
		return similarity;
	}
}
