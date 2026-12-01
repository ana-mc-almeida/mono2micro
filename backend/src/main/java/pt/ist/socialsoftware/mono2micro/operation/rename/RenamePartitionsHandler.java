package pt.ist.socialsoftware.mono2micro.operation.rename;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.operation.ManualOperationHandler;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.Set;

/** Renames a cluster and the coupling dependencies and functionalities that name it. */
public class RenamePartitionsHandler implements ManualOperationHandler<RenameOperation, PartitionsClusterRepresentation> {

	@Override
	public Class<RenameOperation> operation() {
		return RenameOperation.class;
	}

	@Override
	public Class<PartitionsClusterRepresentation> clusterRepresentationKind() {
		return PartitionsClusterRepresentation.class;
	}

	@Override
	public void apply(RenameOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		rename(operation.getClusterName(), operation.getNewClusterName(), clusterRepresentation);
		clusterRepresentation.getRepresentationInformations()
				.forEach(representationInformation -> representationInformation.renameClusterInFunctionalities(operation.getClusterName(),
						operation.getNewClusterName())
				);
	}

	@Override
	public void undo(RenameOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		apply(new RenameOperation(operation.getNewClusterName(), operation.getClusterName()), clusterRepresentation);
	}

	private void rename(String clusterName, String newClusterName, PartitionsClusterRepresentation clusterRepresentation) {
		if (clusterRepresentation.clusterNameExists(newClusterName) && !clusterName.equals(newClusterName))
			throw new KeyAlreadyExistsException("Cluster with name: " + newClusterName + " already exists");

		Cluster oldCluster = clusterRepresentation.removeCluster(clusterName);
		oldCluster.setName(newClusterName);
		clusterRepresentation.addCluster(oldCluster);

		// Change coupling dependencies
		clusterRepresentation.getClusters().forEach((s, cluster) -> {
			PartitionCluster partitionCluster = (PartitionCluster) cluster;
			Set<Short> dependencies = partitionCluster.getCouplingDependencies().get(clusterName);
			if (dependencies != null) {
				partitionCluster.getCouplingDependencies().remove(clusterName);
				partitionCluster.addCouplingDependencies(newClusterName, dependencies);
			}
		});
	}
}
