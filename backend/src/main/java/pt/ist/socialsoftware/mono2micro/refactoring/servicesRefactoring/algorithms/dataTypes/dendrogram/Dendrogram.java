package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.dataTypes.dendrogram;

import pt.ist.socialsoftware.mono2micro.scripts.ScriptsService;
import org.json.JSONObject;

public class Dendrogram {
	/** As {@code scripts/scipyAlgorithm/scipyController.py} routes it. */
	static final String CREATE_PATH = "/scipy/{similarityName}/{similarityMatrixName}/{linkageType}/createDendrogram";

	private String dendrogramName;
	private String copheneticDistanceName;

	public Dendrogram() {}

	public Dendrogram(String similarityName, String similarityMatrixName, String linkageType, ScriptsService scriptsService) {
		generateDendrogram(similarityName, similarityMatrixName, linkageType, scriptsService);
	}

	public String getDendrogramName() {
		return dendrogramName;
	}

	public void setDendrogramName(String dendrogramName) {
		this.dendrogramName = dendrogramName;
	}

	public String getCopheneticDistanceName() {
		return copheneticDistanceName;
	}

	public void setCopheneticDistanceName(String copheneticDistanceName) {
		this.copheneticDistanceName = copheneticDistanceName;
	}

	public void generateDendrogram(String similarityName, String similarityMatrixName, String linkageType, ScriptsService scriptsService) {
		String response = scriptsService.get(CREATE_PATH, similarityName, similarityMatrixName, linkageType);
		try {
			JSONObject jsonObject = new JSONObject(response);
			setDendrogramName(jsonObject.getString("dendrogramName"));
			setCopheneticDistanceName(jsonObject.getString("copheneticDistanceName"));
		} catch (Exception e) {
			throw new RuntimeException("Could not produce or extract elements from JSON Object");
		}
	}
}
