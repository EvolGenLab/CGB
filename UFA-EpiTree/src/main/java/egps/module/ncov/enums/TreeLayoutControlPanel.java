package egps.module.ncov.enums;

public enum TreeLayoutControlPanel {

	SLOPE_LAYOUT("slope"), 
	RECTANGULAR_LAYOUT("rectangular"), 
	CIRCULAR_LAYOUT("circular"),
	RADICAL_LAYOUT("radical"),
	SPRIAL_LAYOUT("sprial");

	private String name;

	TreeLayoutControlPanel(String name) {
		this.name = name;
	}

	public String getName() {
		return name;
	}

}
