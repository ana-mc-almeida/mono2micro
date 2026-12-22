export default abstract class AggregationCriterion {
    type!: string;
    numberOfWeights?: number;
    weightsLabel?: Record<string,string>;

    protected constructor(criterion: any) {
        this.type = criterion.type;
    }
}
