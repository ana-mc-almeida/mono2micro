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

/** Moves some of a partition's entities into a new partition; undo merges it back under the original name. */
public class SplitPartitionsHandler implements ManualOperationHandler<SplitOperation, PartitionsClusterRepresentation> {

	@Override
	public Class<SplitOperation> operation() {
		return SplitOperation.class;
	}

	@Override
	public Class<PartitionsClusterRepresentation> clusterKind() {
		return PartitionsClusterRepresentation.class;
	}

	@Override
	public void apply(SplitOperation operation, PartitionsClusterRepresentation decomposition) {
		split(operation, decomposition);
		decomposition.getRepresentationInformations().forEach(representationInformation -> representationInformation.removeFunctionalitiesWithEntityIDs(
				decomposition,
				decomposition.getCluster(operation.getNewCluster()).getElements().stream().map(Element::getId).collect(Collectors.toSet())
		)
		);
	}

	@Override
	public void undo(SplitOperation operation, PartitionsClusterRepresentation decomposition) {
		ManualOperationHandlers.scanned().apply(
				new MergeOperation(operation.getOriginalCluster(), operation.getNewCluster(), operation.getOriginalCluster()), decomposition);
	}

	private void split(SplitOperation operation, PartitionsClusterRepresentation decomposition) {
		String[] entitiesList = operation.getEntities().split(",");
		if (decomposition.clusterNameExists(operation.getNewCluster()))
			throw new KeyAlreadyExistsException("Cluster with name: " + operation.getNewCluster() + " already exists");

		Cluster currentCluster = decomposition.getCluster(operation.getOriginalCluster());
		Cluster createdCluster = new PartitionCluster(operation.getNewCluster());

		for (String stringifiedEntityID : entitiesList) {
			Element entity = currentCluster.getElementByID(Short.parseShort(stringifiedEntityID));

			if (entity != null) {
				createdCluster.addElement(entity);
				currentCluster.removeElement(entity);
			}
		}
		for (Cluster cluster : decomposition.getClusters().values()) {
			PartitionCluster partition = (PartitionCluster) cluster;
			partition.transferCouplingDependencies(createdCluster.getElementsIDs(), currentCluster.getName(), createdCluster.getName());
		}

		decomposition.addCluster(createdCluster);
	}
}
