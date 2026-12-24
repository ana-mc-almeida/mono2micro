package pt.ist.socialsoftware.mono2micro.recommendation.scipy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;

import pt.ist.socialsoftware.mono2micro.JsonSubtypeConfiguration;
import pt.ist.socialsoftware.mono2micro.recommendation.Recommendation;
import pt.ist.socialsoftware.mono2micro.recommendation.RecommendationDto;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;

/**
 * The JSON a recommendation is requested with. The request finds its class by its type through the self-registration scan and creates its
 * recommendation (D-030).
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
