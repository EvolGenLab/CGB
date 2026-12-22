package egps.bosscode;

import java.math.BigDecimal;

/**
 * 
 * 计算似然值的方法
 * 
 * @title CalculateLikelihood
 * @createdDate
 * @lastModifiedDate 2021-02-26 09:45
 * @author
 * @since 1.7
 *
 */
public class CalculateLikelihood {
	public static int MAX_NUM_OF_MUTATIONS = 30000;

	protected double[] logFactorial;

	protected double[] logValues4ExpectedNumOfMuts;

	public double getProbByLambdaAndK(int lambda, int k) {
		double logRet = k * Math.log(lambda) - lambda;
		logRet -= logFactorial[k];

		return Math.exp(logRet);
	}

	public CalculateLikelihood() {
		logFactorial = new double[MAX_NUM_OF_MUTATIONS + 1];

		for (int i = 1; i < logFactorial.length; i++) {
			logFactorial[i] = Math.log(i) + logFactorial[i - 1];
		}
	}

	public void setParameters(int maxNumOfConsideredDays, double mutRatePerDay) {
		logValues4ExpectedNumOfMuts = new double[maxNumOfConsideredDays];

		for (int days = 0; days < maxNumOfConsideredDays; days++) {
			double expectedNumOfMuts = days * mutRatePerDay;

			logValues4ExpectedNumOfMuts[days] = Math.log(expectedNumOfMuts);
		}
	}

	public double getLogLikelihood(int days, double mutRatePerDay, int obsNumOfMuts) {

		if (days == 0 && obsNumOfMuts == 0)
			return 0;
		if (mutRatePerDay == 0 && obsNumOfMuts == 0)
			return 0;

		if (days == 0 && obsNumOfMuts > 0)
			return TabulatedMaxLogLs.lowestBoundOfLogL;

		if (mutRatePerDay == 0 && obsNumOfMuts > 0) {
			throw new IllegalArgumentException("mutRatePerDay = " + mutRatePerDay + " obsNumOfMuts = " + obsNumOfMuts);
		}

		double expectedNumOfMuts = days * mutRatePerDay;
		// double logL = obsNumOfMuts * Math.log(expectedNumOfMuts) - expectedNumOfMuts
		// - getFactorialLog(obsNumOfMuts);

		double logL = obsNumOfMuts * logValues4ExpectedNumOfMuts[days] - expectedNumOfMuts
				- getFactorialLog(obsNumOfMuts);

		return logL;
	}

	protected double getFactorialLog(int k) {
		return logFactorial[k];
	}

	public double getLogP(int dayIndex, double mutRatePerDay, int obsNumOfMuts) {
		if (dayIndex == 0 && obsNumOfMuts > 0)
			return TabulatedMaxLogLs.lowestBoundOfLogL;

		double p = getP(dayIndex, mutRatePerDay, obsNumOfMuts);

		if (p == 0) {
			return TabulatedMaxLogLs.lowestBoundOfLogL;
		} else {
			return Math.log(p);
		}

	}

	// Written by Hu Wang Jie
	public double getLikelihood(double lambda, int k) {
		return Math.exp(-getFintness(lambda, (double) k));
	}

	public double getLikelihood(double lambda, double k) {
		return Math.exp(-getFintness(lambda, k));
	}

	protected double getFintness(double lambda, int k) {
		return getFintness(lambda, (double) k);
	}

	// -log(Prob)-----------Prob=e^{-\lambda}\frac{\lambda^k}{k!}
	protected double getFintness(double lambda, double k) {
		double fitness = lambda;
		if (k > 0) {
			double logLambda = Math.log(lambda);
			for (int i = 1; i <= k; i++) {
				fitness += Math.log(i) - logLambda;
			}
		}
		return fitness;
	}

	// (\lambda, \infty)
	// = \sum_{i=0}^{k}\frac{\lambda^{i}}{i !} e^{-\lambda}
	// numerically =\sum_{i=0}^{k} getLikelihood(lambda, i)
	protected double getCumProbEndInftyGivenK(double lambda, int k) {
		double cumProbGivenK = 0;
		for (int i = 0; i <= k; i++) {
			cumProbGivenK += getLikelihood(lambda, i);
		}
		return cumProbGivenK;
	}

	protected BigDecimal getCumProbEndInftyGivenKUseBigDecimal(double lambda, int k) {
		BigDecimal cumProbGivenK = new BigDecimal(Double.toString(0));
		for (int i = 0; i <= k; i++) {
			BigDecimal likeliHood = new BigDecimal(Double.toString(getLikelihood(lambda, i)));
			cumProbGivenK = cumProbGivenK.add(likeliHood);
		}
		return cumProbGivenK;
	}

	// (\lambda_1 , \lambda_2) : (startLambda , endLambda)
	// =\sum_{i=0}^{k}\left(\frac{\lambda_{1}^{i}}{i !}
	// e^{-\lambda_{1}}-\frac{\lambda_{2}^{i}}{i !} e^{-\lambda_{2}}\right)
	// =getCumProbGivenK(\lambda_1,k) - getCumProbGivenK(\lambda_2,k)
	protected double getCumProbGivenK(double startLambda, double endLambda, int k) {
		return (getCumProbEndInftyGivenK(startLambda, k) - getCumProbEndInftyGivenK(endLambda, k));
	}

	protected BigDecimal getCumProbGivenKUseBigDecimal(double startLambda, double endLambda, int k) {
		return (getCumProbEndInftyGivenKUseBigDecimal(startLambda, k)
				.subtract(getCumProbEndInftyGivenKUseBigDecimal(endLambda, k)));
	}

	public double getP(int dayIndex, double mutRatePerDay, int obsNumOfMuts) {

		if (dayIndex == 0 && obsNumOfMuts > 0)
			return 0;

		double lambda01 = dayIndex * mutRatePerDay;
		double lambda02 = (dayIndex + 1) * mutRatePerDay;

		BigDecimal temp = getCumProbGivenKUseBigDecimal(lambda01, lambda02, obsNumOfMuts);
		double p = temp.doubleValue();
		//		double p =getCumProbGivenK(lambda01, lambda02, obsNumOfMuts);

		// When obsNumOfMuts is not small, and dayIndex is small, the p value could be a
		// very small negative value.
		// For example, dayIndex = 300 muts = 90, mutRate = 0.0446, p = -2.2E-16
		//		p = (p < 1.0E-12 ? 0 : p);
		p = (p < 1.0E-12 ? 0 : p);

		return p;
	}

	public static void main(String[] args) {
		// per day per genome
		double mutRatePerDay = 0.071;
		int obsNumOfMuts = 1;

		System.out.println("Expected day is: " + ((int) (obsNumOfMuts / mutRatePerDay)));
		System.out.println("One day is: " + ((int) (1 / mutRatePerDay)));

		//		double mutRatePerDay = 0.04155124653739612;
		//		int obsNumOfMuts = 0;

		double cuvP = 0;
		CalculateLikelihood cal = new CalculateLikelihood();
		for (int day = 0; day < 20; day++) {
			double p = cal.getP(day, mutRatePerDay, obsNumOfMuts);
			double logP = cal.getLogP(day, mutRatePerDay, obsNumOfMuts);
			System.out.println("day = " + day + " logP = " + logP + " p = " + p);

			//			System.out.println("directly calculate: "+poissonDistribution.cumulativeProbability(day, day + 1));

			cuvP += p;
		}
		System.out.println("cuvP = " + cuvP);
	}
}
