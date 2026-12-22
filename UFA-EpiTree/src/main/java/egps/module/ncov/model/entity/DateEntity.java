package egps.module.ncov.model.entity;

public class DateEntity {
	
	long fromDate;
	long toDate;
	
	String name = "";
	
	String currentColorHexString;
	String DefaultColorHexString;
	
	
	public long getFromDate() {
		return fromDate;
	}
	public void setFromDate(long fromDate) {
		this.fromDate = fromDate;
	}
	public long getToDate() {
		return toDate;
	}
	public void setToDate(long toDate) {
		this.toDate = toDate;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getCurrentColorHexString() {
		return currentColorHexString;
	}
	public void setCurrentColorHexString(String currentColorHexString) {
		this.currentColorHexString = currentColorHexString;
	}
	public String getDefaultColorHexString() {
		return DefaultColorHexString;
	}
	public void setDefaultColorHexString(String defaultColorHexString) {
		DefaultColorHexString = defaultColorHexString;
	}
	
	
}
