package egps.module.ncov;

import java.util.ArrayList;
import java.util.List;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.parsimonytree.StateAfterMutation;

public class ConstantValues {

	/**
	 * 很多时候我们会有几万个（可能不止）下面的引用，故最好用同一个对象。
	 */
	private static List<IMutation4Rec> emptyMutations = new ArrayList<>();
	private static List<StateAfterMutation> emptyStates = new ArrayList<>();

	public static List<IMutation4Rec> getEmptyMutations() {
		return emptyMutations;
	}
	
	public static List<StateAfterMutation> getEmptyStates() {
		return emptyStates;
	}

}
