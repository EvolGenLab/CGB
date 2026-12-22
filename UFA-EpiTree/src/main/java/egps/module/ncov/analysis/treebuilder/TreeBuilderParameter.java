package egps.module.ncov.analysis.treebuilder;

import egps.module.ncov.calculator.likelihood.InternalNodeTimeEstimator;

/**
 * tree append过程中，包括polish的过程，会用到一些参数，这个类用于统一管理这些参数，防止到处散落。
 * 
 * @title TreeBuilderParameter
 * @createdDate 2023-10-31 14:17
 * @lastModifiedDate 2023-10-31 14:17
 * @author yjn
 * @since 1.7
 * 
 */
public class TreeBuilderParameter {

//	public static final int CRITERON_OF_MERGE = 3;
	public static int TOLERATE_DIFF_SITE_NUMBER_LINEAGE = 5;
	public static int MINI_MISMATCH_SEARCH_ACCELERATE_CUTOFF = 3;
	public static int STOP_SEARCH_ACCELERATE_THRESHOLD = 10;
	public static int TOLERATE_AMBIGUOUS_NUECLOTIDE = 300;
	public static int NEIGHBOR_CRITERION_DAYS = 7;
	public static int TREE_NOT_REASONABLE_CRITERION_DAYS = 18;
	public static int MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH = 150;
	public static int MAX_NUMBER_TENTATIVE_MUTATIONS = 3;

	// 使用polish前一定要对后面这3个属性进行初始化赋值
	private static double mutationRatePerGenomePerDay;

	/**
	 * index is the day
	 */
	private static int[] theDaysNeeded4theNumberOfMuts;

	private static InternalNodeTimeEstimator internalNodeTimeEstimator;

	public static double getMutationRatePerGenomePerDay() {
		if (mutationRatePerGenomePerDay == 0) {
			System.err.println("Please set mutation rate first!");
		}
		return mutationRatePerGenomePerDay;
	}

	public static int[] getTheDaysNeeded4theNumberOfMuts() {
		if (theDaysNeeded4theNumberOfMuts == null) {
			System.err.println("Please initialize theDaysNeeded4theNumberOfMuts!");
		}
		return theDaysNeeded4theNumberOfMuts;
	}

	public static void setMutationRatePerGenomePerDay(double mutationRatePerGenomePerDay) {
		TreeBuilderParameter.mutationRatePerGenomePerDay = mutationRatePerGenomePerDay;
	}

	public static void setTheDaysNeeded4theNumberOfMuts(int[] theDaysNeeded4theNumberOfMuts) {
		TreeBuilderParameter.theDaysNeeded4theNumberOfMuts = theDaysNeeded4theNumberOfMuts;
	}

	public static InternalNodeTimeEstimator getInternalNodeTimeEstimator() {
		if (internalNodeTimeEstimator == null) {
			System.err.println("Please initialize internalNodeTimeEstimator!");
		}
		return internalNodeTimeEstimator;
	}

	public static void setInternalNodeTimeEstimator(InternalNodeTimeEstimator internalNodeTimeEstimator) {
		TreeBuilderParameter.internalNodeTimeEstimator = internalNodeTimeEstimator;
	}

}
