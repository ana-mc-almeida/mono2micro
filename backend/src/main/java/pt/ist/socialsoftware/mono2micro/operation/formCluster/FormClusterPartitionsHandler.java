package pt.ist.socialsoftware.mono2micro.operation.formCluster;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.operation.ManualOperationHandler;
import pt.ist.socialsoftware.mono2micro.operation.ManualOperationHandlers;
import pt.ist.socialsoftware.mono2micro.operation.split.SplitOperation;
import pt.ist.socialsoftware.mono2micro.operation.transfer.TransferOperation;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gathers entities from several clusters into a new one, dropping the clusters it empties; undo sends each back, splitting a dropped
 * cluster out again.
 */
public class FormClusterPartitionsHandler implements ManualOperationHandler<FormClusterOperation, PartitionsClusterRepresentation> {

	@Override
	public Class<FormClusterOperation> operation() {
		return FormClusterOperation.class;
	}

	@Override
	public Class<PartitionsClusterRepresentation> clusterRepresentationKind() {
		return PartitionsClusterRepresentation.class;
	}

	@Override
	public void apply(FormClusterOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		formCluster(operation, clusterRepresentation);
		clusterRepresentation.getRepresentationInformations().forEach(representationInformation -> representationInformation.removeFunctionalitiesWithEntityIDs(
				clusterRepresentation,
				operation.getEntities().values().stream().flatMap(Collection::stream).collect(Collectors.toSet())
		)
		);
	}

	@Override
	public void undo(FormClusterOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		operation.getEntities().forEach((clusterName, entitiesID) -> {
			Cluster toCluster = clusterRepresentation.getClusters().get(clusterName);
			String entities = entitiesID.stream().map(Object::toString).collect(Collectors.joining(","));
			if (toCluster == null) // If there is no cluster, the operation is a split, if there is, it is a transfer
				ManualOperationHandlers.scanned().apply(new SplitOperation(operation.getNewCluster(), clusterName, entities), clusterRepresentation);
			else
				ManualOperationHandlers.scanned().apply(new TransferOperation(operation.getNewCluster(), toCluster.getName(), entities), clusterRepresentation);
		});

		clusterRepresentation.removeCluster(operation.getNewCluster());
	}

	private void formCluster(FormClusterOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		String newCluster = operation.getNewCluster();
		List<Short> entitiesIDs = operation.getEntities().values().stream().flatMap(Collection::stream).collect(Collectors.toList());

		if (clusterRepresentation.clusterNameExists(newCluster)) {
			Cluster previousCluster = clusterRepresentation.getClusters().values().stream().filter(cluster -> cluster.getName().equals(newCluster)).findFirst()
					.orElseThrow(() -> new KeyAlreadyExistsException("Cluster with name: " + newCluster + " already exists"));
			if (!entitiesIDs.containsAll(previousCluster.getElementsIDs()))
				throw new KeyAlreadyExistsException("Cluster with name: " + newCluster + " already exists");
		}

		Cluster createdCluster = new PartitionCluster(newCluster);

		for (Short entityID : entitiesIDs) {
			Cluster currentCluster = clusterRepresentation.getClusters().values().stream()
					.filter(cluster -> cluster.containsElement(entityID)).findFirst()
					.orElseThrow(() -> new RuntimeException("No cluster contains entity " + entityID));

			Element entity = currentCluster.getElementByID(entityID);
			createdCluster.addElement(entity);
			currentCluster.removeElement(entityID);
			for (Cluster cluster : clusterRepresentation.getClusters().values()) {
				PartitionCluster partitionCluster = (PartitionCluster) cluster;
				partitionCluster.transferCouplingDependencies(Collections.singleton(entityID), currentCluster.getName(), createdCluster.getName());
			}

			if (currentCluster.getElements().size() == 0)
				clusterRepresentation.removeCluster(currentCluster.getName());
		}
		clusterRepresentation.addCluster(createdCluster);
	}
}
