package pt.ist.socialsoftware.mono2micro.utils;

public final class Constants {

	private Constants() {
	}

	public static String MOJO_RESOURCES_PATH = "src/main/java/pt/ist/socialsoftware/mono2micro/qualityAssessment/metrics/severalDecompositions/mojo/" +
			"src/main/resources/";
	public static final String DEFAULT_REDESIGN_NAME = "Monolith Trace";

	public enum TraceType {
		ALL,
		LONGEST,
		WITH_MORE_DIFFERENT_ACCESSES,
	}

	enum Mode {
		READ,
		WRITE,
		READWRITE
	}
}