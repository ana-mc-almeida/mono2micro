package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy;

import pt.ist.socialsoftware.mono2micro.representation.Representation;
import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;

import java.util.List;
import java.util.stream.Collectors;

import static pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesAndRepositoryKind.SIMILARITY_SCIPY_ACCESSES_REPOSITORY;

@JsonTypeName(SIMILARITY_SCIPY_ACCESSES_REPOSITORY)
public class SimilarityScipyAccessesAndRepositoryDto extends SimilarityDto {
	private List<AggregationCriterion> aggregationCriteria;
	private String linkageType;

	public SimilarityScipyAccessesAndRepositoryDto() { this.type = SIMILARITY_SCIPY_ACCESSES_REPOSITORY; }

	public SimilarityScipyAccessesAndRepositoryDto(SimilarityScipyAccessesAndRepository similarity) {
		super(similarity);
		this.aggregationCriteria = similarity.getAggregationCriteria();
		this.linkageType = similarity.getLinkageType();
	}

	@Override
	public Similarity newSimilarity(List<Representation> representations) {
		return new SimilarityScipyAccessesAndRepository(getKindName(), representations, getName(), this);
	}

	public String getName() {
		if (this.name == null) {
			this.name = namePrefix() + " "
					+ "params" + "(" + this.linkageType + "," + profileLabel() + "," + setting(SimilaritySetting.TRACES_MAX_LIMIT) + ","
					+ setting(SimilaritySetting.TRACE_TYPE) + ") "
					+ this.aggregationCriteria.stream()
							.map(criterion -> criterion.getName())
							.collect(Collectors.joining(", "));
		}

		return this.name;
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

	public String getLinkageType() {
		return linkageType;
	}

	public void setLinkageType(String linkageType) {
		this.linkageType = linkageType;
	}

}
