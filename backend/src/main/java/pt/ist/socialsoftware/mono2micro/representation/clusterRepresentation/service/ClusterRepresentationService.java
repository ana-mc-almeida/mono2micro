package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service;

import org.json.JSONException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pt.ist.socialsoftware.mono2micro.clusteringAlgorithm.Expert;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.similarity.repository.SimilarityRepository;
import pt.ist.socialsoftware.mono2micro.utils.export.ContextMapperContractBuilder;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.StructureRepresentation.STRUCTURE;

@Service
public class ClusterRepresentationService {
	@Autowired
	SimilarityRepository similarityRepository;

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	@Autowired
	RepresentationRepository representationRepository;

	@Autowired
	GridFsService gridFsService;

	@Autowired
	MetricsRecordService metricsRecordService;

	public void createExpertClusterRepresentation(String similarityId, String expertName, Optional<MultipartFile> expertFile) throws Exception {
		Similarity similarity = similarityRepository.getById(similarityId);
		Expert expert = new Expert();

		ClusterRepresentation clusterRepresentation = expert.generateClusters(similarity, expertName, expertFile,
				clusterRepresentationRepository.findNamesBySimilarityId(similarityId));

		setupClusterRepresentation(clusterRepresentation, Collections.emptyMap());
	}

	/**
	 * Sets up the new cluster representation's information blocks, has it measured whole, and saves it, its metrics record first (D-041).
	 * {@code measuredByTheRun} is what the run that produced it measured itself, such as Silhouette Score, which the record keeps beside the
	 * computed metrics.
	 */
	public void setupClusterRepresentation(ClusterRepresentation clusterRepresentation, Map<String, Object> measuredByTheRun) throws Exception {
		clusterRepresentation.setup();
		metricsRecordService.measureNew(clusterRepresentation, measuredByTheRun);

		clusterRepresentationRepository.save(clusterRepresentation);
		similarityRepository.save(clusterRepresentation.getSimilarity());
	}

	public ClusterRepresentation getClusterRepresentationById(String clusterRepresentationId) {
		return clusterRepresentationRepository.getById(clusterRepresentationId);
	}

	public void exportClusterRepresentationToContextMapper(String clusterRepresentationId, ZipOutputStream zipOutputStream) throws IOException, JSONException {
		ClusterRepresentation clusterRepresentation = getClusterRepresentationById(clusterRepresentationId);

		zipOutputStream.putNextEntry(new ZipEntry("m2m_decomposition.json"));
		zipOutputStream.write(new ContextMapperContractBuilder(clusterRepresentation)
				.addStructureRepresentationData(gridFsService.getFile(
						representationRepository.findBySoftwareSystemIdAndType(clusterRepresentation.getSoftwareSystem().getId(), STRUCTURE)
								.orElseThrow(() -> new RuntimeException("No representation with type " + STRUCTURE))
								.getId()))
				.addSagaRefactorizationData(gridFsService.getFile(clusterRepresentationId + "_refactorization"))
				.buildContract()
				.getBytes());
		zipOutputStream.closeEntry();
		zipOutputStream.close();
	}

	/**
	 * Deletes the cluster representation, its information blocks' files and its metrics record. It knows nothing of editing chains: deleting one
	 * through the REST API goes through the editing chain, which deletes the whole chain.
	 */
	public void deleteClusterRepresentation(ClusterRepresentation clusterRepresentation) {
		clusterRepresentation.deleteProperties();
		metricsRecordService.deleteRecordOf(clusterRepresentation.getId());
		clusterRepresentationRepository.deleteById(clusterRepresentation.getId());
	}

	/** The graph layout the frontend saved for the cluster representation, or null if it saved none. */
	public String getGraphLayout(String clusterRepresentationId) {
		return getClusterRepresentationById(clusterRepresentationId).getGraphLayout();
	}

	/**
	 * Saves the graph layout of the cluster representation, replacing the one it had. It is view state, saved in place outside the editing chain, so
	 * undo and redo do not reach it (D-016).
	 */
	public void saveGraphLayout(String clusterRepresentationId, String graphLayout) {
		ClusterRepresentation clusterRepresentation = getClusterRepresentationById(clusterRepresentationId);
		clusterRepresentation.setGraphLayout(graphLayout);
		clusterRepresentationRepository.save(clusterRepresentation);
	}

	public String getEdgeWeights(String clusterRepresentationId, String representationInfo) throws Exception {
		ClusterRepresentation clusterView = getClusterRepresentationById(clusterRepresentationId);
		return clusterView.getEdgeWeights(representationInfo);
	}

	public String getSearchItems(String clusterRepresentationId, String representationInfo) throws Exception {
		ClusterRepresentation clusterView = getClusterRepresentationById(clusterRepresentationId);
		return clusterView.getSearchItems(representationInfo);
	}
}