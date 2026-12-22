package egps.module.ncov.calculator.likelihood;

import egps.module.ncov.model.structure.Node4BasicNCov19;

public class Node4Likelihood extends Node4BasicNCov19 {
	
	// c_{n} in the paper
	// This could also be used to store the infor. of P_p for pre-order traversal.
	double[] logCValueAndPp4computation;
	
	// hValue4computation H_{n}(t|C_n)
	double[] logHValue4computaiton;
	
	// tao value
	int[] maxCValueCorrespondingTau;
	
	// cPrime_{n}
	double[] logCPrimeValue4computation;

	private int dayIndex;
	private double maxLogLikelihood;

	public int getDayIndex() {
		return dayIndex;
	}

	public void setDayIndex(int dayIndex) {
		this.dayIndex = dayIndex;
	}

	public double getMaxLogL() {
		return maxLogLikelihood;
	}
	public void setMaxLogL(double maxLogL) {
		this.maxLogLikelihood = maxLogL;
	}
	
}
