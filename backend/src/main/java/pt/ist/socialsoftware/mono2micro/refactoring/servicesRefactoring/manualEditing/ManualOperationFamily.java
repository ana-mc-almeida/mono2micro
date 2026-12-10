package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing;

import pt.ist.socialsoftware.mono2micro.feature.FeatureFamily;

/**
 * The manual operations, as a family so the boot check finds every one claimed (D-025 point 7). No manual operation is ever present: it is
 * offered, never collected or given as input, so nothing requires one.
 */
public class ManualOperationFamily extends FeatureFamily<ManualOperation> {

	public ManualOperationFamily() {
		super("manual operation", ManualOperation.class);
	}
}
