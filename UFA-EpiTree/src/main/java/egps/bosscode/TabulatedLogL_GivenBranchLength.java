package egps.bosscode;

/**
 * <pre>
 * 存储在给定枝长的情况下似然值的表格类，一个存储计算中间信息的类，用户后面回溯
 * 具体相关方法见TreeTime的文章TreeTime: Maximum-likelihood phylodynamic analysis
 * </pre>
 *  
 * @title TabulatedLogL_GivenBranchLength
 * @createdDate 
 * @lastModifiedDate 2021-02-26 09:42
 * @author lhp
 * @since 1.7
 *
 */
public class TabulatedLogL_GivenBranchLength {
	public static int maxNumOfMutsPerBranch = 200;
	
	protected int maxNumOfConsideredDays = 0;
	protected double mutRatePerDayPerGenome = 0;
	
	protected CalculateLikelihood calculateLikelihood = null;
	
	protected double[][] tabulatedLogLs_givenBranchLengths = null;
	
	public TabulatedLogL_GivenBranchLength(int maxNumOfConsideredDays, double mutRatePerDayPerGenome, CalculateLikelihood calculateLikelihood) {
		this.calculateLikelihood = calculateLikelihood;
		
		this.mutRatePerDayPerGenome = mutRatePerDayPerGenome;
		
		setMaxNumOfConsideredDays(maxNumOfConsideredDays);
	}
	
	
	/**
	 * ydl: 这里返回的就是Bn,见参考文献
	 * @param numOfMuts
	 * @return
	 */
	public double[] getLogLs(int numOfMuts) {
		return tabulatedLogLs_givenBranchLengths[numOfMuts];
	}
	
	public int getMaxNumOfConsideredDays() {
		return maxNumOfConsideredDays;
	}
	
	protected void initial() {
		
		tabulatedLogLs_givenBranchLengths = new double[ maxNumOfMutsPerBranch ][];
		
		for (int numOfMuts = 0; numOfMuts < maxNumOfMutsPerBranch; numOfMuts ++) {
			
			double[] oneTabulatedLogPs = new double[ maxNumOfConsideredDays ];
			for (int length = 0; length < maxNumOfConsideredDays; length ++) {
				
				double logP = calculateLikelihood.getLogP(length, mutRatePerDayPerGenome, numOfMuts);
				oneTabulatedLogPs[ length ] = logP;
			}
			
			tabulatedLogLs_givenBranchLengths[numOfMuts] = oneTabulatedLogPs;
		}
	}

	protected void setMaxNumOfConsideredDays(int maxNumOfConsideredDays) {
		this.maxNumOfConsideredDays = maxNumOfConsideredDays;
		
		initial();
	}
	
	public static void main(String[] args) {
		CalculateLikelihood calculateLikelihood2 = new CalculateLikelihood(); 
		double logP = calculateLikelihood2.getLogP(300, 0.0446, 90);
		System.out.println(logP);
	}
	
	
}
