package pt.ist.socialsoftware.mono2micro.representation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.bson.types.ObjectId;
import org.json.JSONException;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;
import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;

import java.util.*;
import java.util.stream.Collectors;

/**
 * A representation of a software system: of its monolith, a {@link MonolithRepresentation}, or of candidate microservices, a cluster
 * representation. They are the model's two Types (D-042).
 */
@Document("representation")
public abstract class Representation {
	@Id
	protected String id = new ObjectId().toHexString();
	protected String name;

	@DBRef(lazy = true)
	protected SoftwareSystem softwareSystem;

	@JsonIgnore
	public abstract String getType();

	/**
	 * Every unit in this representation's file that a profile can select (D-017), or null when no profile can scope this
	 * representation. Units are the representation's own elements, by name, such as an Accesses representation's
	 * functionalities or a Structure representation's entities.
	 *
	 * <p>A null here is not a Similarity's null profile, which means every unit. Units are not Granularity elements in
	 * general: Structure clusters the entities a profile selects, but Accesses clusters entities while its profile's
	 * functionalities only scope the traces the similarity matrix is built from.
	 */
	public Set<String> readUnits(byte[] representationFile) throws JSONException {
		return null;
	}

	/**
	 * The inputs this representation brings to an export's availability context, in order: itself (D-052 point 4). The editing chain does not
	 * use it: it passes its own input.
	 */
	public List<Object> exportInputs() {
		return Collections.singletonList(this);
	}

	/**
	 * The representation of the given kind among those a Similarity or a recommendation reads. They hold one of each kind their Similarity kind
	 * requires (D-016), so whatever computes a Similarity or sets up its cluster representations finds its input here, with no query.
	 *
	 * @throws IllegalStateException
	 * if there is none: the Similarity kind does not require a representation that something reads for it
	 */
	public static <R extends Representation> R ofKind(Class<R> kind, List<? extends Representation> representations) {
		return representations.stream().filter(kind::isInstance).map(kind::cast).findFirst()
				.orElseThrow(() -> new IllegalStateException("No " + kind.getSimpleName() + " among the representations read: the Similarity kind "
						+ "does not require it."));
	}

	/**
	 * The software system of the representations a Similarity or a recommendation reads: neither stores one of its own (D-016). It is
	 * checked when one is created, so a later read can take the first representation's.
	 *
	 * @throws IllegalStateException
	 * if there are none, or they belong to more than one software system, which only broken data or a bug can give: every Similarity kind
	 * reads the representations its family shares, and they are looked up in one software system
	 */
	public static SoftwareSystem softwareSystemOf(List<? extends Representation> representations) {
		if (representations == null || representations.isEmpty())
			throw new IllegalStateException("A Similarity or a recommendation with no representations has no software system.");
		Set<String> softwareSystemIds = representations.stream()
				.map(representation -> representation.getSoftwareSystem() == null ? null : representation.getSoftwareSystem().getId())
				.collect(Collectors.toCollection(LinkedHashSet::new));
		if (softwareSystemIds.size() > 1)
			throw new IllegalStateException("The representations belong to more than one software system: " + softwareSystemIds + ".");
		return representations.get(0).getSoftwareSystem();
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public SoftwareSystem getSoftwareSystem() {
		return softwareSystem;
	}

	public void setSoftwareSystem(SoftwareSystem softwareSystem) {
		this.softwareSystem = softwareSystem;
	}
}
