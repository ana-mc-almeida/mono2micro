package pt.ist.socialsoftware.mono2micro.decomposition;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Drives the pipeline over the REST API, exactly as the frontend does.
 *
 * <p>This is the regression net. It is pinned only to HTTP paths, JSON shapes and type
 * strings, so an internal refactor of the backend should leave it untouched. When a
 * restructure ticket changes an endpoint, it changes that endpoint's path and payload here,
 * and never the assertions of the tests that call it. It is also the
 * only implementation that exercises the polymorphic {@code @JsonSubTypes} dispatch on the
 * {@code type} discriminator — the fan-out that adding a new similarity variant has to get
 * right in five registries at once.
 */
class HttpDecompositionPipeline implements DecompositionPipeline {

	private final TestRestTemplate rest;
	private final String base;

	/** The fixture folder to read representation files from, e.g. {@code quizzes-tutor}. */
	private final String caseName;

	HttpDecompositionPipeline(TestRestTemplate rest, int port, String caseName) {
		this.rest = rest;
		this.base = "http://localhost:" + port + "/mono2micro";
		this.caseName = caseName;
	}

	@Override
	public String layer() {
		return "http";
	}

	@Override
	public String createSoftwareSystem(String softwareSystemName) {
		ResponseEntity<JsonNode> response = rest.postForEntity(
				base + "/softwareSystems/create?softwareSystemName={name}", null, JsonNode.class, softwareSystemName);

		require(response, HttpStatus.CREATED, "create software system " + softwareSystemName);
		return response.getBody().path("id").asText();
	}

	@Override
	public void addRepresentations(String softwareSystemId, SimilarityCase similarityCase) {
		require(uploadRepresentations(softwareSystemId, similarityCase), HttpStatus.CREATED, "add representations to " + softwareSystemId);
	}

	/** Uploads the case's representation files and returns the response as it is, for tests of a refused upload. */
	ResponseEntity<String> uploadRepresentations(String softwareSystemId, SimilarityCase similarityCase) {
		MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();

		// Index-aligned repeated parts: kinds[i] describes files[i].
		// LinkedHashMap keeps the group's declared order, which the backend relies on only in
		// that it pairs the two lists by position.
		for (Map.Entry<String, String> representation : similarityCase.representations().entrySet()) {
			byte[] content = RepresentationFiles.read(caseName, representation.getValue());
			form.add("kinds", representation.getKey());
			form.add("files", filePart(content, caseName + representation.getValue()));
		}

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.MULTIPART_FORM_DATA);

		return rest.exchange(
				base + "/softwareSystems/{id}/import",
				HttpMethod.POST,
				new HttpEntity<>(form, headers),
				String.class,
				softwareSystemId);
	}

	@Override
	public String createSimilarity(String softwareSystemId, SimilarityCase similarityCase) {
		ResponseEntity<JsonNode> response = rest.exchange(
				base + "/softwareSystems/{id}/similarities/create",
				HttpMethod.POST,
				new HttpEntity<>(similarityBody(similarityCase, similarityCase.kindName()), jsonHeaders()),
				JsonNode.class,
				softwareSystemId);

		require(response, HttpStatus.CREATED, "create similarity on " + softwareSystemId);

		// A duplicate request also returns 201, with the existing similarity.
		return response.getBody().path("id").asText();
	}

	/** The status of a Similarity request, for a test that expects it refused. */
	HttpStatus requestSimilarity(String softwareSystemId, SimilarityCase similarityCase) {
		return requestSimilarity(softwareSystemId, similarityCase, similarityCase.kindName());
	}

	/** The status of a request for a Similarity of {@code kindName} with the case's settings, for a test that expects it refused. */
	HttpStatus requestSimilarity(String softwareSystemId, SimilarityCase similarityCase, String kindName) {
		return rest.exchange(base + "/softwareSystems/{id}/similarities/create", HttpMethod.POST,
				new HttpEntity<>(similarityBody(similarityCase, kindName), jsonHeaders()), String.class, softwareSystemId)
				.getStatusCode();
	}

	private static Map<String, Object> similarityBody(SimilarityCase similarityCase, String kindName) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("type", similarityCase.similarityType());
		body.put("kindName", kindName);
		body.put("linkageType", "average");
		body.put("profileId", similarityCase.profileId());
		body.put("settings", similarityCase.settings());

		// Class and Entity Vectorization take no weights: their DTOs have no such field, and
		// sending one would be silently dropped rather than rejected.
		if (!similarityCase.aggregationCriteria().isEmpty())
			body.put("aggregationCriteria", similarityCase.aggregationCriteria());
		return body;
	}

	/** The response to the profile selector's request: the profiles offered for a Similarity of {@code kindName}, or 422 when none is. */
	ResponseEntity<JsonNode> getOfferedProfiles(String softwareSystemId, String kindName) {
		return rest.getForEntity(base + "/softwareSystems/{id}/profiles?kindName={kindName}", JsonNode.class, softwareSystemId, kindName);
	}

	/** The software system's Similarity kinds record: each kind with whether it is offered (D-013). */
	JsonNode getAvailableSimilarityKinds(String softwareSystemId) {
		return getJson("/softwareSystems/{id}/similarities/available", softwareSystemId).path("features");
	}

	/** What a Similarity kind's form starts from: its name and default weights. */
	JsonNode getSimilarityKind(String kindName) {
		return getJson("/similarityKinds/{name}", kindName);
	}

	/** The status of a request for a Similarity kind's description, for a test that expects it refused. */
	HttpStatus requestSimilarityKind(String kindName) {
		return rest.getForEntity(base + "/similarityKinds/{name}", String.class, kindName).getStatusCode();
	}

	/** The Similarities created on the software system: those that read its representations. */
	JsonNode getSimilarities(String softwareSystemId) {
		return getJson("/softwareSystems/{id}/similarities", softwareSystemId);
	}

	/** The software system's cards, each with its {@code metrics} and {@code outdated} (see {@link #withMetrics(JsonNode)}). */
	JsonNode getSoftwareSystemClusterRepresentations(String softwareSystemId) {
		return withMetrics(getJson("/softwareSystems/{id}/getSoftwareSystemClusterRepresentations", softwareSystemId));
	}

	void deleteRepresentation(String representationId) {
		require(
				delete("/representation/{id}/delete", representationId),
				HttpStatus.OK,
				"delete representation " + representationId);
	}

	/** Deletes one cluster representation's editing chain, as the card's delete button does with the root's id. */
	void deleteClusterRepresentation(String clusterRepresentationId) {
		require(
				delete("/clusterRepresentation/{id}/delete", clusterRepresentationId),
				HttpStatus.OK,
				"delete the editing chain of " + clusterRepresentationId);
	}

	/** The status of a request to delete the chain {@code clusterRepresentationId} is the root of, for a test that expects it refused. */
	HttpStatus requestClusterRepresentationDeletion(String clusterRepresentationId) {
		return delete("/clusterRepresentation/{id}/delete", clusterRepresentationId).getStatusCode();
	}

	/** The status of a request to delete a representation as an uploaded one, for a test that expects it refused. */
	HttpStatus requestRepresentationDeletion(String representationId) {
		return delete("/representation/{id}/delete", representationId).getStatusCode();
	}

	/** Runs the SciPy operation on the Similarity, cut into 3 clusters, and returns its output's id. */
	@Override
	public String createClusterRepresentation(String similarityId) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("type", "SciPy Clustering");
		body.put("cutType", "N");
		body.put("cutValue", 3);

		ResponseEntity<JsonNode> response = runOperation(similarityId, body);
		require(response, HttpStatus.CREATED, "run SciPy on " + similarityId);
		return response.getBody().path("id").asText();
	}

	/** Runs the algorithm operation {@code body} describes on the Similarity, and returns the response as it is. */
	ResponseEntity<JsonNode> runOperation(String similarityId, Map<String, Object> body) {
		return rest.exchange(
				base + "/similarities/{id}/operations",
				HttpMethod.POST,
				new HttpEntity<>(body, jsonHeaders()),
				JsonNode.class,
				similarityId);
	}

	@Override
	public Map<String, List<String>> getClusters(String clusterRepresentationId) {
		return clusterNames(getJson("/clusterRepresentation/{id}/getClusters", currentPosition(clusterRepresentationId)));
	}

	/**
	 * The id of the current position of the editing chain {@code clusterRepresentationId} belongs to. A test holds the id the card holds, its
	 * chain's root, and every read goes to the current position, as the view's do (ticket 12).
	 */
	String currentPosition(String clusterRepresentationId) {
		return getJson("/clusterRepresentation/{id}/currentPosition", clusterRepresentationId).path("id").asText();
	}

	/**
	 * Cluster name → sorted entity names, from any JSON whose elements are clusters with a
	 * {@code name} and {@code elements} — the clusters endpoint's object and the export's array
	 * alike, so a change to that shape is one change here.
	 */
	static Map<String, List<String>> clusterNames(JsonNode clusters) {
		Map<String, List<String>> names = new TreeMap<>();
		for (JsonNode cluster : clusters) {
			List<String> entities = new ArrayList<>();
			cluster.path("elements").forEach(element -> entities.add(element.path("name").asText()));
			Collections.sort(entities);
			names.put(cluster.path("name").asText(), entities);
		}
		return names;
	}

	/** Entity name → id, read from the cluster representation's clusters. Edit requests address entities by id. */
	Map<String, Short> entityIds(String clusterRepresentationId) {
		Map<String, Short> ids = new TreeMap<>();
		for (JsonNode cluster : getJson("/clusterRepresentation/{id}/getClusters", currentPosition(clusterRepresentationId)))
			for (JsonNode element : cluster.path("elements")) {
				Short previous = ids.put(element.path("name").asText(), (short) element.path("id").asInt());
				if (previous != null)
					throw new AssertionError("Entity " + element.path("name").asText() + " appears more than once in " + clusterRepresentationId);
			}
		return ids;
	}

	// Manual editing. Each body is the one ClusterView.js sends. The entity lists of split and
	// transfer are comma-joined id strings, while form cluster takes cluster name → id array.

	void merge(String clusterRepresentationId, String cluster1, String cluster2, String newName) {
		Map<String, Object> body = operation("MergeOperation");
		body.put("cluster1Name", cluster1);
		body.put("cluster2Name", cluster2);
		body.put("newName", newName);
		edit(clusterRepresentationId, body);
	}

	void split(String clusterRepresentationId, String originalCluster, String newCluster, List<Short> entityIds) {
		Map<String, Object> body = operation("SplitOperation");
		body.put("originalCluster", originalCluster);
		body.put("newCluster", newCluster);
		body.put("entities", joined(entityIds));
		edit(clusterRepresentationId, body);
	}

	void transfer(String clusterRepresentationId, String fromCluster, String toCluster, List<Short> entityIds) {
		Map<String, Object> body = operation("TransferOperation");
		body.put("fromCluster", fromCluster);
		body.put("toCluster", toCluster);
		body.put("entities", joined(entityIds));
		edit(clusterRepresentationId, body);
	}

	void rename(String clusterRepresentationId, String clusterName, String newClusterName) {
		Map<String, Object> body = operation("RenameOperation");
		body.put("clusterName", clusterName);
		body.put("newClusterName", newClusterName);
		edit(clusterRepresentationId, body);
	}

	void formCluster(String clusterRepresentationId, String newCluster, Map<String, List<Short>> entityIdsByCluster) {
		Map<String, Object> body = operation("FormClusterOperation");
		body.put("newCluster", newCluster);
		body.put("entities", entityIdsByCluster);
		edit(clusterRepresentationId, body);
	}

	/** Returns the status, since an undo with nothing to undo is itself characterized. */
	HttpStatus undo(String clusterRepresentationId) {
		return rest.postForEntity(base + "/clusterRepresentation/{id}/undo", null, String.class, clusterRepresentationId).getStatusCode();
	}

	/** Returns the status, since a redo with nothing to redo is itself characterized. */
	HttpStatus redo(String clusterRepresentationId) {
		return rest.postForEntity(base + "/clusterRepresentation/{id}/redo", null, String.class, clusterRepresentationId).getStatusCode();
	}

	/** {@code {"undo": bool, "redo": bool}}. */
	JsonNode canUndoRedo(String clusterRepresentationId) {
		return getJson("/clusterRepresentation/{id}/canUndoRedo", clusterRepresentationId);
	}

	/** Every manual operation, offered or withheld for the representation as input: the record's {@code features}. */
	JsonNode availableManualOperations(String representationId) {
		return getJson("/representations/{id}/operations/available", representationId).path("features");
	}

	/** Takes a snapshot of the chain's current position, as the Snapshot button does. */
	void snapshot(String clusterRepresentationId) {
		ResponseEntity<String> response = rest.postForEntity(base + "/clusterRepresentation/{id}/snapshot", null, String.class, clusterRepresentationId);
		require(response, HttpStatus.OK, "snapshot " + clusterRepresentationId);
	}

	/** Saves the graph layout of exactly this cluster representation, as the Save button does with the view's id. */
	void saveGraphLayout(String clusterRepresentationId, String graphLayout) {
		ResponseEntity<String> response = rest.exchange(base + "/clusterRepresentation/{id}/graphLayout", HttpMethod.PUT,
				new HttpEntity<>(graphLayout, jsonHeaders()), String.class, clusterRepresentationId);
		require(response, HttpStatus.OK, "save the graph layout of " + clusterRepresentationId);
	}

	/** The graph layout saved for exactly this cluster representation; 404 when none was. */
	ResponseEntity<String> getGraphLayout(String clusterRepresentationId) {
		return rest.getForEntity(base + "/clusterRepresentation/{id}/graphLayout", String.class, clusterRepresentationId);
	}

	// Quality assessment.

	/**
	 * The chain's current position as stored, as the view reads it: metrics are those of its last calculation (see {@link #withMetrics(JsonNode)}
	 * and {@link #withClusterMetrics}).
	 */
	JsonNode getClusterRepresentation(String clusterRepresentationId) {
		return withClusterMetrics(withMetrics(getJson("/clusterRepresentation/{id}/currentPosition", clusterRepresentationId)));
	}

	/**
	 * The Update Metrics button: the cluster representation after recalculating its metrics if an edit made them outdated. The button's answer is
	 * the metrics alone (D-047), so the card is read after it, and the answer is put into it.
	 */
	JsonNode updateClusterRepresentation(String clusterRepresentationId) {
		ResponseEntity<JsonNode> response = rest.postForEntity(
				base + "/clusterRepresentation/{id}/updateMetrics", null, JsonNode.class, currentPosition(clusterRepresentationId));
		require(response, HttpStatus.OK, "update the metrics of " + clusterRepresentationId);
		return withClusterMetrics(withMetrics(getJson("/clusterRepresentation/{id}/currentPosition", clusterRepresentationId), response.getBody()));
	}

	/**
	 * The card, or each card of a list, in its shape before ticket 13, with its {@code metrics} and {@code outdated}: since D-047 a card carries
	 * neither, and a list's cards have theirs read at once, as stored, by the cards' ids.
	 */
	private JsonNode withMetrics(JsonNode cards) {
		List<JsonNode> each = new ArrayList<>();
		if (cards.isArray())
			cards.forEach(each::add);
		else
			each.add(cards);
		if (each.isEmpty())
			return cards;

		String ids = each.stream().map(card -> card.path("id").asText()).collect(Collectors.joining(","));
		JsonNode metrics = getJson("/clusterRepresentations/metrics?ids={ids}", ids);
		for (JsonNode card : each) {
			JsonNode cardMetrics = metrics.get(card.path("id").asText());
			if (cardMetrics == null)
				throw new AssertionError("No metrics for card " + card.path("id").asText() + " in " + metrics);
			withMetrics(card, cardMetrics);
		}
		return cards;
	}

	private static JsonNode withMetrics(JsonNode card, JsonNode metrics) {
		((ObjectNode) card).set("metrics", metrics.path("metrics"));
		((ObjectNode) card).set("outdated", metrics.path("outdated"));
		return card;
	}

	/**
	 * The card in its shape before ticket 13, each cluster with its {@code metrics}: since D-044 the card's clusters carry none, and each cluster's
	 * metrics are read from the metric table's endpoint. Only an up-to-date card gets them, since that read brings an outdated one up to date, which
	 * a test of {@code outdated} must not see; no test reads a cluster's metrics from an outdated card.
	 */
	private JsonNode withClusterMetrics(JsonNode card) {
		if (card.path("outdated").asBoolean())
			return card;
		JsonNode clusterMetrics = getJson("/clusterRepresentation/{id}/clusterMetrics", card.path("id").asText());
		card.path("clusters").fields().forEachRemaining(cluster -> ((ObjectNode) cluster.getValue()).set("metrics", clusterMetrics.path(cluster.getKey())));
		return card;
	}

	/** The metric table's read: each cluster's metrics by cluster name, recalculated first if an edit made them outdated (D-044). */
	JsonNode getClusterMetrics(String clusterRepresentationId) {
		return getJson("/clusterRepresentation/{id}/clusterMetrics", currentPosition(clusterRepresentationId));
	}

	/** Functionality metrics, keyed by functionality name under {@code functionalities}. */
	JsonNode getFunctionalities(String clusterRepresentationId) {
		return getJson("/accesses/{id}/getFunctionalitiesAndFunctionalitiesClusters", currentPosition(clusterRepresentationId));
	}

	/** The names of the cluster representation's functionalities, sorted. */
	List<String> functionalityNames(String clusterRepresentationId) {
		List<String> names = new ArrayList<>();
		getFunctionalities(clusterRepresentationId).path("functionalities").forEach(functionality -> names.add(functionality.path("name").asText()));
		Collections.sort(names);
		return names;
	}

	/**
	 * MoJo and Purity of the second cluster representation against the first, under {@code analysisList}. The response is in its shape before
	 * ticket 13: since D-047 each cluster representation's metrics come beside it, as {@code clusterRepresentation1Metrics} and
	 * {@code clusterRepresentation2Metrics}, and here they are put back into it, as {@code metrics}.
	 */
	JsonNode compare(String clusterRepresentation1Id, String clusterRepresentation2Id) {
		ResponseEntity<JsonNode> response = rest.postForEntity(
				base + "/comparison/{one}/{two}", null, JsonNode.class, currentPosition(clusterRepresentation1Id), currentPosition(clusterRepresentation2Id));
		require(response, HttpStatus.OK, "compare " + clusterRepresentation1Id + " with " + clusterRepresentation2Id);
		ObjectNode comparison = (ObjectNode) response.getBody();
		for (String clusterRepresentation : Arrays.asList("clusterRepresentation1", "clusterRepresentation2"))
			((ObjectNode) comparison.path(clusterRepresentation)).set("metrics", comparison.remove(clusterRepresentation + "Metrics"));
		return comparison;
	}

	// Expert import.

	/**
	 * Uploads an expert clustering for a similarity, and returns the cluster representation it creates.
	 *
	 * <p>The file is {@code {"clusters": {name: [entity id, ...]}}}.
	 */
	String createExpertClusterRepresentation(String similarityId, String expertName, byte[] expertFile) {
		ResponseEntity<String> response = importExpertClustering(similarityId, expertName, expertFile);

		require(response, HttpStatus.CREATED, "import expert clustering " + expertName + " for " + similarityId);

		for (JsonNode clusterRepresentation : getClusterRepresentations(similarityId))
			if (clusterRepresentation.path("expert").asBoolean() && clusterRepresentation.path("name").asText().endsWith(" " + expertName))
				return clusterRepresentation.path("id").asText();

		throw new AssertionError("The expert import of " + expertName + " returned success, but no expert cluster representation exists for "
				+ similarityId + ".");
	}

	/** Uploads an expert clustering into its Similarity's software system and returns the response as it is, for tests of a refused import. */
	ResponseEntity<String> importExpertClustering(String similarityId, String expertName, byte[] expertFile) {
		return importExpertClustering(getJson("/similarity/{id}/getSimilarity", similarityId).path("softwareSystemId").asText(), similarityId, expertName,
				expertFile);
	}

	/** Uploads an expert clustering into a software system, measured with a Similarity, and returns the response as it is. */
	ResponseEntity<String> importExpertClustering(String softwareSystemId, String similarityId, String expertName, byte[] expertFile) {
		MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
		form.add("kinds", "Expert Clustering");
		form.add("files", filePart(expertFile, expertName + ".json"));
		form.add("similarityId", similarityId);
		form.add("name", expertName);

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.MULTIPART_FORM_DATA);

		return rest.exchange(
				base + "/softwareSystems/{id}/import",
				HttpMethod.POST,
				new HttpEntity<>(form, headers),
				String.class,
				softwareSystemId);
	}

	/** The algorithm operations' derivation record for the Similarity: each operation, whether it is offered, and what it failed. */
	JsonNode availableOperations(String similarityId) {
		return getJson("/similarities/{id}/operations/available", similarityId).path("features");
	}

	/** Requests a recommendation, or finds the equal one, and returns it as the backend describes it, completion flag included. */
	JsonNode requestRecommendation(Map<String, Object> request) {
		ResponseEntity<JsonNode> response = rest.exchange(
				base + "/recommendation/createRecommendation",
				HttpMethod.PUT,
				new HttpEntity<>(request, jsonHeaders()),
				JsonNode.class);
		require(response, HttpStatus.CREATED, "request a recommendation");
		return response.getBody();
	}

	JsonNode getRecommendationResult(String recommendationId) {
		return getJson("/recommendation/{id}/getRecommendationResult", recommendationId);
	}

	/** Saves the named candidates of the recommendation, as the frontend's Create button does (APIService.createRecommendationClusterRepresentations). */
	void saveRecommendationCandidates(String recommendationId, List<String> names) {
		MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
		names.forEach(name -> form.add("clusterRepresentationNames", name));
		// As the frontend does: Spring splits a lone value on its commas, and a candidate's name has some
		form.add("clusterRepresentationNames", "");
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.MULTIPART_FORM_DATA);

		ResponseEntity<String> response = rest.exchange(
				base + "/recommendation/{id}/createClusterRepresentations",
				HttpMethod.POST,
				new HttpEntity<>(form, headers),
				String.class,
				recommendationId);
		require(response, HttpStatus.OK, "save candidates " + names + " of " + recommendationId);
	}

	void deleteSimilarity(String similarityId) {
		require(
				delete("/similarity/{id}/delete", similarityId),
				HttpStatus.OK,
				"delete similarity " + similarityId);
	}

	/** The Similarity's cards, each with its {@code metrics} and {@code outdated} (see {@link #withMetrics(JsonNode)}). */
	JsonNode getClusterRepresentations(String similarityId) {
		return withMetrics(getJson("/similarities/{id}/clusterRepresentations", similarityId));
	}

	// Export to Context Mapper.

	/** The raw response: the status is the export gate, and the body is a zip when it opens. */
	ResponseEntity<byte[]> export(String clusterRepresentationId) {
		return rest.getForEntity(base + "/clusterRepresentation/{id}/export", byte[].class, currentPosition(clusterRepresentationId));
	}

	/** The exports' derivation record for the chain's current position, which the card shows the export from (ticket 15, D-051). */
	JsonNode availableExports(String clusterRepresentationId) {
		return getJson("/representations/{id}/exports/available", currentPosition(clusterRepresentationId)).path("features");
	}

	/**
	 * Asks the functionality refactoring tool to refactor every functionality of a
	 * cluster representation, which is what the export reads alongside the Structure representation.
	 *
	 * <p>The tool answers at once and keeps working in the background, so the export is not
	 * ready until it finishes. The body is what the frontend's {@code refactorSoftwareSystem} sends.
	 */
	void refactorFunctionalities(String refactorToolAddress, String clusterRepresentationId) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("cluster_representation_id", currentPosition(clusterRepresentationId));
		body.put("functionality_names", new ArrayList<>());
		body.put("data_dependence_threshold", 0);
		body.put("minimize_sum_of_complexities", false);
		body.put("refactor_time_out_secs", 5);
		body.put("override_previous", true);

		ResponseEntity<String> response = rest.exchange(
				refactorToolAddress + "/api/v1/refactor",
				HttpMethod.POST,
				new HttpEntity<>(body, jsonHeaders()),
				String.class);

		require(response, HttpStatus.OK, "refactor the functionalities of " + clusterRepresentationId);
	}

	String representationId(String softwareSystemId, String representationType) {
		return getJson("/softwareSystems/{id}/representation/{type}/getSoftwareSystemRepresentation", softwareSystemId, representationType)
				.path("id").asText();
	}

	JsonNode getRepresentation(String representationId) {
		return getJson("/representation/{id}/getRepresentation", representationId);
	}

	/** The status of a request for a representation by id, for a test that expects it refused. */
	HttpStatus requestRepresentation(String representationId) {
		return rest.getForEntity(base + "/representation/{id}/getRepresentation", String.class, representationId).getStatusCode();
	}

	/** The status of a request for the software system's representation of a kind, for a test that expects it refused. */
	HttpStatus requestSoftwareSystemRepresentation(String softwareSystemId, String representationType) {
		return rest.getForEntity(base + "/softwareSystems/{id}/representation/{type}/getSoftwareSystemRepresentation", String.class,
				softwareSystemId, representationType).getStatusCode();
	}

	/** The software system's ID-to-entity map, as the views read it. */
	ResponseEntity<String> getIdToEntity(String softwareSystemId) {
		return rest.getForEntity(base + "/softwareSystems/{id}/getIdToEntity", String.class, softwareSystemId);
	}

	/** The status of a request for the ID-to-entity map at its route before ticket 36, for a test that expects it gone. */
	HttpStatus requestIdToEntityAtTheOldRoute(String softwareSystemId) {
		return rest.getForEntity(base + "/representation/{id}/getIdToEntity", String.class, softwareSystemId).getStatusCode();
	}

	/** Returns the new profile's id. */
	String createProfile(String representationId, String profileName) {
		ResponseEntity<JsonNode> response = rest.postForEntity(
				base + "/representation/{id}/addProfile?profile={name}", null, JsonNode.class, representationId, profileName);

		require(response, HttpStatus.CREATED, "create profile " + profileName);
		return response.getBody().path("id").asText();
	}

	/** {@code {profiles: [{id, name, units}], unassigned: [...]}} */
	JsonNode getProfiles(String representationId) {
		return getJson("/representation/{id}/getProfiles", representationId);
	}

	/** A null target moves the units to Unassigned. */
	void moveUnits(String representationId, List<String> units, String targetProfileId) {
		String url = base + "/representation/{id}/moveUnits" + (targetProfileId == null ? "" : "?targetProfileId=" + targetProfileId);
		ResponseEntity<String> response = rest.exchange(url, HttpMethod.POST, new HttpEntity<>(units, jsonHeaders()), String.class, representationId);

		require(response, HttpStatus.OK, "move " + units + " to " + targetProfileId);
	}

	void deleteProfile(String profileId) {
		require(
				delete("/profile/{id}/delete", profileId),
				HttpStatus.OK,
				"delete profile " + profileId);
	}

	@Override
	public int representationCount(String softwareSystemId) {
		return getJson("/softwareSystems/{id}/getRepresentations", softwareSystemId).size();
	}

	@Override
	public void deleteSoftwareSystem(String softwareSystemId) {
		require(
				delete("/softwareSystems/{id}/delete", softwareSystemId),
				HttpStatus.OK,
				"delete software system " + softwareSystemId);
	}

	private Map<String, Object> operation(String type) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("type", type);
		return body;
	}

	private void edit(String clusterRepresentationId, Map<String, Object> body) {
		ResponseEntity<String> response = rest.exchange(
				base + "/clusterRepresentation/{id}/operations",
				HttpMethod.POST,
				new HttpEntity<>(body, jsonHeaders()),
				String.class,
				clusterRepresentationId);

		require(response, HttpStatus.OK, body.get("type") + " on " + clusterRepresentationId + " with " + body);
	}

	private static String joined(List<Short> ids) {
		return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
	}

	private HttpEntity<ByteArrayResource> filePart(byte[] content, String filename) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		ByteArrayResource resource = new ByteArrayResource(content) {
			@Override
			public String getFilename() {
				return filename;
			}
		};
		return new HttpEntity<>(resource, headers);
	}

	private HttpHeaders jsonHeaders() {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		return headers;
	}

	private ResponseEntity<String> delete(String path, String id) {
		return rest.exchange(base + path, HttpMethod.DELETE, null, String.class, id);
	}

	/** The graph view's edges for one of the cluster representation's information blocks, each with its distance. */
	JsonNode getEdgeWeights(String clusterRepresentationId, String informationBlock) {
		return getJson("/clusterRepresentation/{id}/{block}/getEdgeWeights", clusterRepresentationId, informationBlock);
	}

	private JsonNode getJson(String path, Object... uriVariables) {
		ResponseEntity<JsonNode> response = rest.getForEntity(base + path, JsonNode.class, uriVariables);
		require(response, HttpStatus.OK, "GET " + path);
		return response.getBody();
	}

	private void require(ResponseEntity<?> response, HttpStatus expected, String what) {
		if (response.getStatusCode() != expected)
			throw new AssertionError("Could not " + what + ": expected " + expected
					+ " but got " + response.getStatusCode()
					+ (response.getBody() == null ? "" : "\nBody: " + response.getBody()));
	}
}
