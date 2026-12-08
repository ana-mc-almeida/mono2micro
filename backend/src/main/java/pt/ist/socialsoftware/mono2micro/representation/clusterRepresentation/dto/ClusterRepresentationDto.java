package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto.RepresentationInfoDto;

import java.util.List;
import java.util.Map;

public abstract class ClusterRepresentationDto {
	String id;
	String chainId;
	String name;
	String softwareSystemId;
	String softwareSystemName;
	String similarityId;
	String similarityName;
	String type;
	Map<String, Object> metrics;
	Map<String, Cluster> clusters;
	List<RepresentationInfoDto> representationInformations;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getChainId() {
		return chainId;
	}

	public void setChainId(String chainId) {
		this.chainId = chainId;
	}

	public String getSoftwareSystemId() {
		return softwareSystemId;
	}

	public void setSoftwareSystemId(String softwareSystemId) {
		this.softwareSystemId = softwareSystemId;
	}

	public String getSoftwareSystemName() {
		return softwareSystemName;
	}

	public void setSoftwareSystemName(String softwareSystemName) {
		this.softwareSystemName = softwareSystemName;
	}

	public String getSimilarityId() {
		return similarityId;
	}

	public void setSimilarityId(String similarityId) {
		this.similarityId = similarityId;
	}

	public String getSimilarityName() {
		return similarityName;
	}

	public void setSimilarityName(String similarityName) {
		this.similarityName = similarityName;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public Map<String, Object> getMetrics() {
		return metrics;
	}

	public void setMetrics(Map<String, Object> metrics) {
		this.metrics = metrics;
	}

	public Map<String, Cluster> getClusters() {
		return clusters;
	}

	public void setClusters(Map<String, Cluster> clusters) {
		this.clusters = clusters;
	}

	public List<RepresentationInfoDto> getRepresentationInformations() {
		return representationInformations;
	}

	public void setRepresentationInformations(List<RepresentationInfoDto> representationInformations) {
		this.representationInformations = representationInformations;
	}
}
