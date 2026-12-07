package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class PartitionCluster extends Cluster {
	Map<String, Set<Short>> couplingDependencies = new HashMap<>(); // <clusterName, Set<EntityID>>

	public PartitionCluster() {}

	public PartitionCluster(String name) {
		this.name = name;
	}

	/** A copy that shares nothing it could change with {@code cluster}: its elements, metrics and coupling dependencies are new collections. */
	public PartitionCluster(PartitionCluster cluster) {
		this.name = cluster.getName();
		this.metrics = new HashMap<>(cluster.getMetrics());
		this.elements = new HashSet<>(cluster.getElements());
		cluster.getCouplingDependencies().forEach((toCluster, entityIDs) -> couplingDependencies.put(toCluster, new HashSet<>(entityIDs)));
	}

	public Map<String, Set<Short>> getCouplingDependencies() { return couplingDependencies; }

	public void setCouplingDependencies(Map<String, Set<Short>> couplingDependencies) { this.couplingDependencies = couplingDependencies; }

	public void clearCouplingDependencies() { this.couplingDependencies.clear(); }

	public void addCouplingDependency(String toCluster, short entityID) {
		if (this.couplingDependencies.containsKey(toCluster)) {
			this.couplingDependencies.get(toCluster).add(entityID);
		} else {
			Set<Short> touchedEntityIDs = new HashSet<>();
			touchedEntityIDs.add(entityID);
			this.couplingDependencies.put(toCluster, touchedEntityIDs);
		}
	}

	public void addCouplingDependencies(String toCluster, Set<Short> entityIDs) {
		if (this.couplingDependencies.containsKey(toCluster)) {
			this.couplingDependencies.get(toCluster).addAll(entityIDs);
		} else {
			this.couplingDependencies.put(toCluster, entityIDs);
		}
	}

	public void transferCouplingDependencies(Set<Short> entities, String currentClusterName, String newClusterName) {
		Set<Short> dependencyEntities = this.couplingDependencies.get(currentClusterName);

		if (dependencyEntities == null) return;

		for (short entity : entities)
			if (dependencyEntities.remove(entity) && !newClusterName.equals(this.name))
				addCouplingDependency(newClusterName, entity);
		if (dependencyEntities.isEmpty())
			this.couplingDependencies.remove(currentClusterName);
	}
}