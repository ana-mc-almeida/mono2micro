package handler

import (
	"context"
	"fmt"
	"functionality_refactor/app/database"
	"functionality_refactor/app/refactor"
	"functionality_refactor/app/refactor/values"

	"github.com/go-kit/kit/log"
)

type Handler interface {
	HandleRefactorCodebase(context.Context, *values.RefactorCodebaseRequest) (*values.RefactorCodebaseResponse, error)
	HandleViewRefactorization(context.Context, string) (*values.RefactorCodebaseResponse, error)
}

type DefaultHandler struct {
	logger          log.Logger
	refactorHandler refactor.RefactorHandler
	databaseHandler database.DatabaseHandler
}

func New(
	logger log.Logger,
	databaseHandler database.DatabaseHandler,
	refactorHandler refactor.RefactorHandler,
) Handler {
	var svc Handler
	svc = &DefaultHandler{
		logger:          log.With(logger, "module", "Handler"),
		databaseHandler: databaseHandler,
		refactorHandler: refactorHandler,
	}

	return svc
}

func (svc *DefaultHandler) HandleRefactorCodebase(ctx context.Context, request *values.RefactorCodebaseRequest) (*values.RefactorCodebaseResponse, error) {
	clusterRepresentation, err := svc.databaseHandler.ReadClusterRepresentation(ctx, request.ClusterRepresentationID)
	if err != nil {
		svc.logger.Log("clusterRepresentation", request.ClusterRepresentationID, "error", "failed to read cluster representation")
		return nil, fmt.Errorf("failed to read cluster representation %s", request.ClusterRepresentationID)
	}

	response := svc.refactorHandler.RefactorClusterRepresentation(
		ctx,
		clusterRepresentation,
		request,
	)

	return response, nil
}

func (svc *DefaultHandler) HandleViewRefactorization(ctx context.Context, clusterRepresentationID string) (*values.RefactorCodebaseResponse, error) {
	return svc.databaseHandler.ReadClusterRepresentationRefactorization(ctx, clusterRepresentationID)
}
