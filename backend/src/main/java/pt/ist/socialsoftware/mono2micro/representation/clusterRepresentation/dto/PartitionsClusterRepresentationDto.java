package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto.RepresentationInfoDtoFactory;

public class PartitionsClusterRepresentationDto extends ClusterRepresentationDto {
	private boolean expert;

	/**
	 * The card of {@code clusterRepresentation}. It carries neither the cluster representation's metrics nor {@code outdated}: the screens that show
	 * them read them on their own (D-047).
	 */
	public PartitionsClusterRepresentationDto(PartitionsClusterRepresentation clusterRepresentation) {
		this.setId(clusterRepresentation.getId());
		this.setSoftwareSystemId(clusterRepresentation.getSoftwareSystem().getId());
		this.setSoftwareSystemName(clusterRepresentation.getSoftwareSystem().getName());
		this.setSimilarityId(clusterRepresentation.getSimilarity().getId());
		this.setSimilarityName(clusterRepresentation.getSimilarity().getName());
		this.setName(clusterRepresentation.getName());
		this.type = clusterRepresentation.getType();
		this.expert = clusterRepresentation.isExpert();
		this.clusters = clusterRepresentation.getClusters();
		this.representationInformations = RepresentationInfoDtoFactory.getRepresentationInfoDtos(clusterRepresentation.getRepresentationInformations());
	}

	public boolean isExpert() {
		return expert;
	}

	public void setExpert(boolean expert) {
		this.expert = expert;
	}
}
