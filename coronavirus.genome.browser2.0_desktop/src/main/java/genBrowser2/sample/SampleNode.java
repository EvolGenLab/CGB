package genBrowser2.sample;

import java.util.List;
import java.util.Map;

import egps.module.evoltree.mutation.IMutation;
import egps.module.ncov.model.tree.GraphicsNode;

public class SampleNode extends GraphicsNode {

	int numOfChildren;

	Map<String, List<String>> aaMutations;

	List<IMutation> necleotideCumulatedMuts;
	
	public SampleNode() {

	}

	public void setNumOfChildren(int numOfChildren) {
		this.numOfChildren = numOfChildren;
	}

	public int getNumOfChildren() {
		return numOfChildren;
	}

	public Map<String, List<String>> getAaMutations() {
		return aaMutations;
	}

	public void setAaMutations(Map<String, List<String>> aaMutations) {
		this.aaMutations = aaMutations;
	}

	public List<IMutation> getNecleotideCumulatedMuts() {
		return necleotideCumulatedMuts;
	}

	public void setNecleotideCumulatedMuts(List<IMutation> necleotideCumulatedMuts) {
		this.necleotideCumulatedMuts = necleotideCumulatedMuts;
	}
	
}
