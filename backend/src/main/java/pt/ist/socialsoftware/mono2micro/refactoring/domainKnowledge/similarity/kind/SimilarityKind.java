package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.feature.VariableFeature;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * One of the eight Similarity kinds the tool offers (with Repository alone and Accesses and Repository apart, D-026), as a feature that declares what a
 * software system must have collected before the kind can be offered.
 *
 * <p>A kind is not a {@code SimilarityScipy*} class. Those six classes compute the matrices and
 * stay fused (Gap 5, D-009), and one of them, {@code SimilarityScipyAccessesAndRepository},
 * computes three kinds. So each kind is its own small class, named by its {@code @JsonTypeName} and
 * found by the self-registration scan (D-021), and it names the class that computes it with {@link #similarityType()}. The kinds are one
 * {@link SimilarityKindFamily}, which shares the requirements every kind has.
 */
public abstract class SimilarityKind implements VariableFeature {

	/** The type of the {@code SimilarityScipy*} class that computes this kind, which a request for the kind must use. */
	public abstract String similarityType();

	/**
	 * The information blocks a cluster representation gets when it is clustered from a Similarity of this kind, built afresh on each call.
	 *
	 * <p>Provisional (D-019 point 5): a plain method, not a requirement, replacing the map it came from. Every kind keeps Accesses.
	 */
	public abstract List<RepresentationInformation> informationBlocks();

	/**
	 * The aggregation criteria a Similarity of this kind is computed with, in order, at the weights its form starts from; built afresh on each
	 * call, since a form edits them (D-029). Empty for a kind computed without criteria.
	 */
	public abstract List<AggregationCriterion> defaultCriteria();

	/**
	 * The types of the {@link #defaultCriteria()}: the kind fixes its criteria (D-013), so a request for it must send exactly these, in order.
	 */
	public List<String> criteriaTypes() {
		return defaultCriteria().stream().map(AggregationCriterion::getType).collect(Collectors.toList());
	}

	/** The settings a request for this kind takes besides its linkage type, its profile and its weights, in the order its form shows them. */
	public List<SimilaritySetting> settings() {
		return Collections.emptyList();
	}

	/**
	 * The settings a Similarity of this kind is computed with, for a request that sends {@code requested}: each setting the kind declares, at its
	 * default when the request sends none.
	 *
	 * @throws IllegalArgumentException
	 * if {@code requested} has a setting this kind does not declare: the kind would ignore it (D-054)
	 */
	public Map<SimilaritySetting, Object> settingsFor(Map<SimilaritySetting, Object> requested) {
		if (!settings().containsAll(requested.keySet()))
			throw new IllegalArgumentException("The " + SelfRegistration.nameOf(this) + " kind takes the settings " + settings()
					+ ", not " + requested.keySet() + ".");
		Map<SimilaritySetting, Object> settings = new EnumMap<>(SimilaritySetting.class);
		for (SimilaritySetting setting : settings())
			settings.put(setting, setting.valueIn(requested));
		return settings;
	}

	/**
	 * Refuses a request that sends other criteria than this kind is computed with (D-013): with them it would compute another kind under this
	 * one's name.
	 *
	 * @throws IllegalArgumentException
	 * if {@code requestedCriteriaTypes} are not this kind's {@link #criteriaTypes()}, in order
	 */
	public void requireCriteria(List<String> requestedCriteriaTypes) {
		if (!criteriaTypes().equals(requestedCriteriaTypes))
			throw new IllegalArgumentException("The " + SelfRegistration.nameOf(this) + " kind is computed with the criteria " + criteriaTypes()
					+ ", not " + requestedCriteriaTypes + ".");
	}

	/**
	 * The type of the representation whose units a profile of this kind selects, or null when the kind takes no profile (D-017: each kind
	 * declares whether a profile can scope it).
	 */
	public String scopedRepresentationType() {
		return null;
	}

	/**
	 * Whether a recommendation of this kind clusters something other than entities, such as classes or functionalities, so its candidates'
	 * clusters must be converted to clusters of entities.
	 */
	public boolean requiresClusterTypeConversion() {
		return false;
	}

	/**
	 * Whether a recommendation of this kind can save the candidates it computes. The vectorization kinds cannot: a known defect inherited from
	 * upstream (Gap 9, D-027), fixed in Phase 2.
	 */
	public boolean savesRecommendationCandidates() {
		return true;
	}

	/**
	 * The kind named {@code name}.
	 *
	 * @throws IllegalArgumentException
	 * if no kind has that name
	 */
	public static SimilarityKind getByName(String name) {
		SimilarityKind kind = SelfRegistration.prototypes(SimilarityKind.class).get(name);
		if (kind == null)
			throw new IllegalArgumentException("No Similarity kind is named \"" + name + "\"");
		return kind;
	}
}
