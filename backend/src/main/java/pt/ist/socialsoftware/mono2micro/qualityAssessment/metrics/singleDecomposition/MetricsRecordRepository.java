package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

/**
 * The metrics records, one per cluster representation (D-016), read and written through {@link MetricsRecordService}. The underscore walks the
 * cluster representation reference, a DBRef.
 */
public interface MetricsRecordRepository extends MongoRepository<MetricsRecord, String> {
	Optional<MetricsRecord> findByClusterRepresentation_Id(String clusterRepresentationId);

	void deleteByClusterRepresentation_Id(String clusterRepresentationId);
}
