package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.formCluster;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionCluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationHandler;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** Gathers entities from several clusters into a new one, dropping the clusters it empties. */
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
	public void apply(
			FormClusterOperation operation,
			PartitionsClusterRepresentation clusterRepresentation,
			FunctionalityService functionalityService
	) {
		formCluster(operation, clusterRepresentation);
		clusterRepresentation.getRepresentationInformations().forEach(
				representationInformation -> representationInformation.removeFunctionalitiesWithEntityIDs(
						operation.getEntities().values().stream().flatMap(Collection::stream).collect(Collectors.toSet()),
						functionalityService
				)
		);
	}

	private void formCluster(FormClusterOperation operation, PartitionsClusterRepresentation clusterRepresentation) {
		String newCluster = operation.getNewCluster();
		List<Short> entitiesIDs = operation.getEntities().values().stream().flatMap(Collection::stream).collect(Collectors.toList());

		if (clusterRepresentation.clusterNameExists(newCluster)) {
			Cluster previousCluster = clusterRepresentation.getClusters().values().stream().filter(
					cluster -> cluster.getName().equals(newCluster)
			).findFirst().orElseThrow(() -> new KeyAlreadyExistsException("Cluster with name: " + newCluster + " already exists"));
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
