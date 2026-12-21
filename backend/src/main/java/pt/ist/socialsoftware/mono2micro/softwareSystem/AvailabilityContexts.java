package pt.ist.socialsoftware.mono2micro.softwareSystem;

import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.feature.AvailabilityContext;
import pt.ist.socialsoftware.mono2micro.feature.FeatureFamilies;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;

/**
 * Where a software system's availability context is built (D-052): the scanned feature families asked about the system's representations,
 * then about each input. {@code feature/} imports no module (D-022), so it cannot read the representations itself.
 *
 * <p>Not a repository method: a context is neither a stored representation nor a stored software system, and a repository hands back its
 * own entities (D-052 point 2).
 */
@Service
public class AvailabilityContexts {
	private final RepresentationRepository representationRepository;

	public AvailabilityContexts(RepresentationRepository representationRepository) {
		this.representationRepository = representationRepository;
	}

	/** The context of the software system, with {@code inputs} added in order, each as {@link AvailabilityContext#withInput(Object)} adds it. */
	public AvailabilityContext contextOf(String softwareSystemId, Object... inputs) {
		AvailabilityContext context = FeatureFamilies.scanned().contextFor(representationRepository.findBySoftwareSystemId(softwareSystemId));
		for (Object input : inputs)
			context = context.withInput(input);
		return context;
	}
}
