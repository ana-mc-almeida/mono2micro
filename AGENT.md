# AGENT.md

Guidance for coding agents working in this repository. `CLAUDE.md` is a local, gitignored copy of this file.

## What this repository is

A fork of [socialsoftware/mono2micro](https://github.com/socialsoftware/mono2micro),
and **the implementation target of Ana Almeida's MSc thesis**.

Mono2Micro migrates Spring-Boot monoliths (FenixFramework and Spring Data ORMs) to
microservices by identifying candidate services that **minimize the number of system
transactions per business transaction** — minimizing the relaxed consistency that
splitting a monolith introduces.

> **Thesis context lives in `../implementation/`**, not here: the feature model this
> tool is being refactored to instantiate, the gap analysis, and the decision log.
> Read `../implementation/docs/gap-analysis.md` before changing an extension point —
> it records which axes are deliberately single-valued today and why that matters.

**Issues and specs also live in `../implementation/`, not here.** This repo is public
and holds code only; the thesis tracker is private. One feature per directory at
`../implementation/.scratch/<feature-slug>/`, with the spec at `spec.md` and one file
per ticket under `issues/`. Conventions: `../implementation/docs/agents/issue-tracker.md`.

When implementing a ticket, read it from that path and write code here. Record the
resulting decision in `../implementation/docs/decisions.md`.

## Architecture — six services

Defined in `docker-compose.yml`:

<!-- prettier-ignore-start -->
| Service | Port | Stack | Role |
| ------- | ---- | ----- | ---- |
| `mongo` | 27017 | MongoDB | All persisted state; GridFS for large artifacts |
| `mongo-express` | 8081 | — | Database admin UI |
| `backend` | 8080 | Spring Boot 2.1.2, Java 8 | Orchestration, metrics, operations. Context path `/mono2micro`. **Does not cluster.** |
| `scripts` | 5002 | FastAPI / Python | The actual clustering (SciPy) + code2vec |
| `functionality_refactor` | 5001 | Go 1.14 | Heuristic functionality refactoring |
| `frontend` | 3000 | React 17 + TypeScript | UI |
<!-- prettier-ignore-end -->

The **8 collectors are not services** — run-once programs that emit JSON, uploaded
through the frontend.

Note that **clustering already crosses a process boundary**: the backend calls the
Python service over HTTP via `WebClient`. Any mental model of "one backend process"
is wrong.

## Running

```bash
docker-compose build && docker-compose up
docker-compose up --no-deps -d --build backend      # rebuild backend only
docker-compose build --no-cache && docker-compose up --build    # clean rebuild
```

UI at http://localhost:3000, mongo-express at http://localhost:8081.

### Per component

```bash
# Backend (Spring Boot)
cd backend && mvn clean install -DskipTests
java -Djava.security.egd=file:/dev/./urandom -jar ./target/mono2micro-0.0.1-SNAPSHOT.jar

# Scripts (FastAPI)
cd scripts && pip install -r requirements.txt && python main.py     # 0.0.0.0:5002

# Frontend (React)
cd frontend && npm install --legacy-peer-deps && npm start          # :3000

# functionality_refactor (Go)
cd tools/functionality_refactor/src
make test           # unit + integration
make unit-test      # -tags=unit
make lint           # go fmt, go vet, golangci-lint
make build
```

### Setup gotchas

1. **`specific.properties` must exist** in `backend/src/main/resources/`, created from
   `specific.properties.example`. It is gitignored. Its baked-in default points at an
   authenticated Mongo URI, which is **stale** — the last upstream commit moved
   docker-compose to `--noauth`. It works because `MONGO_DB` overrides it, so running
   the backend outside Docker requires exporting `MONGO_DB`.
2. **`codebases/` must be empty before packaging.** Spring Boot cannot build a jar with
   more than 65535 files ([spring-boot#2895](https://github.com/spring-projects/spring-boot/issues/2895)).
   `codebases/` is a runtime volume mounted into three containers.
3. **code2vec model** must be downloaded into `scripts/models/` for code-embedding
   features (see `README.md`).
4. Env vars override the properties file: `SCRIPTS_ADDRESS`, `MONGO_DB`,
   `MONGO_DB_NAME`.
5. Python pins (`tensorflow`, `numpy`, `scipy`) are tight and fragile — changing them
   tends to break code2vec.

## Testing

- **Backend:** `mvn test`; single test `mvn test -Dtest=ClassName#method`.
  Packaging still uses `-DskipTests` (see `codebases/` below). Tests are JUnit 5
  (`junit-jupiter`), with AssertJ and Mockito from `spring-boot-starter-test`.
  Run `backend/test-summary.py` after `mvn test` for a per-case pass/skip/fail list with
  reasons; surefire's console output names a parameterized case only by index.
  Two kinds of suite, split by a **JUnit tag**, not by location:
  - **Offline unit tests** — every test without the tag: no Spring context, no Mongo, no
    Docker, so a bare **`mvn test` runs all of them and nothing else** (~5s). The
    operations' tests are under `<pkg>/refactoring/servicesRefactoring/`: `manualEditing/`
    (the five cluster representation edit operations, and the editing chain's undo, redo,
    snapshot and delete), `editingChain/` (`EditingChainService` over mocks,
    `ChainEditsTest`, the chain's walk in memory, and `ChainLinkSettersTest`, D-040) and
    `algorithms/` (the algorithm family's boot check; in `scipy/`, when a request reuses a
    SciPy Similarity, the ID-to-entity map candidates share, and `SciPyOperationTest`, the
    cut the Python service is asked for; and in `dataTypes/dendrogram/`, `DendrogramTest`,
    the dendrogram it is asked for).
    `<pkg>/representation/monolithRepresentation/` (`MonolithRepresentationServiceTest`) and
    `<pkg>/softwareSystem/` (`SoftwareSystemServiceTest`) pin the monolith representation's
    service and a software system's delete over mocks (D-048); `softwareSystem/` also holds
    `SoftwareSystemAvailabilityTest`, the fixtures' worked example, and
    `AvailabilityContextsTest`, the bean a software system's context is built by (D-052).
    `<pkg>/representation/monolithRepresentation/` also holds `MonolithRepresentationDtoTest`,
    which pins the JSON a monolith representation is sent as, whatever its kind (ticket 38).
    `manualEditing/` stays offline because its cluster representations are built by hand and
    its tests pass in the services an edit uses: the handler tests a mock, which nothing calls,
    and `ManualOperationCharacterizationTest`, which attaches the real `AccessesInformation`,
    an in-memory `FunctionalityService`; its `ManualEditing`
    runs `EditingChainService` over in-memory repositories. See that package's `README.md`,
    plus `ClusterRepresentationFixture`, and **Gap 7** in
    `../implementation/docs/gap-analysis.md` for the findings they pin.
  - **Stack tests** — `Mono2microApplicationTests` (context-load smoke test),
    `DecompositionE2ETest`, which drives the real pipeline for every case x Similarity kind
    combination and pins the clusters each produces, `PipelineCharacterizationE2ETest`,
    which pins manual editing, undo/redo, metrics, edge weights, MoJo/Purity, expert import
    and the Context Mapper export over REST, `EditingChainE2ETest`, which pins what the editing
    chain adds over REST against Mongo: the card keeps the root's id as `chainId`, a snapshot
    is a chain of its own, the graph layout is kept per representation, and only a root can be
    deleted, with its whole chain, `EditingChainLookupTimingE2ETest`, which times the chain's
    lookups and runs only when asked (`backend/src/test/README.md`), `ExternalImportE2ETest`, which pins the import entry's
    refusals over REST: a re-sent kind, and an expert clustering measured with another
    software system's Similarity, `MonolithRepresentationE2ETest`, which pins the
    monolith representation's endpoints over REST: the ID-to-entity route, and the 400s for a
    cluster representation (D-048), `MetricsRecordE2ETest`, which pins when the metrics
    records are computed and deleted over REST against Mongo (D-041),
    `RecommendationE2ETest`, which pins how a chosen candidate is saved, and that a
    recommendation saves none of its candidates' functionalities, `SimilarityE2ETest`, which
    pins the Similarity kinds a software system offers, the requests it refuses, and when two
    requests share a Similarity, `AlgorithmOperationE2ETest`, which pins that a run is saved as
    an operation and its output, and deleted with either its Similarity or its output,
    `ProfileE2ETest`, which pins profiles over REST: a move offers a new version, and the units
    no profile selects are listed as Unassigned (D-017), and
    `ClusterRepresentationSaveCheckE2ETest`, which pins that Spring Data's save refuses a
    cluster representation measured with another software system's Similarity (D-015). **Needs the stack up** —
    `docker compose up -d mongo scripts`, plus `functionality_refactor` for the export —
    and **skips**, naming the service, when one is unreachable (`decomposition/Stack`).
    The skip is per test, so surefire counts it. With `REQUIRE_STACK=true` it **fails**
    instead; CI's e2e job sets it, so a green CI run means the stack tests ran. Locally,
    read the skip count before trusting a green run. All are tagged `@Tag("integration")` and excluded by default
    via surefire's `<excludedGroups>${excluded.groups}</excludedGroups>` in
    `backend/pom.xml`.

    The expected values are JSON recorded from today's tool under
    `src/test/resources/characterization/` (`decomposition/Golden`). On a mismatch, or
    with nothing recorded, the actual JSON is written to `target/characterization-actual/`
    under the same name; recording a value is reading that file and copying it over. A
    restructure ticket that ports an endpoint changes `HttpDecompositionPipeline`'s paths
    and payloads, **never** these files or the tests' assertions.

    Run **everything** (needs the stack) with an empty override:

    ```bash
    mvn test -Dexcluded.groups=
    ```

    Not `-Dgroups=integration` — that runs _only_ the tagged tests and drops the unit
    suite from the reports `test-summary.py` aggregates.

- **`backend/Makefile`** wraps the long stack commands; `mvn test` is deliberately
  _not_ wrapped, since it already does the right thing offline in ~5s.

<!-- prettier-ignore-start -->
| Target | Runs |
| ----------------------- | ---------------------------------------------------------- |
| `make coverage` | full suite, then the gate — the CI `e2e` + `coverage` jobs |
| `make coverage-gate` | the gate alone, on the last run's `jacoco.exec`; no tests |
| `make test-all` | full suite, no gate |
| `make test-summary` | per-case pass/skip/fail |
| `make coverage-summary` | percentages + worst packages |
| `make coverage-report` | `coverage`, then both summaries even if the gate fires |
<!-- prettier-ignore-end -->

  The env vars default to the values the e2e job sets and are overridable:
  `make coverage MONGO_DB=mongodb://otherhost:27017`.

- **Fixtures** are committed under `backend/src/test/resources/representations/`, one
  folder per case. No case holds every fixture, so combinations whose files are absent
  **skip** and are listed after the run; a fixture that is present but broken fails.
  Read that folder's `README.md` before adding a case — `_author.json` carries commit
  authors' email addresses.
- **Coverage** is measured by JaCoCo (bound to the `test` phase) and **gated** by
  `jacoco:check` in the `coverage` profile. Limits are line 50%, instruction 50%,
  branch 40%, over the whole bundle. The full suite **passes all three** as of
  2026-09-21 (line 51.4 / instruction 51.0 / branch 47.1); it sat at 44.2 / 43.5 / 38.6
  before `PurityTest` and `MoJoCalculatorTest` landed. Keep it that way: if a change
  drops a counter below its limit, the fix is to raise coverage, not to lower the
  limits. The gate lives in a profile because a plain
  `mvn test` runs only the offline unit tests and reaches ~5%; measuring that against a
  whole-suite target would fail every push. `backend/coverage-summary.py` prints the
  percentages and the worst packages as Markdown; it reports only and never gates.

  **Run the suite and the gate as two commands**, so a coverage shortfall cannot be
  mistaken for a test failure — this is the split CI uses too (`make coverage` does
  both):

  ```bash
  mvn -Dexcluded.groups= clean test      # tests only; still writes jacoco.exec + reports
  mvn -Pcoverage jacoco:check@jacoco-check   # the gate, replayed on that exec file
  ```

  Two traps in that second command:
  - **`@jacoco-check` is required.** A bare `mvn jacoco:check` creates a `default-cli`
    execution that does not inherit `<rules>` from the named execution, and dies with
    `The parameters 'rules' for goal jacoco:check are missing or invalid`.
  - **`target/classes/` must exist.** `jacoco:check` replays the exec file against the
    compiled bytecode; without it JaCoCo logs `Skipping JaCoCo execution due to missing
    classes directory` and **exits 0** — a green gate that checked nothing. This is why
    CI's `coverage` job uploads `target/classes/` alongside `jacoco.exec`.

  JaCoCo's `prepare-agent` sets `<append>false</append>`, so each run's report covers
  only what that run executed. Without it JaCoCo appends to `target/jacoco.exec` and a
  run without `clean` silently mixes in the previous run's data — which is how a
  unit-only run can report the full suite's numbers.

  **The vendored MoJo code was the single biggest drag on the gate, and is now tested
  rather than excluded.** `qualityAssessment.metrics.severalDecompositions.mojo.src.main.java` (ex-`utils.mojoCalculator`) is 660 lines of copied-in
  2004 third-party code under a nested `src/main/java` path, and was at 0%.

  An earlier note here recommended a JaCoCo `<excludes>` for it. **That cannot work**:
  exclusion removes uncovered lines from the denominator but adds no covered ones, so it
  reaches branch 44.9% (passing) but only 49.5 instruction and **49.2 line** — both still
  short, with nothing left to exclude. `MoJoCalculatorTest` instead took the package to
  ~66% and cleared all three limits at once. There are no `<excludes>` in `pom.xml`, and
  adding one is not the route back to a green gate. See **D-008** in
  `../implementation/docs/decisions.md`.

  Two things to know before touching that package's tests: `Cluster` and `BipartiteGraph`
  are **package-private**, so tests must sit in
  `pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.severalDecompositions.mojo.src.main.java`; and
  `MoJo.showerrormsg()` ends in **`System.exit(0)`**, so a malformed
  argument array would kill the surefire fork. Only well-formed argv is exercised.

- **Go tool:** unit and integration tests are separated by **build tags**
  (`-tags=unit`, `-tags=integration`), not by file location. There are currently no
  `_test.go` files, so `make test` passes vacuously.
- **Frontend:** `CI=true npm test` (react-scripts, jsdom), on the Node version in
  `frontend/.nvmrc` (`nvm use`); newer Node fails the graph-positions toast test in
  `AccessesViews.test.js`. Each screen has a test file beside it that renders it by URL
  (`renderAt`), answers its requests from `fakeBackend` and pins both what it shows and
  what it sends. The graph views draw through `fakeVisNetwork`, since jsdom has no
  canvas. The helpers are in `frontend/src/testing/`. Known upstream bugs are pinned as
  they behave today and tagged `U<n>`, matching ticket 28's table in
  `../implementation/.scratch/phase-1-restructure/issues/`. Under D-031, a change to a
  screen or to a request it sends updates that screen's test in the same diff.

## Formatting (backend)

Java is formatted by **Spotless** with `backend/eclipse-formatter.xml` (tabs, 160
columns). CI fails on any violation, so run the fix before committing:

```bash
cd backend
make format-apply    # mvn spotless:apply — idempotent
make format-check    # mvn spotless:check — the CI gate
make lint-imports    # Checkstyle import report; never fails, read the output
```

`lint-imports` uses `checkstyle:checkstyle`, **not** `checkstyle:check`: every rule in
`checkstyle-imports.xml` is a `warning`, and `check` counts only errors, so it reports
"0 violations" while the report lists them all. The static wildcard imports in the
`*Factory` classes are intentional and are not reported.

## CI

`.github/workflows/ci.yml`. Jobs:

- **`format`** — runs `mvn -B spotless:check` in `backend/` and **gates every test
  job**: `fast` and `e2e` both declare `needs: format`, so unformatted Java never
  reaches a test run. Also prints the Checkstyle import report, advisory only.
- **`fast`** — every push and PR, no Docker. (A push to a branch that already has an
  open PR skips it, since the `pull_request` run covers the same commit; a small `dedup`
  job decides.) Backend `mvn -DskipTests clean install`,
  frontend install/test/build, Go `go build`. The frontend test gates the job on pull
  requests only (a ticket updates its screen tests before its PR, D-031; a push still
  installs and builds the frontend); it runs on the Node version in `frontend/.nvmrc` (16, as `frontend/Dockerfile`), and locally
  `nvm use` in `frontend/` picks the same one. `go vet` runs **advisory** (`|| true`)
  because it already fails on pre-existing problems unrelated to any change; fix those,
  then drop the `|| true`.
- **`e2e`** — PRs, nightly (03:00 UTC), and `workflow_dispatch`; not on plain pushes,
  because it builds the ~8GB scripts image. Brings up mongo + scripts via
  `docker compose`, runs `mvn -Dexcluded.groups= test` (the whole suite, **no**
  `-Pcoverage`), then `test-summary.py` and `coverage-summary.py`, and uploads the
  surefire and JaCoCo reports as artifacts. `coverage-summary.py` writes its table to
  `$GITHUB_STEP_SUMMARY`, so the percentages are on the run page rather than only inside
  the artifact. This job is green when the tests pass.
- **`coverage`** — `needs: e2e`, and skipped unless it succeeded. Downloads the
  `jacoco.exec` + `target/classes/` the e2e job uploaded and runs
  `mvn -Pcoverage jacoco:check@jacoco-check` against them. Runs **no** tests and needs
  no Docker, so it finishes in seconds. **This job is red until coverage reaches the
  limits above** — deliberately, and it is the only one that goes red for that reason.
  The split exists because the gate used to run inside the e2e job's `mvn` invocation,
  which made a coverage shortfall read as "end-to-end decomposition failed" when every
  decomposition test had passed.

Two things CI must do that a local checkout does not need:

1. `cp specific.properties.example specific.properties` — it is gitignored, and
   `Mono2microApplication` reads it when the Spring context starts, so without it no context loads.
2. `mkdir -p scripts/models/java-large-release` — `code2vec/controller.py` runs
   `Config(verify=True)` at import, which raises `"Model load dir ... does not exist"` and
   crash-loops the scripts container. The directory only has to exist: the model is lazily
   loaded and the backend reads precomputed `codeVector` arrays from the fixture JSON
   instead of calling `/code2vec/predict`.

### Software system fixtures

Availability tests need a software system whose uploaded representations are known.
`codebases/` is gitignored and empty in a fresh clone, so tests carry their own data:
`<pkg>/fixtures/SoftwareSystemFixtures` (test sources) builds software systems in memory —
one per representation group, plus `empty()`. A `SoftwareSystem` keeps no list of its
representations (D-016), so each `Fixture` pairs a software system with the representations
it collected, and a fixture's id is its name.

```java
Fixture offered  = SoftwareSystemFixtures.repositoryBased();  // has authorship + commit data
Fixture withheld = SoftwareSystemFixtures.accessesBased();    // deliberately does not
```

Availability is derived from which representations a software system holds, by class and
never by content, so a fixture is plain objects:
nothing is persisted and no database is contacted. Tests using them run in milliseconds,
offline, with the same result on any machine. For a service that looks representations up,
stub the repository with `SoftwareSystemFixtures.stubbed(repository, fixtures...)` rather than
starting Spring — `SoftwareSystemAvailabilityTest` is the worked example to copy.

Two rules, from the Phase 1 spec's testing decisions:

- **Assert the derived answer, not the derivation.** Never assert that a particular map was
  read or a method called in an order — those internals are what the refactor is free to
  change.
- **Prefer a difference over an absolute set** where the claim is that two software systems
  get different answers, so the test keeps meaning as features are added.

Add a fixture when a new representation group appears;
`everyRepresentationGroupIsCoveredByAFixture` fails until you do.

**Limit.** Fixtures call constructors directly and skip `init()`, so the collections that
`AccessesRepresentation` and `StructureRepresentation` parse from their file (functionality
names, entity names) are empty. Availability never reads them. A test that needs a software
system with _real_ functionalities or entities should load committed collector output
instead — sample files live in `../codebases-structure/` (SpringPetclinic is 24K).

## Backend layout

Package root: `backend/src/main/java/pt/ist/socialsoftware/mono2micro/` — referred to
below as `<pkg>/`. Organized **by domain concept**. A package holds its classes side by
side, with no Spring layer folders (`controller/`, `service/`, `domain/`, `dto/`,
`repository/`…): a subpackage is a part of the concept, never a layer (D-043). Each
concept still follows the same Spring flow, told apart by class suffix:

```
HTTP → *Controller → *Service → *Repository → MongoDB
                         ↓
               the real objects      *Dto  (API-shaped)
```

Conventions: `*Controller` routes with no logic · `*Service` does the work ·
`*Repository` is usually a bodyless Spring interface · `*Factory` picks an
implementation by type string, or by class · persisted objects and their `*Dto` API
shapes sit side by side.

Large artifacts (similarity matrices, dendrogram PNGs, recommendation results) go to
**GridFS** via `<pkg>/fileManager/GridFsService.java`. The Python
service is called through `<pkg>/scripts/ScriptsService.java`, which holds its address; the path is the caller's. Domain
objects are not Spring beans: the service that calls one passes it the beans it uses as
parameters, as in `clusterRepresentation.setup(gridFsService, functionalityRepository)`, so a
signature shows what a method reads and writes, and a test can pass its own (`<pkg>/fixtures/InMemoryGridFsService`).
The parameters go in one order: what the method works on, its settings, then the beans, `gridFsService` first among them.

### Domain model

Every entity has a generated id (an ObjectId hex string, set at construction); `name` is a
display field. GridFS files and REST routes are keyed by id. References go from child to
parent only, and a parent finds its children by repository query (`findBySoftwareSystemId`,
`findByRepresentations_Id`, `findBySimilarityId`) — no class keeps a list of its children (D-016),
except the information blocks' functionality map (D-024).

```
SoftwareSystem
├── Representation*        (imported collector files; at most one per kind)
│   └── Profile*           (a named selection of its units; immutable — D-017)
├── Similarity*            (of one kind)  ──►  Representation+ (those its kind reads),
│   │                                         Dendrogram (built by SciPy), Profile? (null: every unit)
│   └── ClusterRepresentation*  (a Representation too, of the Similarity's software system — D-010, D-015)
│       ├── Operation?            (the one that produced it, holding it as output; none if collected — D-016)
│       ├── Cluster / PartitionCluster ──► Element (DomainEntity)
│       ├── RepresentationInformation*
│       ├── manual edits          (the editing chain: each ManualOperation holds input + output and its chain's
│       │                          root id, and undo sets `undone` — tickets 11–12, 34)
│       ├── graphLayout?          (the graph view's saved positions; view state, saved in place outside the chain)
│       └── MetricsRecord         (one: its metrics, each cluster's and each functionality's — D-041)
└── Recommendation*        (of one kind)  ──►  Representation+, Profile? (null: every unit)
```

The tree reads parent → child, but each arrow is stored the other way, as a `@DBRef` on the
child. A Similarity stores no software system: its software system is its representations'
(D-016), so the system's Similarities are those that read its representations. References to
concrete types (`SoftwareSystem`, `Profile`) are lazy; references to abstract types
(`ClusterRepresentation.similarity`, `Operation.output`, `AlgorithmOperation.similarity`, `ManualOperation.input`, `Similarity.representations`,
`Profile.representation`) stay
eager, because a lazy proxy subclasses the declared type and cannot be downcast (D-024).
A service that needs a software system's representation of some kind calls
`RepresentationRepository.findBySoftwareSystemIdAndType`. Domain code takes it from the
Similarity or the recommendation it works for, which holds the ones its kind requires:
`similarity.getRepresentation(AccessesRepresentation.class)`. It throws when the kind does not
declare that requirement, so a kind must require every representation its criteria, its
computation and its information blocks read.

<!-- prettier-ignore-start -->
| Concept | Location | Notes |
| ------- | -------- | ----- |
| **SoftwareSystem** | `<pkg>/softwareSystem/` | Top-level container `{id, name}`; REST under `/softwareSystems`. Not `System`, because of `java.lang.System` |
| **Representation** | `<pkg>/representation/` | Abstract. Its abstract subclass `MonolithRepresentation` (D-042), in `monolithRepresentation/` with its DTO, service and controller, the model's Monolith Type, is the parent of every kind that represents the monolith: 7 kinds, 5 in `analytical/` and the 2 id maps in `entityDictionary/`, each named by its `@JsonTypeName`, that share one `init()`. `ClusterRepresentation` is the Microservices Type. `MonolithRepresentationService` and `MonolithRepresentationController` read and delete them, refusing a cluster representation (400), and serve the ID-to-entity map at `GET /softwareSystems/{id}/getIdToEntity` (D-048); they come in through the import entry |
| **External import** | `<pkg>/representationCollection/external/` | The model's _External_ (D-006, D-018): one entry, `POST /softwareSystems/{id}/import`, multipart with index-aligned `kinds` and `files`, and `similarityId` and `name` for an expert clustering; 201 on success, 401 on a taken expert name, else 400. `ExternalImportService` sends each request to the `ExternalImporter` that reads its kinds; importers are Spring components, so a new one is its class, and two that read one kind stop the boot. `RepresentationFileImporter` reads every `MonolithRepresentation` kind the scan finds, refuses one the software system holds, and calls each kind's `init()`. `ClusterRepresentationImporter` reads `Expert Clustering` and requires a Similarity of the software system in the path (D-015). The upload screen's four groups (`Accesses Based`, `Repository Based`, `Code Embeddings Based`, `Structure Based`) are `UploadGroups`, used for grouping uploads only (D-019), with names of their own (D-042) |
| **Similarity** | `<pkg>/refactoring/domainKnowledge/similarity/` | Abstract, with its setting values in one map keyed by `SimilaritySetting` (`settings` in the JSON) and `getDistancesBetweenElements()`, which the edge weights read, so no reader casts to what computed it (D-054). `SimilarityScipy`, its 6 leaves and their DTOs are what SciPy computes, in `<pkg>/refactoring/servicesRefactoring/algorithms/scipy/`, with `Dendrogram` in `algorithms/dataTypes/dendrogram/`; nothing in `domainKnowledge/` imports `algorithms/`. Each leaf builds its own DTO (`toDto()`), and each request DTO, a JSON subtype found by the scan, builds its Similarity (`newSimilarity(representations)`), so no factory lists the types (D-030). Holds `kindName` and the `representations` its kind reads, and is unique on them, its profile, settings and criteria (D-010, D-016). Made on the software system: `GET /softwareSystems/{id}/similarities/available` is the kinds' derivation record, `POST …/similarities/create` refuses a kind the system does not offer with 422 |
| **Similarity kind** | `<pkg>/refactoring/domainKnowledge/similarity/kind/` | 8 kinds in `kinds/`, each a `VariableFeature` of `SimilarityKindFamily` named by its `@JsonTypeName`. A kind declares what it requires, the name of the type that computes it (`similarityType()`, a string the kind owns and the `SimilarityScipy` class takes from it), its `informationBlocks()`, its `defaultCriteria()` (whose types a request must send), its `settings()` (what its form shows besides the linkage type, the profile and the criteria; a request with any other is refused, and one left out takes its default), and where they apply `scopedRepresentationType()` (the representation a profile of it selects) and `requiresClusterTypeConversion()`. `SimilarityKind.getByName` finds one |
| **Profile** | `<pkg>/refactoring/domainKnowledge/expertKnowledge/profile/` | _Expert knowledge_ (D-017): `{id, name, units, representation, retired}`, a named selection of a representation's units that scopes a Similarity or recommendation. **Immutable**: a move saves new versions of the profiles it changes; discarding one (by a move or a delete) retires it while a Similarity or recommendation uses it, and deletes it otherwise. Unassigned is computed, never stored. `Similarity.profile` and `Recommendation.profile` are nullable, and null means every unit; consumers go through `Profile.unitsOf`. A representation lists its units with `Representation.readUnits` (null: no profile can scope it). Endpoints in `ProfileController`. `Profile` is the one feature of `ExpertKnowledgeFamily` (member type `ExpertKnowledge`): it requires any kind that declares a `scopedRepresentationType()`, so the selector (`GET /softwareSystems/{id}/profiles/available?kindName=`, then `GET …/profiles?kindName=` for the list) and the Profiles button (`GET …/profiles/representationTypes`) follow the kinds, and a profile on a kind that takes none is a 422. The repositories query `existsByProfile_Id`: the underscore walks the reference, since a plain `ProfileId` clashes with the `getProfileId()` getter. `ExpertKnowledge` and its family sit in `expertKnowledge/`, beside one subpackage per feature |
| **Aggregation criterion** | `<pkg>/refactoring/domainKnowledge/aggregationCriteria/` | `AggregationCriterion`, abstract, 5 subclasses, each holding its weights (D-054). Each fills a slice of a 3-D matrix, flattened as `metric += matrix[i][j][k] * weights[k] / 100` |
| **Operation** | `<pkg>/refactoring/servicesRefactoring/` | `Operation` `{id, output}` reads one input and produces one new `ClusterRepresentation` (D-010, D-016); a representation is _collected_ when no operation has it as output (`EditingChainService.isCollected`). `AlgorithmOperation` adds its input `similarity` and runs as `apply(similarity, gridFsService, scriptsService)`; it is a `VariableFeature` of `AlgorithmOperationFamily`, and its `@JsonTypeName` is the request type, so `POST /similarities/{id}/operations` runs any of them (422 when not offered) and `GET …/operations/available` is their derivation record. `algorithms/scipy/SciPyOperation` (cut type and value) is the only one. `EditingChainService.run` sets the output up, saves it and links it on the operation. `ManualOperation` adds its input `ClusterRepresentation` and `undone`, and runs as `apply(input, gridFsService, functionalityService)`, which edits a copy through its handler and leaves the input unchanged; it is a `VariableFeature` of `ManualOperationFamily` that requires its input's kind, and `GET /representations/{id}/operations/available` is their derivation record. Manual operations make the _editing chain_, known by its root's id: `EditingChainService.applyManualOperation` applies one to the chain's current position (422 when not offered) and deletes the undone branch that started there, and `undo` and `redo` set and clear `undone`. Each edit keeps its chain's root id, `chainRootId`, set once when it is saved, so `ChainEditRepository` reads a chain's edits raw, without the representations they reference, and `ChainEdits` walks them in memory: a lookup costs the same few queries whatever the chain's length (ticket 34, D-053). `SnapshotOperation` (input `original`, not `input`, and no chain root, so the chain never walks it) copies the current position into a new chain: the Snapshot button. `deleteChain` deletes a chain from its root, every position with it, and refuses any other position. The chain's endpoints are in `EditingChainController`, with the algorithm operations that start a chain and the cards of a Similarity's and a software system's chains, since `representation/` and `domainKnowledge/` never import `servicesRefactoring/` (D-016, D-054; `RepresentationPackageDependencyTest` and `DomainKnowledgePackageDependencyTest` check it); `OperationOutputDeletion` deletes an operation when its output is deleted, for the same reason. The root holds what every operation shares: `Operation`, `SnapshotOperation`, their repositories and `OperationOutputDeletion`. `algorithms/` holds `AlgorithmOperation` and its family, `manualEditing/` holds `ManualOperation` and its family (see Manual operation), and `editingChain/` holds `EditingChainService`, `EditingChainController`, which use both families, and `ChainEditRepository` with `ChainEdits`. The root imports none of the three, and neither family imports the other or the chain (D-039, which `ServicesRefactoringPackageDependencyTest` checks); so the setters the chain links an operation with (`setOutput`, `setInput`, `setChainRootId`, `setSimilarity`, `setOriginal`) are public, and `ChainLinkSettersTest` checks that only the chain calls them (D-040); `undone` has no setter, since `ChainEditRepository.setUndone` writes it by id |
| **ClusterRepresentation** | `<pkg>/representation/clusterRepresentation/` | Abstract `Representation`, stored in the `representation` collection; one subclass `PartitionsClusterRepresentation`. Its `similarity` is required and of its own software system, checked on every save (`ClusterRepresentationSaveCheck`, D-015). Its metrics are in its `MetricsRecord`, not on it nor on its card (see Metrics). `graphLayout` is the graph view's saved positions, or null (`GET`/`PUT /clusterRepresentation/{id}/graphLayout`); an edit's output starts with none. Listed per Similarity (`GET /similarities/{id}/clusterRepresentations`) and per software system, one card per editing chain: its current position, with the root's id as `chainId` (`EditingChainService.chainCards`); the card's links and delete use `chainId`, and its other requests its `id`. Never listed with the monolith representations (`findMonolithRepresentationsBySoftwareSystemId`), since it is not a `MonolithRepresentation`, and `DELETE /representation/{id}/delete` refuses one (400). The views address a chain by its root's id, ask for its current position (`GET /clusterRepresentation/{id}/currentPosition`) and read with that id. An expert clustering comes in through `ClusterRepresentationImporter`. Its exports are in `export/`, each a `VariableFeature` of `ExportFamily`: `ContextMapperExport` requires the Structure Similarity kind and the Structure representation (D-051). `ExportController` serves their derivation record (`GET /representations/{id}/exports/available`), which the card shows the Export to CML button from, and the Context Mapper zip (`GET /clusterRepresentation/{id}/export`: 422 when withheld, 404 until the functionality refactoring tool has saved `<id>_refactorization`) |
| **Cluster / Element** | `<pkg>/representation/clusterRepresentation/`, `<pkg>/granularity/` | `PartitionCluster` adds `couplingDependencies` — the cross-cluster reaches that become distributed transactions. `DomainEntity` is the only `Element` |
| **RepresentationInformation** | `<pkg>/representation/clusterRepresentation/representationInformation/` | Per-group cluster representation state **and the metric registry**, beside the `*InfoDto`s that carry it |
| **Metrics** | `<pkg>/qualityAssessment/metrics/` | `singleDecomposition/`, with one package per thing measured: `clusterRepresentation/` (Cohesion, Complexity, Coupling, Performance, TSR), `functionality/` and `functionalityRedesign/`. Beside them, `MetricsRecord`, in the `metricsRecord` collection, one per cluster representation and pointing to it: its metrics, each cluster's by name and each functionality's, each a `Map<String,Object>` keyed by metric type, what the run that produced it measured itself (such as its Silhouette Score) kept apart, and `outdated` (D-011, D-041, D-049). An algorithm run and an expert import measure it at creation; an edit copies its input's without what the run measured, outdated unless no cluster's entities changed and no functionality was dropped; a snapshot copies it whole. `MetricsRecordService` owns its lifecycle: an outdated record is recomputed on the first read that shows metrics (`upToDateMetricsOf`), and it is deleted with its cluster representation. No card or cluster carries metrics: they are read on their own (D-044, D-047). `ClusterRepresentationMetricsController`, in `singleDecomposition/clusterRepresentation/`, answers `{metrics, outdated}` for a list's cards at once, as stored (`GET /clusterRepresentations/metrics?ids=`), and for Update Metrics, recomputed if outdated (`POST /clusterRepresentation/{id}/updateMetrics`). It also answers each cluster's (`GET /clusterRepresentation/{id}/clusterMetrics`). The comparison sends each one's beside its card (`clusterRepresentation1Metrics`, `clusterRepresentation2Metrics`) |
| **Manual operation** | `<pkg>/refactoring/servicesRefactoring/manualEditing/` | merge, split, rename, transfer, formCluster, one subpackage each, beside `ManualOperation` and the handler registry. Each extends `ManualOperation`, named by its `@JsonTypeName`, and the editing chain runs it on a copy of the chain's current position. Its code runs through `ManualOperationHandlers`, a registry keyed by (operation, cluster representation kind) that falls back to the kind's superclass (D-014); each `*PartitionsHandler` is the code for `PartitionsClusterRepresentation`, and `ManualOperationHandlerCheck` fails the boot when a pair is covered neither way. A handler has no undo: undo makes the edit's unchanged input current again |
| **comparisonTool** | `<pkg>/qualityAssessment/metrics/severalDecompositions/` | MoJoFM and Purity; the comparison endpoint and its response in `comparisonTool/`; vendored MoJo in `mojo/` |
| **VariableFeature** | `<pkg>/feature/` | A feature's `requirements()` and an always-empty `excludes()`, read by the one `AvailabilityCheck` into a derivation record (D-019, D-025). The context is the set of present features: built once per software system by asking each family which of its features the system holds, and extended by `withInput`, which asks the families again for an input. `softwareSystem/AvailabilityContexts` is where a software system's context is built, from its id and any inputs (D-052); a service never calls `FeatureFamilies.contextFor` itself, and the export takes its inputs from `Representation.exportInputs()`; every requirement is then a lookup in that set. A requirement has three shapes, all built in `feature/`: `Requires.of(FeatureClass.class)` (that feature), `Requires.of(MemberType.class)` (some feature of that family, as SciPy's `Requires.of(SimilarityKind.class)`), and `Requires.anyOf(...)` over either. Its record line is generated from the family's label. Every feature belongs to one `FeatureFamily`, which lives with the data and decides presence: `representation/RepresentationKindFamily` (a kind is present when the system holds a `MonolithRepresentation` of it, or when the input is one), `refactoring/domainKnowledge/similarity/kind/SimilarityKindFamily` (shares IDToEntity and Accesses), `refactoring/servicesRefactoring/algorithms/AlgorithmOperationFamily` and `refactoring/servicesRefactoring/manualEditing/ManualOperationFamily`, `refactoring/domainKnowledge/expertKnowledge/ExpertKnowledgeFamily`, `representation/clusterRepresentation/export/ExportFamily`. A feature's id is its class and its name its `@JsonTypeName`; `utils/SelfRegistration` scans features and families. `feature/` imports no module (D-022), and `FeatureRegistrationCheck` fails the boot when the families do not add up |
<!-- prettier-ignore-end -->

## Extension points

Four factories still dispatch on a type string: `RecommendationFactory`,
`RecommendationDtoFactory`, `ClusterRepresentationDtoFactory` and
`ComparisonToolResponseFactory`. A monolith representation needs none: every kind is sent as
one `MonolithRepresentationDto`. `RepresentationInfoDtoFactory` picks an information
block's DTO by the block's class (D-050). The other axes register themselves:
Similarity types through their request DTOs, algorithm operations, representation kinds,
aggregation criteria and exports by the self-registration scan, manual operations through the
`ManualOperationHandlers` registry (D-014), and importers as Spring components (D-045).

The Python side documents its own seam in `scripts/main.py`:

```python
# To add different algorithms, create a new router and include it here
```

### New clustering algorithm

1. Subclass `AlgorithmOperation`, in a package of its own under
   `<pkg>/refactoring/servicesRefactoring/algorithms/`, as `scipy/` is — its parameters as plain fields, a
   no-arg constructor, and `apply(similarity, gridFsService, scriptsService)` returning a new, unsaved
   `ClusterRepresentation` measured with the Similarity. Annotate it `@JsonTypeName` (the
   scan refuses an unnamed one at startup): that name is also the request's `type`, so
   `POST /similarities/{id}/operations` runs it with no new endpoint. Declare what it needs
   in `requirements()`. `Requires.of(SimilarityKind.class)` accepts every kind, as SciPy does;
   a kind's class, or a `Requires.anyOf` of several, accepts only those.
   `AlgorithmOperationFamily` claims the new class without an edit.
2. New numerics: add a router in `scripts/`, `include_router` it in `scripts/main.py`,
   and call it with `ScriptsService.get`, the way `SciPyOperation` does.
3. Frontend: its form, under its name in `operationForms` in `ClusterRepresentations.js`. The
   screen shows the forms of the operations the Similarity's record offers.

That requirement is how "not every algorithm supports every Similarity kind" is
expressed: the shared availability check reads it with the Similarity as input, whose
kind the Similarity-kind family reads from its `kindName`
(`FamilyScanTest.sciPyAcceptsASimilarityOfEveryKindTheFamilyFinds` asks it once per kind).

### New manual operation

1. `<pkg>/refactoring/servicesRefactoring/manualEditing/xxx/XxxOperation.java` — subclass
   `ManualOperation`, annotated `@JsonTypeName` (its name, and the request's `type`), with
   its fields and `getOperationType()`. The scan makes it a JSON subtype, and
   `ManualOperationFamily` claims it, so the derivation record lists it. It requires a
   `PartitionsClusterRepresentation` input unless it overrides `requirements()`.
2. `<pkg>/refactoring/servicesRefactoring/manualEditing/xxx/XxxPartitionsHandler.java` —
   implement `ManualOperationHandler` for `PartitionsClusterRepresentation`: `apply`, which
   edits the copy it is given. There is no undo to write. The scan registers it.
3. Frontend: its type string beside the others `ClusterView.js` sends (`OperationTypes`),
   and the dialog that builds its body. It posts to the one
   `POST /clusterRepresentation/{id}/operations` endpoint with the chain's id, which needs
   no edit, and moves the view to the answer, the chain's new current position
   (`moveToPosition`).

A new cluster representation kind (a `ClusterRepresentation` subclass) needs a handler only for the operations
whose partition code is wrong for it; the rest fall back. `ManualOperationHandlerCheck`
stops the boot if any pair is left uncovered.

### New metric

1. Subclass the base for what it measures: `ClusterRepresentationMetricCalculator`,
   `FunctionalityMetricCalculator` or `FunctionalityRedesignMetricCalculator`.
2. Register it where its base is run:
   - a cluster representation metric in the list returned by the relevant
     `RepresentationInformation.getClusterRepresentationMetrics()` — `AccessesInformation`,
     `RepositoryInformation`, or `StructureInformation`;
   - a functionality metric in `MetricsRecord.FUNCTIONALITY_METRICS`;
   - a functionality redesign metric in the array `FunctionalityRedesign` builds for the
     functionality's type.

For the first two, the cluster representation's `MetricsRecord`
(`qualityAssessment/metrics/singleDecomposition/`) then runs it when it measures, and keeps its
value (D-041); a calculator that also measures each cluster writes those values with
`record.addClusterMetric`. A functionality redesign metric is run by `FunctionalityRedesign`
itself, which keeps the value in its own `metrics` map. Because metrics live in a
`Map<String,Object>`, no schema change is needed — but the frontend must know the key to
display it.

### New representation

New subclass of `MonolithRepresentation` in `<pkg>/representation/analytical/` with a type
constant, annotated `@JsonTypeName` with it so `RepresentationKindFamily` and
`RepresentationFileImporter` find it, and overriding `readUnits` if a profile can select its
units → entry in `representationCollection/external/UploadGroups` → matching
`RepresentationInformation` subclass + factory case → frontend
`models/representation/files/` + `RepresentationFactory.ts`.

### New Similarity kind

A kind computed by an existing `SimilarityScipy` type (another weighting of the Accesses
family, say) needs one place, two with new weight dimensions:

1. `<pkg>/refactoring/domainKnowledge/similarity/kind/kinds/XxxKind.java` — subclass `SimilarityKind`, its name as
   `@JsonTypeName`, `requirements()` for what it needs beyond the IDToEntity and Accesses
   representations its family shares, `similarityType()`, `informationBlocks()` and
   `defaultCriteria()`, which also fix the criteria types a request must send; `settings()` for the `SimilaritySetting`s its request takes, `scopedRepresentationType()` if a profile can scope it, and
   `requiresClusterTypeConversion()` if its recommendation's clusters need it.
   `SimilarityKindFamily` finds it, SciPy accepts it, `Profile` offers itself for it, and the
   frontend's one `SimilarityForm` renders it from `GET /similarityKinds/{name}`, all with no edit
2. If new weight dimensions: `<pkg>/refactoring/domainKnowledge/aggregationCriteria/XxxCriterion.java` — `@JsonTypeName`; the scan makes
   it a JSON subtype and `SelfRegistration.newMember` builds it by name; and its frontend twin under
   `models/aggregationCriteria/`

A kind with a new computation also declares the type string of its `SimilarityScipy` class, a
`SIMILARITY_SCIPY_XXX` constant on the kind that `similarityType()` returns, and needs it in these
registries, where the class and its DTO take it from the kind:

3. `<pkg>/refactoring/servicesRefactoring/algorithms/scipy/SimilarityScipyXxx.java` — subclass `SimilarityScipy`, with
   `toDto()` returning its DTO
4. `<pkg>/refactoring/servicesRefactoring/algorithms/scipy/SimilarityScipyXxxDto.java` — `@JsonTypeName`; the self-registration
   scan makes it a JSON subtype of `SimilarityDto` (`JsonSubtypeConfiguration`), and its
   `newSimilarity(representations)` builds the Similarity, so no factory needs a case. A
   recommendation builds its candidates' requests as this JSON, with only the settings the
   kind declares (`RecommendMatrixSciPy.candidateRequest`). Whether a
   recommendation can save the candidates is the kind's `savesRecommendationCandidates()`
   (false for the vectorization kinds: Gap 9, D-027)
5. Frontend: `models/similarity/` + `SimilarityFactory.ts` (the Similarity's card). If its
   request takes a setting no kind took before: a `SimilaritySetting` constant, in the backend
   enum, with its default value, a typed getter on the abstract `Similarity` for the code
   that reads it (as `getMaxDepth()`), its twin in `models/similarity/SimilarityKindDescription.ts`, and the setting's field
   in `components/similarity/forms/SimilarityForm.js`. The form only collects the settings and
   calls `onSubmit(request)`, showing the `status` it is passed; `SoftwareSystemPage` creates
   the Similarity and turns a refusal into that status (`similarityCreationStatus.js`)

Miss one and the variant fails at runtime rather than compile time. This fan-out is a
known finding, not an accident of your change — see
`../implementation/docs/gap-analysis.md`.

### New view

New folder under `frontend/src/components/view/` alongside `accessesViews/`,
`repositoryView/`, `structureView/`, backed by the `getEdgeWeights` / `getSearchItems`
endpoints that delegate to the matching `RepresentationInformation`. Its route in
`Main.js` holds the chain's id as `:chainId`.

The view calls the editing-chain hook, `view/utils/useEditingChain.js`:
`useEditingChain(chainId, { setClusters, setReloadPositions, setOutdated })`.

- **Current position.** The hook holds it as `currentPositionId`. The view asks for it
  once (`getCurrentPosition(chainId)`), stores its id with the hook's
  `setCurrentPositionId`, and reads with `currentPositionId`.
- **Props.** The view passes `currentPositionId` and `setCurrentPositionId` to
  `ClusterView`, and `currentPositionId` to `ViewSearchBar`.
- **Undo and redo.** The hook's `handleUndo` and `handleRedo` go to `chainId` and show the
  new current position. In its `changeSpeedDial`, the view calls
  `offerUndoRedo(setActions)`, which adds Undo and Redo when `canUndoRedo` allows them.

## Frontend

React 17 + TypeScript, `vis-network` for graphs, MUI + react-bootstrap. `src/models/`
mirrors the backend domain with parallel TS factories, which is why backend changes
propagate here. API layer in `src/services/APIService.ts`.

Backend URLs are **hardcoded** in `src/constants/constants.js`:

```js
export const URL = "http://localhost:8080/mono2micro/";
export const REFACTORIZATION_TOOL_URL = "http://localhost:5001/api/v1/";
```

## Collectors

Eight independent projects under `collectors/`, each with its own build — no shared
build system. Read the collector's own README before building it.

| Collector                                                                          | Build                                              |
| ---------------------------------------------------------------------------------- | -------------------------------------------------- |
| `spoon-callgraph`, `structure-collector`, `code2vec-callgraph`, `codeql-collector` | Maven (`mvn compile exec:java`, GUI/prompt driven) |
| `commit-collection`                                                                | Python (poetry + requirements.txt)                 |
| `dynamic-collection`                                                               | AspectJ                                            |
| `java-callgraph`                                                                   | Python scripts (ECSA2019 artifact)                 |
| `eclipse-plugin-callgraph`                                                         | Eclipse plugin                                     |

`codeql-collector` is the newest and most active — Django, Rails, SpringDataJPA,
FenixFramework.

## Conventions

- Default branch is `master`. The fork tracks
  `git@github.com:ana-mc-almeida/mono2micro.git`.
- `codebases/` is a runtime volume — keep it empty for backend packaging.
- Adding a variant of a self-registered axis (see "Extension points") means adding its
  classes, with no list to edit. For an axis still behind a `*Factory`, register it in
  **every** factory that knows the concept; grep for an existing type string to find them
  all, frontend `*Factory.ts` files included. A factory that picks by class has no type
  string: grep for an existing class's name instead.
- When a change relates to a feature-model axis, use the model's vocabulary in
  commits and comments, and note the outcome in `../implementation/docs/decisions.md`.
- Comments and this file cite code by class or member (`{@code MergePartitionsHandler.merge}`,
  `MoJo.showerrormsg()`), never by line number: line numbers go stale silently whenever
  the file above them changes.
