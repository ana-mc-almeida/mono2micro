package pt.ist.socialsoftware.mono2micro.representationCollection.external;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * One upload to the import entry: files, each with its kind, for a software system. The Similarity and the name are read only by an expert
 * clustering's import, and are null otherwise.
 */
public final class ExternalImportRequest {
	private final String softwareSystemId;
	private final List<ExternalFile> files;
	private final String similarityId;
	private final String name;

	/**
	 * Pairs the upload's two lists, as the form sends them: {@code kinds[i]} is the kind of {@code contents[i]}. A request with neither list imports
	 * nothing.
	 *
	 * @throws IllegalArgumentException
	 * if the two lists have different sizes
	 */
	public ExternalImportRequest(String softwareSystemId, List<String> kinds, List<byte[]> contents, String similarityId, String name) {
		List<String> pairedKinds = kinds == null ? Collections.emptyList() : kinds;
		List<byte[]> pairedContents = contents == null ? Collections.emptyList() : contents;
		if (pairedKinds.size() != pairedContents.size())
			throw new IllegalArgumentException("The request has " + pairedKinds.size() + " kinds and " + pairedContents.size()
					+ " files; each file needs one kind.");

		List<ExternalFile> files = new ArrayList<>();
		for (int i = 0; i < pairedKinds.size(); i++)
			files.add(new ExternalFile(pairedKinds.get(i), pairedContents.get(i)));

		this.softwareSystemId = softwareSystemId;
		this.files = Collections.unmodifiableList(files);
		this.similarityId = similarityId;
		this.name = name;
	}

	public String getSoftwareSystemId() {
		return softwareSystemId;
	}

	public List<ExternalFile> getFiles() {
		return files;
	}

	/** The kind of each file, in the files' order. */
	public List<String> getKinds() {
		return files.stream().map(ExternalFile::getKind).collect(Collectors.toList());
	}

	public String getSimilarityId() {
		return similarityId;
	}

	public String getName() {
		return name;
	}
}
