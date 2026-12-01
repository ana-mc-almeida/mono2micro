package pt.ist.socialsoftware.mono2micro.history.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.history.domain.History;
import pt.ist.socialsoftware.mono2micro.history.repository.HistoryRepository;
import pt.ist.socialsoftware.mono2micro.operation.Operation;

import java.util.HashMap;
import java.util.Map;

@Service
public class HistoryService {

	@Autowired
	ClusterRepresentationRepository clusterRepresentationRepository;

	@Autowired
	HistoryRepository historyRepository;

	public void saveHistory(History operations) {
		historyRepository.save(operations);
	}

	public void deleteHistory(History history) {
		history.deleteProperties();
		historyRepository.deleteById(history.getId());
	}

	public void undoOperation(ClusterRepresentation clusterRepresentation) {
		History history = clusterRepresentation.getHistory();
		if (history.getCurrentHistoryOperationDepth() == 0)
			throw new RuntimeException("No more operations to undo");

		Operation operation = history.getCurrentHistoryOperation();
		operation.undo(clusterRepresentation);

		history.decrementCurrentHistoryDepth();

		historyRepository.save(history);
		clusterRepresentationRepository.save(clusterRepresentation);
	}

	public void redoOperation(ClusterRepresentation clusterRepresentation) {
		History history = clusterRepresentation.getHistory();
		if (history.getCurrentHistoryOperationDepth() == history.getMaxHistoryDepth())
			throw new RuntimeException("No more operations to redo");
		history.incrementCurrentHistoryDepth();

		Operation operation = history.getCurrentHistoryOperation();
		operation.redo(clusterRepresentation);

		historyRepository.save(history);
		clusterRepresentationRepository.save(clusterRepresentation);
	}

	public Map<String, Boolean> canUndoRedo(ClusterRepresentation clusterRepresentation) {
		History history = clusterRepresentation.getHistory();
		Map<String, Boolean> canUndoRedo = new HashMap<>();
		if (history.getMaxHistoryDepth() == history.getCurrentHistoryOperationDepth())
			canUndoRedo.put("redo", false);
		else canUndoRedo.put("redo", true);
		if (history.getCurrentHistoryOperationDepth() == 0)
			canUndoRedo.put("undo", false);
		else canUndoRedo.put("undo", true);
		return canUndoRedo;
	}
}
