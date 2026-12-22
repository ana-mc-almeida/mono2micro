import AggregationCriterion from "./AggregationCriterion";

const FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION = 'FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION';
export {FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION};

export default class FunctionalityVectorizationCallGraphCriterion extends AggregationCriterion {
    controllersWeight?: number;
    servicesWeight?: number;
    intermediateMethodsWeight?: number;
    entitiesWeight?: number;

    public constructor(criterion: any) {
        super(criterion);
        this.numberOfWeights = 4;
        this.type = FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION;
        this.weightsLabel = {
            controllersWeight: "Controllers Weight",
            servicesWeight: "Services Weight",
            intermediateMethodsWeight: "Intermediate Methods Weight",
            entitiesWeight: "Entities Weight"
        }

        this.controllersWeight = criterion.controllersWeight;
        this.servicesWeight = criterion.servicesWeight;
        this.intermediateMethodsWeight = criterion.intermediateMethodsWeight;
        this.entitiesWeight = criterion.entitiesWeight;
    }
}