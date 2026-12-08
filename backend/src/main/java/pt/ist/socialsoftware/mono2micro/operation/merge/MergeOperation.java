package pt.ist.socialsoftware.mono2micro.operation.merge;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.ManualOperation;

@JsonTypeName(MergeOperation.MERGE_OPERATION)
public class MergeOperation extends ManualOperation {
	public static final String MERGE_OPERATION = "MergeOperation";
	protected String cluster1Name;
	protected String cluster2Name;
	protected String newName;

	public MergeOperation() {}

	public MergeOperation(String cluster1Name, String cluster2Name, String newName) {
		this.cluster1Name = cluster1Name;
		this.cluster2Name = cluster2Name;
		this.newName = newName;
	}

	@Override
	public String getOperationType() {
		return MERGE_OPERATION;
	}

	public String getNewName() {
		return newName;
	}

	public void setNewName(String newName) {
		this.newName = newName;
	}

	public String getCluster1Name() {
		return cluster1Name;
	}

	public void setCluster1Name(String cluster1Name) {
		this.cluster1Name = cluster1Name;
	}

	public String getCluster2Name() {
		return cluster2Name;
	}

	public void setCluster2Name(String cluster2Name) {
		this.cluster2Name = cluster2Name;
	}
}
