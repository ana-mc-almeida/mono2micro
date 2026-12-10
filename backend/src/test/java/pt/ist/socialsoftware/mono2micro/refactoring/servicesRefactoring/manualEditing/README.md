# `manualEditing/` tests

Offline unit tests for the five cluster representation edit operations, their handler registry, and
the editing chain they run through: undo, redo, the snapshot and deleting a chain (tickets 11–12).
No Spring context, no Mongo, no Docker — a bare `mvn test` runs these, with every other
test not tagged `@Tag("integration")`, since that tag is excluded by default. The editing
chain's service and its setter guard are tested in `../editingChain/`. See `AGENT.md`'s
Testing section.

## Layout

```
manualEditing/                           shared helpers, public, and the family's test
├── ClusterRepresentationFixture
├── ClusterRepresentationSnapshot
├── ManualOperationFixture
├── ManualOperationFamilyTest
├── unit/                                one production concern at a time
│   ├── <Op>PartitionsHandlerTest        × 5
│   ├── ManualOperationHandlersTest
│   ├── OperationDtoTest
│   └── RecordingRepresentationInformation
└── characterization/                    the manual operations end to end, through the editing chain
    ├── ManualOperationCharacterizationTest
    ├── ManualEditing
    ├── StubContextManager
    └── InMemoryFunctionalityService
```

**Tests** end in `Test`. Maven's surefire plugin runs exactly these, by name: a class
without the suffix is never executed as a test, whatever it contains.

**Helpers** have no suffix. They build inputs, compare outputs, or stand in for something
the real code would reach for. Nothing runs them directly; the tests use them.

**Where a helper goes.** In Java the folder path is the package, and a class without
`public` is visible only inside its own package; a subfolder is a *different* package, with
no special access to its parent. So:

- a helper used by one folder lives in that folder and stays package-private;
- a helper used by both `unit/` and `characterization/` lives here in `manualEditing/` and has
  to be `public`. That is `ClusterRepresentationFixture`, `ClusterRepresentationSnapshot` and
  `ManualOperationFixture`.

<!-- prettier-ignore-start -->
| File | Kind | Role |
|---|---|---|
| `unit/<Op>PartitionsHandlerTest` | test | one class per operation's partition handler, run through the registry on the operation: its cluster arithmetic, coupling dependencies and guards |
| `unit/ManualOperationHandlersTest` | test | the handler registry (D-014): lookup by (operation, cluster representation kind), fallback to the superclass, the boot check failing on a missing handler, and the scan covering every pair |
| `unit/OperationDtoTest` | test | type strings, a request binding to the operation its type names, and a bound request running as it is |
| `unit/RecordingRepresentationInformation` | helper | records which hooks an operation calls |
| `characterization/ManualOperationCharacterizationTest` | test | each operation end to end, as the architect sees it: clusters, functionalities and redesigns, undo/redo, the chain's position. Each edit produces a new cluster representation and leaves its input unchanged, undo restores what the edit dropped (D-023: the twins ticket 12 enabled), a new edit deletes the undone branch, a snapshot is a chain of its own, and only a chain's root can be deleted |
| `characterization/ManualEditing` | helper | issues edits, undo, redo, snapshots and deletes to `EditingChainService`, as the controller does, over in-memory repositories |
| `characterization/InMemoryFunctionalityService` | helper | fake `FunctionalityService`; keeps redesigns in memory instead of GridFS |
| `characterization/StubContextManager` | helper | fills `ContextManager`'s cache with a stub serving only that fake, and a `GridFsService` when given one |
| `ClusterRepresentationFixture` | helper | builder DSL — makes a `PartitionsClusterRepresentation` as data |
| `ClusterRepresentationSnapshot` | helper | reduces a cluster representation to comparable maps, for round-trips |
| `ManualOperationFamilyTest` | test | the manual operations are one family (D-025): the scan claims all five for `ManualOperationFamily` |
| `ManualOperationFixture` | helper | builds each manual operation from its request's fields; the app builds them only from JSON, so they have no such constructor |
<!-- prettier-ignore-end -->

Each helper's own javadoc explains *why* it exists and what it deliberately does not
cover. Read `ClusterRepresentationFixture` before writing any test here.

## Adding a test

1. Name it `SomethingTest` or surefire will skip it silently.
2. Build inputs with `ClusterRepresentationFixture.with()`, not by hand. The exception is
   `ManualOperationHandlersTest`, which needs only a cluster representation's class, not its clusters.
3. Compare cluster representations with `ClusterRepresentationSnapshot`, not `assertEquals` — `Cluster`
   declares no `equals`, so direct comparison compares references and passes wrongly.
4. Never let a test reach the real `ContextManager`. It caches a whole application context
   in a static field, which leaks into every later test in the same JVM fork. A test that
   needs `AccessesInformation`'s hooks installs `StubContextManager` in `@BeforeEach` and
   uninstalls it in `@AfterEach`.
5. A test of what an edit does as the architect sees it drives edits through
   `ManualEditing`, never through an operation class, so a change behind the endpoint
   leaves it unchanged, as tickets 05, 11 and 12 did.

Findings these tests pin are written up as **Gap 7** in
`../implementation/docs/gap-analysis.md` (outside this repo).
