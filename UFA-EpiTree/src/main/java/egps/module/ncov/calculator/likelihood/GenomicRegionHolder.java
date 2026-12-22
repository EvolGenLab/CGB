package egps.module.ncov.calculator.likelihood;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.StringJoiner;

import egps.module.evoltree.mutation.IMutation;
import egps.plugin.unified.NeededResource4SARSCov2;

public class GenomicRegionHolder {
	// One-based
	protected int startPosOfConsideredRegionInRefGenome = NeededResource4SARSCov2.analysisStartPos;
	// One-based
	protected int endPosOfConsideredRegionInRefGenome = NeededResource4SARSCov2.analysisEndPos;

	protected List<GenomicRegion> listOfGenomicRegions;
	protected int numOfGenomicRegions = 0;
	
	protected List<MutationRateCalculator4GenomicRegion> condingRegionCalculator;
	MutationRateCalculator4NonCodingRegion noncodingRegionCalculator;
	

	public GenomicRegionHolder() {
		initialize();
	}

	private void initialize() {

		listOfGenomicRegions = new ArrayList<>(12);

		GenomicRegion orf1aGenomicRegion = new GenomicRegion("orf1a", 266, 13483, true);
		GenomicRegion orf1bGenomicRegion = new GenomicRegion("orf1b", 13468, 21555, true);
		GenomicRegion sGenomicRegion = new GenomicRegion("S", 21563, 25384, true);
		GenomicRegion orf3aGenomicRegion = new GenomicRegion("ORF3a", 25393, 26220, true);
		GenomicRegion eGenomicRegion = new GenomicRegion("E", 26245, 26472, true);
		GenomicRegion mGenomicRegion = new GenomicRegion("M", 26523, 27191, true);
		GenomicRegion orf6GenomicRegion = new GenomicRegion("ORF6", 27202, 27387, true);
		GenomicRegion orf7aGenomicRegion = new GenomicRegion("ORF7a", 27394, 27759, true);
		GenomicRegion orf7bGenomicRegion = new GenomicRegion("ORF7b", 27756, 27887, true);
		GenomicRegion orf8GenomicRegion = new GenomicRegion("ORF8", 27894, 28259, true);
		GenomicRegion nGenomicRegion = new GenomicRegion("N", 28274, 29533, true);
		GenomicRegion orf10GenomicRegion = new GenomicRegion("ORF10", 29558, 29674, true);
		GenomicRegion wholeGenomicRegion = new GenomicRegion("genomeWide", startPosOfConsideredRegionInRefGenome,
				endPosOfConsideredRegionInRefGenome, true);

		listOfGenomicRegions.add(wholeGenomicRegion);
		listOfGenomicRegions.add(orf1aGenomicRegion);
		listOfGenomicRegions.add(orf1bGenomicRegion);
		listOfGenomicRegions.add(sGenomicRegion);
		listOfGenomicRegions.add(orf3aGenomicRegion);
		listOfGenomicRegions.add(eGenomicRegion);
		listOfGenomicRegions.add(mGenomicRegion);
		listOfGenomicRegions.add(orf6GenomicRegion);
		listOfGenomicRegions.add(orf7aGenomicRegion);
		listOfGenomicRegions.add(orf7bGenomicRegion);
		listOfGenomicRegions.add(orf8GenomicRegion);
		listOfGenomicRegions.add(nGenomicRegion);
		listOfGenomicRegions.add(orf10GenomicRegion);

		numOfGenomicRegions = listOfGenomicRegions.size();
		
		
		noncodingRegionCalculator = new MutationRateCalculator4NonCodingRegion(getListOfCodingGenomicRegions());
		condingRegionCalculator = new ArrayList<>();
		
		for (GenomicRegion genomicRegion : listOfGenomicRegions) {
			condingRegionCalculator.add(new MutationRateCalculator4GenomicRegion(genomicRegion));
		}
	}
	
	
	public MutationRateCalculator4NonCodingRegion getNoncodingRegionCalculator() {
		return noncodingRegionCalculator;
	}
	
	public List<MutationRateCalculator4GenomicRegion> getCondingRegionCalculator() {
		return condingRegionCalculator;
	}

	public boolean isNonCodingRegion(int position) {
		for (GenomicRegion genomicRegion : listOfGenomicRegions) {
			if (position >= genomicRegion.getStartPos() && position <= genomicRegion.getEndPos()) {
				return false;
			}
		}

		return true;
	}

	public GenomicRegion getGenomicRegion(int position) {
		GenomicRegion target = null;

		for (int i = 0; i < numOfGenomicRegions; i++) {
			GenomicRegion GenomicRegion = listOfGenomicRegions.get(i);
			if (GenomicRegion.contains(position)) {
				target = GenomicRegion;
				break;
			}

		}

		return target;
	}

	public GenomicRegion getGenomicRegion(IMutation mut) {
		return getGenomicRegion(mut.getPosition());
	}

	public int getGenomicRegionIndex(int position) {
		int index = -1;

		for (int i = 0; i < numOfGenomicRegions; i++) {

			GenomicRegion GenomicRegion = listOfGenomicRegions.get(i);
			if (GenomicRegion.contains(position)) {
				index = i;
				break;
			}

		}

		return index;
	}

	public int getGenomicRegionIndex(IMutation mut) {

		return getGenomicRegionIndex(mut.getPosition());
	}

	/**
	 * The position is 0-based.
	 * 
	 * @return
	 */
	public List<GenomicRegion> getGenomicRegionList() {
		return listOfGenomicRegions;
	}

	public GenomicRegion getGenomicRegion(String name) {

		GenomicRegion GenomicRegion = null;
		for (int i = 0; i < numOfGenomicRegions; i++) {
			GenomicRegion obj = listOfGenomicRegions.get(i);
			if (obj.getName().equalsIgnoreCase(name)) {
				GenomicRegion = obj;
				break;
			}
		}

		return GenomicRegion;
	}

	public void print() {

		for (int i = 0; i < numOfGenomicRegions; i++) {
			System.out.println(listOfGenomicRegions.get(i).toString());
		}
	}

	public double getGenomeWideMutRatePerDayPerGenome() {
		return condingRegionCalculator.get(0).mutRatePerDayPerGene;
	}

	public String getMutationRateBodyString() {
		DecimalFormat mutRateFormat = new DecimalFormat("0.0000E00");

		StringJoiner sj = new StringJoiner(" ");
		for (MutationRateCalculator4GenomicRegion genomicRegion : condingRegionCalculator) {
			String name = genomicRegion.genomicRegion.getName();
			sj.add(name).add(mutRateFormat.format(genomicRegion.mutRatePerSitePerYear));
		}
		
		sj.add("noncoding").add(mutRateFormat.format(noncodingRegionCalculator.mutRatePerSitePerYear));
		return sj.toString();
	}
	
	public List<GenomicRegion> getListOfCodingGenomicRegions() {
		int size = listOfGenomicRegions.size();
		return listOfGenomicRegions.subList(1, size);
	}

	public void handleNegativeMutationRate() {
//		for (MutationRateCalculator4GenomicRegion mm : condingRegionCalculator) {
//			System.out.printf("The mutation rate for %6s is %10.4f\n", mm.genomicRegion , mm.mutRatePerDayPerGene);
//		}
		
		Iterator<MutationRateCalculator4GenomicRegion> iterator = condingRegionCalculator.iterator();
		MutationRateCalculator4GenomicRegion firstElement = iterator.next();
		while (iterator.hasNext()) {
			MutationRateCalculator4GenomicRegion next = iterator.next();
			if (next.mutRatePerDayPerGene < 0.0) {
				next.mutRatePerDayPerGene = firstElement.mutRatePerDayPerGene;
				next.mutRatePerSitePerYear = firstElement.mutRatePerSitePerYear;
			}
		}
		
//		System.out.println("After substitution is:");
//		for (MutationRateCalculator4GenomicRegion mm : condingRegionCalculator) {
//			System.out.printf("The mutation rate for %6s is %10.4f\n", mm.genomicRegion , mm.mutRatePerDayPerGene);
//		}
	}

}
