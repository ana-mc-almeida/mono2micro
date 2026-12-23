package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria;

import com.fasterxml.jackson.annotation.JsonTypeName;
import org.apache.commons.lang3.NotImplementedException;
import org.json.JSONException;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;

import java.io.IOException;
import java.util.*;

@JsonTypeName(FunctionalityVectorizationCallGraphCriterion.FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION)
public class FunctionalityVectorizationCallGraphCriterion extends AggregationCriterion {
	public static final String FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION = "FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION";
	private float controllersWeight;
	private float servicesWeight;
	private float intermediateMethodsWeight;
	private float entitiesWeight;

	public FunctionalityVectorizationCallGraphCriterion() {}

	public FunctionalityVectorizationCallGraphCriterion(float controllersWeight, float servicesWeight, float intermediateMethodsWeight, float entitiesWeight) {
		this.controllersWeight = controllersWeight;
		this.servicesWeight = servicesWeight;
		this.intermediateMethodsWeight = intermediateMethodsWeight;
		this.entitiesWeight = entitiesWeight;
	}

	@Override
	public String getType() {
		return FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION;
	}

	@Override
	public int getNumberOfWeights() {
		return 4;
	}

	@Override
	public float[] getWeights() {
		return new float[] { controllersWeight, servicesWeight, intermediateMethodsWeight, entitiesWeight };
	}

	@Override
	public List<String> getWeightsNames() {
		return new ArrayList<>(Arrays.asList("controllersWeight", "servicesWeight", "intermediateMethodsWeight", "entitiesWeight"));
	}

	@Override
	public String getName() {
		StringBuilder result = new StringBuilder("ws(");
		result.append("Co")
				.append(Math.round(getWeights()[0]))
				.append(",")
				.append("Se")
				.append(Math.round(getWeights()[1]))
				.append(",")
				.append("In")
				.append(Math.round(getWeights()[2]))
				.append(",")
				.append("En")
				.append(Math.round(getWeights()[3]))
				.append(")");
		return result.toString();
	}

	@Override
	public void setWeightsFromArray(float[] weightsArray) {
		this.controllersWeight = weightsArray[0];
		this.servicesWeight = weightsArray[1];
		this.intermediateMethodsWeight = weightsArray[2];
		this.entitiesWeight = weightsArray[3];
	}

	public float getControllersWeight() {
		return controllersWeight;
	}

	public void setControllersWeight(float controllersWeight) {
		this.controllersWeight = controllersWeight;
	}

	public float getServicesWeight() {
		return servicesWeight;
	}

	public void setServicesWeight(float servicesWeight) {
		this.servicesWeight = servicesWeight;
	}

	public float getIntermediateMethodsWeight() {
		return intermediateMethodsWeight;
	}

	public void setIntermediateMethodsWeight(float intermediateMethodsWeight) {
		this.intermediateMethodsWeight = intermediateMethodsWeight;
	}

	public float getEntitiesWeight() {
		return entitiesWeight;
	}

	public void setEntitiesWeight(float entitiesWeight) {
		this.entitiesWeight = entitiesWeight;
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof FunctionalityVectorizationCallGraphCriterion))
			return false;
		FunctionalityVectorizationCallGraphCriterion criterion = (FunctionalityVectorizationCallGraphCriterion) object;
		return this.controllersWeight == criterion.getControllersWeight() &&
				this.servicesWeight == criterion.getServicesWeight() &&
				this.intermediateMethodsWeight == criterion.getIntermediateMethodsWeight() &&
				this.entitiesWeight == criterion.getEntitiesWeight();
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
