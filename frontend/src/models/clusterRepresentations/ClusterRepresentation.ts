export default abstract class ClusterRepresentation {
    id: string;
    softwareSystemId: string;
    softwareSystemName: string;
    similarityId: string;
    similarityName: string;
    name: string;
    type: string;
    expert: boolean;
    clusters: any;
    metrics: Record<string, any>;
    representationInformations: string[];

    protected constructor(clusterRepresentation: any) {
        this.id = clusterRepresentation.id;
        this.softwareSystemId = clusterRepresentation.softwareSystemId;
        this.softwareSystemName = clusterRepresentation.softwareSystemName;
        this.similarityId = clusterRepresentation.similarityId;
        this.similarityName = clusterRepresentation.similarityName;
        this.name = clusterRepresentation.name;
        this.type = clusterRepresentation.type;
        this.expert = clusterRepresentation.expert;
        this.clusters = clusterRepresentation.clusters;
        this.metrics = clusterRepresentation.metrics;
        this.representationInformations = clusterRepresentation.representationInformations;
    }

    abstract printCard(
        reloadClusterRepresentations: () => void,
        handleDeleteClusterRepresentation: (clusterRepresentation: ClusterRepresentation) => void,
        handleExportClusterRepresentation: (clusterRepresentation: ClusterRepresentation) => void
    ): JSX.Element;
}