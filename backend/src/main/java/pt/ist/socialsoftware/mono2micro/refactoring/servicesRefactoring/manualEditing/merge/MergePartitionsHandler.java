package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.merge;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationHandler;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Merges two clusters into one. */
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
	public void apply(MergeOperation operation, PartitionsClusterRepresentation clusterRepresentation, FunctionalityService functionalityService) {
		merge(operation, clusterRepresentation);
		clusterRepresentation.getRepresentationInformations().forEach(
				representationInformation -> representationInformation.removeFunctionalitiesWithEntityIDs(
						clusterRepresentation.getCluster(operation.getNewName()).getElements().stream().map(Element::getId).collect(Collectors.toSet()),
						functionalityService
				)
		);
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
