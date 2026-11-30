import React, {useEffect, useState} from 'react';
import { APIService } from '../../services/APIService';
import Row from 'react-bootstrap/Row';
import Col from 'react-bootstrap/Col';
import Form from 'react-bootstrap/Form';
import DropdownButton from 'react-bootstrap/DropdownButton';
import Dropdown from 'react-bootstrap/Dropdown';
import Button from 'react-bootstrap/Button';
import Breadcrumb from 'react-bootstrap/Breadcrumb';
import {DefaultComparisonTool} from "./implementations/DefaultComparisonTool";
import {MoJoResults} from "./implementations/MoJoResults";
import {PurityResults} from './implementations/PurityResults';
import {Paper, styled} from "@mui/material";
import MuiAccordion from "@mui/material/Accordion";
import MuiAccordionSummary from "@mui/material/AccordionSummary";
import ArrowForwardIosSharpIcon from "@mui/icons-material/ArrowForwardIosSharp";
import MuiAccordionDetails from "@mui/material/AccordionDetails";

const HttpStatus = require('http-status-codes');

export const Accordion = styled((props) => (
    <MuiAccordion disableGutters {...props} />
))(({ theme }) => ({
    border: `1px solid ${theme.palette.error}`,
    '&:not(:last-child)': {
        borderBottom: 0,
    },
    '&:before': {
        display: 'none',
    },
}));

export const AccordionSummary = styled((props) => (
    <MuiAccordionSummary
        expandIcon={<ArrowForwardIosSharpIcon sx={{ fontSize: '0.9rem' }} />}
        {...props}
    />
))(({ theme }) => ({
    backgroundColor:'#dee2e6',
    flexDirection: 'row-reverse',
    '& .MuiAccordionSummary-expandIconWrapper.Mui-expanded': {
        transform: 'rotate(90deg)',
    },
    '& .MuiAccordionSummary-content': {
        marginLeft: theme.spacing(1),
    },
}));

export const AccordionDetails = styled(MuiAccordionDetails)(({ theme }) => ({
    backgroundColor: '#e9ecef',
    padding: theme.spacing(2),
    borderTop: '1px solid rgba(0, 0, 0, .125)',
}));

export const ItemCorner = styled(Paper)(({ theme }) => ({backgroundColor: '#3498db', ...theme.typography.body2, padding: theme.spacing(1), textAlign: 'center', }));

export const ItemTop = styled(Paper)(({ theme }) => ({ ...theme.typography.body2, padding: theme.spacing(1), textAlign: 'center', }));

export const Item = styled(Paper)(({ theme }) => ({ backgroundColor: '#dee2e6', ...theme.typography.body2, padding: theme.spacing(1), textAlign: 'center', }));


export const ComparisonTool = () => {
    const [softwareSystems, setSoftwareSystems] = useState([]);
    const [softwareSystem, setSoftwareSystem] = useState({});
    const [clusterRepresentations, setClusterRepresentations] = useState([]);
    const [isUploaded, setIsUploaded] = useState("");
    const [clusterRepresentation1, setClusterRepresentation1] = useState({});
    const [clusterRepresentation2, setClusterRepresentation2] = useState({});
    const [comparisonData, setComparisonData] = useState({});
    const [analysisTypes, setAnalysisTypes] = useState([]);

    useEffect(() => loadSoftwareSystems(), []);

    function loadSoftwareSystems() {
        const service = new APIService();
        service.getSoftwareSystems().then(response => {
            setSoftwareSystems(response);
        });
    }

    function loadSoftwareSystemClusterRepresentations(softwareSystemId) {
        const service = new APIService();
        
        service.getSoftwareSystemClusterRepresentations(
            softwareSystemId
        ).then((response) => {
            if (response.data !== null) {
                setClusterRepresentations(response.data);
            }
        });
    }

    function changeSoftwareSystem(softwareSystem) {
        setSoftwareSystem(softwareSystem);

        loadSoftwareSystemClusterRepresentations(softwareSystem.id);
    }

    function changeClusterRepresentation1(clusterRepresentation) {
        setClusterRepresentation1(clusterRepresentation);
    }

    function changeClusterRepresentation2(clusterRepresentation) {
        setClusterRepresentation2(clusterRepresentation);
    }

    function handleSubmit(event) {
        event.preventDefault();

        setIsUploaded("Uploading...");

        const service = new APIService();
        service.analysis(clusterRepresentation1.id, clusterRepresentation2.id)
            .then(response => {
                if (response.status === HttpStatus.OK) {
                    setComparisonData(response.data);
                    setAnalysisTypes(response.data.analysisList.map(results => results.type));
                    setIsUploaded("Upload completed successfully.");
                } else {
                    setIsUploaded("Upload failed.");
                }
            })
            .catch(() => {
                setIsUploaded("Upload failed.");
            });
    }

    const renderBreadCrumbs = () => {
        return (
            <Breadcrumb>
                <Breadcrumb.Item href="/">
                    Home
                </Breadcrumb.Item>
                <Breadcrumb.Item active>
                    Comparison Tool
                </Breadcrumb.Item>
            </Breadcrumb>
        );
    }

    const expertDropdownItems1 = [];
    const nonExpertDropdownItems1 = [];

    clusterRepresentations.forEach((clusterRepresentation) => {
        const dropdownItem = (
            <Dropdown.Item
                key={clusterRepresentation.id}
                onClick={() => changeClusterRepresentation1(clusterRepresentation)}
            >
                {clusterRepresentation.name}
            </Dropdown.Item>
        )

        if (clusterRepresentation.expert) {
            expertDropdownItems1.push(dropdownItem)
            return;
        }

        nonExpertDropdownItems1.push(dropdownItem);
    });

    const expertDropdownItems2 = [];
    const nonExpertDropdownItems2 = [];

    clusterRepresentations.forEach((clusterRepresentation) => {
        const dropdownItem = (
            <Dropdown.Item
                key={clusterRepresentation.id}
                onClick={() => changeClusterRepresentation2(clusterRepresentation)}
            >
                {clusterRepresentation.name}
            </Dropdown.Item>
        )

        if (clusterRepresentation.expert) {
            expertDropdownItems2.push(dropdownItem)
            return;
        }

        nonExpertDropdownItems2.push(dropdownItem);
    });

    // Extract purity data if available
    const purityResult = comparisonData.analysisList
        ? comparisonData.analysisList.find(result => result.type === "PURITY")
        : null;
    const purity = purityResult ? purityResult.purity : null;

    const clusterPurityMap = purityResult ? purityResult.clusterPurityMap : {};
    const clusterMapping = purityResult ? purityResult.clusterMapping : {};

    return (
        <div className={"ms-2 me-2"}>
            {renderBreadCrumbs()}
            <h4 style={{ color: "#666666" }}>Comparison Tool</h4>

            <Form onSubmit={handleSubmit}>
                <Form.Group as={Row} controlId="softwareSystem">
                    <Form.Label column sm={2}>
                        Software System
                    </Form.Label>
                    <Col sm={5}>
                        <DropdownButton
                            className="mb-2"
                            title={Object.keys(softwareSystem).length === 0 ?
                                "Select Software System" :
                                softwareSystem.name
                            }
                        >
                            {softwareSystems.map(softwareSystem =>
                                <Dropdown.Item
                                    key={softwareSystem.id}
                                    onClick={() => changeSoftwareSystem(softwareSystem)}
                                >
                                    {softwareSystem.name}
                                </Dropdown.Item>
                            )}
                        </DropdownButton>
                    </Col>
                </Form.Group>

                <Form.Group as={Row} controlId="sourceOfTruth">
                    <Form.Label column sm={2}>
                        Source of Truth
                    </Form.Label>
                    <Col sm={5}>
                        <DropdownButton
                            className="mb-2"
                            title={
                                Object.keys(clusterRepresentation1).length === 0 ?
                                    "Select Cut" :
                                    clusterRepresentation1.name
                            }
                        >
                            {expertDropdownItems1}
                            <Dropdown.Divider />
                            {nonExpertDropdownItems1}
                        </DropdownButton>
                    </Col>
                </Form.Group>

                <Form.Group as={Row} controlId="compareToCut">
                    <Form.Label column sm={2}>
                        Compare to Cut
                    </Form.Label>
                    <Col sm={5}>
                        <DropdownButton
                            className="mb-2"
                            title={Object.keys(clusterRepresentation2).length === 0 ?
                                "Select Cut" :
                                clusterRepresentation2.name
                            }
                        >
                            {<>
                                {expertDropdownItems2}
                                <Dropdown.Divider />
                            </>}
                            {nonExpertDropdownItems2}
                        </DropdownButton>
                    </Col>
                </Form.Group>

                <Form.Group as={Row}>
                    <Col sm={{ span: 5, offset: 2 }}>
                        <Button
                            className="me-2 mb-3"
                            type="submit"
                            disabled={Object.keys(softwareSystem).length === 0 ||
                                Object.keys(clusterRepresentation1).length === 0 ||
                                Object.keys(clusterRepresentation2).length === 0
                            }
                        >
                            Submit
                        </Button>
                        <Form.Text>
                            {isUploaded}
                        </Form.Text>
                    </Col>
                </Form.Group>
            </Form>

            <h4 style={{ color: "#666666" }}> Metrics </h4>

            {analysisTypes.includes("MOJO") &&
                <MoJoResults
                    softwareSystemId={softwareSystem.id}
                    comparisonData={comparisonData}
                />
            }
            {analysisTypes.includes("PURITY") &&
                <PurityResults
                    clusterPurityMap={clusterPurityMap}
                    clusterMapping={clusterMapping}
                    clusterRepresentation1={clusterRepresentation1}
                    clusterRepresentation2={clusterRepresentation2}
                    purity={purity}
                />
            }

            <DefaultComparisonTool
                comparisonData={comparisonData}
            />

            {/*ADD ADDITIONAL COMPARISONS HERE*/}
        </div>
    )
}