package egps.module.ncov.gui.filter;

/**
 * 这个函数用于存储filter相关的状态信息，以便点击clear进行恢复
 * 
 * @author yjn
 *
 */
public class FilterState {
	boolean sexfilter = false;
	boolean agefilter = false;
	boolean datefilter = false;
	boolean countryfilter = false;
	boolean dateLeafFilter = false;
	static int ageStart;
	static int ageEnd;
	static String dateStart;
	static String dateEnd;
	static String sexState;
	FilterCountryRecordor filterCountryRecordor= new FilterCountryRecordor();
	
	

	public void setSexFilterState(boolean sexfilter) {
		this.sexfilter = sexfilter;
	}

	public void setAgeFilterState(boolean agefilter) {
		this.agefilter = agefilter;
	}

	public void setDateFilterState(boolean datefilter) {
		this.datefilter = datefilter;
	}

	public void setCountryFilterState(boolean countryfilter) {
		this.countryfilter = countryfilter;
	}

	public boolean getSexFilterState() {
		return sexfilter;
	}

	public boolean getAgeFilterState() {
		return agefilter;
	}

	public boolean getDateFilterState() {
		return datefilter;
	}

	public boolean getCountryFilterState() {
		return countryfilter;
	}

	public void setAgeStart(int ageStart) {
		this.ageStart = ageStart;
	}

	public int getAgeStart() {
		return ageStart;
	}

	public void setAgeEnd(int ageEnd) {
		this.ageEnd = ageEnd;
	}

	public int getAgeEnd() {
		return ageEnd;
	}

	public void setDateStart(String dateStart) {
		this.dateStart = dateStart;
	}

	public String getDateStart() {
		return dateStart;
	}

	public void setDateEnd(String dateEnd) {
		this.dateEnd = dateEnd;
	}

	public String getDateEnd() {
		return dateEnd;
	}

	public void setSexState(String sexState) {
		this.sexState = sexState;
	}

	public String getSexState() {
		return sexState;
	}

	public FilterCountryRecordor getFilterCountryRecordor() {
		return filterCountryRecordor;
	}
	
	

	public void setFilterCountryRecordor(FilterCountryRecordor filterCountryRecordor) {
		this.filterCountryRecordor = filterCountryRecordor;
	}

	public boolean isDateLeafFilter() {
		return dateLeafFilter;
	}

	public void setDateLeafFilter(boolean dateLeafFilter) {
		this.dateLeafFilter = dateLeafFilter;
	}

}
