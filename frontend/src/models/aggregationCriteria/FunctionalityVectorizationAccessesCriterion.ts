import AggregationCriterion from "./AggregationCriterion";

const FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION = 'FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION';
export {FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION};

export default class FunctionalityVectorizationAccessesCriterion extends AggregationCriterion {
    readMetricWeight?: number;
    writeMetricWeight?: number;

    public constructor(criterion: any) {
        super(criterion);
        this.numberOfWeights = 2;
        this.type = FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION;
        this.weightsLabel = {
            readMetricWeight: "Read Weight",
            writeMetricWeight: "Write Weight"
        }

        this.readMetricWeight = criterion.readMetricWeight;
        this.writeMetricWeight = criterion.writeMetricWeight;
    }
}