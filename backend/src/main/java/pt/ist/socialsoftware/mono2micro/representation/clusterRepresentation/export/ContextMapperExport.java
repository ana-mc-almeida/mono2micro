package pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.export;

import com.fasterxml.jackson.annotation.JsonTypeName;
import pt.ist.socialsoftware.mono2micro.feature.Requirement;
import pt.ist.socialsoftware.mono2micro.feature.Requires;
import pt.ist.socialsoftware.mono2micro.representation.analytical.StructureRepresentation;
import pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge.similarity.kind.kinds.StructureKind;

import java.util.Arrays;
import java.util.List;

/**
 * The export to Context Mapper: {@code m2m_decomposition.json}, with the clusters, the software system's Structure representation and the saga
 * refactorization, which Context Mapper's discovery library turns into a CML model ({@link ContextMapperContractBuilder}).
 *
 * <p>It requires the Structure Similarity kind as input, which is when the frontend showed its button: only that kind gives a cluster
 * representation a Structure information block. It also requires the Structure representation, whose entities the contract reads: the kind
 * required it when the Similarity was made, but it can be deleted since (D-051). The saga refactorization is not a requirement: the tool never
 * gated on it, and a missing one is the download's missing file.
 */
@JsonTypeName(ContextMapperExport.CONTEXT_MAPPER)
public class ContextMapperExport extends Export {
	public static final String CONTEXT_MAPPER = "Context Mapper";

	@Override
	public List<Requirement> requirements() {
		return Arrays.asList(Requires.of(StructureKind.class), Requires.of(StructureRepresentation.class));
	}
}
