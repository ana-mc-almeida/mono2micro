package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.mongodb.core.mapping.DBRef;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

/**
 * A copy of an editing chain's current position, as the Snapshot button takes it: its clusters, functionalities, redesigns and graph layout, under
 * the name "{@code <name> SNAPSHOT}". The editing chain copies its metrics record too (D-041). The copy is the root of a chain of its own.
 *
 * <p>It is not a {@code ManualOperation}: it edits nothing, and a manual operation's output continues its input's chain, where one input has at
 * most one edit. Nor is it a variable feature: nothing gates it, so no derivation record lists it.
 */
public class SnapshotOperation extends Operation {
	/**
	 * The cluster representation it copied. Not named {@code input}, which is an edit's: a snapshot edits nothing and keeps no chain root, so the
	 * editing chain never walks it (D-053). Eager, as an abstract type (D-024).
	 */
	@DBRef
	@JsonIgnore
	private ClusterRepresentation original;

	public ClusterRepresentation getOriginal() {
		return original;
	}

	/** Set only by the editing chain, which is in a package of its own (D-039); {@code ChainLinkSettersTest} checks that nothing else calls it (D-040). */
	public void setOriginal(ClusterRepresentation original) {
		this.original = original;
	}

	/**
	 * A copy of {@code original} named "{@code <name> SNAPSHOT}", with its graph layout. As an edit does, it saves the copied functionalities and
	 * redesigns but not the copy: the editing chain does, under a name its Similarity's other cluster representations do not use.
	 */
	public ClusterRepresentation apply(ClusterRepresentation original, FunctionalityService functionalityService) throws Exception {
		ClusterRepresentation copy = original.copy(functionalityService);
		copy.setName(original.getName() + " SNAPSHOT");
		copy.setGraphLayout(original.getGraphLayout());
		return copy;
	}
}
