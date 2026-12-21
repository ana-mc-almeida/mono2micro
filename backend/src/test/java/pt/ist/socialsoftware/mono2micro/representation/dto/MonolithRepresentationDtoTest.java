package pt.ist.socialsoftware.mono2micro.representation.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.softwareSystem.domain.SoftwareSystem;

/** Every response that carries a monolith representation sends this one DTO (ticket 38). */
@DisplayName("A monolith representation's DTO")
class MonolithRepresentationDtoTest {

	@Test
	@DisplayName("Sends exactly the representation's id, name, type and software system id")
	void sendsExactlyItsFourFields() throws Exception {
		SoftwareSystem softwareSystem = new SoftwareSystem("quizzes-tutor");
		softwareSystem.setId("softwareSystemId");
		MonolithRepresentation representation = new AccessesRepresentation();
		representation.init(softwareSystem, new byte[0]);

		JsonNode json = new ObjectMapper().valueToTree(new MonolithRepresentationDto(representation));

		assertThat(json.fieldNames()).containsExactlyInAnyOrder("id", "name", "type", "softwareSystemId");
		assertThat(json.get("id").asText()).isEqualTo(representation.getId());
		assertThat(json.get("name").asText()).isEqualTo("quizzes-tutor & Accesses");
		assertThat(json.get("type").asText()).isEqualTo(AccessesRepresentation.ACCESSES);
		assertThat(json.get("softwareSystemId").asText()).isEqualTo("softwareSystemId");
	}
}
