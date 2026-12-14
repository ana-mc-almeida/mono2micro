package pt.ist.socialsoftware.mono2micro.decomposition;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The monolith representation's endpoints over REST (ticket 36, D-048): the ID-to-entity map is the software system's, and a cluster
 * representation is neither read nor deleted as a monolith representation.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("The monolith representation's endpoints")
class MonolithRepresentationE2ETest {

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
	@DisplayName("The ID-to-entity map is served under the software system, as the uploaded file, and no longer under /representation")
	void theIdToEntityMapIsServedUnderTheSoftwareSystem() {
		HttpDecompositionPipeline pipeline = pipeline();
		String softwareSystem = system(pipeline);

		ResponseEntity<String> idToEntity = pipeline.getIdToEntity(softwareSystem);

		assertThat(idToEntity.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(idToEntity.getBody()).isEqualTo(new String(RepresentationFiles.idToEntity(CASE), StandardCharsets.UTF_8));
		assertThat(rest.getForEntity("http://localhost:" + port + "/mono2micro/representation/{id}/getIdToEntity", String.class, softwareSystem)
				.getStatusCode()).as("the old route").isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	@DisplayName("A cluster representation is refused by id, by kind and for deletion, and is still there")
	void aClusterRepresentationIsRefused() {
		HttpDecompositionPipeline pipeline = pipeline();
		String softwareSystem = system(pipeline);
		String clusterRepresentation = pipeline.createClusterRepresentation(pipeline.createSimilarity(softwareSystem, SimilarityCase.accesses()));
		String kind = pipeline.getClusterRepresentation(clusterRepresentation).path("type").asText();

		assertThat(pipeline.requestRepresentation(clusterRepresentation)).as("by id").isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(pipeline.requestSoftwareSystemRepresentation(softwareSystem, kind)).as("by kind " + kind).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(pipeline.requestRepresentationDeletion(clusterRepresentation)).as("for deletion").isEqualTo(HttpStatus.BAD_REQUEST);

		assertThat(pipeline.getClusterRepresentation(clusterRepresentation).path("id").asText()).isEqualTo(clusterRepresentation);
	}

	private HttpDecompositionPipeline pipeline() {
		Stack.assumeDecompositionStack();
		return new HttpDecompositionPipeline(rest, port, CASE);
	}

	private String system(HttpDecompositionPipeline pipeline) {
		List<String> missing = RepresentationFiles.missing(CASE, SimilarityCase.accesses().fixtureSuffixes());
		assumeTrue(missing.isEmpty(), "No fixture for " + CASE + ": missing " + String.join(", ", missing));

		String softwareSystem = pipeline.createSoftwareSystem(CASE + "-monolith-representation-" + System.nanoTime());
		cleanups.add(() -> pipeline.deleteSoftwareSystem(softwareSystem));
		pipeline.addRepresentations(softwareSystem, SimilarityCase.accesses());
		return softwareSystem;
	}
}
