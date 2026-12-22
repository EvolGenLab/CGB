package genBrowser2.server.getsampletree;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.tree.GraphicsNode;

public class SampleResults {

	GraphicsNode rootNode;

	List<String> searchedNodes;

	int ageMin = 0;
	int ageMax = 100;

	int dateMin = 0;
	int dateMax = 1000;

	LocalDate dataUpdateDate;

	public GraphicsNode getRootNode() {
		return rootNode;
	}

	public void setRootNode(GraphicsNode rootNode) {
		this.rootNode = rootNode;
	}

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

	public LocalDate getDateMin() {
		return IOEncapsulator.getDateAccording2daysDiffWithReferencedDate(dateMin);
	}

	public void setDateMin(int dateMin) {
		this.dateMin = dateMin;
	}

	public LocalDate getDateMax() {
		return IOEncapsulator.getDateAccording2daysDiffWithReferencedDate(dateMax);
	}

	public void setDateMax(int dateMax) {
		this.dateMax = dateMax;
	}

	public void setDataUpdateDate(LocalDate dataUpdateDate) {
		this.dataUpdateDate = dataUpdateDate;
	}
	
	public LocalDate getDataUpdateDate() {
		return dataUpdateDate;
	}

	public String getDateString() {
		DateTimeFormatter simpleDateFormat = DateTimeFormatter.ofPattern("yyyy/MM/dd");
		return simpleDateFormat.format(dataUpdateDate);
	}

}
