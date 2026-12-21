package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring;

import org.springframework.data.mongodb.repository.MongoRepository;

/** The underscore walks the output reference, which Spring Data turns into a DBRef. */
public interface OperationRepository extends MongoRepository<Operation, String> {
	boolean existsByOutput_Id(String representationId);

	void deleteByOutput_Id(String representationId);
}
