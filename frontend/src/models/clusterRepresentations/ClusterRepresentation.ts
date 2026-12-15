import {ClusterRepresentationMetrics} from "../../type-declarations/types";

export default abstract class ClusterRepresentation {
    id: string;
    // On a card only: the id of the editing chain the card shows, its root's. The card's id is the chain's
    // current position, so its own requests read that representation (ticket 12).
    chainId: string;
    softwareSystemId: string;
    softwareSystemName: string;
    similarityId: string;
    similarityName: string;
    name: string;
    type: string;
    expert: boolean;
    clusters: any;
    representationInformations: string[];

    protected constructor(clusterRepresentation: any) {
        this.id = clusterRepresentation.id;
        this.chainId = clusterRepresentation.chainId;
        this.softwareSystemId = clusterRepresentation.softwareSystemId;
        this.softwareSystemName = clusterRepresentation.softwareSystemName;
        this.similarityId = clusterRepresentation.similarityId;
        this.similarityName = clusterRepresentation.similarityName;
        this.name = clusterRepresentation.name;
        this.type = clusterRepresentation.type;
        this.expert = clusterRepresentation.expert;
        this.clusters = clusterRepresentation.clusters;
        this.representationInformations = clusterRepresentation.representationInformations;
    }

    // The card, showing the metrics its list read for it: a card is sent without them (ticket 13, D-047).
    // `exports` are the names of the exports its export record offers (ticket 15, D-051).
    abstract printCard(
        metrics: ClusterRepresentationMetrics,
        exports: string[],
        reloadClusterRepresentations: () => void,
        handleDeleteClusterRepresentation: (clusterRepresentation: ClusterRepresentation) => void,
        handleExportClusterRepresentation: (clusterRepresentation: ClusterRepresentation) => void
    ): JSX.Element;
}