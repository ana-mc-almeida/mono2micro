package pt.ist.socialsoftware.mono2micro.representation;

import pt.ist.socialsoftware.mono2micro.feature.FeatureFamily;
import pt.ist.socialsoftware.mono2micro.feature.FeatureId;
import pt.ist.socialsoftware.mono2micro.representation.domain.MonolithRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The representation kinds, as features other features require (D-025). A kind has an id, its class, but is not a variable feature, because
 * nothing offers it: the architect collects it.
 *
 * <p>A kind is present in a software system when the system holds a {@link MonolithRepresentation} of it. A cluster representation makes no kind
 * present there, whether it was imported or produced. For an input, the family answers with the input's own kind, which is what a manual
 * operation requires.
 */
public class RepresentationKindFamily extends FeatureFamily<Representation> {

	public RepresentationKindFamily() {
		super("representation", Representation.class);
	}

	@Override
	public Set<FeatureId> presentInSystem(Collection<?> holdings) {
		return featuresAmong(holdings.stream()
				.filter(holding -> holding instanceof MonolithRepresentation)
				.collect(Collectors.toList()));
	}

	@Override
	public Set<FeatureId> presentInInput(Object input) {
		return featuresAmong(Collections.singleton(input));
	}
}
