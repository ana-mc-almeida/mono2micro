package pt.ist.socialsoftware.mono2micro.decomposition;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordRepository;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation.CohesionMetricCalculator;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SciPyOperation;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The metrics records over REST, against Mongo (ticket 13, D-011, D-041): the algorithm run's record keeps its Silhouette Score, an edit's copy is
 * outdated until the first read that shows metrics recomputes it, a second read computes nothing, a snapshot keeps the Silhouette Score, and
 * deleting a chain or a Similarity deletes its records.
 *
 * <p>The metric values are {@code PipelineCharacterizationE2ETest}'s; this class pins when they are computed and where they are kept. It is also
 * where {@code MetricsRecordRepository}'s queries on the cluster representation reference run against Mongo.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("The metrics records over REST")
class MetricsRecordE2ETest {

	private static final String CASE = "quizzes-tutor";
	private static final String SILHOUETTE_SCORE = SciPyOperation.SILHOUETTE_SCORE;
	private static final String COHESION = CohesionMetricCalculator.COHESION;

	@LocalServerPort
	private int port;

	@Autowired
	private TestRestTemplate rest;

	@Autowired
	private MetricsRecordRepository metricsRecordRepository;

	private final List<Runnable> cleanups = new ArrayList<>();

	@AfterEach
	void removeCreatedSoftwareSystems() {
		cleanups.forEach(Runnable::run);
		cleanups.clear();
	}

	@Test
	@DisplayName("An edit's copy drops the Silhouette Score and is outdated until the first read recomputes it, and a second read computes nothing")
	void anEditIsRecomputedOnItsFirstRead() {
		HttpDecompositionPipeline pipeline = pipeline();
		String root = pipeline.createClusterRepresentation(pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses()));
		JsonNode algorithmRun = pipeline.getClusterRepresentation(root);
		assertThat(algorithmRun.path("metrics").has(SILHOUETTE_SCORE)).as("from the algorithm run").isTrue();

		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");

		JsonNode merged = pipeline.getClusterRepresentation(root);
		assertThat(merged.path("outdated").asBoolean()).isTrue();
		assertThat(merged.path("metrics").has(SILHOUETTE_SCORE)).isFalse();
		MetricsRecord copied = recordOf(merged);
		assertThat(copied.clusterMetrics("Merged")).as("its entities changed").isEmpty();
		assertThat(copied.clusterMetrics("Cluster1")).as("its entities did not").isEqualTo(recordOf(algorithmRun).clusterMetrics("Cluster1"));

		pipeline.getFunctionalities(root);

		JsonNode read = pipeline.getClusterRepresentation(root);
		assertThat(read.path("outdated").asBoolean()).as("recomputed by the functionality view, and kept").isFalse();
		assertThat(recordOf(read).clusterMetrics("Merged")).containsKey(COHESION);

		MetricsRecord stored = recordOf(merged);
		stored.addMetric(COHESION, 99.0);
		metricsRecordRepository.save(stored);

		pipeline.getFunctionalities(root);
		pipeline.getClusterMetrics(root);
		pipeline.updateClusterRepresentation(root);

		assertThat(pipeline.getClusterRepresentation(root).path("metrics").path(COHESION).asDouble()).as("not recomputed").isEqualTo(99.0);
	}

	@Test
	@DisplayName("The metric table's read recomputes an outdated edit, and answers each cluster's metrics by cluster name")
	void theMetricTableReadsEachClustersMetrics() {
		HttpDecompositionPipeline pipeline = pipeline();
		String root = pipeline.createClusterRepresentation(pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses()));
		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");

		JsonNode clusterMetrics = pipeline.getClusterMetrics(root);

		List<String> clusters = new ArrayList<>();
		clusterMetrics.fieldNames().forEachRemaining(clusters::add);
		assertThat(clusters).containsExactlyInAnyOrderElementsOf(pipeline.getClusters(root).keySet());
		assertThat(clusterMetrics.path("Merged").has(COHESION)).as("its entities changed, and the read recomputed it").isTrue();
		assertThat(pipeline.getClusterRepresentation(root).path("outdated").asBoolean()).as("and kept").isFalse();
	}

	@Test
	@DisplayName("A rename keeps every metric but the Silhouette Score, and is up to date")
	void aRenameKeepsTheMetrics() {
		HttpDecompositionPipeline pipeline = pipeline();
		String root = pipeline.createClusterRepresentation(pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses()));
		JsonNode algorithmRun = pipeline.getClusterRepresentation(root);
		JsonNode clusterMetrics = pipeline.getClusterMetrics(root);

		pipeline.rename(root, "Cluster1", "Renamed");

		JsonNode renamed = pipeline.getClusterRepresentation(root);
		assertThat(renamed.path("outdated").asBoolean()).isFalse();
		ObjectNode metrics = algorithmRun.path("metrics").deepCopy();
		metrics.remove(SILHOUETTE_SCORE);
		assertThat(renamed.path("metrics")).isEqualTo(metrics);
		assertThat(pipeline.getClusterMetrics(root).path("Renamed")).as("not recomputed, since it is up to date").isEqualTo(clusterMetrics.path("Cluster1"));
	}

	@Test
	@DisplayName("A snapshot keeps its original's metrics, the Silhouette Score included, and deleting a chain deletes its records")
	void aSnapshotKeepsTheSilhouetteScore() {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);
		JsonNode algorithmRun = pipeline.getClusterRepresentation(root);
		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");
		String merged = pipeline.currentPosition(root);
		pipeline.undo(root);

		pipeline.snapshot(root);

		String copy = null;
		for (JsonNode card : pipeline.getClusterRepresentations(similarity))
			if (card.path("name").asText().endsWith(" SNAPSHOT"))
				copy = card.path("id").asText();
		assertThat(copy).isNotNull();
		assertThat(pipeline.getClusterRepresentation(copy).path("metrics")).isEqualTo(algorithmRun.path("metrics"));

		pipeline.deleteClusterRepresentation(root);

		assertThat(metricsRecordRepository.findByClusterRepresentation_Id(root)).isEmpty();
		assertThat(metricsRecordRepository.findByClusterRepresentation_Id(merged)).as("an undone position's").isEmpty();
		assertThat(metricsRecordRepository.findByClusterRepresentation_Id(copy)).as("the snapshot's stays").isPresent();
	}

	@Test
	@DisplayName("Deleting a Similarity deletes the records of every cluster representation clustered from it")
	void deletingASimilarityDeletesItsRecords() {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);
		pipeline.merge(root, "Cluster0", "Cluster2", "Merged");
		String merged = pipeline.currentPosition(root);
		pipeline.snapshot(root);
		List<String> clusterRepresentations = new ArrayList<>(List.of(root, merged));
		for (JsonNode card : pipeline.getClusterRepresentations(similarity))
			if (card.path("name").asText().endsWith(" SNAPSHOT"))
				clusterRepresentations.add(card.path("id").asText());
		assertThat(clusterRepresentations).as("the root, its edit and the snapshot").hasSize(3).doesNotHaveDuplicates()
				.allMatch(id -> metricsRecordRepository.findByClusterRepresentation_Id(id).isPresent());

		pipeline.deleteSimilarity(similarity);

		assertThat(clusterRepresentations).noneMatch(id -> metricsRecordRepository.findByClusterRepresentation_Id(id).isPresent());
	}

	/** The stored metrics record of the cluster representation whose card is {@code card}. */
	private MetricsRecord recordOf(JsonNode card) {
		return metricsRecordRepository.findByClusterRepresentation_Id(card.path("id").asText()).orElseThrow(AssertionError::new);
	}

	private HttpDecompositionPipeline pipeline() {
		Stack.assumeDecompositionStack();
		return new HttpDecompositionPipeline(rest, port, CASE);
	}

	private String system(HttpDecompositionPipeline pipeline) {
		List<String> missing = RepresentationFiles.missing(CASE, SimilarityCase.accesses().fixtureSuffixes());
		assumeTrue(missing.isEmpty(), "No fixture for " + CASE + ": missing " + String.join(", ", missing));

		String softwareSystem = pipeline.createSoftwareSystem(CASE + "-metrics-record-" + System.nanoTime());
		cleanups.add(() -> pipeline.deleteSoftwareSystem(softwareSystem));
		pipeline.addRepresentations(softwareSystem, SimilarityCase.accesses());
		return softwareSystem;
	}
}
