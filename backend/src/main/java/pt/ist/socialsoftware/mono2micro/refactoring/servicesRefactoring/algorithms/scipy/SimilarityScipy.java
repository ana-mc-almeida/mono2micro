package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy;

import com.fasterxml.jackson.core.type.TypeReference;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.data.annotation.Transient;
import pt.ist.socialsoftware.mono2micro.fileManager.ContextManager;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.CodeEmbeddingsRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.EntityToIDRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.dataTypes.dendrogram.Dendrogram;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;

import java.io.IOException;
import java.util.*;

import static pt.ist.socialsoftware.mono2micro.representation.analytical.CodeEmbeddingsRepresentation.CODE_EMBEDDINGS;
import static pt.ist.socialsoftware.mono2micro.representation.entityDictionary.EntityToIDRepresentation.ENTITY_TO_ID;
import static pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation.ID_TO_ENTITY;

public abstract class SimilarityScipy extends Similarity {
	// Used in Clustering Algorithm
	String linkageType;
	private List<AggregationCriterion> aggregationCriteria;
	// Dendrogram created in the Python services
	Dendrogram dendrogram;

	public SimilarityScipy() {}

	public SimilarityScipy(
			String kindName,
			List<Representation> representations,
			String name,
			Map<SimilaritySetting, Object> settings,
			String linkageType,
			List<AggregationCriterion> aggregationCriteria
	) {
		super(kindName, representations, name, settings);
		this.linkageType = linkageType;
		this.aggregationCriteria = aggregationCriteria;
	}

	/** The ID-to-entity map, when the caller already read it: a recommendation's candidates share one. Never stored. */
	@Transient
	private Map<Short, String> idToEntityName;

	/** Uses {@code idToEntityName}, already read by the caller, instead of reading the map again. */
	public void useIDToEntityName(Map<Short, String> idToEntityName) {
		this.idToEntityName = Collections.unmodifiableMap(idToEntityName);
	}

	@Override
	public Map<Short, String> getIDToEntityName() throws IOException {
		if (idToEntityName != null)
			return idToEntityName;
		GridFsService gridFsService = ContextManager.get().getBean(GridFsService.class);
		IDToEntityRepresentation idToEntity = (IDToEntityRepresentation) Representation.ofSoftwareSystem(getSoftwareSystem(), ID_TO_ENTITY);
		return new ObjectMapper().readValue(gridFsService.getFileAsString(idToEntity.getId()), new TypeReference<Map<Short, String>>() {});
	}

	public Map<String, Short> getEntityToId() throws IOException {
		GridFsService gridFsService = ContextManager.get().getBean(GridFsService.class);
		EntityToIDRepresentation entityToId = (EntityToIDRepresentation) Representation.ofSoftwareSystem(getSoftwareSystem(), ENTITY_TO_ID);
		return new ObjectMapper().readValue(gridFsService.getFileAsString(entityToId.getId()), new TypeReference<Map<String, Short>>() {});
	}

	public void matchEntitiesTranslationIds(JSONObject codeEmbeddings)
			throws JSONException, IOException {
		Map<String, Short> translationEntityToIdJson = getEntityToId();
		JSONArray packages = codeEmbeddings.getJSONArray("packages");

		for (int i = 0; i < packages.length(); i++) {
			JSONObject pack = packages.getJSONObject(i);
			JSONArray classes = pack.optJSONArray("classes");

			for (int j = 0; j < classes.length(); j++) {
				JSONObject cls = classes.getJSONObject(j);
				String className = cls.getString("name");

				if (translationEntityToIdJson.containsKey(className)) {
					int entityId = translationEntityToIdJson.get(className);
					cls.put("type", "Entity");
					cls.put("translationID", entityId);
				}
			}
		}
	}

	public JSONObject getCodeEmbeddings(SoftwareSystem softwareSystem) throws IOException, JSONException {
		GridFsService gridFsService = ContextManager.get().getBean(GridFsService.class);

		CodeEmbeddingsRepresentation codeEmbeddingsRepresentation = (CodeEmbeddingsRepresentation) Representation.ofSoftwareSystem(softwareSystem,
				CODE_EMBEDDINGS);
		JSONObject codeEmbeddings = new JSONObject(
				gridFsService.getFileAsString(codeEmbeddingsRepresentation.getId())
		);

		this.matchEntitiesTranslationIds(codeEmbeddings);
		return codeEmbeddings;
	}

	@Override
	public void generate(ScriptsService scriptsService) throws Exception {
		// 1 - Generate Matrix
		GridFsService gridFsService = ContextManager.get().getBean(GridFsService.class);
		generate(gridFsService, this);

		// 2 - Generate Dendrogram
		this.dendrogram = new Dendrogram(getId(), getId(), getLinkageType(), scriptsService);
	}

	/** The dendrogram's cophenetic distances, which SciPy computed. */
	@Override
	public List<Double> getDistancesBetweenElements() throws IOException {
		GridFsService gridFsService = ContextManager.get().getBean(GridFsService.class);
		return new ObjectMapper().readValue(gridFsService.getFileAsString(dendrogram.getCopheneticDistanceName()), new TypeReference<List<Double>>() {});
	}

	@Override
	public void removeProperties() {
		GridFsService gridFsService = ContextManager.get().getBean(GridFsService.class);
		gridFsService.deleteFile(dendrogram.getDendrogramName());
		gridFsService.deleteFile(dendrogram.getCopheneticDistanceName());
	}

	public List<AggregationCriterion> getAggregationCriteria() {
		return aggregationCriteria;
	}

	public void setAggregationCriteria(List<AggregationCriterion> aggregationCriteria) {
		this.aggregationCriteria = aggregationCriteria;
	}

	protected boolean equalCriteria(List<AggregationCriterion> aggregationCriteria) {
		for (int i = 0; i < aggregationCriteria.size(); i++) {
			if (!aggregationCriteria.get(i).equals(getAggregationCriteria().get(i))) {
				return false;
			}
		}

		return true;
	}

	protected int getTotalNumberOfWeights() {
		return getAggregationCriteria().stream().reduce(0, (totalNumberOfWeights, criterion) -> totalNumberOfWeights + criterion.getNumberOfWeights(),
				Integer::sum);
	}

	public String getLinkageType() {
		return linkageType;
	}

	public Dendrogram getDendrogram() {
		return dendrogram;
	}

	public void setDendrogram(Dendrogram dendrogram) {
		this.dendrogram = dendrogram;
	}

	public abstract void generate(GridFsService gridFsService, Similarity similarity) throws Exception;

	public abstract Set<String> generateMultipleMatrices(GridFsService gridFsService, Recommendation recommendation, Set<Short> elements,
			int totalNumberOfWeights) throws Exception;
}
