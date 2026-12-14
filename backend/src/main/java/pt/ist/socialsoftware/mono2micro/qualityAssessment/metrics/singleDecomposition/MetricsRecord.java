package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation.ClusterRepresentationMetricCalculator;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.functionality.FunctionalityComplexityMetricCalculator;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.functionality.FunctionalityMetricCalculator;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.functionality.FunctionalityPerformanceMetricCalculator;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.RepresentationInformation;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation.functionalityKey;
import static pt.ist.socialsoftware.mono2micro.representation.domain.Representation.ACCESSES_TYPE;

/**
 * The metrics of one cluster representation (D-011, D-016, D-041): its own, each cluster's by name, and each functionality's by name. It points to
 * its cluster representation, which does not point back, so a cluster representation never changes when its metrics are filled in. Its own are
 * what Quality Assessment computed and, kept apart, what the run that produced it measured itself (D-049).
 *
 * <p>An algorithm run and an expert import measure their output whole when they create it ({@link #measured}). An edit copies its input's record
 * ({@link #copyFor}), keeping what the edit cannot have changed, and the copy is outdated unless no cluster's entities changed and no functionality
 * was dropped. An outdated record is measured again on the next read that needs it ({@link #remeasure}). A functionality's metrics need its
 * traces, which exist only while the functionality is being created, so a remeasure computes only the functionalities that have no metrics yet:
 * those the edit dropped and the update created again. The others keep the values they were created with.
 */
@Document("metricsRecord")
public class MetricsRecord {
	private static final List<FunctionalityMetricCalculator> FUNCTIONALITY_METRICS = Collections.unmodifiableList(Arrays.asList(
			new FunctionalityComplexityMetricCalculator(),
			new FunctionalityPerformanceMetricCalculator()));

	@Id
	private String id = new ObjectId().toHexString();
	/** Eager, as an abstract type (D-024). */
	@DBRef
	private ClusterRepresentation clusterRepresentation;
	/** What Quality Assessment computed. */
	private Map<String, Object> metrics = new HashMap<>();
	/**
	 * What the run that produced the cluster representation measured itself, such as Silhouette Score (D-011, D-049). It describes only that run's
	 * clusters, so an edit's copy drops it all, and a snapshot, whose clusters are its original's, keeps it.
	 */
	private Map<String, Object> measuredByTheRun = new HashMap<>();
	/** By cluster name. */
	private Map<String, Map<String, Object>> clusterMetrics = new HashMap<>();
	/** By functionality, under {@link AccessesInformation#functionalityKey}. */
	private Map<String, Map<String, Object>> functionalityMetrics = new HashMap<>();
	private boolean outdated;

	/** For Spring Data. */
	public MetricsRecord() {}

	/** An empty record of {@code clusterRepresentation}, up to date: what an edit's or a snapshot's copy fills, and what a test starts from. */
	public MetricsRecord(ClusterRepresentation clusterRepresentation) {
		this(clusterRepresentation, Collections.emptyMap());
	}

	/** A record of {@code clusterRepresentation} that holds only what the run that produced it measured itself: what {@link #measured} fills. */
	public MetricsRecord(ClusterRepresentation clusterRepresentation, Map<String, Object> measuredByTheRun) {
		this.clusterRepresentation = clusterRepresentation;
		this.measuredByTheRun.putAll(measuredByTheRun);
	}

	/**
	 * A new record of {@code clusterRepresentation}, which was just set up, measured whole, with {@code measuredByTheRun} beside the computed metrics:
	 * what the run that produced it measured itself, such as Silhouette Score.
	 */
	public static MetricsRecord measured(ClusterRepresentation clusterRepresentation, Map<String, Object> measuredByTheRun) throws Exception {
		MetricsRecord record = new MetricsRecord(clusterRepresentation, measuredByTheRun);
		record.measure(clusterRepresentation);
		return record;
	}

	/**
	 * Measures {@code clusterRepresentation} again, which is this record's, after its update created again the functionalities an edit dropped:
	 * computes those functionalities' metrics and every cluster representation and cluster metric, and marks the record up to date. The record then
	 * points to {@code clusterRepresentation}, not to the copy it was read with, which the update did not reach.
	 *
	 * @throws IllegalArgumentException
	 * if {@code clusterRepresentation} is not this record's
	 */
	public void remeasure(ClusterRepresentation clusterRepresentation) throws Exception {
		if (!clusterRepresentation.getId().equals(this.clusterRepresentation.getId()))
			throw new IllegalArgumentException("Metrics record " + id + " is cluster representation " + this.clusterRepresentation.getId()
					+ "'s, not " + clusterRepresentation.getId() + "'s.");
		measure(clusterRepresentation);
		this.clusterRepresentation = clusterRepresentation;
	}

	/**
	 * The record of {@code output}, an edit of this record's cluster representation (D-041), not saved:
	 *
	 * <ul>
	 * <li>this record's computed metrics, without any the run measured, which describe only the run's clusters (D-049);
	 * <li>a cluster's metrics when an output cluster holds exactly its entities, under the output cluster's name, so a rename keeps them all;
	 * <li>the metrics of the functionalities {@code output} kept.
	 * </ul>
	 *
	 * <p>It is outdated when any cluster's entities changed, or the edit dropped a functionality, whose metrics only the update can compute again,
	 * or when this record is. A rename does neither, so its copy is as up to date as its input's.
	 */
	public MetricsRecord copyFor(ClusterRepresentation output) {
		MetricsRecord copy = new MetricsRecord(output);
		copy.metrics.putAll(metrics);

		Map<Set<Short>, Deque<String>> inputClustersByEntities = new HashMap<>();
		for (Cluster cluster : clusterRepresentation.getClusters().values())
			inputClustersByEntities.computeIfAbsent(cluster.getElementsIDs(), entities -> new ArrayDeque<>()).add(cluster.getName());
		boolean entitiesChanged = false;
		for (Cluster cluster : output.getClusters().values()) {
			Deque<String> sameEntities = inputClustersByEntities.get(cluster.getElementsIDs());
			if (sameEntities == null || sameEntities.isEmpty()) {
				entitiesChanged = true;
				continue;
			}
			String inputCluster = sameEntities.remove(cluster.getName()) ? cluster.getName() : sameEntities.poll();
			Map<String, Object> inputClusterMetrics = clusterMetrics.get(inputCluster);
			if (inputClusterMetrics != null)
				copy.clusterMetrics.put(cluster.getName(), new HashMap<>(inputClusterMetrics));
		}
		entitiesChanged |= inputClustersByEntities.values().stream().anyMatch(names -> !names.isEmpty());

		AccessesInformation inputAccesses = accessesOf(clusterRepresentation);
		AccessesInformation outputAccesses = accessesOf(output);
		boolean functionalitiesDropped = false;
		if (outputAccesses != null) {
			for (Functionality functionality : outputAccesses.getFunctionalities().values()) {
				Map<String, Object> kept = functionalityMetrics.get(functionalityKey(functionality.getName()));
				if (kept != null)
					copy.functionalityMetrics.put(functionalityKey(functionality.getName()), new HashMap<>(kept));
			}
			functionalitiesDropped = inputAccesses != null
					&& !outputAccesses.getFunctionalities().keySet().containsAll(inputAccesses.getFunctionalities().keySet());
		}

		copy.outdated = outdated || entitiesChanged || functionalitiesDropped;
		return copy;
	}

	/**
	 * The record of {@code copy}, a snapshot of this record's cluster representation, not saved: every metric as it is, what the run measured
	 * included.
	 */
	public MetricsRecord snapshotFor(ClusterRepresentation copy) {
		MetricsRecord snapshot = new MetricsRecord(copy, measuredByTheRun);
		snapshot.metrics.putAll(metrics);
		clusterMetrics.forEach((name, values) -> snapshot.clusterMetrics.put(name, new HashMap<>(values)));
		functionalityMetrics.forEach((name, values) -> snapshot.functionalityMetrics.put(name, new HashMap<>(values)));
		snapshot.outdated = outdated;
		return snapshot;
	}

	public String getId() {
		return id;
	}

	public ClusterRepresentation getClusterRepresentation() {
		return clusterRepresentation;
	}

	/** The cluster representation's own metrics, by metric name, as shown: what the run measured and what Quality Assessment computed. */
	public Map<String, Object> getMetrics() {
		Map<String, Object> shown = new HashMap<>(measuredByTheRun);
		shown.putAll(metrics);
		return Collections.unmodifiableMap(shown);
	}

	/** Sets one of the cluster representation's computed metrics. */
	public void addMetric(String metricType, Object value) {
		metrics.put(metricType, value);
	}

	/** Whether an edit changed what these metrics measure since they were computed: they are recomputed on the next read that needs them. */
	public boolean isOutdated() {
		return outdated;
	}

	/** The cluster's metrics by metric name; none when it has not been measured since an edit changed its entities. */
	public Map<String, Object> clusterMetrics(String clusterName) {
		return clusterMetrics.getOrDefault(clusterName, Collections.emptyMap());
	}

	/** Sets one of the cluster's metrics, as a cluster representation metric's calculator measures it. */
	public void addClusterMetric(String clusterName, String metricType, Object value) {
		clusterMetrics.computeIfAbsent(clusterName, name -> new HashMap<>()).put(metricType, value);
	}

	/** The functionality's metrics by metric name; none when it has not been measured since it was created. */
	public Map<String, Object> functionalityMetrics(String functionalityName) {
		return functionalityMetrics.getOrDefault(functionalityKey(functionalityName), Collections.emptyMap());
	}

	/** Sets one of the functionality's metrics. */
	public void addFunctionalityMetric(String functionalityName, String metricType, Object value) {
		functionalityMetrics.computeIfAbsent(functionalityKey(functionalityName), name -> new HashMap<>()).put(metricType, value);
	}

	/** One of the functionality's metrics, or null when it has none. */
	public Object functionalityMetric(String functionalityName, String metricType) {
		return functionalityMetrics(functionalityName).get(metricType);
	}

	/**
	 * Computes the metrics of every functionality that has none, while it still holds the traces it was created with, then every cluster
	 * representation and cluster metric its information blocks list.
	 */
	private void measure(ClusterRepresentation clusterRepresentation) throws Exception {
		AccessesInformation accesses = accessesOf(clusterRepresentation);
		if (accesses != null) {
			for (Functionality functionality : accesses.getFunctionalities().values()) {
				if (!functionalityMetrics.containsKey(functionalityKey(functionality.getName())))
					measureFunctionality(accesses, clusterRepresentation, functionality);
			}
		}

		for (RepresentationInformation representationInformation : clusterRepresentation.getRepresentationInformations())
			for (ClusterRepresentationMetricCalculator calculator : representationInformation.getClusterRepresentationMetrics())
				addMetric(calculator.getType(), calculator.calculateMetric(clusterRepresentation, this));
		outdated = false;
	}

	private void measureFunctionality(AccessesInformation accesses, ClusterRepresentation clusterRepresentation, Functionality functionality) throws Exception {
		if (functionality.getTraces() == null)
			throw new IllegalStateException("Functionality " + functionality.getName() + " has no metrics, and no traces to compute them from: only a"
					+ " functionality being created holds its traces.");
		for (FunctionalityMetricCalculator calculator : FUNCTIONALITY_METRICS)
			addFunctionalityMetric(functionality.getName(), calculator.getType(), calculator.calculateMetric(accesses, clusterRepresentation, functionality));
	}

	private static AccessesInformation accessesOf(ClusterRepresentation clusterRepresentation) {
		return (AccessesInformation) clusterRepresentation.getRepresentationInformationByType(ACCESSES_TYPE);
	}
}
