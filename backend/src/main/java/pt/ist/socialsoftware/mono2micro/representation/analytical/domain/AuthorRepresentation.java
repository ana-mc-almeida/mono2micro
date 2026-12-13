package pt.ist.socialsoftware.mono2micro.representation.analytical.domain;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;

import org.springframework.data.mongodb.core.mapping.Document;

@Document("representation")
@JsonTypeName(AuthorRepresentation.AUTHOR)
public class AuthorRepresentation extends MonolithRepresentation {
	public static final String AUTHOR = "Changes Authorship";

	public AuthorRepresentation() {}

	@Override
	public String getType() {
		return AUTHOR;
	}
}
