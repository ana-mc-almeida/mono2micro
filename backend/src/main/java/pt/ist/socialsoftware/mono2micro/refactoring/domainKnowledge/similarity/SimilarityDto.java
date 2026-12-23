package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.Profile;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A request for a Similarity, and the description of one. Its subclasses are JSON subtypes by their {@code @JsonTypeName}, found by the
 * self-registration scan (D-019 point 8), and each creates the Similarity of its type, so a new type registers itself: no factory lists the types.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
public abstract class SimilarityDto {
	String id;
	String softwareSystemId;
	protected String name;
	/** The type of the Similarity class that computes it, which picks this DTO's subclass. */
	protected String type;
	/** The name of its Similarity kind, which fixes its criteria and the representations it reads. */
	String kindName;
	/** The ids of the representations it reads. Set by the backend, so a request never chooses them. */
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	List<String> representationIds;
	/** Null for no profile: the Similarity is built on every unit (D-017). */
	String profileId;
	String profileName;
	/** The settings its kind declares, each with a plain value (see {@link SimilaritySetting}). */
	private Map<SimilaritySetting, Object> settings = new EnumMap<>(SimilaritySetting.class);

	protected SimilarityDto() {}

	/** Describes what every Similarity holds: its id, software system, kind, representations, name, type, profile and settings. */
	protected SimilarityDto(Similarity similarity) {
		this.id = similarity.getId();
		this.softwareSystemId = similarity.getSoftwareSystem().getId();
		this.kindName = similarity.getKindName();
		this.representationIds = similarity.getRepresentationIds();
		this.name = similarity.getName();
		this.type = similarity.getType();
		copyProfile(similarity.getProfile());
		this.settings = similarity.getSettings();
	}

	/** A new Similarity of this request's type, reading {@code representations}, which are those its kind requires. Not yet computed or saved. */
	public abstract Similarity newSimilarity(List<Representation> representations);

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getKindName() {
		return kindName;
	}

	public void setKindName(String kindName) {
		this.kindName = kindName;
	}

	public List<String> getRepresentationIds() {
		return representationIds;
	}

	public void setRepresentationIds(List<String> representationIds) {
		this.representationIds = representationIds;
	}

	public Map<SimilaritySetting, Object> getSettings() {
		return settings;
	}

	/** Throws {@link IllegalArgumentException} for a value its setting does not take. */
	public void setSettings(Map<SimilaritySetting, Object> settings) {
		this.settings = SimilaritySetting.plainValues(settings);
	}

	/** The setting's value as the generated name shows it. */
	protected Object setting(SimilaritySetting setting) {
		return setting.valueIn(settings);
	}

	/** The types of the aggregation criteria the request sends, in order, which must be the ones its kind is computed with (D-013). */
	public List<String> criteriaTypes() {
		return Collections.emptyList();
	}

	protected static List<String> typesOf(List<AggregationCriterion> aggregationCriteria) {
		return aggregationCriteria == null ? Collections.emptyList()
				: aggregationCriteria.stream().map(AggregationCriterion::getType).collect(Collectors.toList());
	}

	/** What a generated name starts with: the kind. */
	protected String namePrefix() {
		return kindName;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getProfileId() {
		return profileId;
	}

	public void setProfileId(String profileId) {
		this.profileId = profileId;
	}

	public String getProfileName() {
		return profileName;
	}

	public void setProfileName(String profileName) {
		this.profileName = profileName;
	}

	/** Not a setter, so that a request's JSON never binds to it. */
	protected void copyProfile(Profile profile) {
		this.profileId = Profile.idOf(profile);
		this.profileName = Profile.nameOf(profile);
	}

	/** How the generated name shows the profile. */
	protected String profileLabel() {
		return profileName == null ? "No profile" : profileName;
	}

	public String getSoftwareSystemId() {
		return softwareSystemId;
	}

	public void setSoftwareSystemId(String softwareSystemId) {
		this.softwareSystemId = softwareSystemId;
	}
}
