package egps.module.ncov.calculator.submitter;

/** 
 * 存储提交者信息。主要有日期和提交单位。
 *  
 * @title SubmitterInfo
 * @createdDate 2020-11-03 11:06
 * @lastModifiedDate 2020-11-03 11:06
 * @author yjn
 * @since 1.7
 *   
 */
public class SubmitterInfo {

	String submitDate;
	String submitter;
	String accessionNum;
	String leafName;
	
	public String getSubmitDate() {
		return submitDate;
	}
	public void setSubmitDate(String submitDate) {
		this.submitDate = submitDate;
	}
	public String getSubmitter() {
		return submitter;
	}
	public void setSubmitter(String submitter) {
		this.submitter = submitter;
	}
	public String getAccessionNum() {
		return accessionNum;
	}
	public void setAccessionNum(String accessionNum) {
		this.accessionNum = accessionNum;
	}
	public String getLeafName() {
		return leafName;
	}
	public void setLeafName(String leafName) {
		this.leafName = leafName;
	}
	
}
