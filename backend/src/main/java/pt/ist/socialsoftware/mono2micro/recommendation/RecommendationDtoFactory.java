package pt.ist.socialsoftware.mono2micro.recommendation;

import static pt.ist.socialsoftware.mono2micro.recommendation.RecommendationsType.RECOMMEND_MATRIX_SCIPY;

import pt.ist.socialsoftware.mono2micro.recommendation.scipy.RecommendMatrixSciPy;
import pt.ist.socialsoftware.mono2micro.recommendation.scipy.RecommendMatrixSciPyDto;

public class RecommendationDtoFactory {
	public static RecommendationDto getRecommendationDto(Recommendation recommendation) {
		switch (recommendation.getType()) {
		case RECOMMEND_MATRIX_SCIPY:
			return new RecommendMatrixSciPyDto((RecommendMatrixSciPy) recommendation);
		default:
			throw new RuntimeException("The recommendation type " + recommendation.getType() + " is not present.");
		}
	}
}
