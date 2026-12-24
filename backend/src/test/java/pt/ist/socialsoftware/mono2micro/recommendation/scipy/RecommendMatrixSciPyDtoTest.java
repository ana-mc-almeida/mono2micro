package pt.ist.socialsoftware.mono2micro.recommendation.scipy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;

import pt.ist.socialsoftware.mono2micro.JsonSubtypeConfiguration;
import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.recommendation.RecommendationDto;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.Profile;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;

/**
 * The JSON a recommendation is requested and answered with. The request finds its class by its type through the self-registration scan and
 * creates its recommendation, which describes itself (D-030), so nothing else names the type.
 */
class RecommendMatrixSciPyDtoTest {

	private static final String REQUEST = "{\"type\": \"RECOMMEND_MATRIX_SCIPY\", \"softwareSystemId\": \"system\", \"kindName\": \"Accesses\","
			+ " \"linkageType\": \"average\", \"traceType\": \"LONGEST\", \"tracesMaxLimit\": 7, \"profileId\": null, \"completed\": true,"
			+ " \"aggregationCriteria\": [{\"type\": \"ACCESSES_CRITERION\"}]}";

	private ObjectMapper mapper;
	private SoftwareSystem softwareSystem;
	private List<Representation> representations;

	@BeforeEach
	void mapperAsSpringBuildsIt() {
		mapper = new ObjectMapper().registerModule(new JsonSubtypeConfiguration().selfRegisteredSubtypes());
	}

	@BeforeEach
	void collectedRepresentations() {
		softwareSystem = new SoftwareSystem("system");
		AccessesRepresentation accesses = new AccessesRepresentation();
		accesses.setSoftwareSystem(softwareSystem);
		representations = Collections.singletonList(accesses);
	}

	@Test
	void aRequestCreatesItsRecommendation() throws Exception {
		Recommendation recommendation = requested();

		assertThat(recommendation).isInstanceOf(RecommendMatrixSciPy.class);
		assertThat(recommendation.getKindName()).isEqualTo("Accesses");
		assertThat(recommendation.getRepresentations()).isEqualTo(representations);
		assertThat(recommendation.getSoftwareSystem()).isSameAs(softwareSystem);
		assertThat(recommendation.getRecommendationResultName()).isEqualTo(recommendation.getId() + "_recommendationResult");
	}

	/** The request above says it is completed, but nothing has run yet. */
	@Test
	void aNewRecommendationIsNotCompletedWhateverItsRequestSays() throws Exception {
		assertThat(requested().isCompleted()).isFalse();
	}

	@Test
	void theResponseDescribesTheRecommendation() throws Exception {
		Recommendation recommendation = requested();
		Profile profile = new Profile("Generic", Collections.emptySet(), representations.get(0));
		recommendation.setName("Accesses |  Recommendation 1");
		recommendation.setProfile(profile);

		JsonNode response = mapper.readTree(mapper.writeValueAsString(recommendation.toDto()));

		assertThat(response.fieldNames()).containsExactlyInAnyOrder("type", "id", "softwareSystemId", "kindName", "name", "completed",
				"profileId", "profileName", "linkageType", "traceType", "tracesMaxLimit", "aggregationCriteria");
		assertThat(response.get("type").asText()).isEqualTo("RECOMMEND_MATRIX_SCIPY");
		assertThat(response.get("id").asText()).isEqualTo(recommendation.getId());
		assertThat(response.get("softwareSystemId")).isEqualTo(mapper.valueToTree(softwareSystem.getId()));
		assertThat(response.get("kindName").asText()).isEqualTo("Accesses");
		assertThat(response.get("name").asText()).isEqualTo("Accesses |  Recommendation 1");
		assertThat(response.get("completed").asBoolean()).isFalse();
		assertThat(response.get("profileId")).isEqualTo(mapper.valueToTree(profile.getId()));
		assertThat(response.get("profileName").asText()).isEqualTo("Generic");
		assertThat(response.get("linkageType").asText()).isEqualTo("average");
		assertThat(response.get("traceType").asText()).isEqualTo("LONGEST");
		assertThat(response.get("tracesMaxLimit").asInt()).isEqualTo(7);
		assertThat(response.get("aggregationCriteria").get(0).get("type").asText()).isEqualTo("ACCESSES_CRITERION");
	}

	/** Read from the raw text, since parsing keeps only the last of two equal fields. */
	@Test
	void theResponseWritesItsTypeOnce() throws Exception {
		assertThat(mapper.writeValueAsString(requested().toDto())).containsOnlyOnce("\"RECOMMEND_MATRIX_SCIPY\"");
	}

	/** Which the endpoint answers with 400. */
	@Test
	void aRequestOfAnUnknownOrMissingTypeIsNotRead() {
		assertThatThrownBy(() -> mapper.readValue("{\"type\": \"NO_SUCH_TYPE\"}", RecommendationDto.class)).isInstanceOf(InvalidTypeIdException.class);
		assertThatThrownBy(() -> mapper.readValue("{\"kindName\": \"Accesses\"}", RecommendationDto.class)).isInstanceOf(InvalidTypeIdException.class);
	}

	private Recommendation requested() throws Exception {
		return mapper.readValue(REQUEST, RecommendationDto.class).newRecommendation(representations);
	}
}
