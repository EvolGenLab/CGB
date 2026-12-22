package egps.bosscode;

import java.util.ArrayList;
import java.util.List;

public class DefaultBranch implements Branch, java.io.Serializable {
	protected int mutCapacity = 10;

	private double length, weight = 1.0e0;

	private String name;
	private int size;

	private boolean markedAsUsed = false;

	private List<Mutation> obj = new ArrayList<Mutation>(mutCapacity); // A1313T|T134A|A1234delta32|A23456-

	public int getSize() {
		return size;
	}

	public void setSize(int k) {
		size = k;
	}

	public void setLength(double a) {
		length = a;
	}

	public double getLength() {
		return length;
	}

	public void setWeight(double weight) {
		this.weight = weight;
	}

	public double getWeight() {
		return weight;
	}

	public void setUserObject(List<Mutation> a) {
		obj = a;
	}

	public List<Mutation> getUserObject() {
		return obj;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getName() {
		return name;
	}

	public String toString() {
		return null;
	}

	public void clear() {
		setLength(0.0e0);
		setWeight(1.0e0);
		setName(null);

//        setNumOfSNPs(0);
//        setNumOfInsDels(0);

		setSize(0);
	}

	/**
	 * shadow clone a node
	 */
	public Branch getClone() {
		DefaultBranch newBranch = new DefaultBranch();
		newBranch.setLength(getLength());
		newBranch.setName(getName());
		newBranch.setSize(getSize());

//        newBranch.setNumOfSNPs(    getNumOfSNPs());
//        newBranch.setNumOfInsDels( getNumOfInsDels());

		return newBranch;
	}

	public boolean isUsed() {
		return markedAsUsed;
	}

	public void markUsed(boolean option) {
		markedAsUsed = option;
	}

//	@Override
//	public int getNumOfSNPs() {
//		
//		return numOfSNPs;
//	}
//	
//	@Override
//	public int getNumOfInsDels() {
//		
//		return numOfInsDels;
//	}

//	@Override
//	public void setNumOfSNPs(int num) {
//		
//		this.numOfSNPs = num;
//	}
//	
//	@Override
//	public void setNumOfInsDels(int num) {
//		
//		this.numOfInsDels = num;
//	}
}
