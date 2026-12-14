package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * The one import entry (D-018): a request goes to the importer that reads its kinds.
 */
@DisplayName("The external import entry")
class ExternalImportServiceTest {

	private final RecordingImporter files = new RecordingImporter("Accesses", "IDToEntity");
	private final RecordingImporter clusters = new RecordingImporter("Expert Clustering");
	private final ExternalImportService service = new ExternalImportService(Arrays.asList(files, clusters), mock(RepresentationRepository.class));

	@Test
	@DisplayName("A request goes to the importer that reads its kinds")
	void aRequestGoesToTheImporterThatReadsItsKinds() throws Exception {
		ExternalImportRequest request = request("IDToEntity", "Accesses");

		service.importFiles(request);

		assertThat(files.imported).containsExactly(request);
		assertThat(clusters.imported).isEmpty();
	}

	@Test
	@DisplayName("An expert clustering's Similarity and name reach its importer")
	void anExpertClusteringsSimilarityAndNameReachItsImporter() throws Exception {
		service.importFiles(new ExternalImportRequest("sys1", Collections.singletonList("Expert Clustering"),
				Collections.singletonList("{}".getBytes()), "similarity1", "expert"));

		assertThat(clusters.imported).hasSize(1);
		ExternalImportRequest received = clusters.imported.get(0);
		assertThat(received.getSimilarityId()).isEqualTo("similarity1");
		assertThat(received.getName()).isEqualTo("expert");
		assertThat(files.imported).isEmpty();
	}

	@Test
	@DisplayName("A request whose kinds two importers read is refused, and nothing is imported")
	void aRequestSpanningTwoImportersIsRefused() {
		assertThatThrownBy(() -> service.importFiles(request("Accesses", "Expert Clustering")))
				.isInstanceOf(IllegalArgumentException.class);

		assertThat(files.imported).isEmpty();
		assertThat(clusters.imported).isEmpty();
	}

	@Test
	@DisplayName("A kind no importer reads is refused, and nothing is imported")
	void aKindNoImporterReadsIsRefused() {
		assertThatThrownBy(() -> service.importFiles(request("Partitions Cluster Representation")))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Partitions Cluster Representation");

		assertThat(files.imported).isEmpty();
		assertThat(clusters.imported).isEmpty();
	}

	@Test
	@DisplayName("A request with no files imports nothing, as when the upload screen's group was uploaded already")
	void aRequestWithNoFilesImportsNothing() throws Exception {
		service.importFiles(request());

		assertThat(files.imported).isEmpty();
		assertThat(clusters.imported).isEmpty();
	}

	@Test
	@DisplayName("Two importers that read one kind stop the boot")
	void twoImportersOfOneKindAreRefused() {
		assertThatThrownBy(() -> new ExternalImportService(Arrays.asList(files, new RecordingImporter("Expert Clustering", "Accesses")),
				mock(RepresentationRepository.class)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Accesses");
	}

	private static ExternalImportRequest request(String... kinds) {
		List<byte[]> contents = new ArrayList<>();
		for (String kind : kinds)
			contents.add(kind.getBytes());
		return new ExternalImportRequest("sys1", Arrays.asList(kinds), contents, null, null);
	}

	private static final class RecordingImporter implements ExternalImporter {
		private final Set<String> kinds;
		private final List<ExternalImportRequest> imported = new ArrayList<>();

		RecordingImporter(String... kinds) {
			this.kinds = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(kinds)));
		}

		@Override
		public Set<String> kinds() {
			return kinds;
		}

		@Override
		public void importFiles(ExternalImportRequest request) {
			imported.add(request);
		}
	}
}
