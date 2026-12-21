package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain;

import org.junit.jupiter.api.Test;
import org.springframework.asm.ClassReader;
import org.springframework.asm.ClassVisitor;
import org.springframework.asm.MethodVisitor;
import org.springframework.asm.SpringAsmInfo;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.Operation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pins D-040: the setters that link an operation into its editing chain are public, because the chain is in a package of its own (D-039), and
 * only the chain calls them. A call from anywhere else could link an output, an input or a chain root past the chain's rules, and nothing would
 * fail to compile. The undone flag has no setter: the chain writes it with {@code ChainEditRepository.setUndone} (ticket 34).
 *
 * <p>It reads the compiled main classes, not the source, because a setter's name alone is ambiguous: {@code ClusterRepresentation} has a
 * {@code setSimilarity} of its own. The class a call names is the one it resolves to, so a call counts only when that class is an operation.
 *
 * <p>It is a tripwire, not a lock. It sees direct calls, lambdas included, but not a method reference such as {@code ManualOperation::setInput}, nor a
 * call on a class it cannot load. The setter names are kept by hand, so a new chain-link setter must be added to {@code CHAIN_LINK_SETTERS}. The setters
 * stay public, so the compiler no longer stops a call from elsewhere.
 */
public class ChainLinkSettersTest {

	private static final Set<String> CHAIN_LINK_SETTERS = new HashSet<>(Arrays.asList("setOutput", "setInput", "setChainRootId", "setSimilarity",
			"setOriginal"));

	/** One call to a chain-link setter: the class that makes it, and the setter's name. */
	private static final class Call {
		final String caller;
		final String setter;

		Call(String caller, String setter) {
			this.caller = caller;
			this.setter = setter;
		}

		@Override
		public String toString() {
			return caller + " calls " + setter;
		}
	}

	@Test
	public void onlyTheEditingChainCallsTheSettersThatLinkAnOperation() throws Exception {
		List<Call> calls = chainLinkSetterCalls();

		assertThat(calls).extracting(call -> call.setter).containsAll(CHAIN_LINK_SETTERS);
		assertThat(calls).allSatisfy(call -> assertThat(call.caller).startsWith(EditingChainService.class.getPackage().getName() + "."));
	}

	private static List<Call> chainLinkSetterCalls() throws Exception {
		Path mainClasses = Paths.get(Operation.class.getProtectionDomain().getCodeSource().getLocation().toURI());
		List<Call> calls = new ArrayList<>();
		try (Stream<Path> files = Files.walk(mainClasses)) {
			for (Path file : files.filter(file -> file.toString().endsWith(".class")).collect(Collectors.toList()))
				new ClassReader(Files.readAllBytes(file)).accept(new CallRecorder(calls), ClassReader.SKIP_DEBUG);
		}
		return calls;
	}

	private static final class CallRecorder extends ClassVisitor {
		private final List<Call> calls;
		private String caller;

		CallRecorder(List<Call> calls) {
			super(SpringAsmInfo.ASM_VERSION);
			this.calls = calls;
		}

		@Override
		public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
			caller = name.replace('/', '.');
		}

		@Override
		public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
			return new MethodVisitor(SpringAsmInfo.ASM_VERSION) {
				@Override
				public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
					if (CHAIN_LINK_SETTERS.contains(name) && isOperation(owner))
						calls.add(new Call(caller, name));
				}
			};
		}
	}

	private static boolean isOperation(String internalName) {
		try {
			return Operation.class.isAssignableFrom(Class.forName(internalName.replace('/', '.'), false, Operation.class.getClassLoader()));
		} catch (ClassNotFoundException | LinkageError e) {
			return false;
		}
	}
}
