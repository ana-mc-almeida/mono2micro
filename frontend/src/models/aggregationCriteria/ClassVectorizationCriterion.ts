import AggregationCriterion from "./AggregationCriterion";

const CLASS_VECTORIZATION_CRITERION = 'CLASS_VECTORIZATION_CRITERION';
export {CLASS_VECTORIZATION_CRITERION};

export default class ClassVectorizationCriterion extends AggregationCriterion {

    public constructor(criterion: any) {
        super(criterion);
        this.numberOfWeights = 0;
        this.type = CLASS_VECTORIZATION_CRITERION;
        this.weightsLabel = {}
    }
}