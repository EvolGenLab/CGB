package egps.module.ncov.model.structure;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.treelightmodel.DefaultNode;

public class Node4BasicNCov19 extends DefaultNode {

	protected List<IMutation4Rec> mutations;

	private String accessionNumber;

	private LocalDate localDate;

	private char sexual;

	private double age;

	private int countryCode = -1;
	private String countryName;

	private String province;

	private int confidenceIntervalUpwardOffset = -1;
	private int confidenceIntervalDownwardOffset = -1;

	
	private final CGBID cgbid = new CGBID();

	public Node4BasicNCov19() {

	}

	public Node4BasicNCov19(String string) {
		this.name = string;
	}

	/**
	 * @return the {@link #mutations}
	 */
	public List<IMutation4Rec> getMutations() {
		return mutations;
	}

	/**
	 * @param mutations the {@link #mutations} to set
	 */
	public void setMutations(List<IMutation4Rec> mutations) {
		this.mutations = mutations;
	}

	/**
	 * @return the {@link #accessionNumber}
	 */
	public String getAccessionNumber() {
		return accessionNumber;
	}

	/**
	 * @param accessionNumber the {@link #accessionNumber} to set
	 */
	public void setAccessionNumber(String accessionNumber) {
		this.accessionNumber = accessionNumber;
	}

	public LocalDate getLocalDate() {
		return localDate;
	}

	public void setLocalDate(LocalDate localDate) {
		this.localDate = localDate;

	}

	/**
	 * @return the {@link #sexual}
	 */
	public char getSexual() {
		return sexual;
	}

	/**
	 * @param sexual the {@link #sexual} to set
	 */
	public void setSexual(char sexual) {
		this.sexual = sexual;
	}

	/**
	 * @return the {@link #age}
	 */
	public double getAge() {
		return age;
	}

	/**
	 * @param age the {@link #age} to set
	 */
	public void setAge(double age) {
		this.age = age;
	}

	/**
	 * @return the {@link #countryCode}
	 */
	public int getCountryCode() {
		return countryCode;
	}

	/**
	 * @param countryCode the {@link #countryCode} to set
	 */
	public void setCountryCode(int countryCode) {
		this.countryCode = countryCode;
	}

	/**
	 * @return the {@link #province}
	 */
	public String getProvince() {
		return province;
	}

	/**
	 * @param province the {@link #province} to set
	 */
	public void setProvince(String province) {
		this.province = province;
	}

	/**
	 * @return the {@link #confidenceIntervalUpwardOffset}
	 */
	public int getConfidenceIntervalUpwardOffset() {
		return confidenceIntervalUpwardOffset;
	}

	/**
	 * @param confidenceIntervalUpwardOffset the
	 *                                       {@link #confidenceIntervalUpwardOffset}
	 *                                       to set
	 */
	public void setConfidenceIntervalUpwardOffset(int confidenceIntervalUpwardOffset) {
		this.confidenceIntervalUpwardOffset = confidenceIntervalUpwardOffset;
	}

	/**
	 * @return the {@link #confidenceIntervalDownwardOffset}
	 */
	public int getConfidenceIntervalDownwardOffset() {
		return confidenceIntervalDownwardOffset;
	}

	/**
	 * @param confidenceIntervalDownwardOffset the
	 *                                         {@link #confidenceIntervalDownwardOffset}
	 *                                         to set
	 */
	public void setConfidenceIntervalDownwardOffset(int confidenceIntervalDownwardOffset) {
		this.confidenceIntervalDownwardOffset = confidenceIntervalDownwardOffset;
	}

	/**
	 * @return the {@link #countryName}
	 */
	public String getCountryName() {
		return countryName;
	}

	/**
	 * @param countryName the {@link #countryName} to set
	 */
	public void setCountryName(String countryName) {
		this.countryName = countryName;
	}

	@Override
	public String toString() {
		return getCGBID();
	}

	public int getCgbIDFirst() {
		return cgbid.cgbIDFirst;
	}

	public void setCgbIDFirst(int cgbIDFirst) {
		this.cgbid.cgbIDFirst = cgbIDFirst;
	}

	public int getCgbIDLast() {
		return cgbid.cgbIDLast;
	}

	public void setCgbIDLast(int cgbIDLast) {
		this.cgbid.cgbIDLast = cgbIDLast;
	}

	/**
	 * 得到字符串形式的CGBID。 注意：不要通过 字符串的比较来确定 两个节点的CGBID相等。而是要通过比较两个Integer的值来比较。
	 * 可以使用 {@link #cgbIDequals(egps.valuable.CGBNodeUtil)}
	 * @return
	 */
	public String getCGBID() {
		return cgbid.toString();
	}
	
	public CGBID getCGBIDInstance() {
		return cgbid;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + Objects.hash(getCgbIDFirst(), getCgbIDLast());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!super.equals(obj)) {
			return false;
		}
		if (getClass() != obj.getClass()) {
			return false;
		}
		Node4BasicNCov19 other = (Node4BasicNCov19) obj;
		return getCgbIDFirst() == other.getCgbIDFirst() && getCgbIDLast() == other.getCgbIDLast();
	}

//
//	public static void main(String[] args) {
//		Node4BasicNCov19 node = new Node4BasicNCov19();
//
//		node.cgbIDFirst = 1239;
//		node.cgbIDLast = 444;
//		
//		node.addChild(new Node4BasicNCov19());
//
//		System.out.println(node.getCGBID());
//	}
}
