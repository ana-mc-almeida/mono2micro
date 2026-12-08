package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring;

import org.springframework.data.mongodb.repository.MongoRepository;

/** The snapshots, in the same collection as every operation. The underscore walks the original reference, which Spring Data turns into a DBRef. */
public interface SnapshotOperationRepository extends MongoRepository<SnapshotOperation, String> {
	/** Deletes the snapshots taken of the representation. Their copies stay, each the root of its own chain. */
	void deleteByOriginal_Id(String representationId);
}
