import AggregationCriterion from "./AggregationCriterion";

const ENTITY_VECTORIZATION_CRITERION = 'ENTITY_VECTORIZATION_CRITERION';
export {ENTITY_VECTORIZATION_CRITERION};

export default class EntityVectorizationCriterion extends AggregationCriterion {

    public constructor(criterion: any) {
        super(criterion);
        this.numberOfWeights = 0;
        this.type = ENTITY_VECTORIZATION_CRITERION;
        this.weightsLabel = {}
    }
}