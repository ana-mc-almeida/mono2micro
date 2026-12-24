package pt.ist.socialsoftware.mono2micro.recommendation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Each recommendation type sits in a subpackage and registers itself through its request (D-030), so {@code recommendation/} names none of
 * them, and a new type adds its package and touches nothing here.
 */
public class RecommendationPackageDependencyTest {

	private static final Path SOURCES = Paths.get("src/main/java/pt/ist/socialsoftware/mono2micro/recommendation");
	private static final String TOOL = "pt.ist.socialsoftware.mono2micro.";

	@Test
	public void theRootImportsNoRecommendationType() throws IOException {
		List<String> imports;
		try (Stream<Path> files = Files.walk(SOURCES, 1)) {
			imports = files.filter(file -> file.toString().endsWith(".java"))
					.flatMap(RecommendationPackageDependencyTest::lines)
					.map(String::trim)
					.filter(line -> line.startsWith("import " + TOOL) || line.startsWith("import static " + TOOL))
					.collect(Collectors.toList());
		}

		assertThat(imports).isNotEmpty();
		assertThat(imports).noneMatch(line -> line.contains(TOOL + "recommendation."));
	}

	private static Stream<String> lines(Path file) {
		try {
			return Files.readAllLines(file).stream();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
