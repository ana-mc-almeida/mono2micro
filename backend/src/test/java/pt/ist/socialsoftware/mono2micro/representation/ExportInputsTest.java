package pt.ist.socialsoftware.mono2micro.representation;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.softwareSystem.domain.SoftwareSystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** What a representation brings to an export's availability context (D-052 point 4). */
class ExportInputsTest {

	@Test
	void aMonolithRepresentationBringsOnlyItself() {
		Representation accesses = new AccessesRepresentation();

		assertThat(accesses.exportInputs()).containsExactly(accesses);
	}

	/** Its Similarity's kind is what the Context Mapper export requires (D-051). */
	@Test
	void aClusterRepresentationBringsItselfAndItsSimilarity() {
		Similarity similarity = mock(Similarity.class);
		when(similarity.getSoftwareSystem()).thenReturn(new SoftwareSystem("system"));
		Representation clusterRepresentation = new PartitionsClusterRepresentation(similarity);

		assertThat(clusterRepresentation.exportInputs()).containsExactly(clusterRepresentation, similarity);
	}
}
