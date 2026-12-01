package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto.RepresentationInfoDtoFactory;

public class PartitionsClusterRepresentationDto extends ClusterRepresentationDto {
	private boolean outdated;
	private boolean expert;

	public PartitionsClusterRepresentationDto(PartitionsClusterRepresentation clusterRepresentation) {
		this.setId(clusterRepresentation.getId());
		this.setSoftwareSystemId(clusterRepresentation.getSoftwareSystem().getId());
		this.setSoftwareSystemName(clusterRepresentation.getSoftwareSystem().getName());
		this.setSimilarityId(clusterRepresentation.getSimilarity().getId());
		this.setSimilarityName(clusterRepresentation.getSimilarity().getName());
		this.setName(clusterRepresentation.getName());
		this.type = clusterRepresentation.getType();
		this.setMetrics(clusterRepresentation.getMetrics());
		this.outdated = clusterRepresentation.isOutdated();
		this.expert = clusterRepresentation.isExpert();
		this.clusters = clusterRepresentation.getClusters();
		this.representationInformations = RepresentationInfoDtoFactory.getRepresentationInfoDtos(clusterRepresentation.getRepresentationInformations());
	}

	public boolean isOutdated() {
		return outdated;
	}

	public void setOutdated(boolean outdated) {
		this.outdated = outdated;
	}

	public boolean isExpert() {
		return expert;
	}

	public void setExpert(boolean expert) {
		this.expert = expert;
	}
}
