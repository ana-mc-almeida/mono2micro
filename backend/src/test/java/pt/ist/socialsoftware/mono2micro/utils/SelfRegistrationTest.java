package pt.ist.socialsoftware.mono2micro.utils;

import com.fasterxml.jackson.annotation.JsonTypeName;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The shared scan: it finds every concrete class of a family, keys it by its
 * {@code @JsonTypeName} and keeps one prototype of each. Each test family below is its own
 * type, so no real family's scan ever sees these classes.
 */
public class SelfRegistrationTest {

	public abstract static class Fruit {
	}

	@JsonTypeName("Apple")
	public static class Apple extends Fruit {
	}

	@JsonTypeName("Pear")
	private static class Pear extends Fruit {
	}

	/** Abstract, so it is not a feature of its own and needs no name. */
	public abstract static class Citrus extends Fruit {
	}

	@JsonTypeName("Lemon")
	public static class Lemon extends Citrus {
	}

	public interface Unnamed {
	}

	/** Concrete but nameless: the mistake the scan must refuse to hide. */
	public static class Forgotten implements Unnamed {
	}

	public interface Twins {
	}

	@JsonTypeName("Same")
	public static class FirstTwin implements Twins {
	}

	@JsonTypeName("Same")
	public static class SecondTwin implements Twins {
	}

	@Test
	public void theScanFindsEveryConcreteClassOfTheFamilyKeyedByItsName() {
		Map<String, Fruit> fruits = SelfRegistration.prototypes(Fruit.class);

		assertThat(fruits).containsOnlyKeys("Apple", "Lemon", "Pear");
		assertThat(fruits.get("Apple")).isInstanceOf(Apple.class);
		assertThat(fruits.get("Pear")).isInstanceOf(Pear.class);
	}

	@Test
	public void theScanKeepsOnePrototypePerFeature() {
		assertThat(SelfRegistration.prototypes(Fruit.class).get("Apple"))
				.isSameAs(SelfRegistration.prototypes(Fruit.class).get("Apple"));
	}

	@Test
	public void theScanListsFeaturesInNameOrder() {
		assertThat(SelfRegistration.prototypes(Fruit.class).keySet()).containsExactly("Apple", "Lemon", "Pear");
	}

	@Test
	public void aFeatureWithoutAJsonTypeNameIsRefused() {
		assertThatThrownBy(() -> SelfRegistration.prototypes(Unnamed.class))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(Forgotten.class.getName());
	}

	@Test
	public void twoFeaturesWithTheSameNameAreRefused() {
		assertThatThrownBy(() -> SelfRegistration.prototypes(Twins.class))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Same");
	}

	@Test
	public void theUnnamedScanFindsEveryConcreteClassWithoutAskingForANameInClassNameOrder() {
		assertThat(SelfRegistration.instances(Fruit.class)).extracting(fruit -> fruit.getClass().getSimpleName())
				.containsExactly("Apple", "Lemon", "Pear");
		assertThat(SelfRegistration.instances(Unnamed.class)).extracting(unnamed -> unnamed.getClass().getSimpleName())
				.containsExactly("Forgotten");
	}

	@Test
	public void aRuntimeSubclassResolvesToTheClassThatNamesIt() {
		assertThat(SelfRegistration.namedType(new Lemon() {
		}.getClass())).isEqualTo(Lemon.class);
	}

	@Test
	public void aFeaturesNameIsItsJsonTypeName() {
		assertThat(SelfRegistration.nameOf(new Lemon())).isEqualTo("Lemon");
	}

	@Test
	public void theNamedScanFindsEveryConcreteClassThatDeclaresAName() {
		assertThat(SelfRegistration.namedTypes()).contains(Apple.class, Pear.class, Lemon.class, FirstTwin.class, SecondTwin.class)
				.doesNotContain(Fruit.class, Citrus.class, Forgotten.class);
	}

	/** In the packaged jar, a common-pool thread's context class loader does not see the application's classes. */
	@Test
	public void theScanDoesNotDependOnTheThreadsContextClassLoader() throws Exception {
		Thread thread = Thread.currentThread();
		ClassLoader original = thread.getContextClassLoader();
		try (URLClassLoader seesNoApplicationClass = new URLClassLoader(new URL[0], null)) {
			thread.setContextClassLoader(seesNoApplicationClass);

			assertThat(SelfRegistration.types(Fruit.class)).containsExactly(Apple.class, Lemon.class, Pear.class);
		} finally {
			thread.setContextClassLoader(original);
		}
	}

	@Test
	public void aNewMemberIsAFreshInstanceOfTheClassThatHasTheName() {
		Fruit apple = SelfRegistration.newMember(Fruit.class, "Apple");

		assertThat(apple).isInstanceOf(Apple.class).isNotSameAs(SelfRegistration.prototypes(Fruit.class).get("Apple"));
	}

	@Test
	public void aNewMemberOfAnUnknownNameIsRefused() {
		assertThatThrownBy(() -> SelfRegistration.newMember(Fruit.class, "Plum"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("No Fruit is named \"Plum\"");
	}
}
