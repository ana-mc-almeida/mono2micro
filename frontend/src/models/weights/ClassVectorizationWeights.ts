import Weights from "./Weights";

const CLASS_VECTORIZATION_CRITERION = 'CLASS_VECTORIZATION_CRITERION';
export {CLASS_VECTORIZATION_CRITERION};

export default class ClassVectorizationWeights extends Weights {

    public constructor(weights: any) {
        super(weights);
        this.numberOfWeights = 0;
        this.type = CLASS_VECTORIZATION_CRITERION;
        this.weightsLabel = {}
    }
}