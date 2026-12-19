package pt.ist.socialsoftware.mono2micro.softwareSystem.dto;

import pt.ist.socialsoftware.mono2micro.softwareSystem.domain.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.dto.MonolithRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.dto.RepresentationDtoFactory;

import java.util.List;

public class SoftwareSystemDto {
	private String id;

	private String name;

	private List<MonolithRepresentationDto> representations;

	public SoftwareSystemDto(SoftwareSystem softwareSystem, List<MonolithRepresentation> representations) {
		this.id = softwareSystem.getId();
		this.name = softwareSystem.getName();
		this.representations = RepresentationDtoFactory.getFactory().getRepresentationDtos(representations);
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public List<MonolithRepresentationDto> getRepresentations() {
		return representations;
	}

	public void setRepresentations(List<MonolithRepresentationDto> representations) {
		this.representations = representations;
	}
}
