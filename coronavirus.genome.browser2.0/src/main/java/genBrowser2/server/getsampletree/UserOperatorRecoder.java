package genBrowser2.server.getsampletree;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 用户操作记录类。一个tab需要对应一个用户操作记录的实例。
 * 
 * @title UserOperatorRecoder
 * @createdDate 2022-10-19 20:40
 * @lastModifiedDate 2022-10-19 20:40
 * @author yjn
 * @since 1.7
 * 
 */
public class UserOperatorRecoder implements Cloneable {
	/**
	 * 是否进行了性别过滤
	 */
	boolean hasDoneSexFilter = false;
	/**
	 * 是否进行了年龄过滤
	 */
	boolean hasDondAgeFilter = false;
	/**
	 * 是否进行了日期过滤
	 */
	boolean hasDoneDateFilter = false;
	/**
	 * 是否进行了国家过滤
	 */
	boolean hasDoneCountryFilter = false;

	/**
	 * 记录搜索词条，因用户可能进行多次搜索，所以需用使用List<String>进行记录
	 */
	List<String> searchCriteria = new ArrayList<>();

	/**
	 * 和searchCriteria列表内的元素一一对应，指示搜索词条搜索后，用户是否按过搜索过滤按钮。
	 */
	List<Boolean> isSearchCriteriaFiltered = new ArrayList<>();

	/**
	 * 性别过滤相关,可选状态为M,F,U,MF,MU,FU,MFU
	 */
	String sexSelectString = "MFU";

	/**
	 * 日期过滤相关,dateStar和dateEnd的格式为"yyyy-MM-dd"
	 */

	String dateStart;
	String dateEnd;

	/**
	 * 年龄过滤相关
	 */
	int ageStart;
	int ageEnd;

	/**
	 * 国家过滤相关,记录需要保留的国家的Code
	 */
	List<Integer> countryCodeList = new ArrayList<Integer>();

	/**
	 * 除搜索外的选中节点,也就是用户点击选中的节点,这里的节点只有在按下搜索过滤按钮才需要过滤
	 */
	String[] selfSelectedNodes;
	String[] descendantSelectedNodes;

	/**
	 * collapse节点信息
	 */
	List<String> collapsedNodes = new ArrayList<String>();

	/**
	 * 枝长显示方式，0为Time，1为Mutation，2为Divergence
	 */
	int branchLegthType = 0;
	
	
	public UserOperatorRecoder() {
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("\nUserOperatorRecoder\n [hasDoneSexFilter=");
		builder.append(hasDoneSexFilter);
		builder.append(", hasDondAgeFilter=");
		builder.append(hasDondAgeFilter);
		builder.append(", hasDoneDateFilter=");
		builder.append(hasDoneDateFilter);
		builder.append(", hasDoneCountryFilter=");
		builder.append(hasDoneCountryFilter);
		builder.append(", searchCriteria=");
		builder.append(searchCriteria);
		builder.append(", isSearchCriteriaFiltered=");
		builder.append(isSearchCriteriaFiltered);
		builder.append(", sexSelectString=");
		builder.append(sexSelectString);
		builder.append(", dateStart=");
		builder.append(dateStart);
		builder.append(", dateEnd=");
		builder.append(dateEnd);
		builder.append(", ageStart=");
		builder.append(ageStart);
		builder.append(", ageEnd=");
		builder.append(ageEnd);
		builder.append(", countryCodeList=");
		builder.append(countryCodeList);
		builder.append(", selfSelectedNodes=");
		builder.append(Arrays.toString(selfSelectedNodes));
		builder.append(", descendantSelectedNodes=");
		builder.append(Arrays.toString(descendantSelectedNodes));
		builder.append(", collapsedNodes=");
		builder.append(collapsedNodes);
		builder.append(", branchLegthType=");
		builder.append(branchLegthType);
		builder.append("]");
		return builder.toString();
	}

	@Override
	protected UserOperatorRecoder clone() throws CloneNotSupportedException {
		UserOperatorRecoder ret = new UserOperatorRecoder();

		ret.hasDondAgeFilter = this.hasDondAgeFilter;
		ret.hasDoneCountryFilter = this.hasDoneCountryFilter;
		ret.hasDoneDateFilter = this.hasDoneDateFilter;
		ret.hasDoneSexFilter = this.hasDoneSexFilter;

		ret.searchCriteria = new ArrayList<>(this.searchCriteria);
		ret.isSearchCriteriaFiltered = new ArrayList<>(this.isSearchCriteriaFiltered);
		ret.sexSelectString = this.sexSelectString;

		ret.ageEnd = this.ageEnd;
		ret.ageStart = this.ageStart;
		ret.branchLegthType = this.branchLegthType;
		ret.collapsedNodes = new ArrayList<>(this.collapsedNodes);
		ret.selfSelectedNodes = this.selfSelectedNodes;
		ret.descendantSelectedNodes = this.descendantSelectedNodes;
		ret.countryCodeList = new ArrayList<>(this.countryCodeList);
		ret.dateEnd = this.dateEnd;
		ret.dateStart = this.dateStart;

		return ret;
	}

	public List<String> getSearchCriteria() {
		return searchCriteria;
	}

	public void setSearchCriteria(List<String> searchCriteria) {
		this.searchCriteria = searchCriteria;
	}

	public List<Boolean> getIsSearchCriteriaFiltered() {
		return isSearchCriteriaFiltered;
	}

	public void setIsSearchCriteriaFiltered(List<Boolean> isSearchCriteriaFiltered) {
		this.isSearchCriteriaFiltered = isSearchCriteriaFiltered;
	}

	public String getSexSelectlString() {
		return sexSelectString;
	}

	public void setSexSelectlString(String sexSelectlString) {
		this.sexSelectString = sexSelectlString;
	}

	public String getDateStart() {
		return dateStart;
	}

	public void setDateStart(String dateStart) {
		this.dateStart = dateStart;
	}

	public String getDateEnd() {
		return dateEnd;
	}

	public void setDateEnd(String dateEnd) {
		this.dateEnd = dateEnd;
	}

	public int getAgeStart() {
		return ageStart;
	}

	public void setAgeStart(int ageStart) {
		this.ageStart = ageStart;

	}

	public int getAgeEnd() {
		return ageEnd;
	}

	public void setAgeEnd(int ageEnd) {
		this.ageEnd = ageEnd;

	}

	public List<Integer> getCountryCodeList() {
		return countryCodeList;
	}

	public void setCountryCodeList(List<Integer> countryNames) {
		this.countryCodeList = countryNames;
	}

	public String[] getSelfSelectedNodes() {
		return selfSelectedNodes;
	}

	public void setSelfSelectedNodes(String[] selfSelectedNodes) {
		this.selfSelectedNodes = selfSelectedNodes;
	}

	public String[] getDescendantSelectedNodes() {
		return descendantSelectedNodes;
	}

	public void setDescendantSelectedNodes(String[] descendantSelectedNodes) {
		this.descendantSelectedNodes = descendantSelectedNodes;
	}

	public List<String> getCollapsedNodes() {
		return collapsedNodes;
	}

	public void setCollapsedNodes(List<String> collapsedNodes) {
		this.collapsedNodes = collapsedNodes;
	}

	/**
	 * 枝长显示方式，0为Time，1为Mutation，2为Divergence
	 */
	public int getBranchLegthType() {
		return branchLegthType;
	}

	public void setBranchLegthType(int branchLegthType) {
		this.branchLegthType = branchLegthType;
	}

	public boolean hasDoneSexFilter() {
		return hasDoneSexFilter;
	}

	public void setHadDoneSexfilter(boolean hasDoneSexFilter) {
		this.hasDoneSexFilter = hasDoneSexFilter;
	}

	public boolean hasDoneAgefilter() {
		return hasDondAgeFilter;
	}

	public void setHasDoneAgefilter(boolean hasDoneAgeFilter) {
		this.hasDondAgeFilter = hasDoneAgeFilter;
	}

	public boolean hasDoneDatefilter() {
		return hasDoneDateFilter;
	}

	public void setHasDoneDatefilter(boolean hasDoneDateFilter) {
		this.hasDoneDateFilter = hasDoneDateFilter;
	}

	public boolean hasDoneCountryfilter() {
		return hasDoneCountryFilter;
	}

	public void setHasDoneCountryfilter(boolean hasDoneCountryFilter) {
		this.hasDoneCountryFilter = hasDoneCountryFilter;
	}

	/**
	 * 
	 * 返回是否进行过搜索的操作
	 * 
	 * @title hasDoneSearchFiltered
	 * @createdDate 2022-11-15 16:01
	 * @lastModifiedDate 2022-11-15 16:01
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return boolean
	 */
	public boolean hasDoneSearchFiltered() {
		for (Boolean boolean1 : isSearchCriteriaFiltered) {
			if (boolean1) {
				return true;
			}
		}
		return false;
	}

	/**
	 * 
	 * 返回是否进行过过滤操作，包括针对叶子节点的过滤和搜索结果的过滤
	 * 
	 * @title isFiltered
	 * @createdDate 2022-10-27 19:41
	 * @lastModifiedDate 2022-10-27 19:41
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return boolean
	 */
	public boolean hasUserFilterOperations() {
		if (hasUserLeafSpecificFilterOperations()) {
			return true;
		}

		if (hasSearchResultsFilterOperations()) {
			return true;
		}

		return false;
	}
	
	public boolean hasUserLeafSpecificFilterOperations() {
		if (hasDoneSexFilter || hasDoneDateFilter || hasDondAgeFilter || hasDoneCountryFilter) {
			return true;
		}
		
		return false;
	}

	public boolean hasSearchResultsFilterOperations() {
		for (Boolean boolean1 : isSearchCriteriaFiltered) {
			if (boolean1) {
				return true;
			}
		}
		return false;
	}

}
