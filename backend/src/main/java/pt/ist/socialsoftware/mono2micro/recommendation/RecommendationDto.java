package pt.ist.socialsoftware.mono2micro.recommendation;

import com.fasterxml.jackson.annotation.JsonTypeInfo;

import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.Profile;
import pt.ist.socialsoftware.mono2micro.representation.Representation;

import java.util.Collections;
import java.util.List;

/**
 * A request for a recommendation, and the description of one. Its subclasses are JSON subtypes by their {@code @JsonTypeName}, found by the
 * self-registration scan (D-019 point 8), and each creates the recommendation of its type, so a new type registers itself: no factory lists the
 * types.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type", visible = true)
public abstract class RecommendationDto {
	String type;
	String id;
	String softwareSystemId;
	/** The name of the Similarity kind whose weights it explores. */
	String kindName;
	String name;
	boolean isCompleted;
	/** Null for no profile (D-017). */
	String profileId;
	String profileName;

	protected RecommendationDto() {}

	/** Describes what every recommendation holds: its id, software system, kind, name, profile and whether it is completed. */
	protected RecommendationDto(Recommendation recommendation) {
		this.type = recommendation.getType();
		this.id = recommendation.getId();
		this.softwareSystemId = recommendation.getSoftwareSystem().getId();
		this.kindName = recommendation.getKindName();
		this.name = recommendation.getName();
		this.isCompleted = recommendation.isCompleted();
		this.profileId = Profile.idOf(recommendation.getProfile());
		this.profileName = Profile.nameOf(recommendation.getProfile());
	}

	/**
	 * A new recommendation of this request's type, over {@code representations}, which are those its kind requires. Not yet named, run or saved, and
	 * without the profile the request names, which its caller sets.
	 */
	public abstract Recommendation newRecommendation(List<Representation> representations);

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

	/** The types of the weights the request explores, in order, which must be the ones its kind is computed with (D-013). */
	public List<String> criteriaTypes() {
		return Collections.emptyList();
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getSoftwareSystemId() {
		return softwareSystemId;
	}

	public void setSoftwareSystemId(String softwareSystemId) {
		this.softwareSystemId = softwareSystemId;
	}

	public String getKindName() {
		return kindName;
	}

	public void setKindName(String kindName) {
		this.kindName = kindName;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public boolean isCompleted() {
		return isCompleted;
	}

	public void setCompleted(boolean completed) {
		isCompleted = completed;
	}
}
