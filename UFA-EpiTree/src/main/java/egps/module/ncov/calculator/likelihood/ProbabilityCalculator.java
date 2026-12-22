package egps.module.ncov.calculator.likelihood;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.math3.distribution.PoissonDistribution;

import egps.bosscode.CalculateLikelihood;

public class ProbabilityCalculator {

	final double EDGE_PROBABILITY = 0.025;
	protected double SIG_LEVEL = 0.95;
	
	/**
	 * @param args
	 */
	public static void main(String[] args) {
		PoissonDistribution poissonDistribution = new PoissonDistribution(300 * 0.0446, 1e-40);
		
		System.out.println(poissonDistribution.probability(90));
		
		CalculateLikelihood calculateLikelihood = new CalculateLikelihood();
		calculateLikelihood.setParameters(400, 0.0446);
		double logLikelihood = calculateLikelihood.getLogLikelihood(300, 0.0446, 90);
		System.out.println("New calculated value: " + logLikelihood + "\t" +Math.exp(logLikelihood));
	}

	/**
	 * Note: this is from log
	 * 对一个取了log的数组做normalization
	 * 
	 * @param logLikelihood
	 * @return
	 */
	public double[] calculatNormalizedProbalities4logValues(double[] logLikelihood) {
//      // still... we can not use this direct way to calculate 
//		int length = logLikelihood.length;
//		double[] originalP = new double[length];
//
//		double sum = 0;
//		for (int i = 0; i < length; i++) {
//			double exp = Math.exp(logLikelihood[i]);
//			originalP[i] = exp;
//			sum += exp;
//		}
//
//		for (int i = 0; i < length; i++) {
//			originalP[i] = originalP[i] / sum;
//		}
//
//		return originalP;
		
		double logSum = getSum_Log(logLikelihood);
		int length = logLikelihood.length;
		double[] probabilities = new double[length];
		for (int i = 0; i < length; i++) {
			double substracted = logLikelihood[i] - logSum;
			probabilities[i] = Math.exp(substracted);
		}
		return probabilities;
	}
//
//	public double[] calculatNormalizedProbalities4directValues(double[] values) {
//		int length = values.length;
//		double[] ret = new double[length];
//
//		double sum = 0;
//		for (int i = 0; i < length; i++) {
//			double exp = values[i];
//			sum += exp;
//		}
//
//		for (int i = 0; i < length; i++) {
//			ret[i] = values[i] / sum;
//		}
//
//		return ret;
//	}

	public double getLogSumOfLogLikelihood(double[] logLikelihoods) {
		/**
		 * We cannot calculate in this way. it will become zero
		 */
//		double sum = 0;
//		int length = logLikelihoods.length;
//		for (int i = 0; i < length; i++) {
//			double exp = Math.exp(logLikelihoods[i]);
//			sum += exp;
//		}
//
//		return Math.log(sum);
		
		return getSum_Log(logLikelihoods);
	}

	private Pair<Integer, Integer> getConfidentInterval(double[] probabilities) {
		int index = 0;

		double cumulativePro = probabilities[index];

		while (cumulativePro <= EDGE_PROBABILITY) {
			index++;
			cumulativePro += probabilities[index];
		}

		int leftIndex = index;

		int length = probabilities.length;
		index = length - 1;
		cumulativePro = probabilities[index];

		while (cumulativePro <= EDGE_PROBABILITY) {
			index--;
			cumulativePro += probabilities[index];
		}

		return Pair.of(leftIndex, index);
	}

	/**
	 * Return log(sum(x)) startIndex: 0-based, inclusive endIndex: 0-based,
	 * exclusive
	 */
	private double getSum_Log(double[] logLikelihoods) {
		// ln(x_i)
		double[] log_xs = logLikelihoods;

		int length = logLikelihoods.length;
		// ln(x_i) + positiveC
		double[] exp_temp_zs = new double[length];

		double c = max(log_xs, 0, length); // a negative value

		// System.out.println("c = " + c);
		// Note: zs[i] could be zero, but it doesn't contribute to the average value
		// because xs[i] is too small
		for (int i = 0; i < length; i++)
			exp_temp_zs[i] = Math.exp(log_xs[i] - c); // Note: c is negative
		double sum = sum(exp_temp_zs, 0, length);

		sum = Math.log(sum) + c;

		return sum;
	}

	private double max(double[] in, int startIndex, int endIndex) {
		double max = in[startIndex];

		for (int i = startIndex; i < endIndex; i++) {
			max = (max < in[i] ? in[i] : max);
		}
		return max;
	}

	private double sum(double[] in, int startIndex, int endIndex) {
		double sum = 0;
		int countNaN = 0;
		for (int i = startIndex; i < endIndex; i++) {
			if (Double.isNaN(in[i]) || Double.isInfinite(in[i]))
				countNaN++;
			else
				sum += in[i];
		}

//		if (countNaN > 0) {
//			System.err.println(getClass() + " has wired.");
//		}

		return sum;
	}

	public Pair<Integer, Integer> getConfidentInterval(double[] probabilities, int dateIndexOnArray) {
		int length = probabilities.length;


		double cuvP = probabilities[dateIndexOnArray];
		int leftBoundIndex = dateIndexOnArray + 1;
		int rightBoundIndex = dateIndexOnArray - 1;

		while (leftBoundIndex < length && rightBoundIndex >= 0) {

			double leftBoundValue = probabilities[leftBoundIndex];
			double rightBoundValue = probabilities[rightBoundIndex];

			if (leftBoundValue < rightBoundValue) {
				cuvP += rightBoundValue;
				rightBoundIndex--;
			} else {
				cuvP += leftBoundValue;
				leftBoundIndex++;
			}

			if (cuvP >= SIG_LEVEL) { // sigLevel = 0.95;
				break;
			}
		}

		if (cuvP < SIG_LEVEL) {
			if (leftBoundIndex < length) {
				while (leftBoundIndex < length) {
					cuvP += probabilities[leftBoundIndex];
					leftBoundIndex++;

					if (cuvP >= SIG_LEVEL) {
						break;
					}
				}
			} else {
				while (rightBoundIndex >= 0) {
					cuvP += probabilities[rightBoundIndex];
					rightBoundIndex--;

					if (cuvP >= SIG_LEVEL) {
						break;
					}
				}
			}
		}

		return Pair.of(rightBoundIndex, leftBoundIndex);
	}
}
