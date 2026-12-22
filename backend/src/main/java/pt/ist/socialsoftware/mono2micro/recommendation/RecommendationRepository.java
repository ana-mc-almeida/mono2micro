package pt.ist.socialsoftware.mono2micro.recommendation;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RecommendationRepository extends MongoRepository<Recommendation, String> {
	List<Recommendation> findBySoftwareSystemId(String softwareSystemId);

	/** The recommendations whose Similarities read the representation. The underscore walks the reference. */
	List<Recommendation> findByRepresentations_Id(String representationId);

	/** The underscore walks the profile reference; plain ProfileId would clash with getProfileId(). */
	boolean existsByProfile_Id(String profileId);

	default Recommendation getById(String id) {
		return findById(id).orElseThrow(() -> new RuntimeException("No recommendation " + id + " found."));
	}
}
