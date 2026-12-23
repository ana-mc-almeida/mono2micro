package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy;

import com.fasterxml.jackson.annotation.JsonTypeName;
import org.json.JSONObject;
import org.springframework.data.annotation.Transient;
import pt.ist.socialsoftware.mono2micro.feature.Requirement;
import pt.ist.socialsoftware.mono2micro.feature.Requires;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.AlgorithmOperation;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Hierarchical clustering by the Python service: it cuts a Similarity's dendrogram by a number of clusters ("N") or by a height ("H"), and keeps
 * the run's Silhouette Score.
 */
@JsonTypeName(SciPyOperation.SCIPY)
public class SciPyOperation extends AlgorithmOperation {
	public static final String SCIPY = "SciPy Clustering";
	/** Written by the run, so only its output and that output's snapshots have one (D-011, D-049). */
	public static final String SILHOUETTE_SCORE = "Silhouette Score";
	/** As {@code scripts/scipyAlgorithm/scipyController.py} routes it. */
	static final String CUT_PATH = "/scipy/{similarityMatrixName}/{linkageType}/{cutType}/{cutValue}/createClusterRepresentation";

	private String cutType;
	private float cutValue;
	/** The last run's, which its output's metrics record keeps, not the operation (D-011). */
	@Transient
	private Double silhouetteScore;

	public SciPyOperation() {}

	public SciPyOperation(String cutType, float cutValue) {
		this.cutType = cutType;
		this.cutValue = cutValue;
	}

	/** It clusters a Similarity of any kind (D-025). */
	@Override
	public List<Requirement> requirements() {
		return Collections.singletonList(Requires.of(SimilarityKind.class));
	}

	@Override
	public ClusterRepresentation apply(Similarity input, GridFsService gridFsService, ScriptsService scriptsService) throws Exception {
		SimilarityScipy similarity = (SimilarityScipy) input;
		PartitionsClusterRepresentation output = new PartitionsClusterRepresentation(similarity);
		output.setName(similarity.getName() + " " + cutType + Float.valueOf(cutValue).toString().replaceAll("\\.?0*$", ""));

		JSONObject response = cut(similarity.getId(), similarity.getLinkageType(), scriptsService);
		silhouetteScore = response.getDouble("silhouetteScore");
		output.addClusters(new JSONObject(response.getString("clusters")), similarity.getIDToEntityName(gridFsService));
		return output;
	}

	/** The Silhouette Score of the last run's clusters; none before a run. */
	@Override
	public Map<String, Object> measuredByTheRun() {
		if (silhouetteScore == null)
			return Collections.emptyMap();
		return Collections.singletonMap(SILHOUETTE_SCORE, silhouetteScore);
	}

	private JSONObject cut(String similarityMatrixName, String linkageType, ScriptsService scriptsService) {
		String response = scriptsService.get(CUT_PATH, similarityMatrixName, linkageType, cutType, Float.toString(cutValue));
		try {
			return new JSONObject(response);
		} catch (Exception e) {
			throw new RuntimeException(e.getMessage());
		}
	}

	public String getCutType() {
		return cutType;
	}

	public void setCutType(String cutType) {
		this.cutType = cutType;
	}

	public float getCutValue() {
		return cutValue;
	}

	public void setCutValue(float cutValue) {
		this.cutValue = cutValue;
	}
}
