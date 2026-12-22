import AccessesCriterion, {ACCESSES_CRITERION} from "./AccessesCriterion";
import AggregationCriterion from "./AggregationCriterion";
import RepositoryCriterion, {REPOSITORY_CRITERION} from "./RepositoryCriterion";
import ClassVectorizationCriterion, {CLASS_VECTORIZATION_CRITERION} from "./ClassVectorizationCriterion";
import EntityVectorizationCriterion, {ENTITY_VECTORIZATION_CRITERION} from "./EntityVectorizationCriterion";
import FunctionalityVectorizationCallGraphCriterion, {FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION} from "./FunctionalityVectorizationCallGraphCriterion";
import FunctionalityVectorizationAccessesCriterion, {FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION} from "./FunctionalityVectorizationAccessesCriterion";
import StructureCriterion, {STRUCTURE_CRITERION} from "./StructureCriterion";

export abstract class AggregationCriterionFactory {
    static getAggregationCriterion(criterion: any) : AggregationCriterion {
        switch (criterion.type) {
            case ACCESSES_CRITERION:
                return new AccessesCriterion(criterion);
            case REPOSITORY_CRITERION:
                return new RepositoryCriterion(criterion);
            case STRUCTURE_CRITERION:
                return new StructureCriterion(criterion);
            case CLASS_VECTORIZATION_CRITERION:
                return new ClassVectorizationCriterion(criterion);
            case ENTITY_VECTORIZATION_CRITERION:
                return new EntityVectorizationCriterion(criterion);
            case FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION:
                return new FunctionalityVectorizationCallGraphCriterion(criterion);
            case FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION:
                return new FunctionalityVectorizationAccessesCriterion(criterion);
            default:
                throw new Error('Type ' + criterion.type + ' unknown.');
        }
    }

    static getAggregationCriteria(aggregationCriteria: any[]) : AggregationCriterion[] {
        return aggregationCriteria.map(criterion => AggregationCriterionFactory.getAggregationCriterion(criterion));
    }
}
