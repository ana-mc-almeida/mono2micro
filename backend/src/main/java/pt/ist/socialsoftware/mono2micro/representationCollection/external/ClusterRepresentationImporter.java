package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityRepository;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;

import javax.management.openmbean.KeyAlreadyExistsException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Set;

/**
 * Imports an expert's clustering, a file of {@code {"clusters": {name: [entity id, ...]}}}, as a cluster representation measured with the Similarity
 * the architect picks (D-015). It is named after that Similarity and the expert, and marked as an expert's.
 */
@Component
public class ClusterRepresentationImporter implements ExternalImporter {

	/** The kind of an expert clustering's file. */
	public static final String EXPERT_CLUSTERING = "Expert Clustering";

	@Autowired
	SimilarityRepository similarityRepository;

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	@Autowired
	ClusterRepresentationService clusterRepresentationService;

	@Autowired
	GridFsService gridFsService;

	@Override
	public Set<String> kinds() {
		return Collections.singleton(EXPERT_CLUSTERING);
	}

	/**
	 * @throws IllegalArgumentException
	 * if the request is not one file with an expert's name and a Similarity, or the Similarity is of another software system
	 * @throws KeyAlreadyExistsException
	 * if the Similarity has a cluster representation of that name already
	 */
	@Override
	public void importFiles(ExternalImportRequest request) throws Exception {
		if (request.getFiles().size() != 1 || request.getName() == null || request.getSimilarityId() == null)
			throw new IllegalArgumentException("An expert clustering is imported as one file, with the expert's name and the Similarity it is measured with.");
		ExternalFile expertFile = request.getFiles().get(0);

		Similarity similarity = similarityRepository.getById(request.getSimilarityId());
		if (!similarity.belongsTo(request.getSoftwareSystemId()))
			throw new IllegalArgumentException("Similarity " + similarity.getId() + " is not of software system " + request.getSoftwareSystemId() + ".");

		String name = similarity.getName() + " " + request.getName();
		if (clusterRepresentationRepository.findNamesBySimilarityId(similarity.getId()).contains(name))
			throw new KeyAlreadyExistsException();

		PartitionsClusterRepresentation clusterRepresentation = new PartitionsClusterRepresentation(similarity);
		clusterRepresentation.setName(name);
		clusterRepresentation.setExpert(true);
		JSONObject clusters = new JSONObject(new String(expertFile.getContent(), StandardCharsets.UTF_8)).getJSONObject("clusters");
		clusterRepresentation.addClusters(clusters, similarity.getIDToEntityName(gridFsService));

		clusterRepresentationService.setupClusterRepresentation(clusterRepresentation, Collections.emptyMap());
	}
}
