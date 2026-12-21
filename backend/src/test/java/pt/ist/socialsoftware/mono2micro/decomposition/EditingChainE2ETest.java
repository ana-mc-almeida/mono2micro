package pt.ist.socialsoftware.mono2micro.decomposition;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.Operation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.SnapshotOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.ChainEdit;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.ChainEditRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.merge.MergeOperation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The editing chain over REST, against Mongo (ticket 12): an edit's output is the chain's current position, the card keeps the root's id as its
 * chain's, a snapshot is a chain of its own, the graph layout is kept per representation, and only a chain's root can be deleted, with the whole
 * chain.
 *
 * <p>What each edit, undo and redo does to the clusters is {@code PipelineCharacterizationE2ETest}'s; this class pins what ticket 12 adds. It is
 * also where {@code ChainEditRepository}'s raw queries run against Mongo, beside the snapshots that share its collection (ticket 34).
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("The editing chain over REST")
class EditingChainE2ETest {

	private static final String CASE = "quizzes-tutor";
	private static final String LAYOUT = "{\"property\": \"functionalities\", \"nodes\": [], \"edges\": []}";

	@LocalServerPort
	private int port;

	@Autowired
	private TestRestTemplate rest;

	@Autowired
	private MongoTemplate mongoTemplate;

	@Autowired
	private ChainEditRepository chainEditRepository;

	@Autowired
	private RepresentationRepository representationRepository;

	private final List<Runnable> cleanups = new ArrayList<>();

	@AfterEach
	void removeCreatedSoftwareSystems() {
		cleanups.forEach(Runnable::run);
		cleanups.clear();
	}

	@Test
	@DisplayName("An edit's output becomes the current position, which the card shows, and the card keeps the root's id as its chain's")
	void anEditMovesTheCurrentPosition() {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);

		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");

		String current = pipeline.currentPosition(root);
		assertThat(current).isNotEqualTo(root);
		assertThat(pipeline.currentPosition(current)).as("any position leads to the same current position").isEqualTo(current);
		ManualOperation merge = storedOperations().editFrom(root).orElseThrow(AssertionError::new);
		assertThat(merge).isInstanceOf(MergeOperation.class);
		assertThat(merge.getOutput().getId()).isEqualTo(current);
		assertThat(merge.isUndone()).isFalse();

		JsonNode cards = pipeline.getClusterRepresentations(similarity);
		assertThat(cards).extracting(card -> card.path("chainId").asText()).containsExactly(root);
		assertThat(cards).extracting(card -> card.path("id").asText()).containsExactly(current);
		assertThat(HttpDecompositionPipeline.clusterNames(cards.get(0).path("clusters"))).as("the card shows the current position")
				.containsOnlyKeys("Cluster1", "Merged");
		assertThat(pipeline.getSoftwareSystemClusterRepresentations(cards.get(0).path("softwareSystemId").asText()))
				.extracting(card -> card.path("chainId").asText()).containsExactly(root);
	}

	@Test
	@DisplayName("Undo makes the root current again, and redo the edit's output, which neither deletes")
	void undoAndRedoMoveTheCurrentPosition() {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);
		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");
		String merged = pipeline.currentPosition(root);

		assertThat(pipeline.undo(root)).isEqualTo(HttpStatus.OK);
		assertThat(pipeline.currentPosition(root)).isEqualTo(root);
		assertThat(storedOperations().editFrom(root)).hasValueSatisfying(operation -> assertThat(operation.isUndone()).isTrue());
		assertThat(representationRepository.findById(merged)).as("undo deletes nothing").isPresent();

		assertThat(pipeline.redo(merged)).as("any position of the chain addresses it").isEqualTo(HttpStatus.OK);
		assertThat(pipeline.currentPosition(root)).isEqualTo(merged);
	}

	@Test
	@DisplayName("A new edit after undo deletes the undone branch")
	void aNewEditDeletesTheUndoneBranch() {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);
		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");
		String merged = pipeline.currentPosition(root);
		pipeline.undo(root);

		pipeline.rename(root, "Cluster1", "Renamed");

		assertThat(representationRepository.findById(merged)).isEmpty();
		assertThat(storedOperations().producerOf(merged)).isEmpty();
		assertThat(storedOperations().editFrom(root)).hasValueSatisfying(operation -> assertThat(operation.isUndone()).isFalse());
	}

	@Test
	@DisplayName("Deleting the root deletes every position of the chain; deleting another position is refused")
	void onlyTheRootCanBeDeleted() {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);
		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");
		String merged = pipeline.currentPosition(root);
		pipeline.rename(root, "Cluster1", "Renamed");
		String renamed = pipeline.currentPosition(root);
		pipeline.undo(root);

		assertThat(pipeline.requestClusterRepresentationDeletion(merged)).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(pipeline.requestRepresentationDeletion(root)).as("nor as an uploaded representation").isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(pipeline.currentPosition(root)).isEqualTo(merged);

		assertThat(pipeline.requestClusterRepresentationDeletion(root)).isEqualTo(HttpStatus.OK);

		assertThat(pipeline.getClusterRepresentations(similarity)).isEmpty();
		for (String position : new String[] { root, merged, renamed }) {
			assertThat(representationRepository.findById(position)).as(position).isEmpty();
			assertThat(storedOperations().producerOf(position)).as("the operation producing " + position).isEmpty();
		}
		assertThat(storedOperations().editFrom(root)).isEmpty();
		assertThat(storedOperations().editFrom(merged)).isEmpty();
	}

	@Test
	@DisplayName("A snapshot is a new card, the root of its own chain, with the current position's graph layout, and the original's deletion keeps it")
	void aSnapshotIsAChainOfItsOwn() {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);
		String name = pipeline.getClusterRepresentation(root).path("name").asText();
		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");
		String merged = pipeline.currentPosition(root);
		pipeline.saveGraphLayout(merged, LAYOUT);

		pipeline.snapshot(root);

		JsonNode cards = pipeline.getClusterRepresentations(similarity);
		assertThat(cards).extracting(card -> card.path("name").asText()).containsExactlyInAnyOrder(name, name + " SNAPSHOT");
		String copy = chainNamed(cards, name + " SNAPSHOT");
		assertThat(pipeline.currentPosition(copy)).as("the copy is its own chain's root").isEqualTo(copy);
		assertThat(pipeline.getClusters(copy)).isEqualTo(pipeline.getClusters(root));
		assertThat(pipeline.getGraphLayout(copy).getBody()).isEqualTo(LAYOUT);
		Operation snapshot = storedOperations().producerOf(copy).orElseThrow(AssertionError::new);
		assertThat(snapshot).isInstanceOf(SnapshotOperation.class);
		assertThat(((SnapshotOperation) snapshot).getOriginal().getId()).isEqualTo(merged);
		assertThat(chainEditRepository.editsOfChains(Collections.singletonList(root))).as("a snapshot is not an edit of the chain")
				.extracting(ChainEdit::getOperationId).doesNotContain(snapshot.getId());
		assertThat(pipeline.canUndoRedo(root).path("redo").asBoolean()).isFalse();

		pipeline.deleteClusterRepresentation(root);

		assertThat(pipeline.getClusterRepresentations(similarity)).extracting(card -> card.path("id").asText()).containsExactly(copy);
		assertThat(storedOperations().producerOf(copy)).as("its snapshot operation goes with the original").isEmpty();
	}

	@Test
	@DisplayName("The graph layout is kept per representation: an edit's output has none, and undo shows the input's again")
	void theGraphLayoutIsKeptPerRepresentation() {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);
		assertThat(pipeline.getGraphLayout(root).getStatusCode()).as("none saved yet").isEqualTo(HttpStatus.NOT_FOUND);
		pipeline.saveGraphLayout(root, LAYOUT);

		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");
		assertThat(pipeline.getGraphLayout(pipeline.currentPosition(root)).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

		pipeline.undo(root);
		assertThat(pipeline.getGraphLayout(pipeline.currentPosition(root)).getBody()).isEqualTo(LAYOUT);
	}

	@Test
	@DisplayName("The record offers every manual operation for a cluster representation, and none for an uploaded representation")
	void availableManualOperations() {
		HttpDecompositionPipeline pipeline = pipeline();
		String softwareSystem = system(pipeline);
		String similarity = pipeline.createSimilarity(softwareSystem, SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);

		JsonNode offered = pipeline.availableManualOperations(root);
		assertThat(offered).extracting(feature -> feature.path("name").asText()).containsExactlyInAnyOrder(
				"FormClusterOperation", "MergeOperation", "RenameOperation", "SplitOperation", "TransferOperation");
		assertThat(offered).allMatch(feature -> feature.path("available").asBoolean());

		JsonNode withheld = pipeline.availableManualOperations(pipeline.representationId(softwareSystem, "Accesses"));
		assertThat(withheld).hasSize(5).noneMatch(feature -> feature.path("available").asBoolean());
	}

	private static String chainNamed(JsonNode cards, String name) {
		for (JsonNode card : cards)
			if (card.path("name").asText().equals(name))
				return card.path("chainId").asText();
		throw new AssertionError("No card named " + name + " in " + cards);
	}

	private StoredOperations storedOperations() {
		return new StoredOperations(mongoTemplate);
	}

	private HttpDecompositionPipeline pipeline() {
		Stack.assumeDecompositionStack();
		return new HttpDecompositionPipeline(rest, port, CASE);
	}

	private String system(HttpDecompositionPipeline pipeline) {
		List<String> missing = RepresentationFiles.missing(CASE, SimilarityCase.accesses().fixtureSuffixes());
		assumeTrue(missing.isEmpty(), "No fixture for " + CASE + ": missing " + String.join(", ", missing));

		String softwareSystem = pipeline.createSoftwareSystem(CASE + "-editing-chain-" + System.nanoTime());
		cleanups.add(() -> pipeline.deleteSoftwareSystem(softwareSystem));
		pipeline.addRepresentations(softwareSystem, SimilarityCase.accesses());
		return softwareSystem;
	}
}
