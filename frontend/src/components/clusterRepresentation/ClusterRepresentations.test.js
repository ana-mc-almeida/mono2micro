import { screen, within, waitFor } from '@testing-library/react';
import { fakeBackend, reply } from '../../testing/fakeBackend';
import { renderAt } from '../../testing/renderAt';
import { cardOf } from '../../testing/screenReaders';

// Ticket 07: everything is addressed by id. Ticket 09: a Similarity belongs to
// the software system, with no strategy between them. Ticket 10: decompositions
// are cluster representations, made by an algorithm operation the Similarity
// offers (D-013), through its own endpoint. Ticket 29: the screen's route and
// the backend paths say clusterRepresentation (upstream: decomposition), while
// every label still says Decomposition (D-033). Ticket 44: a Similarity carries its
// settings in one `settings` object (upstream: a field each), and its criteria in
// `aggregationCriteria`, each type ending in _CRITERION (upstream: weightsList and
// _WEIGHTS) (D-054).
const SOFTWARE_SYSTEM = { id: 'sys1', name: 'ldod', representations: [] };

const SIMILARITY = {
    id: 'sim1',
    softwareSystemId: 'sys1',
    type: 'SIMILARITY_SCIPY_ACCESSES_REPOSITORY',
    name: 'sim1',
    linkageType: 'average',
    settings: { TRACES_MAX_LIMIT: 0, TRACE_TYPE: 'ALL' },
    aggregationCriteria: [
        { type: 'ACCESSES_CRITERION', accessMetricWeight: 25, writeMetricWeight: 25, readMetricWeight: 25, sequenceMetricWeight: 25 },
    ],
};

const OPERATIONS = { features: [{ name: 'SciPy Clustering', available: true, failedRequirements: [] }] };

function clusterRepresentation(name, overrides = {}) {
    return {
        id: name,
        chainId: name,
        name,
        softwareSystemId: 'sys1',
        similarityId: 'sim1',
        type: 'Partitions Cluster Representation',
        clusters: {
            C0: { name: 'C0', elements: [{ id: 1, name: 'A' }, { id: 2, name: 'B' }, { id: 3, name: 'C' }] },
            C1: { name: 'C1', elements: [{ id: 4, name: 'D' }] },
            C2: { name: 'C2', elements: [{ id: 5, name: 'E' }] },
        },
        representationInformations: [{ type: 'Accesses Based' }],
        expert: false,
        ...overrides,
    };
}

// Ticket 13: a card is sent without its metrics. The screen reads every card's at once, right
// after the cards, by the cards' ids (D-047). This route answers `metrics` for each id asked.
const METRICS = { metrics: { Complexity: 12.5, Cohesion: 0.75, Coupling: 0.25 }, outdated: false };
const LOAD_METRICS = 'GET /clusterRepresentations/metrics';
const metricsFor = metrics => request =>
    Object.fromEntries(new URLSearchParams(request.query).get('ids').split(',').map(id => [id, metrics]));

// Ticket 15: and each card's export record, one request per card, after the metrics. The card
// offers the CML export when its record does, not from its information blocks (D-051).
const loadExports = cardId => `GET /representations/${cardId}/exports/available`;
const exportRecord = available => ({
    features: [{ name: 'Context Mapper', available, failedRequirements: available ? [] : ['requires a Structure Similarity kind as input'] }],
});

const LOAD_CLUSTER_REPRESENTATIONS = 'GET /similarities/sim1/clusterRepresentations';
const loading = (...cardIds) => [
    LOAD_CLUSTER_REPRESENTATIONS,
    `${LOAD_METRICS}?ids=${cardIds.join('%2C')}`,
    ...cardIds.map(loadExports),
];
const opening = (...cardIds) => [
    'GET /softwareSystems/sys1',
    'GET /similarity/sim1/getSimilarity',
    'GET /similarities/sim1/operations/available',
    ...loading(...cardIds),
];
const OPENING = opening('cr1');
const RUN = 'POST /similarities/sim1/operations';
// Ticket 14: an expert decomposition goes to the software system's one import entry,
// with the page's Similarity in the form, and a success is a 201 (upstream: 200).
const IMPORT_EXPERT = 'POST /softwareSystems/sys1/import';
const URL_PATH = '/softwareSystems/sys1/similarities/sim1/clusterRepresentation';
const PAGES = '/softwareSystems/sys1/similarities/sim1/cr1';
// Ticket 12: a card is its editing chain's current position. This one's chain is cr1, and an edit made
// cr2 its current position: links and delete go to the chain, Update Metrics and the export to cr2.
const EDITED = { id: 'cr2' };

function buttonsOf(card) {
    return within(card).getAllByRole(/button|link/).map(b => b.textContent.trim());
}

describe('the decomposition screen', () => {
    let backend;
    beforeEach(() => {
        backend = fakeBackend({
            'GET /softwareSystems/sys1': SOFTWARE_SYSTEM,
            'GET /similarity/sim1/getSimilarity': SIMILARITY,
            'GET /similarities/sim1/operations/available': OPERATIONS,
            [LOAD_CLUSTER_REPRESENTATIONS]: [clusterRepresentation('cr1')],
            [LOAD_METRICS]: metricsFor(METRICS),
            [loadExports('cr1')]: exportRecord(false),
            [loadExports('cr2')]: exportRecord(false),
            [loadExports('cr3')]: exportRecord(false),
            [RUN]: reply(201),
            [IMPORT_EXPERT]: reply(201),
            'DELETE /clusterRepresentation/cr1/delete': reply(200),
            // Ticket 13: it answers the metrics alone, not the card (D-047).
            'POST /clusterRepresentation/cr2/updateMetrics': METRICS,
            'GET /clusterRepresentation/cr2/export': 'zip-bytes',
        });
    });

    async function open() {
        const view = renderAt(URL_PATH);
        await screen.findByText('cr1');
        await screen.findByRole('button', { name: 'Generate Decomposition' });
        return view;
    }

    // Ticket 09: no strategy crumb, and the Similarity's crumb is the current
    // page, not a link to a Similarity page of the strategy.
    it('loads the software system, the similarity and its operations, then its decompositions, on opening', async () => {
        await open();

        expect(backend.sent()).toEqual(OPENING);
        expect(backend.unhandled).toEqual([]);
        const crumbs = screen.getByRole('navigation', { name: 'breadcrumb' });
        expect(within(crumbs).getAllByRole('listitem').map(i => i.textContent.trim()))
            .toEqual(['Home', 'Software Systems', 'ldod', 'sim1']);
        expect(within(crumbs).getAllByRole('link').map(a => a.getAttribute('href')))
            .toEqual(['/', '/softwareSystems', '/softwareSystems/sys1']);
        expect(screen.getByRole('heading', { name: 'Decomposition Creation Method' })).toBeInTheDocument();
        expect(screen.getByRole('heading', { name: 'Decompositions' })).toBeInTheDocument();
    });

    it('offers the two creation methods, and shows neither form until one is chosen', async () => {
        await open();

        expect(screen.getAllByRole('button', { name: /Decomposition$/ }).map(b => b.textContent))
            .toEqual(['Generate Decomposition', 'Add Expert Decomposition']);
        expect(screen.queryByLabelText('Height')).toBeNull();
        expect(screen.queryByLabelText('Expert Name')).toBeNull();
    });

    // Ticket 10: the creation methods follow the operations the Similarity
    // offers, not its type (upstream offered them for every type).
    it('offers no creation method when the Similarity does not offer SciPy Clustering', async () => {
        backend.on('GET /similarities/sim1/operations/available',
            { features: [{ name: 'SciPy Clustering', available: false, failedRequirements: ['some requirement'] }] });
        renderAt(URL_PATH);

        await screen.findByText('cr1');
        await waitFor(() => expect(backend.sent()).toEqual(OPENING));
        expect(screen.queryByRole('button', { name: /Decomposition$/ })).toBeNull();
    });

    // Starts from one cluster representation so the heading is there to lose: an empty
    // list on opening would look the same whether or not it was read.
    it('shows no Decompositions heading once the similarity has none', async () => {
        const { user } = await open();
        expect(screen.getByRole('heading', { name: 'Decompositions' })).toBeInTheDocument();

        backend.on(LOAD_CLUSTER_REPRESENTATIONS, []);
        await user.click(within(cardOf('cr1')).getByRole('button', { name: 'Delete' }));

        await waitFor(() => expect(screen.queryByRole('heading', { name: 'Decompositions' })).toBeNull());
        expect(screen.queryByText('cr1')).toBeNull();
        // Ticket 13: with no cards, there are no metrics to read.
        expect(backend.sent()).not.toContain(`${LOAD_METRICS}?ids=`);
    });

    describe('generating a decomposition by cutting the dendrogram', () => {
        it('shows the dendrogram, then a Height field OR a Number of Clusters field', async () => {
            const { user } = await open();

            await user.click(screen.getByRole('button', { name: 'Generate Decomposition' }));

            // U11: the image URL doubles the slash after /mono2micro, and
            // carries a timestamp to defeat the cache. Ticket 09 renamed its
            // alt text from "Strategy" to "Dendrogram".
            expect(screen.getByRole('img', { name: 'Dendrogram' }).getAttribute('src'))
                .toMatch(/^http:\/\/localhost:8080\/mono2micro\/\/similarity\/sim1\/image\?\d+$/);
            const form = screen.getByRole('button', { name: 'Generate' }).closest('form');
            expect(within(form).getAllByRole('spinbutton').map(f => [f.labels[0].textContent.trim(), f.placeholder, f.value]))
                .toEqual([['Height', 'Cut Height', ''], ['Number of Clusters', 'Number of Clusters in Cut', '']]);
            expect(within(form).getByText('OR')).toBeInTheDocument();
        });

        it('enables Generate only when exactly one of the two fields is filled', async () => {
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Generate Decomposition' }));
            const generate = screen.getByRole('button', { name: 'Generate' });

            expect(generate).toBeDisabled();
            await user.type(screen.getByLabelText('Height'), '1.5');
            expect(generate).toBeEnabled();
            await user.type(screen.getByLabelText('Number of Clusters'), '4');
            expect(generate).toBeDisabled();
            await user.clear(screen.getByLabelText('Height'));
            expect(generate).toBeEnabled();
        });

        // Ticket 10: the cut runs as the SciPy Clustering operation on the
        // Similarity's own endpoint; the body names no similarity.
        it('cuts by height, then reloads the decompositions and closes the form', async () => {
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Generate Decomposition' }));

            await user.type(screen.getByLabelText('Height'), '1.5');
            await user.click(screen.getByRole('button', { name: 'Generate' }));

            await waitFor(() => expect(backend.sent()).toEqual([...OPENING, RUN, ...loading('cr1')]));
            expect(backend.bodyOf(RUN)).toEqual({ type: 'SciPy Clustering', cutType: 'H', cutValue: 1.5 });
            await waitFor(() => expect(screen.queryByLabelText('Height')).toBeNull());
        });

        it('cuts by number of clusters', async () => {
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Generate Decomposition' }));

            await user.type(screen.getByLabelText('Number of Clusters'), '4');
            await user.click(screen.getByRole('button', { name: 'Generate' }));

            await waitFor(() => expect(backend.sent()).toEqual([...OPENING, RUN, ...loading('cr1')]));
            expect(backend.bodyOf(RUN)).toEqual({ type: 'SciPy Clustering', cutType: 'N', cutValue: 4 });
        });

        it.each([
            ['the name is taken', 401, 'Failed to create decomposition.'],
            ['the cut fails', 400, 'Failed to create decomposition.'],
            // Ticket 10: an operation the Similarity does not offer is refused with 422.
            ['the Similarity does not offer the operation', 422, 'This Similarity does not offer the SciPy algorithm.'],
        ])('says the creation failed when %s, and does not reload', async (_, status, message) => {
            backend.on(RUN, reply(status));
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Generate Decomposition' }));

            await user.type(screen.getByLabelText('Height'), '1.5');
            await user.click(screen.getByRole('button', { name: 'Generate' }));

            expect(await screen.findByText(message)).toBeInTheDocument();
            expect(backend.sent()).toEqual([...OPENING, RUN]);
            expect(screen.getByLabelText('Height')).toHaveValue(1.5);
        });

        // U23, moved by ticket 10: only 201 Created counts as success now
        // (upstream: only 200), as the operation endpoint answers.
        it('treats any success other than 201 as a failure', async () => {
            backend.on(RUN, reply(200));
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Generate Decomposition' }));

            await user.type(screen.getByLabelText('Height'), '1.5');
            await user.click(screen.getByRole('button', { name: 'Generate' }));

            expect(await screen.findByText('Failed to create decomposition.')).toBeInTheDocument();
        });
    });

    describe('adding an expert decomposition', () => {
        const expertFile = () => new File(['{"clusters": {}}'], 'expert.json', { type: 'application/json' });

        it('has a name field and a file field', async () => {
            const { user } = await open();

            await user.click(screen.getByRole('button', { name: 'Add Expert Decomposition' }));

            const name = screen.getByLabelText('Expert Name');
            expect(name).toHaveAttribute('type', 'text');
            expect(name).toHaveAttribute('placeholder', 'Expert Name');
            expect(name).toHaveAttribute('maxLength', '30');
            expect(name).toHaveValue('');
            expect(screen.getByLabelText('Expert File (Optional)')).toHaveAttribute('type', 'file');
            expect(screen.queryByLabelText('Height')).toBeNull();
        });

        it('enables Create Expert only once both a name and a file are given', async () => {
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Add Expert Decomposition' }));
            const create = screen.getByRole('button', { name: 'Create Expert' });

            expect(create).toBeDisabled();
            await user.type(screen.getByLabelText('Expert Name'), 'exp1');
            // U24: the file is labelled Optional, but the button requires it, and
            // since ticket 14 so does the backend.
            expect(create).toBeDisabled();
            await user.upload(screen.getByLabelText('Expert File (Optional)'), expertFile());
            expect(create).toBeEnabled();
        });

        it('uploads the name and file as a form, then reloads the decompositions and closes the form', async () => {
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Add Expert Decomposition' }));

            await user.type(screen.getByLabelText('Expert Name'), 'exp1');
            await user.upload(screen.getByLabelText('Expert File (Optional)'), expertFile());
            await user.click(screen.getByRole('button', { name: 'Create Expert' }));

            await waitFor(() => expect(backend.sent()).toEqual(
                [...OPENING, IMPORT_EXPERT, ...loading('cr1')]));
            expect(backend.bodyOf(IMPORT_EXPERT))
                .toEqual({ kinds: 'Expert Clustering', files: 'File(expert.json)', similarityId: 'sim1', name: 'exp1' });
            await waitFor(() => expect(screen.queryByLabelText('Expert Name')).toBeNull());
        });

        it.each([
            [401, 'Upload failed. Expert name already exists.'],
            [400, 'Upload failed.'],
        ])('on a %i, says %j', async (status, message) => {
            backend.on(IMPORT_EXPERT, reply(status));
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Add Expert Decomposition' }));

            await user.type(screen.getByLabelText('Expert Name'), 'cr1');
            await user.upload(screen.getByLabelText('Expert File (Optional)'), expertFile());
            await user.click(screen.getByRole('button', { name: 'Create Expert' }));

            expect(await screen.findByText(message)).toBeInTheDocument();
            expect(backend.sent()).toEqual([...OPENING, IMPORT_EXPERT]);
        });

        it('clears the status message when switching methods', async () => {
            backend.on(IMPORT_EXPERT, reply(400));
            const { user } = await open();
            await user.click(screen.getByRole('button', { name: 'Add Expert Decomposition' }));
            await user.type(screen.getByLabelText('Expert Name'), 'exp1');
            await user.upload(screen.getByLabelText('Expert File (Optional)'), expertFile());
            await user.click(screen.getByRole('button', { name: 'Create Expert' }));
            await screen.findByText('Upload failed.');

            await user.click(screen.getByRole('button', { name: 'Generate Decomposition' }));

            expect(screen.queryByText('Upload failed.')).toBeNull();
            expect(screen.getByLabelText('Height')).toBeInTheDocument();
        });
    });

    describe('the decomposition cards', () => {
        // Ticket 10 renamed the type to "Partitions Cluster Representation".
        it('summarise the clusters and list the metrics', async () => {
            await open();

            expect(cardOf('cr1')).toHaveTextContent(
                'cr1Type: Partitions Cluster Representation Number of Clusters: 3 Number of Entities: 5 ' +
                'Singleton Clusters: 2 Maximum Cluster Size: 3 Complexity: 12.5 Cohesion: 0.75 Coupling: 0.25');
        });

        // Ticket 13: one request reads every card's metrics, and each card shows its own (D-047).
        it('read every card\'s metrics in one request, and show each card its own', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [clusterRepresentation('cr1'), clusterRepresentation('cr3')]);
            backend.on(LOAD_METRICS, { cr1: METRICS, cr3: { metrics: { Complexity: 3 }, outdated: true } });
            await open();

            expect(backend.sent()).toEqual(opening('cr1', 'cr3'));
            expect(cardOf('cr1')).toHaveTextContent('Maximum Cluster Size: 3 Complexity: 12.5 Cohesion: 0.75 Coupling: 0.25');
            expect(cardOf('cr3')).toHaveTextContent('Maximum Cluster Size: 3 Complexity: 3');
            expect(buttonsOf(cardOf('cr1'))).not.toContain('Update Metrics');
            expect(buttonsOf(cardOf('cr3'))).toContain('Update Metrics');
        });

        it('link to the accesses views and the refactorization tool for an accesses-based decomposition', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [clusterRepresentation('cr1', EDITED)]);
            await open();

            const card = cardOf('cr1');
            expect(buttonsOf(card)).toEqual(['View Accesses', 'Refactorization Tool', 'Delete']);
            expect(within(card).getByText('View Accesses').closest('a'))
                .toHaveAttribute('href', `${PAGES}/accessesViews`);
            expect(within(card).getByText('Refactorization Tool').closest('a'))
                .toHaveAttribute('href', `${PAGES}/functionalityRefactor`);
        });

        it('link to the repository view for a repository-based decomposition', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [
                clusterRepresentation('cr1', { ...EDITED, representationInformations: [{ type: 'Accesses Based' }, { type: 'Repository Based' }] }),
            ]);
            await open();

            const card = cardOf('cr1');
            expect(buttonsOf(card)).toEqual(['View Accesses', 'View Repository', 'Refactorization Tool', 'Delete']);
            expect(within(card).getByText('View Repository').closest('a'))
                .toHaveAttribute('href', `${PAGES}/repositoryView`);
        });

        it('link to the structure view and offer a CML export for a structure-based decomposition', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [
                clusterRepresentation('cr1', { ...EDITED, representationInformations: [{ type: 'Structure Based' }] }),
            ]);
            backend.on(loadExports('cr2'), exportRecord(true));
            await open();

            const card = cardOf('cr1');
            expect(buttonsOf(card)).toEqual(['View Structure', 'Export to CML', 'Delete']);
            expect(within(card).getByText('View Structure').closest('a'))
                .toHaveAttribute('href', `${PAGES}/structureView`);
        });

        // Ticket 15: the export follows the card's export record, not its Structure block (D-051).
        it('offer no CML export when the export record withholds it, even for a structure-based decomposition', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [
                clusterRepresentation('cr1', { ...EDITED, representationInformations: [{ type: 'Structure Based' }] }),
            ]);
            await open();

            expect(buttonsOf(cardOf('cr1'))).toEqual(['View Structure', 'Delete']);
        });

        it('offer the CML export when the export record does, whatever the information blocks', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [clusterRepresentation('cr1', EDITED)]);
            backend.on(loadExports('cr2'), exportRecord(true));
            await open();

            expect(buttonsOf(cardOf('cr1'))).toEqual(['View Accesses', 'Refactorization Tool', 'Export to CML', 'Delete']);
        });

        it('offer no CML export when the export record cannot be read', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [
                clusterRepresentation('cr1', { ...EDITED, representationInformations: [{ type: 'Structure Based' }] }),
            ]);
            backend.on(loadExports('cr2'), reply(400));
            await open();

            expect(buttonsOf(cardOf('cr1'))).toEqual(['View Structure', 'Delete']);
        });

        it('offer Update Metrics first when the decomposition is outdated', async () => {
            backend.on(LOAD_METRICS, metricsFor({ ...METRICS, outdated: true }));
            await open();

            expect(buttonsOf(cardOf('cr1'))).toEqual(['Update Metrics', 'View Accesses', 'Refactorization Tool', 'Delete']);
        });

        it('update the metrics by id, then reload the decompositions', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [clusterRepresentation('cr1', EDITED)]);
            backend.on(LOAD_METRICS, metricsFor({ ...METRICS, outdated: true }));
            const { user } = await open();

            await user.click(within(cardOf('cr1')).getByRole('button', { name: 'Update Metrics' }));

            // Ticket 12: the current position's id, cr2 (it was the card's only id, cr1).
            // Ticket 13: a POST to updateMetrics, as it saves what it computes (D-041); it was GET .../update.
            await waitFor(() => expect(backend.sent()).toEqual([...opening('cr2'), 'POST /clusterRepresentation/cr2/updateMetrics', ...loading('cr2')]));
            expect(await screen.findByText('Success updating decomposition!')).toBeInTheDocument();
        });

        it('delete a decomposition by id, then reload the decompositions', async () => {
            backend.on(LOAD_CLUSTER_REPRESENTATIONS, [clusterRepresentation('cr1', EDITED)]);
            const { user } = await open();

            await user.click(within(cardOf('cr1')).getByRole('button', { name: 'Delete' }));

            await waitFor(() => expect(backend.sent()).toEqual([...opening('cr2'), 'DELETE /clusterRepresentation/cr1/delete', ...loading('cr2')]));
            expect(await screen.findByText('Decomposition deleted.')).toBeInTheDocument();
        });

        describe('exporting to CML', () => {
            let clicked;
            beforeEach(() => {
                backend.on(LOAD_CLUSTER_REPRESENTATIONS, [
                    clusterRepresentation('cr1', { ...EDITED, representationInformations: [{ type: 'Structure Based' }] }),
                ]);
                backend.on(loadExports('cr2'), exportRecord(true));
                clicked = [];
                window.URL.createObjectURL = jest.fn(() => 'blob:zip');
                window.URL.revokeObjectURL = jest.fn();
                jest.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function () {
                    clicked.push([this.getAttribute('href'), this.getAttribute('download')]);
                });
            });
            afterEach(() => {
                jest.restoreAllMocks();
                delete window.URL.createObjectURL;
                delete window.URL.revokeObjectURL;
            });

            it('downloads the exported data as a zip', async () => {
                const { user } = await open();

                await user.click(within(cardOf('cr1')).getByRole('button', { name: 'Export to CML' }));

                expect(await screen.findByText('Decomposition exported.')).toBeInTheDocument();
                // Ticket 12: the current position's id, cr2 (it was the card's only id, cr1).
                expect(backend.sent()).toEqual([...opening('cr2'), 'GET /clusterRepresentation/cr2/export']);
                expect(clicked).toEqual([['blob:zip', 'm2m_decomposition_data.zip']]);
                expect(window.URL.createObjectURL.mock.calls[0][0].type).toBe('application/zip');
            });

            it('asks to use the refactorization tool first when there is nothing to export', async () => {
                backend.on('GET /clusterRepresentation/cr2/export', reply(404));
                const { user } = await open();

                await user.click(within(cardOf('cr1')).getByRole('button', { name: 'Export to CML' }));

                expect(await screen.findByText('Please use the Refactorization Tool first to create the data to export.'))
                    .toBeInTheDocument();
                expect(clicked).toEqual([]);
            });

            it('says when the export fails', async () => {
                backend.on('GET /clusterRepresentation/cr2/export', reply(400));
                const { user } = await open();

                await user.click(within(cardOf('cr1')).getByRole('button', { name: 'Export to CML' }));

                expect(await screen.findByText('Error exporting cr1.')).toBeInTheDocument();
            });
        });
    });
});
