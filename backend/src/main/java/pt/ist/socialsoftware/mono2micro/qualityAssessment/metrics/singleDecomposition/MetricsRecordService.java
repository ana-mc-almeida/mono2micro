package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;

import java.util.HashMap;
import java.util.Map;

/**
 * The metrics records' lifecycle (D-011, D-041): measured when a cluster representation is created, read as stored, recomputed on the first read
 * that finds one outdated, and deleted with its cluster representation. What a record holds, and how an edit or a snapshot copies it, is
 * {@link MetricsRecord}'s.
 */
@Service
public class MetricsRecordService {
	@Autowired
	MetricsRecordRepository metricsRecordRepository;

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	@Autowired
	FunctionalityRepository functionalityRepository;

	@Autowired
	GridFsService gridFsService;

	/**
	 * Measures {@code clusterRepresentation}, which was just set up, whole, and saves its record. {@code measuredByTheRun} is what the run that
	 * produced it measured itself, such as Silhouette Score, which the record keeps beside the computed metrics. It is measured before it is saved,
	 * while its new functionalities still hold their traces, so a failed measure leaves nothing behind.
	 */
	public void measureNew(ClusterRepresentation clusterRepresentation, Map<String, Object> measuredByTheRun) throws Exception {
		metricsRecordRepository.save(MetricsRecord.measured(clusterRepresentation, measuredByTheRun));
	}

	/**
	 * The cluster representation's metrics record, as stored: an outdated one is not recomputed here.
	 *
	 * @throws IllegalStateException
	 * if it has none, which only a cluster representation saved before ticket 13 lacks (it is not migrated)
	 */
	public MetricsRecord recordOf(String clusterRepresentationId) {
		return metricsRecordRepository.findByClusterRepresentation_Id(clusterRepresentationId)
				.orElseThrow(() -> new IllegalStateException("Cluster representation " + clusterRepresentationId + " has no metrics record."));
	}

	/**
	 * The cluster representation's metrics record, recomputed first if an edit left it outdated (D-041, point 4). The update creates again the
	 * functionalities the edit dropped, the record computes their metrics and every cluster representation and cluster metric, and both are saved,
	 * the record up to date. A second read finds it up to date and computes nothing. Every read that shows metrics an edit may have outdated goes
	 * through here: Update Metrics, the views' metric table and modal, the functionality view, the comparison and Snapshot.
	 */
	public MetricsRecord upToDateMetricsOf(ClusterRepresentation clusterRepresentation) throws Exception {
		MetricsRecord record = recordOf(clusterRepresentation.getId());
		if (record.isOutdated()) {
			clusterRepresentation.update(gridFsService, functionalityRepository);
			record.remeasure(clusterRepresentation);
			clusterRepresentationRepository.save(clusterRepresentation);
			metricsRecordRepository.save(record);
		}
		return record;
	}

	/**
	 * The metrics of each of the cluster representation's clusters, by cluster name, recomputed first if an edit left them outdated (D-044). A
	 * cluster with none has an empty entry.
	 */
	public Map<String, Map<String, Object>> clusterMetricsOf(String clusterRepresentationId) throws Exception {
		ClusterRepresentation clusterRepresentation = clusterRepresentationRepository.getById(clusterRepresentationId);
		MetricsRecord record = upToDateMetricsOf(clusterRepresentation);

		Map<String, Map<String, Object>> clusterMetrics = new HashMap<>();
		for (Cluster cluster : clusterRepresentation.getClusters().values())
			clusterMetrics.put(cluster.getName(), record.clusterMetrics(cluster.getName()));
		return clusterMetrics;
	}

	/** Saves a record an edit or a snapshot copied ({@link MetricsRecord#copyFor}, {@link MetricsRecord#snapshotFor}). */
	public void save(MetricsRecord record) {
		metricsRecordRepository.save(record);
	}

	/** Deletes the cluster representation's metrics record, as deleting the cluster representation must. */
	public void deleteRecordOf(String clusterRepresentationId) {
		metricsRecordRepository.deleteByClusterRepresentation_Id(clusterRepresentationId);
	}
}
