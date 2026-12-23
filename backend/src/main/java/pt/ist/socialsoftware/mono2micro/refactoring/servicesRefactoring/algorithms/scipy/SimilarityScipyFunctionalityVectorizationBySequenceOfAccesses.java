package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.FunctionalityVectorizationSequenceOfAccessesCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.utils.Acumulator;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.*;

import static pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.FunctionalityVectorizationSequenceOfAccessesKind.SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES;
import static pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.FunctionalityVectorizationSequenceOfAccessesCriterion.FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION;

public class SimilarityScipyFunctionalityVectorizationBySequenceOfAccesses extends SimilarityScipy {
	private static final int INTERVAL = 100;
	private static final int STEP = 10;

	public SimilarityScipyFunctionalityVectorizationBySequenceOfAccesses() {}

	public SimilarityScipyFunctionalityVectorizationBySequenceOfAccesses(String kindName, List<Representation> representations, String name,
			SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto dto) {
		super(kindName, representations, name, dto.getSettings(), dto.getLinkageType(), dto.getAggregationCriteria());
	}

	@Override
	public SimilarityDto toDto() {
		return new SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto(this);
	}

	@Override
	public String getType() {
		return SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES;
	}

	@Override
	public boolean equalsDto(SimilarityDto dto) {
		if (!(dto instanceof SimilarityScipyAccessesAndRepositoryDto))
			return false;

		SimilarityScipyAccessesAndRepositoryDto similarityDto = (SimilarityScipyAccessesAndRepositoryDto) dto;
		return sameSource(similarityDto) &&
				similarityDto.getLinkageType().equals(this.linkageType) &&
				equalCriteria(similarityDto.getAggregationCriteria());
	}

	public void generate(GridFsService gridFsService) throws Exception {
		JSONObject codeEmbeddings = getCodeEmbeddings(gridFsService);
		JSONObject functionalityTraces = getFunctionalityTraces(gridFsService);
		Map<String, Short> entityToId = getEntityToId(gridFsService);

		HashMap<String, Object> matrix = new HashMap<>();
		List<HashMap> entitiesVectors = this.computeEntitiesVectors(codeEmbeddings, entityToId);
		this.computeSequenceOfAccessesFunctionalityVectors(matrix, functionalityTraces, entitiesVectors);

		IDToEntityRepresentation idToEntity = getRepresentation(IDToEntityRepresentation.class);
		AccessesRepresentation accessesInfo = getRepresentation(AccessesRepresentation.class);
		matrix.put("translationFileName", idToEntity.getId());
		matrix.put("accessesFileName", accessesInfo.getId());

		JSONObject matrixJSON = new JSONObject(matrix);

		gridFsService.saveFile(new ByteArrayInputStream(matrixJSON.toString().getBytes()), getId());
	}

	private void computeSequenceOfAccessesFunctionalityVectors(
			HashMap<String, Object> matrix,
			JSONObject functionalityTraces,
			List<HashMap> entitiesVectors
	) throws JSONException {
		List<List<Double>> functionalityVectors = new ArrayList<>();
		List<String> featuresNames = new ArrayList<>();

		FunctionalityVectorizationSequenceOfAccessesCriterion criterion = (FunctionalityVectorizationSequenceOfAccessesCriterion) getCriterionByType(
				FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION);

		Iterator<String> keys = functionalityTraces.keys();

		while (keys.hasNext()) {
			String key = keys.next();
			if (functionalityTraces.get(key) instanceof JSONObject) {
				JSONObject traces = (JSONObject) functionalityTraces.get(key);
				JSONArray trace = traces.getJSONArray("t");
				JSONObject trace_obj = trace.getJSONObject(0);
				JSONArray accesses = trace_obj.getJSONArray("a");

				float count = 0;
				ArrayList<Double> vector = new ArrayList<Double>();
				for (int idx = 0; idx < 384; idx++) {
					vector.add(0.0);
				}

				for (int i = 0; i < accesses.length(); i++) {
					JSONArray access = accesses.getJSONArray(i);
					String accessType = access.getString(0);
					Integer entityId = access.getInt(1);
					float weight = 0;

					if (accessType.equals("R")) {
						weight = criterion.getReadMetricWeight();
					} else {
						weight = criterion.getWriteMetricWeight();
					}
					for (HashMap entity : entitiesVectors) {
						short translationID = (short) entity.get("translationID");
						if (translationID == entityId) {
							ArrayList<Double> code_vector = (ArrayList<Double>) entity.get("codeVector");
							for (int idx = 0; idx < 384; idx++) {
								vector.set(idx, vector.get(idx) + weight * code_vector.get(idx));
							}

							count += weight;
							break;
						}
					}
				}
				if (count > 0) {
					vectorDivision(vector, count);
					functionalityVectors.add(vector);
					featuresNames.add(key);
				}
			}
		}

		matrix.put("elements", featuresNames);
		matrix.put("labels", featuresNames);
		matrix.put("matrix", functionalityVectors);
		matrix.put("clusterPrimitiveType", "Functionality");
	}

	private List<HashMap> computeEntitiesVectors(JSONObject codeEmbeddings, Map<String, Short> entityToId) throws JSONException {
		List<HashMap> entitiesVectors = new ArrayList<>();
		JSONArray packages = codeEmbeddings.getJSONArray("packages");

		for (int i = 0; i < packages.length(); i++) {
			JSONObject pack = packages.getJSONObject(i);
			JSONArray classes = pack.optJSONArray("classes");

			for (int j = 0; j < classes.length(); j++) {
				JSONObject cls = classes.getJSONObject(j);
				JSONArray methods = cls.optJSONArray("methods");
				String classType = cls.getString("type");
				String className = cls.getString("name");

				if (classType.equals("Entity") && !className.endsWith("_Base")) {

					Acumulator acumulator = new Acumulator();
					getAscendedClassesMethodsCodeVectors(packages, acumulator, cls.getString("superQualifiedName"));

					for (int k = 0; k < methods.length(); k++) {
						JSONObject method = methods.getJSONObject(k);
						JSONArray code_vector = method.getJSONArray("codeVector");
						acumulator.addVector(code_vector);
					}

					HashMap<String, Object> entityEmbeddings = new HashMap<String, Object>();
					entityEmbeddings.put("package", pack.getString("name"));
					entityEmbeddings.put("name", className);
					entityEmbeddings.put("translationID", entityToId.get(className));
					entityEmbeddings.put("codeVector", acumulator.getMeanVector());
					entitiesVectors.add(entityEmbeddings);

				}
			}
		}
		return entitiesVectors;
	}

	private Acumulator getAscendedClassesMethodsCodeVectors(
			JSONArray packages,
			Acumulator acumulator,
			String qualifiedName
	)
			throws JSONException {
		if (qualifiedName.isEmpty()) return acumulator;

		String[] splittedStr = qualifiedName.split("[.]");
		StringBuilder packageName = new StringBuilder(splittedStr[0]);
		for (int i = 1; i < splittedStr.length - 1; i++) {
			packageName.append(".").append(splittedStr[i]);
		}
		String className = splittedStr[splittedStr.length - 1];

		JSONObject cls = getClassMethodsCodeVectors(acumulator, packages, packageName.toString(), className);
		if (cls == null) return acumulator;

		return getAscendedClassesMethodsCodeVectors(packages, acumulator, cls.getString("superQualifiedName"));
	}

	public JSONObject getClassMethodsCodeVectors(
			Acumulator acumulator,
			JSONArray packages,
			String packageName,
			String className
	)
			throws JSONException {
		for (int i = 0; i < packages.length(); i++) {
			JSONObject pack = packages.getJSONObject(i);

			if (pack.getString("name").equals(packageName)) {
				JSONArray classes = pack.optJSONArray("classes");

				for (int j = 0; j < classes.length(); j++) {
					JSONObject cls = classes.getJSONObject(j);

					if (cls.getString("name").equals(className)) {
						JSONArray methods = cls.getJSONArray("methods");

						for (int k = 0; k < methods.length(); k++) {
							JSONObject method = methods.getJSONObject(k);
							JSONArray codeVector = method.getJSONArray("codeVector");
							acumulator.addVector(codeVector);
						}

						return cls;
					}
				}
			}
		}
		return null;
	}

	public void vectorDivision(ArrayList<Double> vector, float count) {
		for (int i = 0; i < vector.size(); i++) {
			vector.set(i, vector.get(i) / count);
		}
	}

	private AggregationCriterion getCriterionByType(String type) {
		return getAggregationCriteria().stream().filter(criterion -> criterion.getType().equals(type)).findFirst().orElse(null);
	}

	// FIXME: Maybe delete this method, since it's dead code
	private Map<String, Short> getTranslationIdToEntity(GridFsService gridFsService) throws IOException {
		IDToEntityRepresentation idToEntity = getRepresentation(IDToEntityRepresentation.class);
		return new ObjectMapper().readValue(
				gridFsService.getFileAsString(idToEntity.getId()),
				new TypeReference<Map<Short, String>>() {}
		);
	}

	private JSONObject getFunctionalityTraces(GridFsService gridFsService) throws IOException, JSONException {
		AccessesRepresentation accessesRepresentation = getRepresentation(AccessesRepresentation.class);
		return new JSONObject(
				gridFsService.getFileAsString(accessesRepresentation.getId())
		);
	}

	@Override
	public Set<String> generateMultipleMatrices(
			Recommendation recommendation,
			Set<Short> elements,
			int totalNumberOfWeights,
			GridFsService gridFsService
	) throws Exception {
		JSONObject codeEmbeddings = getCodeEmbeddings(gridFsService);
		JSONObject functionalityTraces = getFunctionalityTraces(gridFsService);
		Map<String, Short> entityToId = getEntityToId(gridFsService);
		IDToEntityRepresentation idToEntity = recommendation.getRepresentation(IDToEntityRepresentation.class);
		AccessesRepresentation accessesInfo = recommendation.getRepresentation(AccessesRepresentation.class);

		int[] weights = new int[totalNumberOfWeights];
		weights[0] = INTERVAL;
		int[] remainders = new int[totalNumberOfWeights];
		remainders[0] = INTERVAL;

		Set<String> similarityMatrices = new HashSet<>();
		getMatrixCombinations(
				similarityMatrices,
				codeEmbeddings,
				functionalityTraces,
				idToEntity.getId(),
				accessesInfo.getId(),
				entityToId,
				weights,
				remainders,
				0,
				gridFsService
		);
		return similarityMatrices;
	}

	private void getMatrixCombinations(
			Set<String> similarityMatrices,
			JSONObject codeEmbeddings,
			JSONObject functionalityTraces,
			String translationFileName,
			String accessesFileName,
			Map<String, Short> entityToId,
			int[] weights,
			int[] remainders,
			int i,
			GridFsService gridFsService
	) throws Exception {
		if (i + 1 == remainders.length) {
			createAndWriteSimilarityMatrix(
					similarityMatrices,
					codeEmbeddings,
					functionalityTraces,
					weights,
					translationFileName,
					accessesFileName,
					entityToId,
					gridFsService
			);
			return;
		} else {
			remainders[i + 1] = remainders[i] - weights[i];
			weights[i + 1] = remainders[i + 1];
			getMatrixCombinations(
					similarityMatrices,
					codeEmbeddings,
					functionalityTraces,
					translationFileName,
					accessesFileName,
					entityToId,
					weights,
					remainders,
					i + 1,
					gridFsService
			);
		}

		weights[i] = weights[i] - STEP;
		if (weights[i] >= 0)
			getMatrixCombinations(
					similarityMatrices,
					codeEmbeddings,
					functionalityTraces,
					translationFileName,
					accessesFileName,
					entityToId,
					weights,
					remainders,
					i,
					gridFsService
			);
	}

	private void createAndWriteSimilarityMatrix(
			Set<String> similarityMatrices,
			JSONObject codeEmbeddings,
			JSONObject functionalityTraces,
			int[] weights,
			String translationFileName,
			String accessesFileName,
			Map<String, Short> entityToId,
			GridFsService gridFsService
	) throws Exception {
		float[] weightsAsFloats = new float[weights.length];
		for (int i = 0; i < weights.length; i++)
			weightsAsFloats[i] = weights[i];

		FunctionalityVectorizationSequenceOfAccessesCriterion criterion = (FunctionalityVectorizationSequenceOfAccessesCriterion) getCriterionByType(
				FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION);

		criterion.setReadMetricWeight(weightsAsFloats[0]);
		criterion.setWriteMetricWeight(weightsAsFloats[1]);

		HashMap<String, Object> matrix = new HashMap<>();
		List<HashMap> entitiesVectors = this.computeEntitiesVectors(codeEmbeddings, entityToId);
		this.computeSequenceOfAccessesFunctionalityVectors(matrix, functionalityTraces, entitiesVectors);
		matrix.put("translationFileName", translationFileName);
		matrix.put("accessesFileName", accessesFileName);
		JSONObject matrixJSON = new JSONObject(matrix);

		StringBuilder similarityMatrixName = new StringBuilder(getId());
		for (float weight : weights)
			similarityMatrixName.append(",").append(getWeightAsString(weight));

		similarityMatrices.add(similarityMatrixName.toString());
		gridFsService.saveFile(new ByteArrayInputStream(matrixJSON.toString().getBytes()), similarityMatrixName.toString());
	}

	public String getWeightAsString(float weight) {
		return Float.toString(weight).replaceAll("\\.?0*$", "");
	}

	@Override
	public String toString() {
		return "SimilarityScipyFunctionalityVectorizationBySequenceOfAccesses";
	}

}
