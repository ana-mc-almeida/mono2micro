package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AccessesRepresentation.ACCESSES;
import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AuthorRepresentation.AUTHOR;
import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.CodeEmbeddingsRepresentation.CODE_EMBEDDINGS;
import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.CommitRepresentation.COMMIT;
import static pt.ist.socialsoftware.mono2micro.representation.analytical.domain.StructureRepresentation.STRUCTURE;
import static pt.ist.socialsoftware.mono2micro.representation.entityDictionary.EntityToIDRepresentation.ENTITY_TO_ID;
import static pt.ist.socialsoftware.mono2micro.representation.entityDictionary.IDToEntityRepresentation.ID_TO_ENTITY;

/**
 * The upload screen's groups: the representation kinds it asks for together. They group uploads only, and decide no feature's availability (D-019).
 * Their names are their own (D-042): the information blocks have the same names, but nothing ties the two.
 */
public final class UploadGroups {

	public static final String ACCESSES_BASED = "Accesses Based";
	public static final String REPOSITORY_BASED = "Repository Based";
	public static final String CODE_EMBEDDINGS_BASED = "Code Embeddings Based";
	public static final String STRUCTURE_BASED = "Structure Based";

	public static final Map<String, List<String>> GROUPS = Stream.of(
			new AbstractMap.SimpleImmutableEntry<>(ACCESSES_BASED, new ArrayList<>(Arrays.asList(ID_TO_ENTITY, ACCESSES))),
			new AbstractMap.SimpleImmutableEntry<>(REPOSITORY_BASED, new ArrayList<>(Arrays.asList(ID_TO_ENTITY, ACCESSES, AUTHOR, COMMIT))),
			new AbstractMap.SimpleImmutableEntry<>(CODE_EMBEDDINGS_BASED,
					new ArrayList<>(Arrays.asList(ID_TO_ENTITY, ENTITY_TO_ID, ACCESSES, CODE_EMBEDDINGS))),
			new AbstractMap.SimpleImmutableEntry<>(STRUCTURE_BASED, new ArrayList<>(Arrays.asList(ENTITY_TO_ID, ID_TO_ENTITY, ACCESSES, STRUCTURE)))
	).collect(Collectors.toMap(AbstractMap.SimpleImmutableEntry::getKey, AbstractMap.SimpleImmutableEntry::getValue));

	private UploadGroups() {
	}

	/** The groups whose every kind is among {@code kinds}. */
	public static List<String> satisfiedBy(Set<String> kinds) {
		return GROUPS.entrySet().stream()
				.filter(entry -> kinds.containsAll(entry.getValue()))
				.map(Map.Entry::getKey)
				.collect(Collectors.toList());
	}
}
