package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import java.util.Set;

/**
 * Brings files collected outside the tool into a software system: the model's _External_ (D-006, D-018). An importer registers itself by being a
 * Spring component (D-045), and {@link ExternalImportService} sends it every request whose kinds it reads, so a new importable kind never touches the entry.
 */
public interface ExternalImporter {

	/** The kinds of file this importer reads. No two importers read the same kind. */
	Set<String> kinds();

	/** Imports the request's files, each of the kind at the same position, into its software system. */
	void importFiles(ExternalImportRequest request) throws Exception;
}
