package egps.module.ncov.model.entity;

public class AgeEntity {

	/** Inclusive*/
	double from;
	/** Exclusive*/
	double to;
	
	String currentColorHexString ;
	String defaultColorHexString;
	
	public double getFrom() {
		return from;
	}
	public void setFrom(double from) {
		this.from = from;
	}
	public double getTo() {
		return to;
	}
	public void setTo(double to) {
		this.to = to;
	}
	public String getCurrentColorHexString() {
		return currentColorHexString;
	}
	public void setCurrentColorHexString(String currentColorHexString) {
		this.currentColorHexString = currentColorHexString;
	}
	public String getDefaultColorHexString() {
		return defaultColorHexString;
	}
	public void setDefaultColorHexString(String defaultColorHexString) {
		this.defaultColorHexString = defaultColorHexString;
	}
	
	
}
