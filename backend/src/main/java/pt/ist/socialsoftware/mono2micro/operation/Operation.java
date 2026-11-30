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

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
		@JsonSubTypes.Type(value = RenameOperation.class, name = RenameOperation.RENAME_OPERATION),
		@JsonSubTypes.Type(value = MergeOperation.class, name = MergeOperation.MERGE_OPERATION),
		@JsonSubTypes.Type(value = SplitOperation.class, name = SplitOperation.SPLIT_OPERATION),
		@JsonSubTypes.Type(value = TransferOperation.class, name = TransferOperation.TRANSFER_OPERATION),
		@JsonSubTypes.Type(value = FormClusterOperation.class, name = FormClusterOperation.FORM_CLUSTER_OPERATION),
})
public abstract class Operation {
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

	public Long getHistoryDepth() {
		return historyDepth;
	}

	public void setHistoryDepth(Long historyDepth) {
		this.historyDepth = historyDepth;
	}
}
