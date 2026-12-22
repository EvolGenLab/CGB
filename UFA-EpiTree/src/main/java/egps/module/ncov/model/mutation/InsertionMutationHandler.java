package egps.module.ncov.model.mutation;

import java.util.List;
import java.util.Optional;

import egps.module.evoltree.mutation.IMutation;
import egps.module.parsimonytree.StateAfterMutation;

public class InsertionMutationHandler extends MutationHandler {

	/** 存放突变后状态的List */
	List<StateAfterMutation> stateList;

	// 要插入的字符串
	String globalInsertString = "";
	// 目前判断突变后状态的位点
	int position;

	Optional<StateAfterMutation> mutationOnTheListOfSateAfterMutation;

	public InsertionMutationHandler(WholeGenomeRecover0304 recover) {
		super(recover);
	}
	
	protected void inListInsert() {
		StateAfterMutation state = mutationOnTheListOfSateAfterMutation.get();
		if (state.getInsutePlaceState() == StateAfterMutation.DELETION_INFO_CHAR) {
			// 当前已经有值了，而且是 -
			state.setInsutePlaceState(globalInsertString.charAt(0));
			globalInsertString = globalInsertString.substring(1);
			mutationOnTheListOfSateAfterMutation = isMutationOnTheListOfSateAfterMutation(position + 1, stateList);
			if (mutationOnTheListOfSateAfterMutation.isPresent()) {
				state = mutationOnTheListOfSateAfterMutation.get();
				if (state.getInsutePlaceState() == StateAfterMutation.DELETION_INFO_CHAR) {
					position++;
				} else {
					isMutationOnTheListOfSateAfterMutation(position, stateList).get()
							.setInsertionState(globalInsertString);
					globalInsertString = "";
				}
			} else {
				isMutationOnTheListOfSateAfterMutation(position, stateList).get().setInsertionState(globalInsertString);
				globalInsertString = "";
			}
		} else {
			// 可能之前这个位点发生过一个SNP
			state.setInsutePlaceState(globalInsertString.charAt(0));
			state.setInsertionState(globalInsertString.substring(1));
			globalInsertString = "";
		}
	}

	protected void notInListInsert() {
		// 因为原先列表中没有这个突变后状态，所以需要new一个加进去
		StateAfterMutation newStateAfterMutation = new StateAfterMutation(globalInsertString.charAt(0), position);
		newStateAfterMutation.setInsertionState(globalInsertString.substring(1));
		stateList.add(newStateAfterMutation);

		globalInsertString = "";
	}

	public void processMutation(IMutation mutation, List<StateAfterMutation> arrayList) {
		stateList = arrayList;

		// yudalang 20201221更改
		globalInsertString = mutation.getDerivedState();
		position = mutation.getPosition();

		while (globalInsertString.length() != 0) {// 当要插入的string长度不为0时，还需继续插入
			mutationOnTheListOfSateAfterMutation = isMutationOnTheListOfSateAfterMutation(position, arrayList);
			if (mutationOnTheListOfSateAfterMutation.isPresent()) {
				inListInsert();
			} else {
				notInListInsert();
			}
		}

	}

}
