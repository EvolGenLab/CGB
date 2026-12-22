package egps.module.ncov.model.mutation;

import java.text.ParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import egps.module.evoltree.mutation.IMutation;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * SNPMutationHandler,InsertionMutationHandler,DeletionMutationHandler的基类
 * 
 * @author
 *
 */
public abstract class MutationHandler {

	private final WholeGenomeRecover0304 recover;
	private final WholeGenomeRecoverBean recoverBean;

	public MutationHandler(WholeGenomeRecover0304 recover) {
		this.recover = recover;
		recoverBean = recover.recoverBean;
	}

	/**
	 * 通过传入位置信息，获得根节点的这个位置的状态（包括位点本身的状态和插入信息，所以用StateAfterMutation类进行返回）
	 * 根节点有可能有异于参考基因组的状态。这个方法是预留给祖先状态和参考基因组不一样时的。
	 * 
	 * @param pos
	 * @return
	 */
	StateAfterMutation getRootSeqStateAccording2position(int pos) {
		String refGenome = recoverBean.getRefGenome();
		List<StateAfterMutation> rootStateAfterMutationsAccording2refGenome = recoverBean
				.getRootStateAfterMutationsAccording2refGenome();
		if (rootStateAfterMutationsAccording2refGenome.isEmpty()) {
			// 直接就是最顶层的是参考基因组
			StateAfterMutation ret = recover.getStateSameAsReferenceGenome(refGenome, pos);
			return ret;
		} else {
			// 这可能不是最高效的方法，现在还是通过循环来得到目标状态
			StateAfterMutation ret = null;
			for (StateAfterMutation stateAfterMutation : rootStateAfterMutationsAccording2refGenome) {
				if (pos == stateAfterMutation.getPosition()) {
					ret = stateAfterMutation;
					break;
				}
			}

			if (ret == null) {
				ret = recover.getStateSameAsReferenceGenome(refGenome, pos);
			}
			return ret;
		}

	}

	protected StateAfterMutation getStateSameAsReferenceGenome(int pos) {
		return recover.getStateSameAsReferenceGenome(recoverBean.getRefGenome(), pos);
	}

	/**
	 * 判断某突变后获得的StateAfterMutation是否和root该位置的StateAfterMutation（root的该位点状态）一样，
	 * 一样就将这个突变后状态从列表中移除（回复成了根的状态，效果等于没有发生突变）
	 * 
	 * 
	 * @param stateAfterMutation
	 * @return true: 应该remove
	 */
	protected boolean detectIfStateCanBeRemove(StateAfterMutation stateAfterMutation) {
		StateAfterMutation rootSeqStateAccording2position = getStateSameAsReferenceGenome(
				stateAfterMutation.getPosition());

		if (stateAfterMutation.getInsutePlaceState() == rootSeqStateAccording2position.getInsutePlaceState()) {
			if (stateAfterMutation.getInsertionState().isEmpty()) {
				return true;
			}
		}

		return false;
	}

	StateAfterMutation key = new StateAfterMutation('A',1);
	Comparator<StateAfterMutation> comparator = new Comparator<StateAfterMutation>() {
		
		@Override
		public int compare(StateAfterMutation o1, StateAfterMutation o2) {
			return o1.getPosition() - o2.getPosition();
		}
	};
	/**
	 * 
	 * Detect is mutation on the list of stateAfterMutation according to position.
	 * 
	 * @title isMutationOnTheListOfSateAfterMutation
	 * @createdDate 2020-10-28 09:35
	 * @lastModifiedDate 2020-10-28 09:35
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param position
	 * @param stateAfterMutation
	 * @return Optional<StateAfterMutation>
	 */
	protected Optional<StateAfterMutation> isMutationOnTheListOfSateAfterMutation(int position,
			List<StateAfterMutation> stateAfterMutation) {

		StateAfterMutation ret = null;

		for (StateAfterMutation s : stateAfterMutation) {
			if (s.getPosition() == position) {
				ret = s;
				break;
			}
		}

		return Optional.ofNullable(ret);
	}
//	protected Optional<StateAfterMutation> isMutationOnTheListOfSateAfterMutation(int position,
//			List<StateAfterMutation> stateAfterMutation) {
//		
//		Collections.sort(stateAfterMutation);
//		key.setPosition(position);
//		int binarySearch = Collections.binarySearch(stateAfterMutation, key, comparator);
//		
//		StateAfterMutation ret = null;
//		if (binarySearch > -1) {
//			ret =  stateAfterMutation.get(binarySearch);
//		}
//		
//		return Optional.ofNullable(ret);
//	}

	/**
	 * May have msg string! This means error happend
	 * 
	 * @title processMutation
	 * @createdDate 2020-12-23 15:29
	 * @lastModifiedDate 2020-12-23 15:29
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param mutation
	 * @param arrayList
	 * @return
	 * @throws ParseException
	 */
	public abstract void processMutation(IMutation mutation, List<StateAfterMutation> arrayList) throws ParseException;

	protected void mutationAncestralStateNotMatchCurrentStateError(IMutation mutation, int g1, int g2,
			StateAfterMutation currState) throws ParseException {
		String errorString = "When parse mutation:" + mutation.getFullInformation() + "\tfor current state is "
				+ currState;
		
		throw new ParseException(errorString, g2 + g1);

	}
}
