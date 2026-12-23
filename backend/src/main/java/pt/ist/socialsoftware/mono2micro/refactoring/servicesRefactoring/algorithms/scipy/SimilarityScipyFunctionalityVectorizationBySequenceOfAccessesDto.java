package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy;

import pt.ist.socialsoftware.mono2micro.representation.Representation;
import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;

import java.util.List;
import java.util.stream.Collectors;

import static pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.FunctionalityVectorizationSequenceOfAccessesKind.SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES;

@JsonTypeName(SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES)
public class SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto extends SimilarityDto {
	private String linkageType;

	private List<AggregationCriterion> aggregationCriteria;

	public SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto() { this.type = SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES; }

	public SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto(SimilarityScipyFunctionalityVectorizationBySequenceOfAccesses similarity) {
		super(similarity);
		this.linkageType = similarity.getLinkageType();
		this.aggregationCriteria = similarity.getAggregationCriteria();
	}

	@Override
	public Similarity newSimilarity(List<Representation> representations) {
		return new SimilarityScipyFunctionalityVectorizationBySequenceOfAccesses(getKindName(), representations, getName(), this);
	}

	public String getName() {
		if (this.name == null) {
			this.name = namePrefix() + " "
					+ "params" + "(" + this.linkageType + ") "
					+ this.aggregationCriteria.stream()
							.map(criterion -> criterion.getName())
							.collect(Collectors.joining(", "));
		}

		return this.name;
	}

	public String getLinkageType() {
		return linkageType;
	}

	public void setLinkageType(String linkageType) {
		this.linkageType = linkageType;
	}

	@Override
	public List<String> criteriaTypes() {
		return typesOf(aggregationCriteria);
	}

	public List<AggregationCriterion> getAggregationCriteria() {
		return aggregationCriteria;
	}

	public void setAggregationCriteria(List<AggregationCriterion> aggregationCriteria) {
		this.aggregationCriteria = aggregationCriteria;
	}

}
