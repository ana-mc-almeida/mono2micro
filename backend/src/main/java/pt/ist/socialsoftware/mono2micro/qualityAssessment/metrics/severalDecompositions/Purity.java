package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class Purity extends Analysis {
	public static final String PURITY = "PURITY";
	private float purity;
	private Map<String, Float> clusterPurityMap;
	private Map<String, String> clusterMapping;

	@Override
	public String getType() {
		return PURITY;
	}

	public Purity(
			ClusterRepresentation clusterRepresentation1,
			ClusterRepresentation clusterRepresentation2
	) throws IOException {
		analyse(clusterRepresentation1, clusterRepresentation2);
	}

	public float getPurity() { return purity; }

	public Map<String, Float> getClusterPurityMap() { return clusterPurityMap; }

	public Map<String, String> getClusterMapping() { return clusterMapping; }

	@Override
	public void analyse(
			ClusterRepresentation clusterRepresentation1,
			ClusterRepresentation clusterRepresentation2
	) throws IOException {
		Map<String, Set<Short>> expertClusterEntities = clusterRepresentation1.getClusters().values().stream()
				.collect(Collectors.toMap(Cluster::getName, Cluster::getElementsIDs));

		Map<String, Set<Short>> proposedClusterEntities = clusterRepresentation2.getClusters().values().stream()
				.collect(Collectors.toMap(Cluster::getName, Cluster::getElementsIDs));

		int totalEntities = 0;
		float totalPurity = 0;
		clusterPurityMap = new HashMap<>();
		clusterMapping = new HashMap<>();

		for (Map.Entry<String, Set<Short>> proposedEntry : proposedClusterEntities.entrySet()) {
			String proposedClusterName = proposedEntry.getKey();
			Set<Short> proposedEntities = proposedEntry.getValue();
			int maxOverlap = 0;
			String bestMatchingExpertCluster = null;

			for (Map.Entry<String, Set<Short>> expertEntry : expertClusterEntities.entrySet()) {
				Set<Short> expertEntities = expertEntry.getValue();
				Set<Short> commonEntities = new HashSet<>(proposedEntities);
				commonEntities.retainAll(expertEntities);
				int overlapSize = commonEntities.size();

				if (overlapSize > maxOverlap) {
					maxOverlap = overlapSize;
					bestMatchingExpertCluster = expertEntry.getKey();
				}
			}

			float clusterPurity = proposedEntities.size() == 0 ? 0 : (float) maxOverlap / proposedEntities.size();
			clusterPurityMap.put(proposedClusterName, clusterPurity);
			clusterMapping.put(proposedClusterName, bestMatchingExpertCluster);

			totalPurity += maxOverlap;
			totalEntities += proposedEntities.size();
		}

		this.purity = totalEntities == 0 ? 0 : totalPurity / totalEntities;
	}
}
