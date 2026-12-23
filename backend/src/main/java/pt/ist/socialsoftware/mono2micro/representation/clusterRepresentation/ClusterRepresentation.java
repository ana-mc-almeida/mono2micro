package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation;

import org.springframework.data.mongodb.core.mapping.DBRef;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.granularity.Element;
import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.Similarity;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.*;

/**
 * A representation made of clusters, such as a candidate microservices decomposition (D-010). It is one kind of {@link Representation}, stored with
 * the others, and was either collected (imported) or produced by an operation. It does not know which: only the operation links the two (D-016).
 *
 * <p>It is measured with a Similarity of its own software system, which it keeps for good (D-015): its metrics, functionalities and edge weights
 * read their settings through it. Its metrics are in its metrics record, which points to it (D-011, D-041).
 */
public abstract class ClusterRepresentation extends Representation {
	String type;
	boolean expert;
	Map<String, Cluster> clusters = new HashMap<>();
	/** Eager: the information blocks downcast it, and a lazy reference to an abstract type cannot be downcast (D-024). */
	@DBRef
	Similarity similarity;
	/**
	 * Where the graph view placed its nodes, as the frontend saved it, or null when it never did (D-016). It is view state, saved in place outside
	 * the editing chain, so undo and redo do not reach it. An edit's output starts with none, and a snapshot keeps its original's.
	 */
	String graphLayout;

	List<RepresentationInformation> representationInformations = new ArrayList<>();

	public ClusterRepresentation() {}

	/** A cluster representation of {@code similarity}'s software system, measured with it. */
	public ClusterRepresentation(Similarity similarity) {
		setSimilarity(similarity);
	}

	/**
	 * Fails unless it is measured with a Similarity of its own software system (D-015). Checked whenever it is saved.
	 *
	 * @throws IllegalStateException
	 * if it has no Similarity or no software system, or its Similarity belongs to another software system
	 */
	public void requireSimilarityOfItsSoftwareSystem() {
		if (similarity == null)
			throw new IllegalStateException("Cluster representation " + id + " is measured with no Similarity.");
		if (softwareSystem == null)
			throw new IllegalStateException("Cluster representation " + id + " belongs to no software system.");
		String similaritySoftwareSystemId = similarity.getSoftwareSystem().getId();
		if (!softwareSystem.getId().equals(similaritySoftwareSystemId))
			throw new IllegalStateException("Cluster representation " + id + " belongs to software system " + softwareSystem.getId()
					+ ", but its Similarity " + similarity.getId() + " to " + similaritySoftwareSystemId + ".");
	}

	/** Itself, then its Similarity, whose kind the Similarity-kind family answers with: the kind the Context Mapper export requires (D-051). */
	@Override
	public List<Object> exportInputs() {
		return Arrays.asList(this, similarity);
	}

	public abstract void setup(GridFsService gridFsService, FunctionalityRepository functionalityRepository) throws Exception;

	public abstract void update(GridFsService gridFsService, FunctionalityRepository functionalityRepository) throws Exception;

	public abstract void deleteProperties(GridFsService gridFsService, FunctionalityService functionalityService);

	/**
	 * A new cluster representation with a new id, its own copy of every cluster, and the same name and Similarity, but no graph layout.
	 * Its information blocks are copied too, functionalities and redesigns included, with new ids; the copied functionalities and redesigns are
	 * saved.
	 */
	public abstract ClusterRepresentation copy(FunctionalityService functionalityService) throws Exception;

	@Override
	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public boolean isExpert() {
		return expert;
	}

	public void setExpert(boolean expert) {
		this.expert = expert;
	}

	public List<RepresentationInformation> getRepresentationInformations() {
		return representationInformations;
	}

	public void setRepresentationInformations(List<RepresentationInformation> representationInformations) {
		this.representationInformations = representationInformations;
	}

	public void addRepresentationInformation(RepresentationInformation representationInformation) {
		this.representationInformations.add(representationInformation);
	}

	/** Its information block of the given class, or null when it holds none (D-050). */
	public <T extends RepresentationInformation> T getRepresentationInformation(Class<T> blockClass) {
		return this.representationInformations.stream().filter(blockClass::isInstance).map(blockClass::cast).findFirst().orElse(null);
	}

	/** Its information block with the given name on the API, for the routes that take one; inside the backend, look a block up by its class. */
	public RepresentationInformation getRepresentationInformationByName(String name) {
		return this.representationInformations.stream().filter(r -> r.getType().equals(name)).findFirst().orElse(null);
	}

	public Similarity getSimilarity() {
		return similarity;
	}

	/** Sets the Similarity it is measured with, and so its software system, which is the Similarity's. */
	public void setSimilarity(Similarity similarity) {
		this.similarity = similarity;
		this.softwareSystem = similarity.getSoftwareSystem();
	}

	public String getGraphLayout() {
		return graphLayout;
	}

	public void setGraphLayout(String graphLayout) {
		this.graphLayout = graphLayout;
	}

	public Map<String, Cluster> getClusters() { return this.clusters; }

	public void setClusters(Map<String, Cluster> clusters) { this.clusters = clusters; }

	public void addCluster(Cluster cluster) {
		Cluster c = this.clusters.putIfAbsent(cluster.getName(), cluster);

		if (c != null) throw new Error("Cluster with name: " + cluster.getName() + " already exists");
	}

	public Cluster removeCluster(String clusterName) {
		Cluster c = this.clusters.remove(clusterName);

		if (c == null) throw new Error("Cluster with name: " + clusterName + " not found");

		return c;
	}

	public Cluster getCluster(String clusterName) {
		Cluster c = this.clusters.get(clusterName);

		if (c == null) throw new Error("Cluster with name: " + clusterName + " not found");

		return c;
	}

	public boolean clusterNameExists(String clusterName) {
		for (String cluster : this.clusters.keySet())
			if (cluster.equals(clusterName))
				return true;
		return false;
	}

	public int maxClusterSize() {
		int max = 0;

		for (Cluster cluster : this.clusters.values()) {
			if (cluster.getElements().size() > max)
				max = cluster.getElements().size();
		}

		return max;
	}

	public Map<Short, String> getEntityIDToClusterName() {
		Map<Short, String> entityIDToClusterName = new HashMap<>();
		for (Cluster cluster : this.clusters.values())
			for (Element element : cluster.getElements())
				entityIDToClusterName.put(element.getId(), cluster.getName());
		return entityIDToClusterName;
	}

	public String getEdgeWeights(String representationInfo, GridFsService gridFsService) throws Exception {
		RepresentationInformation representationInformation = getRepresentationInformationByName(representationInfo);
		return representationInformation.getEdgeWeights(this, gridFsService);
	}

	public String getSearchItems(String representationInfo) throws Exception {
		RepresentationInformation representationInformation = getRepresentationInformationByName(representationInfo);
		return representationInformation.getSearchItems(this);
	}
}