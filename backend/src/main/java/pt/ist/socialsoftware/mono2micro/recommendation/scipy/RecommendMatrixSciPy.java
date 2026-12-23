package pt.ist.socialsoftware.mono2micro.recommendation.scipy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.json.JSONArray;
import org.json.JSONObject;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.JsonSubtypeConfiguration;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.recommendation.RecommendationDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.EditingChainService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.Profile;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SciPyOperation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipy;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.dataTypes.dendrogram.Dendrogram;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.utils.Constants;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ForkJoinPool;
import java.util.stream.Collectors;
import pt.ist.socialsoftware.mono2micro.recommendation.RecommendationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;

import static pt.ist.socialsoftware.mono2micro.recommendation.RecommendationsType.RECOMMEND_MATRIX_SCIPY;

public class RecommendMatrixSciPy extends Recommendation {
	private static final int MIN_CLUSTERS = 3, CLUSTER_STEP = 1;
	/**
	 * Reads a candidate's request as the controller reads the frontend's: with the self-registered subtypes, ignoring the fields a type lacks.
	 * Its own mapper, because a domain object cannot be handed Spring's.
	 */
	private static final ObjectMapper JSON = new ObjectMapper()
			.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
			.registerModule(JsonSubtypeConfiguration.subtypesModule());

	private int tracesMaxLimit;
	private Constants.TraceType traceType;
	private String linkageType;
	private List<AggregationCriterion> aggregationCriteria;
	private Set<String> similarityMatricesNames;

	public RecommendMatrixSciPy() {}

	public RecommendMatrixSciPy(RecommendMatrixSciPyDto dto) {
		this.tracesMaxLimit = dto.getTracesMaxLimit();
		this.traceType = dto.getTraceType();
		this.linkageType = dto.getLinkageType();
		this.setCompleted(dto.isCompleted());
		this.aggregationCriteria = dto.getAggregationCriteria();
		this.similarityMatricesNames = new HashSet<>();
	}

	public String getType() {
		return RECOMMEND_MATRIX_SCIPY;
	}

	public boolean requiresClusterTypeConversion() {
		return SimilarityKind.getByName(getKindName()).requiresClusterTypeConversion();
	}

	public int getTracesMaxLimit() {
		return tracesMaxLimit;
	}

	public void setTracesMaxLimit(int tracesMaxLimit) {
		this.tracesMaxLimit = tracesMaxLimit;
	}

	public Constants.TraceType getTraceType() {
		return traceType;
	}

	public void setTraceType(Constants.TraceType traceType) {
		this.traceType = traceType;
	}

	public String getLinkageType() {
		return linkageType;
	}

	public void setLinkageType(String linkageType) {
		this.linkageType = linkageType;
	}

	public Set<String> getSimilarityMatricesNames() {
		return similarityMatricesNames;
	}

	public void setSimilarityMatricesNames(Set<String> similarityMatricesNames) {
		this.similarityMatricesNames = similarityMatricesNames;
	}

	public List<AggregationCriterion> getAggregationCriteria() {
		return aggregationCriteria;
	}

	public void setAggregationCriteria(List<AggregationCriterion> aggregationCriteria) {
		this.aggregationCriteria = aggregationCriteria;
	}

	public List<String> getWeightsNames() {
		List<String> weightsNames = new ArrayList<>();
		for (AggregationCriterion criterion : getAggregationCriteria())
			weightsNames.addAll(criterion.getWeightsNames());
		return weightsNames;
	}

	@Override
	public void deleteProperties(GridFsService gridFsService) {
		gridFsService.deleteFiles(getSimilarityMatricesNames());
	}

	@Override
	public boolean equalsDto(RecommendationDto dto) {
		if (!(dto instanceof RecommendMatrixSciPyDto))
			return false;

		RecommendMatrixSciPyDto recommendMatrixSciPyDto = (RecommendMatrixSciPyDto) dto;

		return Objects.equals(recommendMatrixSciPyDto.getKindName(), getKindName()) &&
				Objects.equals(recommendMatrixSciPyDto.getProfileId(), getProfileId()) &&
				(recommendMatrixSciPyDto.getLinkageType().equals(this.linkageType)) &&
				(recommendMatrixSciPyDto.getTraceType() == this.traceType) &&
				(recommendMatrixSciPyDto.getTracesMaxLimit() == this.tracesMaxLimit);
	}

	public Set<Short> fillElements(GridFsService gridFsService) throws IOException {
		return new TreeSet<>(getIDToEntityName(gridFsService).keySet());
	}

	private int getTotalNumberOfWeights() {
		return getAggregationCriteria().stream().reduce(
				0,
				(totalNumberOfWeights, criterion) -> totalNumberOfWeights + criterion.getNumberOfWeights(),
				Integer::sum
		);
	}

	private List<String> getAllCriteriaTypes() {
		return getAggregationCriteria().stream().map(AggregationCriterion::getType).collect(Collectors.toList());
	}

	public Map<Short, String> getIDToEntityName(GridFsService gridFsService) throws IOException {
		IDToEntityRepresentation idToEntity = getRepresentation(IDToEntityRepresentation.class);
		return new ObjectMapper().readValue(gridFsService.getFileAsString(idToEntity.getId()), new TypeReference<Map<Short, String>>() {});
	}

	@Override
	public void generateRecommendation(
			GridFsService gridFsService,
			RecommendationRepository recommendationRepository,
			FunctionalityRepository functionalityRepository,
			ScriptsService scriptsService
	) {
		// Executes the request in a fork to avoid blocking the user
		ForkJoinPool.commonPool().submit(() -> {
			try {
				// One Similarity of this recommendation's own settings computes every candidate's matrix, named after this recommendation
				SimilarityScipy matrices = (SimilarityScipy) candidateRequest(getAggregationCriteria()).newSimilarity(getRepresentations());
				matrices.setId(getId());
				matrices.setProfile(getProfile());
				setSimilarityMatricesNames(matrices.generateMultipleMatrices(fillElements(gridFsService), getTotalNumberOfWeights(), gridFsService));
				generateCandidates(gridFsService, functionalityRepository, scriptsService);

				recommendationRepository.save(this);
				System.out.println("recommendation ended");
			} catch (Exception e) {
				e.printStackTrace();
			}
		});
	}

	/**
	 * Cuts every matrix into 3 up to the maximum number of clusters, through {@link SciPyOperation}, and writes each candidate's weights, size and
	 * metrics to the result file. A candidate is measured with an unsaved Similarity of its own weights, whose id is its matrix's name, and neither
	 * is kept: saving a candidate is {@link #createClusterRepresentations}.
	 */
	private void generateCandidates(
			GridFsService gridFsService,
			FunctionalityRepository functionalityRepository,
			ScriptsService scriptsService
	) throws Exception {
		JSONArray recommendationJSON = new JSONArray();

		List<String> similarityMatricesNames = new ArrayList<>(getSimilarityMatricesNames());

		Map<Short, String> idToEntity = getIDToEntityName(gridFsService); // read once: every candidate shares it
		int maxClusters = getMaxClusters(idToEntity.size());
		// Upstream's loop for the kinds that require cluster-type conversion tested its stop after each cut, so it also cut at one above the maximum
		// FIXME (Phase 2): whether that extra candidate is intended is open (../implementation/docs/open-questions.md, "A recommendation's candidate
		// loops and comma-joined candidates")
		int lastNumberOfClusters = requiresClusterTypeConversion() ? maxClusters + 1 : maxClusters;
		int numberOfTotalSteps = similarityMatricesNames.size() * (1 + lastNumberOfClusters - MIN_CLUSTERS) / CLUSTER_STEP;
		System.out.println("Number of cluster representations to be made: " + numberOfTotalSteps);

		similarityMatricesNames.parallelStream().forEach(similarityMatrixName -> {
			for (int numberOfClusters = MIN_CLUSTERS; numberOfClusters <= lastNumberOfClusters; numberOfClusters += CLUSTER_STEP) {
				try {
					addRecommendationToJSON(
							recommendationJSON,
							measureCandidate(
									similarityMatrixName,
									numberOfClusters,
									idToEntity,
									gridFsService,
									functionalityRepository,
									scriptsService
							)
					);

					System.out.println("Cluster representation " + recommendationJSON.length() + "/" + numberOfTotalSteps);

					// Every 20 candidates, updates the recommendation results file
					if (recommendationJSON.length() % 20 == 0)
						setRecommendationResult(recommendationJSON, gridFsService);
				} catch (Exception e) {
					// FIXME (Phase 2): a failed candidate is only printed, and the recommendation is still marked completed without it
					// (../implementation/docs/open-questions.md, "A recommendation hides the candidates that failed")
					e.printStackTrace();
				}
			}
		});

		setRecommendationResult(recommendationJSON, gridFsService);
		setCompleted(true);
	}

	/**
	 * Cuts the matrix into {@code numberOfClusters} and describes the candidate: its name, weights, number of clusters, size and metrics. The
	 * candidate is measured in memory: neither it nor its metrics record is saved (D-041).
	 */
	private JSONObject measureCandidate(
			String similarityMatrixName,
			int numberOfClusters,
			Map<Short, String> idToEntity,
			GridFsService gridFsService,
			FunctionalityRepository functionalityRepository,
			ScriptsService scriptsService
	) throws Exception {
		String[] weights = (similarityMatrixName + "," + numberOfClusters).split(",");
		SimilarityScipy similarity = (SimilarityScipy) candidateRequest(criteriaOf(weights)).newSimilarity(getRepresentations());
		similarity.setId(similarityMatrixName);
		similarity.setName(null); // without a name, AccessesInformation saves none of the candidate's functionalities
		similarity.setProfile(getProfile());
		similarity.useIDToEntityName(idToEntity);

		SciPyOperation cut = new SciPyOperation("N", numberOfClusters);
		ClusterRepresentation candidate = cut.apply(similarity, gridFsService, scriptsService);
		candidate.setName(similarityMatrixName + "," + numberOfClusters);
		candidate.setup(gridFsService, functionalityRepository);
		MetricsRecord metricsRecord = MetricsRecord.measured(candidate, cut.measuredByTheRun());

		JSONObject clusterRepresentationJSON = new JSONObject();
		clusterRepresentationJSON.put("name", candidate.getName());
		int i = 1;
		for (String weightName : getWeightsNames())
			clusterRepresentationJSON.put(weightName, weights[i++]);
		clusterRepresentationJSON.put("numberOfClusters", weights[i]);
		clusterRepresentationJSON.put("maxClusterSize", candidate.maxClusterSize());
		for (Map.Entry<String, Object> metric : metricsRecord.getMetrics().entrySet())
			clusterRepresentationJSON.put(metric.getKey(), metric.getValue());
		return clusterRepresentationJSON;
	}

	// This function was created to be sure that no writes are made at the same time
	private synchronized void setRecommendationResult(JSONArray recommendationResult, GridFsService gridFsService) {
		gridFsService.replaceFile(new ByteArrayInputStream(recommendationResult.toString().getBytes()), getRecommendationResultName());
	}

	private synchronized void addRecommendationToJSON(JSONArray arrayJSON, JSONObject clusterRepresentationJSON) {
		arrayJSON.put(clusterRepresentationJSON);
	}

	private static int getMaxClusters(int totalNumberOfEntities) {
		if (totalNumberOfEntities >= 20)
			return 10;
		else if (totalNumberOfEntities >= 10)
			return 5;
		else if (totalNumberOfEntities >= 4)
			return 3;
		else throw new RuntimeException("Number of entities is too small (less than 4)");
	}

	/**
	 * Saves the chosen candidates, each as a {@link SciPyOperation} on the Similarity of its weights and the operation's output (D-016). The
	 * Similarity is the equal one among {@code similarities}, or a new one that reuses the candidate's matrix.
	 */
	@Override
	public void createClusterRepresentations(
			List<Similarity> similarities,
			List<String> clusterRepresentationNames,
			GridFsService gridFsService,
			EditingChainService editingChainService,
			ScriptsService scriptsService
	) throws Exception {
		for (String name : clusterRepresentationNames) {
			String[] properties = name.split(",");

			if (properties.length < 2)
				continue;

			System.out.println("Creating cluster representation with name: " + name);

			SimilarityDto similarityInformation = getSimilarityInformationDto(criteriaOf(properties));

			// Find or create the candidate's Similarity
			SimilarityScipy similarity = (SimilarityScipy) similarities.stream()
					.filter(possibleSimilarity -> possibleSimilarity.equalsDto(similarityInformation)).findFirst().orElse(null);

			if (similarity == null) {
				similarity = (SimilarityScipy) similarityInformation.newSimilarity(getRepresentations());
				similarity.setProfile(getProfile());

				InputStream inputStream = gridFsService.getFile(name.substring(0, name.lastIndexOf(","))); // Gets the previously produced similarity matrix
				gridFsService.saveFile(inputStream, similarity.getId()); // And saves it under the new similarity's id

				// generate dendrogram image
				similarity.setDendrogram(new Dendrogram(similarity.getId(), similarity.getId(), similarity.getLinkageType(), scriptsService));
				similarities.add(similarity); // a later candidate with the same weights reuses it
			}

			editingChainService.run(new SciPyOperation("N", Float.parseFloat(properties[properties.length - 1])), similarity);
		}
	}

	/** This recommendation's criteria, in its order, with the weights a candidate's name gives after its matrix's prefix. */
	private List<AggregationCriterion> criteriaOf(String[] properties) {
		List<AggregationCriterion> localCriteria = new ArrayList<>();
		int i = 1;
		for (String type : getAllCriteriaTypes()) {
			AggregationCriterion criterion = SelfRegistration.newMember(AggregationCriterion.class, type);
			float[] w = new float[criterion.getNumberOfWeights()];
			for (int j = 0; j < w.length; j++)
				w[j] = Float.parseFloat(properties[i++]);
			criterion.setWeightsFromArray(w);
			localCriteria.add(criterion);
		}
		return localCriteria;
	}

	/**
	 * The request for the Similarity a saved candidate with {@code localCriteria} is found or created with.
	 *
	 * @throws UnsupportedOperationException
	 * for a kind whose candidates cannot be saved: a known defect
	 * inherited from upstream (Gap 9, D-027), fixed in Phase 2
	 */
	public SimilarityDto getSimilarityInformationDto(List<AggregationCriterion> localCriteria) {
		if (!SimilarityKind.getByName(getKindName()).savesRecommendationCandidates())
			throw new UnsupportedOperationException("A " + getKindName() + " recommendation's candidates cannot be saved (Gap 9, D-027).");
		return candidateRequest(localCriteria);
	}

	/**
	 * The request for a Similarity of this recommendation's kind, representations, profile and settings, weighed by {@code aggregationCriteria}. It is the
	 * JSON the frontend would send, read through the self-registered request types, so the type that computes the kind picks the request's class
	 * and this recommendation names none.
	 */
	SimilarityDto candidateRequest(List<AggregationCriterion> aggregationCriteria) {
		ObjectNode request = JSON.createObjectNode();
		request.put("type", SimilarityKind.getByName(getKindName()).similarityType());
		request.put("kindName", getKindName());
		request.put("profileId", getProfileId());
		request.put("linkageType", linkageType);
		request.set("settings", JSON.valueToTree(candidateSettings()));
		request.set("aggregationCriteria", JSON.valueToTree(aggregationCriteria));
		try {
			SimilarityDto candidate = JSON.treeToValue(request, SimilarityDto.class);
			candidate.setSoftwareSystemId(getSoftwareSystem().getId());
			candidate.setRepresentationIds(getRepresentationIds());
			candidate.setProfileName(Profile.nameOf(getProfile())); // the generated name shows the profile
			return candidate;
		} catch (JsonProcessingException e) {
			throw new IllegalStateException("A " + getKindName() + " recommendation cannot describe its candidates' Similarity.", e);
		}
	}

	/**
	 * The settings a candidate's Similarity is requested with: the kind's, at this recommendation's values. Its form asks for both trace settings
	 * whatever the kind, so those the kind does not declare are left out.
	 */
	private Map<SimilaritySetting, Object> candidateSettings() {
		SimilarityKind kind = SimilarityKind.getByName(getKindName());
		Map<SimilaritySetting, Object> settings = new EnumMap<>(SimilaritySetting.class);
		settings.put(SimilaritySetting.TRACES_MAX_LIMIT, tracesMaxLimit);
		settings.put(SimilaritySetting.TRACE_TYPE, traceType);
		settings.keySet().retainAll(kind.settings());
		return kind.settingsFor(SimilaritySetting.plainValues(settings));
	}
}
