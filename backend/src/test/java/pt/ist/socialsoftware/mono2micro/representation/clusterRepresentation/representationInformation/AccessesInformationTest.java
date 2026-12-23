package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import pt.ist.socialsoftware.mono2micro.fixtures.InMemoryGridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.Functionality;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** The files an Accesses information block leaves behind when it is deleted: none of its own. */
public class AccessesInformationTest {

	@Test
	public void deletingItDeletesItsRedesignsAndItsSagaDataAndNothingElse() {
		InMemoryGridFsService gridFsService = new InMemoryGridFsService();
		FunctionalityService functionalityService = new FunctionalityService();
		ReflectionTestUtils.setField(functionalityService, "gridFsService", gridFsService);
		ReflectionTestUtils.setField(functionalityService, "functionalityRepository", mock(FunctionalityRepository.class));

		AccessesInformation accesses = new AccessesInformation();
		accesses.setClusterRepresentationId("deleted");
		Functionality functionality = new Functionality("Checkout");
		functionality.addFunctionalityRedesign("Monolith Trace", "redesign-1");
		functionality.addFunctionalityRedesign("Pivot", "redesign-2");
		accesses.addFunctionality(functionality);
		gridFsService.saveFile("redesign-1", "{}");
		gridFsService.saveFile("redesign-2", "{}");
		gridFsService.saveFile("deleted_refactorization", "{}");
		gridFsService.saveFile("kept_refactorization", "{}");

		accesses.deleteProperties(gridFsService, functionalityService);

		assertThat(gridFsService.fileNames()).containsExactly("kept_refactorization");
	}
}
