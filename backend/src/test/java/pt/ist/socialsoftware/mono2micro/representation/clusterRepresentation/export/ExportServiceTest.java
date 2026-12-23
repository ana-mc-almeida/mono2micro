package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord.FeatureAvailability;
import pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures.Fixture;
import pt.ist.socialsoftware.mono2micro.representation.analytical.StructureRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.StructureKind;
import pt.ist.socialsoftware.mono2micro.softwareSystem.AvailabilityContexts;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

/**
 * The export to Context Mapper is offered when the cluster representation was clustered from a Structure Similarity, which is when the frontend
 * showed its button, and its software system still holds the Structure representation (D-051). A withheld export is refused before anything is
 * read. The saga refactorization is not a requirement: a missing one is still the download's missing file.
 */
public class ExportServiceTest {

	private static final String CLUSTER_REPRESENTATION = "clusterRepresentation";
	private static final String STRUCTURE_FILE = "structureFile";

	private final Fixture system = SoftwareSystemFixtures.structureBased();
	private final GridFsService gridFsService = mock(GridFsService.class);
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
		service.availabilityContexts = new AvailabilityContexts(representationRepository);
		service.gridFsService = gridFsService;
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
		assertThatThrownBy(() -> service.exportToContextMapper(CLUSTER_REPRESENTATION, new ZipOutputStream(new ByteArrayOutputStream())))
				.isInstanceOf(UnavailableFeatureException.class);
		verifyZeroInteractions(gridFsService);
	}

	/** A monolith representation has no Similarity, so nothing it could be exported as is offered. */
	@Test
	public void itIsWithheldForAMonolithRepresentation() {
		StructureRepresentation structure = system.representation(StructureRepresentation.class);
		doReturn(structure).when(representationRepository).getById(STRUCTURE_FILE);

		assertThat(service.getAvailableExports(STRUCTURE_FILE).availableNames()).isEmpty();
	}

	@Test
	public void aWithheldExportIsRefusedBeforeAnythingIsRead() {
		clusterRepresentation.setSimilarity(similarityOf(AccessesKind.ACCESSES));

		assertThatThrownBy(() -> service.exportToContextMapper(CLUSTER_REPRESENTATION, new ZipOutputStream(new ByteArrayOutputStream())))
				.isInstanceOf(UnavailableFeatureException.class)
				.hasMessage(ContextMapperExport.CONTEXT_MAPPER + " is not available: requires a Structure Similarity kind as input");
		verifyZeroInteractions(gridFsService);
	}

	@Test
	public void anOfferedExportWritesTheContractFromTheStructureRepresentationAndTheSagaRefactorization() throws Exception {
		clusterRepresentation.setSimilarity(similarityOf(StructureKind.STRUCTURE));
		when(gridFsService.getFile(STRUCTURE_FILE)).thenReturn(json("{\"entities\": [{\"name\": \"Course\"}]}"));
		when(gridFsService.getFile(CLUSTER_REPRESENTATION + "_refactorization")).thenReturn(json("{\"functionalities\": {}}"));
		ByteArrayOutputStream zip = new ByteArrayOutputStream();

		service.exportToContextMapper(CLUSTER_REPRESENTATION, new ZipOutputStream(zip));

		JSONObject contract = new JSONObject(onlyEntry(zip.toByteArray(), "m2m_decomposition.json"));
		assertThat(contract.getString("name")).isEqualTo(system.getSoftwareSystem().getName());
		assertThat(contract.getJSONArray("entities").getJSONObject(0).getString("name")).isEqualTo("Course");
		assertThat(contract.getJSONArray("functionalities").length()).isZero();
	}

	/** The saga refactorization is not a requirement (D-051): without it the download fails on the missing file, which the frontend answers. */
	@Test
	public void anOfferedExportWithoutASagaRefactorizationFailsOnTheMissingFile() throws Exception {
		clusterRepresentation.setSimilarity(similarityOf(StructureKind.STRUCTURE));
		when(gridFsService.getFile(STRUCTURE_FILE)).thenReturn(json("{\"entities\": []}"));
		when(gridFsService.getFile(CLUSTER_REPRESENTATION + "_refactorization"))
				.thenThrow(new NoSuchFileException(CLUSTER_REPRESENTATION + "_refactorization"));

		assertThat(service.getAvailableExports(CLUSTER_REPRESENTATION).availableNames()).containsExactly(ContextMapperExport.CONTEXT_MAPPER);
		assertThatThrownBy(() -> service.exportToContextMapper(CLUSTER_REPRESENTATION, new ZipOutputStream(new ByteArrayOutputStream())))
				.isInstanceOf(NoSuchFileException.class);
	}

	/** A Similarity of the software system, as a cluster representation's must be (D-015). */
	private Similarity similarityOf(String kindName) {
		Similarity similarity = mock(Similarity.class);
		when(similarity.getKindName()).thenReturn(kindName);
		when(similarity.getSoftwareSystem()).thenReturn(system.getSoftwareSystem());
		return similarity;
	}

	private static ByteArrayInputStream json(String json) {
		return new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
	}

	private static String onlyEntry(byte[] zip, String name) throws IOException {
		try (ZipInputStream entries = new ZipInputStream(new ByteArrayInputStream(zip))) {
			ZipEntry entry = entries.getNextEntry();
			assertThat(entry.getName()).isEqualTo(name);
			ByteArrayOutputStream content = new ByteArrayOutputStream();
			byte[] buffer = new byte[1024];
			for (int read; (read = entries.read(buffer)) > 0;)
				content.write(buffer, 0, read);
			assertThat(entries.getNextEntry()).isNull();
			return new String(content.toByteArray(), StandardCharsets.UTF_8);
		}
	}
}
