package egps.module.ncov.model.entity;

public class GenderColorEntity{
	String name = "name";
	int number = 1;
	
	String currentColorHexString;
	String defaultColorHexString;
	
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public int getNumber() {
		return number;
	}
	public void setNumber(int number) {
		this.number = number;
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
