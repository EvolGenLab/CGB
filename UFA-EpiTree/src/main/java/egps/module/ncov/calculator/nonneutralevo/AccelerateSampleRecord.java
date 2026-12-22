package egps.module.ncov.calculator.nonneutralevo;

import java.time.LocalDate;

/** 
 * 记录氨基酸突变加速样本的记录类
 *  
 * @title AAmutAccelerateSampleRecord
 * @createdDate 2020-12-30 14:52
 * @lastModifiedDate 2020-12-30 14:52
 * @author yjn
 * @since 1.7
 *   
 */
public class AccelerateSampleRecord implements Comparable<AccelerateSampleRecord>{
	String accessionNum;
	String isolate;
	String countryName;
	String province;
	double aaMutPerDay;
	double ntMutPerDay;
	int aaMutNum;
	int ntMutNum;
	int daylength;
	LocalDate startDate;
	LocalDate endDate;
    String aaMutString;
	String ntMutString;
	double pValue;
	double adjustP;
	String nodeID;
	int descendantNum;
	
	public String getAccessionNum() {
		return accessionNum;
	}
	public void setAccessionNum(String accessionNum) {
		this.accessionNum = accessionNum;
	}
	public String getIsolate() {
		return isolate;
	}
	public void setIsolate(String isolate) {
		this.isolate = isolate;
	}
	public String getCountryName() {
		return countryName;
	}
	public void setCountryName(String countryName) {
		this.countryName = countryName;
	}
	
	public String getProvince() {
		return province;
	}
	public void setProvince(String province) {
		this.province = province;
	}
	public double getAaMutPerDay() {
		return aaMutPerDay;
	}
	public void setAaMutPerDay(double aaMutPerDay) {
		this.aaMutPerDay = aaMutPerDay;
	}

	public double getNtMutPerDay() {
		return ntMutPerDay;
	}
	public void setNtMutPerDay(double ntMutPerDay) {
		this.ntMutPerDay = ntMutPerDay;
	}
	public int getAaMutNum() {
		return aaMutNum;
	}
	public void setAaMutNum(int aaMutNum) {
		this.aaMutNum = aaMutNum;
	}
	
	public int getNtMutNum() {
		return ntMutNum;
	}
	public void setNtMutNum(int ntMutNum) {
		this.ntMutNum = ntMutNum;
	}
	public int getDaylength() {
		return daylength;
	}
	public void setDaylength(int daylength) {
		this.daylength = daylength;
	}
	public LocalDate getStartDate() {
		return startDate;
	}
	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}
	public LocalDate getEndDate() {
		return endDate;
	}
	public void setEndDate(LocalDate endDate) {
		this.endDate = endDate;
	}
	
	public String getAaMutString() {
		return aaMutString;
	}
	public void setAaMutString(String aaMutString) {
		this.aaMutString = aaMutString;
	}

	
	public String getNtMutString() {
		return ntMutString;
	}
	public void setNtMutString(String ntMutString) {
		this.ntMutString = ntMutString;
	}
	
	
	public int getDescendantNum() {
		return descendantNum;
	}
	public void setDescendantNum(int descendantNum) {
		this.descendantNum = descendantNum;
	}
	public String getNodeID() {
		return nodeID;
	}
	public void setNodeID(String nodeID) {
		this.nodeID = nodeID;
	}
	public double getpValue() {
		return pValue;
	}
	public void setpValue(double pValue) {
		this.pValue = pValue;
	}
	
	public double getAdjustP() {
		return adjustP;
	}
	public void setAdjustP(double adjustP) {
		this.adjustP = adjustP;
	}
	/**   
	 * <p>Title: compareTo</p>   
	 * <p>Description: 
	 *    比较方法，方便根据每天的突变数对Record进行排序,sort后降序排序
	 * </p>   
	 * @param o
	 * @return   
	 * @see java.lang.Comparable#compareTo(java.lang.Object)   
	 *
	 */ 
	@Override
	public int compareTo(AccelerateSampleRecord o) {
		 if (this.getNtMutPerDay() > o.getNtMutPerDay()) {
             return -1;
         } else if (this.getNtMutPerDay()== o.getNtMutPerDay()) {
             return 0;
         } else {
             return 1;
         }
	}
	
	
}
