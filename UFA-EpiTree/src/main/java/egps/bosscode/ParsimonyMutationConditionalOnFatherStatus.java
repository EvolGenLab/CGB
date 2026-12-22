package egps.bosscode;

import java.util.ArrayList;
import java.util.List;

public class ParsimonyMutationConditionalOnFatherStatus {
	protected List<char[]> listOfPossibleMutations = new ArrayList(20);
	protected List<char[]> listOfFatherStatus      = new ArrayList(20); // Note: for root, this class should not be used.
	protected List<Double> listOfProbabilities     = new ArrayList(20);
	
	public void clear() {
		listOfPossibleMutations.clear();
		listOfFatherStatus.clear();
		listOfProbabilities.clear();
	}
	
	/**
	 * Usually, father should be fixed, i.e. father.length = 1
	 */
	public void addMutations(char[] child, char[] father) {
		if (father != null && father.length != 1) System.out.println("Warning! father.length = " + father.length);
		
		listOfPossibleMutations.add(child);
		listOfFatherStatus.add(father);
		listOfProbabilities.add(new Double(-1));
	}
	
	public int getNumOfPossibleCases() {
		return listOfPossibleMutations.size();
	}
	
	public char[] getPossibleMutations(int index) {
		return listOfPossibleMutations.get(index);
	}
	
	public char[] getFatherStatus(int index) {
		return listOfFatherStatus.get(index);
	}
	
	public double getProbability(int index) {
		return listOfProbabilities.get(index).doubleValue();
	}
	
	public void setProbability(int index, double p) {
		listOfProbabilities.set(index, new Double(p));
	}
}
