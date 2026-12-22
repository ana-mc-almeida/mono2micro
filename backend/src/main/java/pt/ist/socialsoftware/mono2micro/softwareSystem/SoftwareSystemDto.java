package pt.ist.socialsoftware.mono2micro.softwareSystem;

import java.util.List;
import java.util.stream.Collectors;

import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentationDto;

public class SoftwareSystemDto {
	private String id;

	private String name;

	private List<MonolithRepresentationDto> representations;

	public SoftwareSystemDto(SoftwareSystem softwareSystem, List<MonolithRepresentation> representations) {
		this.id = softwareSystem.getId();
		this.name = softwareSystem.getName();
		this.representations = representations.stream().map(MonolithRepresentationDto::new).collect(Collectors.toList());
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
