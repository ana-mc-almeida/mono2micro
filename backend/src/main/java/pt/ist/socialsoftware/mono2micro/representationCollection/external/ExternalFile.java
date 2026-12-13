package pt.ist.socialsoftware.mono2micro.representationCollection.external;

/**
 * One file of an import request, with the kind of file it is.
 */
public final class ExternalFile {
	private final String kind;
	private final byte[] content;

	public ExternalFile(String kind, byte[] content) {
		this.kind = kind;
		this.content = content;
	}

	public String getKind() {
		return kind;
	}

	public byte[] getContent() {
		return content;
	}
}
