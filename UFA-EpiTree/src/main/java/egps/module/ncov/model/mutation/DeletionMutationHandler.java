package egps.module.ncov.model.mutation;

import java.text.ParseException;
import java.util.List;
import java.util.Optional;

import egps.module.evoltree.mutation.IMutation;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 处理删除型突变，得到突变后状态列表的类
 * 
 * @author yjn,ydl
 *
 */
public class DeletionMutationHandler extends MutationHandler {

	private StringBuilder sBuilder = new StringBuilder();

	/** 存放突变后状态的List */
	List<StateAfterMutation> stateList;
	/** 要删的字符串 */
	String deleteString = "";
	/** 目前判断突变后状态的位点 */
	int position;
	/** 就是一个 '-' */
	String afterDeleteString = "";

	Optional<StateAfterMutation> mutationOnTheListOfSateAfterMutation;

	public DeletionMutationHandler(WholeGenomeRecover0304 recover) {
		super(recover);
	}
	/**
	 * 
	 * 当位点不在List<StateAfterMutation>时调用该方法. 例如 AT2- 这个删除的突变，2号位没有突变后，调用此方法。
	 * 
	 * @title NotInListDelete
	 * @createdDate 2020-10-28 10:11
	 * @lastModifiedDate 2020-10-28 10:11
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected void NotInListDelete() {
		StateAfterMutation newStateAfterMutation = new StateAfterMutation(StateAfterMutation.DELETION_INFO_CHAR,
				position);// 因为原先列表中没有这个突变后状态，所以需要new一个加进去

		// 突变有误，报错提示
		StateAfterMutation afterMutation = getRootSeqStateAccording2position(position);
		if (afterMutation.getInsutePlaceState() != deleteString.charAt(0)) {

			String msg = "NotInListDelete() RefGenome " + position + " deletion error. Previous is: " + afterMutation.getInsutePlaceState() + 
					" Now char to deletion is: "	+ deleteString.charAt(0);
			sBuilder.append(msg);
		}

		stateList.add(newStateAfterMutation);
		deleteString = deleteString.substring(1);
		position++;
	}

	/**
	 * 
	 * 当位点在List<StateAfterMutation>时调用该方法. 例如 AT2- 这个删除的突变，2号位没有突变后，调用此方法。
	 * 
	 * @title NotInListDelete
	 * @createdDate 2020-10-28 10:11
	 * @lastModifiedDate 2020-10-28 10:11
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected void InListDelete() {
		// 因为是InListDelete,所以拿到列表中这个位置的突变后状态
		StateAfterMutation state = mutationOnTheListOfSateAfterMutation.get();
		// ====标记体系改了，所以无论哪种情况，都要先把原位删掉
		// 突变有误，报错提示
		if (state.getInsutePlaceState() != deleteString.charAt(0)) {
			String msg = " InListDelete() RefGenome " + position + " deletion error. Previous is: " + state.getInsutePlaceState() + 
					" Now char to deletion is: "
					+ deleteString.charAt(0);
			sBuilder.append(msg);
		}
		//
		state.setInsutePlaceState('-');// 将原位给删除
		deleteString = deleteString.substring(1);// 要删除的序列长度减1
		// ====

		if (state.getInsertionState().isEmpty()) {

			position++;
		} else {

			// 判断目前该位置的insertion的字符串的长度是否大于等于 后面要删除序列的长度？
			if (state.getInsertionState().length() >= deleteString.length()) {

				int deleteStringLength = deleteString.length();
				if (state.getInsertionState().substring(0, deleteStringLength).equals(deleteString)) {
					state.setInsertionState(state.getInsertionState().substring(deleteStringLength));
					deleteString = "";
					// **加个状态是否和root相同的判断
					boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(state);
					if (detectIfStateCanBeRemove) {
						stateList.remove(state);
					}
				} else {
					// 突变有误，报错提示
					state.setInsertionState(state.getInsertionState().substring(deleteStringLength));
					deleteString = "";
					// **加个状态是否和root相同的判断
					boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(state);
					if (detectIfStateCanBeRemove) {
						stateList.remove(state);
					}

					String msg = " RefGenome " + position + " Insertion sequence error.";
					sBuilder.append(msg);
					//
				}
			} else {
				// 该位置的insertion的字符串长度 小于 后面要删除的长度
				// 该位置的insertion和a(后面要删除的序列)的头部是否相等？
				int insertStringLength = state.getInsertionState().length();
				if (state.getInsertionState().equals(deleteString.substring(0, insertStringLength))) {
					state.setInsertionState("");
					deleteString = deleteString.substring(insertStringLength);
					// **加个状态是否和root相同的判断
					boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(state);
					if (detectIfStateCanBeRemove) {
						stateList.remove(state);
					}
					position++;
				} else {
					// 突变有误，报错提示
					state.setInsertionState("");
					deleteString = deleteString.substring(state.getInsertionState().length());
					// **加个状态是否和root相同的判断
					boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(state);
					if (detectIfStateCanBeRemove) {
						stateList.remove(state);
					}
					position++;

					String msg = " Ref Genome " + position + "位置的插入序列刪除出错。出现这个问题的原因是: A5ATT, ACAATTG3-; 但是这个突变不能正确解析 5 号位是AATT";
					sBuilder.append(msg);
				}
			}
		}
	}
//	protected void InListDelete() {
//		// 因为是InListDelete,所以拿到列表中这个位置的突变后状态
//		StateAfterMutation state = mutationOnTheListOfSateAfterMutation.get();
//		if ("-".equals(afterDeleteString)) {
//			// ====标记体系改了，所以无论哪种情况，都要先把原位删掉
//			// 突变有误，报错提示
//			if (state.insutePlaceState != deleteString.charAt(0)) {
//				String msg = "InListDelete()參考序列" + position + "位置刪除出错，原来是" + state.insutePlaceState + "要删的是"
//						+ deleteString.charAt(0);
//				sBuilder.append(msg);
//			}
//			//
//			state.insutePlaceState = '-';// 将原位给删除
//			deleteString = deleteString.substring(1);// 要删除的序列长度减1
//			// ====
//			
//			if (state.insertionState == "") {
//				
//				position++;
//			} else {
//				
//				// 判断目前该位置的insertion的字符串的长度是否大于等于a的目前长度？
//				if (state.insertionState.length() >= deleteString.length()) {
//					
//					int deleteStringLength = deleteString.length();
//					if (state.insertionState.substring(0, deleteStringLength).equals(deleteString)) {
//						state.insertionState = state.insertionState.substring(deleteStringLength);
//						deleteString = "";
//						// **加个状态是否和root相同的判断
//						boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(state);
//						if (detectIfStateCanBeRemove) {
//							stateList.remove(state);
//						}
//					} else {
//						// 突变有误，报错提示
//						state.insertionState = state.insertionState.substring(deleteStringLength);
//						deleteString = "";
//						// **加个状态是否和root相同的判断
//						boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(state);
//						if (detectIfStateCanBeRemove) {
//							stateList.remove(state);
//						}
//						
//						String msg = "參考序列" + position + "位置的插入序列刪除出错";
//						sBuilder.append(msg);
//						//
//					}
//				} else {
//					// 该位置的insertion和a的头部是否相等？
//					int insertStringLength = state.insertionState.length();
//					if (state.insertionState.equals(deleteString.substring(0, insertStringLength))) {
//						state.insertionState = "";
//						deleteString = deleteString.substring(state.insertionState.length());
//						// **加个状态是否和root相同的判断
//						boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(state);
//						if (detectIfStateCanBeRemove) {
//							stateList.remove(state);
//						}
//						position++;
//					} else {
//						// 突变有误，报错提示
//						state.insertionState = "";
//						deleteString = deleteString.substring(state.insertionState.length());
//						// **加个状态是否和root相同的判断
//						boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(state);
//						if (detectIfStateCanBeRemove) {
//							stateList.remove(state);
//						}
//						position++;
//						
//						String msg = "參考序列" + position + "位置的插入序列刪除出错";
//						sBuilder.append(msg);
//						//
//					}
//				}
//			}
//		}else {
//			state.insutePlaceState = deleteString.charAt(0);
//			state.insertionState = deleteString.substring(1);
//			deleteString = "";
//		}
//	}

	/**
	 * 突变处理函数，传入一个delete类的突变和已有突变状态
	 * @throws ParseException 
	 */
	@Override
	public void processMutation(IMutation mutation, List<StateAfterMutation> listOfstateAfterMutaiton) throws ParseException {

		sBuilder.setLength(0);
		stateList = listOfstateAfterMutaiton;
		// 获得要删除的字符串
		deleteString = mutation.getAncestralState();
		// 获取删除突变所在的位置
		position = mutation.getPosition();
		afterDeleteString = mutation.getDerivedState();

		while (deleteString.length() != 0) {
			// 当要删除的string长度不为0时，还需继续删除
			mutationOnTheListOfSateAfterMutation = isMutationOnTheListOfSateAfterMutation(position,
					listOfstateAfterMutaiton);
			if (mutationOnTheListOfSateAfterMutation.isPresent()) {
				InListDelete();
			} else {
				NotInListDelete();
			}
		}

		if (sBuilder.length() > 0) {
			sBuilder.append("\n");
			sBuilder.append("The error mutation is ");
			sBuilder.append(mutation.getFullInformation());
			throw new ParseException(sBuilder.toString(), 0);
		}

	}


}
