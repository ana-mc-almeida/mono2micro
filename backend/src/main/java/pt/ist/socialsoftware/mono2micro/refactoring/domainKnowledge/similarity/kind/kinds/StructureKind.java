package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.StructureInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.StructureCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.feature.Requirement;
import pt.ist.socialsoftware.mono2micro.feature.Requires;
import pt.ist.socialsoftware.mono2micro.representation.entityDictionary.EntityToIDRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.StructureRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Declares Entity-to-ID, which {@code SimilarityScipyStructure.fillElements} reads, although upstream's
 * requirement map left it out (D-019).
 */
@JsonTypeName(StructureKind.STRUCTURE)
public class StructureKind extends SimilarityKind {
	public static final String STRUCTURE = "Structure";
	/** The type of the Similarity that computes this kind, which that class and its request take from here (D-054). */
	public static final String SIMILARITY_SCIPY_STRUCTURE = "SIMILARITY_SCIPY_STRUCTURE";

	@Override
	public List<Requirement> requirements() {
		return Arrays.asList(
				Requires.of(EntityToIDRepresentation.class),
				Requires.of(StructureRepresentation.class));
	}

	@Override
	public String similarityType() {
		return SIMILARITY_SCIPY_STRUCTURE;
	}

	@Override
	public List<RepresentationInformation> informationBlocks() {
		return Arrays.asList(new AccessesInformation(), new StructureInformation());
	}

	@Override
	public List<AggregationCriterion> defaultCriteria() {
		return Collections.singletonList(new StructureCriterion(33, 33, 34));
	}

	@Override
	public List<SimilaritySetting> settings() {
		return Collections.singletonList(SimilaritySetting.TRACE_TYPE);
	}

	@Override
	public String scopedRepresentationType() {
		return StructureRepresentation.STRUCTURE;
	}
}
