package egps.bosscode;

public class TabulatedMaxLogLs {
	
	// If the query index is out of recorded region, this value will be returned to ensure that their summation remains below the lowerBoundOfLogL
	public static final double lowestBoundOfLogL = - 1.0E100;
	
	public double[] maxLogLs_newExposure = null;
	
	public int maxLogL_index_newExposure = -1;
	
	/**
	 * 
	 */
	public int[] bufferedEstBranchLengthOfNode_newExposure = null;
	
	public double[] logEq3Values_newExposure = null; // See the Equation 3 in Sagulenko et al (2018), Virus Evolution
	
	public double[] marginalProbabilities = null;
	
	public TabulatedMaxLogLs() {
		
	}
	
	public void clear() {
		maxLogLs_newExposure = null;
		
		bufferedEstBranchLengthOfNode_newExposure = null;
		
		logEq3Values_newExposure = null; // See the Equation 3 in Sagulenko et al (2018), Virus Evolution
		
		marginalProbabilities = null;
		
		maxLogL_index_newExposure = -1;
	}
	
	public double getMarginalProbability(int dayIndexOfParent) {
		
		return marginalProbabilities[ dayIndexOfParent ];
	}
	
	public double[] getMarginalProbabilities() {
		
		return marginalProbabilities;
	}
	
	public void setMarginalProbabilities(double[] probabilities) {
		int length = probabilities.length;
		
		this.marginalProbabilities = new double[ length ];
		// src, srcPos, dest, destPos, length
		System.arraycopy(probabilities, 0, marginalProbabilities, 0, length);
	}
	
	public boolean isEmpty() {
		
		return (maxLogLs_newExposure == null);
		
	}
	
	public void setLogEq3Values(double[] values_newExposure) {
		
		int length = values_newExposure.length;
		
		this.logEq3Values_newExposure = new double[ length ];
		
		// src, srcPos, dest, destPos, length
		System.arraycopy(values_newExposure, 0, logEq3Values_newExposure, 0, length);
	}
	
	public double getLogEq3Value_newExposure(int dayIndexOfParent) {
		
		return logEq3Values_newExposure[ dayIndexOfParent ];
	}
	
	public void setFullTabulatedMaxLogLs(double[] fullMaxLogLs_newExposure) {
		int fullLength = fullMaxLogLs_newExposure.length;
		
		maxLogLs_newExposure = new double[fullLength];
		
		// src, srcPos, dest, destPos, length
		System.arraycopy(fullMaxLogLs_newExposure, 0, maxLogLs_newExposure, 0, fullLength);
	}
	
	public double getMaxLogL_newExposure(int dayIndexOfParent) {
		
		if (dayIndexOfParent < 0 || maxLogLs_newExposure.length <= dayIndexOfParent) return lowestBoundOfLogL;
		
		return maxLogLs_newExposure[ dayIndexOfParent ];
	}
	
	public void setEstBranchLengthOfNode(int[] estBranchLengthOfNode_newExposure) {
		int fullLength = estBranchLengthOfNode_newExposure.length;
		
		bufferedEstBranchLengthOfNode_newExposure = new int[fullLength];
		
		// src, srcPos, dest, destPos, length
		System.arraycopy(estBranchLengthOfNode_newExposure, 0, bufferedEstBranchLengthOfNode_newExposure, 0, fullLength);
	}
	
	public int getEstBranchLengthOfNode_newExposure(int dayIndexOfParent) {
		
		if (dayIndexOfParent < 0 || bufferedEstBranchLengthOfNode_newExposure.length <= dayIndexOfParent) return -1;
		
		return bufferedEstBranchLengthOfNode_newExposure[ dayIndexOfParent ];
	}

	public void setMaxLogL_index(int maxLogL_index_newExposure) {
		this.maxLogL_index_newExposure = maxLogL_index_newExposure;
	}
	
	public int getMaxLogL_index_newExposure() {
		return maxLogL_index_newExposure;
	}
	
	public static void main(String[] args) {
		
		double LOWEST_BOUND_OF_LOG_LIKELIHOOD = Math.log( TabulatedMaxLogLs.lowestBoundOfLogL );
		double tt = Math.log10( TabulatedMaxLogLs.lowestBoundOfLogL );
		
		
		System.out.println(TabulatedMaxLogLs.lowestBoundOfLogL);
		System.out.println(LOWEST_BOUND_OF_LOG_LIKELIHOOD);
		
		System.out.println(tt);
		
		System.out.println(Double.MIN_VALUE);
		System.out.println(Math.log(Double.MIN_VALUE));
	}
	
	
}
