package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.feature.FeatureFamilies;
import pt.ist.socialsoftware.mono2micro.feature.FeatureId;
import pt.ist.socialsoftware.mono2micro.operation.formCluster.FormClusterOperation;
import pt.ist.socialsoftware.mono2micro.operation.merge.MergeOperation;
import pt.ist.socialsoftware.mono2micro.operation.rename.RenameOperation;
import pt.ist.socialsoftware.mono2micro.operation.split.SplitOperation;
import pt.ist.socialsoftware.mono2micro.operation.transfer.TransferOperation;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The manual operations are a family (D-025), so the boot check finds every one claimed. No manual operation is ever present, and the snapshot is
 * not one of them: nothing gates it, so no record lists it.
 */
public class ManualOperationFamilyTest {

	@Test
	public void everyManualOperationIsAFeatureOfTheFamily() {
		assertThat(FeatureFamilies.scanned().familyWithMemberType(ManualOperation.class)).hasValueSatisfying(family -> assertThat(family.features())
				.extracting(FeatureId::getName)
				.containsExactlyInAnyOrder(FormClusterOperation.FORM_CLUSTER_OPERATION, MergeOperation.MERGE_OPERATION, RenameOperation.RENAME_OPERATION,
						SplitOperation.SPLIT_OPERATION, TransferOperation.TRANSFER_OPERATION));
	}
}
