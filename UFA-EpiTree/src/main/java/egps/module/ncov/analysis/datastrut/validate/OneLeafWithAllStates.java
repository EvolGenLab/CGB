package egps.module.ncov.analysis.datastrut.validate;

import java.util.List;

import egps.module.parsimonytree.StateAfterMutation;

public class OneLeafWithAllStates {

	String accessionNumber;

	List<StateAfterMutation> allStates;

	int countableFromOneBase = 0, countableToOneBase = 0;

	public String getAccessionNumber() {
		return accessionNumber;
	}

	public void setAccessionNumber(String accessionNumber) {
		this.accessionNumber = accessionNumber;
	}

	public List<StateAfterMutation> getAllStates() {
		return allStates;
	}

	public void setAllStates(List<StateAfterMutation> allStates) {
		this.allStates = allStates;
	}

	public int getCountableFromOneBase() {
		return countableFromOneBase;
	}

	public void setCountableFromOneBase(int countableFromOneBase) {
		this.countableFromOneBase = countableFromOneBase;
	}

	public int getCountableToOneBase() {
		return countableToOneBase;
	}

	public void setCountableToOneBase(int countableToOneBase) {
		this.countableToOneBase = countableToOneBase;
	}

	StringBuilder sBuilder = new StringBuilder();
	public String getLeafStates(int startOneBasePosition, int endOneBasePosition, String refGenome) {
		if (allStates == null) {
			return "";
		} else {

			int length = endOneBasePosition - startOneBasePosition + 1;
			StateAfterMutation[] siteStates = new StateAfterMutation[length];

			for (StateAfterMutation ss : allStates) {
				if (ss.getPosition() >= startOneBasePosition && ss.getPosition() <= endOneBasePosition) {
					int index = ss.getPosition() - startOneBasePosition;
					siteStates[index] = ss;
				}
			}
			
			sBuilder.setLength(0);
			for (int i = 0; i < length; i++) {
				StateAfterMutation state = siteStates[i];
				if (state == null) {
					sBuilder.append(refGenome.charAt(i + startOneBasePosition - 1));
				} else {
					sBuilder.append(state.getStringOfOneStateAfterMutation());
				}
			}
			return sBuilder.toString();
		}
	}
}
