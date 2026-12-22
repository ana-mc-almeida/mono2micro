import Similarity from "./Similarity";
import Card from "react-bootstrap/Card";
import Button from "react-bootstrap/Button";
import {URL} from "../../constants/constants"
import React from "react";
import {AggregationCriterionFactory} from "../aggregationCriteria/AggregationCriterionFactory";
import AggregationCriterion from "../aggregationCriteria/AggregationCriterion";
import {similarityBase} from "../../services/similarityRoutes";

const SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES = 'SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES';
export {SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES};

export default class SimilarityScipyFunctionalityVectorizationBySequenceOfAccesses extends Similarity {
    linkageType: string;
    aggregationCriteria: AggregationCriterion[];

    constructor(similarity: any) {
        super(similarity);
        // Initializes default values if no previous value is provided
        this.linkageType =          similarity.linkageType             ||     "average";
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