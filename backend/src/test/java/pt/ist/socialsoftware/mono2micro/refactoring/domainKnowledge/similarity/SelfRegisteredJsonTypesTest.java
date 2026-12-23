package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import pt.ist.socialsoftware.mono2micro.JsonSubtypeConfiguration;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyStructureDto;

/**
 * {@code AggregationCriterion} and {@code SimilarityDto} find their subtypes by the self-registration scan instead of an {@code @JsonSubTypes} list
 * (D-019 point 8): a request body names its type, and the scan finds the class.
 */
class SelfRegisteredJsonTypesTest {

	private ObjectMapper mapper;

	@BeforeEach
	void mapperAsSpringBuildsIt() {
		mapper = new ObjectMapper().registerModule(new JsonSubtypeConfiguration().selfRegisteredSubtypes());
	}

	@Test
	void everyCriterionIsReadByItsName() throws Exception {
		Map<String, AggregationCriterion> criteria = SelfRegistration.prototypes(AggregationCriterion.class);

		assertThat(criteria).containsOnlyKeys("ACCESSES_CRITERION", "REPOSITORY_CRITERION", "STRUCTURE_CRITERION",
				"FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION", "FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION");
		for (String name : criteria.keySet())
			assertThat(mapper.readValue("{\"type\": \"" + name + "\"}", AggregationCriterion.class).getType()).isEqualTo(name);
	}

	@Test
	void aSimilarityRequestIsReadByItsType() throws Exception {
		SimilarityDto dto = mapper.readValue("{\"type\": \"SIMILARITY_SCIPY_STRUCTURE\"}", SimilarityDto.class);

		assertThat(dto).isInstanceOf(SimilarityScipyStructureDto.class);
	}
}
