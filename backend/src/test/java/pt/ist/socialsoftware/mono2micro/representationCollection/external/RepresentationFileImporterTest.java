package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The representation-file importer")
class RepresentationFileImporterTest {

	@Test
	@DisplayName("Reads every representation kind a software system uploads, and no cluster representation kind")
	void readsEveryUploadedKind() {
		assertThat(new RepresentationFileImporter().kinds()).containsExactlyInAnyOrder(
				"Accesses", "IDToEntity", "EntityToID", "Changes Authorship", "File Changes", "Code Embeddings", "Structure");
	}
}
