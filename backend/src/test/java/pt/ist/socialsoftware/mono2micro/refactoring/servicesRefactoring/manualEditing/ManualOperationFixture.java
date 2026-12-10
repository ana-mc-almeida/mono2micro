package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing;

import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.formCluster.FormClusterOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.merge.MergeOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.rename.RenameOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.split.SplitOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.transfer.TransferOperation;

import java.util.List;
import java.util.Map;

/**
 * Builds a manual operation for a test, with the fields its request carries. The app builds them only from the request's JSON, so the
 * operations have no constructor that takes their fields; this sets them as the binding does.
 */
public final class ManualOperationFixture {

	private ManualOperationFixture() {}

	public static MergeOperation merge(String cluster1Name, String cluster2Name, String newName) {
		MergeOperation operation = new MergeOperation();
		operation.setCluster1Name(cluster1Name);
		operation.setCluster2Name(cluster2Name);
		operation.setNewName(newName);
		return operation;
	}

	/** {@code entities} is the comma-separated ID list the request carries, e.g. {@code "1,2"}. */
	public static SplitOperation split(String originalCluster, String newCluster, String entities) {
		SplitOperation operation = new SplitOperation();
		operation.setOriginalCluster(originalCluster);
		operation.setNewCluster(newCluster);
		operation.setEntities(entities);
		return operation;
	}

	/** {@code entities} is the comma-separated ID list the request carries, e.g. {@code "1,2"}. */
	public static TransferOperation transfer(String fromCluster, String toCluster, String entities) {
		TransferOperation operation = new TransferOperation();
		operation.setFromCluster(fromCluster);
		operation.setToCluster(toCluster);
		operation.setEntities(entities);
		return operation;
	}

	public static RenameOperation rename(String clusterName, String newClusterName) {
		RenameOperation operation = new RenameOperation();
		operation.setClusterName(clusterName);
		operation.setNewClusterName(newClusterName);
		return operation;
	}

	/** {@code entities} maps each source cluster to the entity IDs taken from it. */
	public static FormClusterOperation formCluster(String newCluster, Map<String, List<Short>> entities) {
		FormClusterOperation operation = new FormClusterOperation();
		operation.setNewCluster(newCluster);
		operation.setEntities(entities);
		return operation;
	}
}
