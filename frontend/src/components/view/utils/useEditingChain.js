import React, {useState} from "react";
import {Redo, Undo} from "@mui/icons-material";
import {APIService} from "../../../services/APIService";

// The editing chain shared by the accesses, repository and structure views (ticket 35).
// It holds the chain's current position, which every read goes to (ticket 12), while undo
// and redo go to the chain's id, its root's, which the address holds. The view keeps its
// clusters, saved graph positions and outdated flag, and passes their setters in.
export function useEditingChain(chainId, { setClusters, setReloadPositions, setOutdated }) {
    const [currentPositionId, setCurrentPositionId] = useState(undefined);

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

    // Offers Undo and Redo in the speed dial when the chain allows them.
    function offerUndoRedo(setActions) {
        const service = new APIService();
        service.canUndoRedo(chainId).then(response => {
            setActions(actions => [...actions.filter(action => action.name !== "Undo" && action.name !== "Redo")]);
            if (response.data["undo"])
                setActions(actions => [...actions, {icon: <Undo/>, name: 'Undo', handler: handleUndo}]);
            if (response.data["redo"])
                setActions(actions => [...actions, {icon: <Redo/>, name: 'Redo', handler: handleRedo}]);
        });
    }

    return { currentPositionId, setCurrentPositionId, handleUndo, handleRedo, offerUndoRedo };
}
