package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.split;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationHandler;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.stream.Collectors;

/** Moves some of a cluster's entities into a new cluster. */
public class SplitPartitionsHandler implements ManualOperationHandler<SplitOperation, PartitionsClusterRepresentation> {

	@Override
	public Class<SplitOperation> operation() {
		return SplitOperation.class;
	}

	@Override
	public Class<PartitionsClusterRepresentation> clusterRepresentationKind() {
		return PartitionsClusterRepresentation.class;
	}

	@Override
	public void apply(SplitOperation operation, PartitionsClusterRepresentation clusterRepresentation, FunctionalityService functionalityService) {
		split(operation, clusterRepresentation);
		clusterRepresentation.getRepresentationInformations().forEach(
				representationInformation -> representationInformation.removeFunctionalitiesWithEntityIDs(
						clusterRepresentation.getCluster(operation.getNewCluster()).getElements().stream().map(Element::getId).collect(Collectors.toSet()),
						functionalityService
				)
		);
	}

	private void split(SplitOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		String[] entitiesList = operation.getEntities().split(",");
		if (clusterRepresentation.clusterNameExists(operation.getNewCluster()))
			throw new KeyAlreadyExistsException("Cluster with name: " + operation.getNewCluster() + " already exists");

		Cluster currentCluster = clusterRepresentation.getCluster(operation.getOriginalCluster());
		Cluster createdCluster = new PartitionCluster(operation.getNewCluster());

		for (String stringifiedEntityID : entitiesList) {
			Element entity = currentCluster.getElementByID(Short.parseShort(stringifiedEntityID));

			if (entity != null) {
				createdCluster.addElement(entity);
				currentCluster.removeElement(entity);
			}
		}
		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			PartitionCluster partitionCluster = (PartitionCluster) cluster;
			partitionCluster.transferCouplingDependencies(createdCluster.getElementsIDs(), currentCluster.getName(), createdCluster.getName());
		}

		clusterRepresentation.addCluster(createdCluster);
	}
}
