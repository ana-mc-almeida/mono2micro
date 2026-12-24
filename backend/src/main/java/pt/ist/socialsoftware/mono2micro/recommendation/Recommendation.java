package pt.ist.socialsoftware.mono2micro.recommendation;

import org.bson.types.ObjectId;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.Profile;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.EditingChainService;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;

import java.util.List;
import java.util.stream.Collectors;

@Document("recommendation")
public abstract class Recommendation {
	@Id
	String id = new ObjectId().toHexString();
	String name;
	@DBRef(lazy = true)
	SoftwareSystem softwareSystem;
	/** The name of the Similarity kind whose weights it explores. */
	String kindName;
	/** The collected representations its Similarities read, which are those its kind requires. */
	@DBRef
	List<Representation> representations;
	/** The profile that scopes the recommended Similarities, or null for none (D-017). */
	@DBRef(lazy = true)
	Profile profile;
	String recommendationResultName;
	boolean isCompleted; // true when all the cluster representations are calculated

	protected Recommendation() {}

	/** A new recommendation of a kind over the representations the kind reads, not yet completed. Its caller sets its name and profile. */
	protected Recommendation(String kindName, List<Representation> representations) {
		this.softwareSystem = Representation.softwareSystemOf(representations); // refuses none, or a mix of software systems
		this.kindName = kindName;
		this.representations = representations;
		this.recommendationResultName = id + "_recommendationResult";
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public SoftwareSystem getSoftwareSystem() {
		return softwareSystem;
	}

	public String getKindName() {
		return kindName;
	}

	public List<Representation> getRepresentations() {
		return representations;
	}

	/**
	 * The representation of the given kind among those its Similarities read.
	 *
	 * @throws IllegalStateException
	 * if its Similarity kind does not require one
	 */
	public <R extends Representation> R getRepresentation(Class<R> kind) {
		return Representation.ofKind(kind, representations);
	}

	public List<String> getRepresentationIds() {
		return representations.stream().map(Representation::getId).collect(Collectors.toList());
	}

	public Profile getProfile() {
		return profile;
	}

	public void setProfile(Profile profile) {
		this.profile = profile;
	}

	public String getProfileId() {
		return Profile.idOf(profile);
	}

	public abstract String getType();

	/** The description of this recommendation the API answers with. */
	public abstract RecommendationDto toDto();

	public abstract void deleteProperties(GridFsService gridFsService);

	public abstract boolean equalsDto(RecommendationDto dto);

	public String getRecommendationResultName() {
		return recommendationResultName;
	}

	public boolean isCompleted() {
		return isCompleted;
	}

	public void setCompleted(boolean completed) {
		isCompleted = completed;
	}

	public abstract void generateRecommendation(
			GridFsService gridFsService,
			RecommendationRepository recommendationRepository,
			FunctionalityRepository functionalityRepository,
			ScriptsService scriptsService
	);

	public abstract void createClusterRepresentations(
			List<Similarity> similarities,
			List<String> clusterRepresentationNames,
			GridFsService gridFsService,
			EditingChainService editingChainService,
			ScriptsService scriptsService
	) throws Exception;
}
