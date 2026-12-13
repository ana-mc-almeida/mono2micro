package pt.ist.socialsoftware.mono2micro.representation.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public interface RepresentationRepository extends MongoRepository<Representation, String> {
	List<Representation> findBySoftwareSystemId(String softwareSystemId);

	// FIXME (ticket 36): monolith representations only, though typed Representation, as is monolithRepresentations; they follow
	// SoftwareSystemService.getRepresentations if ticket 36 retypes it
	/**
	 * The software system's monolith representations: all its representations but the cluster representations, which are listed by their
	 * Similarity.
	 */
	default List<Representation> findMonolithRepresentationsBySoftwareSystemId(String softwareSystemId) {
		return monolithRepresentations(findBySoftwareSystemId(softwareSystemId));
	}

	/** The kinds of the software system's monolith representations. It holds at most one representation of each. */
	default Set<String> findMonolithKindsBySoftwareSystemId(String softwareSystemId) {
		return monolithKinds(findBySoftwareSystemId(softwareSystemId));
	}

	/** The kinds of those of {@code representations} that are monolith representations. */
	static Set<String> monolithKinds(List<Representation> representations) {
		return monolithRepresentations(representations).stream().map(Representation::getType).collect(Collectors.toSet());
	}

	/** Those of {@code representations} that are monolith representations. */
	static List<Representation> monolithRepresentations(List<Representation> representations) {
		return representations.stream().filter(MonolithRepresentation.class::isInstance).collect(Collectors.toList());
	}

	/** A kind is the class's constant, not a stored field, so the filter runs here rather than in the query. */
	default Optional<Representation> findBySoftwareSystemIdAndType(String softwareSystemId, String type) {
		return ofType(findBySoftwareSystemId(softwareSystemId), type);
	}

	/** The one representation of the given kind; a software system holds at most one per kind. */
	static Optional<Representation> ofType(List<Representation> representations, String type) {
		return representations.stream()
				.filter(representation -> representation.getType().equals(type))
				.findFirst();
	}

	default Representation getById(String id) {
		return findById(id).orElseThrow(() -> new RuntimeException("No representation " + id + " found."));
	}
}
