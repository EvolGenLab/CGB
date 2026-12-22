package egps.module.ncov.analysis.datastrut.validate;

import java.util.List;

public class OneLeafWithAllStatesJsonBean {
	
	String information;
	
	List<OneLeafWithAllStates> allLeafStatesList;

	public String getInformation() {
		return information;
	}

	public void setInformation(String information) {
		this.information = information;
	}

	public List<OneLeafWithAllStates> getAllLeafStatesList() {
		return allLeafStatesList;
	}

	public void setAllLeafStatesList(List<OneLeafWithAllStates> allLeafStatesList) {
		this.allLeafStatesList = allLeafStatesList;
	}
	
	
	

}
