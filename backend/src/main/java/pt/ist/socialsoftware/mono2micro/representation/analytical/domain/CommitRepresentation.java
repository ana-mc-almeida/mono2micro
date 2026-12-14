package pt.ist.socialsoftware.mono2micro.representation.analytical.domain;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;

import org.springframework.data.mongodb.core.mapping.Document;

@Document("representation")
@JsonTypeName(CommitRepresentation.COMMIT)
public class CommitRepresentation extends MonolithRepresentation {
	public static final String COMMIT = "File Changes";

	public CommitRepresentation() {}

	@Override
	public String getType() {
		return COMMIT;
	}
}
