package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

/**
 * The manual operations, in the same collection as every operation. A query on {@code input} needs its own repository, because only a manual
 * operation has one. The underscore walks the input reference, which Spring Data turns into a DBRef.
 */
public interface ManualOperationRepository extends MongoRepository<ManualOperation, String> {
	/**
	 * The operation that edited the representation, if one did. There is at most one: a new edit is made only from the chain's current position,
	 * where no operation is live, and it first deletes the undone one (D-016).
	 */
	Optional<ManualOperation> findByInput_Id(String representationId);
}
