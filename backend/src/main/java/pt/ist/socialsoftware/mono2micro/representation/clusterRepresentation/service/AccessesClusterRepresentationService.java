package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service;

import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DirectedAcyclicGraph;
import org.json.JSONException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.FunctionalityRedesign;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.LocalTransaction;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.dto.FunctionalityDto;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.similarity.domain.SimilarityScipy;
import pt.ist.socialsoftware.mono2micro.utils.Utils;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AccessesRepresentation.ACCESSES;
import static pt.ist.socialsoftware.mono2micro.representation.domain.Representation.ACCESSES_TYPE;

@Service
public class AccessesClusterRepresentationService {
	@Autowired
	ClusterRepresentationService clusterRepresentationService;

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	@Autowired
	FunctionalityService functionalityService;

	@Autowired
	RepresentationRepository representationRepository;

	@Autowired
	GridFsService gridFsService;

	@Autowired
	MetricsRecordService metricsRecordService;

	/** The functionality view: each functionality with its redesigns and metrics, after recomputing outdated metrics (D-041). */
	public Map<String, Object> getFunctionalitiesAndFunctionalitiesClusters(String clusterRepresentationId) throws Exception {
		ClusterRepresentation clusterRepresentation = clusterRepresentationService.getClusterRepresentationById(clusterRepresentationId);
		MetricsRecord record = metricsRecordService.upToDateMetricsOf(clusterRepresentation);
		AccessesInformation accessesInformation = (AccessesInformation) clusterRepresentation.getRepresentationInformationByType(ACCESSES_TYPE);

		Map<String, Set<Cluster>> functionalitiesClusters = Utils.getFunctionalitiesClusters(
				clusterRepresentation.getEntityIDToClusterName(),
				clusterRepresentation.getClusters(),
				accessesInformation.getFunctionalities().values()
		);

		Map<String, Object> response = new HashMap<>();
		Map<String, Functionality> functionalities = accessesInformation.getFunctionalities();
		Map<String, List<FunctionalityRedesign>> functionalityRedesignsPerFunctionality = functionalities.values().stream()
				.collect(Collectors.toMap(Functionality::getName, functionalityService::getFunctionalityRedesigns));
		Map<String, FunctionalityDto> functionalitiesWithRedesigns = functionalities.values().stream()
				.map(functionality -> new FunctionalityDto(functionality, functionalityRedesignsPerFunctionality.get(functionality.getName()),
						record.functionalityMetrics(functionality.getName())))
				.collect(Collectors.toMap(FunctionalityDto::getName, functionalityDto -> functionalityDto));
		response.put("functionalities", functionalitiesWithRedesigns);
		response.put("functionalitiesClusters", functionalitiesClusters);

		return response;
	}

	/**
	 * The views' metric table and modal: each cluster, and the functionalities that access it. An outdated cluster representation is brought up to
	 * date first, since its update creates again the functionalities an edit dropped. The clusters' metrics are read on their own (D-044).
	 */
	public Map<String, Object> getClustersAndClustersFunctionalities(String clusterRepresentationId) throws Exception {
		ClusterRepresentation clusterRepresentation = clusterRepresentationService.getClusterRepresentationById(clusterRepresentationId);
		metricsRecordService.upToDateMetricsOf(clusterRepresentation);

		Map<String, List<Functionality>> clustersFunctionalities = Utils.getClustersFunctionalities(clusterRepresentation);

		Map<String, Object> response = new HashMap<>();
		response.put("clusters", clusterRepresentation.getClusters());
		response.put("clustersFunctionalities", clustersFunctionalities);

		return response;
	}

	public Utils.GetSerializableLocalTransactionsGraphResult getLocalTransactionGraphForFunctionality(String clusterRepresentationId, String functionalityName)
			throws JSONException, IOException {
		ClusterRepresentation clusterRepresentation = clusterRepresentationRepository.getById(clusterRepresentationId);
		AccessesInformation accessesInformation = (AccessesInformation) clusterRepresentation.getRepresentationInformationByType(ACCESSES_TYPE);
		SimilarityScipy similarity = (SimilarityScipy) clusterRepresentation.getSimilarity();
		AccessesRepresentation representation = (AccessesRepresentation) representationRepository
				.findBySoftwareSystemIdAndType(similarity.getSoftwareSystem().getId(), ACCESSES)
				.orElseThrow(() -> new RuntimeException("No representation with type " + ACCESSES));

		DirectedAcyclicGraph<LocalTransaction, DefaultEdge> functionalityLocalTransactionsGraph = accessesInformation.getFunctionality(functionalityName)
				.createLocalTransactionGraphFromScratch(
						gridFsService.getFile(representation.getId()),
						similarity.getTracesMaxLimit(),
						similarity.getTraceType(),
						clusterRepresentation.getEntityIDToClusterName());

		return Utils.getSerializableLocalTransactionsGraph(functionalityLocalTransactionsGraph);
	}
}
