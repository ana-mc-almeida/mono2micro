import AccessesWeights, {ACCESSES_CRITERION} from "./AccessesWeights";
import Weights from "./Weights";
import RepositoryWeights, {REPOSITORY_CRITERION} from "./RepositoryWeights";
import ClassVectorizationWeights, {CLASS_VECTORIZATION_CRITERION} from "./ClassVectorizationWeights";
import EntityVectorizationWeights, {ENTITY_VECTORIZATION_CRITERION} from "./EntityVectorizationWeights";
import FunctionalityVectorizationCallGraphWeights, {FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION} from "./FunctionalityVectorizationCallGraphWeights";
import FunctionalityVectorizationAccessesWeights, {FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION} from "./FunctionalityVectorizationAccessesWeights";
import StructureWeights, {STRUCTURE_CRITERION} from "./StructureWeights";

export abstract class WeightsFactory {
    static getWeights(weights: any) : Weights {
        switch (weights.type) {
            case ACCESSES_CRITERION:
                return new AccessesWeights(weights);
            case REPOSITORY_CRITERION:
                return new RepositoryWeights(weights);
            case STRUCTURE_CRITERION:
                return new StructureWeights(weights);
            case CLASS_VECTORIZATION_CRITERION:
                return new ClassVectorizationWeights(weights);
            case ENTITY_VECTORIZATION_CRITERION:
                return new EntityVectorizationWeights(weights);
            case FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION:
                return new FunctionalityVectorizationCallGraphWeights(weights);
            case FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION:
                return new FunctionalityVectorizationAccessesWeights(weights);
            default:
                throw new Error('Type ' + weights.type + ' unknown.');
        }
    }

    static getWeightsList(aggregationCriteria: any[]) : Weights[] {
        return aggregationCriteria.map(weights => WeightsFactory.getWeights(weights));
    }
}
