export default abstract class Representation {
    id!: string;
    name!: string;
    type!: string;
    softwareSystemId!: string;
    inputFile!: string;

    protected constructor(representation: Representation) {
        this.id = representation.id;
        this.name = representation.name;
        this.type = representation.type;
        this.softwareSystemId = representation.softwareSystemId;
        this.inputFile = representation.inputFile;
    }

    // This function is used to be displayed in the context of the software system. offersProfiles: whether the backend
    // offers profiles on this representation, which the cards of representations with units follow (D-017).
    abstract printCard(handleDeleteRepresentation: (representation: Representation) => void, offersProfiles?: boolean): JSX.Element;
}

export enum RepresentationFile {
    ACCESSES = 'Accesses',
    IDTOENTITIY = 'IDToEntity',
    AUTHOR = 'Changes Authorship',
    COMMIT = 'File Changes',
    ENTITY_TO_ID = 'EntityToID',
    CODE_EMBEDDINGS = 'Code Embeddings',
    STRUCTURE = 'Structure'
}

// The names of a cluster representation's information blocks on the API: each info DTO's type, and the
// {representationInfo} segment of the edge weights and search items routes (D-050).
export enum InformationBlockName {
    ACCESSES = 'Accesses Based',
    REPOSITORY = 'Repository Based',
    STRUCTURE = 'Structure Based'
}