package pt.ist.socialsoftware.mono2micro.operation.split;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.operation.ManualOperationHandler;
import pt.ist.socialsoftware.mono2micro.operation.ManualOperationHandlers;
import pt.ist.socialsoftware.mono2micro.operation.merge.MergeOperation;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.stream.Collectors;

/** Moves some of a cluster's entities into a new cluster; undo merges it back under the original name. */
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
	public void apply(SplitOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		split(operation, clusterRepresentation);
		clusterRepresentation.getRepresentationInformations().forEach(representationInformation -> representationInformation.removeFunctionalitiesWithEntityIDs(
				clusterRepresentation,
				clusterRepresentation.getCluster(operation.getNewCluster()).getElements().stream().map(Element::getId).collect(Collectors.toSet())
		)
		);
	}

	@Override
	public void undo(SplitOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		ManualOperationHandlers.scanned().apply(
				new MergeOperation(operation.getOriginalCluster(), operation.getNewCluster(), operation.getOriginalCluster()), clusterRepresentation);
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
