package egps.bosscode;


public class Mutation {
	public int pos = -1; // 0-based, for the reference genome.
	
	public boolean recFlag = false;

	public String ancestralAllele = "";
	public String   derivedAllele = "";
	
	protected MutationType[] mutTypes = new MutationType[5];
	
	protected int indelLength = 0;
	protected final char indel  = '-';
	protected final String indelString = "-";
	
	public int mutSize = 0;
	public String mutCarriers = "";

	// yjn:新补充的属性，为了记录ref位点的插入。就是我们后面insertion标记体系里的`.和Mutation0302类里的同名属性是一个含义。
	int lastPositionInsertLength = 0;

	// 0-based, for the reference genome.
	public Mutation(int pos, char ancestralAllele, char derivedAllele) {
		
		int length = mutTypes.length;
		for (int i = 0; i < length; i ++) {
			mutTypes[i] = null;
		}
		
		setInfoOfMutation(pos, ancestralAllele, derivedAllele);
	}
	
	// 0-based, for the reference genome.
	public Mutation(int pos, String ancestralAllele, String derivedAllele) {
		
		int length = mutTypes.length;
		for (int i = 0; i < length; i ++) {
			mutTypes[i] = null;
		}
		
		setInfoOfMutation(pos, ancestralAllele, derivedAllele);
	}
	
	public static boolean isInsertionMutated(String ancestralAllele, String derivedAllele) {
		
		int ancestralAllele_length = ancestralAllele.length();
		int   derivedAllele_length =   derivedAllele.length();
		
		boolean mutated = false;
		if ( (ancestralAllele_length > 1 || derivedAllele_length > 1) && ancestralAllele_length != derivedAllele_length) {
			mutated = true;
		}
		else {
			if (ancestralAllele_length > 1 && ancestralAllele_length == derivedAllele_length) {
				
				for (int i = 0; i < ancestralAllele_length; i ++) {
					
					if (isMutation_SNP(ancestralAllele.charAt(i), derivedAllele.charAt(i))) {
						mutated = true;
						break;
					}
				}
			}
			else if (ancestralAllele_length == 1 && ancestralAllele_length == derivedAllele_length) {
				
				if (isMutation_SNP(ancestralAllele.charAt(0), derivedAllele.charAt(0))) {
					mutated = true;
				}
				
			}
		}
		
		return mutated;
	}
	
	protected static boolean isMutation_SNP(char ancestralAllele, char derivedAllele) {

		boolean isMut = false;

		if (ancestralAllele != 'N' && derivedAllele != 'N' && ancestralAllele != derivedAllele) {

			boolean ambiguousAncestralAllele = Nucleotide.isAmbiguous(ancestralAllele);
			boolean ambiguousDerivedAllele = Nucleotide.isAmbiguous(derivedAllele);

			if (ambiguousAncestralAllele && ambiguousDerivedAllele) { // R -> Y
				// Both alleles are ambiguous..... Not considered as a mutation in this case
			} else if (ambiguousAncestralAllele && (!ambiguousDerivedAllele)) { // R(A/G) -> A or Y(C/T) -> A

				char[] unpackedChars = Nucleotide.unpack(ancestralAllele); // lower cases

				// R(A/G) -> A, not a mutation
				// Y(C/T) -> A, it's a mutation
				boolean found = false;
				for (int i = 0; i < unpackedChars.length; i++) {
					if (unpackedChars[i] == Character.toLowerCase(derivedAllele)) {
						found = true;
						break;
					}
				}

				if (!found) {
					isMut = true;
				}
			} else if ((!ambiguousAncestralAllele) && ambiguousDerivedAllele) {

				char[] unpackedChars = Nucleotide.unpack(derivedAllele); // lower cases

				// A -> R(A/G), not a mutation
				// A -> Y(C/T), it's a mutation
				boolean found = false;
				for (int i = 0; i < unpackedChars.length; i++) {
					if (unpackedChars[i] == Character.toLowerCase(ancestralAllele)) {
						found = true;
						break;
					}
				}

				if (!found) {
					isMut = true;
				}
			} else { // (! ambiguousAncestralAllele) && (! ambiguousDerivedAllele)
				isMut = true;
			}
		} else {
			if (ancestralAllele == 'N' && derivedAllele == '-') {
				isMut = true;
			} else {
				if (ancestralAllele == '-' && derivedAllele == 'N') {
					isMut = true;
				}
			}
		}

		return isMut;
	}
	
	public Mutation clone() {
		Mutation newObj = new Mutation(this.pos, this.ancestralAllele, this.derivedAllele);
		
		newObj.setMutCarriers( getMutCarriers() );
		newObj.setMutSize( getMutSize() );
		
		return newObj;
	}
	
	/**
     * Whether the mutation is from purines (A, G) to pyrimidines (C, T)
     */
    public static boolean isTransition(char nucl1, char nucl2) {
        nucl1 = Character.toUpperCase(nucl1);
        nucl2 = Character.toUpperCase(nucl2);
        if (nucl1 == 'A' && nucl2 == 'G') return true;
        if (nucl1 == 'G' && nucl2 == 'A') return true;
        if (nucl1 == 'C' && nucl2 == 'T') return true;
        if (nucl1 == 'T' && nucl2 == 'C') return true;
        return false;
    }
    
    public static boolean isTransversion(char nucl1, char nucl2) {
        nucl1 = Character.toUpperCase(nucl1);
        nucl2 = Character.toUpperCase(nucl2);
        if (nucl1 == 'A' && nucl2 == 'C') return true;
        if (nucl1 == 'A' && nucl2 == 'T') return true;
        if (nucl1 == 'G' && nucl2 == 'C') return true;
        if (nucl1 == 'G' && nucl2 == 'T') return true;
        if (nucl1 == 'C' && nucl2 == 'A') return true;
        if (nucl1 == 'C' && nucl2 == 'G') return true;
        if (nucl1 == 'T' && nucl2 == 'A') return true;
        if (nucl1 == 'T' && nucl2 == 'G') return true;
        return false;
    }
    
    /**
     * Whether the mutation is the change between pyrimidines (C, T)
     */
    public static boolean isPyrimidineTransition(char nucl1, char nucl2) {
        nucl1 = Character.toUpperCase(nucl1);
        nucl2 = Character.toUpperCase(nucl2);
        if (nucl1 == 'C' && nucl2 == 'T') return true;
        if (nucl1 == 'T' && nucl2 == 'C') return true;
        return false;
    }
    
    /**
     * Whether the mutation is the change between purines (A, G)
     */
    public static boolean isPurineTransition(char nucl1, char nucl2) {
        nucl1 = Character.toUpperCase(nucl1);
        nucl2 = Character.toUpperCase(nucl2);
        if (nucl1 == 'A' && nucl2 == 'G') return true;
        if (nucl1 == 'G' && nucl2 == 'A') return true;
        return false;
    }
    
    public boolean isRecFlag() {
		return recFlag;
	}

	public void setRecFlag(boolean recFlag) {
		this.recFlag = recFlag;
	}
    
    public void setMutSize(int size) {
    	this.mutSize = size;
    }
    
    public int getMutSize() {
    	return mutSize;
    }
    
    public String getMutCarriers() {
		return mutCarriers;
	}

	public void setMutCarriers(String mutCarriers) {
		this.mutCarriers = mutCarriers;
	}
	
	public int getLastPositionInsertLength() {
		return lastPositionInsertLength;
	}

	public void setLastPositionInsertLength(int lastPositionInsertLength) {
		this.lastPositionInsertLength = lastPositionInsertLength;
	}

	/**
	 * 
	 * If this indelMut happens at the 3' end of this object, append this object
	 *  
	 * @title appendIndel
	 * @createdDate 2020-11-05 22:30
	 * @lastModifiedDate 2020-11-05 22:30
	 * @author evolgen
	 *   
	 * @param indelMut
	 * @return
	 * @return boolean
	 */
	public boolean appendIndelAtThreePrimeEnd(Mutation indelMut) {
		boolean ok = false;
		
		if (indelMut.isInsertion() && this.isInsertion()) {
			
			int endPos = this.pos + indelLength;
			// -6938A和A6939AC也符合indelMut.getPosition() ==
			// endPos，但是不应该合并，所以需要加上两个突变的ancestralAllele都是"-"的条件
			if (indelMut.getPosition() == endPos && this.ancestralAllele.equals(indelString)
					&& indelMut.ancestralAllele.equals(indelString)) {
				
				this.indelLength   += indelMut.getIndelLength();
				
				this.ancestralAllele += indelMut.ancestralAllele;
				this.derivedAllele   += indelMut.derivedAllele;
				if (indelMut.getLastPositionInsertLength() > 0) {
					this.setLastPositionInsertLength(indelMut.getLastPositionInsertLength());
				}
				
				this.ancestralAllele = replaceAll​(this.ancestralAllele, 1, indelString, "");
				
				if (indelMut.isRecFlag() != this.isRecFlag()) {
					// System.out.println("Warning! indelMut.isRecFlag() = " + indelMut.isRecFlag() + " this recFlag = " + this.isRecFlag() + " mutSize = " + getMutSize() + " " + toString());
					
					setRecFlag(true);
				}
				
				ok = true;
			}
		}
		else {
			if (indelMut.isDeletion() && this.isDeletion()) {
				
				int endPos = this.pos + indelLength;
				// TA22926T和GTTTAGGA22927-也符合indelMut.getPosition() ==
				// endPos，但是不应该合并，所以需要加上两个突变的derivedAllele都是"-"的条件
				if (indelMut.getPosition() == endPos && this.derivedAllele.equals(indelString)
						&& indelMut.derivedAllele.equals(indelString)) {
					
					this.indelLength     += indelMut.getIndelLength();
					
					this.ancestralAllele += indelMut.ancestralAllele;
					this.derivedAllele   += indelMut.derivedAllele;
					
					this.derivedAllele = replaceAll​(this.derivedAllele, 1, indelString, "");
					
					if (indelMut.isRecFlag() != this.isRecFlag()) {
						// System.out.println("Warning! indelMut.isRecFlag() = " + indelMut.isRecFlag() + " this recFlag = " + this.isRecFlag() + " mutSize = " + getMutSize() + " " + toString());
						
						setRecFlag(true);
					}
					
					ok = true;
				}
			}
		}
		
		return ok;
	}
	
	public boolean appendIndelAtFivePrimeEnd(Mutation indelMut) {
		boolean ok = false;
		
		if (indelMut.isInsertion() && this.isInsertion()) {
			
			int endPos = indelMut.getPosition() + indelMut.getIndelLength();
			
			if (this.pos == endPos) {
				this.indelLength += indelMut.getIndelLength();
				
				this.ancestralAllele = indelMut.ancestralAllele + this.ancestralAllele;
				this.derivedAllele   = indelMut.derivedAllele   + this.derivedAllele;
				
				this.pos = indelMut.getPosition();
				
				if (indelMut.isRecFlag() != this.isRecFlag()) {
					// System.out.println("Warning! indelMut.isRecFlag() = " + indelMut.isRecFlag() + " this recFlag = " + this.isRecFlag() + " mutSize = " + getMutSize() + " " + toString());
					setRecFlag(true);
				}
				ok = true;
			}
		}
		else {
			if (indelMut.isDeletion() && this.isDeletion()) {
				int endPos = indelMut.getPosition() + indelMut.getIndelLength();
				
				if (this.pos == endPos) {
					this.indelLength += indelMut.getIndelLength();
					
					this.ancestralAllele = indelMut.ancestralAllele + this.ancestralAllele;
					this.derivedAllele   = indelMut.derivedAllele   + this.derivedAllele;
					
					this.derivedAllele = replaceAll​(this.derivedAllele, 1, indelString, "");
					this.pos = indelMut.getPosition();
					
					if (indelMut.isRecFlag() != this.isRecFlag()) {
						// System.out.println("Warning! indelMut.isRecFlag() = " + indelMut.isRecFlag() + " this recFlag = " + this.isRecFlag() + " mutSize = " + getMutSize() + " " + toString());
						setRecFlag(true);
					}
					ok = true;
				}
			}
		}
		
		return ok;
	}
	
	/**
	 * fromIndex - the index from which to start the search.
	 *  
	 * @title replaceAll​
	 * @createdDate 2020-11-03 17:39
	 * @lastModifiedDate 2020-11-03 17:39
	 * @author evolgen
	 *   
	 * @param target
	 * @param fromIndex
	 * @param matcher
	 * @param replacement
	 * @return
	 * @return String
	 */
	protected String replaceAll​(String target, int fromIndex, String matcher, String replacement) {

		int matcherLength = matcher.length();

		int index = -1;
		while ((index = target.indexOf(matcher, fromIndex)) != -1) {

			target = target.substring(0, index) + replacement + target.substring(index + matcherLength);

		}

		return target;
	}
	
	// 0-based, for the reference genome.
	public int getPosition() {
		return pos;
	}
	
	public int getIndelLength() {
		return indelLength;
	}
	
	public boolean isInsertion() {
		boolean insertion = false;
		
		int length = mutTypes.length;
		for (int i = 0; i < length; i ++) {
			MutationType mutType = mutTypes[i];
			
			if (mutType == MutationType.INSERTION) {
				insertion = true;
				break;
			}
			
			if (mutType == null) break;
			
		}
		
		return insertion;
	}
	
	public boolean isDeletion() {
		boolean deletion = false;
		
		int length = mutTypes.length;
		for (int i = 0; i < length; i ++) {
			MutationType mutType = mutTypes[i];
			
			if (mutType == MutationType.DELETION) {
				deletion = true;
				break;
			}
			
			if (mutType == null) break;
			
		}
		
		return deletion;
	}
	
	public boolean isIndel() {
		boolean indel = false;
		
		int length = mutTypes.length;
		for (int i = 0; i < length; i ++) {
			MutationType mutType = mutTypes[i];
			
			if (mutType == MutationType.DELETION || mutType == MutationType.INSERTION) {
				indel = true;
				break;
			}
			
			if (mutType == null) break;
			
		}
		
		return indel;
	}
	
	/**
	 * 0-based, for the reference genome.
	 * 
	 * @param pos
	 * @param ancestralAlleleChar
	 * @param derivedAlleleChar
	 * @throws IllegalArgumentException
	 */
	public void setInfoOfMutation(int pos, char ancestralAlleleChar, char derivedAlleleChar) throws IllegalArgumentException {
		if (pos < 0) throw new IllegalArgumentException();
		
		this.ancestralAllele = String.valueOf(ancestralAlleleChar);
		this.derivedAllele   = String.valueOf(derivedAlleleChar);
		
		this.pos = pos;
		
		if (ancestralAlleleChar == indel) {
			
			indelLength = 1;
			setMutationType(MutationType.INSERTION);
			
		}
		else {
			if (derivedAlleleChar == indel) {
				
				indelLength = 1;
				setMutationType(MutationType.DELETION);
				
			}
			else {
				
				if (isTransition(ancestralAlleleChar, derivedAlleleChar)) {
					
					setMutationType(MutationType.TRANSITION);
					
				}
				else {
					
					if (isTransversion(ancestralAlleleChar, derivedAlleleChar)) {
						
						setMutationType(MutationType.TRANSVERTION);
						
					}
					
				}
			}
		}
	}
	
	/**
	 * Pos: 0-based
	 * 
	 * A1405T
	 * 
	 * Deletion
	 * A14573-
	 * AC1903-
	 * A..T2856delta7
	 * 
	 * Insertion
	 * -43089A
	 * -43089TC
	 * -86456T..G84
	 */
	public void setInfoOfMutation(int pos, String ancestralAllele, String derivedAllele) throws IllegalArgumentException {
		if (pos <= 0) throw new IllegalArgumentException();
		
		this.ancestralAllele = ancestralAllele;
		this.derivedAllele   = derivedAllele;
		
		this.pos = pos;
		
		int ancestralAllele_length = ancestralAllele.length();
		int   derivedAllele_length =   derivedAllele.length();
		
		if (ancestralAllele_length == 1 && ancestralAllele_length == derivedAllele_length) {
			setInfoOfMutation(pos, ancestralAllele.charAt(0), derivedAllele.charAt(0));
		}
		else {
			
			int suspensionPointsIndex = derivedAllele.indexOf("..");
			
			if (ancestralAllele_length < derivedAllele_length) {
				indelLength = derivedAllele_length - ancestralAllele_length;
				
				setMutationType(MutationType.INSERTION);
			}
			else if (derivedAllele.equals(indelString)) {
				indelLength = ancestralAllele_length - derivedAllele_length + 1;
				
				setMutationType(MutationType.DELETION);
			}
			else if (ancestralAllele_length > derivedAllele_length) {
				indelLength = ancestralAllele_length - derivedAllele_length;
				
				setMutationType(MutationType.DELETION);
			}
		}
	}
	
	/**
	 * If this type was already set, it will be ignored.
	 */
	public void setMutationType(MutationType type) {
		
		int length = mutTypes.length;
		
		for (int i = 0; i < length; i ++) {
			
			if (mutTypes[i] == type) {
				// The mutation type was already set.
				break;
			}
			else {
				
				if (mutTypes[i] == null) {
					mutTypes[i] = type;
					break;
				}
				
			}
		}
		
	}
	
	public void print() {
		String str = toString() + " recFlag " + isRecFlag() + " mutSize " + getMutSize();
		System.out.println(str);
	}
	
	/**
	 * Please note that, the output position is 1-based.
	 * 
	 * A1405T
	 * 
	 * Deletion
	 * A14573-
	 * TTTCGA1903-
	 * 
	 * Insertion
	 * -43089A
	 * -43089TTTCGA
	 */
	public String toString() {
		String str = ancestralAllele + Integer.toString(pos + 1) + derivedAllele;
		
		return str;
	}
	
	/**
	 * Please note that, the position in the string is 1-based.
	 * It is transited as 0-based.
	 * 
	 * A1405T
	 * 
	 * Deletion
	 * A14573-
	 * TTTCGA1903-
	 * 
	 * Insertion
	 * -43089A
	 * -43089TTTCGA
	 */
	public static Mutation parseMutation(String str) {
		boolean zeroBased = false;
		
		// In the string, the position is 1-based.
		return parseMutation(str, zeroBased);
	}
	
	/**
	 * Please note that, the position in the string is 1-based.
	 * It is transited as 0-based.
	 * 
	 * A1405T
	 * 
	 * Deletion
	 * A14573-
	 * TTTCGA1903-
	 * 
	 * Insertion
	 * -43089A
	 * -43089TTTCGA
	 */
	public static Mutation parseMutation(String str, boolean zeroBased) {
		int strLength = str.length();
		
		int firstDigitIndex = -1; // 0-based, inclusive
		for (int i = 0; i < strLength; i ++) {
			char c = str.charAt(i);
			if (Character.isDigit(c)) {
				firstDigitIndex = i;
				break;
			}
		}
		
		int lastDigitIndex = -1; // 0-based, exclusive
		for (int i = firstDigitIndex + 1; i < strLength; i ++) {
			char c = str.charAt(i);
			if (! Character.isDigit(c)) {
				lastDigitIndex = i;
				break;
			}
		}
		
		String ancestralAllele = str.substring(0, firstDigitIndex);
		String   derivedAllele = str.substring(lastDigitIndex);
		
		int pos = -1;
		if (zeroBased) {
			pos = Integer.parseInt(str.substring(firstDigitIndex, lastDigitIndex));
		}
		else {
			pos = Integer.parseInt(str.substring(firstDigitIndex, lastDigitIndex)) - 1; // Transited as 0-based.
		}
		
		Mutation mut = new Mutation(pos, ancestralAllele, derivedAllele);
		
		return mut;
	}
}
