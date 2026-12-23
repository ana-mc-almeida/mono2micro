package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepositoryInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.RepositoryCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.feature.Requirement;
import pt.ist.socialsoftware.mono2micro.feature.Requires;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AuthorRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.CommitRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.AccessesAndRepositoryKind.SIMILARITY_SCIPY_ACCESSES_REPOSITORY;

@JsonTypeName(RepositoryKind.REPOSITORY)
public class RepositoryKind extends SimilarityKind {
	public static final String REPOSITORY = "Repository";

	@Override
	public List<Requirement> requirements() {
		return Arrays.asList(
				Requires.of(AuthorRepresentation.class),
				Requires.of(CommitRepresentation.class));
	}

	@Override
	public String similarityType() {
		return SIMILARITY_SCIPY_ACCESSES_REPOSITORY;
	}

	@Override
	public List<RepresentationInformation> informationBlocks() {
		return Arrays.asList(new AccessesInformation(), new RepositoryInformation());
	}

	@Override
	public List<AggregationCriterion> defaultCriteria() {
		return Collections.singletonList(new RepositoryCriterion(50, 50));
	}

	@Override
	public List<SimilaritySetting> settings() {
		return Arrays.asList(SimilaritySetting.TRACES_MAX_LIMIT, SimilaritySetting.TRACE_TYPE);
	}

	@Override
	public String scopedRepresentationType() {
		return AccessesRepresentation.ACCESSES;
	}
}
