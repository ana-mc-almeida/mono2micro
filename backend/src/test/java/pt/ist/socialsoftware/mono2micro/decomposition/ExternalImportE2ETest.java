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

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The rules the one import entry (D-018) keeps, over REST: a software system holds at most one representation per kind, and an expert clustering is
 * measured with a Similarity of the software system it is imported into (D-015).
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("The external import entry")
class ExternalImportE2ETest {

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
	@DisplayName("Re-sending a kind the software system holds is refused, and nothing is imported")
	void reSendingAKindIsRefused() {
		HttpDecompositionPipeline pipeline = pipeline();
		String softwareSystem = system(pipeline, "resend");

		assertThat(pipeline.uploadRepresentations(softwareSystem, SimilarityCase.accesses()).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

		assertThat(pipeline.representationCount(softwareSystem)).isEqualTo(SimilarityCase.accesses().representations().size());
	}

	@Test
	@DisplayName("An expert clustering measured with another software system's Similarity is refused, and nothing is imported")
	void anExpertClusteringOfAnotherSoftwareSystemsSimilarityIsRefused() {
		HttpDecompositionPipeline pipeline = pipeline();
		String measuredOn = system(pipeline, "similarity");
		String similarity = pipeline.createSimilarity(measuredOn, SimilarityCase.accesses());
		byte[] expertFile = everyEntityInOneCluster(pipeline, pipeline.createClusterRepresentation(similarity));
		// Both systems uploaded the same files, so the file reads the same under either: only the software system differs.
		String importedInto = system(pipeline, "expert");

		assertThat(pipeline.importExpertClustering(importedInto, similarity, "Expert", expertFile).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

		assertThat(pipeline.getClusterRepresentations(similarity)).noneMatch(clusterRepresentation -> clusterRepresentation.path("expert").asBoolean());
		assertThat(pipeline.getSoftwareSystemClusterRepresentations(importedInto)).isEmpty();
		assertThat(pipeline.importExpertClustering(measuredOn, similarity, "Expert", expertFile).getStatusCode())
				.as("the same import into the Similarity's own software system")
				.isEqualTo(HttpStatus.CREATED);
	}

	private static byte[] everyEntityInOneCluster(HttpDecompositionPipeline pipeline, String clusterRepresentation) {
		StringBuilder ids = new StringBuilder();
		for (Short id : pipeline.entityIds(clusterRepresentation).values())
			ids.append(ids.length() == 0 ? "" : ", ").append(id);
		return ("{\"clusters\": {\"All\": [" + ids + "]}}").getBytes(StandardCharsets.UTF_8);
	}

	private HttpDecompositionPipeline pipeline() {
		Stack.assumeDecompositionStack();
		return new HttpDecompositionPipeline(rest, port, CASE);
	}

	private String system(HttpDecompositionPipeline pipeline, String label) {
		List<String> missing = RepresentationFiles.missing(CASE, SimilarityCase.accesses().fixtureSuffixes());
		assumeTrue(missing.isEmpty(), "No fixture for " + CASE + ": missing " + String.join(", ", missing));

		String softwareSystem = pipeline.createSoftwareSystem(CASE + "-import-" + label + "-" + System.nanoTime());
		cleanups.add(() -> pipeline.deleteSoftwareSystem(softwareSystem));
		pipeline.addRepresentations(softwareSystem, SimilarityCase.accesses());
		return softwareSystem;
	}
}
