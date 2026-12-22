package egps.module.ncov.calculator.likelihood;

import java.util.List;

import org.apache.commons.math3.stat.regression.SimpleRegression;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.plugin.unified.NeededResource4SARSCov2;

public class MutationRateCalculator4NonCodingRegion {

	final List<GenomicRegion> codinGenomicRegions;
	SimpleRegression simpleRegression = new SimpleRegression();
	
	double mutRatePerDayPerGene;
	double mutRatePerSitePerYear;

	public MutationRateCalculator4NonCodingRegion(List<GenomicRegion> genomicRegions) {
		super();
		this.codinGenomicRegions = genomicRegions;
	}

	public double getSlope() {
		mutRatePerDayPerGene = simpleRegression.getSlope();
		int length = NeededResource4SARSCov2.analysisEndPos - NeededResource4SARSCov2.analysisStartPos + 1;
		
		for (GenomicRegion genomicRegion2 : codinGenomicRegions) {
			length -= genomicRegion2.getLength();
		}
		double geneLength  = length;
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

		for (GenomicRegion genomicRegion : codinGenomicRegions) {
			if (genomicRegion.contains(mutation)) {
				return false;
			}
		}
		
		return true;
	}
}
