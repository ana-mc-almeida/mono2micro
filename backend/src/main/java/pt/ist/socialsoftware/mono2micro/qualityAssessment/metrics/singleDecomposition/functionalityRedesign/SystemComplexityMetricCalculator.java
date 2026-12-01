package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.functionalityRedesign;

import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityType;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.LocalTransactionTypes;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.FunctionalityRedesign;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.LocalTransaction;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.dto.AccessDto;
import pt.ist.socialsoftware.mono2micro.utils.Utils;

import java.util.Map;
import java.util.Set;

public class SystemComplexityMetricCalculator extends FunctionalityRedesignMetricCalculator {
	public static final String SYSTEM_COMPLEXITY = "System Complexity";

	@Override
	public String getType() {
		return SYSTEM_COMPLEXITY;
	}

	@Override
	public Integer calculateMetric(
			ClusterRepresentation clusterRepresentation,
			AccessesInformation accessesInformation,
			Functionality functionality,
			FunctionalityRedesign functionalityRedesign
	) {
		int value = 0;

		if (functionality.getType() != FunctionalityType.SAGA)
			return value;

		Map<String, Set<Cluster>> functionalitiesClusters = Utils.getFunctionalitiesClusters(
				clusterRepresentation.getEntityIDToClusterName(),
				clusterRepresentation.getClusters(),
				accessesInformation.getFunctionalities().values());

		for (int i = 0; i < functionalityRedesign.getRedesign().size(); i++) {
			LocalTransaction lt = functionalityRedesign.getRedesign().get(i);

			if (lt.getId() != 0) {
				for (AccessDto accessDto : lt.getClusterAccesses()) {
					short entity = accessDto.getEntityID();
					byte mode = accessDto.getMode();

					// Functionality complexity cost of write
					if (mode >= 2 && lt.getType() == LocalTransactionTypes.COMPENSATABLE) // 2 -> W, 3 -> RW
						for (Functionality otherFunctionality : accessesInformation.getFunctionalities().values())
						if (!otherFunctionality.getName().equals(functionality.getName()) &&
								otherFunctionality.containsEntity(entity) &&
								otherFunctionality.getEntities().get(entity) != 2 &&
								functionalitiesClusters.get(otherFunctionality.getName()).size() > 1)
							value++;
				}
			}
		}
		return value;
	}
}