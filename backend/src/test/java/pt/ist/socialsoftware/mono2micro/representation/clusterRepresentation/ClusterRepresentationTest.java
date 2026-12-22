package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.RepositoryInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.StructureInformation;
import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A cluster representation is a representation of its Similarity's software system, and is saved only with one (D-010, D-015). */
public class ClusterRepresentationTest {

	private final SoftwareSystem system = new SoftwareSystem("system");

	@Test
	public void itIsARepresentationOfItsSimilaritysSoftwareSystem() {
		ClusterRepresentation clusterRepresentation = new PartitionsClusterRepresentation(similarityOf(system));

		assertThat(clusterRepresentation).isInstanceOf(Representation.class);
		assertThat(clusterRepresentation.getSoftwareSystem()).isSameAs(system);
		assertThatCode(clusterRepresentation::requireSimilarityOfItsSoftwareSystem).doesNotThrowAnyException();
	}

	@Test
	public void oneWithoutASimilarityIsRefused() {
		assertThatThrownBy(new PartitionsClusterRepresentation()::requireSimilarityOfItsSoftwareSystem)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("is measured with no Similarity");
	}

	@Test
	public void oneMeasuredWithASimilarityOfAnotherSoftwareSystemIsRefused() {
		ClusterRepresentation clusterRepresentation = new PartitionsClusterRepresentation(similarityOf(system));
		clusterRepresentation.setSoftwareSystem(new SoftwareSystem("other"));

		assertThatThrownBy(clusterRepresentation::requireSimilarityOfItsSoftwareSystem)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("but its Similarity");
	}

	@Test
	public void itIsNotAMonolithRepresentation() {
		assertThat(new PartitionsClusterRepresentation()).isNotInstanceOf(MonolithRepresentation.class);
	}

	/** Inside the backend a block is found by its class (D-050). */
	@Test
	public void anInformationBlockIsFoundByItsClass() {
		ClusterRepresentation clusterRepresentation = new PartitionsClusterRepresentation();
		AccessesInformation accesses = new AccessesInformation();
		StructureInformation structure = new StructureInformation();
		clusterRepresentation.addRepresentationInformation(accesses);
		clusterRepresentation.addRepresentationInformation(structure);

		assertThat(clusterRepresentation.getRepresentationInformation(StructureInformation.class)).isSameAs(structure);
		assertThat(clusterRepresentation.getRepresentationInformation(AccessesInformation.class)).isSameAs(accesses);
	}

	@Test
	public void anInformationBlockItDoesNotHoldIsNull() {
		ClusterRepresentation clusterRepresentation = new PartitionsClusterRepresentation();
		clusterRepresentation.addRepresentationInformation(new AccessesInformation());

		assertThat(clusterRepresentation.getRepresentationInformation(RepositoryInformation.class)).isNull();
	}

	/** The routes that take a block's name still find it by that name, which is its name on the API (D-050). */
	@Test
	public void anInformationBlockIsFoundByItsNameOnTheApi() {
		ClusterRepresentation clusterRepresentation = new PartitionsClusterRepresentation();
		RepositoryInformation repository = new RepositoryInformation();
		clusterRepresentation.addRepresentationInformation(new AccessesInformation());
		clusterRepresentation.addRepresentationInformation(repository);

		assertThat(clusterRepresentation.getRepresentationInformationByName("Repository Based")).isSameAs(repository);
	}

	private static Similarity similarityOf(SoftwareSystem softwareSystem) {
		Similarity similarity = mock(Similarity.class);
		when(similarity.getId()).thenReturn("similarity");
		when(similarity.getSoftwareSystem()).thenReturn(softwareSystem);
		return similarity;
	}
}
