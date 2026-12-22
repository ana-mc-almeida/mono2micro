package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.comparisonTool;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.Analysis;

public abstract class ComparisonToolResponse {
	protected ClusterRepresentationDto clusterRepresentation1;
	protected ClusterRepresentationDto clusterRepresentation2;
	/** Each cluster representation's own metrics, which its card is sent without (D-047). */
	protected Map<String, Object> clusterRepresentation1Metrics;
	protected Map<String, Object> clusterRepresentation2Metrics;

	protected List<Analysis> analysisList = new ArrayList<>();

	public ClusterRepresentationDto getClusterRepresentation2() {
		return clusterRepresentation2;
	}

	public void setClusterRepresentation2(ClusterRepresentationDto clusterRepresentation2) {
		this.clusterRepresentation2 = clusterRepresentation2;
	}

	public ClusterRepresentationDto getClusterRepresentation1() {
		return clusterRepresentation1;
	}

	public void setClusterRepresentation1(ClusterRepresentationDto clusterRepresentation1) {
		this.clusterRepresentation1 = clusterRepresentation1;
	}

	public Map<String, Object> getClusterRepresentation1Metrics() {
		return clusterRepresentation1Metrics;
	}

	public Map<String, Object> getClusterRepresentation2Metrics() {
		return clusterRepresentation2Metrics;
	}

	public List<Analysis> getAnalysisList() {
		return analysisList;
	}

	public void setAnalysisList(List<Analysis> analysisList) {
		this.analysisList = analysisList;
	}

	public void addAnalysis(Analysis analysis) {
		this.analysisList.add(analysis);
	}
}