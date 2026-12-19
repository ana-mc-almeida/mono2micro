package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import org.json.JSONException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.feature.AvailabilityCheck;
import pt.ist.socialsoftware.mono2micro.feature.AvailabilityContext;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord;
import pt.ist.socialsoftware.mono2micro.feature.FeatureFamilies;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.StructureRepresentation.STRUCTURE;

/** Which exports a representation offers, and the exports themselves, each refused when withheld (D-019 point 6, D-051). */
@Service
public class ExportService {
	@Autowired
	RepresentationRepository representationRepository;

	@Autowired
	GridFsService gridFsService;

	/** Every export, offered or withheld for the representation as input, with what each failed: the derivation record (D-013). */
	public DerivationRecord getAvailableExports(String representationId) {
		return AvailabilityCheck.derive(SelfRegistration.prototypes(Export.class).values(), contextOf(representationRepository.getById(representationId)));
	}

	/**
	 * Writes the cluster representation as {@code m2m_decomposition.json}, from its software system's Structure representation and its saga
	 * refactorization, which the functionality refactoring tool saves as {@code <id>_refactorization}.
	 *
	 * @throws pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException
	 * if the export is withheld for the representation, before anything is read (D-003)
	 * @throws java.nio.file.NoSuchFileException
	 * if the functionalities have not been refactored, which is not a requirement (D-051)
	 */
	public void exportToContextMapper(String clusterRepresentationId, ZipOutputStream zipOutputStream) throws IOException, JSONException {
		Representation representation = representationRepository.getById(clusterRepresentationId);
		AvailabilityCheck.requireAvailable(SelfRegistration.prototypes(Export.class).get(ContextMapperExport.CONTEXT_MAPPER), contextOf(representation));
		// Only a cluster representation has a Similarity whose kind offers the export.
		ClusterRepresentation clusterRepresentation = (ClusterRepresentation) representation;

		zipOutputStream.putNextEntry(new ZipEntry("m2m_decomposition.json"));
		zipOutputStream.write(new ContextMapperContractBuilder(clusterRepresentation)
				.addStructureRepresentationData(structureFileOf(clusterRepresentation))
				.addSagaRefactorizationData(gridFsService.getFile(clusterRepresentationId + "_refactorization"))
				.buildContract()
				.getBytes());
		zipOutputStream.closeEntry();
		zipOutputStream.close();
	}

	/** The file of the cluster representation's software system's Structure representation, which the export requires (D-051). */
	private InputStream structureFileOf(ClusterRepresentation clusterRepresentation) throws IOException {
		Representation structure = representationRepository.findBySoftwareSystemIdAndType(clusterRepresentation.getSoftwareSystem().getId(), STRUCTURE)
				.orElseThrow(() -> new RuntimeException("No representation with type " + STRUCTURE));
		return gridFsService.getFile(structure.getId());
	}

	/**
	 * The software system's context with the representation as input and, for a cluster representation, the Similarity it was clustered from,
	 * whose kind the Similarity-kind family answers with.
	 */
	private AvailabilityContext contextOf(Representation representation) {
		AvailabilityContext context = FeatureFamilies.scanned()
				.contextFor(representationRepository.findBySoftwareSystemId(representation.getSoftwareSystem().getId()))
				.withInput(representation);
		return representation instanceof ClusterRepresentation ? context.withInput(((ClusterRepresentation) representation).getSimilarity()) : context;
	}
}
