package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.formCluster;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;

import java.util.List;
import java.util.Map;

@JsonTypeName(FormClusterOperation.FORM_CLUSTER_OPERATION)
public class FormClusterOperation extends ManualOperation {
	public static final String FORM_CLUSTER_OPERATION = "FormClusterOperation";
	protected String newCluster;
	protected Map<String, List<Short>> entities;

	public FormClusterOperation() {}

	@Override
	public String getOperationType() {
		return FORM_CLUSTER_OPERATION;
	}

	public String getNewCluster() {
		return newCluster;
	}

	public void setNewCluster(String newCluster) {
		this.newCluster = newCluster;
	}

	public Map<String, List<Short>> getEntities() {
		return entities;
	}

	public void setEntities(Map<String, List<Short>> entities) {
		this.entities = entities;
	}
}
