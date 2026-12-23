package pt.ist.socialsoftware.mono2micro.decomposition;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One Similarity kind, described as data.
 *
 * <p>The kinds differ only in what they upload, what they name themselves and what
 * the similarity request body looks like — the five pipeline steps are identical. Describing
 * them as data keeps that shared shape in one place instead of six near-copies of the same
 * test, and makes adding the eighth a matter of one static factory.
 *
 * <p><b>Every string here is a literal that the backend dispatches on at runtime</b>, across
 * registries that do not agree with each other. The same concept is spelled three different
 * ways for the sequence-of-accesses variant alone:
 *
 * <ul>
 * <li>Similarity kind {@code "Functionality Vectorization Sequence Accesses"}
 * <li>similarity type {@code "..._FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES"}
 * <li>weights type {@code "FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION"} — no {@code SEQUENCE}
 * </ul>
 *
 * <p>Getting one wrong fails at runtime rather than compile time, which is the fan-out that
 * this suite exists to catch. The values are transcribed from the constants themselves rather
 * than referenced, so that a renamed constant shows up here as a red test rather than a silent
 * recompile — this test is meant to pin the tool's external contract.
 */
final class SimilarityCase {

	// Representation type strings (<pkg>/representation/analytical/ and entityDictionary/). Two of these do not
	// resemble the class that defines them: AuthorRepresentation is "Changes Authorship" and
	// CommitRepresentation is "File Changes".
	private static final String ID_TO_ENTITY = "IDToEntity";
	private static final String ENTITY_TO_ID = "EntityToID";
	private static final String ACCESSES = "Accesses";
	private static final String AUTHOR = "Changes Authorship";
	private static final String COMMIT = "File Changes";
	private static final String CODE_EMBEDDINGS = "Code Embeddings";
	private static final String STRUCTURE = "Structure";

	// Similarity type discriminators, as each kind's similarityType() returns them. Accesses and
	// Repository share one implementation, SimilarityScipyAccessesAndRepository.
	static final String SIMILARITY_ACCESSES_REPOSITORY = "SIMILARITY_SCIPY_ACCESSES_REPOSITORY";
	static final String SIMILARITY_STRUCTURE = "SIMILARITY_SCIPY_STRUCTURE";
	static final String SIMILARITY_CLASS_VECTORIZATION = "SIMILARITY_SCIPY_CLASS_VECTORIZATION";
	static final String SIMILARITY_ENTITY_VECTORIZATION = "SIMILARITY_SCIPY_ENTITY_VECTORIZATION";
	static final String SIMILARITY_FV_CALLGRAPH = "SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_CALLGRAPH";
	static final String SIMILARITY_FV_SEQUENCE_ACCESSES = "SIMILARITY_SCIPY_FUNCTIONALITY_VECTORIZATION_SEQUENCE_ACCESSES";

	private final String label;
	private final String kindName;

	/** Representation type → fixture filename suffix, in upload order. */
	private final Map<String, String> representations;

	private final String similarityType;
	private final List<Map<String, Object>> aggregationCriteria;

	/** The settings the request sends, which are those the kind declares, keyed by name. */
	private final Map<String, Object> settings;

	/** The profile the request names, or null for none: then the Similarity is built on every unit (D-017). */
	private final String profileId;

	private SimilarityCase(
			String label,
			String kindName,
			Map<String, String> representations,
			String similarityType,
			List<Map<String, Object>> aggregationCriteria,
			Map<String, Object> settings,
			String profileId
	) {
		this.label = label;
		this.kindName = kindName;
		this.representations = representations;
		this.similarityType = similarityType;
		this.aggregationCriteria = aggregationCriteria;
		this.settings = settings;
		this.profileId = profileId;
	}

	/**
	 * One case per Similarity kind the pipeline covers.
	 *
	 * <p>All seven are described regardless of which fixtures happen to be on disk: a case
	 * that lacks them skips and says so, so that supplying a file is all it takes to cover the
	 * combination.
	 */
	static List<SimilarityCase> all() {
		return Arrays.asList(
				accesses(),
				repository(),
				classVectorization(),
				entityVectorization(),
				functionalityVectorizationCallGraph(),
				functionalityVectorizationSequenceOfAccesses(),
				structure());
	}

	static SimilarityCase accesses() {
		Map<String, String> files = new LinkedHashMap<>();
		files.put(ID_TO_ENTITY, RepresentationFiles.ID_TO_ENTITY_SUFFIX);
		files.put(ACCESSES, RepresentationFiles.ACCESSES_SUFFIX);

		return new SimilarityCase(
				"accesses",
				"Accesses",
				files,
				SIMILARITY_ACCESSES_REPOSITORY,
				Collections.singletonList(accessesWeights(25, 25, 25, 25)),
				accessesSettings(),
				null);
	}

	/**
	 * The Accesses and Repository kind (D-026): it needs the Accesses representations as well as its own, so it
	 * uploads the {@code Repository Based} group, which contains all four files. Its label keeps
	 * the name the golden files are stored under.
	 */
	static SimilarityCase repository() {
		Map<String, String> files = new LinkedHashMap<>();
		files.put(ID_TO_ENTITY, RepresentationFiles.ID_TO_ENTITY_SUFFIX);
		files.put(ACCESSES, RepresentationFiles.ACCESSES_SUFFIX);
		files.put(AUTHOR, RepresentationFiles.AUTHOR_SUFFIX);
		files.put(COMMIT, RepresentationFiles.COMMIT_SUFFIX);

		// Split 17/17/17/17 + 16/16 so the six weights still total 100, as the frontend does
		// for this combination (upstream's WeightsFactory.ts).
		return new SimilarityCase(
				"repository",
				"Accesses and Repository",
				files,
				SIMILARITY_ACCESSES_REPOSITORY,
				Arrays.asList(accessesWeights(17, 17, 17, 17), repositoryWeights(16, 16)),
				accessesSettings(),
				null);
	}

	static SimilarityCase classVectorization() {
		// Class and Entity Vectorization take no weights at all and their DTOs carry nothing
		// but linkageType.
		return new SimilarityCase(
				"class-vectorization",
				"Class Vectorization",
				codeEmbeddingsFiles(),
				SIMILARITY_CLASS_VECTORIZATION,
				Collections.emptyList(),
				Collections.emptyMap(),
				null);
	}

	static SimilarityCase entityVectorization() {
		return new SimilarityCase(
				"entity-vectorization",
				"Entity Vectorization",
				codeEmbeddingsFiles(),
				SIMILARITY_ENTITY_VECTORIZATION,
				Collections.emptyList(),
				Collections.emptyMap(),
				null);
	}

	static SimilarityCase functionalityVectorizationCallGraph() {
		Map<String, Object> criterion = new LinkedHashMap<>();
		criterion.put("type", "FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION");
		criterion.put("controllersWeight", 25);
		criterion.put("servicesWeight", 25);
		criterion.put("intermediateMethodsWeight", 25);
		criterion.put("entitiesWeight", 25);

		// The depth must be > 0: the form refuses to submit otherwise, and the setting's default
		// is 2.
		Map<String, Object> settings = new LinkedHashMap<>();
		settings.put("MAX_DEPTH", 2);

		return new SimilarityCase(
				"fv-callgraph",
				"Functionality Vectorization Call Graph",
				codeEmbeddingsFiles(),
				SIMILARITY_FV_CALLGRAPH,
				Collections.singletonList(criterion),
				settings,
				null);
	}

	static SimilarityCase functionalityVectorizationSequenceOfAccesses() {
		Map<String, Object> criterion = new LinkedHashMap<>();
		criterion.put("type", "FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION");
		criterion.put("readMetricWeight", 50);
		criterion.put("writeMetricWeight", 50);

		return new SimilarityCase(
				"fv-sequence-accesses",
				"Functionality Vectorization Sequence Accesses",
				codeEmbeddingsFiles(),
				SIMILARITY_FV_SEQUENCE_ACCESSES,
				Collections.singletonList(criterion),
				Collections.emptyMap(),
				null);
	}

	static SimilarityCase structure() {
		Map<String, String> files = new LinkedHashMap<>();
		files.put(ENTITY_TO_ID, RepresentationFiles.ENTITY_TO_ID_SUFFIX);
		files.put(ID_TO_ENTITY, RepresentationFiles.ID_TO_ENTITY_SUFFIX);
		files.put(ACCESSES, RepresentationFiles.ACCESSES_SUFFIX);
		files.put(STRUCTURE, RepresentationFiles.STRUCTURE_SUFFIX);

		Map<String, Object> criterion = new LinkedHashMap<>();
		criterion.put("type", "STRUCTURE_CRITERION");
		criterion.put("oneToOneWeight", 33);
		criterion.put("oneToManyWeight", 33);
		criterion.put("heritageWeight", 34);   // 34 so the three total 100

		// The Structure kind declares the trace type but, unlike the Accesses kinds, no limit
		// on the traces. No profileId: the Similarity is built on every entity (D-017).
		Map<String, Object> settings = new LinkedHashMap<>();
		settings.put("TRACE_TYPE", "ALL");

		return new SimilarityCase(
				"structure",
				"Structure",
				files,
				SIMILARITY_STRUCTURE,
				Collections.singletonList(criterion),
				settings,
				null);
	}

	private static Map<String, String> codeEmbeddingsFiles() {
		Map<String, String> files = new LinkedHashMap<>();
		files.put(ID_TO_ENTITY, RepresentationFiles.ID_TO_ENTITY_SUFFIX);
		files.put(ENTITY_TO_ID, RepresentationFiles.ENTITY_TO_ID_SUFFIX);
		files.put(ACCESSES, RepresentationFiles.ACCESSES_SUFFIX);
		files.put(CODE_EMBEDDINGS, RepresentationFiles.CODE_EMBEDDINGS_SUFFIX);
		return files;
	}

	private static Map<String, Object> accessesWeights(int access, int write, int read, int sequence) {
		Map<String, Object> criterion = new LinkedHashMap<>();
		criterion.put("type", "ACCESSES_CRITERION");
		criterion.put("accessMetricWeight", access);
		criterion.put("writeMetricWeight", write);
		criterion.put("readMetricWeight", read);
		criterion.put("sequenceMetricWeight", sequence);
		return criterion;
	}

	private static Map<String, Object> repositoryWeights(int author, int commit) {
		Map<String, Object> criterion = new LinkedHashMap<>();
		criterion.put("type", "REPOSITORY_CRITERION");
		criterion.put("authorMetricWeight", author);
		criterion.put("commitMetricWeight", commit);
		return criterion;
	}

	/**
	 * No profileId: the Similarity is built on every functionality (D-017). This replaces {@code "profile": "Generic"},
	 * which named the default profile {@code AccessesRepresentation.init} used to create.
	 */
	private static Map<String, Object> accessesSettings() {
		Map<String, Object> settings = new LinkedHashMap<>();
		settings.put("TRACES_MAX_LIMIT", 0);
		settings.put("TRACE_TYPE", "ALL");
		return settings;
	}

	/** Fixture suffixes this case needs present, for the up-front precondition check. */
	List<String> fixtureSuffixes() {
		return new java.util.ArrayList<>(representations.values());
	}

	String label() {
		return label;
	}

	String kindName() {
		return kindName;
	}

	Map<String, String> representations() {
		return representations;
	}

	String similarityType() {
		return similarityType;
	}

	List<Map<String, Object>> aggregationCriteria() {
		return aggregationCriteria;
	}

	Map<String, Object> settings() {
		return settings;
	}

	String profileId() {
		return profileId;
	}

	/** The same case, with its Similarity scoped by the given profile (D-017). Without it, the Similarity has none. */
	SimilarityCase withProfile(String profileId) {
		return new SimilarityCase(label, kindName, representations, similarityType, aggregationCriteria, settings, profileId);
	}

	@Override
	public String toString() {
		return label;
	}
}
