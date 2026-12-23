package pt.ist.socialsoftware.mono2micro.decomposition;

import com.mongodb.MongoClientOptions;
import com.mongodb.event.CommandListener;
import com.mongodb.event.CommandStartedEvent;
import com.mongodb.event.CommandFailedEvent;
import com.mongodb.event.CommandSucceededEvent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecord;
import pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.MetricsRecordService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.OperationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain.EditingChainService;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.SimilarityService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationFixture.rename;

/**
 * Times the editing chain's lookups on long chains, and counts the Mongo commands each issues (ticket 34). It prints a table, which ticket 34
 * records, and checks only that a lookup's queries do not grow with the chain, an edit's aside (ticket 43).
 *
 * <p>It runs only when asked, with {@code -Deditingchain.timing=true} (see {@code src/test/README.md}): {@code make coverage} and CI clear the
 * excluded tags, so the {@code integration} tag alone would not keep it out.
 *
 * <p>Each chain starts at a real algorithm run, and its positions are copies of the root saved with a rename between each two, built straight in
 * Mongo: building them through the editing chain would cost as many walks as the chain has edits.
 */
@Tag("integration")
@EnabledIfSystemProperty(named = "editingchain.timing", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("The editing chain's lookups, timed")
class EditingChainLookupTimingE2ETest {

	private static final String CASE = "quizzes-tutor";
	private static final int RUNS = 5;
	private static final AtomicInteger QUERIES = new AtomicInteger();
	private static final AtomicInteger GET_MORES = new AtomicInteger();
	private static final List<String> ROWS = new ArrayList<>();
	private static final Callable<?> NOTHING = () -> null;
	private static final String AN_EDIT = "an edit (rename)";

	@LocalServerPort
	private int port;

	@Autowired
	private TestRestTemplate rest;

	@Autowired
	private EditingChainService editingChainService;

	@Autowired
	private SimilarityService similarityService;

	@Autowired
	private ClusterRepresentationRepository clusterRepresentationRepository;

	@Autowired
	private OperationRepository operationRepository;

	@Autowired
	private MetricsRecordService metricsRecordService;

	@Autowired
	private FunctionalityService functionalityService;

	private final List<Runnable> cleanups = new ArrayList<>();

	/**
	 * Counts the commands the backend's Mongo client sends. A {@code getMore}, which fetches the next batch of a query's results past the first
	 * 101 documents, is counted apart: it continues a query rather than issuing one.
	 */
	@TestConfiguration
	static class CountingMongoClient {
		@Bean
		MongoClientOptions countingMongoClientOptions() {
			return MongoClientOptions.builder().addCommandListener(new CommandListener() {
				@Override
				public void commandStarted(CommandStartedEvent event) {
					("getMore".equals(event.getCommandName()) ? GET_MORES : QUERIES).incrementAndGet();
				}

				@Override
				public void commandSucceeded(CommandSucceededEvent event) {}

				@Override
				public void commandFailed(CommandFailedEvent event) {}
			}).build();
		}
	}

	@AfterEach
	void removeCreatedSoftwareSystems() {
		cleanups.forEach(Runnable::run);
		cleanups.clear();
	}

	@AfterAll
	static void printTable() {
		System.out.println();
		System.out.println("| Lookup | Chain | Median ms | Mongo commands | of which getMore |");
		System.out.println("| --- | --- | --- | --- | --- |");
		ROWS.forEach(System.out::println);
		System.out.println();
	}

	/**
	 * An edit is timed but not compared: its availability check loads every cluster representation of the software system, which grows with the
	 * chain here, but not because of it (ticket 43).
	 */
	@Test
	@DisplayName("Each lookup but an edit issues as many Mongo queries on a chain of 200 edits as on one of 50")
	void chainsOf50And200() throws Exception {
		Map<String, Integer> queriesOn50 = timeTheLookups(50);
		Map<String, Integer> queriesOn200 = timeTheLookups(200);

		queriesOn50.remove(AN_EDIT);
		queriesOn200.remove(AN_EDIT);
		assertThat(queriesOn200).isEqualTo(queriesOn50);
	}

	@Test
	@DisplayName("The cards of 10 chains of 50 edits")
	void cardsOf10ChainsOf50() throws Exception {
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		for (int chain = 0; chain < 10; chain++)
			buildChain(pipeline.createClusterRepresentation(similarity), 50);

		time(new HashMap<>(), "chainCards, with the list it reads", "10 × 50",
				() -> editingChainService.chainCards(similarityService.getClusterRepresentations(similarity)));
	}

	/** Times each lookup on a new chain of {@code edits} edits, and returns the Mongo queries each issued, {@code getMore} aside. */
	private Map<String, Integer> timeTheLookups(int edits) throws Exception {
		Map<String, Integer> queries = new LinkedHashMap<>();
		HttpDecompositionPipeline pipeline = pipeline();
		String similarity = pipeline.createSimilarity(system(pipeline), SimilarityCase.accesses());
		String root = pipeline.createClusterRepresentation(similarity);
		String current = buildChain(root, edits);
		String chain = String.valueOf(edits);

		time(queries, "open a view, from the root", chain, () -> editingChainService.currentPosition(root));
		time(queries, "open a view, from the current position", chain, () -> editingChainService.currentPosition(current));
		time(queries, "can undo/redo", chain, () -> editingChainService.canUndoRedo(current));
		time(queries, "undo", chain, NOTHING, () -> editingChainService.undo(current), () -> editingChainService.redo(current));
		time(queries, "redo", chain, () -> editingChainService.undo(current), () -> editingChainService.redo(current), NOTHING);
		String[] names = { "Cluster0", "Renamed" };
		AtomicInteger edit = new AtomicInteger();
		time(queries, AN_EDIT, chain, () -> {
			int i = edit.getAndIncrement();
			return editingChainService.applyManualOperation(root, rename(names[i % 2], names[(i + 1) % 2]));
		});
		return queries;
	}

	/**
	 * Saves {@code edits} copies of the root, each with a copy of its metrics record and a rename of the one before that keeps the root's id, and
	 * returns the last one's id.
	 */
	private String buildChain(String rootId, int edits) throws Exception {
		ClusterRepresentation position = clusterRepresentationRepository.getById(rootId);
		MetricsRecord rootMetrics = metricsRecordService.recordOf(rootId);
		for (int i = 0; i < edits; i++) {
			ClusterRepresentation next = position.copy(functionalityService);
			clusterRepresentationRepository.save(next);
			metricsRecordService.save(rootMetrics.copyFor(next));
			ManualOperation operation = rename("Cluster0", "Cluster0");
			operation.setInput(position);
			operation.setOutput(next);
			operation.setChainRootId(rootId);
			operationRepository.save(operation);
			position = next;
		}
		return position.getId();
	}

	private void time(Map<String, Integer> queries, String lookup, String chain, Callable<?> call) throws Exception {
		time(queries, lookup, chain, NOTHING, call, NOTHING);
	}

	/**
	 * Runs {@code call} once to warm up, then {@link #RUNS} times, each between {@code before} and {@code after}, which are not timed, and records
	 * the median and the last run's Mongo commands, and puts that run's queries, {@code getMore} aside, in {@code queries} under {@code lookup}.
	 */
	private void time(Map<String, Integer> queries, String lookup, String chain, Callable<?> before, Callable<?> call, Callable<?> after) throws Exception {
		long[] millis = new long[RUNS];
		int issued = 0;
		int getMores = 0;
		for (int run = -1; run < RUNS; run++) {
			before.call();
			QUERIES.set(0);
			GET_MORES.set(0);
			long start = System.nanoTime();
			call.call();
			long elapsed = (System.nanoTime() - start) / 1_000_000;
			issued = QUERIES.get();
			getMores = GET_MORES.get();
			after.call();
			if (run >= 0)
				millis[run] = elapsed;
		}
		Arrays.sort(millis);
		ROWS.add("| " + lookup + " | " + chain + " | " + millis[RUNS / 2] + " | " + (issued + getMores) + " | " + getMores + " |");
		queries.put(lookup, issued);
	}

	private HttpDecompositionPipeline pipeline() {
		Stack.assumeDecompositionStack();
		return new HttpDecompositionPipeline(rest, port, CASE);
	}

	private String system(HttpDecompositionPipeline pipeline) {
		List<String> missing = RepresentationFiles.missing(CASE, SimilarityCase.accesses().fixtureSuffixes());
		assumeTrue(missing.isEmpty(), "No fixture for " + CASE + ": missing " + String.join(", ", missing));

		String softwareSystem = pipeline.createSoftwareSystem(CASE + "-chain-timing-" + System.nanoTime());
		cleanups.add(() -> pipeline.deleteSoftwareSystem(softwareSystem));
		pipeline.addRepresentations(softwareSystem, SimilarityCase.accesses());
		return softwareSystem;
	}
}
