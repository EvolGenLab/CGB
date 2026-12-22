package egps.module.ncov.model.entity;

import java.util.Objects;

import egps.module.evoltree.mutation.IMutation;

public class Country {

	private String countryName;

	private String continentName;

	int diallingCode;

	/** Hex string */
	private String currentColor;
	private String defaultColor;

	public String getCountryName() {
		return countryName;
	}

	public void setCountryName(String countryName) {
		this.countryName = countryName;
	}

	public String getContinentName() {
		return continentName;
	}

	public void setContinentName(String continentName) {
		this.continentName = continentName;
	}

	public int getDiallingCode() {
		return diallingCode;
	}

	public void setDiallingCode(int diallingCode) {
		this.diallingCode = diallingCode;
	}

	public String getCurrentColor() {
		return currentColor;
	}

	public void setCurrentColor(String currentColor) {
		this.currentColor = currentColor;
	}

	public String getDefaultColor() {
		return defaultColor;
	}

	public void setDefaultColor(String defaultColor) {
		this.defaultColor = defaultColor;
	}

    @Override
    public boolean equals(Object obj) {
    	if(obj instanceof Country) {
    		 Country other = (Country) obj;
    		 if(countryName.equals(other.getCountryName())) {
    			 return true;
    		 }
    	}
    	return false;
       
    }
    

	
}
