package egps.module.ncov.calculator.nonneutralevo;

import java.time.LocalDate;

/** 
 * ice-related面板的一条记录
 *  
 * @title LongTimeNoMutationRecord
 * @createdDate 2020-12-14 10:13
 * @lastModifiedDate 2020-12-14 10:13
 * @author yjn
 * @since 1.7
 *   
 */
public class LongTimeNoMutationRecord {

	String accessionNum;
	String isolate;
	String countryName;
	String province;
	LocalDate sampleDate;
	LocalDate startDate;
	int time;
	double pValue;
	double adjustP;
	
	
	
	public String getIsolate() {
		return isolate;
	}
	public void setIsolate(String isolate) {
		this.isolate = isolate;
	}
	public String getAccessionNum() {
		return accessionNum;
	}
	public void setAccessionNum(String accessionNum) {
		this.accessionNum = accessionNum;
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
	public LocalDate getSampleDate() {
		return sampleDate;
	}
	public void setSampleDate(LocalDate localDate) {
		this.sampleDate = localDate;
	}
	public LocalDate getStartDate() {
		return startDate;
	}
	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}
	public int getTime() {
		return time;
	}
	public void setTime(int time) {
		this.time = time;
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
	
	
	
}
