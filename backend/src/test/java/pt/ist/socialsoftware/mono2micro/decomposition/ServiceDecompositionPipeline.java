package pt.ist.socialsoftware.mono2micro.decomposition;

import org.springframework.mock.web.MockMultipartFile;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystemService;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.EditingChainService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.SciPyOperation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.representation.service.RepresentationService;
import pt.ist.socialsoftware.mono2micro.similarity.dto.SimilarityDto;
import pt.ist.socialsoftware.mono2micro.similarity.dto.SimilarityScipyAccessesAndRepositoryDto;
import pt.ist.socialsoftware.mono2micro.similarity.dto.SimilarityScipyClassVectorizationDto;
import pt.ist.socialsoftware.mono2micro.similarity.dto.SimilarityScipyEntityVectorizationDto;
import pt.ist.socialsoftware.mono2micro.similarity.dto.SimilarityScipyFunctionalityVectorizationByCallGraphDto;
import pt.ist.socialsoftware.mono2micro.similarity.dto.SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto;
import pt.ist.socialsoftware.mono2micro.similarity.dto.SimilarityScipyStructureDto;
import pt.ist.socialsoftware.mono2micro.similarity.service.SimilarityService;
import pt.ist.socialsoftware.mono2micro.similarity.domain.similarityMatrix.weights.AccessesWeights;
import pt.ist.socialsoftware.mono2micro.similarity.domain.similarityMatrix.weights.FunctionalityVectorizationCallGraphWeights;
import pt.ist.socialsoftware.mono2micro.similarity.domain.similarityMatrix.weights.FunctionalityVectorizationSequenceOfAccessesWeights;
import pt.ist.socialsoftware.mono2micro.similarity.domain.similarityMatrix.weights.RepositoryWeights;
import pt.ist.socialsoftware.mono2micro.similarity.domain.similarityMatrix.weights.StructureWeights;
import pt.ist.socialsoftware.mono2micro.similarity.domain.similarityMatrix.weights.Weights;
import pt.ist.socialsoftware.mono2micro.utils.Constants;

import java.util.ArrayList;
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
	private final RepresentationService representationService;
	private final SimilarityService similarityService;
	private final ClusterRepresentationService clusterRepresentationService;
	private final EditingChainService editingChainService;

	/** The fixture folder to read representation files from, e.g. {@code quizzes-tutor}. */
	private final String caseName;

	ServiceDecompositionPipeline(
			SoftwareSystemService softwareSystemService,
			RepresentationService representationService,
			SimilarityService similarityService,
			ClusterRepresentationService clusterRepresentationService,
			EditingChainService editingChainService,
			String caseName
	) {
		this.softwareSystemService = softwareSystemService;
		this.representationService = representationService;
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
		List<String> types = new ArrayList<>();
		List<Object> files = new ArrayList<>();

		for (Map.Entry<String, String> representation : similarityCase.representations().entrySet()) {
			byte[] content = RepresentationFiles.read(caseName, representation.getValue());
			types.add(representation.getKey());
			files.add(new MockMultipartFile(
					"representations", caseName + representation.getValue(), "application/json", content));
		}

		try {
			representationService.addRepresentations(
					softwareSystemId, similarityCase.representationGroup(), types, files);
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
	 * the class and entity vectorization DTOs carry <em>only</em> {@code linkageType}, the
	 * structure DTO has no {@code tracesMaxLimit}, and the call-graph DTO adds {@code depth}.
	 * Constructing them directly is also why this implementation never exercises the
	 * {@code @JsonSubTypes} dispatch that {@link HttpDecompositionPipeline} does.
	 */
	private SimilarityDto similarityDto(SimilarityCase similarityCase) {
		Map<String, Object> extra = similarityCase.extraSimilarityFields();

		switch (similarityCase.similarityType()) {
		case SimilarityCase.SIMILARITY_ACCESSES_REPOSITORY: {
			SimilarityScipyAccessesAndRepositoryDto dto = new SimilarityScipyAccessesAndRepositoryDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			dto.setProfileId((String) extra.get("profileId"));
			dto.setTracesMaxLimit((Integer) extra.get("tracesMaxLimit"));
			dto.setTraceType(Constants.TraceType.valueOf((String) extra.get("traceType")));
			dto.setWeightsList(weightsList(similarityCase));
			return dto;
		}
		case SimilarityCase.SIMILARITY_STRUCTURE: {
			SimilarityScipyStructureDto dto = new SimilarityScipyStructureDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			dto.setProfileId((String) extra.get("profileId"));
			dto.setTraceType(Constants.TraceType.valueOf((String) extra.get("traceType")));
			dto.setWeightsList(weightsList(similarityCase));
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
			dto.setDepth((Integer) extra.get("depth"));
			dto.setWeightsList(weightsList(similarityCase));
			return dto;
		}
		case SimilarityCase.SIMILARITY_FV_SEQUENCE_ACCESSES: {
			SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto dto = new SimilarityScipyFunctionalityVectorizationBySequenceOfAccessesDto();
			dto.setKindName(similarityCase.kindName());
			dto.setLinkageType("average");
			dto.setWeightsList(weightsList(similarityCase));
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
	 * rebuilt as the concrete {@code Weights} subclasses, keyed by the same {@code type}
	 * literal that {@code WeightsFactory} dispatches on.
	 */
	private List<Weights> weightsList(SimilarityCase similarityCase) {
		List<Weights> weightsList = new ArrayList<>();

		for (Map<String, Object> weights : similarityCase.weights()) {
			String type = (String) weights.get("type");
			switch (type) {
			case "ACCESSES_WEIGHTS":
				weightsList.add(new AccessesWeights(
						number(weights, "accessMetricWeight"),
						number(weights, "writeMetricWeight"),
						number(weights, "readMetricWeight"),
						number(weights, "sequenceMetricWeight")));
				break;
			case "REPOSITORY_WEIGHTS":
				weightsList.add(new RepositoryWeights(
						number(weights, "authorMetricWeight"),
						number(weights, "commitMetricWeight")));
				break;
			case "STRUCTURE_WEIGHTS":
				weightsList.add(new StructureWeights(
						number(weights, "oneToOneWeight"),
						number(weights, "oneToManyWeight"),
						number(weights, "heritageWeight")));
				break;
			case "FUNCTIONALITY_VECTORIZATION_CALLGRAPH_WEIGHTS":
				weightsList.add(new FunctionalityVectorizationCallGraphWeights(
						number(weights, "controllersWeight"),
						number(weights, "servicesWeight"),
						number(weights, "intermediateMethodsWeight"),
						number(weights, "entitiesWeight")));
				break;
			case "FUNCTIONALITY_VECTORIZATION_ACCESSES_WEIGHTS":
				weightsList.add(new FunctionalityVectorizationSequenceOfAccessesWeights(
						number(weights, "readMetricWeight"),
						number(weights, "writeMetricWeight")));
				break;
			default:
				throw new AssertionError("No weights mapping for " + type);
			}
		}
		return weightsList;
	}

	private float number(Map<String, Object> weights, String key) {
		return ((Number) weights.get(key)).floatValue();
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
