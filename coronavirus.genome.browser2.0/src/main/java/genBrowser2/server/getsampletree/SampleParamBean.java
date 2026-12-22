package genBrowser2.server.getsampletree;

import java.util.List;

public class SampleParamBean {
	
	int width;
	int height;
	String cgbid;
	boolean zip;
	int xDensity;
	int yDensity;

	List<String> searchCriteria;
	List<Boolean> isSearchCriteriaFiltered;

	boolean hasDoneSexFilter = false;
	String sexSelect;

	boolean hasDoneDateFilter = false;
	String dateStart;
	String dateEnd;

	boolean hasDoneAgeFilter = false;
	int ageStart;
	int ageEnd;

	boolean hasDoneCountryFilter = false;
	List<Integer> countryCodes;

	String[] selfSelectedNodes;
	String[] descendantSelectedNode = new String[0];

	List<String> collapsedNodes;

	int branchLengthType = 0;

	public SampleParamBean() {

	}

	public int getWidth() {
		return width;
	}

	public void setWidth(int width) {
		this.width = width;
	}

	public int getHeight() {
		return height;
	}

	public void setHeight(int height) {
		this.height = height;
	}

	public String getCgbid() {
		return cgbid;
	}

	public void setCgbid(String cgbid) {
		this.cgbid = cgbid;
	}

	public boolean isZip() {
		return zip;
	}

	public void setZip(boolean zip) {
		this.zip = zip;
	}

	public int getxDensity() {
		return xDensity;
	}

	public void setxDensity(int xDensity) {
		this.xDensity = xDensity;
	}

	public int getyDensity() {
		return yDensity;
	}

	public void setyDensity(int yDensity) {
		this.yDensity = yDensity;
	}

	public List<String> getSearchCriteria() {
		return searchCriteria;
	}

	public void setSearchCriteria(List<String> searchCriteria) {
		this.searchCriteria = searchCriteria;
	}

	public String getSexSelect() {
		return sexSelect;
	}

	public void setSexSelect(String sexSelect) {
		this.sexSelect = sexSelect;
	}

	public boolean isHasDoneSexFilter() {
		return hasDoneSexFilter;
	}

	public void setHasDoneSexFilter(boolean hasDoneSexFilter) {
		this.hasDoneSexFilter = hasDoneSexFilter;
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

	public boolean isHasDoneDateFilter() {
		return hasDoneDateFilter;
	}

	public void setHasDoneDateFilter(boolean hasDoneDateFilter) {
		this.hasDoneDateFilter = hasDoneDateFilter;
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

	public boolean isHasDoneAgeFilter() {
		return hasDoneAgeFilter;
	}

	public void setHasDoneAgeFilter(boolean hasDoneAgeFilter) {
		this.hasDoneAgeFilter = hasDoneAgeFilter;
	}

	public List<Integer> getCountryCodes() {
		return countryCodes;
	}

	public void setCountryCodes(List<Integer> countryCodes) {
		this.countryCodes = countryCodes;
	}

	public boolean isHasDoneCountryFilter() {
		return hasDoneCountryFilter;
	}

	public void setHasDoneCountryFilter(boolean hasDoneCountryFilter) {
		this.hasDoneCountryFilter = hasDoneCountryFilter;
	}

	public String[] getSelfSelectedNodes() {
		return selfSelectedNodes;
	}

	public void setSelfSelectedNodes(String[] selfSelectedNodes) {
		this.selfSelectedNodes = selfSelectedNodes;
	}

	public String[] getDescendantSelectedNode() {
		return descendantSelectedNode;
	}

	public void setDescendantSelectedNode(String[] descendantSelectedNode) {
		this.descendantSelectedNode = descendantSelectedNode;
	}

	public List<Boolean> getIsSearchCriteriaFiltered() {
		return isSearchCriteriaFiltered;
	}

	public void setIsSearchCriteriaFiltered(List<Boolean> isSearchCriteriaFiltered) {
		this.isSearchCriteriaFiltered = isSearchCriteriaFiltered;
	}

	public List<String> getCollapsedNodes() {
		return collapsedNodes;
	}

	public void setCollapsedNodes(List<String> collapsedNodes) {
		this.collapsedNodes = collapsedNodes;
	}

	public int getBranchLengthType() {
		return branchLengthType;
	}

	public void setBranchLengthType(int branchLengthType) {
		this.branchLengthType = branchLengthType;
	}

}
