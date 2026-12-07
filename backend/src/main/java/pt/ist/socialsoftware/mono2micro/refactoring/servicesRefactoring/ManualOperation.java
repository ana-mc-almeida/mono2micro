package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.mongodb.core.mapping.DBRef;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;

/**
 * An architect's edit of a cluster representation, such as a merge or a rename (D-010, D-016). It reads one cluster representation and produces a
 * new one, leaving its input unchanged, so undoing it is making its input current again.
 *
 * <p>The input is the editing chain's, never a request's, so JSON ignores it.
 */
public abstract class ManualOperation extends Operation {
	/** The cluster representation it edited. Eager, as an abstract type (D-024). */
	@DBRef
	@JsonIgnore
	private ClusterRepresentation input;

	public ClusterRepresentation getInput() {
		return input;
	}

	void setInput(ClusterRepresentation input) {
		this.input = input;
	}

	/**
	 * A copy of {@code input} with this edit applied: the same name and Similarity, its information blocks copied, and its functionalities and
	 * redesigns copied with new ids, less those the edit drops. {@code input} is left unchanged.
	 *
	 * <p>It saves the copied functionalities and redesigns, but not the output: the editing chain does. If the edit fails, it deletes what it
	 * copied, and the failure propagates. That covers {@code java.lang.Error} too, which {@code ClusterRepresentation.getCluster} throws for a
	 * cluster that does not exist.
	 */
	public ClusterRepresentation apply(ClusterRepresentation input) throws Exception {
		ClusterRepresentation output = input.copy();
		boolean edited = false;
		try {
			edit(output);
			edited = true;
		} finally {
			if (!edited)
				output.deleteProperties();
		}
		return output;
	}

	/** Applies this edit to {@code output} in place. {@code output} is a fresh copy that nothing else holds. */
	protected abstract void edit(ClusterRepresentation output);
}
