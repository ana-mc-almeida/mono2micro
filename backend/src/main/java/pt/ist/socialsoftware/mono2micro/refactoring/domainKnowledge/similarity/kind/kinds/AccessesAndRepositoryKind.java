package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepositoryInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.feature.Requirement;
import pt.ist.socialsoftware.mono2micro.feature.Requires;
import pt.ist.socialsoftware.mono2micro.representation.analytical.AuthorRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.CommitRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AccessesCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.RepositoryCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;

import java.util.Arrays;
import java.util.List;

/**
 * The access and repository criteria together, a kind of its own beside Repository alone (D-026). It needs
 * what {@link RepositoryKind} needs, and its Similarity weighs both.
 */
@JsonTypeName(AccessesAndRepositoryKind.ACCESSES_AND_REPOSITORY)
public class AccessesAndRepositoryKind extends SimilarityKind {
	public static final String ACCESSES_AND_REPOSITORY = "Accesses and Repository";
	/**
	 * The type of the Similarity that computes this kind, {@link AccessesKind}
	 * and {@link RepositoryKind}, which that class and its request take from here (D-054).
	 */
	public static final String SIMILARITY_SCIPY_ACCESSES_REPOSITORY = "SIMILARITY_SCIPY_ACCESSES_REPOSITORY";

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
		return Arrays.asList(new AccessesCriterion(17, 17, 17, 17), new RepositoryCriterion(16, 16));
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
