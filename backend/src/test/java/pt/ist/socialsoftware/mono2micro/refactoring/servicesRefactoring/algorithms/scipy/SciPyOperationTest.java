package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.fixtures.InMemoryGridFsService;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SciPyOperationTest {

	@Test
	public void theSimilaritysDendrogramIsCutByTypeAndValue() throws Exception {
		SimilarityScipy similarity = mock(SimilarityScipy.class);
		InMemoryGridFsService gridFsService = new InMemoryGridFsService();
		when(similarity.getId()).thenReturn("similarity");
		when(similarity.getLinkageType()).thenReturn("average");
		when(similarity.getIDToEntityName(gridFsService)).thenReturn(Collections.singletonMap((short) 1, "Order"));
		ScriptsService scriptsService = mock(ScriptsService.class);
		when(scriptsService.get(SciPyOperation.CUT_PATH, "similarity", "average", "N", "3.0"))
				.thenReturn("{\"silhouetteScore\": 0.5, \"clusters\": \"{\\\"0\\\": [1]}\"}");
		SciPyOperation operation = new SciPyOperation("N", 3);

		operation.apply(similarity, gridFsService, scriptsService);

		assertThat(operation.measuredByTheRun()).containsEntry(SciPyOperation.SILHOUETTE_SCORE, 0.5);
	}
}
