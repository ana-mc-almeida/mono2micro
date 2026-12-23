package pt.ist.socialsoftware.mono2micro.decomposition;

import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystemService;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.EditingChainService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SciPyOperation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.representationCollection.external.ExternalImportRequest;
import pt.ist.socialsoftware.mono2micro.representationCollection.external.ExternalImportService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyAccessesAndRepositoryDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyClassVectorizationDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyEntityVectorizationDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyFunctionalityVectorizationByCallGraphDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SimilarityScipyStructureDto;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.SimilaritySetting;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AccessesCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.FunctionalityVectorizationCallGraphCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.FunctionalityVectorizationSequenceOfAccessesCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.RepositoryCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.StructureCriterion;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.aggregationCriteria.AggregationCriterion;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Drives the same pipeline by calling the Spring services directly.
 *
 * <p>This is the diagnostic, not the net. It is pinned to class names, method signatures and
 * DI wiring — precisely what an internal refactor moves — so expect to rewrite it when the
 * backend's modularity changes. Its value is localizing a failure: if this passes while
 * {@link HttpDecompositionPipeline} fails, the fault is in routing or serialization rather
 * than in the pipeline itself.
 *
 * <p>Because it constructs DTOs directly, it never exercises the {@code @JsonSubTypes}
 * discriminator dispatch. That gap is deliberate and is the reason the HTTP implementation
 * is the one that must keep working.
 */
class ServiceDecompositionPipeline implements DecompositionPipeline {

	private final SoftwareSystemService softwareSystemService;
	private final ExternalImportService externalImportService;
	private final SimilarityService similarityService;
	private final ClusterRepresentationService clusterRepresentationService;
	private final EditingChainService editingChainService;

	/** The fixture folder to read representation files from, e.g. {@code quizzes-tutor}. */
	private final String caseName;

	ServiceDecompositionPipeline(
			SoftwareSystemService softwareSystemService,
			ExternalImportService externalImportService,
			SimilarityService similarityService,
			ClusterRepresentationService clusterRepresentationService,
			EditingChainService editingChainService,
			String caseName
	) {
		this.softwareSystemService = softwareSystemService;
		this.externalImportService = externalImportService;
		this.similarityService = similarityService;
		this.clusterRepresentationService = clusterRepresentationService;
		this.editingChainService = editingChainService;
		this.caseName = caseName;
	}

	@Override
	public String layer() {
		return "service";
	}

	@Override
	public String createSoftwareSystem(String softwareSystemName) {
		return softwareSystemService.createSoftwareSystem(softwareSystemName).getId();
	}

	@Override
	public void addRepresentations(String softwareSystemId, SimilarityCase similarityCase) {
		List<String> kinds = new ArrayList<>();
		List<byte[]> files = new ArrayList<>();

		for (Map.Entry<String, String> representation : similarityCase.representations().entrySet()) {
			kinds.add(representation.getKey());
			files.add(RepresentationFiles.read(caseName, representation.getValue()));
		}

		try {
			externalImportService.importFiles(new ExternalImportRequest(softwareSystemId, kinds, files, null, null));
		} catch (Exception e) {
			throw new AssertionError("Could not add representations to " + softwareSystemId, e);
		}
	}

	@Override
	public String createSimilarity(String softwareSystemId, SimilarityCase similarityCase) {
		SimilarityDto dto = similarityDto(similarityCase);

		try {
			// A duplicate request returns the existing similarity rather than creating one.
			return similarityService.createSimilarity(softwareSystemId, dto).getId();
		} catch (Exception e) {
			throw new AssertionError("Could not create similarity on " + softwareSystemId, e);
		}
	}

	/**
	 * Builds the DTO subclass the variant requires.
	 *
	 * <p>A switch rather than a shared setter list because the six DTOs genuinely differ:
	 * the class and entity vectorization DTOs carry <em>only</em> {@code linkageType}, and the others
	 * their weights too.
	 * Constructing them directly is also why this implementation never exercises the
	 * {@code @JsonSubTypes} dispatch that {@link HttpDecompositionPipeline} does.
	 */
	private SimilarityDto similarityDto(SimilarityCase similarityCase) {
		SimilarityDto dto = similarityDtoOfItsType(similarityCase);
		dto.setProfileId(similarityCase.profileId());
		Map<SimilaritySetting, Object> settings = new EnumMap<>(SimilaritySetting.class);
		similarityCase.settings().forEach((name, value) -> settings.put(SimilaritySetting.valueOf(name), value));
		dto.setSettings(settings);
		return dto;
	}

	private SimilarityDto similarityDtoOfItsType(SimilarityCase similarityCase) {
		switch (similarityCase.similarityType()) {
		case SimilarityCase.SIMILARITY_ACCESSES_REPOSITORY: {
			SimilarityScipyAccessesAndRepositoryDto dto = new SimilarityScipyAccessesAndRepositoryDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			dto.setAggregationCriteria(aggregationCriteria(similarityCase));
			return dto;
		}
		case SimilarityCase.SIMILARITY_STRUCTURE: {
			SimilarityScipyStructureDto dto = new SimilarityScipyStructureDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			dto.setAggregationCriteria(aggregationCriteria(similarityCase));
			return dto;
		}
		case SimilarityCase.SIMILARITY_CLASS_VECTORIZATION: {
			SimilarityScipyClassVectorizationDto dto = new SimilarityScipyClassVectorizationDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			return dto;
		}
		case SimilarityCase.SIMILARITY_ENTITY_VECTORIZATION: {
			SimilarityScipyEntityVectorizationDto dto = new SimilarityScipyEntityVectorizationDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			return dto;
		}
		case SimilarityCase.SIMILARITY_FV_CALLGRAPH: {
			SimilarityScipyFunctionalityVectorizationByCallGraphDto dto = new SimilarityScipyFunctionalityVectorizationByCallGraphDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			dto.setAggregationCriteria(aggregationCriteria(similarityCase));
			return dto;
		}
		case SimilarityCase.SIMILARITY_FV_SEQUENCE_ACCESSES: {
			SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto dto = new SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			dto.setAggregationCriteria(aggregationCriteria(similarityCase));
			return dto;
		}
		default:
			throw new AssertionError("No DTO mapping for similarity type " + similarityCase.similarityType()
					+ ". Add one here.");
		}
	}

	/**
	 * Turns the case's weight maps into domain objects.
	 *
	 * <p>The maps are the wire shape {@link HttpDecompositionPipeline} posts; here they are
	 * rebuilt as the concrete {@code AggregationCriterion} subclasses, keyed by the same {@code type}
	 * literal that names each one for the self-registration scan.
	 */
	private List<AggregationCriterion> aggregationCriteria(SimilarityCase similarityCase) {
		List<AggregationCriterion> aggregationCriteria = new ArrayList<>();

		for (Map<String, Object> criterion : similarityCase.aggregationCriteria()) {
			String type = (String) criterion.get("type");
			switch (type) {
			case "ACCESSES_CRITERION":
				aggregationCriteria.add(new AccessesCriterion(
						number(criterion, "accessMetricWeight"),
						number(criterion, "writeMetricWeight"),
						number(criterion, "readMetricWeight"),
						number(criterion, "sequenceMetricWeight")));
				break;
			case "REPOSITORY_CRITERION":
				aggregationCriteria.add(new RepositoryCriterion(
						number(criterion, "authorMetricWeight"),
						number(criterion, "commitMetricWeight")));
				break;
			case "STRUCTURE_CRITERION":
				aggregationCriteria.add(new StructureCriterion(
						number(criterion, "oneToOneWeight"),
						number(criterion, "oneToManyWeight"),
						number(criterion, "heritageWeight")));
				break;
			case "FUNCTIONALITY_VECTORIZATION_CALLGRAPH_CRITERION":
				aggregationCriteria.add(new FunctionalityVectorizationCallGraphCriterion(
						number(criterion, "controllersWeight"),
						number(criterion, "servicesWeight"),
						number(criterion, "intermediateMethodsWeight"),
						number(criterion, "entitiesWeight")));
				break;
			case "FUNCTIONALITY_VECTORIZATION_ACCESSES_CRITERION":
				aggregationCriteria.add(new FunctionalityVectorizationSequenceOfAccessesCriterion(
						number(criterion, "readMetricWeight"),
						number(criterion, "writeMetricWeight")));
				break;
			default:
				throw new AssertionError("No weights mapping for " + type);
			}
		}
		return aggregationCriteria;
	}

	private float number(Map<String, Object> criterion, String key) {
		return ((Number) criterion.get(key)).floatValue();
	}

	@Override
	public String createClusterRepresentation(String similarityId) {
		try {
			editingChainService.runAlgorithmOperation(similarityId, new SciPyOperation("N", 3));
		} catch (Exception e) {
			throw new AssertionError("Could not create cluster representation for " + similarityId, e);
		}

		List<ClusterRepresentation> clusterRepresentations = similarityService.getClusterRepresentations(similarityId);
		if (clusterRepresentations.isEmpty())
			throw new AssertionError("No cluster representation was created for " + similarityId);

		// The query has no order. ObjectIds sort by creation, so the greatest is the newest.
		return clusterRepresentations.stream().map(ClusterRepresentation::getId).max(String::compareTo).get();
	}

	@Override
	public Map<String, List<String>> getClusters(String clusterRepresentationId) {
		Map<String, List<String>> clusters = new TreeMap<>();
		clusterRepresentationService.getClusterRepresentationById(clusterRepresentationId).getClusters().forEach((name, cluster) -> {
			List<String> entities = new ArrayList<>();
			cluster.getElements().forEach(element -> entities.add(element.getName()));
			Collections.sort(entities);
			clusters.put(name, entities);
		});
		return clusters;
	}

	@Override
	public int representationCount(String softwareSystemId) {
		return softwareSystemService.getRepresentationTypes(softwareSystemId).size();
	}

	@Override
	public void deleteSoftwareSystem(String softwareSystemId) {
		softwareSystemService.deleteSoftwareSystem(softwareSystemId);
	}
}
