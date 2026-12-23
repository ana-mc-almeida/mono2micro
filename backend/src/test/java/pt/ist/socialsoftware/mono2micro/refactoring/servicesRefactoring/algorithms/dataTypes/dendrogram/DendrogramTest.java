package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.dataTypes.dendrogram;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class DendrogramTest {

	@Test
	public void aDendrogramIsCreatedForASimilaritysMatrixAndKeepsTheNamesOfTheFilesSaved() {
		ScriptsService scriptsService = mock(ScriptsService.class);
		when(scriptsService.get(Dendrogram.CREATE_PATH, "similarity", "matrix", "average"))
				.thenReturn("{\"dendrogramName\": \"image\", \"copheneticDistanceName\": \"distances\"}");

		Dendrogram dendrogram = new Dendrogram("similarity", "matrix", "average", scriptsService);

		assertThat(dendrogram.getDendrogramName()).isEqualTo("image");
		assertThat(dendrogram.getCopheneticDistanceName()).isEqualTo("distances");
	}
}
