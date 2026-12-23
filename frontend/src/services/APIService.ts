import axios, { AxiosInstance } from 'axios';
import { 
    URL,
    REFACTORIZATION_TOOL_URL,
} from '../constants/constants';
import {
    ComparisonToolDto,
    ClusterRepresentationCard,
    ClusterRepresentationMetrics,
    Cluster,
    LocalTransactionsGraph,
    RefactorSoftwareSystem,
    Edges
} from "../type-declarations/types";
import { addSearchParamsToUrl } from "../utils/url";
import {RepresentationFactory} from "../models/representation/RepresentationFactory";
import Similarity from "../models/similarity/Similarity";
import {SimilarityFactory} from "../models/similarity/SimilarityFactory";
import {ClusterRepresentationFactory} from "../models/clusterRepresentations/ClusterRepresentationFactory";
import ClusterRepresentation from "../models/clusterRepresentations/ClusterRepresentation";
import SoftwareSystem from "../models/softwareSystem/SoftwareSystem";
import {RecommendationFactory} from "../models/recommendation/RecommendationFactory";
import Recommendation from "../models/recommendation/Recommendation";
import Representation from "../models/representation/Representation";
import {availableNames, DerivationRecord} from "../models/feature/DerivationRecord";
import {AggregationCriterionFactory} from "../models/aggregationCriteria/AggregationCriterionFactory";
import {SimilarityKindDescription} from "../models/similarity/SimilarityKindDescription";

export class APIService {
    axios: AxiosInstance;

    refactorizationToolAxios: AxiosInstance;

    constructor() {
        const headers = {
            'X-Custom-Header': 'Mono2Micro',
        };

        this.axios = axios.create({
            baseURL: URL,
            timeout: 0,
            headers: headers,
        });

        this.refactorizationToolAxios = axios.create({
            baseURL: REFACTORIZATION_TOOL_URL,
            timeout: 0,
            headers: headers,
        });
    }

    //Analysis
    analysis(clusterRepresentation1Id: string, clusterRepresentation2Id: string) {
        return this.axios.post<ComparisonToolDto>("/comparison/" + clusterRepresentation1Id + "/" + clusterRepresentation2Id);
    }

    // Recommendation
    recommendation(
        requestedRecommendation: Recommendation
    ) {
        return this.axios.put("recommendation/createRecommendation", requestedRecommendation)
            .then((response) => {return RecommendationFactory.getRecommendation(response.data)});
    }

    getRecommendationResult(
        recommendationId: string
    ) {
        return this.axios.get("/recommendation/" + recommendationId + "/getRecommendationResult")
            .then(response => {
                if (response.data === "")
                    return [];
                else return response.data;
            });
    }

    createRecommendationClusterRepresentations(
        recommendationId: string,
        clusterRepresentationNames: string[]
    ) {
        const data = new FormData();
        for (const name of clusterRepresentationNames)
            data.append('clusterRepresentationNames', name);

        // unfortunately, this is needed so that data.append does not interpret the commas as an array separation
        data.append('clusterRepresentationNames', "");

        return this.axios.post<null>("/recommendation/" + recommendationId + "/createClusterRepresentations", data);
    }

    //Software Systems
    getSoftwareSystems() {
        return this.axios.get("/softwareSystems").then(response => response.data.map((softwareSystem:any) => new SoftwareSystem(softwareSystem)));
    }

    getSoftwareSystem(softwareSystemId: string) {
        return this.axios.get("/softwareSystems/" + softwareSystemId).then(response => new SoftwareSystem(response.data));
    }

    getSoftwareSystemClusterRepresentations(softwareSystemId: string) {
        return this.axios.get<ClusterRepresentation[]>("/softwareSystems/" + softwareSystemId + "/getSoftwareSystemClusterRepresentations");
    }

    deleteSoftwareSystem(softwareSystemId: string) {
        return this.axios.delete<null>("/softwareSystems/" + softwareSystemId + "/delete");
    }

    createSoftwareSystem(softwareSystemName: string) {
        const data = new FormData();
        data.append('softwareSystemName', softwareSystemName);
        return this.axios.post("/softwareSystems/create", data);
    }

    getSoftwareSystemRepresentationGroups(softwareSystemId: string) {
        return this.axios.get("/softwareSystems/" + softwareSystemId + "/getSoftwareSystemRepresentationGroups");
    }

    getRepresentationGroups() {
        return this.axios.get("/softwareSystems/getRepresentationGroups");
    }

    // Whether a profile is offered for a Similarity of the kind: the Profile feature's derivation record (D-017).
    isProfileOffered(softwareSystemId: string, kindName: string) {
        return this.axios.get("/softwareSystems/" + softwareSystemId + "/profiles/available", {params: {kindName}}).then(
            response => availableNames(response.data).length > 0);
    }

    // The profiles a Similarity of the kind can be scoped by: those of the representation the backend says the kind scopes.
    getOfferedProfiles(softwareSystemId: string, kindName: string) {
        return this.axios.get("/softwareSystems/" + softwareSystemId + "/profiles", {params: {kindName}}).then(
            response => response.data);
    }

    // The types of the software system's representations whose cards link to their profiles.
    getProfiledRepresentationTypes(softwareSystemId: string) {
        return this.axios.get<string[]>("/softwareSystems/" + softwareSystemId + "/profiles/representationTypes").then(
            response => response.data);
    }

    // Profiles
    getProfiles(representationId: string) {
        return this.axios.get<{ profiles: { id: string, name: string, units: string[] }[], unassigned: string[] }>(
            "/representation/" + representationId + "/getProfiles");
    }

    addProfile(representationId: string, profile: string) {
        return this.axios.post(
            "/representation/" + representationId + "/addProfile",
            null,
            {
                params: {
                    "profile" : profile
                }
            });
    }

    /** A null target moves the units to Unassigned. */
    moveUnits(
        representationId: string,
        units: string[],
        targetProfileId: string | null,
    ) {
        return this.axios.post<null>(
            "/representation/" + representationId + "/moveUnits",
            units,
            {
                params: targetProfileId === null ? {} : {
                    "targetProfileId" : targetProfileId
                }
            }
        );
    }

    deleteProfile(profileId: string) {
        return this.axios.delete<null>("/profile/" + profileId + "/delete");
    }

    //Representation

    // Every upload goes through the one import entry, which reads each file as the kind at the same position.
    importFiles(
        softwareSystemId: string,
        data: FormData
    ) {
        const config = {
            headers: {
                'content-type': 'multipart/form-data'
            }
        }
        return this.axios.post<null>("/softwareSystems/" + softwareSystemId + "/import", data, config);
    }

    addRepresentations(
        softwareSystemId: string,
        representations: Map<string, File>
    ) {
        const data = new FormData();
        Object.entries(representations).forEach((entry) => {data.append("kinds", entry[0]); data.append("files", entry[1])});

        return this.importFiles(softwareSystemId, data);
    }

    getRepresentations(softwareSystemId: string) {
        return this.axios.get<Representation[]>("/softwareSystems/" + softwareSystemId + "/getRepresentations")
            .then((response) => RepresentationFactory.getRepresentations(response.data));
    }

    getSoftwareSystemRepresentation(softwareSystemId: string, representationType: string) {
        return this.axios.get("/softwareSystems/" + softwareSystemId + "/representation/" + representationType + "/getSoftwareSystemRepresentation")
            .then((response) => RepresentationFactory.getRepresentation(response.data));
    }

    getRepresentation(representationId: string) {
        return this.axios.get("/representation/" + representationId + "/getRepresentation")
            .then((response) => RepresentationFactory.getRepresentation(response.data));
    }

    deleteRepresentation(representationId: string) {
        return this.axios.delete<null>("/representation/" + representationId + "/delete");
    }

    getIdToEntity(softwareSystemId: string) {
        return this.axios.get<string>("/softwareSystems/" + softwareSystemId + "/getIdToEntity");
    }


    //Similarities
    deleteSimilarity(similarityId: string) {
        return this.axios.delete<null>("/similarity/" + similarityId + "/delete");
    }

    getSimilarity(similarityId: string) {
        return this.axios.get("/similarity/" + similarityId + "/getSimilarity").then(
            response => { return SimilarityFactory.getSimilarity(response.data); });
    }

    // A Similarity of a kind, on the software system. A kind the software system does not offer is refused with 422, and a type or
    // weights the kind is not computed with with 400.
    createSimilarity(softwareSystemId: string, similarity: Similarity) {
        return this.axios.post("/softwareSystems/" + softwareSystemId + "/similarities/create", similarity);
    }

    // What the Similarity form needs to render a kind, which the backend's kind declares (D-029).
    getSimilarityKind(kindName: string): Promise<SimilarityKindDescription> {
        return this.axios.get("/similarityKinds/" + encodeURIComponent(kindName)).then(
            response => ({...response.data, defaultCriteria: AggregationCriterionFactory.getAggregationCriteria(response.data.defaultCriteria)}));
    }

    // The names of the Similarity kinds the software system offers, from their derivation record (D-013).
    getOfferedSimilarityKinds(softwareSystemId: string) {
        return this.axios.get<DerivationRecord>("/softwareSystems/" + softwareSystemId + "/similarities/available").then(
            response => availableNames(response.data));
    }

    // The Similarities made on the software system.
    getSimilarities(softwareSystemId: string) {
        return this.axios.get("/softwareSystems/" + softwareSystemId + "/similarities").then(
            response => response.data.map((similarity: any) => SimilarityFactory.getSimilarity(similarity)));
    }

    getEdgeWeights(clusterRepresentationId: string, viewType: string) {
        return this.axios.get<Edges>("/clusterRepresentation/" + clusterRepresentationId + "/" + viewType + "/getEdgeWeights");
    }

    // The graph layout of exactly this cluster representation: 404 when none was saved.
    getGraphLayout(clusterRepresentationId: string) {
        return this.axios.get("/clusterRepresentation/" + clusterRepresentationId + "/graphLayout");
    }

    saveGraphLayout(clusterRepresentationId: string, graphLayout: any) {
        return this.axios.put<null>("/clusterRepresentation/" + clusterRepresentationId + "/graphLayout", graphLayout);
    }

    // Copies the editing chain's current position into a new chain, named "<name> SNAPSHOT".
    snapshotClusterRepresentation(clusterRepresentationId: string) {
        return this.axios.post<null>("/clusterRepresentation/" + clusterRepresentationId + "/snapshot");
    }

    /** The names of the algorithm operations the Similarity offers, from its derivation record (D-013). */
    getAvailableOperationNames(similarityId: string) {
        return this.axios.get<DerivationRecord>("/similarities/" + similarityId + "/operations/available").then(
            response => availableNames(response.data));
    }

    /** Runs an algorithm operation on the Similarity; the request's type names the operation. */
    runOperation(similarityId: string, operation: {type: string}) {
        return this.axios.post<ClusterRepresentation>("/similarities/" + similarityId + "/operations", operation);
    }

    createExpertClusterRepresentation(
        softwareSystemId: string,
        similarityId: string,
        expertName: string,
        expertFile: any
    ) {
        const data = new FormData();
        data.append('kinds', 'Expert Clustering');
        data.append('files', expertFile);
        data.append('similarityId', similarityId);
        data.append('name', expertName);

        return this.importFiles(softwareSystemId, data);
    }

    //ClusterRepresentation

    getClusterRepresentations(
        similarityId: string
    ) {
        return this.axios.get<ClusterRepresentation[]>(
            "/similarities/" + similarityId + "/clusterRepresentations",
        ).then(responseList => {
            if (responseList.data.length == 0)
                return responseList.data;
            return responseList.data.map((response: any) => {
                return ClusterRepresentationFactory.getClusterRepresentation(response);
            });
        });
    }

    // The current position of the editing chain the id belongs to. A view's address holds the chain's
    // root id, as a card's chainId does; the view reads with its current position's id (ticket 12).
    getCurrentPosition(
        clusterRepresentationId: string
    ) {
        return this.axios.get<ClusterRepresentation>("/clusterRepresentation/" + clusterRepresentationId + "/currentPosition")
            .then(response => ClusterRepresentationFactory.getClusterRepresentation(response.data));
    }

    getClusters(
        clusterRepresentationId: string
    ) {
        return this.axios.get<Record<number, Cluster>>("/clusterRepresentation/" + clusterRepresentationId + "/getClusters");
    }

    // Each cluster's metrics by cluster name, recomputed first if an edit made them outdated. The
    // clusters come without them, since only the metric table shows them (ticket 13, D-044).
    getClusterMetrics(
        clusterRepresentationId: string
    ) {
        return this.axios.get<Record<string, Record<string, number>>>("/clusterRepresentation/" + clusterRepresentationId + "/clusterMetrics");
    }

    // The metrics each card shows, by the card's id, as their records hold them: an outdated one
    // is not recomputed. A card is sent without them, so a list reads all its cards' at once
    // (ticket 13, D-047).
    getClusterRepresentationsMetrics(
        clusterRepresentationIds: string[]
    ): Promise<Record<string, ClusterRepresentationMetrics>> {
        if (clusterRepresentationIds.length === 0)
            return Promise.resolve({});
        return this.axios.get<Record<string, ClusterRepresentationMetrics>>(
            "/clusterRepresentations/metrics", {params: {ids: clusterRepresentationIds.join(",")}}
        ).then(response => response.data);
    }

    // The exports each card offers, by the card's id: the names of the available features of each
    // card's export record (ticket 15, D-051). A card whose record cannot be read offers none.
    getAvailableExportNames(
        clusterRepresentationIds: string[]
    ): Promise<Record<string, string[]>> {
        return Promise.all(clusterRepresentationIds.map(id =>
            this.axios.get<DerivationRecord>("/representations/" + id + "/exports/available").then(
                response => availableNames(response.data),
                () => [] as string[])
        )).then(names => {
            const byId: Record<string, string[]> = {};
            clusterRepresentationIds.forEach((id, i) => byId[id] = names[i]);
            return byId;
        });
    }

    // The cards of a list, each with what its records give it: its metrics (ticket 13, D-047) and its exports
    // (ticket 15, D-051). Both lists of cluster representations read their cards this way.
    getClusterRepresentationCards(
        clusterRepresentations: ClusterRepresentation[]
    ): Promise<ClusterRepresentationCard[]> {
        const ids = clusterRepresentations.map(clusterRepresentation => clusterRepresentation.id);
        return Promise.all([this.getClusterRepresentationsMetrics(ids), this.getAvailableExportNames(ids)]).then(([metrics, exports]) =>
            clusterRepresentations.map(clusterRepresentation =>
                ({clusterRepresentation, metrics: metrics[clusterRepresentation.id], exports: exports[clusterRepresentation.id]})));
    }

    // Update Metrics: the card's metrics, recomputed first if an edit made them outdated.
    updateMetrics(
        clusterRepresentationId: string
    ) {
        return this.axios.post<ClusterRepresentationMetrics>(
            "/clusterRepresentation/" + clusterRepresentationId + "/updateMetrics"
        );
    }

    async exportClusterRepresentation(clusterRepresentationId: string) {
        return await this.axios.get(
            "/clusterRepresentation/" + clusterRepresentationId + "/export",
            {responseType: 'blob',}
        );
    }

    deleteClusterRepresentation(
        clusterRepresentationId: string
    ) {
        return this.axios.delete<null>(
            "/clusterRepresentation/" + clusterRepresentationId + "/delete"
        );
    }

    getLocalTransactionsGraphForFunctionality(
        clusterRepresentationId: string,
        functionalityName: string
    ) {
        return this.axios.get<LocalTransactionsGraph>(
            addSearchParamsToUrl(
                "/accesses/" + clusterRepresentationId + "/getLocalTransactionsGraphForFunctionality",
                { functionalityName: functionalityName },
            )
        );
    }

    //Cluster

    // An edit, undo or redo answers with the chain's new current position.
    applyOperation(
        clusterRepresentationId: string,
        data: any
    ) {
        return this.axios.post<ClusterRepresentation>("/clusterRepresentation/" + clusterRepresentationId + "/operations", data);
    }

    undoOperation(
        clusterRepresentationId: string
    ) {
        return this.axios.post<ClusterRepresentation>("/clusterRepresentation/" + clusterRepresentationId + "/undo");
    }

    redoOperation(
        clusterRepresentationId: string
    ) {
        return this.axios.post<ClusterRepresentation>("/clusterRepresentation/" + clusterRepresentationId + "/redo");
    }

    canUndoRedo(
        clusterRepresentationId: string
    ) {
        return this.axios.get<Record<string, Boolean>>("/clusterRepresentation/" + clusterRepresentationId + "/canUndoRedo");
    }

    getFunctionalitiesAndFunctionalitiesClusters(
        clusterRepresentationId: string,
    ) {
        return this.axios.get<Record<string, any>>(
            "/accesses/" + clusterRepresentationId + "/getFunctionalitiesAndFunctionalitiesClusters"
        );
    }

    getClustersAndClustersFunctionalities(
        clusterRepresentationId: string
    ) {
        return this.axios.get<Record<string, any>>(
            "/accesses/" + clusterRepresentationId + "/getClustersAndClustersFunctionalities"
        );
    }

    getSearchItems(
        clusterRepresentationId: string,
        viewType: string
) {
        return this.axios.get<any[]>(
            "/clusterRepresentation/" + clusterRepresentationId + "/" + viewType + "/getSearchItems"
        );
    }


    //FunctionalityRedesign

    addCompensating(
        clusterRepresentationId: string,
        functionalityName: string,
        redesignName: string,
        clusterID: number,
        entities: string,
        fromID: string
    ) {
        return this.axios.post(
            "/clusterRepresentation/" + clusterRepresentationId + "/functionality/" + functionalityName + "/redesign/" + redesignName + "/addCompensating",
            {
                fromID: fromID,
                cluster : clusterID,
                entities : entities
            }
        );
    }

    sequenceChange(
        clusterRepresentationId: string,
        functionalityName: string,
        redesignName: string,
        localTransaction: string,
        newCaller: string
    ) {
        return this.axios.post(
            "/clusterRepresentation/" + clusterRepresentationId + "/functionality/" + functionalityName + "/redesign/" + redesignName + "/sequenceChange",
            {
                localTransactionID: localTransaction,
                newCaller: newCaller
            }
        );
    }

    dcgi(
        clusterRepresentationId: string,
        functionalityName: string,
        redesignName: string,
        fromClusterID: number,
        toClusterID: number,
        localTransactions: string
    ) {
        return this.axios.post(
            "/clusterRepresentation/" + clusterRepresentationId + "/functionality/" + functionalityName + "/redesign/" + redesignName + "/dcgi",
            {
                fromCluster: fromClusterID,
                toCluster: toClusterID,
                localTransactions: localTransactions
            }
        );
    }

    selectPivotTransaction(
        clusterRepresentationId: string,
        functionalityName: string,
        redesignName: string,
        transactionID: string,
        newRedesignName: string
    ) {
        return this.axios.post(
            "/clusterRepresentation/" + clusterRepresentationId + "/functionality/" + functionalityName + "/redesign/" + redesignName + "/pivotTransaction",
            null,
            { params: {"transactionID" : transactionID, "newRedesignName": newRedesignName}}
        );
    }

    changeLTName(
        clusterRepresentationId: string,
        functionalityName: string,
        redesignName: string,
        transactionID: string,
        newName: string
    ) {
        return this.axios.post(
            "/clusterRepresentation/" + clusterRepresentationId + "/functionality/" + functionalityName + "/redesign/" + redesignName + "/changeLTName",
            null,
            { params: {"transactionID" : transactionID, "newName": newName}}
        );
    }

    deleteRedesign(
        clusterRepresentationId: string,
        functionalityName: string,
        redesignName: string
    ){
        return this.axios.delete(
            "/clusterRepresentation/" + clusterRepresentationId + "/functionality/" + functionalityName + "/redesign/" + redesignName + "/deleteRedesign"
        );
    }

    setUseForMetrics(
        clusterRepresentationId: string,
        functionalityName: string,
        redesignName: string
    ){
        return this.axios.post(
            "/clusterRepresentation/" + clusterRepresentationId + "/functionality/" + functionalityName + "/redesign/" + redesignName + "/useForMetrics"
        );
    }

    refactorSoftwareSystem(
        clusterRepresentationId: string,
        functionalityNames: string[],
        dataDependenceThreshold: number,
        minimizeSumOfComplexities: boolean,
        timeOut: number,
        newRefactor: boolean,
    ) {

        const refactorRequest: RefactorSoftwareSystem = {
            cluster_representation_id: clusterRepresentationId,
            functionality_names: functionalityNames,
            data_dependence_threshold: dataDependenceThreshold,
            minimize_sum_of_complexities: minimizeSumOfComplexities,
            refactor_time_out_secs: timeOut,
            override_previous: newRefactor,
        };

        return this.refactorizationToolAxios.post(
            "/refactor",
            refactorRequest
        );
    }

    viewRefactor(
        clusterRepresentationId: string,
    ) {

        return this.refactorizationToolAxios.get(
            "/refactor/clusterRepresentation/" + clusterRepresentationId ,
        );
    }
}