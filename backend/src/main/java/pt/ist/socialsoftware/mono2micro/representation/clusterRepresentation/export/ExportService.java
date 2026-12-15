package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pt.ist.socialsoftware.mono2micro.feature.AvailabilityCheck;
import pt.ist.socialsoftware.mono2micro.feature.AvailabilityContext;
import pt.ist.socialsoftware.mono2micro.feature.DerivationRecord;
import pt.ist.socialsoftware.mono2micro.feature.FeatureFamilies;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.representation.repository.RepresentationRepository;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

/** Which exports a representation offers (D-019 point 6, D-051). */
@Service
public class ExportService {
	@Autowired
	RepresentationRepository representationRepository;

	/** Every export, offered or withheld for the representation as input, with what each failed: the derivation record (D-013). */
	public DerivationRecord getAvailableExports(String representationId) {
		return AvailabilityCheck.derive(SelfRegistration.prototypes(Export.class).values(), contextOf(representationRepository.getById(representationId)));
	}

	/**
	 * The software system's context with the representation as input and, for a cluster representation, the Similarity it was clustered from,
	 * whose kind the Similarity-kind family answers with.
	 */
	private AvailabilityContext contextOf(Representation representation) {
		AvailabilityContext context = FeatureFamilies.scanned()
				.contextFor(representationRepository.findBySoftwareSystemId(representation.getSoftwareSystem().getId()))
				.withInput(representation);
		return representation instanceof ClusterRepresentation ? context.withInput(((ClusterRepresentation) representation).getSimilarity()) : context;
	}
}
