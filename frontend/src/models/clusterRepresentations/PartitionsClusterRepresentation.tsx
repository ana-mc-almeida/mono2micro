import ClusterRepresentation from "./ClusterRepresentation";
import Card from "react-bootstrap/Card";
import Button from "react-bootstrap/Button";
import React from "react";
import {Cached} from "@mui/icons-material";
import {APIService} from "../../services/APIService";
// @ts-ignore
import {toast} from "react-toastify";
import {RepresentationType} from "../representation/Representation";
import {similarityBase} from "../../services/similarityRoutes";
import {ClusterRepresentationMetrics} from "../../type-declarations/types";

const PARTITIONS_CLUSTER_REPRESENTATION = "Partitions Cluster Representation";
export {PARTITIONS_CLUSTER_REPRESENTATION};

// The backend's Context Mapper export, by its name in the export record: the card offers it when
// the record does, not from its information blocks (ticket 15, D-051).
const CONTEXT_MAPPER_EXPORT = "Context Mapper";

export default class PartitionsClusterRepresentation extends ClusterRepresentation {
    representationInformationsTypes: string;

    constructor(clusterRepresentation: any) {
        super(clusterRepresentation);
        this.representationInformationsTypes = clusterRepresentation.representationInformations.map((rep:any) => rep.type);
    }

    handleUpdate(reloadClusterRepresentations: () => void) {
        const service = new APIService();
        const promise = service.updateMetrics(this.id);
        toast.promise(promise, {
            pending: "Updating Decomposition...",
            success: {render: "Success updating decomposition!", autoClose: 2000},
            error: {render: "Error while updating decomposition.", autoClose: 5000}
        }).then(() => reloadClusterRepresentations());
    }

    printCard(
        metrics: ClusterRepresentationMetrics,
        exports: string[],
        reloadClusterRepresentations: () => void,
        handleDeleteClusterRepresentation: (clusterRepresentation: ClusterRepresentation) => void,
        handleExportClusterRepresentation: (clusterRepresentation: ClusterRepresentation) => void
    ): JSX.Element {
        let amountOfSingletonClusters = 0;
        let maxClusterSize = 0;
        let totalEntities = 0;

        Object.values(this.clusters).forEach((c:any) => {
            const numberOfEntities = c.elements.length;
            totalEntities += numberOfEntities;
            if (numberOfEntities === 1) amountOfSingletonClusters++;
            if (numberOfEntities > maxClusterSize) maxClusterSize = numberOfEntities;
        })

        return (
            <Card key={this.chainId} style={{ width: '16rem', marginBottom: "16px" }}>
                <Card.Body>
                    <Card.Title>
                        {this.name}
                    </Card.Title>
                    <Card.Text>
                        Type: {this.type} <br />
                        Number of Clusters: {Object.values(this.clusters).length} <br />
                        Number of Entities: {totalEntities} <br />
                        Singleton Clusters: {amountOfSingletonClusters} <br />
                        Maximum Cluster Size: {maxClusterSize} <br />
                        {Object.entries(metrics.metrics).map(([name, val]) => <span key={name}>{name}: {val} <br /></span>)}
                    </Card.Text>
                    {metrics.outdated &&
                        <Button
                            onClick={() => this.handleUpdate(reloadClusterRepresentations)}
                            className="mb-2"
                            variant={"warning"}
                        >
                            Update Metrics <Cached/>
                        </Button>
                    }
                    <br/>
                    {this.representationInformationsTypes.includes(RepresentationType.ACCESSES_TYPE) &&
                        <>
                            <Button
                                href={`${similarityBase(this.softwareSystemId)}/${this.similarityId}/${this.chainId}/accessesViews`}
                                className="mb-2"
                                variant={"success"}
                            >
                                View Accesses
                            </Button>
                            <br/>
                        </>
                    }
                    {this.representationInformationsTypes.includes(RepresentationType.REPOSITORY_TYPE) &&
                        <>
                            <Button
                                href={`${similarityBase(this.softwareSystemId)}/${this.similarityId}/${this.chainId}/repositoryView`}
                                className="mb-2"
                                variant={"success"}
                            >
                                View Repository
                            </Button>
                            <br/>
                        </>
                    }
                    {this.representationInformationsTypes.includes(RepresentationType.STRUCTURE_TYPE) &&
                        <>
                            <Button
                                href={`${similarityBase(this.softwareSystemId)}/${this.similarityId}/${this.chainId}/structureView`}
                                className="mb-2"
                                variant={"success"}
                            >
                                View Structure
                            </Button>
                            <br/>
                        </>
                    }
                    {this.representationInformationsTypes.includes(RepresentationType.ACCESSES_TYPE) &&
                        <>
                            <Button
                                href={`${similarityBase(this.softwareSystemId)}/${this.similarityId}/${this.chainId}/functionalityRefactor`}
                                className="mb-2"
                                variant={"primary"}
                            >
                                Refactorization Tool
                            </Button>
                            <br/>
                        </>
                    }
                    {exports.includes(CONTEXT_MAPPER_EXPORT) &&
                        <>
                            <Button
                                onClick={() => handleExportClusterRepresentation(this)}
                                className="mb-2"
                                variant={"primary"}
                            >
                                Export to CML
                            </Button>
                            <br/>
                        </>
                    }
                    <Button
                        onClick={() => handleDeleteClusterRepresentation(this)}
                        variant="danger"
                    >
                        Delete
                    </Button>
                </Card.Body>
            </Card>
        );
    }
}