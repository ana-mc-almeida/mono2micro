package pt.ist.socialsoftware.mono2micro;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.repository.core.support.DefaultRepositoryMetadata;

import pt.ist.socialsoftware.mono2micro.utils.SelfRegistration;

/**
 * Each stored hierarchy declares its collection once, on its root (ticket 27): every kind a repository can hold maps to the repository's
 * collection, so a new kind cannot land in another one. The repositories and kinds are found by scanning, and the collection is read the way
 * Spring Data resolves it.
 */
class RepositoryCollectionTest {

	private static final String BASE_PACKAGE = "pt.ist.socialsoftware.mono2micro";

	private final MongoMappingContext mappingContext = new MongoMappingContext();

	@Test
	void everyKindARepositoryHoldsMapsToItsCollection() {
		for (Class<?> repository : repositories()) {
			Class<?> type = new DefaultRepositoryMetadata(repository).getDomainType();
			String collection = collectionOf(type);

			for (Class<?> kind : SelfRegistration.types(type))
				assertThat(collectionOf(kind)).as(kind.getName() + " in " + repository.getSimpleName()).isEqualTo(collection);
		}
	}

	/** The names stored data already uses: changing one moves documents out of the repository's reach. */
	@Test
	void theRepositoriesUseTheStoredCollections() {
		Set<String> collections = new TreeSet<>();
		for (Class<?> repository : repositories())
			collections.add(collectionOf(new DefaultRepositoryMetadata(repository).getDomainType()));

		assertThat(collections).containsExactlyInAnyOrder("functionality", "metricsRecord", "operation", "profile", "recommendation",
				"representation", "similarity", "softwareSystem");
	}

	private String collectionOf(Class<?> type) {
		return mappingContext.getRequiredPersistentEntity(type).getCollection();
	}

	private static List<Class<?>> repositories() {
		ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
			@Override
			protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
				return beanDefinition.getMetadata().isInterface();
			}
		};
		scanner.addIncludeFilter(new AssignableTypeFilter(MongoRepository.class));
		List<Class<?>> repositories = new ArrayList<>();
		for (BeanDefinition candidate : scanner.findCandidateComponents(BASE_PACKAGE))
			repositories.add(load(candidate.getBeanClassName()));
		assertThat(repositories).as("repositories found by the scan").isNotEmpty();
		return repositories;
	}

	private static Class<?> load(String className) {
		try {
			return Class.forName(className);
		} catch (ClassNotFoundException e) {
			throw new IllegalStateException(e);
		}
	}
}
