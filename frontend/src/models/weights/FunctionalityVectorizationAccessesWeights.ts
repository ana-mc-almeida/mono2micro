import Weights from "./Weights";

const FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION = 'FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION';
export {FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION};

export default class FunctionalityVectorizationAccessesWeights extends Weights {
    readMetricWeight?: number;
    writeMetricWeight?: number;

    public constructor(weights: any) {
        super(weights);
        this.numberOfWeights = 2;
        this.type = FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION;
        this.weightsLabel = {
            readMetricWeight: "Read Weight",
            writeMetricWeight: "Write Weight"
        }

        this.readMetricWeight = weights.readMetricWeight;
        this.writeMetricWeight = weights.writeMetricWeight;
    }
}