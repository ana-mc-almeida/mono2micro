package pt.ist.socialsoftware.mono2micro.similarity;

import pt.ist.socialsoftware.mono2micro.representation.Representation;
import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.similarity.similarityMatrix.weights.Weights;

import java.util.List;
import java.util.stream.Collectors;

import static pt.ist.socialsoftware.mono2micro.similarity.SimilarityScipyStructure.SIMILARITY_SCIPY_STRUCTURE;

@JsonTypeName(SIMILARITY_SCIPY_STRUCTURE)
public class SimilarityScipyStructureDto extends SimilarityDto {
	private List<Weights> weightsList;
	private String linkageType;

	public SimilarityScipyStructureDto() { this.type = SIMILARITY_SCIPY_STRUCTURE; }

	public SimilarityScipyStructureDto(SimilarityScipyStructure similarity) {
		super(similarity);
		this.weightsList = similarity.getWeightsList();
		this.linkageType = similarity.getLinkageType();
	}

	@Override
	public Similarity newSimilarity(List<Representation> representations) {
		return new SimilarityScipyStructure(getKindName(), representations, getName(), this);
	}

	public String getName() {
		if (this.name == null) {
			this.name = namePrefix() + " "
					+ "params" + "(" + profileLabel() + "," + this.linkageType + "," + setting(SimilaritySetting.TRACE_TYPE) + ") "
					+ this.weightsList.stream()
							.map(weights -> weights.getName())
							.collect(Collectors.joining(", "));
		}

		return this.name;
	}

	@Override
	public List<String> weightsTypes() {
		return typesOf(weightsList);
	}

	public List<Weights> getWeightsList() {
		return weightsList;
	}

	public void setWeightsList(List<Weights> weightsList) {
		this.weightsList = weightsList;
	}

	public String getLinkageType() {
		return linkageType;
	}

	public void setLinkageType(String linkageType) {
		this.linkageType = linkageType;
	}

}
