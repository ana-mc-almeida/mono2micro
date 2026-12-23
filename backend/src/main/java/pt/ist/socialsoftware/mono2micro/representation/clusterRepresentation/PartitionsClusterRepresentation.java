package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation;

import com.fasterxml.jackson.annotation.JsonTypeName;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.granularity.DomainEntity;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.*;

@JsonTypeName(PartitionsClusterRepresentation.PARTITIONS_CLUSTER_REPRESENTATION)
public class PartitionsClusterRepresentation extends ClusterRepresentation {
	public static final String PARTITIONS_CLUSTER_REPRESENTATION = "Partitions Cluster Representation";

	public PartitionsClusterRepresentation() { this.type = PARTITIONS_CLUSTER_REPRESENTATION; }

	public PartitionsClusterRepresentation(Similarity similarity) {
		super(similarity);
		this.type = PARTITIONS_CLUSTER_REPRESENTATION;
	}

	public PartitionsClusterRepresentation(
			PartitionsClusterRepresentation clusterRepresentation,
			String snapshotName,
			FunctionalityService functionalityService
	) throws Exception {
		this.type = PARTITIONS_CLUSTER_REPRESENTATION;
		this.name = snapshotName;
		setSimilarity(clusterRepresentation.getSimilarity());
		this.expert = clusterRepresentation.isExpert();
		for (Cluster cluster : clusterRepresentation.getClusters().values())
			addCluster(new PartitionCluster((PartitionCluster) cluster));
		List<RepresentationInformation> representationInformations = clusterRepresentation.getSimilarity().informationBlocks();
		for (RepresentationInformation representationInformation : representationInformations)
			representationInformation.snapshot(this, clusterRepresentation, functionalityService);
	}

	/**
	 * Adds a cluster for each entry of {@code clustersJSON}, which maps a cluster's name to its entities' ids, in name order. An imported
	 * representation keeps the names it was given; otherwise each name is prefixed with "Cluster".
	 */
	public void addClusters(JSONObject clustersJSON, Map<Short, String> idToEntity) throws JSONException {
		Iterator<String> names = clustersJSON.sortedKeys();
		List<String> clusterNames = new ArrayList<>();
		while (names.hasNext())
			clusterNames.add(names.next());
		Collections.sort(clusterNames);

		for (String name : clusterNames) {
			JSONArray entities = clustersJSON.getJSONArray(name);
			PartitionCluster cluster = new PartitionCluster(isExpert() ? name : "Cluster" + name);
			for (int i = 0; i < entities.length(); i++) {
				short entityID = (short) entities.getInt(i);
				cluster.addElement(new DomainEntity(entityID, idToEntity.get(entityID)));
			}
			addCluster(cluster);
		}
	}

	@Override
	public void setup(GridFsService gridFsService, FunctionalityRepository functionalityRepository) throws Exception {
		List<RepresentationInformation> representationInformations = getSimilarity().informationBlocks();
		for (RepresentationInformation representationInformation : representationInformations)
			representationInformation.setup(this, gridFsService, functionalityRepository);
	}

	@Override
	public void update(GridFsService gridFsService, FunctionalityRepository functionalityRepository) throws Exception {
		for (RepresentationInformation representationInformation : representationInformations)
			representationInformation.update(this, gridFsService, functionalityRepository);
	}

	@Override
	public void deleteProperties(GridFsService gridFsService, FunctionalityService functionalityService) {
		representationInformations.forEach(representationInformation -> representationInformation.deleteProperties(gridFsService, functionalityService));
	}

	@Override
	public ClusterRepresentation copy(FunctionalityService functionalityService) throws Exception {
		return new PartitionsClusterRepresentation(this, name, functionalityService);
	}
}
