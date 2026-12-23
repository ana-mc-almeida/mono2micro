package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity;

import org.bson.types.ObjectId;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.expertKnowledge.profile.Profile;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilarityKind;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.utils.Constants;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;

import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A similarity between the elements of one software system. It holds its kind and the representations it reads (D-010, D-016), and is
 * unique on them, its profile, settings and weights.
 */
@Document("similarity")
public abstract class Similarity {
	@Id
	protected String id = new ObjectId().toHexString();
	protected String name;
	/**
	 * The name of this Similarity's {@link SimilarityKind}, which fixes its criteria.
	 *
	 * <p>Possible future improvement: hold the {@link SimilarityKind} itself, stored as its name through a Mongo
	 * {@code @WritingConverter}/{@code @ReadingConverter} pair registered as {@code MongoCustomConversions}, so the field is typed and
	 * callers no longer look the kind up by name. Not done yet (Ana, 2026-11-08).
	 */
	private String kindName;
	/** The collected representations it reads, which are those its kind requires, all of one software system. Never changed after creation. */
	@DBRef
	private List<Representation> representations;
	/** The profile that scopes this Similarity, or null for none: then it is built on every unit (D-017). */
	@DBRef(lazy = true)
	private Profile profile;
	/** The settings its kind declares, each with a plain value (see {@link SimilaritySetting}). */
	private Map<SimilaritySetting, Object> settings = new EnumMap<>(SimilaritySetting.class);

	public Similarity() {}

	public Similarity(String kindName, List<Representation> representations, String name, Map<SimilaritySetting, Object> settings) {
		Representation.softwareSystemOf(representations); // refuses none, or a mix of software systems
		this.kindName = kindName;
		this.representations = representations;
		this.name = name;
		this.settings = settings;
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

	public abstract String getType();

	/** The software system it belongs to: its representations', which the constructor checked (D-016). */
	public SoftwareSystem getSoftwareSystem() {
		if (representations == null || representations.isEmpty())
			throw new IllegalStateException("Similarity " + id + " reads no representations, so it has no software system.");
		return representations.get(0).getSoftwareSystem();
	}

	public boolean belongsTo(String softwareSystemId) {
		return getSoftwareSystem().getId().equals(softwareSystemId);
	}

	public String getKindName() {
		return kindName;
	}

	public List<Representation> getRepresentations() {
		return representations;
	}

	/**
	 * The representation of the given kind among those it reads.
	 *
	 * @throws IllegalStateException
	 * if its kind does not require one
	 */
	public <R extends Representation> R getRepresentation(Class<R> kind) {
		return Representation.ofKind(kind, representations);
	}

	public List<String> getRepresentationIds() {
		return representations == null ? null : representations.stream().map(Representation::getId).collect(Collectors.toList());
	}

	/** The information blocks of a cluster representation clustered from this Similarity, as its kind declares them. */
	public List<RepresentationInformation> informationBlocks() {
		return SimilarityKind.getByName(kindName).informationBlocks();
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

	public Map<SimilaritySetting, Object> getSettings() {
		return settings;
	}

	public int getTracesMaxLimit() {
		return (Integer) SimilaritySetting.TRACES_MAX_LIMIT.valueIn(settings);
	}

	public Constants.TraceType getTraceType() {
		return Constants.TraceType.valueOf((String) SimilaritySetting.TRACE_TYPE.valueIn(settings));
	}

	public int getMaxDepth() {
		return (Integer) SimilaritySetting.MAX_DEPTH.valueIn(settings);
	}

	/** The description of this Similarity, by the request type of its own type. */
	public abstract SimilarityDto toDto();

	public abstract Map<Short, String> getIDToEntityName(GridFsService gridFsService) throws IOException;

	/**
	 * The distance between each two of the elements it compares, as the algorithm left them: one per pair, in the elements' order, so first those
	 * between the first element and each later one, then the second's (D-054).
	 */
	public abstract List<Double> getDistancesBetweenElements(GridFsService gridFsService) throws IOException;

	public abstract void generate(GridFsService gridFsService, ScriptsService scriptsService) throws Exception;

	public abstract void removeProperties(GridFsService gridFsService);

	/** Whether this Similarity is the one {@code dto} requests, so that the request reuses it. */
	public abstract boolean equalsDto(SimilarityDto dto);

	/** Whether {@code dto} requests the settings it is computed with. */
	protected boolean sameSettings(SimilarityDto dto) {
		return dto.getSettings().equals(settings);
	}

	/** The part of {@link #equalsDto} every Similarity shares: the same kind and representations. */
	protected boolean sameSource(SimilarityDto dto) {
		return Objects.equals(dto.getKindName(), kindName) && Objects.equals(dto.getRepresentationIds(), getRepresentationIds());
	}
}
