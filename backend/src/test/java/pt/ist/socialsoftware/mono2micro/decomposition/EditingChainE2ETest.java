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

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The editing chain over REST, against Mongo (ticket 12): the manual operations a representation offers as input.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("The editing chain over REST")
class EditingChainE2ETest {

	private static final String CASE = "quizzes-tutor";

	@LocalServerPort
	private int port;

	@Autowired
	private TestRestTemplate rest;

	private final List<Runnable> cleanups = new ArrayList<>();

	@AfterEach
	void removeCreatedSoftwareSystems() {
		cleanups.forEach(Runnable::run);
		cleanups.clear();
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
