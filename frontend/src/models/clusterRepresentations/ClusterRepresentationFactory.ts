import ClusterRepresentation from "./ClusterRepresentation";
import PartitionsClusterRepresentation, {PARTITIONS_CLUSTER_REPRESENTATION} from "./PartitionsClusterRepresentation";

export abstract class ClusterRepresentationFactory {
    static getClusterRepresentation(clusterRepresentation: any) : ClusterRepresentation {
        switch (clusterRepresentation.type) {
            case PARTITIONS_CLUSTER_REPRESENTATION:
                return new PartitionsClusterRepresentation(clusterRepresentation);
            default:
                throw new Error('Type ' + clusterRepresentation.type + ' unknown.');
        }
    }
}