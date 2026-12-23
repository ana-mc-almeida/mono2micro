package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.clusterRepresentation.ClusterRepresentationMetricCalculator;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.scipy.SciPyOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ClusterRepresentationFixture;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.representationInformation.RepresentationInformation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * What a cluster representation's metrics record holds, and when it is computed (ticket 13, D-011, D-041): measured whole at creation, beside what
 * the run measured itself; copied by an edit, which keeps what it cannot have changed; copied whole by a snapshot; and recomputed on the first read
 * that finds it outdated, and not on the second.
 *
 * <p>The cluster representations carry a {@link CountingInformation} block instead of the real ones, whose hooks reach for the database: its one
 * metric is each cluster's size, and the cluster representation's is how many clusters it has. What the edits do to functionalities is in
 * {@code ManualOperationCharacterizationTest}.
 */
@DisplayName("A metrics record")
class MetricsRecordTest {

	private static final String SIZE = CountingInformation.SIZE;

	private CountingInformation counting;
	private PartitionsClusterRepresentation input;

	@BeforeEach
	void setUp() {
		counting = new CountingInformation();
		input = ClusterRepresentationFixture.with()
				.cluster("C1", 1, 2)
				.cluster("C2", 3)
				.cluster("C3", 4)
				.representationInformation(counting)
				.build();
	}

	@Nested
	@DisplayName("measured at creation")
	class Measured {

		@Test
		@DisplayName("holds what the run measured beside each computed metric, and each cluster's, and is up to date")
		void holdsTheRunsMetrics() throws Exception {
			MetricsRecord record = MetricsRecord.measured(input, Collections.singletonMap(SciPyOperation.SILHOUETTE_SCORE, 0.4));

			assertThat(record.getClusterRepresentation()).isSameAs(input);
			assertThat(record.getMetrics()).containsOnly(entry(SciPyOperation.SILHOUETTE_SCORE, 0.4), entry(SIZE, 3.0));
			assertThat(record.clusterMetrics("C1")).containsExactly(entry(SIZE, 2.0));
			assertThat(record.clusterMetrics("C3")).containsExactly(entry(SIZE, 1.0));
			assertThat(record.isOutdated()).isFalse();
		}

		@Test
		@DisplayName("is measured again only with its own cluster representation")
		void remeasuresOnlyItsOwn() throws Exception {
			MetricsRecord record = MetricsRecord.measured(input, Collections.emptyMap());

			assertThatThrownBy(() -> record.remeasure(ClusterRepresentationFixture.with().cluster("C1", 1).build()))
					.isInstanceOf(IllegalArgumentException.class);
		}

		@Test
		@DisplayName("points, once measured again, to the cluster representation it was measured with, not to the copy it was read with")
		void pointsToTheRemeasuredClusterRepresentation() throws Exception {
			MetricsRecord record = MetricsRecord.measured(input, Collections.emptyMap());
			PartitionsClusterRepresentation updated = sameClustersAs(input);
			updated.setId(input.getId());

			record.remeasure(updated);

			assertThat(record.getClusterRepresentation()).isSameAs(updated);
		}
	}

	@Nested
	@DisplayName("copied by an edit")
	class CopiedByAnEdit {

		private MetricsRecord inputMetrics;

		@BeforeEach
		void measureTheInput() throws Exception {
			inputMetrics = MetricsRecord.measured(input, Collections.singletonMap(SciPyOperation.SILHOUETTE_SCORE, 0.4));
		}

		@Test
		@DisplayName("keeps each cluster's metrics when an output cluster holds the same entities, under the output cluster's name")
		void keepsTheClustersItDidNotChange() {
			PartitionsClusterRepresentation output = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("Renamed", 3)
					.cluster("C3", 4)
					.build();

			MetricsRecord copy = inputMetrics.copyFor(output);

			assertThat(copy.getClusterRepresentation()).isSameAs(output);
			assertThat(copy.clusterMetrics("C1")).containsExactly(entry(SIZE, 2.0));
			assertThat(copy.clusterMetrics("Renamed")).containsExactly(entry(SIZE, 1.0));
			assertThat(copy.clusterMetrics("C2")).isEmpty();
			assertThat(copy.isOutdated()).as("no cluster's entities changed").isFalse();
		}

		@Test
		@DisplayName("drops the metrics of each cluster whose entities changed, and is outdated")
		void dropsTheClustersItChanged() {
			PartitionsClusterRepresentation output = ClusterRepresentationFixture.with()
					.cluster("C1", 1, 2)
					.cluster("M", 3, 4)
					.build();

			MetricsRecord copy = inputMetrics.copyFor(output);

			assertThat(copy.clusterMetrics("C1")).containsExactly(entry(SIZE, 2.0));
			assertThat(copy.clusterMetrics("M")).isEmpty();
			assertThat(copy.isOutdated()).isTrue();
		}

		@Test
		@DisplayName("keeps every computed metric, and none the run measured, which describe only the run's clusters (D-049)")
		void dropsWhatTheRunMeasured() throws Exception {
			String anotherAlgorithmsMetric = "Modularity";
			Map<String, Object> measuredByTheRun = new HashMap<>();
			measuredByTheRun.put(SciPyOperation.SILHOUETTE_SCORE, 0.4);
			measuredByTheRun.put(anotherAlgorithmsMetric, 0.8);
			MetricsRecord runOutput = MetricsRecord.measured(input, measuredByTheRun);

			MetricsRecord copy = runOutput.copyFor(sameClustersAs(input));

			assertThat(copy.getMetrics()).containsOnly(entry(SIZE, 3.0));
			assertThat(runOutput.getMetrics()).containsKeys(SciPyOperation.SILHOUETTE_SCORE, anotherAlgorithmsMetric);
		}

		@Test
		@DisplayName("matches clusters with the same entities one to one, empty ones included")
		void matchesOneToOne() throws Exception {
			PartitionsClusterRepresentation withEmptyClusters = ClusterRepresentationFixture.with()
					.cluster("C1", 1)
					.emptyCluster("E1")
					.emptyCluster("E2")
					.representationInformation(new CountingInformation())
					.build();
			MetricsRecord measured = MetricsRecord.measured(withEmptyClusters, Collections.emptyMap());

			MetricsRecord oneEmptyClusterLess = measured.copyFor(ClusterRepresentationFixture.with().cluster("C1", 1).emptyCluster("E1").build());

			assertThat(oneEmptyClusterLess.clusterMetrics("E1")).containsExactly(entry(SIZE, 0.0));
			assertThat(oneEmptyClusterLess.isOutdated()).as("a cluster is gone").isTrue();
		}

		@Test
		@DisplayName("of an outdated record is outdated, even when no cluster's entities changed")
		void ofAnOutdatedRecordIsOutdated() {
			MetricsRecord outdated = inputMetrics.copyFor(ClusterRepresentationFixture.with().cluster("M", 1, 2, 3, 4).build());

			MetricsRecord copy = outdated.copyFor(sameClustersAs(outdated.getClusterRepresentation()));

			assertThat(copy.isOutdated()).isTrue();
		}
	}

	@Test
	@DisplayName("copied by a snapshot keeps every metric, Silhouette Score included, in maps of its own")
	void copiedByASnapshot() throws Exception {
		MetricsRecord record = MetricsRecord.measured(input, Collections.singletonMap(SciPyOperation.SILHOUETTE_SCORE, 0.4));
		PartitionsClusterRepresentation copy = sameClustersAs(input);

		MetricsRecord snapshot = record.snapshotFor(copy);
		snapshot.addClusterMetric("C1", SIZE, 99.0);

		assertThat(snapshot.getClusterRepresentation()).isSameAs(copy);
		assertThat(snapshot.getMetrics()).isEqualTo(record.getMetrics()).containsKey(SciPyOperation.SILHOUETTE_SCORE);
		assertThat(snapshot.clusterMetrics("C2")).isEqualTo(record.clusterMetrics("C2"));
		assertThat(record.clusterMetrics("C1")).as("the original's").containsExactly(entry(SIZE, 2.0));
		assertThat(snapshot.isOutdated()).isFalse();
	}

	/** {@link MetricsRecordService#upToDateMetricsOf}, which every read that shows metrics goes through (D-041, point 4). */
	@Nested
	@DisplayName("read where the metrics are shown")
	class Read {

		private final ClusterRepresentationRepository clusterRepresentationRepository = mock(ClusterRepresentationRepository.class);
		private final MetricsRecordRepository metricsRecordRepository = mock(MetricsRecordRepository.class);
		private final MetricsRecordService service = new MetricsRecordService();

		@BeforeEach
		void wire() {
			ReflectionTestUtils.setField(service, "clusterRepresentationRepository", clusterRepresentationRepository);
			ReflectionTestUtils.setField(service, "metricsRecordRepository", metricsRecordRepository);
		}

		@Test
		@DisplayName("when up to date, is returned as stored, and nothing is computed or saved")
		void upToDate() throws Exception {
			MetricsRecord record = MetricsRecord.measured(input, Collections.emptyMap());
			record.addMetric(SIZE, 99.0);
			when(metricsRecordRepository.findByClusterRepresentation_Id(input.getId())).thenReturn(Optional.of(record));
			counting.reset();

			assertThat(service.upToDateMetricsOf(input)).isSameAs(record);

			assertThat(record.getMetrics()).containsExactly(entry(SIZE, 99.0));
			assertThat(counting.updates).isZero();
			verify(metricsRecordRepository, never()).save(any());
			verify(clusterRepresentationRepository, never()).save(any());
		}

		@Test
		@DisplayName("when outdated, is recomputed and saved on the first read, and not on the second")
		void outdated() throws Exception {
			PartitionsClusterRepresentation merged = ClusterRepresentationFixture.with()
					.cluster("M", 1, 2, 3)
					.cluster("C3", 4)
					.representationInformation(counting)
					.build();
			MetricsRecord record = MetricsRecord.measured(input, Collections.emptyMap()).copyFor(merged);
			when(metricsRecordRepository.findByClusterRepresentation_Id(merged.getId())).thenReturn(Optional.of(record));
			counting.reset();

			service.upToDateMetricsOf(merged);

			assertThat(record.isOutdated()).isFalse();
			assertThat(record.getMetrics()).containsExactly(entry(SIZE, 2.0));
			assertThat(record.clusterMetrics("M")).containsExactly(entry(SIZE, 3.0));
			assertThat(counting.updates).isEqualTo(1);
			assertThat(counting.measures).isEqualTo(1);
			verify(metricsRecordRepository).save(record);
			verify(clusterRepresentationRepository).save(merged);

			service.upToDateMetricsOf(merged);

			assertThat(counting.updates).isEqualTo(1);
			assertThat(counting.measures).isEqualTo(1);
			verify(metricsRecordRepository, times(1)).save(any());
		}
	}

	/** A new cluster representation with the same clusters, as an edit that changed no cluster's entities leaves it. */
	private static PartitionsClusterRepresentation sameClustersAs(ClusterRepresentation clusterRepresentation) {
		ClusterRepresentationFixture fixture = ClusterRepresentationFixture.with();
		for (Cluster cluster : clusterRepresentation.getClusters().values()) {
			int[] entityIDs = cluster.getElementsIDs().stream().mapToInt(Short::intValue).toArray();
			if (entityIDs.length == 0)
				fixture.emptyCluster(cluster.getName());
			else fixture.cluster(cluster.getName(), entityIDs);
		}
		return fixture.build();
	}

	/** An information block whose only metric is each cluster's size, and which counts its updates and measurements. */
	private static class CountingInformation extends RepresentationInformation {
		static final String SIZE = "Size";

		int updates;
		int measures;

		void reset() {
			updates = 0;
			measures = 0;
		}

		@Override
		public String getType() {
			return "Counting";
		}

		@Override
		public void deleteProperties(GridFsService gridFsService, FunctionalityService functionalityService) {}

		@Override
		public void setup(ClusterRepresentation clusterRepresentation, GridFsService gridFsService, FunctionalityRepository functionalityRepository) {}

		@Override
		public void update(ClusterRepresentation clusterRepresentation, GridFsService gridFsService, FunctionalityRepository functionalityRepository) {
			updates++;
		}

		@Override
		public void snapshot(
				ClusterRepresentation snapshotClusterRepresentation,
				ClusterRepresentation clusterRepresentation,
				FunctionalityService functionalityService
		) {}

		@Override
		public List<ClusterRepresentationMetricCalculator> getClusterRepresentationMetrics() {
			return Collections.singletonList(new ClusterRepresentationMetricCalculator() {
				@Override
				public String getType() {
					return SIZE;
				}

				@Override
				public Object calculateMetric(ClusterRepresentation clusterRepresentation, MetricsRecord record) {
					measures++;
					for (Cluster cluster : clusterRepresentation.getClusters().values())
						record.addClusterMetric(cluster.getName(), SIZE, (double) cluster.getElements().size());
					return (double) clusterRepresentation.getClusters().size();
				}
			});
		}

		@Override
		public List<String> getParameters() {
			return Collections.emptyList();
		}

		@Override
		public String getEdgeWeights(ClusterRepresentation clusterRepresentation, GridFsService gridFsService) {
			return "[]";
		}

		@Override
		public String getSearchItems(ClusterRepresentation clusterRepresentation) {
			return "[]";
		}
	}
}
