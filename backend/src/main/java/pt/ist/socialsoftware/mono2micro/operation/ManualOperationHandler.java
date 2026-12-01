package pt.ist.socialsoftware.mono2micro.operation;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;

/**
 * The code that runs one manual operation on one cluster representation kind (D-014). A handler registers itself by being a concrete class with a no-arg
 * constructor, found by the self-registration scan, and {@link ManualOperationHandlers} picks it by its {@link #operation()} and
 * {@link #clusterRepresentationKind()}.
 *
 * <p>A new cluster representation kind needs no handler where its superclass's does the right thing, and a new manual operation needs one handler per kind
 * that no superclass covers, so neither edits the other. A handler that runs another operation, as an undo does, runs it through
 * {@link ManualOperationHandlers} too, so the other operation's handler for the cluster representation's kind is the one that runs.
 */
public interface ManualOperationHandler<O extends Operation, CR extends ClusterRepresentation> {

	/** The operation this handler runs. */
	Class<O> operation();

	/** The cluster representation kind it runs on, and every subclass of it that has no handler of its own. */
	Class<CR> clusterRepresentationKind();

	/** Applies {@code operation} to {@code clusterRepresentation}, without touching its history. */
	void apply(O operation, CR clusterRepresentation);

	/** Reverts what {@link #apply} did, without touching the history. */
	void undo(O operation, CR clusterRepresentation);
}
