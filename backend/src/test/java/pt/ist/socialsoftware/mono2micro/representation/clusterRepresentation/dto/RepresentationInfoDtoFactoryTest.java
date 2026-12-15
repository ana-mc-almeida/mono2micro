package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.RepositoryInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.StructureInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto.AccessesInfoDto;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto.RepositoryInfoDto;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto.RepresentationInfoDto;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto.RepresentationInfoDtoFactory;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.representationInfoDto.StructureInfoDto;

/** An information block's DTO is picked by the block's class, and carries the block's name on the API (D-050). */
class RepresentationInfoDtoFactoryTest {

	@ParameterizedTest(name = "{2}")
	@MethodSource("dtoPerBlock")
	void eachBlockGetsItsDtoWithItsNameOnTheApi(RepresentationInformation block, Class<? extends RepresentationInfoDto> dtoClass, String name) {
		RepresentationInfoDto representationInfoDto = RepresentationInfoDtoFactory.getRepresentationInfoDto(block);

		assertThat(representationInfoDto).isExactlyInstanceOf(dtoClass);
		assertThat(representationInfoDto.getType()).isEqualTo(name);
	}

	static Stream<Arguments> dtoPerBlock() {
		return Stream.of(
				Arguments.of(new AccessesInformation(), AccessesInfoDto.class, "Accesses Based"),
				Arguments.of(new RepositoryInformation(), RepositoryInfoDto.class, "Repository Based"),
				Arguments.of(new StructureInformation(), StructureInfoDto.class, "Structure Based"));
	}

	@Test
	void anUnknownBlockIsRefused() {
		assertThatThrownBy(() -> RepresentationInfoDtoFactory.getRepresentationInfoDto(mock(RepresentationInformation.class)))
				.isInstanceOf(RuntimeException.class)
				.hasMessageStartingWith("No DTO for information block ");
	}
}
