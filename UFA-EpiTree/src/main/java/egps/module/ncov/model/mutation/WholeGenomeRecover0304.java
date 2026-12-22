package egps.module.ncov.model.mutation;

import static egps.common.model.EvolutionaryProperties.GAP_CHAR;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.tuple.Triple;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.evoltree.mutation.MutationType;
import egps.module.ncov.model.structure.FinalNodeStatesConsumer;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.parsimonytree.StateAfterMutation;
import egps.readonlydata.BasicNeedDataObtainer;

/**
 * 
 * 用于从突变恢复序列。
 * 
 * @title WholeGenomeRecover0304
 * @createdDate 2021-03-04 10:06
 * @lastModifiedDate 2021-03-04 10:06
 * @author yudalang
 * @since 1.7
 *
 */
public class WholeGenomeRecover0304 {

	final private Map<Integer, StateAfterMutation> cacheOfStatesSameWithReferenceGenome = new HashMap<>(20000);

	final WholeGenomeRecoverBean recoverBean;
	/**
	 * 处理SNP的处理器
	 * 
	 */
	final MutationHandler snpMutationHandler;
	/**
	 * 处理插入突变的处理器
	 * 
	 */
	final MutationHandler insertionMutationHandler;
	/**
	 * 处理删除突变的处理器
	 * 
	 */
	final MutationHandler deletionMutationHandler;

	FinalNodeStatesConsumer consumer;

	/**
	 * 老方法去解析的时候 -5A是一个SNP，而且不能处理 (的情况。
	 */
	private static boolean useOldWayToDissolveMutations = false;
	
	boolean shouldUseMemorySaveStates = false;

	/**
	 * 
	 * 直接用，假设Root代表的序列和参考基因组一样。
	 * 
	 * @title WholeGenomeRecover0304
	 * @createdDate 2021-03-04 10:10
	 * @lastModifiedDate 2021-03-04 10:10
	 * @author yudalang
	 * @since 1.7
	 *
	 */
	public WholeGenomeRecover0304() {
		this(new BasicNeedDataObtainer().getRefGenomeSequence(), new ArrayList<>(), new ArrayList<>());
	}

	/**
	 * 
	 * 同上，但是自己传入参数，可以高效一点。
	 * 
	 * 这个方法在 InferMutation模块有用到。
	 * 
	 * @title WholeGenomeRecover0304
	 * @createdDate 2021-03-04 10:11
	 * @lastModifiedDate 2021-03-04 10:11
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param refGenome
	 * @param refGenomeName
	 */
	public WholeGenomeRecover0304(String refGenome) {
		this(refGenome, new ArrayList<>(), new ArrayList<>());
	}

	/**
	 * 
	 * 自己传入根的状态，用于当根与参考基因组不一样的时候。现在不会用到。
	 * 
	 * @title WholeGenomeRecover0304
	 * @createdDate 2021-03-04 10:12
	 * @lastModifiedDate 2021-03-04 10:12
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param refGenome
	 * @param refGenomeName
	 * @param rootStates
	 */
	public WholeGenomeRecover0304(String refGenome, List<StateAfterMutation> rootStates,
			List<IMutation> refGenome2rootMutations) {
		recoverBean = new WholeGenomeRecoverBean(refGenome, rootStates, refGenome2rootMutations);

		if (useOldWayToDissolveMutations) {
			snpMutationHandler = new SNPMutationHandler(this);
			insertionMutationHandler = new InsertionMutationHandler(this);
			deletionMutationHandler = new DeletionMutationHandler(this);
		} else {
			Triple<MutationHandler, MutationHandler, MutationHandler> mutationHandler = new NextMutationHandlerImp()
					.getMutationHandler(this);
			snpMutationHandler = mutationHandler.getRight();
			insertionMutationHandler = mutationHandler.getMiddle();
			deletionMutationHandler = mutationHandler.getLeft();
		}

	}
	
	public static void setMutationParseOldWay(boolean oldWay) {
		useOldWayToDissolveMutations = oldWay;
	}

	StateAfterMutation getStateSameAsReferenceGenome(String refGenome, int position) {
		StateAfterMutation stateAfterMutation = cacheOfStatesSameWithReferenceGenome.get(position);
		if (stateAfterMutation == null) {
			stateAfterMutation = new StateAfterMutation(refGenome.charAt(position - 1), position);
			cacheOfStatesSameWithReferenceGenome.put(position, stateAfterMutation);
		}
		return stateAfterMutation;
	}

	public List<StateAfterMutation> getRootStatesAfterMutations() {
		return recoverBean.getRootStateAfterMutationsAccording2refGenome();

	}

	public void processOneMutation(IMutation m, List<StateAfterMutation> listStateAfterMutations)
			throws ParseException {
		MutationType judgeMutationType = judgeMutationType(m);

		switch (judgeMutationType) {
		case SNP:
			snpMutationHandler.processMutation(m, listStateAfterMutations);
			break;
		case INSERTION:
			insertionMutationHandler.processMutation(m, listStateAfterMutations);
			break;
		default:
			// deletion
			deletionMutationHandler.processMutation(m, listStateAfterMutations);
			break;

		}

	}

	public synchronized List<StateAfterMutation> processMutationList(List<? extends IMutation> mutationsLits,
			List<StateAfterMutation> fromStates) throws ParseException {
		List<StateAfterMutation> ret = MutationOperator.deepCloneListOfStateAfterMutation(fromStates);

		for (IMutation mm : mutationsLits) {
			processOneMutation(mm, ret);
		}

		return ret;
	}
	
	private boolean isInsertion(IMutation mutation) {
		String origin = mutation.getAncestralState();
		String destination = mutation.getDerivedState();

		if (useOldWayToDissolveMutations) {
			return origin.charAt(0) == GAP_CHAR && destination.length() > 1;
		} else {
			return origin.charAt(0) == GAP_CHAR;
		}
	}

	private boolean isDeletion(IMutation mutation) {
		String chars = mutation.getDerivedState();
		return chars.charAt(0) == GAP_CHAR && chars.length() == 1;
	}

	public MutationType judgeMutationType(IMutation m) {

		if (isInsertion(m)) {
			return MutationType.INSERTION;
		} else if (isDeletion(m)) {
			return MutationType.DELETION;
		} else {
			return MutationType.SNP;
		}
	}

	public synchronized List<StateAfterMutation> processAllMutation(List<? extends IMutation> root2nodeMutations)
			throws ParseException {
		List<StateAfterMutation> ret = MutationOperator
				.deepCloneListOfStateAfterMutation(recoverBean.getRootStateAfterMutationsAccording2refGenome());

		for (IMutation mm : root2nodeMutations) {
			processOneMutation(mm, ret);
		}

		return ret;
	}

	public void iterateWholeTree2doSomeThing(Node4BasicNCov19 root, FinalNodeStatesConsumer consumer)
			throws ParseException {
		this.consumer = consumer;
		//其实无论是任何情况不都应该是true吗？
		this.shouldUseMemorySaveStates = false;
		dissolveNodeMutationsFromRoot2leaf(root, recoverBean.getRefGenome2rootMutations(),
				recoverBean.getRootStateAfterMutationsAccording2refGenome());
	}

	/**
	 * 这个递归是为了节省内存而用的。 相较于 iterateWholeTree2doSomeThing() 这里的的cumulated mutations 和
	 * states 是会被复用的。 就是说如果一个节点的突变为0，那么是可以直接用父节点的这两个属性的。
	 * 
	 * @param root
	 * @param consumer
	 * @throws ParseException
	 */
	public void memorySaveIterateWholeTree2doSomeThing(Node4BasicNCov19 root, FinalNodeStatesConsumer consumer)
			throws ParseException {
		this.consumer = consumer;
		this.shouldUseMemorySaveStates = true;
		dissolveNodeMutationsFromRoot2leaf(root, recoverBean.getRefGenome2rootMutations(),
				recoverBean.getRootStateAfterMutationsAccording2refGenome());
	}

	private void dissolveNodeMutationsFromRoot2leaf(Node4BasicNCov19 node, List<IMutation> cumulatedMutations,
			List<StateAfterMutation> states) throws ParseException {

		List<StateAfterMutation> statesNew = null;
		List<IMutation> cumulatedMutationsNew = null;
		

		List<IMutation4Rec> mutations = node.getMutations();
		// 要看到这个标注奥，这里区分开有日期的节点和无日期的外群相关节点
		if (node.getLocalDate() == null || mutations == null || mutations.isEmpty()) {
			statesNew = states;
			cumulatedMutationsNew = cumulatedMutations;
		} else {

			List<StateAfterMutation> deepCloneListOfStateAfterMutation_temp = MutationOperator
					.deepCloneListOfStateAfterMutation(states);
			cumulatedMutationsNew = new ArrayList<>(cumulatedMutations);
			// 要看到这个标注奥，这里区分开有日期的节点和无日期的外群相关节点
			// =============================[[[[
			for (IMutation m : mutations) {
				cumulatedMutationsNew.add(m);
				try {
					processOneMutation(m, deepCloneListOfStateAfterMutation_temp);
				} catch (ParseException e) {
					System.err.println(node.getCGBID().concat(" has parse exception. ") + node.getAccessionNumber());
					String mutationList2FullString = MutationOperator.mutationList2FullString(cumulatedMutations);
					System.err.println("CumulatedMutations is: ".concat(mutationList2FullString));
					System.err.println("Error mutation is: ".concat(m.getFullInformation()));
					throw e;
				}
			}
			// ==============================]]]]

			// 采用局部享元，降低内存消耗
			if (shouldUseMemorySaveStates) {
				statesNew = MutationOperator
						.useStateAfterMutationFactoryClone(deepCloneListOfStateAfterMutation_temp);
			} else {
				statesNew = deepCloneListOfStateAfterMutation_temp;
			}
			deepCloneListOfStateAfterMutation_temp = null;
		}

		consumer.accept(node, cumulatedMutationsNew, statesNew);
		
		int childCount = node.getChildCount();
		if (childCount != 0) {
			for (int i = 0; i < childCount; i++) {
				dissolveNodeMutationsFromRoot2leaf((Node4BasicNCov19) node.getChildAt(i), cumulatedMutationsNew,
						statesNew);
			}
		}
	}

	public String getRefGenomeSequence() {
		return recoverBean.getRefGenome();
	}

	public String finalStates2genomeSequence(List<StateAfterMutation> stateAfterMutations) {
		return StateAfterMutationOperator.list2sequence(stateAfterMutations, getRefGenomeSequence());
	}

	/**
	 * 
	 * 这个方法是相对ref每个位点的状态拼接生成的序列，带有gap。
	 * 但需要注意的是也不能将生成的string和reference直接拼在一个fasta文件中作为比对好的文件，因为对于序列有插入的情况，reference里需要补充gap。
	 * 
	 * @title finalStates2AlignedGenomeSequence
	 * @createdDate 2025-03-28 15:26
	 * @lastModifiedDate 2025-03-28 15:26
	 * @since 1.7
	 * 
	 * @param stateAfterMutations
	 * @return
	 * @return String
	 */
	public String finalStates2AlignedGenomeSequence(List<StateAfterMutation> stateAfterMutations) {
		return StateAfterMutationOperator.list2alignedSequence(stateAfterMutations, getRefGenomeSequence(), 1,
				getRefGenomeSequence().length());
	}

	/**
	 * 注意这里的起始位置区间内的状态才会纳入进去。
	 * 
	 * 并不是说输出的结果是startPos到endPos
	 * 
	 * 
	 * @param stateAfterMutations
	 * @param startPos
	 * @param endPos
	 * @return
	 */
	public String finalStates2AlignedGenomeSequence(List<StateAfterMutation> stateAfterMutations, int startPos,
			int endPos) {
		return StateAfterMutationOperator.list2alignedSequence(stateAfterMutations, getRefGenomeSequence(), startPos,
				endPos);
	}

}
