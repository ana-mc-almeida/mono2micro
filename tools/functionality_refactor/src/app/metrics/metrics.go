package metrics

import (
	"functionality_refactor/app/mono2micro"
	"strconv"
	"sync"

	"github.com/go-kit/kit/log"
)

const (
	ReadMode      = 1
	WriteMode     = 2
	ReadWriteMode = 3
	Compensatable = "COMPENSATABLE"
	Saga          = "SAGA"
	Query         = "QUERY"
)

var (
	mapMutex = sync.RWMutex{}
)

type MetricsHandler interface {
	CalculateClusterRepresentationMetrics(*mono2micro.ClusterRepresentation, *mono2micro.Functionality, *mono2micro.FunctionalityRedesign)
}

type DefaultHandler struct {
	logger log.Logger
}

func New(logger log.Logger) MetricsHandler {
	return &DefaultHandler{
		logger: log.With(logger, "module", "codebaseHandler"),
	}
}

func (svc *DefaultHandler) CalculateClusterRepresentationMetrics(
	clusterRepresentation *mono2micro.ClusterRepresentation, functionality *mono2micro.Functionality, redesign *mono2micro.FunctionalityRedesign,
) {
	var complexity float64
	var cohesion float64
	var coupling float64

	for _, functionality := range clusterRepresentation.Functionalities {
		svc.calculateFunctionalityComplexityAndDependencies(clusterRepresentation, functionality, redesign)
		svc.calculateRedesignComplexities(clusterRepresentation, functionality, redesign)
		complexity += functionality.Complexity
	}

	for _, cluster := range clusterRepresentation.Clusters {
		svc.calculateClusterComplexityAndCohesion(cluster)
		cohesion += cluster.Cohesion

		// svc.CalculateClusterCoupling(cluster)
		// coupling += cluster.Coupling
	}

	clusterInvocations := map[string]int{}
	for _, invocation := range redesign.Redesign {
		redesign.AccessesCount += len(invocation.ClusterAccesses)

		if len(invocation.ClusterAccesses) > 0 {
			redesign.InvocationsCount += 1
		}

		_, exists := clusterInvocations[invocation.ClusterName]
		if !exists {
			clusterInvocations[invocation.ClusterName] = 1
		} else {
			clusterInvocations[invocation.ClusterName] += 1
		}
	}

	for clusterName, count := range clusterInvocations {
		if count > 1 && clusterName != redesign.OrchestratorName {
			redesign.ClustersBesidesOrchestratorWithMultipleInvocations += 1
		}
	}

	clusterRepresentation.Complexity = complexity / float64(len(clusterRepresentation.Functionalities))
	clusterRepresentation.Cohesion = cohesion / float64(len(clusterRepresentation.Clusters))
	clusterRepresentation.Coupling = coupling / float64(len(clusterRepresentation.Clusters))
}

func (svc *DefaultHandler) calculateFunctionalityComplexityAndDependencies(
	clusterRepresentation *mono2micro.ClusterRepresentation, functionality *mono2micro.Functionality, redesign *mono2micro.FunctionalityRedesign,
) {
	if len(functionality.EntitiesPerCluster) <= 1 {
		functionality.Complexity = 0
		return
	}

	var complexity float64
	for idx, invocation := range redesign.Redesign {
		if invocation.ClusterName == "-1" {
			continue
		}

		cluster := clusterRepresentation.GetClusterFromID(invocation.ClusterName)
		for i := idx; i < len(redesign.Redesign); i++ {
			if len(redesign.GetInvocation(i).ClusterAccesses) > 0 {
				mapMutex.Lock()
				cluster.AddCouplingDependency(
					redesign.GetInvocation(i).ClusterName,
					redesign.GetInvocation(i).GetAccessEntityID(0),
				)
				mapMutex.Unlock()
			}
		}

		if len(invocation.ClusterAccesses) == 0 {
			continue
		}

		functionalitiesTouchingSameEntities := map[string]bool{}
		for i := range invocation.ClusterAccesses {
			mode := mono2micro.MapAccessTypeToMode(invocation.GetAccessType(i))
			functionalities := svc.functionalitiesThatTouchEntity(clusterRepresentation, functionality, invocation.GetAccessEntityID(i), mode)

			for _, functionality := range functionalities {
				_, alreadySaved := functionalitiesTouchingSameEntities[functionality]
				if !alreadySaved {
					functionalitiesTouchingSameEntities[functionality] = true
				}
			}
		}
		complexity += float64(len(functionalitiesTouchingSameEntities))
	}

	functionality.Complexity = complexity
	return
}

func (svc *DefaultHandler) functionalitiesThatTouchEntity(
	clusterRepresentation *mono2micro.ClusterRepresentation, functionality *mono2micro.Functionality, entityID int, mode int,
) []string {
	var functionalities []string

	for _, otherFunctionality := range clusterRepresentation.Functionalities {
		entityMode, containsEntity := otherFunctionality.GetEntityMode(entityID)
		if otherFunctionality.Name == functionality.Name || len(otherFunctionality.EntitiesPerCluster) <= 1 || !containsEntity {
			continue
		}

		if entityMode != mode {
			functionalities = append(functionalities, otherFunctionality.Name)
		}
	}

	return functionalities
}

func (svc *DefaultHandler) calculateClusterComplexityAndCohesion(cluster *mono2micro.Cluster) {
	var complexity float64
	var cohesion float64
	var numberEntitiesTouched float64

	for _, functionality := range cluster.Functionalities {
		for entityName := range functionality.Entities {
			entityID, _ := strconv.Atoi(entityName)
			if cluster.ContainsEntity(entityID) {
				numberEntitiesTouched++
			}
		}

		cohesion += numberEntitiesTouched / float64(len(cluster.Entities))
		complexity += functionality.Complexity
	}

	complexity /= float64(len(cluster.Functionalities))
	cluster.Complexity = complexity

	cohesion /= float64(len(cluster.Functionalities))
	cluster.Cohesion = cohesion
	return
}

func (svc *DefaultHandler) calculateRedesignComplexities(
	clusterRepresentation *mono2micro.ClusterRepresentation, functionality *mono2micro.Functionality, redesign *mono2micro.FunctionalityRedesign,
) {
	if functionality.Type == Query {
		svc.queryRedesignComplexity(clusterRepresentation, functionality, redesign)
	} else {
		svc.sagasRedesignComplexity(clusterRepresentation, functionality, redesign)
	}
}

func (svc *DefaultHandler) queryRedesignComplexity(
	clusterRepresentation *mono2micro.ClusterRepresentation, functionality *mono2micro.Functionality, redesign *mono2micro.FunctionalityRedesign,
) {
	entitiesRead := functionality.EntitiesTouchedInMode(mono2micro.MapAccessTypeToMode("R"))

	var inconsistencyComplexity int
	for _, otherFunctionality := range clusterRepresentation.Functionalities {
		var entitiesReadThatAreWrittenInOther []int
		var clustersInCommon []*mono2micro.Cluster

		if otherFunctionality.Name == functionality.Name || len(otherFunctionality.EntitiesPerCluster) <= 1 || otherFunctionality.Type != "SAGA" {
			continue
		}

		entitiesWritten := otherFunctionality.EntitiesTouchedInMode(mono2micro.MapAccessTypeToMode("W"))
		for entity := range entitiesRead {
			_, written := entitiesWritten[entity]
			if written {
				entitiesReadThatAreWrittenInOther = append(entitiesReadThatAreWrittenInOther, entity)
			}
		}

		for entityID := range entitiesReadThatAreWrittenInOther {
			cluster := clusterRepresentation.GetEntityCluster(entityID)
			clustersInCommon = append(clustersInCommon, cluster)
		}

		if len(clustersInCommon) > 1 {
			inconsistencyComplexity += len(clustersInCommon)
		}
	}

	redesign.InconsistencyComplexity = inconsistencyComplexity
}

func (svc *DefaultHandler) sagasRedesignComplexity(
	clusterRepresentation *mono2micro.ClusterRepresentation, functionality *mono2micro.Functionality, redesign *mono2micro.FunctionalityRedesign,
) {
	var functionalityComplexity int
	var systemComplexity int

	for _, invocation := range redesign.Redesign {
		var functionalitiesThatReadInWrittenEntities int
		var functionalitiesThatWriteInReadEntities int

		for i := range invocation.ClusterAccesses {
			entity := invocation.GetAccessEntityID(i)
			mode := mono2micro.MapAccessTypeToMode(invocation.GetAccessType(i))

			if mode >= WriteMode { // 2 -> W, 3 -> RW
				if invocation.Type == "COMPENSATABLE" {
					systemComplexityResult := svc.systemComplexity(clusterRepresentation, functionality, redesign, entity)

					functionalitiesThatReadInWrittenEntities += systemComplexityResult
					systemComplexity += systemComplexityResult

					functionalityComplexity++
				}
			}

			if mode != WriteMode { // 1 -> R
				costOfRead := svc.costOfRead(clusterRepresentation, functionality, redesign, entity)

				functionalitiesThatWriteInReadEntities += costOfRead

				functionalityComplexity += costOfRead
			}
		}

		invocation.FunctionalitiesThatReadInWrittenEntities = functionalitiesThatReadInWrittenEntities
		invocation.FunctionalitiesThatWriteInReadEntities = functionalitiesThatWriteInReadEntities
	}

	redesign.FunctionalityComplexity = functionalityComplexity
	redesign.SystemComplexity = systemComplexity
}

func (svc *DefaultHandler) systemComplexity(
	clusterRepresentation *mono2micro.ClusterRepresentation, functionality *mono2micro.Functionality, redesign *mono2micro.FunctionalityRedesign, entity int,
) int {
	var systemComplexity int

	for _, otherFunctionality := range clusterRepresentation.Functionalities {
		mode, containsEntity := otherFunctionality.GetEntityMode(entity)
		if otherFunctionality.Name == functionality.Name || !containsEntity || mode == WriteMode {
			continue
		}

		systemComplexity++
	}

	return systemComplexity
}

func (svc *DefaultHandler) costOfRead(
	clusterRepresentation *mono2micro.ClusterRepresentation, functionality *mono2micro.Functionality, redesign *mono2micro.FunctionalityRedesign, entity int,
) int {
	var functionalityComplexity int

	for _, otherFunctionality := range clusterRepresentation.Functionalities {
		mode, containsEntity := otherFunctionality.GetEntityMode(entity)
		if otherFunctionality.Name == functionality.Name || len(otherFunctionality.EntitiesPerCluster) <= 1 || !containsEntity {
			continue
		}

		if mode >= WriteMode {
			functionalityComplexity++
		}
	}

	return functionalityComplexity
}
