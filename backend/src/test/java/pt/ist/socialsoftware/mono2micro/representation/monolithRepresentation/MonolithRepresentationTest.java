package pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("A monolith representation")
class MonolithRepresentationTest {

	@Test
	@DisplayName("Is named after its software system and kind, and has its file saved under its id")
	void initNamesItAndKeysItsFileByItsId() throws Exception {
		SoftwareSystem softwareSystem = new SoftwareSystem("quizzes-tutor");
		MonolithRepresentation representation = new AccessesRepresentation();

		String fileName = representation.init(softwareSystem, new byte[0]);

		assertThat(representation.getName()).isEqualTo("quizzes-tutor & Accesses");
		assertThat(representation.getSoftwareSystem()).isSameAs(softwareSystem);
		assertThat(fileName).isEqualTo(representation.getId());
	}
}
