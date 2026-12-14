package pt.ist.socialsoftware.mono2micro.representation.entityDictionary;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;

import org.springframework.data.mongodb.core.mapping.Document;

@Document("representation")
@JsonTypeName(EntityToIDRepresentation.ENTITY_TO_ID)
public class EntityToIDRepresentation extends MonolithRepresentation {

	public static final String ENTITY_TO_ID = "EntityToID";

	public EntityToIDRepresentation() {}

	@Override
	public String getType() {
		return ENTITY_TO_ID;
	}
}
