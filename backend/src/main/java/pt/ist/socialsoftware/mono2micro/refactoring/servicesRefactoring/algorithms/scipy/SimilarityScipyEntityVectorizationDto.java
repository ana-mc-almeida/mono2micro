package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy;

import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;
import com.fasterxml.jackson.annotation.JsonTypeName;

import java.util.List;
import static pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.EntityVectorizationKind.SIMILARITY_SCIPY_ENTITY_VECTORIZATION;

@JsonTypeName(SIMILARITY_SCIPY_ENTITY_VECTORIZATION)
public class SimilarityScipyEntityVectorizationDto extends SimilarityDto {
	private String linkageType;

	public SimilarityScipyEntityVectorizationDto() { this.type = SIMILARITY_SCIPY_ENTITY_VECTORIZATION; }

	public SimilarityScipyEntityVectorizationDto(SimilarityScipyEntityVectorization similarity) {
		super(similarity);
		this.linkageType = similarity.getLinkageType();
	}

	@Override
	public Similarity newSimilarity(List<Representation> representations) {
		return new SimilarityScipyEntityVectorization(getKindName(), representations, getName(), this);
	}

	public String getName() {
		if (this.name == null) {
			this.name = namePrefix() + " " + "params" + "(" + this.linkageType + ")";
		}

		return this.name;
	}

	public String getLinkageType() {
		return linkageType;
	}

	public void setLinkageType(String linkageType) {
		this.linkageType = linkageType;
	}

}
