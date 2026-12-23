package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.FunctionalityVectorizationCallGraphCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.feature.Requirement;
import pt.ist.socialsoftware.mono2micro.feature.Requires;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.EntityToIDRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.CodeEmbeddingsRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@JsonTypeName(FunctionalityVectorizationCallGraphKind.FUNCTIONALITY_VECTORIZATION_CALLGRAPH)
public class FunctionalityVectorizationCallGraphKind extends SimilarityKind {
	public static final String FUNCTIONALITY_VECTORIZATION_CALLGRAPH = "Functionality Vectorization Call Graph";
	/** The type of the Similarity that computes this kind, which that class and its request take from here (D-054). */
	public static final String SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_CALLGRAPH = "SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_CALLGRAPH";

	@Override
	public List<Requirement> requirements() {
		// FIXME (ticket 19): the four vectorization kinds repeat this pair of requirements; declare it once
		return Arrays.asList(
				Requires.of(EntityToIDRepresentation.class),
				Requires.of(CodeEmbeddingsRepresentation.class));
	}

	@Override
	public String similarityType() {
		return SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_CALLGRAPH;
	}

	@Override
	public List<RepresentationInformation> informationBlocks() {
		return Collections.singletonList(new AccessesInformation());
	}

	@Override
	public List<AggregationCriterion> defaultCriteria() {
		return Collections.singletonList(new FunctionalityVectorizationCallGraphCriterion(25, 25, 25, 25));
	}

	@Override
	public List<SimilaritySetting> settings() {
		return Collections.singletonList(SimilaritySetting.MAX_DEPTH);
	}

	@Override
	public boolean requiresClusterTypeConversion() {
		return true;
	}

	/** Known defect, inherited from upstream (Gap 9, D-027): its candidates' Similarity was never described, so none can be saved. */
	@Override
	public boolean savesRecommendationCandidates() {
		return false;
	}
}
