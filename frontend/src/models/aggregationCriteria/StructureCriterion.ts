import AggregationCriterion from "./AggregationCriterion";

const STRUCTURE_CRITERION = 'STRUCTURE_CRITERION';
export {STRUCTURE_CRITERION};

export default class StructureCriterion extends AggregationCriterion {
    oneToOneWeight?: number;
    oneToManyWeight?: number;
    heritageWeight?: number;

    public constructor(criterion: any) {
        super(criterion);
        this.numberOfWeights = 3;
        this.type = STRUCTURE_CRITERION;
        this.weightsLabel = {
            oneToOneWeight: "One to One Weight",
            oneToManyWeight: "One to Many Weight",
            heritageWeight: "Inheritance Weight"
        }

        this.oneToOneWeight = criterion.oneToOneWeight;
        this.oneToManyWeight = criterion.oneToManyWeight;
        this.heritageWeight = criterion.heritageWeight;
    }
}