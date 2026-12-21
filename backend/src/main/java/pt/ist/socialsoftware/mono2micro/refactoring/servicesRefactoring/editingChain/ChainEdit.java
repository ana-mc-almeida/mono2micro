package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain;

/**
 * A manual operation as the editing chain walks it: its id, the ids of its input and output, and whether it is undone. It is read without the
 * cluster representations its references point to, so walking a chain loads none of them (ticket 34).
 */
public final class ChainEdit {
	private final String operationId;
	private final String inputId;
	private final String outputId;
	private final boolean undone;

	public ChainEdit(String operationId, String inputId, String outputId, boolean undone) {
		this.operationId = operationId;
		this.inputId = inputId;
		this.outputId = outputId;
		this.undone = undone;
	}

	public String getOperationId() {
		return operationId;
	}

	public String getInputId() {
		return inputId;
	}

	public String getOutputId() {
		return outputId;
	}

	public boolean isUndone() {
		return undone;
	}
}
