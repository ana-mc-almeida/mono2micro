package pt.ist.socialsoftware.mono2micro.representation.dto;

import pt.ist.socialsoftware.mono2micro.representation.analytical.dto.AccessesRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.analytical.dto.AuthorRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.analytical.dto.CodeEmbeddingsRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.analytical.dto.CommitRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.analytical.dto.StructureRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.*;
import pt.ist.socialsoftware.mono2micro.representation.domain.*;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.*;

import java.util.ArrayList;
import java.util.List;

public class RepresentationDtoFactory {
	private static RepresentationDtoFactory factory = null;

	public static RepresentationDtoFactory getFactory() {
		if (factory == null)
			factory = new RepresentationDtoFactory();
		return factory;
	}

	public MonolithRepresentationDto getRepresentationDto(Representation representation) {
		if (representation == null)
			return null;
		switch (representation.getType()) {
		case AccessesRepresentation.ACCESSES:
			return new AccessesRepresentationDto((AccessesRepresentation) representation);
		case IDToEntityRepresentation.ID_TO_ENTITY:
			return new IDToEntityRepresentationDto((IDToEntityRepresentation) representation);
		case AuthorRepresentation.AUTHOR:
			return new AuthorRepresentationDto((AuthorRepresentation) representation);
		case CommitRepresentation.COMMIT:
			return new CommitRepresentationDto((CommitRepresentation) representation);
		case EntityToIDRepresentation.ENTITY_TO_ID:
			return new EntityToIDRepresentationDto((EntityToIDRepresentation) representation);
		case CodeEmbeddingsRepresentation.CODE_EMBEDDINGS:
			return new CodeEmbeddingsRepresentationDto((CodeEmbeddingsRepresentation) representation);
		case StructureRepresentation.STRUCTURE:
			return new StructureRepresentationDto((StructureRepresentation) representation);
		default:
			throw new RuntimeException("The type \"" + representation.getType() + "\" is not a valid representation type.");
		}
	}

	public List<MonolithRepresentationDto> getRepresentationDtos(List<? extends Representation> representations) {
		if (representations == null)
			return null;
		List<MonolithRepresentationDto> representationDtos = new ArrayList<>();
		for (Representation representation : representations)
			representationDtos.add(getRepresentationDto(representation));
		return representationDtos;
	}
}
