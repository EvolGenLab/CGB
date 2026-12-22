package egps.bosscode;

import java.util.ArrayList;
import java.util.List;

public class HCoV19_GeneFactory {
	protected int startPosOfConsideredRegionInRefGenome = -1; // 0-based, inclusive
	protected int   endPosOfConsideredRegionInRefGenome = -1; // 0-based, inclusive
	
	protected int referenceGenomeSize = MainAnalysis.referenceGenomeSize; // 29,903 bp
	
	protected List<Gene> listOfGenes;
	protected int numOfGenes = 0;
	
	public HCoV19_GeneFactory() {
		startPosOfConsideredRegionInRefGenome = MainAnalysis.startPosOfConsideredRegionInRefGenome; // 0-based, inclusive
		endPosOfConsideredRegionInRefGenome   = MainAnalysis.endPosOfConsideredRegionInRefGenome;   // 0-based, inclusive
		
		createGeneList();
	}
	
	protected void createGeneList() {
		
		listOfGenes = new ArrayList<Gene>(12);
		
		// The listed positions here are 1-based. They are converted to 0-based.
		Gene orf1aGene = new Gene("orf1a",   266, 13483, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene orf1bGene = new Gene("orf1b", 13468, 21555, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene     sGene = new Gene("S",     21563, 25384, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene orf3aGene = new Gene("ORF3a", 25393, 26220, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene     eGene = new Gene("E",     26245, 26472, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene     mGene = new Gene("M",     26523, 27191, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene  orf6Gene = new Gene("ORF6",  27202, 27387, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene orf7aGene = new Gene("ORF7a", 27394, 27759, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene orf7bGene = new Gene("ORF7b", 27756, 27887, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene  orf8Gene = new Gene("ORF8",  27894, 28259, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene     nGene = new Gene("N",     28274, 29533, true); // The listed positions here are 1-based. They are converted to 0-based.
		Gene orf10Gene = new Gene("ORF10", 29558, 29674, true); // The listed positions here are 1-based. They are converted to 0-based.
		
		listOfGenes.add(orf1aGene);
		listOfGenes.add(orf1bGene);
		listOfGenes.add(sGene);
		listOfGenes.add(orf3aGene);
		listOfGenes.add(eGene);
		listOfGenes.add(mGene);
		listOfGenes.add(orf6Gene);
		listOfGenes.add(orf7aGene);
		listOfGenes.add(orf7bGene);
		listOfGenes.add(orf8Gene);
		listOfGenes.add(nGene);
		listOfGenes.add(orf10Gene);
		
		// It is 0-based. The list positions won't come from the user's input, thus it should be 0-based.
		List<Integer> listOfStartPositions = new ArrayList<Integer>( listOfGenes.size() + 1);
		List<Integer>   listOfEndPositions = new ArrayList<Integer>( listOfGenes.size() + 1);
		
		for (int i = 0; i < listOfGenes.size(); i ++) {
			
			if (i == 0) {
				int startPos = startPosOfConsideredRegionInRefGenome - 1; // 0-based, inclusive
				
				Gene secondGene = listOfGenes.get(0);
				int endPos = secondGene.getGeneStartPos(); // It was converted to 0-based. So I don't need to change it here, and can use it as (0-based, exclusive).
				
				listOfStartPositions.add(new Integer(startPos));
				listOfEndPositions.add(new Integer(endPos));
			}
			else {
				Gene firstGene = listOfGenes.get(i - 1);
				int startPos = firstGene.getGeneEndPos();
				
				Gene secondGene = listOfGenes.get(i);
				int endPos = secondGene.getGeneStartPos();
				
				listOfStartPositions.add(new Integer(startPos));
				listOfEndPositions.add(new Integer(endPos));
			}
		}
		
		Gene lastGene = listOfGenes.get(listOfGenes.size() - 1);
		int lastStartPos = lastGene.getGeneEndPos();
		
		int lastEndPos = endPosOfConsideredRegionInRefGenome; // 0-based, exclusive
		
		listOfStartPositions.add(new Integer(lastStartPos));
		listOfEndPositions.add(new Integer(lastEndPos));
		
		Gene noncodingRegions = new Gene("noncoding", listOfStartPositions, listOfEndPositions, false);
		
		listOfGenes.add(noncodingRegions);
		
		numOfGenes = listOfGenes.size(); 
	}
	
	public Gene getGene(int position) {
		Gene target = null;
		
		for (int i = 0; i < numOfGenes; i ++) {
			
			Gene gene = listOfGenes.get(i);
			if ( gene.contains(position) ) {
				target = gene;
				break;
			}
			
		}
		
		return target;
	}
	
	public Gene getGene(Mutation mut) {
				
		return getGene(mut.getPosition());
	}
	
	public int getGeneIndex(int position) {
		int index = -1;
		
		for (int i = 0; i < numOfGenes; i ++) {
			
			Gene gene = listOfGenes.get(i);
			if ( gene.contains(position) ) {
				index = i;
				break;
			}
			
		}
		
		return index;
	}
	
	public int getGeneIndex(Mutation mut) {
		
		return getGeneIndex(mut.getPosition());
	}
	
	/**
	 * The position is 0-based.
	 * @return
	 */
	public List<Gene> getGeneList() {
		return listOfGenes;
	}
	
	public Gene getGene(String name) {
		
		Gene gene = null;
		for (int i = 0; i < numOfGenes; i ++) {
			Gene obj = listOfGenes.get(i);
			if (obj.name.equalsIgnoreCase( name )) {
				gene = obj;
				break;
			}
		}
		
		return gene;
	}
	
	public void print() {
		
		for (int i = 0; i < numOfGenes; i ++) {
			System.out.println( listOfGenes.get(i).toString() );
		}
	}
}
