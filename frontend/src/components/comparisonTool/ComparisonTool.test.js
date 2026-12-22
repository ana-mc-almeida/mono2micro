import { screen, within, waitFor } from '@testing-library/react';
import { fakeBackend, reply } from '../../testing/fakeBackend';
import { renderAt } from '../../testing/renderAt';
import { tableRows } from '../../testing/screenReaders';

// Ticket 07: software systems, picked by name but addressed by id.
const SOFTWARE_SYSTEMS = [
    { id: 'sys1', name: 'ldod', representations: [] },
    { id: 'sys2', name: 'quizzes', representations: [] },
];

function clusterRepresentation(name, expert, clusters) {
    return {
        // Ticket 07: ids differ from names, so a request by name would show; ticket 10: the type
        id: name + '-id', chainId: name + '-id', name, softwareSystemId: 'sys1', softwareSystemName: 'ldod', similarityId: 'sim1', similarityName: 'sim1',
        type: 'Partitions Cluster Representation', expert,
        clusters: Object.fromEntries(Object.entries(clusters).map(([clusterName, elements]) =>
            [clusterName, { name: clusterName, couplingDependencies: {}, elements }])),
        representationInformations: [{ type: 'Accesses Based' }],
    };
}

const AUTHOR = { id: 1, name: 'Author' };
const BOOK = { id: 2, name: 'Book' };
const READER = { id: 3, name: 'Reader' };
const SHELF = { id: 4, name: 'Shelf' };

const EXPERT = clusterRepresentation('expert', true, { A: [AUTHOR, BOOK], B: [READER, SHELF] });
const CR1 = clusterRepresentation('cr1', false, { A: [AUTHOR], C: [BOOK, READER, SHELF] });
const CR2 = clusterRepresentation('cr2', false, { A: [AUTHOR, BOOK, READER, SHELF] });

// Shapes from severalDecompositions/comparisonTool/DefaultComparisonToolResponse and severalDecompositions/{MoJoFM,Purity}.java
const COMPARISON = {
    clusterRepresentation1: EXPERT,
    clusterRepresentation2: CR1,
    // Ticket 13: each one's metrics come beside its card, which is sent without them (D-047).
    clusterRepresentation1Metrics: { Cohesion: 0.8, Coupling: 0.2 },
    clusterRepresentation2Metrics: { Cohesion: 0.5, Coupling: 0.3, 'Silhouette Score': 0.1 },
    analysisList: [
        {
            type: 'MOJO',
            truePositive: 1, trueNegative: 2, falsePositive: 2, falseNegative: 1,
            falsePairs: [['1', 'A', 'A', '2', 'A', 'C'], ['2', 'A', 'C', '3', 'B', 'C']],
            accuracy: 0.5, precision: 0.33, recall: 0.5, specificity: 0.5, fmeasure: 0.4,
            mojoCommon: 75, mojoBiggest: 50, mojoNew: 50, mojoSingletons: 25,
        },
        { type: 'PURITY', purity: 0.75, clusterPurityMap: { C: 0.6667, A: 1 }, clusterMapping: { C: 'B', A: 'A' } },
    ],
};

describe('the comparison tool screen', () => {
    let backend;
    beforeEach(() => {
        backend = fakeBackend({
            'GET /softwareSystems': SOFTWARE_SYSTEMS,
            // Ticket 29: the path says ClusterRepresentations (upstream: Decompositions).
            // Ticket 12: a card is its editing chain's current position. cr1 was edited, so its card's id,
            // cr1-edited, is not its chain's, cr1-id, and the comparison reads the card's id.
            'GET /softwareSystems/sys1/getSoftwareSystemClusterRepresentations': [{ ...CR1, id: 'cr1-edited' }, EXPERT, CR2],
            // the backend answers 200, and the screen accepts nothing else
            'POST /comparison/expert-id/cr1-edited': reply(200, COMPARISON),
            // Ticket 36: the ID-to-entity map is served under the software system (upstream: /representation/sys1/getIdToEntity).
            'GET /softwareSystems/sys1/getIdToEntity': { 1: 'Author', 2: 'Book', 3: 'Reader', 4: 'Shelf' },
        });
    });

    // The form's rows: a label and a dropdown button.
    const field = label => within(screen.getByText(label).parentElement);

    async function choose(user, label, option) {
        await user.click(field(label).getAllByRole('button')[0]);
        await user.click(field(label).getByRole('button', { name: option }));
    }

    async function compare(user) {
        await choose(user, 'Software System', 'ldod');
        await waitFor(() => expect(backend.sent()).toContain('GET /softwareSystems/sys1/getSoftwareSystemClusterRepresentations'));
        await choose(user, 'Source of Truth', 'expert');
        await choose(user, 'Compare to Cut', 'cr1');
        await user.click(screen.getByRole('button', { name: 'Submit' }));
        await screen.findByText('Upload completed successfully.');
    }

    it('loads the software systems on opening, and has three choices and a disabled Submit', async () => {
        const { user } = renderAt('/comparisonTool');

        await waitFor(() => expect(backend.sent()).toEqual(['GET /softwareSystems']));
        expect(screen.getByRole('heading', { name: 'Comparison Tool' })).toBeInTheDocument();
        expect(screen.getByRole('heading', { name: 'Metrics' })).toBeInTheDocument();
        expect(field('Software System').getByRole('button')).toHaveTextContent('Select Software System');
        expect(field('Source of Truth').getByRole('button')).toHaveTextContent('Select Cut');
        expect(field('Compare to Cut').getByRole('button')).toHaveTextContent('Select Cut');
        expect(screen.getByRole('button', { name: 'Submit' })).toBeDisabled();

        await user.click(field('Software System').getByRole('button'));
        expect(field('Software System').getAllByRole('button').slice(1).map(b => b.textContent)).toEqual(['ldod', 'quizzes']);
    });

    it('loads the decompositions of the chosen software system, the expert ones first', async () => {
        const { user } = renderAt('/comparisonTool');

        await choose(user, 'Software System', 'ldod');

        await waitFor(() => expect(backend.sent())
            .toEqual(['GET /softwareSystems', 'GET /softwareSystems/sys1/getSoftwareSystemClusterRepresentations']));
        expect(field('Software System').getAllByRole('button')[0]).toHaveTextContent('ldod');
        for (const label of ['Source of Truth', 'Compare to Cut']) {
            await user.click(field(label).getByRole('button', { name: 'Select Cut' }));
            expect(field(label).getAllByRole(/button|separator/).slice(1).map(b => b.textContent || '---'))
                .toEqual(['expert', '---', 'cr1', 'cr2']);
            await user.click(field(label).getAllByRole('button')[0]);
        }
    });

    it('enables Submit once a software system and both cuts are chosen', async () => {
        const { user } = renderAt('/comparisonTool');
        const submit = screen.getByRole('button', { name: 'Submit' });

        await choose(user, 'Software System', 'ldod');
        await waitFor(() => expect(backend.sent()).toContain('GET /softwareSystems/sys1/getSoftwareSystemClusterRepresentations'));
        await choose(user, 'Source of Truth', 'expert');
        expect(submit).toBeDisabled();
        await choose(user, 'Compare to Cut', 'cr1');

        expect(submit).toBeEnabled();
        expect(field('Source of Truth').getAllByRole('button')[0]).toHaveTextContent('expert');
        expect(field('Compare to Cut').getAllByRole('button')[0]).toHaveTextContent('cr1');
    });

    it('compares the two cuts by id, then loads the entity names', async () => {
        const { user } = renderAt('/comparisonTool');

        await compare(user);

        await waitFor(() => expect(backend.sent()).toEqual([
            'GET /softwareSystems',
            'GET /softwareSystems/sys1/getSoftwareSystemClusterRepresentations',
            'POST /comparison/expert-id/cr1-edited',
            'GET /softwareSystems/sys1/getIdToEntity',
        ]));
        expect(backend.bodyOf('POST /comparison/expert-id/cr1-edited')).toBeUndefined();
        // U19: the comparison reports itself in upload wording
        expect(screen.getByText('Upload completed successfully.')).toBeInTheDocument();
        expect(sectionTitles()).toEqual(
            ['MojoFM', 'Entity Pairs', 'False Pairs', 'Purity Results', 'Statistics', 'Decomposition Differences']);
    });

    it('says when the comparison fails, and shows no results', async () => {
        backend.on('POST /comparison/expert-id/cr1-edited', reply(400));
        const { user } = renderAt('/comparisonTool');

        await choose(user, 'Software System', 'ldod');
        await waitFor(() => expect(backend.sent()).toContain('GET /softwareSystems/sys1/getSoftwareSystemClusterRepresentations'));
        await choose(user, 'Source of Truth', 'expert');
        await choose(user, 'Compare to Cut', 'cr1');
        await user.click(screen.getByRole('button', { name: 'Submit' }));

        expect(await screen.findByText('Upload failed.')).toBeInTheDocument();
        expect(sectionTitles()).toEqual([]);
    });

    it('shows the MoJoFM scores and the entity pair counts', async () => {
        const { user } = renderAt('/comparisonTool');
        await compare(user);

        expect(cells(await openSection(user, 'MojoFM'))).toEqual([
            'Accuracy', 'Precision', 'Recall', 'Specificity', 'F-score',
            '0.5', '0.33', '0.5', '0.5', '0.4',
            'Mojo Common Entities', 'Mojo Biggest Cluster', 'Mojo New Cluster', 'Mojo Singletons',
            '75', '50', '50', '25',
        ]);
        expect(cells(await openSection(user, 'Entity Pairs'))).toEqual([
            'True Positives', 'True Negatives', 'False Positives', 'False Negatives', '1', '2', '2', '1',
        ]);
    });

    it('lists the false pairs with each entity\'s cluster in either cut, searchable', async () => {
        const { user } = renderAt('/comparisonTool');
        await compare(user);

        const region = await openSection(user, 'False Pairs');
        const table = within(region).getByRole('table');
        // renderAt translates an entity id as itself
        expect(tableRows(table)).toEqual([
            ['Entity 1', 'expert', 'cr1', '', 'Entity 2', 'expert', 'cr1'],
            ['1', 'A', 'A', '', '2', 'A', 'C'],
            ['2', 'A', 'C', '', '3', 'B', 'C'],
        ]);

        await user.type(within(region).getByRole('textbox'), 'B');
        await waitFor(() => expect(tableRows(table).slice(1)).toEqual([['2', 'A', 'C', '', '3', 'B', 'C']]));
    });

    it('shows the purity of each cluster of the compared cut against its expert cluster', async () => {
        const { user } = renderAt('/comparisonTool');
        await compare(user);

        const region = await openSection(user, 'Purity Results');
        expect(within(region).getByText('Overall Cluster Purity: 0.75')).toBeInTheDocument();
        expect(cells(region).slice(1)).toEqual([
            'Cluster', 'Purity', 'Mapped to Expert Cluster', 'Entities in Proposed Cluster', 'Entities in Expert Cluster', 'Entities in Common',
            'C', '0.67', 'B', 'Book, Reader, Shelf', 'Reader, Shelf', 'Reader, Shelf',
            'A', '1.00', 'A', 'Author', 'Author, Book', 'Author',
        ]);
    });

    it('compares the cuts\' cluster sizes and metrics side by side', async () => {
        const { user } = renderAt('/comparisonTool');
        await compare(user);

        expect(cells(await openSection(user, 'Statistics'))).toEqual([
            'Property', 'expert', 'cr1',
            'Largest Cluster Size:', '2', '3',
            // U2: the first cut's smallest size is seeded with the second cut's first
            // cluster (DefaultComparisonTool's "Smallest Cluster Size" reduce), so expert
            // shows 1 where its smallest is 2.
            'Smallest Cluster Size:', '1', '1',
            'Number of Singleton Clusters:', '0', '1',
            'Cohesion:', '0.8', '0.5',
            'Coupling:', '0.2', '0.3',
            'Silhouette Score:', 'Not Present', '0.1',
        ]);
    });

    it('lists, per cluster, the entities both cuts keep together and those that moved', async () => {
        const { user } = renderAt('/comparisonTool');
        await compare(user);

        const region = await openSection(user, 'Decomposition Differences');
        expect(within(region).getAllByRole('button').map(b => [b.textContent, b.getAttribute('aria-disabled') === 'true']))
            .toEqual([['A', false], ['B does not exist in cr1', true], ['C does not exist in expert', true]]);

        const cluster = await openSection(user, 'A', region);
        expect(within(cluster).getAllByRole('list').map(list => within(list).getAllByRole('listitem').map(i => i.textContent)))
            .toEqual([
                ['Entities Belonging to the Same Cluster in Both Decompositions', 'Author'],
                ["Entities Missing From the Second Decomposition's Clusters", 'Book (belong to C)'],
            ]);
    });
});

// The titles of the closed accordion sections. The software system and cut pickers are
// closed dropdown buttons too, titled by their prompt or by the choice made, so
// those texts are left out.
function sectionTitles() {
    return screen.queryAllByRole('button', { expanded: false }).map(b => b.textContent)
        .filter(t => !['Select Software System', 'Select Cut', 'ldod', 'expert', 'cr1'].includes(t));
}

// The texts of the innermost elements of a region: the cells of its grids.
function cells(region) {
    return [...region.querySelectorAll('*')]
        .filter(el => el.children.length === 0 && el.textContent.trim() !== '')
        .map(el => el.textContent.trim());
}

// Opens an accordion section by its title and returns its (unnamed) region.
async function openSection(user, title, container = screen) {
    const summary = (container === screen ? screen : within(container)).getByRole('button', { name: title });
    await user.click(summary);
    return within(summary.parentElement).getAllByRole('region')[0];
}
