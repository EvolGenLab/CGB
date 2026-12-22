package egps.module.ncov.model.tree;

import java.util.List;
import java.util.Vector;

public class ButtomScaleBarDrawProperty {

	private List<String> displayedStrings = new Vector<>();
	
	private List<Double> displayeDoubles = new Vector<>();

	/**
	 * @return the displayedStrings
	 */
	public List<String> getDisplayedStrings() {
		return displayedStrings;
	}

	/**
	 * @return the displayeDoubles
	 */
	public List<Double> getDisplayeDoubles() {
		return displayeDoubles;
	}
	
	public void clear() {
		displayedStrings.clear();
		displayeDoubles.clear();
	}
	
	public void addElement(String str,double value) {
		displayedStrings.add(str);
		displayeDoubles.add(value);
	}
	
}
