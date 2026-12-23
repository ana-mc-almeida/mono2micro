package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria;

import com.fasterxml.jackson.annotation.JsonTypeName;
import org.apache.commons.lang3.NotImplementedException;
import org.json.JSONException;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@JsonTypeName(FunctionalityVectorizationSequenceOfAccessesCriterion.FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION)
public class FunctionalityVectorizationSequenceOfAccessesCriterion extends AggregationCriterion {
	public static final String FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION = "FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION";
	private float readMetricWeight;
	private float writeMetricWeight;

	public FunctionalityVectorizationSequenceOfAccessesCriterion() {}

	public FunctionalityVectorizationSequenceOfAccessesCriterion(float readMetricWeight, float writeMetricWeight) {
		this.readMetricWeight = readMetricWeight;
		this.writeMetricWeight = writeMetricWeight;
	}

	@Override
	public String getType() {
		return FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION;
	}

	@Override
	public int getNumberOfWeights() {
		return 2;
	}

	@Override
	public float[] getWeights() {
		return new float[] { readMetricWeight, writeMetricWeight };
	}

	@Override
	public List<String> getWeightsNames() {
		return new ArrayList<>(Arrays.asList("readMetricWeight", "writeMetricWeight"));
	}

	@Override
	public String getName() {
		StringBuilder result = new StringBuilder("ws(");
		result.append("Re")
				.append(Math.round(getWeights()[0]))
				.append(",")
				.append("Wr")
				.append(Math.round(getWeights()[1]))
				.append(")");
		return result.toString();
	}

	@Override
	public void setWeightsFromArray(float[] weightsArray) {
		this.readMetricWeight = weightsArray[0];
		this.writeMetricWeight = weightsArray[1];
	}

	public float getReadMetricWeight() {
		return readMetricWeight;
	}

	public void setReadMetricWeight(float readMetricWeight) {
		this.readMetricWeight = readMetricWeight;
	}

	public float getWriteMetricWeight() {
		return writeMetricWeight;
	}

	public void setWriteMetricWeight(float writeMetricWeight) {
		this.writeMetricWeight = writeMetricWeight;
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof FunctionalityVectorizationSequenceOfAccessesCriterion))
			return false;
		FunctionalityVectorizationSequenceOfAccessesCriterion criterion = (FunctionalityVectorizationSequenceOfAccessesCriterion) object;
		return this.readMetricWeight == criterion.getReadMetricWeight() &&
				this.writeMetricWeight == criterion.getWriteMetricWeight();
	}

	@Override
	public void fillMatrix(
			Similarity similarity,
			float[][][] rawMatrix,
			Set<Short> elements,
			int fillFromIndex,
			GridFsService gridFsService
	) throws IOException, JSONException {
		throw new NotImplementedException("Not used");
	}

	@Override
	public void fillMatrix(
			Recommendation recommendation,
			float[][][] rawMatrix,
			Set<Short> elements,
			int fillFromIndex,
			GridFsService gridFsService
	) throws IOException, JSONException {
		throw new NotImplementedException("Not used");
	}

}
