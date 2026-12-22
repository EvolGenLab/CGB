package egps.module.ncov.calculator.likelihood;

import java.util.StringJoiner;

import egps.module.evoltree.mutation.IMutation;

public class GenomicRegion {

	private final String name;
	// One-based
	private final int startPos;
	// One-based
	private final int endPos;

	private final int length;

	private boolean isCoding;

	protected int numOfMutations = 0;


	/**
	 * In order to promote conveniently use, all this postion is one-based.
	 * 
	 * @param name
	 * @param startPos
	 * @param endPos
	 * @param isCoding
	 */
	public GenomicRegion(String name, int startPos, int endPos, boolean isCoding) {
		super();
		this.name = name;
		this.startPos = startPos;
		this.endPos = endPos;
		this.isCoding = isCoding;
		this.length = endPos - startPos + 1;
	}

	public String getName() {
		return name;
	}

	public int getStartPos() {
		return startPos;
	}

	public int getEndPos() {
		return endPos;
	}

	public boolean isCoding() {
		return isCoding;
	}

	public int getLength() {
		return length;
	}

	public boolean contains(int oneBasedPostion) {
		return oneBasedPostion >= startPos && oneBasedPostion <= endPos;
	}

	public boolean contains(IMutation mutation) {
		return contains(mutation.getPosition());
	}

	@Override
	public String toString() {
		StringJoiner stringJoiner = new StringJoiner("\t");

		stringJoiner.add(name).add("#muts").add(String.valueOf(numOfMutations)).add("length")
				.add(String.valueOf(getLength()));

		return stringJoiner.toString();
	}

}
