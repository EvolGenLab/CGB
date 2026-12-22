package genBrowser2.server.getsampletree;

import java.util.ArrayList;
import java.util.List;

public class ReturnStates {

	String information;

	List<String> searchedNodes = new ArrayList<>();

	int ageMin = 0;
	int ageMax = 100;

	int dateMin = 0;
	int dateMax = 1000;

	public List<String> getSearchedNodes() {
		return searchedNodes;
	}

	public void setSearchedNodes(List<String> searchedNodes) {
		this.searchedNodes = searchedNodes;
	}

	public int getAgeMin() {
		return ageMin;
	}

	public void setAgeMin(int ageMin) {
		this.ageMin = ageMin;
	}

	public int getAgeMax() {
		return ageMax;
	}

	public void setAgeMax(int ageMax) {
		this.ageMax = ageMax;
	}

	public int getDateMin() {
		return dateMin;
	}

	public void setDateMin(int dateMin) {
		this.dateMin = dateMin;
	}

	public int getDateMax() {
		return dateMax;
	}

	public void setDateMax(int dateMax) {
		this.dateMax = dateMax;
	}

	public String getInformation() {
		return information;
	}

	public void setInformation(String information) {
		this.information = information;
	}

}
