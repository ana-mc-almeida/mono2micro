package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The editing chain's walk, over its edits in memory (ticket 34). */
public class ChainEditsTest {

	@Test
	public void aRepresentationNoEditTouchedIsItsOwnRootAndCurrentPosition() {
		ChainEdits edits = new ChainEdits(Collections.emptyList());

		assertThat(edits.rootOf("alone")).isEqualTo("alone");
		assertThat(edits.currentPosition("alone")).isEqualTo("alone");
	}

	/** root → a → b, live, then b → c, undone: b is current, and every position leads to it. */
	@Test
	public void everyPositionLeadsToTheRootAndToTheEndOfTheLiveEdits() {
		ChainEdits edits = new ChainEdits(Arrays.asList(
				new ChainEdit("edit b", "a", "b", false),
				new ChainEdit("edit c", "b", "c", true),
				new ChainEdit("edit a", "root", "a", false)));

		for (String position : new String[] { "root", "a", "b", "c" }) {
			assertThat(edits.rootOf(position)).as(position).isEqualTo("root");
			assertThat(edits.currentPosition(position)).as(position).isEqualTo("b");
		}
	}

	/** A position has at most one edit made from it (D-016), and one that produced it: a second is refused, not silently dropped. */
	@Test
	public void twoEditsFromOnePositionOrOfOneOutputAreRefused() {
		assertThatThrownBy(() -> new ChainEdits(Arrays.asList(new ChainEdit("edit a", "root", "a", false), new ChainEdit("edit b", "root", "b", true))))
				.isInstanceOf(IllegalStateException.class).hasMessage("Two edits were made from root");
		assertThatThrownBy(() -> new ChainEdits(Arrays.asList(new ChainEdit("edit a", "root", "a", false), new ChainEdit("edit b", "b", "a", false))))
				.isInstanceOf(IllegalStateException.class).hasMessage("Two edits produced a");
	}
}
