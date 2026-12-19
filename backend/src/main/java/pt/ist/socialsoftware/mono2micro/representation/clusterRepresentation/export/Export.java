package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import pt.ist.socialsoftware.mono2micro.feature.VariableFeature;

/**
 * A way to write a cluster representation out for a tool downstream, such as Context Mapper. Each one is a variable feature of
 * {@link ExportFamily}, named by its {@code @JsonTypeName}, that declares what it needs of the cluster representation, so
 * {@code GET /representations/{id}/exports/available} lists it offered or withheld (D-019 point 6, D-051).
 *
 * <p>The feature model has no leaf for exporting (O-13), so the family claims no model group.
 */
public abstract class Export implements VariableFeature {
}
