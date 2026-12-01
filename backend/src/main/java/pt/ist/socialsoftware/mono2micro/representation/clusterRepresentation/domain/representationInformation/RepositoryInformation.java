package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.io.IOUtils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.fileManager.ContextManager;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation.*;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AuthorRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.CommitRepresentation;
import pt.ist.socialsoftware.mono2micro.similarity.domain.SimilarityScipy;
import pt.ist.socialsoftware.mono2micro.similarity.domain.dendrogram.Dendrogram;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AuthorRepresentation.AUTHOR;
import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.CommitRepresentation.COMMIT;
import static pt.ist.socialsoftware.mono2micro.representation.domain.Representation.REPOSITORY_TYPE;

public class RepositoryInformation extends RepresentationInformation {
	private Map<Short, ArrayList<String>> authors = new HashMap<>();
	private Map<Short, Map<Short, Integer>> commitsInCommon = new HashMap<>();
	private Map<Short, Integer> totalCommits = new HashMap<>();
	private Integer totalAuthors;

	public RepositoryInformation() {}

	@Override
	public void setup(ClusterRepresentation clusterRepresentation) throws IOException {
		this.clusterRepresentationId = clusterRepresentation.getId();
		clusterRepresentation.addRepresentationInformation(this);
		setupAuthorsAndCommits(clusterRepresentation);
	}

	@Override
	public void snapshot(ClusterRepresentation snapshotClusterRepresentation, ClusterRepresentation clusterRepresentation) {
		this.clusterRepresentationId = snapshotClusterRepresentation.getId();
		snapshotClusterRepresentation.addRepresentationInformation(this);
		RepositoryInformation repositoryInformation = (RepositoryInformation) clusterRepresentation.getRepresentationInformationByType(REPOSITORY_TYPE);
		this.authors = repositoryInformation.getAuthors();
		this.commitsInCommon = repositoryInformation.getCommitsInCommon();
		this.totalCommits = repositoryInformation.getTotalCommits();
		this.totalAuthors = repositoryInformation.getTotalAuthors();
	}

	@Override
	public String getType() {
		return REPOSITORY_TYPE;
	}

	@Override
	public void update(ClusterRepresentation clusterRepresentation) throws Exception {}

	@Override
	public List<ClusterRepresentationMetricCalculator> getClusterRepresentationMetrics() {
		return new ArrayList<>(Arrays.asList(new TSRMetricCalculator()));
	}

	@Override
	public List<String> getParameters() {
		return new ArrayList<>(Arrays.asList(
				RepresentationInformationParameters.PROFILE_PARAMETER.toString(),
				RepresentationInformationParameters.TRACES_MAX_LIMIT_PARAMETER.toString(),
				RepresentationInformationParameters.TRACE_TYPE_PARAMETER.toString()));
	}

	@Override
	public void deleteProperties() {}

	public Map<Short, ArrayList<String>> getAuthors() {
		return authors;
	}

	public void setAuthors(Map<Short, ArrayList<String>> authors) {
		this.authors = authors;
	}

	public Map<Short, Map<Short, Integer>> getCommitsInCommon() {
		return commitsInCommon;
	}

	public void setCommitsInCommon(Map<Short, Map<Short, Integer>> commitsInCommon) {
		this.commitsInCommon = commitsInCommon;
	}

	public Map<Short, Integer> getTotalCommits() {
		return totalCommits;
	}

	public void setTotalCommits(Map<Short, Integer> totalCommits) {
		this.totalCommits = totalCommits;
	}

	public Integer getTotalAuthors() {
		return totalAuthors;
	}

	public void setTotalAuthors(Integer totalAuthors) {
		this.totalAuthors = totalAuthors;
	}

	public List<String> getAuthorsFromId(Short id) {
		return getAuthors().get(id);
	}

	public void addCommitInCommon(Short entityId, Short commonEntityId, Integer totalCommits) {
		Map<Short, Map<Short, Integer>> localCommitsInCommon = getCommitsInCommon();
		Map<Short, Integer> commits = localCommitsInCommon.getOrDefault(entityId, new HashMap<>());
		commits.put(commonEntityId, totalCommits);
		localCommitsInCommon.put(entityId, commits);
	}

	public void addTotalCommit(Short entityId, Integer totalCommits) {
		getTotalCommits().put(entityId, totalCommits);
	}

	private void setupAuthorsAndCommits(ClusterRepresentation clusterRepresentation) throws IOException {
		GridFsService gridFsService = ContextManager.get().getBean(GridFsService.class);
		AuthorRepresentation authorRepresentation = (AuthorRepresentation) Representation.ofSoftwareSystem(clusterRepresentation.getSoftwareSystem(),
				AUTHOR);
		CommitRepresentation commitRepresentation = (CommitRepresentation) Representation.ofSoftwareSystem(clusterRepresentation.getSoftwareSystem(),
				COMMIT);
		Map<Short, ArrayList<String>> localAuthors = new ObjectMapper().readValue(gridFsService.getFileAsString(authorRepresentation.getId()),
				new TypeReference<Map<Short, ArrayList<String>>>() {});
		Map<String, Map<String, Integer>> commits = new ObjectMapper().readValue(gridFsService.getFileAsString(commitRepresentation.getId()),
				new TypeReference<Map<String, Map<String, Integer>>>() {});

		setAuthors(localAuthors);
		extractNumberOfAuthors(localAuthors);
		extractCommitsInCommon(clusterRepresentation, commits);
	}

	private void extractNumberOfAuthors(Map<Short, ArrayList<String>> filesAndAuthors) {
		Set<String> allAuthors = new HashSet<>();
		for (ArrayList<String> localAuthors : filesAndAuthors.values())
			allAuthors.addAll(localAuthors);
		setTotalAuthors(allAuthors.size());
	}

	private void extractCommitsInCommon(ClusterRepresentation clusterRepresentation, Map<String, Map<String, Integer>> commits) {
		Set<Short> entityIds = clusterRepresentation.getEntityIDToClusterName().keySet();
		for (Short entityId : entityIds) {
			Map<String, Integer> commonEntities = commits.get(entityId.toString());
			if (commonEntities == null) {
				addTotalCommit(entityId, 1);
				Map<Short, Map<Short, Integer>> localCommitsInCommon = getCommitsInCommon();
				localCommitsInCommon.put(entityId, new HashMap<>());
				continue;
			}
			addTotalCommit(entityId, commonEntities.get("total_commits"));

			for (Map.Entry<String, Integer> commonEntity : commonEntities.entrySet()) {
				if (!commonEntity.getKey().equals("total_commits")) {
					Short commonEntityId = Short.parseShort(commonEntity.getKey());
					if (entityIds.contains(commonEntityId))
						addCommitInCommon(entityId, commonEntityId, commonEntity.getValue());
				}
			}
		}
	}

	@Override
	public String getEdgeWeights(ClusterRepresentation clusterRepresentation) throws JSONException, IOException {
		GridFsService gridFsService = ContextManager.get().getBean(GridFsService.class);
		Dendrogram dendrogram = ((SimilarityScipy) clusterRepresentation.getSimilarity()).getDendrogram();
		JSONArray copheneticDistances = new JSONArray(IOUtils.toString(gridFsService.getFile(dendrogram.getCopheneticDistanceName()), StandardCharsets.UTF_8));

		ArrayList<Short> entities = new ArrayList<>(clusterRepresentation.getEntityIDToClusterName().keySet());

		JSONArray edgesJSON = new JSONArray();
		int k = 0;
		for (int i = 0; i < entities.size(); i++) {
			short e1ID = entities.get(i);
			Map<Short, Integer> localCommitsInCommon = getCommitsInCommon().get(e1ID);
			if (localCommitsInCommon == null)
				continue;

			for (int j = i + 1; j < entities.size(); j++) {
				short e2ID = entities.get(j);
				Integer numberOfCommits = localCommitsInCommon.get(e2ID);
				if (numberOfCommits == null)
					continue;

				JSONObject edgeJSON = new JSONObject();
				if (e1ID < e2ID) {
					edgeJSON.put("e1ID", e1ID);
					edgeJSON.put("e2ID", e2ID);
				} else {
					edgeJSON.put("e1ID", e2ID);
					edgeJSON.put("e1ID", e2ID);
				}
				edgeJSON.put("dist", copheneticDistances.getDouble(k));

				// Since the frontend counts the length of the array, numbers are added to count as independent commits
				JSONArray commitJSON = new JSONArray();
				for (int l = 0; l < numberOfCommits; l++)
					commitJSON.put(l);
				edgeJSON.put("commits", commitJSON);

				edgesJSON.put(edgeJSON);
				k++;
			}
		}
		return edgesJSON.toString();
	}

	@Override
	public String getSearchItems(ClusterRepresentation clusterRepresentation) throws JSONException {
		JSONArray searchItems = new JSONArray();

		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			JSONObject clusterItem = new JSONObject();
			clusterItem.put("name", cluster.getName());
			clusterItem.put("type", "Cluster");
			clusterItem.put("id", cluster.getName());
			clusterItem.put("entities", Integer.toString(cluster.getElements().size()));
			searchItems.put(clusterItem);

			for (Element element : cluster.getElements()) {
				JSONObject entityItem = new JSONObject();
				entityItem.put("name", element.getName());
				entityItem.put("type", "Entity");
				entityItem.put("id", String.valueOf(element.getId()));
				entityItem.put("cluster", cluster.getName());
				searchItems.put(entityItem);
			}
		}

		return searchItems.toString();
	}
}
