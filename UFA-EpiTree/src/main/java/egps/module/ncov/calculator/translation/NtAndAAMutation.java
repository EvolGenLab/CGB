package egps.module.ncov.calculator.translation;

/**
 * 存储从核苷酸突变和对应氨基酸突变的一个数据结构
 * 
 * @title AAMutation
 * @createdDate 2020-12-23 14:14
 * @lastModifiedDate 2020-12-23 14:14
 * @author yjn
 * @since 1.7
 * 
 */
public class NtAndAAMutation implements Comparable<NtAndAAMutation> {

	/**
	 * 突变前的氨基酸状态
	 */
	String AAorigin;
	/**
	 * 突变后的氨基酸状态
	 */
	String AAdestination;

	/**
	 * 在CDS中对应的位置
	 */
	int CDSPosition;

	/**
	 * 所在的CDS的名称
	 */
	String cDSName;

    String ntOrigin;
    
    String ntDestination;
    
    int ntPosition;
	
	public String getAAOrigin() {
		return AAorigin;
	}

	public void setAAOrigin(String origin) {
		this.AAorigin = origin;
	}

	public String getAADestination() {
		return AAdestination;
	}

	public void setAADestination(String destination) {
		this.AAdestination = destination;
	}

	public int getCDSPosition() {
		return CDSPosition;
	}

	public void setCDSPosition(int cDSPosition) {
		CDSPosition = cDSPosition;
	}

	public String getcDSName() {
		return cDSName;
	}

	public void setcDSName(String cDSName) {
		this.cDSName = cDSName;
	}

	
	
	public String getNtOrigin() {
		return ntOrigin;
	}

	public void setNtOrigin(String ntOrigin) {
		this.ntOrigin = ntOrigin;
	}

	public String getNtDestination() {
		return ntDestination;
	}

	public void setNtDestination(String ntDestination) {
		this.ntDestination = ntDestination;
	}

	public int getNtPosition() {
		return ntPosition;
	}

	public void setNtPosition(int ntPosition) {
		this.ntPosition = ntPosition;
	}

	public String getAAmut() {
		return AAorigin + CDSPosition + AAdestination;
	}

	public String getNtMut() {
		return ntOrigin+ntPosition+ntDestination;
	}
	
	/**   
	 * <p>Title: compareTo</p>   
	 * <p>Description: 
	 *   先按CDS名字排，然后按位置排
	 * </p>   
	 * @param o
	 * @return   
	 * @see java.lang.Comparable#compareTo(java.lang.Object)   
	 *
	 */ 
	@Override
	public int compareTo(NtAndAAMutation o) {
		int flag = this.getcDSName().compareTo(o.getcDSName());

		if (flag == 0) {
			if (this.getCDSPosition() <o.getCDSPosition()) {
				return -1;
			} else if (this.getCDSPosition() < o.getCDSPosition()) {
				return 1;
			} else {
				return 0;
			}
		} else {
			return flag;
		}
		
	}

}
