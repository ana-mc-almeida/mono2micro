# Backend tests

Two suites live here, split by a **JUnit tag rather than by location**: the stack
tests are annotated `@Tag("integration")` and surefire excludes that tag by default.
So a bare `mvn test` runs the offline unit tests and *nothing else* — it needs no
Mongo, no scripts service and no Docker, and finishes in seconds. The stack tests
only run when you clear the exclusion. They **skip**, naming the service, when the
stack is unreachable, and **fail** instead when `REQUIRE_STACK=true` is set, as CI's
e2e job does. So locally, read the skip count before trusting a green run.

| Where | Kind | What |
|---|---|---|
| `java/.../servicesRefactoring/manualEditing/` | offline | the five edit operations and the editing chain they run through — has its own `README.md` |
| `java/.../servicesRefactoring/editingChain/` | offline | `EditingChainServiceTest`, the chain's service over mocks, `ChainEditsTest`, the chain's walk over its edits in memory (D-053), and `ChainLinkSettersTest`, which checks that only the chain calls the setters that link an operation (D-040) |
| `java/.../servicesRefactoring/algorithms/` | offline | `AlgorithmOperationFamilyTest`, the algorithm family's boot check, and in `scipy/` the SciPy Similarities: `StructureSimilarityReuseTest` and `VectorizationSimilarityReuseTest`, which requests reuse an existing Similarity, `IDToEntityNameTest`, the ID-to-entity map a recommendation's candidates share, and `SciPyOperationTest`, the cut the Python service is asked for; in `dataTypes/dendrogram/`, `DendrogramTest`, the dendrogram it is asked for |
| `java/.../scripts/` | offline | `ScriptsServiceTest`, a request to the Python service, against a local HTTP server |
| `java/.../fixtures/` | helpers | `SoftwareSystemFixtures`, and `InMemoryGridFsService`, a `GridFsService` to pass to the code that reads and writes files |
| `java/.../representation/monolithRepresentation/` | offline | `MonolithRepresentationServiceTest`, the monolith representation's service over mocks: its reads, its one delete, and its refusals (D-048), and `MonolithRepresentationDtoTest`, the JSON a monolith representation is sent as, whatever its kind: exactly `id`, `name`, `type` and `softwareSystemId` (ticket 38) |
| `java/.../softwareSystem/` | offline | `SoftwareSystemAvailabilityTest`, the Similarity kinds a software system's uploads make available, over the fixtures (the worked example to copy), and `SoftwareSystemServiceTest`, a software system's delete over mocks: its Similarities, and with them its cluster representations, then its monolith representations (D-048) |
| `java/.../decomposition/` | stack | `DecompositionE2ETest`, the real pipeline per case × Similarity kind, `PipelineCharacterizationE2ETest`, editing through export, `EditingChainE2ETest`, what the editing chain adds against Mongo, `EditingChainLookupTimingE2ETest`, the chain's lookups timed, run only when asked (below), `ExternalImportE2ETest`, the import entry's refusals, `MonolithRepresentationE2ETest`, the monolith representation's endpoints, `MetricsRecordE2ETest`, when the metrics records are computed and deleted, `RecommendationE2ETest`, how a chosen candidate is saved, and that a recommendation saves none of its candidates' functionalities, `SimilarityE2ETest`, the Similarity kinds a software system offers, and the requests it refuses or reuses, `AlgorithmOperationE2ETest`, an algorithm run saved as an operation and its output, and `ProfileE2ETest`, profiles as immutable records (D-017) |
| `java/.../representation/clusterRepresentation/` | stack | `ClusterRepresentationSaveCheckE2ETest`, the refusal of a cluster representation measured with another software system's Similarity, on a save through Spring Data (D-015) |
| `resources/characterization/` | expected values | JSON recorded from today's tool — see `decomposition/Golden` |
| `java/.../Mono2microApplicationTests` | stack | context-load smoke test |
| `resources/representations/` | fixtures | committed collector output — has its own `README.md` |

## Running them

`make` targets live in `backend/Makefile` and only wrap the longer `mvn` lines;
`mvn test` is deliberately not wrapped, since it is already the short one.

```bash
mvn test                              # offline unit tests only, ~5s

docker compose up -d mongo scripts    # the stack tests need these
make test-all                         # both suites
```

A case whose fixture files are absent **skips**, and the skipped combinations are
printed after the run — read that list before trusting a pass, because a run where
everything skipped is green but vacuous.

## make commands

All five live in `backend/Makefile` and run from `backend/`. The two that run tests
need the stack up; the two summaries just read the last run's reports.

| Target | Does |
|---|---|
| `make test-all` | both suites, no coverage gate |
| `make coverage` | both suites **plus** the coverage gate — what CI runs; fails until coverage rises |
| `make test-summary` | per-case pass/skip/fail with reasons |
| `make coverage-summary` | coverage percentages and the worst packages |
| `make coverage-report` | `coverage`, then both summaries — printed even when the gate fails |

The Mongo and scripts addresses default to the local stack and are overridable:
`make test-all MONGO_DB=mongodb://otherhost:27017`.

See `AGENT.md`'s Testing section for the tag mechanics and the coverage gate.

## Timing the editing chain

`EditingChainLookupTimingE2ETest` builds chains of 50 and 200 edits and times each
lookup: opening a view, undo, redo, the can-undo/redo check, an edit, and the cards
of 10 chains of 50. It prints a table of median times and Mongo commands, and fails
only if a lookup other than an edit issues more queries on the longer chain (ticket 34,
D-053). Ticket 43 is why an edit is left out of that check.

It never runs in `mvn test`, `make test-all`, `make coverage` or CI. Those clear the
excluded tags, so it is gated on a system property instead. With the stack up:

```bash
MONGO_DB=mongodb://localhost:27017 MONGO_DB_NAME=mono2micro SCRIPTS_ADDRESS=http://localhost:5002 \
  mvn -Dexcluded.groups= -Dtest=EditingChainLookupTimingE2ETest -Deditingchain.timing=true test
```

It takes about a minute and a half. It writes to the database the stack uses, and
deletes the software systems it created when it ends.
