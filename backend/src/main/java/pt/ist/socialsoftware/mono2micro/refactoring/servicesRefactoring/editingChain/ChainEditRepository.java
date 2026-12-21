package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain;

import com.mongodb.DBRef;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.BasicQuery;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Reads and marks the editing chain's edits without loading what they reference (ticket 34, D-053). The repositories map every reference, and
 * the references to a cluster representation are eager (D-024), so loading an operation through them loads both its positions, each with its
 * Similarity and the Similarity's representations. Here the documents are read raw, with only the fields a walk needs, and a chain's edits are
 * found by the root id each one keeps, so a lookup costs the same few queries whatever the chain's length.
 *
 * <p>A {@code @Component}, not a {@code @Repository}: Spring proxies a {@code @Repository} class with CGLIB to translate its exceptions, and on
 * Java 17 that proxy fails in the application context a Similarity's creation starts.
 */
@Component
public class ChainEditRepository {

	private static final String OPERATIONS = "operation";

	@Autowired
	MongoTemplate mongoTemplate;

	/** The id of the root of the chain {@code representationId} belongs to: the root its producing edit keeps, or its own when no edit produced it. */
	public String rootIdOf(String representationId) {
		Document producer = mongoTemplate.findOne(
				query(new Document("output.$id", stored(representationId)).append("chainRootId", new Document("$exists", true)), "chainRootId"),
				Document.class, OPERATIONS);
		return producer == null ? representationId : producer.getString("chainRootId");
	}

	/** Every edit of the chains whose roots are {@code rootIds}. An id that is no chain's root adds none. */
	public List<ChainEdit> editsOfChains(Collection<String> rootIds) {
		Document filter = new Document("chainRootId", new Document("$in", new ArrayList<>(rootIds)));
		return mongoTemplate.find(query(filter, "_id", "input", "output", "undone"), Document.class, OPERATIONS).stream()
				.map(document -> new ChainEdit(idOf(document.get("_id")), refIdOf(document, "input"), refIdOf(document, "output"),
						Boolean.TRUE.equals(document.get("undone"))))
				.collect(Collectors.toList());
	}

	/** Marks the edit undone or not, without loading it. The operation has no setter for it, so only the editing chain changes it. */
	public void setUndone(String operationId, boolean undone) {
		mongoTemplate.updateFirst(new BasicQuery(new Document("_id", stored(operationId))), Update.update("undone", undone), OPERATIONS);
	}

	private static BasicQuery query(Document filter, String... fields) {
		Document projection = new Document();
		for (String field : fields)
			projection.append(field, 1);
		return new BasicQuery(filter, projection);
	}

	/** An id as Spring Data stores an id or a reference: a valid hex string as an {@code ObjectId} (D-024). */
	private static Object stored(String id) {
		return ObjectId.isValid(id) ? new ObjectId(id) : id;
	}

	/** The id of the document the reference in {@code field} points to. */
	private static String refIdOf(Document document, String field) {
		return idOf(((DBRef) document.get(field)).getId());
	}

	private static String idOf(Object stored) {
		return stored instanceof ObjectId ? ((ObjectId) stored).toHexString() : String.valueOf(stored);
	}
}
