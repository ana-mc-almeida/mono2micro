from fastapi import APIRouter
from scipyAlgorithm.createDendrogram import createDendrogram as createDendrogramScipy
from scipyAlgorithm.createClusterRepresentation import createClusterRepresentation as createSciPyClusterRepresentation

scipyRouter = APIRouter()


@scipyRouter.get("/scipy/{similarityName}/{similarityMatrixName}/{linkageType}/createDendrogram")
async def createDendrogram(similarityName, similarityMatrixName, linkageType):
    return createDendrogramScipy(similarityName, similarityMatrixName, linkageType)


@scipyRouter.get("/scipy/{similarityMatrixName}/{linkageType}/{cutType}/{cutValue}/createClusterRepresentation")
async def createClusterRepresentation(similarityMatrixName, linkageType, cutType, cutValue):
    return createSciPyClusterRepresentation(similarityMatrixName, linkageType, cutType, float(cutValue))
