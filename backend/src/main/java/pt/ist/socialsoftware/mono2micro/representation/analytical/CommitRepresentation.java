package pt.ist.socialsoftware.mono2micro.representation.analytical;

import com.fasterxml.jackson.annotation.JsonTypeName;

import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentation;

@JsonTypeName(CommitRepresentation.COMMIT)
public class CommitRepresentation extends MonolithRepresentation {
	public static final String COMMIT = "File Changes";

	public CommitRepresentation() {}

	@Override
	public String getType() {
		return COMMIT;
	}
}
