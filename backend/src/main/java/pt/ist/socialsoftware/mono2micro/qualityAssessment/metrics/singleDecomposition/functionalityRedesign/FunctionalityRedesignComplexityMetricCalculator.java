package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition.functionalityRedesign;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.Cluster;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.representationInformation.AccessesInformation;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.FunctionalityType;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.LocalTransactionTypes;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.Functionality;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.FunctionalityRedesign;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.domain.LocalTransaction;
import pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring.dto.AccessDto;
import pt.ist.socialsoftware.mono2micro.utils.Utils;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

public class FunctionalityRedesignComplexityMetricCalculator extends FunctionalityRedesignMetricCalculator {
	public static final String FUNCTIONALITY_COMPLEXITY = "Functionality Complexity";

	GridFsService gridFsService;

	@Override
	public String getType() {
		return FUNCTIONALITY_COMPLEXITY;
	}

	public FunctionalityRedesignComplexityMetricCalculator(GridFsService gridFsService) {
		this.gridFsService = gridFsService;
	}

	@Override
	public Integer calculateMetric(ClusterRepresentation clusterRepresentation, AccessesInformation accessesInformation, Functionality functionality,
			FunctionalityRedesign functionalityRedesign)
			throws IOException {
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
						value++;

					// Functionality complexity cost of read
					if (mode != 2) { // 2 -> W - we want all the reads
						for (Functionality otherFunctionality : accessesInformation.getFunctionalities().values()) {
							if (!otherFunctionality.getName().equals(functionality.getName()) &&
									otherFunctionality.containsEntity(entity) &&
									functionalitiesClusters.get(otherFunctionality.getName()).size() > 1) {

								if (otherFunctionality.getFunctionalityRedesigns().size() == 1 &&
										otherFunctionality.getEntities().get(entity) >= 2)
									value++;
								else if (otherFunctionality.getFunctionalityRedesigns().size() > 1 &&
										getFunctionalityRedesignUsedForMetrics(otherFunctionality).semanticLockEntities().contains(entity))
									value++;
							}
						}
					}
				}
			}
		}
		return value;
	}

	public FunctionalityRedesign getFunctionalityRedesignUsedForMetrics(Functionality functionality) throws IOException {
		ObjectReader reader = new ObjectMapper().readerFor(FunctionalityRedesign.class);
		return reader
				.readValue(gridFsService.getFile(functionality.getFunctionalityRedesignFileName(functionality.getFunctionalityRedesignNameUsedForMetrics())));
	}
}
