package pt.ist.socialsoftware.mono2micro.operation.characterization;

import org.springframework.test.util.ReflectionTestUtils;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.history.repository.HistoryRepository;
import pt.ist.socialsoftware.mono2micro.history.service.HistoryService;
import pt.ist.socialsoftware.mono2micro.operation.formCluster.FormClusterOperation;
import pt.ist.socialsoftware.mono2micro.operation.merge.MergeOperation;
import pt.ist.socialsoftware.mono2micro.operation.rename.RenameOperation;
import pt.ist.socialsoftware.mono2micro.operation.split.SplitOperation;
import pt.ist.socialsoftware.mono2micro.operation.transfer.TransferOperation;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The architect's side of a manual edit: the five operation requests, undo, redo, and where the
 * history stands, issued the way the REST controllers issue them.
 *
 * <p>Each request is the base {@code *Operation} a controller binds from JSON, handed to the
 * same {@code ClusterRepresentationService} method the controller calls; undo and redo go through the
 * real {@code HistoryService}. Only the two repositories are mocks: {@code getById} returns the
 * cluster representation under test and every {@code save} does nothing. So a test written against this
 * says what an edit does to a cluster representation and never which class did it.
 *
 * <p>That is the point. Tickets 05, 11 and 12 replace the code behind these calls (the
 * double dispatch, then the whole {@code History}), and the tests built on this are how they show
 * nothing changed. When the entry points move, this class is the one place to follow them.
 */
final class ManualEditing {

	/** The id every request addresses. */
	static final String CLUSTER_REPRESENTATION_ID = "cluster-representation-under-test";

	private final ClusterRepresentation clusterRepresentation;
	private final ClusterRepresentationService clusterRepresentationService = new ClusterRepresentationService();
	private final HistoryService historyService = new HistoryService();

	ManualEditing(ClusterRepresentation clusterRepresentation) {
		this.clusterRepresentation = clusterRepresentation;

		ClusterRepresentationRepository clusterRepresentationRepository = mock(ClusterRepresentationRepository.class);
		when(clusterRepresentationRepository.getById(CLUSTER_REPRESENTATION_ID)).thenReturn(clusterRepresentation);
		HistoryRepository historyRepository = mock(HistoryRepository.class);

		ReflectionTestUtils.setField(historyService, "clusterRepresentationRepository", clusterRepresentationRepository);
		ReflectionTestUtils.setField(historyService, "historyRepository", historyRepository);
		ReflectionTestUtils.setField(clusterRepresentationService, "clusterRepresentationRepository", clusterRepresentationRepository);
		ReflectionTestUtils.setField(clusterRepresentationService, "historyService", historyService);
	}

	ManualEditing merge(String cluster1, String cluster2, String newName) {
		MergeOperation request = new MergeOperation();
		request.setCluster1Name(cluster1);
		request.setCluster2Name(cluster2);
		request.setNewName(newName);
		clusterRepresentationService.applyOperation(CLUSTER_REPRESENTATION_ID, request);
		return this;
	}

	/** {@code entities} is the comma-separated ID list the request carries, e.g. {@code "1,2"}. */
	ManualEditing split(String originalCluster, String newCluster, String entities) {
		SplitOperation request = new SplitOperation();
		request.setOriginalCluster(originalCluster);
		request.setNewCluster(newCluster);
		request.setEntities(entities);
		clusterRepresentationService.applyOperation(CLUSTER_REPRESENTATION_ID, request);
		return this;
	}

	/** {@code entities} is the comma-separated ID list the request carries, e.g. {@code "1,2"}. */
	ManualEditing transfer(String fromCluster, String toCluster, String entities) {
		TransferOperation request = new TransferOperation();
		request.setFromCluster(fromCluster);
		request.setToCluster(toCluster);
		request.setEntities(entities);
		clusterRepresentationService.applyOperation(CLUSTER_REPRESENTATION_ID, request);
		return this;
	}

	ManualEditing rename(String clusterName, String newClusterName) {
		RenameOperation request = new RenameOperation();
		request.setClusterName(clusterName);
		request.setNewClusterName(newClusterName);
		clusterRepresentationService.applyOperation(CLUSTER_REPRESENTATION_ID, request);
		return this;
	}

	/** {@code entities} maps each source cluster to the entity IDs taken from it. */
	ManualEditing formCluster(String newCluster, Map<String, List<Short>> entities) {
		FormClusterOperation request = new FormClusterOperation();
		request.setNewCluster(newCluster);
		request.setEntities(entities);
		clusterRepresentationService.applyOperation(CLUSTER_REPRESENTATION_ID, request);
		return this;
	}

	ManualEditing undo() {
		historyService.undoOperation(clusterRepresentation);
		return this;
	}

	ManualEditing redo() {
		historyService.redoOperation(clusterRepresentation);
		return this;
	}

	/** How many edits are applied: 0 before the first, and after undoing them all. */
	long position() {
		return clusterRepresentation.getHistory().getCurrentHistoryOperationDepth();
	}

	/** How many edits can be reached by redo from the start, the applied ones included. */
	int reachable() {
		return clusterRepresentation.getHistory().getMaxHistoryDepth();
	}

	boolean canUndo() {
		return historyService.canUndoRedo(clusterRepresentation).get("undo");
	}

	boolean canRedo() {
		return historyService.canUndoRedo(clusterRepresentation).get("redo");
	}
}
