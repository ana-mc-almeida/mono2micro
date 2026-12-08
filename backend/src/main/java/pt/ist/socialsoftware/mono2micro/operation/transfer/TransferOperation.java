package pt.ist.socialsoftware.mono2micro.operation.transfer;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.ManualOperation;

@JsonTypeName(TransferOperation.TRANSFER_OPERATION)
public class TransferOperation extends ManualOperation {
	public static final String TRANSFER_OPERATION = "TransferOperation";
	protected String fromCluster;
	protected String toCluster;
	protected String entities;

	public TransferOperation() {}

	public TransferOperation(String fromCluster, String toCluster, String entities) {
		this.fromCluster = fromCluster;
		this.toCluster = toCluster;
		this.entities = entities;
	}

	@Override
	public String getOperationType() {
		return TRANSFER_OPERATION;
	}

	public String getFromCluster() {
		return fromCluster;
	}

	public void setFromCluster(String fromCluster) {
		this.fromCluster = fromCluster;
	}

	public String getToCluster() {
		return toCluster;
	}

	public void setToCluster(String toCluster) {
		this.toCluster = toCluster;
	}

	public String getEntities() {
		return entities;
	}

	public void setEntities(String entities) {
		this.entities = entities;
	}
}
