package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityRepository;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.Map;

@Service
public class ClusterRepresentationService {
	@Autowired
	SimilarityRepository similarityRepository;

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	@Autowired
	MetricsRecordService metricsRecordService;

	@Autowired
	FunctionalityService functionalityService;

	@Autowired
	FunctionalityRepository functionalityRepository;

	@Autowired
	GridFsService gridFsService;

	/**
	 * Sets up the new cluster representation's information blocks, has it measured whole, and saves it, its metrics record first (D-041).
	 * {@code measuredByTheRun} is what the run that produced it measured itself, such as Silhouette Score, which the record keeps beside the
	 * computed metrics.
	 */
	public void setupClusterRepresentation(ClusterRepresentation clusterRepresentation, Map<String, Object> measuredByTheRun) throws Exception {
		clusterRepresentation.setup(gridFsService, functionalityRepository);
		metricsRecordService.measureNew(clusterRepresentation, measuredByTheRun);

		clusterRepresentationRepository.save(clusterRepresentation);
		similarityRepository.save(clusterRepresentation.getSimilarity());
	}

	public ClusterRepresentation getClusterRepresentationById(String clusterRepresentationId) {
		return clusterRepresentationRepository.getById(clusterRepresentationId);
	}

	/**
	 * Deletes the cluster representation, its information blocks' files and its metrics record. It knows nothing of editing chains: deleting one
	 * through the REST API goes through the editing chain, which deletes the whole chain.
	 */
	public void deleteClusterRepresentation(ClusterRepresentation clusterRepresentation) {
		clusterRepresentation.deleteProperties(gridFsService, functionalityService);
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
		return clusterView.getEdgeWeights(representationInfo, gridFsService);
	}

	public String getSearchItems(String clusterRepresentationId, String representationInfo) throws Exception {
		ClusterRepresentation clusterView = getClusterRepresentationById(clusterRepresentationId);
		return clusterView.getSearchItems(representationInfo);
	}
}