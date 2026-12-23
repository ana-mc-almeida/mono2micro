package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.StructureKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.StructureCriterion;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;
import pt.ist.socialsoftware.mono2micro.utils.Constants.TraceType;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A Similarity is unique on its settings too (spec, Domain model), so a Structure request with another trace type is not the same Similarity.
 *
 * <p><b>A behavior change of the restructure (D-054).</b> Upstream ignored a Structure request's trace type when it looked for an equal
 * Similarity, so the request reused one whose functionalities are built from other traces.
 */
class StructureSimilarityReuseTest {
	private final List<Representation> representations = representationsOfOneSystem();

	@Test
	void anEqualRequestReusesTheSimilarity() {
		assertThat(similarity(TraceType.ALL).equalsDto(request(TraceType.ALL))).isTrue();
	}

	@Test
	void aRequestWithAnotherTraceTypeDoesNotReuseTheSimilarity() {
		assertThat(similarity(TraceType.ALL).equalsDto(request(TraceType.LONGEST))).isFalse();
	}

	private Similarity similarity(TraceType traceType) {
		return request(traceType).newSimilarity(representations);
	}

	private SimilarityDto request(TraceType traceType) {
		SimilarityScipyStructureDto request = new SimilarityScipyStructureDto();
		request.setKindName(StructureKind.STRUCTURE);
		request.setRepresentationIds(representations.stream().map(Representation::getId).collect(Collectors.toList()));
		request.setLinkageType("average");
		request.setSettings(Collections.singletonMap(SimilaritySetting.TRACE_TYPE, traceType));
		request.setAggregationCriteria(Collections.singletonList(new StructureCriterion(33, 33, 34)));
		return request;
	}

	private static List<Representation> representationsOfOneSystem() {
		SoftwareSystem system = new SoftwareSystem("system");
		List<Representation> representations = Arrays.asList(new IDToEntityRepresentation(), new AccessesRepresentation());
		representations.forEach(representation -> representation.setSoftwareSystem(system));
		return representations;
	}
}
