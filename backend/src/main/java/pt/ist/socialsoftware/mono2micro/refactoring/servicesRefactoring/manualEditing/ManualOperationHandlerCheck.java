package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.ManualOperation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

/**
 * Stops the boot when some manual operation has no handler for some registered cluster representation kind, directly or by fallback (D-014), so the gap is
 * found when the application starts and not by a user's edit.
 */
@Component
public class ManualOperationHandlerCheck implements InitializingBean {

	@Override
	public void afterPropertiesSet() {
		ManualOperationHandlers.scanned().verify(SelfRegistration.types(ManualOperation.class), SelfRegistration.types(ClusterRepresentation.class));
	}
}
