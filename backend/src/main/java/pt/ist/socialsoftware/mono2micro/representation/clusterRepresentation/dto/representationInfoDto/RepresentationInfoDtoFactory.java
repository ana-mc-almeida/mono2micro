package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.RepositoryInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.StructureInformation;

import java.util.ArrayList;
import java.util.List;

public class RepresentationInfoDtoFactory {
	public static List<RepresentationInfoDto> getRepresentationInfoDtos(List<RepresentationInformation> representationInformations) {
		List<RepresentationInfoDto> representationInfoDtos = new ArrayList<>();
		for (RepresentationInformation representationInformation : representationInformations)
			representationInfoDtos.add(getRepresentationInfoDto(representationInformation));
		return representationInfoDtos;
	}

	/** The block's DTO, picked by the block's class (D-050). */
	public static RepresentationInfoDto getRepresentationInfoDto(RepresentationInformation representationInformation) {
		if (representationInformation instanceof AccessesInformation)
			return new AccessesInfoDto(representationInformation);
		if (representationInformation instanceof RepositoryInformation)
			return new RepositoryInfoDto(representationInformation);
		if (representationInformation instanceof StructureInformation)
			return new StructureInfoDto(representationInformation);
		throw new RuntimeException("No DTO for information block " + representationInformation.getClass().getSimpleName());
	}
}
