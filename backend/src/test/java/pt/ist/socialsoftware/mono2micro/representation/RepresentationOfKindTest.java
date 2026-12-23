package pt.ist.socialsoftware.mono2micro.representation;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.StructureRepresentation;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** What computes a Similarity finds each representation it reads by its class, among those its kind requires (D-016). */
public class RepresentationOfKindTest {

	private final List<Representation> representations = SoftwareSystemFixtures.accessesBased().getRepresentations();

	@Test
	public void aRepresentationIsFoundByItsClass() {
		assertThat(representations).contains(Representation.ofKind(AccessesRepresentation.class, representations));
	}

	@Test
	public void aKindThatIsNotAmongThemIsRefusedByName() {
		assertThatThrownBy(() -> Representation.ofKind(StructureRepresentation.class, representations))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("StructureRepresentation");
	}
}
