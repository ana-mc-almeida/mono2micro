package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.split;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;

@JsonTypeName(SplitOperation.SPLIT_OPERATION)
public class SplitOperation extends ManualOperation {
	public static final String SPLIT_OPERATION = "SplitOperation";
	protected String originalCluster;
	protected String newCluster;
	protected String entities;

	public SplitOperation() {}

	@Override
	public String getOperationType() {
		return SPLIT_OPERATION;
	}

	public String getOriginalCluster() {
		return originalCluster;
	}

	public void setOriginalCluster(String originalCluster) {
		this.originalCluster = originalCluster;
	}

	public String getNewCluster() {
		return newCluster;
	}

	public void setNewCluster(String newCluster) {
		this.newCluster = newCluster;
	}

	public String getEntities() {
		return entities;
	}

	public void setEntities(String entities) {
		this.entities = entities;
	}
}
