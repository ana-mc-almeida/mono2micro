package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation;

import static pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation.PARTITIONS_CLUSTER_REPRESENTATION;

public class ClusterRepresentationDtoFactory {
	public static ClusterRepresentationDto getClusterRepresentationDto(ClusterRepresentation clusterRepresentation) {
		if (clusterRepresentation == null)
			return null;
		switch (clusterRepresentation.getType()) {
		case PARTITIONS_CLUSTER_REPRESENTATION:
			return new PartitionsClusterRepresentationDto((PartitionsClusterRepresentation) clusterRepresentation);
		default:
			throw new RuntimeException("The type \"" + clusterRepresentation.getType() + "\" is not a valid cluster representation type.");
		}
	}
}