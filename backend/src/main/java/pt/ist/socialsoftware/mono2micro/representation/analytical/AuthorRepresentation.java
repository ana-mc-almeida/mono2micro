package pt.ist.socialsoftware.mono2micro.representation.analytical;

import com.fasterxml.jackson.annotation.JsonTypeName;

import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentation;

@JsonTypeName(AuthorRepresentation.AUTHOR)
public class AuthorRepresentation extends MonolithRepresentation {
	public static final String AUTHOR = "Changes Authorship";

	public AuthorRepresentation() {}

	@Override
	public String getType() {
		return AUTHOR;
	}
}
