package egps.module.ncov.io.sarscov2;

import egps.module.evoldistoperator.util.QuickDistUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;

public class Mutation implements IMutation4Rec{

	/**
	 * Note: this is 1-based both inclose index!
	 */
	int position;

	String origin = "";

	String destination = "";

	boolean recFlag = false;

	int mutationSize = 0;
	int lastPositionInsertLength = 0;

	public int getMutationSize() {
		return mutationSize;
	}

	public void setMutationSize(int mutationSize) {
		this.mutationSize = mutationSize;
	}

	public boolean isRecFlag() {
		return recFlag;
	}

	public void setRecFlag(boolean recFlag) {
		this.recFlag = recFlag;
	}

	public Mutation() {
	}

	public Mutation(int position, String origin, String destination) {
		this.position = position;
		this.origin = origin;
		this.destination = destination;
	}

	public int getPosition() {
		return position;
	}

	public void setPosition(int position) {
		this.position = position;
	}

	public String getAncestralState() {
		return origin;
	}

	public void setAncestralState(String origin) {
		this.origin = origin;
	}

	public String getDerivedState() {
		return destination;
	}

	public void setDerivedState(String destination) {
		this.destination = destination;
	}

	@Override
	public String toString() {
		String newOrigin = origin;
		if (origin.length() > 3) {
			newOrigin = origin.substring(0, 1) + "..." + origin.substring(origin.length() - 1);
		}
		String newDestination = destination;
		if (destination.length() > 3) {
			newDestination = destination.substring(0, 1) + "..." + destination.substring(destination.length() - 1);
		}
		return newOrigin + "" + position + "" + newDestination;

	}

	public String getFullInformation() {
		return origin + "" + position + "" + destination;
	}

	@Override
	public boolean equals(Object obj) {
		if (obj instanceof IMutation) {
			IMutation other = (IMutation) obj;

			if (position == other.getPosition()) {
				return QuickDistUtil.judgeTwoAllelesIdentities(origin, other.getAncestralState())
						&& QuickDistUtil.judgeTwoAllelesIdentities(destination, other.getDerivedState());
			} else {
				return false;
			}

		} else {
			return false;
		}
	}

	@Override
	public int hashCode() {
		return origin.hashCode() + position + destination.hashCode();
	}

	@Override
	public int compareTo(IMutation o) {
		return this.getPosition() - o.getPosition();
	}

	@Override
	public int getLastPositionInsertLength() {
		return lastPositionInsertLength;
	}

	@Override
	public void setLastPositionInsertLength(int insertLen) {
		this.lastPositionInsertLength = insertLen;
	}
}
