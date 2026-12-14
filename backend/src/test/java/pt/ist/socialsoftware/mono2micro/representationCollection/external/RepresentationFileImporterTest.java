package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures.Fixture;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.softwareSystem.repository.SoftwareSystemRepository;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AccessesRepresentation.ACCESSES;
import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AuthorRepresentation.AUTHOR;

@DisplayName("The representation-file importer")
class RepresentationFileImporterTest {

	@Test
	@DisplayName("Reads every representation kind the upload groups ask for, and no cluster representation kind")
	void readsEveryUploadedKind() {
		assertThat(new RepresentationFileImporter().kinds())
				.containsAll(UploadGroups.GROUPS.values().stream().flatMap(List::stream).collect(Collectors.toSet()))
				.doesNotContainAnyElementsOf(SelfRegistration.prototypes(ClusterRepresentation.class).keySet());
	}

	@Test
	@DisplayName("A kind the software system holds is refused, and nothing is saved, not even the new kinds beside it")
	void aKindTheSoftwareSystemHoldsIsRefused() {
		Fixture system = SoftwareSystemFixtures.accessesBased();
		RepresentationFileImporter importer = new RepresentationFileImporter();
		importer.softwareSystemRepository = mock(SoftwareSystemRepository.class);
		when(importer.softwareSystemRepository.getById(system.getId())).thenReturn(system.getSoftwareSystem());
		importer.representationRepository = SoftwareSystemFixtures.repositoryServing(system);
		importer.gridFsService = mock(GridFsService.class);

		assertThatThrownBy(() -> importer.importFiles(new ExternalImportRequest(system.getId(), Arrays.asList(AUTHOR, ACCESSES),
				Arrays.asList("{}".getBytes(), "{}".getBytes()), null, null)))
				.isInstanceOf(IllegalArgumentException.class);

		verify(importer.representationRepository, never()).save(any());
		verify(importer.gridFsService, never()).saveFile(any(), anyString());
	}
}
