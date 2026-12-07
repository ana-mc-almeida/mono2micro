package pt.ist.socialsoftware.mono2micro.operation;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.history.domain.History;
import pt.ist.socialsoftware.mono2micro.operation.formCluster.FormClusterOperation;
import pt.ist.socialsoftware.mono2micro.operation.merge.MergeOperation;
import pt.ist.socialsoftware.mono2micro.operation.split.SplitOperation;
import pt.ist.socialsoftware.mono2micro.operation.rename.RenameOperation;
import pt.ist.socialsoftware.mono2micro.operation.transfer.TransferOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.ManualOperation;

/**
 * The five manual operations as {@code History} runs them, editing a cluster representation in place. They are also {@link ManualOperation}s, which
 * the editing chain runs without editing their input (ticket 11). Ticket 12 moves the endpoints to the editing chain and deletes this class.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
		@JsonSubTypes.Type(value = RenameOperation.class, name = RenameOperation.RENAME_OPERATION),
		@JsonSubTypes.Type(value = MergeOperation.class, name = MergeOperation.MERGE_OPERATION),
		@JsonSubTypes.Type(value = SplitOperation.class, name = SplitOperation.SPLIT_OPERATION),
		@JsonSubTypes.Type(value = TransferOperation.class, name = TransferOperation.TRANSFER_OPERATION),
		@JsonSubTypes.Type(value = FormClusterOperation.class, name = FormClusterOperation.FORM_CLUSTER_OPERATION),
})
public abstract class Operation extends ManualOperation {
	protected Long historyDepth;

	public abstract String getOperationType();

	/** Applies this operation to {@code clusterRepresentation} and records it as the newest edit of its history. */
	public void execute(ClusterRepresentation clusterRepresentation) {
		executeOperation(clusterRepresentation);

		History history = clusterRepresentation.getHistory();

		Long newHistoryOperationDepth = history.incrementCurrentHistoryDepth();
		this.setHistoryDepth(newHistoryOperationDepth);

		// Remove conflicting ClusterRepresentation operations that have been overridden by the new operation
		history.removeOverriddenOperations(newHistoryOperationDepth);

		history.addOperation(this);
	}

	/** Applies this operation to {@code clusterRepresentation} through its handler (D-014), without touching the history. */
	public void executeOperation(ClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers.scanned().apply(this, clusterRepresentation);
	}

	/** Reverts this operation on {@code clusterRepresentation} through its handler (D-014), without touching the history. */
	public void undo(ClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers.scanned().undo(this, clusterRepresentation);
	}

	public void redo(ClusterRepresentation clusterRepresentation) { executeOperation(clusterRepresentation); }

	/** The editing chain's edit, on a copy of its input: the same handler as {@link #executeOperation}, without the history. */
	@Override
	protected void edit(ClusterRepresentation output) {
		executeOperation(output);
	}

	public Long getHistoryDepth() {
		return historyDepth;
	}

	public void setHistoryDepth(Long historyDepth) {
		this.historyDepth = historyDepth;
	}
}
