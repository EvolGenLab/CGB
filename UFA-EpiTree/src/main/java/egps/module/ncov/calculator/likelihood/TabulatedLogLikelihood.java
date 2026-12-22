package egps.module.ncov.calculator.likelihood;

import org.apache.commons.math3.distribution.PoissonDistribution;

import egps.bosscode.CalculateLikelihood;
import egps.module.ncov.analysis.treebuilder.TreeBuilderParameter;

/**
 * <pre>
 * 存储在给定枝长的情况下似然值的表格类，一个存储计算中间信息的类，用户后面回溯
 * 具体相关方法见TreeTime的文章TreeTime: Maximum-likelihood phylodynamic analysis
 * </pre>
 * 
 * @title TabulatedLogL_GivenBranchLength
 * @createdDate
 * @lastModifiedDate 2021-02-26 09:42
 * @since 1.7
 *
 */
public class TabulatedLogLikelihood {

	protected double[][] tabulatedLogLs_givenBranchLengths = null;
	

	/**
	 * 老板自己写的代码
	 * 
	 * @param maxNumOfMutsPerBranch: iterate all branches in the tree to get the maximum number of mutations in one branch
	 * @param maxNumOfConsideredDays: the period between earliest suspect date of MRCA and the latest date of stains. 
	 * @param mutRatePerDayPerGenome
	 * @param calculateLikelihood
	 */
	public TabulatedLogLikelihood(int maxNumOfConsideredDays, double mutRatePerDayPerGenome) {

		CalculateLikelihood calculateLikelihood = new CalculateLikelihood();
		calculateLikelihood.setParameters(maxNumOfConsideredDays, mutRatePerDayPerGenome);
		
		// This value should plus one
		final int maxNumOfMutsPerBranch = TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH;
		// 对于最近的那个叶子来说，它需要的长度是maxNumOfConsideredDays + 1
		maxNumOfConsideredDays++;
		tabulatedLogLs_givenBranchLengths = new double[maxNumOfMutsPerBranch][maxNumOfConsideredDays];
		// 这个是老板的代码
		for (int numOfMuts = 0; numOfMuts < maxNumOfMutsPerBranch; numOfMuts++) {

			double[] oneTabulatedLogPs = new double[maxNumOfConsideredDays];
			for (int length = 0; length < maxNumOfConsideredDays; length++) {				
				double logP = calculateLikelihood.getLogP(length, mutRatePerDayPerGenome, numOfMuts);
				oneTabulatedLogPs[length] = logP;
			}

			tabulatedLogLs_givenBranchLengths[numOfMuts] = oneTabulatedLogPs;
		}		
		
		//以下代码为了解决计算出的Bn前后会出现极小值的问题
		for (int i = 0; i < tabulatedLogLs_givenBranchLengths.length; i++) {
			int maxIndex = getMaxIndex(tabulatedLogLs_givenBranchLengths[i]);
			
			//首先找到取极小值的位置，首部为frontIndex，尾部为behindIndex
			int frontIndex = -1;
			for (int j = 0; j < maxIndex; j++) {
				if (tabulatedLogLs_givenBranchLengths[i][j] == -1.0E100) {
					frontIndex = j;
				} else if (tabulatedLogLs_givenBranchLengths[i][j] > -1.0E100) {
					break;
				}
			}

			int behindIndex = -1;
			for (int j = maxIndex; j < tabulatedLogLs_givenBranchLengths[i].length; j++) {
				if (tabulatedLogLs_givenBranchLengths[i][j] == -1.0E100) {
					behindIndex = j;
					break;
				}
			}

			//先处理首部极小值
			if (frontIndex >= 0) {
				if (maxIndex - frontIndex >= 10) {
					double[] x = new double[10];
					double[] y = new double[10];
					int index = 0;
					for (int j = frontIndex + 1; j <= frontIndex + 10; j++) {
						x[index] = j;
						y[index] = tabulatedLogLs_givenBranchLengths[i][j];
						index++;
					}
					LinearRegression linearRegression = new LinearRegression();
					linearRegression.fit(x, y);
					for (int j = 0; j <= frontIndex; j++) {
						tabulatedLogLs_givenBranchLengths[i][j] = linearRegression.predict(j);
					}
				} else if (maxIndex - frontIndex < 10 && maxIndex - frontIndex > 1) {
					double[] x = new double[maxIndex - frontIndex];
					double[] y = new double[maxIndex - frontIndex];
					int index = 0;
					for (int j = frontIndex + 1; j <= maxIndex; j++) {
						x[index] = j;
						y[index] = tabulatedLogLs_givenBranchLengths[i][j];
						index++;
					}
					LinearRegression linearRegression = new LinearRegression();
					linearRegression.fit(x, y);
					for (int j = 0; j <= frontIndex; j++) {
						tabulatedLogLs_givenBranchLengths[i][j] = linearRegression.predict(j);
					}
				}
			}

			if(behindIndex >=0) {
				if(behindIndex-maxIndex >=10) {
					double[] x = new double[10];
					double[] y = new double[10];
					int index = 0;
					for(int j =behindIndex-10 ;j<= behindIndex-1;j++ ) {
						x[index] = j;
						y[index] = tabulatedLogLs_givenBranchLengths[i][j];
						index++;
					}
					LinearRegression linearRegression = new LinearRegression();
					linearRegression.fit(x, y);
					for(int j =behindIndex;j< tabulatedLogLs_givenBranchLengths[i].length;j++) {
						tabulatedLogLs_givenBranchLengths[i][j] = linearRegression.predict(j);
					}
				}else if (behindIndex-maxIndex <10 && behindIndex-maxIndex >1) {
					double[] x = new double[behindIndex-maxIndex];
					double[] y = new double[behindIndex-maxIndex];
					int index = 0;
					for(int j =maxIndex ;j< behindIndex;j++ ) {
						x[index] = j;
						y[index] = tabulatedLogLs_givenBranchLengths[i][j];
						index++;
					}
					LinearRegression linearRegression = new LinearRegression();
					linearRegression.fit(x, y);
					for(int j =behindIndex;j<tabulatedLogLs_givenBranchLengths[i].length;j++) {
						tabulatedLogLs_givenBranchLengths[i][j] = linearRegression.predict(j);
					}
				}
			}			
		}				
		
		//XXX 这里移动 突变为0 的之后似然函数的分布
//		double[] ds = tabulatedLogLs_givenBranchLengths[0];
//		int length = ds.length;
//		double[] need2move = new double[length];
//		System.arraycopy(ds, 7, need2move, 0, length - 7);
//		for (int i = 0; i < 7; i++) {
//			need2move[i] = ds[2*(7-i) + i];
//		}

	}

	protected int getIndex(double[] values) {
		int index = -1;

		int size = values.length;
		for (int i = 0; i < size; i++) {
			double value = values[i];
			if ( value == -1.0E100) {
				index = i;
			}
		}

		return index;
	}
	
	protected int getMaxIndex(double[] values) {
		double max = -Double.MAX_VALUE;
		int maxIndex = -1;

		int size = values.length;
		for (int i = 0; i < size; i++) {
			double value = values[i];
			if (max < value) {
				max = value;
				maxIndex = i;
			}
		}

		return maxIndex;
	}
	
	/**
	 * 直接根据泊松分布的定义来计算： ydl自己写的 好吧这个给出的每个行它不像一个分布，至少总和不是1。
	 * 
	 * 这个方法不要用。
	 * 
	 * @param maxNumOfMutsPerBranch
	 * @param maxNumOfConsideredDays
	 * @param mutRatePerDayPerGenome
	 */
	public void need2removeTabulatedLogLikelihood(int maxNumOfMutsPerBranch, int maxNumOfConsideredDays,
			double mutRatePerDayPerGenome) {

		// This value should plus one
		maxNumOfMutsPerBranch++;
		// 对于最近的那个叶子来说，它需要的长度是maxNumOfConsideredDays + 1
		maxNumOfConsideredDays++;
		tabulatedLogLs_givenBranchLengths = new double[maxNumOfMutsPerBranch][maxNumOfConsideredDays];
		// 下面这个是我们自己写的代码
		for (int i = 0; i < maxNumOfMutsPerBranch; i++) {
			tabulatedLogLs_givenBranchLengths[i][0] = Double.NEGATIVE_INFINITY;
		}

		for (int day = 1; day < maxNumOfConsideredDays; day++) {
			double expMuts = day * mutRatePerDayPerGenome;
			PoissonDistribution poissonDistribution = new PoissonDistribution(expMuts);
			for (int i = 0; i < maxNumOfMutsPerBranch; i++) {
				double probability = poissonDistribution.probability(i);
				tabulatedLogLs_givenBranchLengths[i][day] = Math.log(probability);
			}
		}

//		ProbabilityCalculator probabilityCalculator = new ProbabilityCalculator();
//		for (int i = 0; i < maxNumOfMutsPerBranch; i++) {
//			double[] tempLog = new double[maxNumOfConsideredDays];
//			for (int j = 0; j < maxNumOfConsideredDays; j++) {
//				tempLog[j] = tabulatedLogLs_givenBranchLengths[i][j];
//			}
//			double logSumOfLogLikelihood = probabilityCalculator.getLogSumOfLogLikelihood(tempLog);
//			double sumOfProb = Math.exp(logSumOfLogLikelihood);
//			for (int j = 0; j < maxNumOfConsideredDays; j++) {
//				double logP = tabulatedLogLs_givenBranchLengths[i][j];
//				double logRes = Math.exp(logP) / sumOfProb;
//				tabulatedLogLs_givenBranchLengths[i][j] = Math.log(logRes);
//			}
//		}

	}

	/**
	 * ydl: 这里返回的就是Bn,见参考文献
	 * 
	 * @param numOfMuts
	 * @return
	 */
	public double[] getLogLikelihood(int numOfMuts) {
		
		return tabulatedLogLs_givenBranchLengths[numOfMuts];
	}

}
