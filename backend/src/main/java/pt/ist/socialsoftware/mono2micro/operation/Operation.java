package pt.ist.socialsoftware.mono2micro.operation;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.ManualOperation;

/**
 * The five manual operations' in-place edit and undo, which {@code History} ran and only the handler unit tests still call. They are also
 * {@link ManualOperation}s, which the editing chain runs without editing their input (ticket 11). Ticket 12 deletes this class and the handlers'
 * undo.
 */
public abstract class Operation extends ManualOperation {

	/** Applies this operation to {@code clusterRepresentation} in place, as {@code History} did; a merge first captures its undo state. */
	public void execute(ClusterRepresentation clusterRepresentation) {
		executeOperation(clusterRepresentation);
	}

	/** Applies this operation to {@code clusterRepresentation} through its handler (D-014). */
	public void executeOperation(ClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers.scanned().apply(this, clusterRepresentation);
	}

	/** Reverts this operation on {@code clusterRepresentation} through its handler (D-014). */
	public void undo(ClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers.scanned().undo(this, clusterRepresentation);
	}

	public void redo(ClusterRepresentation clusterRepresentation) { executeOperation(clusterRepresentation); }

	/** The editing chain's edit, on a copy of its input: the same handler as {@link #executeOperation}. */
	@Override
	protected void edit(ClusterRepresentation output) {
		executeOperation(output);
	}
}
