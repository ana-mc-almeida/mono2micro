package pt.ist.socialsoftware.mono2micro.decomposition;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.BasicQuery;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.Operation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;

import java.util.Optional;

/**
 * The operations as Mongo holds them, found by the representation one references: what the end-to-end tests check after a request. The
 * application no longer looks operations up this way, since the editing chain finds its edits by their chain's root (ticket 34, D-053), so the
 * lookups are the tests' own.
 */
final class StoredOperations {

	private static final String OPERATIONS = "operation";

	private final MongoTemplate mongoTemplate;

	StoredOperations(MongoTemplate mongoTemplate) {
		this.mongoTemplate = mongoTemplate;
	}

	/** The operation that produced the representation, if one did. */
	Optional<Operation> producerOf(String representationId) {
		return find("output", representationId, Operation.class);
	}

	/** The manual operation made from the representation, if one was. */
	Optional<ManualOperation> editFrom(String representationId) {
		return find("input", representationId, ManualOperation.class);
	}

	/** Finds the document by the reference raw, as Spring Data stores it (D-024), then reads it whole as {@code type}. */
	private <T extends Operation> Optional<T> find(String reference, String representationId, Class<T> type) {
		Object id = ObjectId.isValid(representationId) ? new ObjectId(representationId) : representationId;
		Document found = mongoTemplate.findOne(new BasicQuery(new Document(reference + ".$id", id), new Document("_id", 1)), Document.class, OPERATIONS);
		return found == null ? Optional.empty() : Optional.ofNullable(mongoTemplate.findById(found.get("_id"), type, OPERATIONS));
	}
}
