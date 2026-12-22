package egps.bosscode;

import java.text.DecimalFormat;
import java.util.Calendar;

import cern.jet.random.engine.MersenneTwister64;

public class DistributionOfInternalBranchLength {
	protected double[] daysFromInfectionToSymptomOnset = {0, 0.060, 0.161, 0.177, 0.151, 0.116, 0.088, 0.064, 0.047, 0.034, 0.025, 0.019, 0.014, 0.011, 0.008, 0.006, 0.005, 0.004, 0.003, 0.003, 0.002, 0.002};
	
	protected double[] infectiousProb     = null;
	protected double[] infectiousProb_cuv = null;
	
	protected double[] infectiousProb_log = null;
	
	protected double splitProb_min  = 0.1;
	protected double splitProb_max  = 0.5;
	protected double splitProb_step = 0.01;
	
	protected double daysBeforeSymptom_min  = 1.0;
	protected double daysBeforeSymptom_max  = 5.0;
	protected double daysBeforeSymptom_step = 0.1;
	
	protected int numOfIterations = 100000;
	
	protected int maxNumOfInfections = 20;
	
	protected double infectiousBeforeSymptomOnset = -1;
	
	protected MersenneTwister64 random = new MersenneTwister64(Calendar.getInstance().getTime());
	
	protected DecimalFormat fiveDecimal = new DecimalFormat("0.00000");
	
	protected double[] maxLogL_dayIndex;
	
	public DistributionOfInternalBranchLength() {
		setInfectiousBeforeSymptomOnset(0);
	}
	
	public void run() {
		
		
		
	}
	
	public double getLogInfectiousProb(int dayIndex) {
		
		if (dayIndex < daysFromInfectionToSymptomOnset.length) {
			return infectiousProb_log[dayIndex];
		}
		else {
			return TabulatedMaxLogLs.lowestBoundOfLogL;
		}
		
	}
	
	public double getMaxLogInfectiousProb(int lengthInDays) {
		
		int maxNumOfInfections = (lengthInDays < this.maxNumOfInfections? lengthInDays : this.maxNumOfInfections);
		
		maxLogL_dayIndex = new double[1];
		maxLogL_dayIndex[0] = TabulatedMaxLogLs.lowestBoundOfLogL;
		
		for (int numOfInfections = 1; numOfInfections <= maxNumOfInfections; numOfInfections ++) {
			
			int[] dayIndex = new int[ numOfInfections ];
			
			assignDayIndex(0, lengthInDays, dayIndex);
			
		}
		
		System.out.println("lengthInDays = " + lengthInDays + " maxLogL = " + maxLogL_dayIndex[0]);
		
		for (int i = 1; i < maxLogL_dayIndex.length; i ++) {
			System.out.print(maxLogL_dayIndex[i] + " ");
		}
		System.out.println();
		System.out.println();
		
		return 0;
	}
	
	/**
	 * 5 
	 * 1 4 
	 * 2 3 
	 * 3 2 
	 * 4 1 
	 * 1 1 3 
	 * 1 2 2 
	 * 1 3 1 
	 * 2 1 2 
	 * 2 2 1 
	 * 3 1 1 
	 * 1 1 1 2 
	 * 1 1 2 1 
	 * 1 2 1 1 
	 * 2 1 1 1 
	 * 1 1 1 1 1 
	 */
	protected void assignDayIndex(int targetLevel, int lengthInDays, int[] dayIndex) {
		
		int accumulated = 0;
		
		for (int i = 0; i < targetLevel; i ++) {
			accumulated += dayIndex[i];
		}
		
		if (targetLevel < dayIndex.length - 1) {
			int startValue = 1;
			int endValue = lengthInDays - accumulated - (dayIndex.length - targetLevel) + 2;
			
			for (int index = startValue; index < endValue; index ++) {
				dayIndex[ targetLevel ] = index;
				
				assignDayIndex(targetLevel + 1, lengthInDays, dayIndex);
			}
		}
		else {
			dayIndex[ targetLevel ] = lengthInDays - accumulated;
			
			///////////////////////////////////////////
			// Obtained the list of dayIndex
			///////////////////////////////////////////
			
			double logP = getLogInfectiousProb( dayIndex );
			
			if (maxLogL_dayIndex[0] < logP) {
				
				maxLogL_dayIndex = new double[dayIndex.length + 1];
				maxLogL_dayIndex[0] = logP;
				
				for (int i = 0; i < dayIndex.length; i ++) {
					maxLogL_dayIndex[i + 1] = dayIndex[i];
				}
			}
			
//			for (int i = 0; i < dayIndex.length; i ++) {
//				System.out.print(dayIndex[i] + " ");
//			}
//			System.out.println();
		}
		
		
	}
	
	protected double getLogInfectiousProb(int[] dayIndex) {
		
		double logP = 0;
		
		for (int i = 0; i < dayIndex.length; i ++) {
			logP += getLogInfectiousProb( dayIndex[i] );
		}
		
		return logP;
	}
	
	public void setInfectiousBeforeSymptomOnset(double days) {
		this.infectiousBeforeSymptomOnset = days;
		
		int floorDays = (int)(Math.floor(days));
		double surplus = days - floorDays;
		
		int numOfStoredDays = daysFromInfectionToSymptomOnset.length;
		
		infectiousProb     = new double[numOfStoredDays];
		infectiousProb_cuv = new double[numOfStoredDays];
		
		infectiousProb_log = new double[numOfStoredDays];
		
		infectiousProb[ 0 ] = 0;
		
		if (surplus != 0) {
			for (int i = 0; i <= 1 + floorDays; i ++) {
				infectiousProb[ 1 ] += daysFromInfectionToSymptomOnset[ i ];
			}
			infectiousProb[ 1 ] += daysFromInfectionToSymptomOnset[floorDays + 2] * surplus;
			
			for (int i = 2; i < numOfStoredDays - floorDays - 1; i ++) {
				infectiousProb[i] = daysFromInfectionToSymptomOnset[floorDays + i] * (1 - surplus) + daysFromInfectionToSymptomOnset[floorDays + i + 1] * surplus;
			}
			infectiousProb[ numOfStoredDays - floorDays - 1 ] = daysFromInfectionToSymptomOnset[numOfStoredDays - 1] * (1 - surplus);
			
			for (int i = numOfStoredDays - floorDays; i < numOfStoredDays; i ++) {
				infectiousProb[i] = 0; // log(1.0)
			}
		}
		else { // surplus = 0
			for (int i = 0; i <= 1 + floorDays; i ++) {
				infectiousProb[ 1 ] += daysFromInfectionToSymptomOnset[ i ];
			}
			
			for (int i = 2; i < numOfStoredDays - floorDays; i ++) {
				infectiousProb[i] = daysFromInfectionToSymptomOnset[floorDays + i];
			}
			
			for (int i = numOfStoredDays - floorDays; i < numOfStoredDays; i ++) {
				infectiousProb[i] = 0; // log(1.0)
			}
		}
		
		double cuv = 0;
		for (int i = 0; i < numOfStoredDays; i ++) {
			cuv += infectiousProb[i];
			infectiousProb_cuv[i] = cuv;
		}
		
		for (int i = 0; i < numOfStoredDays; i ++) {
			if (infectiousProb[i] == 0) {
				infectiousProb_log[i] = TabulatedMaxLogLs.lowestBoundOfLogL;
			}
			else {
				infectiousProb_log[i] = Math.log( infectiousProb[i] );
			}
		}
		
//		double total = 0;
//		for (int i = 0; i < numOfStoredDays; i ++) {
//			System.out.println("i = " + i + " " + daysFromInfectionToSymptomOnset[i] + " " + infectiousProb[i] + " " + infectiousProb_cuv[i]);
//			
//			total += infectiousProb[i];
//		}
//		System.out.println("total = " + total);
		
	}
	
	public static void main(String[] args) {
		DistributionOfInternalBranchLength dist = new DistributionOfInternalBranchLength();
		
		for (int lengthOfBranch = 1; lengthOfBranch < 100; lengthOfBranch ++) {
			dist.getMaxLogInfectiousProb(lengthOfBranch);
		}
		
		
	}
}
