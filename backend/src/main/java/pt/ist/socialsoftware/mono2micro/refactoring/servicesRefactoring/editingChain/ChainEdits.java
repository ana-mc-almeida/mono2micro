package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** The edits of one or more editing chains, walked in memory (ticket 34). */
final class ChainEdits {

	private final Map<String, ChainEdit> byInput = new HashMap<>();
	private final Map<String, ChainEdit> byOutput = new HashMap<>();

	/**
	 * @throws IllegalStateException
	 * if two edits share an input or an output: a position has at most one edit made from it (D-016), and at most one that produced it
	 */
	ChainEdits(Collection<ChainEdit> edits) {
		for (ChainEdit edit : edits) {
			if (byInput.putIfAbsent(edit.getInputId(), edit) != null)
				throw new IllegalStateException("Two edits were made from " + edit.getInputId());
			if (byOutput.putIfAbsent(edit.getOutputId(), edit) != null)
				throw new IllegalStateException("Two edits produced " + edit.getOutputId());
		}
	}

	/** The edit that produced the representation, if one did. */
	Optional<ChainEdit> producerOf(String representationId) {
		return Optional.ofNullable(byOutput.get(representationId));
	}

	/** The edit made from the representation, if one was: there is at most one (D-016). */
	Optional<ChainEdit> editFrom(String representationId) {
		return Optional.ofNullable(byInput.get(representationId));
	}

	/** The edit made from the representation, if one was and it is undone: the one redo makes live again. */
	Optional<ChainEdit> undoneFrom(String representationId) {
		return editFrom(representationId).filter(ChainEdit::isUndone);
	}

	/** The root of the chain the representation belongs to: the position no edit produced, reached by walking back. */
	String rootOf(String representationId) {
		String position = representationId;
		for (Optional<ChainEdit> producer = producerOf(position); producer.isPresent(); producer = producerOf(position))
			position = producer.get().getInputId();
		return position;
	}

	/** The current position of the chain the representation belongs to: from its root, the end of the edits that are not undone. */
	String currentPosition(String representationId) {
		String position = rootOf(representationId);
		for (Optional<ChainEdit> live = liveFrom(position); live.isPresent(); live = liveFrom(position))
			position = live.get().getOutputId();
		return position;
	}

	private Optional<ChainEdit> liveFrom(String representationId) {
		return editFrom(representationId).filter(edit -> !edit.isUndone());
	}
}
