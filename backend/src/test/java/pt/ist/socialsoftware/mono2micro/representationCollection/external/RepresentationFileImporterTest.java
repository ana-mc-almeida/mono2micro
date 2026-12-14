package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The representation-file importer")
class RepresentationFileImporterTest {

	@Test
	@DisplayName("Reads every representation kind the upload groups ask for, and no cluster representation kind")
	void readsEveryUploadedKind() {
		assertThat(new RepresentationFileImporter().kinds())
				.containsAll(UploadGroups.GROUPS.values().stream().flatMap(List::stream).collect(Collectors.toSet()))
				.doesNotContainAnyElementsOf(SelfRegistration.prototypes(ClusterRepresentation.class).keySet());
	}
}
