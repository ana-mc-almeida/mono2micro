package pt.ist.socialsoftware.mono2micro.refactoring.domainKnowledge;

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
 * Pins D-054's rule: {@code servicesRefactoring/} imports the aggregation criteria and the Similarity, never the other way round, so a new
 * algorithm touches nothing in {@code domainKnowledge/}. It covers the editing chain too, which imports {@code algorithms/}.
 */
public class DomainKnowledgePackageDependencyTest {

	private static final Path DOMAIN_KNOWLEDGE_SOURCES = Paths.get("src/main/java/pt/ist/socialsoftware/mono2micro/refactoring/domainKnowledge");
	private static final String TOOL = "pt.ist.socialsoftware.mono2micro.";

	@Test
	public void domainKnowledgeImportsNothingFromServicesRefactoring() throws IOException {
		List<String> imports;
		try (Stream<Path> files = Files.walk(DOMAIN_KNOWLEDGE_SOURCES)) {
			imports = files.filter(file -> file.toString().endsWith(".java"))
					.flatMap(DomainKnowledgePackageDependencyTest::lines)
					.map(String::trim)
					.filter(line -> line.startsWith("import " + TOOL) || line.startsWith("import static " + TOOL))
					.collect(Collectors.toList());
		}

		assertThat(imports).isNotEmpty();
		assertThat(imports).noneMatch(line -> line.contains(TOOL + "refactoring.servicesRefactoring."));
	}

	private static Stream<String> lines(Path file) {
		try {
			return Files.readAllLines(file).stream();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
