package egps.module.ncov.gui.genome;

import java.util.List;

public class MutFreqInfo {
	private String ancestralState;
	private List<String> derivedStates;
	private String freq;
	private int position;

	// Getters and setters
	public String getAncestralState() {
		return ancestralState;
	}

	public void setAncestralState(String ancestralState) {
		this.ancestralState = ancestralState;
	}

	public List<String> getDerivedStates() {
		return derivedStates;
	}

	public void setDerivedStates(List<String> derivedStates) {
		this.derivedStates = derivedStates;
	}

	public String getFreq() {
		return freq;
	}

	public void setFreq(String freq) {
		this.freq = freq;
	}

	public int getPosition() {
		return position;
	}

	public void setPosition(int position) {
		this.position = position;
	}
}