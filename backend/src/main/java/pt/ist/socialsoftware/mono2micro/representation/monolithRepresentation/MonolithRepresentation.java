package pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation;

import pt.ist.socialsoftware.mono2micro.representation.Representation;
import pt.ist.socialsoftware.mono2micro.softwareSystem.SoftwareSystem;

/**
 * A representation of the monolith: the model's Monolith Type, as a cluster representation is its Microservices Type (D-042). Its kinds are the
 * analytical representations and the two entity dictionaries, each kept with its file, and the import entry reads every one the scan finds. The
 * type says what is represented, not how it arrived, which is the model's Representation Collection.
 */
public abstract class MonolithRepresentation extends Representation {

	/**
	 * Names the representation after its software system and kind, and returns the name its file is saved under. A kind that has to read its
	 * file overrides it.
	 */
	public String init(SoftwareSystem softwareSystem, byte[] representationFile) throws Exception {
		this.name = softwareSystem.getName() + " & " + getType();
		this.softwareSystem = softwareSystem;
		return id;
	}
}
