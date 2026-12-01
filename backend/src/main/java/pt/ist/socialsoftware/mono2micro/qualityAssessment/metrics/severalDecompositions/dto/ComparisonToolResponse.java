package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.dto;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.Analysis;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDto;

import java.util.ArrayList;
import java.util.List;

public abstract class ComparisonToolResponse {
	protected ClusterRepresentationDto clusterRepresentation1;
	protected ClusterRepresentationDto clusterRepresentation2;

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