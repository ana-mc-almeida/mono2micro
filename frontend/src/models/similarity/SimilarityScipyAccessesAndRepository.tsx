import Similarity from "./Similarity";
import {TraceType} from "../../type-declarations/types";
import Card from "react-bootstrap/Card";
import Button from "react-bootstrap/Button";
import {URL} from "../../constants/constants"
import React from "react";
import {AggregationCriterionFactory} from "../aggregationCriteria/AggregationCriterionFactory";
import AggregationCriterion from "../aggregationCriteria/AggregationCriterion";
import {similarityBase} from "../../services/similarityRoutes";
import {SimilaritySetting} from "./SimilarityKindDescription";

const SIMILARITY_SCIPY_ACCESSES_REPOSITORY = 'SIMILARITY_SCIPY_ACCESSES_REPOSITORY';
export {SIMILARITY_SCIPY_ACCESSES_REPOSITORY};

export default class SimilarityScipyAccessesAndRepository extends Similarity {
    profileId: string | null;
    profileName: string | null;
    linkageType: string;
    tracesMaxLimit: number;
    traceType: TraceType;
    aggregationCriteria: AggregationCriterion[];

    constructor(similarity: any) {
        super(similarity);
        // Initializes default values if no previous value is provided
        this.profileId =            similarity.profileId               ||     null;
        this.profileName =          similarity.profileName             ||     null;
        this.linkageType =          similarity.linkageType             ||     "average";
        this.tracesMaxLimit =       similarity.settings?.[SimilaritySetting.TRACES_MAX_LIMIT]  ||     0;
        this.traceType =            similarity.settings?.[SimilaritySetting.TRACE_TYPE]        ||     TraceType.ALL;
        this.aggregationCriteria =          AggregationCriterionFactory.getAggregationCriteria(similarity.aggregationCriteria);
    }

    printCard(handleDeleteSimilarity: (similarity: Similarity) => void): JSX.Element {
        return <Card key={this.id} className="mb-4" style={{ width: '20rem' }}>
            <Card.Img
                variant="top"
                src={URL + "/similarity/" + this.id + "/image?" + new Date().getTime()}
            />
            <Card.Body>
                <Card.Title>{this.name}</Card.Title>
                <Card.Text>
                    Profile: {this.profileName === null ? "No profile" : this.profileName} <br />
                    AmountOfTraces: {this.tracesMaxLimit} <br />
                    Type of traces: {this.traceType} <br />
                    Linkage Type: {this.linkageType} < br />
                    {this.aggregationCriteria.flatMap((criterion: any) =>
                        Object.entries(criterion.weightsLabel).map(([key, value]) => <span key={key}>{value + ": " + criterion[key] + "%"} <br/></span>)
                    )}
                </Card.Text>
                <Button href={`${similarityBase(this.softwareSystemId)}/${this.id}/clusterRepresentation`}
                        variant={"success"}
                        className="mb-2">
                    Decomposition Generation
                </Button>
                <br />
                <Button
                    onClick={() => handleDeleteSimilarity(this)}
                    variant="danger"
                >
                    Delete
                </Button>
            </Card.Body>
        </Card>;
    }
}