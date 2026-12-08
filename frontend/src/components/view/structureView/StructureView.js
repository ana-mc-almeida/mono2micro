import React, {useEffect, useState} from 'react';
import Container from 'react-bootstrap/Container';
import OverlayTrigger from 'react-bootstrap/OverlayTrigger';
import Button from 'react-bootstrap/Button';
import Breadcrumb from 'react-bootstrap/Breadcrumb';
import {APIService} from "../../../services/APIService";
import {useParams} from "react-router-dom";
import {ModalProgressBar} from "../utils/ModalProgressBar";
import {ViewSpeedDial} from "../utils/ViewSpeedDial";
import {ClusterView} from "../utils/ClusterView";
import {Redo, Search, Undo} from "@mui/icons-material";
import {StructureViewModal} from "./StructureViewModal";
import Popover from "react-bootstrap/Popover";
import {ViewSearchBar} from "../utils/ViewSearchBar";
import {RepresentationType} from "../../../models/representation/Representation";
import {similarityBase} from "../../../services/similarityRoutes";

export const structureViewHelp = (<div>
    Double click a node to see its properties.<br />
    Double click an edge to see entities contained.<br />
    Right click in a node to begin a modification.<br />
    Other operations are also available when<br />
    right-clicking the background or the edges.<br />
    Search specific entity/cluster<br />
    in the speed dial.<br />
    Also undo/redo operations on the speed dial<br />
    To select multiple nodes, leave the mouse
    button pressed or use "Ctrl+click" to add nodes.
    Then right click to see available operations.<br />
</div>);

export const StructureView = () => {
    // The address holds the editing chain's id, its root's; edits, undo and redo go to the chain.
    let { softwareSystemId, similarityId, chainId } = useParams();
    const [clusterRepresentation, setClusterRepresentation] = useState(undefined);
    // The chain's current position, which every read goes to (ticket 12).
    const [currentPositionId, setCurrentPositionId] = useState(undefined);

    const [displayStructure, setDisplayStructure] = useState("none");
    const [showModal, setShowModal] = useState(false);
    const [clickedComponent, setClickedComponent] = useState(undefined);
    const [actions, setActions] = useState([]);
    const [reloadPositions, setReloadPositions] = useState(undefined);

    const [now, setNow] = useState(0);
    const [openSearch, setOpenSearch] = useState(false);
    const [searchedItem, setSearchedItem] = useState(undefined);
    const [outdated, setOutdated] = useState(true);
    const [edgeWeights, setEdgeWeights] = useState(undefined);

    const [clusters, setClusters] = useState(undefined);
    const [entities, setEntities] = useState(undefined);

    const [entitiesContained, setEntitiesContained] = useState(undefined);

    const [entitySuperClass, setEntitySuperClass] = useState(undefined);

    useEffect(() => {
        setNow(10);

        const service = new APIService();
        service.getCurrentPosition(chainId).then(response => {
            setNow(n => n + 30);
            setClusterRepresentation(response);
            setCurrentPositionId(response.id);
            setClusters(Object.values(response.clusters));
            let representationInfo = response.representationInformations.find(rep => rep.type === RepresentationType.STRUCTURE_TYPE);
            setEntitiesContained(representationInfo.entitiesContained);
            setEntitySuperClass(representationInfo.entitySuperClass);
            return service.getEdgeWeights(response.id, RepresentationType.STRUCTURE_TYPE).then(response => { setNow(n => n + 30); setEdgeWeights(response.data);});
        }).then(() => setDisplayStructure("block"));
    }, []);

    const speedDialActions = [
        { icon: <Search/>, name: 'Search Element', handler: () => setOpenSearch(true) },
        { icon: <Undo/>, name: 'Undo', handler: handleUndo },
        { icon: <Redo/>, name: 'Redo', handler: handleRedo },
    ];

    function renderBreadCrumbs() {
        return (
            <Breadcrumb>
                <Breadcrumb.Item href="/">
                    Home
                </Breadcrumb.Item>
                <Breadcrumb.Item href="/softwareSystems">
                    Software Systems
                </Breadcrumb.Item>
                <Breadcrumb.Item href={`/softwareSystems/${softwareSystemId}`}>
                    {clusterRepresentation?.softwareSystemName}
                </Breadcrumb.Item>
                <Breadcrumb.Item href={`${similarityBase(softwareSystemId)}/${similarityId}/clusterRepresentation`}>
                    {clusterRepresentation?.similarityName}
                </Breadcrumb.Item>
                <Breadcrumb.Item active>
                    {clusterRepresentation?.name}
                </Breadcrumb.Item>
            </Breadcrumb>
        );
    }

    function handleUndo() {
        const service = new APIService();
        service.undoOperation(chainId).then(response => showPosition(service, response.data.id));
    }

    function handleRedo() {
        const service = new APIService();
        service.redoOperation(chainId).then(response => showPosition(service, response.data.id));
    }

    // Shows the chain's new current position: its clusters, and its saved graph positions.
    function showPosition(service, currentId) {
        setCurrentPositionId(currentId);
        service.getClusters(currentId).then(response => {
            setClusters(Object.values(response.data));
            setReloadPositions({});
        });
        setOutdated(true);
    }

    useEffect(() => { // update speed dial after operation
        changeSpeedDial();
    }, [clusters]);

    function changeSpeedDial() {
        setActions(speedDialActions);
        const service = new APIService();
        service.canUndoRedo(chainId).then(response => {
            setActions(actions => [...actions.filter(action => action.name !== "Undo" && action.name !== "Redo")]);
            if (response.data["undo"])
                setActions(actions => [...actions, {icon: <Undo/>, name: 'Undo', handler: handleUndo}]);
            if (response.data["redo"])
                setActions(actions => [...actions, {icon: <Redo/>, name: 'Redo', handler: handleRedo}]);
        });

        setActions(actions => [...actions.filter(action => action.name !== "Go to Top" && action.name !== "Go to Metrics")]);
    }

    const helpPopover = (
        <Popover id="helpPopover" title="Help">
            {structureViewHelp}
        </Popover>
    );

    return (
        <Container fluid>
            <ModalProgressBar
                now={now}
            />

            <ViewSearchBar
                currentPositionId={currentPositionId}
                viewType={RepresentationType.STRUCTURE_TYPE}
                dataFields={['name', 'type', 'cluster', 'entities']}
                openSearch={openSearch}
                setOpenSearch={setOpenSearch}
                setSearchedItem={setSearchedItem}
            />

            <ViewSpeedDial actions={actions}/>

            <div style={{ zIndex: 1, left: "2rem", top: "4.5rem", position: "absolute" }}>
                {renderBreadCrumbs()}
            </div>

            <div style={{ zIndex: 1, right: "2rem", top: "4.5rem", position: "absolute" }}>
                <OverlayTrigger trigger="click" placement="left" overlay={helpPopover}>
                    <Button variant="success">Help</Button>
                </OverlayTrigger>
            </div>

            <StructureViewModal
                entitiesContained={entitiesContained}
                clusters={clusters}
                edgeWeights={edgeWeights}
                showModal={showModal}
                setShowModal={setShowModal}
                clickedComponent={clickedComponent}
                setClickedComponent={setClickedComponent}
                entitySuperClass={entitySuperClass}
            />
            <div style={{display: displayStructure}}>
                <ClusterView
                    currentPositionId={currentPositionId}
                    setCurrentPositionId={setCurrentPositionId}
                    property={"appearences"}
                    reloadPositions={reloadPositions}
                    setReloadPositions={setReloadPositions}
                    clickedComponent={clickedComponent}
                    setClickedComponent={setClickedComponent}
                    clusters={clusters}
                    setClusters={setClusters}
                    edgeWeights={edgeWeights}
                    setNow={setNow}
                    setOutdated={setOutdated}
                    searchedItem={searchedItem}
                    setSearchedItem={setSearchedItem}
                    setShowModal={setShowModal}
                />
            </div>
        </Container>
    );
}
