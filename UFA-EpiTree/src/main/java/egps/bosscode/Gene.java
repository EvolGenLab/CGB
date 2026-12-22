package egps.bosscode;

import java.util.List;

public class Gene {
	protected String name = "";
	protected int geneStartPos = -1; // 0-based, inclusive
	protected int   geneEndPos = -1; // 0-based, exclusive
	
	protected List<Integer> listOfStartPositions = null;
	protected List<Integer>   listOfEndPositions = null;
	
	protected boolean isCoding = false;
	
	public int numOfMutations = 0;
	
	public double mutRatePerDayPerGene  = 0;
	public double mutRatePerSitePerYear = 0;
	
	/**
	 * It will be converted as 0-based
	 * 
	 * @param name
	 * @param startPos, 1-based, inclusive
	 * @param endPos, 1-based, inclusive
	 */
	public Gene(String name, int startPos, int endPos) {
		
		this.name = name;
		this.geneStartPos = startPos - 1; // 0-based, inclusive
		this.geneEndPos = endPos;         // 0-based, exclusive
	}
	
	/**
	 * It will be converted as 0-based
	 * 
	 * @param name
	 * @param startPos, 1-based, inclusive
	 * @param endPos, 1-based, inclusive
	 * @param isCoding
	 */
	public Gene(String name, int startPos, int endPos, boolean isCoding) {
		
		this.name = name;
		this.geneStartPos = startPos - 1; // 0-based, inclusive
		this.geneEndPos = endPos;         // 0-based, exclusive
		
		this.isCoding = isCoding;
	}
	
	/**
	 * It is 0-based. The list positions won't come from the user's input, thus it should be 0-based.
	 * 
	 * @param name
	 * @param listOfStartPositions, 0-based, inclusive
	 * @param   listOfEndPositions, 0-based, exclusive
	 */
	public Gene(String name, List<Integer> listOfStartPositions, List<Integer> listOfEndPositions) {
		
		this.name = name;
		this.listOfStartPositions = listOfStartPositions; // 0-based, inclusive
		this.listOfEndPositions = listOfEndPositions;     // 0-based, exclusive
	}
	
	/**
	 * It is 0-based. The list positions won't come from the user's input, thus it should be 0-based.
	 * 
	 * @param name
	 * @param listOfStartPositions, 0-based, inclusive
	 * @param   listOfEndPositions, 0-based, exclusive
	 * @param isCoding
	 */
	public Gene(String name, List<Integer> listOfStartPositions, List<Integer> listOfEndPositions, boolean isCoding) {
		
		this.name = name;
		this.listOfStartPositions = listOfStartPositions; // 0-based, inclusive
		this.listOfEndPositions = listOfEndPositions;     // 0-based, exclusive
		
		this.isCoding = isCoding;
	}
	
	/**
	 * Checks whether this gene "contains" the specified position.
	 * 
	 * @param pos, 0-based
	 * @return
	 */
	public boolean contains(int pos) {
		
		boolean isWithinGene = false;
		
		if (geneStartPos != -1) {
			isWithinGene = (geneStartPos <= pos && pos < geneEndPos);
		}
		else {
			int numOfChrRegions = listOfStartPositions.size();
			
			for (int i = 0; i < numOfChrRegions; i ++) {
				int startPos = listOfStartPositions.get(i).intValue();
				int   endPos =   listOfEndPositions.get(i).intValue();
				
				if (startPos <= pos && pos < endPos) {
					isWithinGene = true;
					break;
				}
			}
		}
		
		return isWithinGene;
	}
	
	/**
	 * Checks whether this gene "contains" the specified mutation.
	 * 
	 */
	public boolean contains(Mutation mut) {
		
		return contains(mut.getPosition());
		
	}
	
	public int getLength() {
		
		int length = 0;
		
		if (geneStartPos != -1) {
			
			length = geneEndPos - geneStartPos;
		}
		else {
			int numOfChrRegions = listOfStartPositions.size();
			
			for (int i = 0; i < numOfChrRegions; i ++) {
				int startPos = listOfStartPositions.get(i).intValue();
				int   endPos =   listOfEndPositions.get(i).intValue();
				
				length += endPos - startPos;
			}
		}
		
		return length;
	}
	
	public int getGeneStartPos() {
		if (geneStartPos == -1) throw new IllegalAccessError("The gene may be composed of multiple regions. Please use getListOfStartPositions().");
		
		return geneStartPos;
	}
	
	public int getGeneEndPos() {
		if (geneEndPos == -1) throw new IllegalAccessError("The gene may be composed of multiple regions. Please use getListOfEndPositions().");
		
		return geneEndPos;
	}
	
	public List<Integer> getListOfStartPositions() {
		if (listOfStartPositions == null) throw new IllegalAccessError("The gene may be composed of only one region. Please use getGeneStartPos().");
		
		return listOfStartPositions;
	}
	
	public List<Integer> getListOfEndPositions() {
		if (listOfEndPositions == null) throw new IllegalAccessError("The gene may be composed of only one region. Please use getGeneEndPos().");
		
		return listOfEndPositions;
	}
	
	public String toString() {
		String str = name + " numOfMutations: " + numOfMutations + " length: " + getLength();
		
		return str;
	}
}
