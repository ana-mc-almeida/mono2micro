import Weights from "./Weights";

const ENTITY_VECTORIZATION_CRITERION = 'ENTITY_VECTORIZATION_CRITERION';
export {ENTITY_VECTORIZATION_CRITERION};

export default class EntityVectorizationWeights extends Weights {

    public constructor(weights: any) {
        super(weights);
        this.numberOfWeights = 0;
        this.type = ENTITY_VECTORIZATION_CRITERION;
        this.weightsLabel = {}
    }
}