package pt.ist.socialsoftware.mono2micro.representation.analytical;

import com.fasterxml.jackson.annotation.JsonTypeName;

import pt.ist.socialsoftware.mono2micro.representation.monolithRepresentation.MonolithRepresentation;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.*;

@JsonTypeName(AccessesRepresentation.ACCESSES)
public class AccessesRepresentation extends MonolithRepresentation {

	public static final String ACCESSES = "Accesses";

	public AccessesRepresentation() {}

	@Override
	public String getType() {
		return ACCESSES;
	}

	@Override
	public Set<String> readUnits(byte[] representationFile) throws JSONException {
		// getFunctionalitiesNamesFromRepresentationFile
		JSONObject representationFileJSON = new JSONObject(new String(representationFile));
		Set<String> functionalitiesNames = new HashSet<>();
		for (Iterator<String> it = representationFileJSON.keys(); it.hasNext();)
			functionalitiesNames.add(it.next());
		return functionalitiesNames;
	}
}