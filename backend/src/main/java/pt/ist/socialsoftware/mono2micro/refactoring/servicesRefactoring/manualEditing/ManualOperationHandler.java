package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

/**
 * The code that runs one manual operation on one cluster representation kind (D-014). A handler registers itself by being a concrete class with a no-arg
 * constructor, found by the self-registration scan, and {@link ManualOperationHandlers} picks it by its {@link #operation()} and
 * {@link #clusterRepresentationKind()}.
 *
 * <p>A new cluster representation kind needs no handler where its superclass's does the right thing, and a new manual operation needs one handler per kind
 * that no superclass covers, so neither edits the other.
 *
 * <p>A handler has no undo: an edit runs on a copy and leaves its input unchanged, so undoing it is making the input current again (D-010).
 */
public interface ManualOperationHandler<O extends ManualOperation, CR extends ClusterRepresentation> {

	/** The operation this handler runs. */
	Class<O> operation();

	/** The cluster representation kind it runs on, and every subclass of it that has no handler of its own. */
	Class<CR> clusterRepresentationKind();

	/**
	 * Applies {@code operation} to {@code clusterRepresentation} in place. The editing chain hands it a fresh copy of the operation's input, and
	 * {@code functionalityService} for the information blocks the edit reaches.
	 */
	void apply(O operation, CR clusterRepresentation, FunctionalityService functionalityService);
}
