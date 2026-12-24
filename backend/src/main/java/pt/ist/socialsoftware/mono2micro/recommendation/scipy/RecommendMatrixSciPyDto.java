package pt.ist.socialsoftware.mono2micro.recommendation.scipy;

import com.fasterxml.jackson.annotation.JsonTypeName;

import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.recommendation.RecommendationDto;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.utils.Constants;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static pt.ist.socialsoftware.mono2micro.recommendation.RecommendationsType.RECOMMEND_MATRIX_SCIPY;

@JsonTypeName(RECOMMEND_MATRIX_SCIPY)
public class RecommendMatrixSciPyDto extends RecommendationDto {
	private String linkageType;
	private Constants.TraceType traceType;
	private int tracesMaxLimit;
	private List<AggregationCriterion> aggregationCriteria;

	public RecommendMatrixSciPyDto() {}

	public RecommendMatrixSciPyDto(RecommendMatrixSciPy recommendation) {
		this.setType(recommendation.getType());
		this.setId(recommendation.getId());
		this.setSoftwareSystemId(recommendation.getSoftwareSystem().getId());
		this.setKindName(recommendation.getKindName());
		this.setName(recommendation.getName());
		copyProfile(recommendation.getProfile());
		this.linkageType = recommendation.getLinkageType();
		this.tracesMaxLimit = recommendation.getTracesMaxLimit();
		this.setCompleted(recommendation.isCompleted());
		this.traceType = recommendation.getTraceType();
		this.aggregationCriteria = recommendation.getAggregationCriteria();
	}

	@Override
	public Recommendation newRecommendation(List<Representation> representations) {
		return new RecommendMatrixSciPy(this, representations);
	}

	@Override
	public List<String> criteriaTypes() {
		return aggregationCriteria == null ? Collections.emptyList()
				: aggregationCriteria.stream().map(AggregationCriterion::getType).collect(Collectors.toList());
	}

	public String getLinkageType() {
		return linkageType;
	}

	public void setLinkageType(String linkageType) {
		this.linkageType = linkageType;
	}

	public Constants.TraceType getTraceType() {
		return traceType;
	}

	public void setTraceType(Constants.TraceType traceType) {
		this.traceType = traceType;
	}

	public int getTracesMaxLimit() {
		return tracesMaxLimit;
	}

	public void setTracesMaxLimit(int tracesMaxLimit) {
		this.tracesMaxLimit = tracesMaxLimit;
	}

	public List<AggregationCriterion> getAggregationCriteria() {
		return aggregationCriteria;
	}

	public void setAggregationCriteria(List<AggregationCriterion> aggregationCriteria) {
		this.aggregationCriteria = aggregationCriteria;
	}
}