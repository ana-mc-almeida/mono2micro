package pt.ist.socialsoftware.mono2micro.operation.merge;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.operation.ManualOperationHandler;
import pt.ist.socialsoftware.mono2micro.operation.ManualOperationHandlers;
import pt.ist.socialsoftware.mono2micro.operation.rename.RenameOperation;
import pt.ist.socialsoftware.mono2micro.operation.split.SplitOperation;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Merges two clusters into one; undo splits the second one's entities back out and restores the first one's name. */
public class MergePartitionsHandler implements ManualOperationHandler<MergeOperation, PartitionsClusterRepresentation> {

	@Override
	public Class<MergeOperation> operation() {
		return MergeOperation.class;
	}

	@Override
	public Class<PartitionsClusterRepresentation> clusterRepresentationKind() {
		return PartitionsClusterRepresentation.class;
	}

	@Override
	public void apply(MergeOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		merge(operation, clusterRepresentation);
		clusterRepresentation.getRepresentationInformations().forEach(representationInformation -> representationInformation.removeFunctionalitiesWithEntityIDs(
				clusterRepresentation,
				clusterRepresentation.getCluster(operation.getNewName()).getElements().stream().map(Element::getId).collect(Collectors.toSet())
		)
		);
	}

	@Override
	public void undo(MergeOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers handlers = ManualOperationHandlers.scanned();
		if (operation.getCluster1Name().equals(operation.getNewName())) {
			handlers.apply(new SplitOperation(operation.getNewName(), operation.getCluster2Name(), operation.getCluster2Entities()), clusterRepresentation);
			handlers.apply(new RenameOperation(operation.getNewName(), operation.getCluster1Name()), clusterRepresentation);
		} else {
			handlers.apply(new SplitOperation(operation.getNewName(), operation.getCluster1Name(), operation.getCluster1Entities()), clusterRepresentation);
			handlers.apply(new RenameOperation(operation.getNewName(), operation.getCluster2Name()), clusterRepresentation);
		}
	}

	private void merge(MergeOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		String newName = operation.getNewName();
		Cluster cluster1 = clusterRepresentation.getCluster(operation.getCluster1Name());
		Cluster cluster2 = clusterRepresentation.getCluster(operation.getCluster2Name());
		if (clusterRepresentation.clusterNameExists(newName) && !cluster1.getName().equals(newName) && !cluster2.getName().equals(newName))
			throw new KeyAlreadyExistsException("Cluster with name: " + newName + " already exists");

		Cluster mergedCluster = new PartitionCluster(newName);

		Set<Element> allEntities = new HashSet<>(cluster1.getElements());
		allEntities.addAll(cluster2.getElements());
		mergedCluster.setElements(allEntities);

		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			PartitionCluster partitionCluster = (PartitionCluster) cluster;
			partitionCluster.transferCouplingDependencies(cluster1.getElementsIDs(), cluster1.getName(), mergedCluster.getName());
			partitionCluster.transferCouplingDependencies(cluster2.getElementsIDs(), cluster2.getName(), mergedCluster.getName());
		}

		clusterRepresentation.removeCluster(operation.getCluster1Name());
		clusterRepresentation.removeCluster(operation.getCluster2Name());
		clusterRepresentation.addCluster(mergedCluster);
	}
}
