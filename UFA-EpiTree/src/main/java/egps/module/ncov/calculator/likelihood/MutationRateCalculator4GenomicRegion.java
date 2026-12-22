package egps.module.ncov.calculator.likelihood;

import java.util.List;

import org.apache.commons.math3.stat.regression.SimpleRegression;

import egps.module.evoltree.mutation.IMutation4Rec;

public class MutationRateCalculator4GenomicRegion {

	final GenomicRegion genomicRegion;
	SimpleRegression simpleRegression = new SimpleRegression();
	double mutRatePerDayPerGene;
	double mutRatePerSitePerYear;
	


	public MutationRateCalculator4GenomicRegion(GenomicRegion genomicRegion) {
		super();
		this.genomicRegion = genomicRegion;
	}

	public double getSlope() {
		
		mutRatePerDayPerGene = simpleRegression.getSlope();
		double geneLength  = genomicRegion.getLength();
		mutRatePerSitePerYear = mutRatePerDayPerGene / geneLength * 365.0;
		
		return mutRatePerDayPerGene;
	}

	public void addOneEntryData(double x, double y) {
		simpleRegression.addData(x, y);
	}
	
	public void addOneLeaf(List<IMutation4Rec> alMutations, int dateIndex) {
		int numOfMuts = 0;
		
		for (IMutation4Rec mut : alMutations) {
			if (meetRegionInformation(mut)) {
				numOfMuts ++;
			}
		}
		
		addOneEntryData(dateIndex, numOfMuts);
		genomicRegion.numOfMutations += numOfMuts;
	}

	/**
	 * 已经把重组考虑进去了
	 * 
	 * @param mutation
	 * @return
	 */
	public boolean meetRegionInformation(IMutation4Rec mutation) {
		if (mutation.isRecFlag()) {
			return false;
		}

		if (genomicRegion.contains(mutation)) {
			return true;
		} else {
			return false;
		}

	}
}
