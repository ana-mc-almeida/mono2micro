package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service;

import org.json.JSONException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pt.ist.socialsoftware.mono2micro.clusteringAlgorithm.Expert;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.history.service.HistoryService;
import pt.ist.socialsoftware.mono2micro.operation.Operation;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.similarity.repository.SimilarityRepository;
import pt.ist.socialsoftware.mono2micro.utils.export.ContextMapperContractBuilder;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;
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
	HistoryService historyService;

	@Autowired
	RepresentationRepository representationRepository;

	@Autowired
	GridFsService gridFsService;

	public void createExpertClusterRepresentation(String similarityId, String expertName, Optional<MultipartFile> expertFile) throws Exception {
		Similarity similarity = similarityRepository.getById(similarityId);
		Expert expert = new Expert();

		ClusterRepresentation clusterRepresentation = expert.generateClusters(similarity, expertName, expertFile,
				clusterRepresentationRepository.findNamesBySimilarityId(similarityId));

		setupClusterRepresentation(clusterRepresentation);
	}

	public void setupClusterRepresentation(ClusterRepresentation clusterRepresentation) throws Exception {
		clusterRepresentation.setup();
		clusterRepresentation.calculateMetrics();

		historyService.saveHistory(clusterRepresentation.getHistory());
		clusterRepresentationRepository.save(clusterRepresentation);
		similarityRepository.save(clusterRepresentation.getSimilarity());
	}

	public ClusterRepresentation updateClusterRepresentation(String clusterRepresentationId) throws Exception {
		ClusterRepresentation clusterRepresentation = getClusterRepresentationById(clusterRepresentationId);
		if (clusterRepresentation.isOutdated()) {
			clusterRepresentation.update();
			clusterRepresentation.calculateMetrics();
			clusterRepresentation.setOutdated(false);
			clusterRepresentationRepository.save(clusterRepresentation);
		}
		return clusterRepresentation;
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
	 * Deletes the cluster representation and its information blocks' files. It knows nothing of editing chains: deleting one through the REST API
	 * goes through the editing chain, which deletes the whole chain.
	 */
	public void deleteClusterRepresentation(ClusterRepresentation clusterRepresentation) {
		clusterRepresentation.deleteProperties();
		historyService.deleteHistory(clusterRepresentation.getHistory());
		clusterRepresentationRepository.deleteById(clusterRepresentation.getId());
	}

	/** The graph layout the frontend saved for the cluster representation, or null if it saved none. */
	public String getGraphLayout(String clusterRepresentationId) {
		return getClusterRepresentationById(clusterRepresentationId).getGraphLayout();
	}

	/** Saves the graph layout of the cluster representation, replacing the one it had: the one field that changes after creation (D-016). */
	public void saveGraphLayout(String clusterRepresentationId, String graphLayout) {
		ClusterRepresentation clusterRepresentation = getClusterRepresentationById(clusterRepresentationId);
		clusterRepresentation.setGraphLayout(graphLayout);
		clusterRepresentationRepository.save(clusterRepresentation);
	}

	/** Applies a manual operation to the cluster representation, recording it in its history, and saves both. */
	public void applyOperation(String clusterRepresentationId, Operation operation) {
		ClusterRepresentation clusterRepresentation = getClusterRepresentationById(clusterRepresentationId);
		operation.execute(clusterRepresentation);
		historyService.saveHistory(clusterRepresentation.getHistory());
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

	public void snapshotClusterRepresentation(String clusterRepresentationId) throws Exception {
		ClusterRepresentation clusterRepresentation = updateClusterRepresentation(clusterRepresentationId);
		Set<String> clusterRepresentationNames = clusterRepresentationRepository.findNamesBySimilarityId(clusterRepresentation.getSimilarity().getId());

		String snapshotName = clusterRepresentation.getName() + " SNAPSHOT";
		if (clusterRepresentationNames.contains(snapshotName)) {
			int i = 1;
			do {
				i++;
			} while (clusterRepresentationNames.contains(snapshotName + "(" + i + ")"));
			snapshotName = snapshotName + "(" + i + ")";
		}

		ClusterRepresentation snapshotClusterRepresentation = clusterRepresentation.snapshotClusterRepresentation(snapshotName);

		clusterRepresentationRepository.save(snapshotClusterRepresentation);
	}
}