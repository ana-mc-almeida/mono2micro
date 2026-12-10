package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring;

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
 * Pins D-039: each operation family sits in its model leaf's package and the editing chain in one of its own, so imports inside
 * {@code servicesRefactoring/} point one way. {@code editingChain/} imports both families, each family imports the root, and the root
 * imports none of them. Any other import would form a package cycle.
 *
 * <p>Main code only. In the tests, {@code manualEditing/}'s {@code ManualEditing} drives the chain over in-memory repositories.
 */
public class ServicesRefactoringPackageDependencyTest {

	private static final Path SOURCES = Paths.get("src/main/java/pt/ist/socialsoftware/mono2micro/refactoring/servicesRefactoring");
	private static final String TOOL = "pt.ist.socialsoftware.mono2micro.";
	private static final String SERVICES_REFACTORING = TOOL + "refactoring.servicesRefactoring.";

	@Test
	public void theRootImportsNoSubpackage() throws IOException {
		List<String> imports = imports(SOURCES, 1);

		assertThat(imports).isNotEmpty();
		assertThat(imports).noneMatch(line -> line.contains(SERVICES_REFACTORING));
	}

	@Test
	public void algorithmsImportsNeitherManualEditingNorEditingChain() throws IOException {
		List<String> imports = imports(SOURCES.resolve("algorithms"), Integer.MAX_VALUE);

		assertThat(imports).isNotEmpty();
		assertThat(imports).noneMatch(line -> line.contains(SERVICES_REFACTORING + "manualEditing."));
		assertThat(imports).noneMatch(line -> line.contains(SERVICES_REFACTORING + "editingChain."));
	}

	@Test
	public void manualEditingImportsNeitherAlgorithmsNorEditingChain() throws IOException {
		List<String> imports = imports(SOURCES.resolve("manualEditing"), Integer.MAX_VALUE);

		assertThat(imports).isNotEmpty();
		assertThat(imports).noneMatch(line -> line.contains(SERVICES_REFACTORING + "algorithms."));
		assertThat(imports).noneMatch(line -> line.contains(SERVICES_REFACTORING + "editingChain."));
	}

	private static List<String> imports(Path directory, int depth) throws IOException {
		try (Stream<Path> files = Files.walk(directory, depth)) {
			return files.filter(file -> file.toString().endsWith(".java"))
					.flatMap(ServicesRefactoringPackageDependencyTest::lines)
					.map(String::trim)
					.filter(line -> line.startsWith("import " + TOOL) || line.startsWith("import static " + TOOL))
					.collect(Collectors.toList());
		}
	}

	private static Stream<String> lines(Path file) {
		try {
			return Files.readAllLines(file).stream();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
