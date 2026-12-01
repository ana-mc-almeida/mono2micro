package pt.ist.socialsoftware.mono2micro.operation.transfer;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.operation.ManualOperationHandler;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** Moves entities from one cluster to another; undo moves them back. */
public class TransferPartitionsHandler implements ManualOperationHandler<TransferOperation, PartitionsClusterRepresentation> {

	@Override
	public Class<TransferOperation> operation() {
		return TransferOperation.class;
	}

	@Override
	public Class<PartitionsClusterRepresentation> clusterRepresentationKind() {
		return PartitionsClusterRepresentation.class;
	}

	@Override
	public void apply(TransferOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		transfer(operation, clusterRepresentation);
		clusterRepresentation.getRepresentationInformations().forEach(representationInformation -> representationInformation.removeFunctionalitiesWithEntityIDs(
				clusterRepresentation,
				Arrays.stream(operation.getEntities().split(",")).map(Short::valueOf).collect(Collectors.toSet())
		)
		);
	}

	@Override
	public void undo(TransferOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		apply(new TransferOperation(operation.getToCluster(), operation.getFromCluster(), operation.getEntities()), clusterRepresentation);
	}

	private void transfer(TransferOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		Cluster from = clusterRepresentation.getCluster(operation.getFromCluster());
		Cluster to = clusterRepresentation.getCluster(operation.getToCluster());
		Set<Short> entitiesList = Arrays.stream(operation.getEntities().split(",")).map(Short::valueOf).collect(Collectors.toSet());

		for (Short entityID : entitiesList) {
			Element entity = from.getElementByID(entityID);
			if (entity != null) {
				to.addElement(entity);
				from.removeElement(entity);
			}
		}

		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			PartitionCluster partitionCluster = (PartitionCluster) cluster;
			partitionCluster.transferCouplingDependencies(entitiesList, operation.getFromCluster(), operation.getToCluster());
		}
	}
}
