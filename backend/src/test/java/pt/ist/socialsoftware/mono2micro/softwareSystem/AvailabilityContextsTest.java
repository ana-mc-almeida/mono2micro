package pt.ist.socialsoftware.mono2micro.softwareSystem;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.feature.AvailabilityContext;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures.Fixture;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.StructureRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.StructureKind;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The availability context of a software system, from its representations and the inputs a caller adds (D-052). No Spring and no Mongo. */
public class AvailabilityContextsTest {

	private final Fixture system = SoftwareSystemFixtures.accessesBased();
	private final AvailabilityContexts availabilityContexts = new AvailabilityContexts(SoftwareSystemFixtures.repositoryServing(system));

	@Test
	public void theSystemsRepresentationKindsArePresent() {
		AvailabilityContext context = availabilityContexts.contextOf(system.getId());

		assertThat(context.isPresent(AccessesRepresentation.class)).isTrue();
		assertThat(context.isPresent(StructureRepresentation.class)).isFalse();
	}

	@Test
	public void eachInputsFeaturesArePresent() {
		Similarity structureSimilarity = mock(Similarity.class);
		when(structureSimilarity.getKindName()).thenReturn(StructureKind.STRUCTURE);

		AvailabilityContext context = availabilityContexts.contextOf(system.getId(), new StructureRepresentation(), structureSimilarity);

		assertThat(context.isPresent(AccessesRepresentation.class)).isTrue();
		assertThat(context.isPresent(StructureRepresentation.class)).isTrue();
		assertThat(context.isPresent(StructureKind.class)).isTrue();
	}

	@Test
	public void withoutInputsNoInputsFeaturesArePresent() {
		assertThat(availabilityContexts.contextOf(system.getId()).isPresent(StructureKind.class)).isFalse();
	}
}
