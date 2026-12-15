package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import pt.ist.socialsoftware.mono2micro.feature.FeatureFamily;

/**
 * The exports, as a family so the boot check finds every one claimed (D-025 point 7, D-051). No export is ever present: it is offered, never
 * collected or given as input, so nothing requires one.
 */
public class ExportFamily extends FeatureFamily<Export> {

	public ExportFamily() {
		super("export", Export.class);
	}
}
