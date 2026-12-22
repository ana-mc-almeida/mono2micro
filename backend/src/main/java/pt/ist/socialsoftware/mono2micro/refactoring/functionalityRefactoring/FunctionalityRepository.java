package pt.ist.socialsoftware.mono2micro.refactoring.functionalityRefactoring;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface FunctionalityRepository extends MongoRepository<Functionality, String> {
}
