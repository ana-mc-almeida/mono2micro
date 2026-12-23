import AggregationCriterion from "./AggregationCriterion";

const ACCESSES_CRITERION = 'ACCESSES_CRITERION';
export {ACCESSES_CRITERION};

export default class AccessesCriterion extends AggregationCriterion {
    accessMetricWeight?: number;
    writeMetricWeight?: number;
    readMetricWeight?: number;
    sequenceMetricWeight?: number;

    public constructor(criterion: any) {
        super(criterion);
        this.numberOfWeights = 4;
        this.type = ACCESSES_CRITERION;
        this.weightsLabel = {
            accessMetricWeight: "Access Weight",
            writeMetricWeight: "Write Weight",
            readMetricWeight: "Read Weight",
            sequenceMetricWeight: "Sequence Weight"
        }

        this.accessMetricWeight = criterion.accessMetricWeight;
        this.writeMetricWeight = criterion.writeMetricWeight;
        this.readMetricWeight = criterion.readMetricWeight;
        this.sequenceMetricWeight = criterion.sequenceMetricWeight;
    }
}