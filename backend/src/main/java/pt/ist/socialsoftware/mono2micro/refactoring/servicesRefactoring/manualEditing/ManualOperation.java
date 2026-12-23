package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.DBRef;
import pt.ist.socialsoftware.mono2micro.feature.Requirement;
import pt.ist.socialsoftware.mono2micro.feature.Requires;
import pt.ist.socialsoftware.mono2micro.feature.VariableFeature;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.Operation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityService;

import java.util.Collections;
import java.util.List;

/**
 * An architect's edit of a cluster representation, such as a merge or a rename (D-010, D-016). It reads one cluster representation and produces a
 * new one, leaving its input unchanged, so undoing it is making its input current again.
 *
 * <p>Each one is a variable feature of {@link ManualOperationFamily} and registers itself: its {@code @JsonTypeName} is its name, its JSON type
 * and the {@code type} of the request that runs it, so a new manual operation needs no endpoint of its own. Its code is in its handlers (D-014).
 *
 * <p>The input, the undone flag and the chain's root are the editing chain's, never a request's, so JSON ignores them.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
public abstract class ManualOperation extends Operation implements VariableFeature {
	/** The cluster representation it edited. Eager, as an abstract type (D-024). */
	@DBRef
	@JsonIgnore
	private ClusterRepresentation input;
	/**
	 * Set by undo and cleared by redo, through {@code ChainEditRepository.setUndone}, which writes it without loading the operation (ticket 34).
	 * Only an edit can be undone: an algorithm's output and a snapshot are each a chain's root.
	 */
	@JsonIgnore
	private boolean undone;
	/**
	 * The id of its chain's root, set once, when the editing chain saves it, and never changed. A lookup reads a chain's edits by it, so it is
	 * indexed (ticket 34, D-053).
	 */
	@Indexed
	@JsonIgnore
	private String chainRootId;

	public ClusterRepresentation getInput() {
		return input;
	}

	/** Set only by the editing chain, which is in a package of its own (D-039); {@code ChainLinkSettersTest} checks that nothing else calls it (D-040). */
	public void setInput(ClusterRepresentation input) {
		this.input = input;
	}

	public boolean isUndone() {
		return undone;
	}

	public String getChainRootId() {
		return chainRootId;
	}

	/** Set only by the editing chain, which is in a package of its own (D-039); {@code ChainLinkSettersTest} checks that nothing else calls it (D-040). */
	public void setChainRootId(String chainRootId) {
		this.chainRootId = chainRootId;
	}

	/** Its name, which is also its {@code @JsonTypeName}. */
	public abstract String getOperationType();

	/**
	 * What its input must be: a cluster representation of a kind its handlers run on (D-019 point 3: input kind only). Every manual operation has
	 * a handler for {@link PartitionsClusterRepresentation}, the one kind there is; an operation that runs on another kind declares so.
	 */
	@Override
	public List<Requirement> requirements() {
		return Collections.singletonList(Requires.of(PartitionsClusterRepresentation.class));
	}

	/**
	 * A copy of {@code input} with this edit applied: the same name and Similarity, its information blocks copied, and its functionalities and
	 * redesigns copied with new ids, less those the edit drops. {@code input} is left unchanged.
	 *
	 * <p>It saves the copied functionalities and redesigns, but not the output: the editing chain does. If the edit fails, it deletes what it
	 * copied, and the failure propagates. That covers {@code java.lang.Error} too, which {@code ClusterRepresentation.getCluster} throws for a
	 * cluster that does not exist.
	 */
	public ClusterRepresentation apply(ClusterRepresentation input, GridFsService gridFsService, FunctionalityService functionalityService) throws Exception {
		ClusterRepresentation output = input.copy(functionalityService);
		boolean edited = false;
		try {
			ManualOperationHandlers.scanned().apply(this, output, functionalityService);
			edited = true;
		} finally {
			if (!edited)
				output.deleteProperties(gridFsService, functionalityService);
		}
		return output;
	}
}
