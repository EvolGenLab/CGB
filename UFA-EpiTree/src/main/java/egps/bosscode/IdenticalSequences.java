package egps.bosscode;

import java.util.ArrayList;
import java.util.List;

public class IdenticalSequences {
	public List<String> listOfIdenticalSequenceNames = new ArrayList<String>(100); // leadIdentifierName, seqName01, seqName02....
	
	public IdenticalSequences() {
		
	}
	
	public boolean addNewIdenticalPair(String leadIdentifierName, String seqName) {
		boolean successful = false;
		
		if (listOfIdenticalSequenceNames.isEmpty()) {
			listOfIdenticalSequenceNames.add(leadIdentifierName);
			listOfIdenticalSequenceNames.add(seqName);
			
			successful = true;
		}
		else {
			String existedIdentifier = listOfIdenticalSequenceNames.get(0);
			
			if (existedIdentifier.equalsIgnoreCase(leadIdentifierName)) {
				listOfIdenticalSequenceNames.add(seqName);
				
				successful = true;
			}
		}
		
		return successful;
	}
	
	public int getNumOfSequences() {
		return listOfIdenticalSequenceNames.size();
	}
	
	public String getName(int index) {
		return listOfIdenticalSequenceNames.get(index);
	}
	
	public boolean isIdentical(String leadIdentifierName) {
		
		boolean identical = false;
		
		if (listOfIdenticalSequenceNames.isEmpty()) {
			
			identical = true;
		}
		else {
			String existedIdentifier = listOfIdenticalSequenceNames.get(0);
			
			if (existedIdentifier.equalsIgnoreCase(leadIdentifierName)) {
				
				identical = true;
			}
		}
		
		return identical;
	}
	
	public String toString() {
		int num = getNumOfSequences();
		
		String output = "Identical " + Integer.toString( num ) + " seqs: ";
		for (int i = 0; i < num; i ++) {
			output += getName(i) + " ";
		}
		
		return output;
	}
}
