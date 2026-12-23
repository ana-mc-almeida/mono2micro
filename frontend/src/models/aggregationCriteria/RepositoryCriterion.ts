import AggregationCriterion from "./AggregationCriterion";

const REPOSITORY_CRITERION = 'REPOSITORY_CRITERION';
export {REPOSITORY_CRITERION};

export default class RepositoryCriterion extends AggregationCriterion {
    authorMetricWeight?: number;
    commitMetricWeight?: number;

    public constructor(criterion: any) {
        super(criterion);
        this.type = REPOSITORY_CRITERION;
        this.numberOfWeights = 2;
        this.weightsLabel = {
            authorMetricWeight: "Author Weight",
            commitMetricWeight: "Commit Weight"
        }

        this.authorMetricWeight = criterion.authorMetricWeight;
        this.commitMetricWeight = criterion.commitMetricWeight;
    }
}
