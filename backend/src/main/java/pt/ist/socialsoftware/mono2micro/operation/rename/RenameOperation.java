package pt.ist.socialsoftware.mono2micro.operation.rename;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.ManualOperation;

@JsonTypeName(RenameOperation.RENAME_OPERATION)
public class RenameOperation extends ManualOperation {
	public static final String RENAME_OPERATION = "RenameOperation";
	protected String clusterName;
	protected String newClusterName;

	public RenameOperation() {}

	public RenameOperation(String clusterName, String newClusterName) {
		this.clusterName = clusterName;
		this.newClusterName = newClusterName;
	}

	@Override
	public String getOperationType() {
		return RENAME_OPERATION;
	}

	public String getNewClusterName() {
		return newClusterName;
	}

	public void setNewClusterName(String newClusterName) {
		this.newClusterName = newClusterName;
	}

	public String getClusterName() {
		return clusterName;
	}

	public void setClusterName(String clusterName) {
		this.clusterName = clusterName;
	}
}
