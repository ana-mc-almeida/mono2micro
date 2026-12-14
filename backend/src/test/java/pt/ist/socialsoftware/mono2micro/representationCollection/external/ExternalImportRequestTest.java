package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * An import request pairs the upload's two lists, kinds and contents, by position.
 */
@DisplayName("An external import request")
class ExternalImportRequestTest {

	@Test
	@DisplayName("Pairs each kind with the content at the same position")
	void pairsEachKindWithItsContent() {
		byte[] idToEntity = "{\"1\": \"A\"}".getBytes();
		byte[] accesses = "{}".getBytes();

		ExternalImportRequest request = new ExternalImportRequest("sys1", Arrays.asList("IDToEntity", "Accesses"),
				Arrays.asList(idToEntity, accesses), null, null);

		assertThat(request.getKinds()).containsExactly("IDToEntity", "Accesses");
		assertThat(request.getFiles()).extracting(ExternalFile::getContent).containsExactly(idToEntity, accesses);
	}

	@Test
	@DisplayName("Keeps the Similarity and the expert's name an expert clustering comes with")
	void keepsTheSimilarityAndTheExpertsName() {
		ExternalImportRequest request = new ExternalImportRequest("sys1", Collections.singletonList("Expert Clustering"),
				Collections.singletonList("{}".getBytes()), "similarity1", "expert");

		assertThat(request.getSimilarityId()).isEqualTo("similarity1");
		assertThat(request.getName()).isEqualTo("expert");
	}

	@Test
	@DisplayName("A request with neither list has no files")
	void aRequestWithNeitherListHasNoFiles() {
		assertThat(new ExternalImportRequest("sys1", null, null, null, null).getFiles()).isEmpty();
	}

	@Test
	@DisplayName("A different number of kinds and contents is refused")
	void kindsAndContentsThatDoNotPairAreRefused() {
		assertThatThrownBy(() -> new ExternalImportRequest("sys1", Arrays.asList("IDToEntity", "Accesses"),
				Collections.singletonList("{}".getBytes()), null, null))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("Kinds without contents are refused")
	void kindsWithoutContentsAreRefused() {
		assertThatThrownBy(() -> new ExternalImportRequest("sys1", Collections.singletonList("Accesses"), null, null, null))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
