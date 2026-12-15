package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import org.junit.jupiter.api.Test;
import pt.ist.socialsoftware.mono2micro.feature.FeatureFamilies;
import pt.ist.socialsoftware.mono2micro.feature.FeatureId;

import static org.assertj.core.api.Assertions.assertThat;

/** The exports are a family of their own (D-051), so the boot check finds every one claimed. No export is ever present. */
public class ExportFamilyTest {

	@Test
	public void everyExportIsAFeatureOfTheFamily() {
		assertThat(FeatureFamilies.scanned().familyWithMemberType(Export.class)).hasValueSatisfying(family -> assertThat(family.features())
				.extracting(FeatureId::getName)
				.containsExactly(ContextMapperExport.CONTEXT_MAPPER));
	}
}
