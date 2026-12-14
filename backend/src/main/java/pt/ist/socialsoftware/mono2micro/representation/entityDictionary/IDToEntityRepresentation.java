package pt.ist.socialsoftware.mono2micro.representation.entityDictionary;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;

import org.springframework.data.mongodb.core.mapping.Document;

@Document("representation")
@JsonTypeName(IDToEntityRepresentation.ID_TO_ENTITY)
public class IDToEntityRepresentation extends MonolithRepresentation {

	public static final String ID_TO_ENTITY = "IDToEntity";

	public IDToEntityRepresentation() {}

	@Override
	public String getType() {
		return ID_TO_ENTITY;
	}
}
