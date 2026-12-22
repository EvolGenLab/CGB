package egps.module.ncov.calculator.lineagetype;

/**
 * 突变状态类，有两个属性位置和目前的状态
 * 仅针对SNP
 * @author yjn
 *
 */
public class MutationState {
	int position;
	String state;

	MutationState(String mutationState) {
		state = mutationState.charAt(0) + "";
		position = Integer.parseInt(mutationState.substring(1, mutationState.length()));
	}

	public int getPosition() {
		return position;
	}

	public String getState() {
		return state;
	}
}
