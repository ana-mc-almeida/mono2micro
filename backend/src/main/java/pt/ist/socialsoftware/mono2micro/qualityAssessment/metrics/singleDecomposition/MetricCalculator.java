package pt.ist.socialsoftware.mono2micro.qualityAssessment.metrics.singleDecomposition;

/**
 * The shared base of the Single Decomposition metric calculators: each names its metric with {@link #getType()}, the key its value is kept under.
 * It is not a variation point: nothing is typed {@code MetricCalculator}, each of its three subclasses declares its own {@code calculateMetric} for
 * what it measures, and the Several Decompositions metrics do not extend it.
 */
public abstract class MetricCalculator {
	public abstract String getType();
}
