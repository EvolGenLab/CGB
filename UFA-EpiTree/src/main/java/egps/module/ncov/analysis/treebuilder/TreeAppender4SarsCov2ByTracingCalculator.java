package egps.module.ncov.analysis.treebuilder;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import egps.module.evoldistoperator.util.QuickDistUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.parsimonytree.StateAfterMutation;

public class TreeAppender4SarsCov2ByTracingCalculator {

	private final WholeGenomeRecover0304 wholeTreeRecover;
	protected TreeAppender4SarsCov2ByTracingSummary summary = new TreeAppender4SarsCov2ByTracingSummary();
	private static final int numOfMaxDayRangeForAmbiguousSite = 35;
	private static final int numOfMaxDepth2search = 5;
	private static final int numOfMaxNumOfLeafForAmbiguousSite = 3000;

	private static Logger log = Logger.getLogger(TreeAppender4SarsCov2ByTracingCalculator.class.getName());

	public TreeAppender4SarsCov2ByTracingCalculator() {
		this.wholeTreeRecover = new WholeGenomeRecover0304();
	}

	/**
	 * 具体的推断过程请看《累加新序列》那个Word文档。如果这里达不到推断的条件，那么返回一个empty的结果。
	 * 
	 * @param node:         就是target node
	 * @param pos
	 * @param dateOfQuery
	 * @param derivedAllele
	 * @return
	 */
	private Optional<Character> inferTheValueOfAmbiguousBase4specificPosition(Node4AppendTree node, int pos,
			LocalDate dateOfQuery, Character derivedAllele, int depth) {
		List<Node4AppendTree> juries = null;
		if (node.getChildCount() == 0) {
			juries = EvolNodeUtil.getLeaves(EvolNodeUtil.getParent(node).get());
		} else {
			juries = EvolNodeUtil.getLeaves(node);
		}
		int jurySize = juries.size();

		/**
		 * 得到有效的陪审团
		 */
		extracteValidateJuries(dateOfQuery, juries);

		Set<Character> candidateStates = QuickDistUtil.getNucleotideSetOfTarget(derivedAllele);

		if (juries.isEmpty()) {
			return stopOrContinue(node, pos, dateOfQuery, derivedAllele, jurySize, candidateStates, depth);
		}

		/**
		 * 得到有效的候选碱基数量
		 */
		Map<Character, Integer> candidateState2countMap = new HashMap<>();
		for (Node4AppendTree node4AppendTree : juries) {
			List<StateAfterMutation> listOfStateAfterMutations = node4AppendTree.getListOfStateAfterMutations();
			char oneSeqState = MutationOperator.getInsituStateOfSpecificPostion(listOfStateAfterMutations, pos,
					wholeTreeRecover.getRefGenomeSequence());

			if (candidateStates.contains(oneSeqState)) {
				Integer integer = candidateState2countMap.get(oneSeqState);
				if (integer == null) {
					candidateState2countMap.put(oneSeqState, 1);
				} else {
					candidateState2countMap.put(oneSeqState, ++integer);
				}
			}
		}

		if (candidateState2countMap.isEmpty()) {
			return stopOrContinue(node, pos, dateOfQuery, derivedAllele, jurySize, candidateStates, depth);
		}

		/**
		 * 最后评定阶段
		 */
		Character largeString = null;
		int tempLargestValue = Integer.MIN_VALUE;

		for (Entry<Character, Integer> entry : candidateState2countMap.entrySet()) {
			Character allele = entry.getKey();
			int count = entry.getValue();

			if (count > tempLargestValue) {
				largeString = allele;
				tempLargestValue = count;
			}
		}

		if (largeString == null) {
			return stopOrContinue(node, pos, dateOfQuery, derivedAllele, jurySize, candidateStates, depth);
		} else {
			return Optional.ofNullable(largeString);
		}

	}

	private void extracteValidateJuries(LocalDate dateOfQuery, List<Node4AppendTree> juries) {
		Iterator<Node4AppendTree> iterator2 = juries.iterator();
		while (iterator2.hasNext()) {
			Node4AppendTree next = iterator2.next();

			LocalDate currDate = next.getLocalDate();
			long days = ChronoUnit.DAYS.between(currDate, dateOfQuery);
			// System.out.println("Differ days are: " + days);
			if (Math.abs(days) > numOfMaxDayRangeForAmbiguousSite) {
				iterator2.remove();
			}
		}
	}

	private Optional<Character> stopOrContinue(Node4AppendTree node, int pos, LocalDate dateOfQuery,
			Character derivedAllele, int jurySize, Set<Character> candidates, int depth) {
		if (node.getParentCount() == 0) {
			// 到了根节点也没有合适的，直接返回参考序列本身
			// 不应该返回参考序列，应该从候选中挑一个
			log.severe("The judge process has come to the root, please tell the developers of this.");
			Character first = candidates.iterator().next();
			return Optional.of(first);
		} else {
			if (jurySize > numOfMaxNumOfLeafForAmbiguousSite || depth > numOfMaxDepth2search) {
				return Optional.empty();
			} else {
				return inferTheValueOfAmbiguousBase4specificPosition((Node4AppendTree) node.getParent(), pos,
						dateOfQuery, derivedAllele, ++depth);
			}
		}
	}

	public int getNumberOfAmbiguousNucleotides(List<StateAfterMutation> list) {
		int ret = 0;
		for (StateAfterMutation stateAfterMutation : list) {
			
			if (QuickDistUtil.hasAmbiguousNucleotide(stateAfterMutation.getInsutePlaceState())) {
				ret++;
			}

			// yjn:插入序列中出现的模糊碱基的个数也要count，这样才能判定原始序列中的模糊碱基个数
			char[] insertionCharArray = stateAfterMutation.getInsertionState().toCharArray();
			for (char c : insertionCharArray) {
				if (QuickDistUtil.hasAmbiguousNucleotide(c)) {
					ret++;
				}
			}
		}
		return ret;
	}

	/**
	 * 如果返回的是true那么有两种情况：第一种是这个模糊的位点被处理了，第二是这种模糊的情况不能被推断出来，仍旧保留了模糊状态
	 * 
	 * @param targetNode
	 * @param refGenome2queryListOfMutations
	 * @param query
	 * @param bestTracingResult
	 * @return true means is has ambiguous nucleotide.
	 */
	boolean dealWithAmbiguousBases(Node4AppendTree targetNode, List<IMutation4Rec> refGenome2queryListOfMutations,
			Node4AppendTree query, RecordOfMinMismatchPair bestTracingResult) {

		boolean ret = false;
		Iterator<IMutation4Rec> iterator = refGenome2queryListOfMutations.iterator();
		while (iterator.hasNext()) {
			// 对query的每个突变做处理
			IMutation mutation = iterator.next();
			String destination = mutation.getDerivedState();
			char insituPositionState = destination.charAt(0);
			if (QuickDistUtil.hasAmbiguousNucleotide(destination)) {
				// 如果Query存在模糊碱基
				ret = true;
				int position = mutation.getPosition();

				// Query的模糊碱基推断
				Optional<StateAfterMutation> imputedChar = proximateInference(targetNode, bestTracingResult, position,
						query);
				if (!imputedChar.isPresent()) {
					// 如果根据已有序列推不出状态，则保留不处理
					continue;
				}

				// 即序列添加文档中的C1，这个模糊碱基的可能候选状态C1
				StateAfterMutation imputedRealChar = imputedChar.get();

				int length = destination.length();
				if (length != imputedRealChar.getStringOfOneStateAfterMutation().length()) {
					// 这时候的情况是:
					// 有可能为模糊位点状态为 A5NN，但是实际推得的状态为 A
					// 还是属于推测不出来的情况，保留原来的状态
					continue;
				}

				if (length > 1) {// 1.1.2 模糊碱基是插入
					if (QuickDistUtil.judgeTwoAllelesIdentities(destination,
							imputedRealChar.getStringOfOneStateAfterMutation())) {
						mutation.setDerivedState(imputedRealChar.getStringOfOneStateAfterMutation());
					}
				} else {// 1.1.1 模糊碱基是SNP
					Set<Character> nucleotideSetOfTarget = QuickDistUtil.getNucleotideSetOfTarget(insituPositionState);
					char insutePlaceState = imputedRealChar.getInsutePlaceState();
					if (!nucleotideSetOfTarget.contains(insutePlaceState)) {
						// 如果该位点不在祖先状态里面则还是将其表示为模糊碱基
						// 有一个具体的例子，例如祖先状态是-，模糊碱基为N。那么就还是保留为N
						continue;
					}
					mutation.setDerivedState(String.valueOf(imputedRealChar.getInsutePlaceState()));
				}

				// 如果祖先状态和导出状态变成了一样就删除
				if (mutation.getAncestralState().equals(mutation.getDerivedState())) {
					iterator.remove();
				}

			}

		}

		return ret;
	}

	List<IMutation4Rec> extraMutations = new LinkedList<>();

	private Optional<StateAfterMutation> proximateInference(Node4AppendTree targetNode,
			RecordOfMinMismatchPair bestTracingResult, int position, Node4AppendTree query) {

		Node4AppendTree parentOfTarget = EvolNodeUtil.getParent(targetNode).get();
		StateAfterMutation stateOfPT = MutationOperator.getStateOfSpecificPostion(
				parentOfTarget.getListOfStateAfterMutations(), position, wholeTreeRecover.getRefGenomeSequence());
		StateAfterMutation stateOfT = MutationOperator.getStateOfSpecificPostion(
				targetNode.getListOfStateAfterMutations(), position, wholeTreeRecover.getRefGenomeSequence());

		if (Objects.equals(stateOfPT.getStringOfOneStateAfterMutation(), stateOfT.getStringOfOneStateAfterMutation())) {
			return Optional.ofNullable(stateOfPT);
		} else {
			log.log(Level.INFO,
					"Can not infer state, Pos: {0} ParentOfTarget size {1} Target size {2} , ParentOfTarget state {3} Parent state {4} .",
					new Object[] { position, parentOfTarget.getSize(), targetNode.getSize(), stateOfPT, stateOfT });
			return Optional.empty();
		}
	}

	public TreeAppender4SarsCov2ByTracingSummary getSummary() {
		return summary;
	}

	/**
	 * 返回含有模糊碱基的位点的状态，如果没有则返回-1
	 * 
	 * @param listOfStateAfterMutations
	 * @return
	 */
	public int hasSiteContainsAmbiguousBase(List<StateAfterMutation> listOfStateAfterMutations) {
		int ret = 0;
		for (StateAfterMutation stateAfterMutation : listOfStateAfterMutations) {
			boolean containsAmbiguousBase = containsAmbiguousBase(stateAfterMutation);
			if (containsAmbiguousBase) {
				return ret;
			}

			ret++;
		}
		return -1;
	}

	public boolean containsAmbiguousBase(StateAfterMutation stateAfterMutation) {
		String insertionState = stateAfterMutation.getInsertionState();
		char insutePlaceState = stateAfterMutation.getInsutePlaceState();
		boolean hasAmbiguousNucleotide = QuickDistUtil.hasAmbiguousNucleotide(insutePlaceState);
		if (hasAmbiguousNucleotide) {
			return true;
		}

		if (insertionState.length() > 0) {

			hasAmbiguousNucleotide = QuickDistUtil.hasAmbiguousNucleotide(insertionState);
			if (hasAmbiguousNucleotide) {
				return true;
			}
		}

		return false;
	}

	/**
	 * 从集合a 中删除 集合 b的元素；返回交集。
	 * 
	 * @param a
	 * @param b
	 * @return
	 */
	public List<IMutation4Rec> removeAll(List<IMutation4Rec> a, List<IMutation4Rec> b) {

		List<IMutation4Rec> ret = new ArrayList<>();

		Iterator<IMutation4Rec> iterator = a.iterator();
		while (iterator.hasNext()) {
			IMutation4Rec next = iterator.next();
			if (b.contains(next)) {
				ret.add(next);

				iterator.remove();
			}
		}
		return ret;
	}

}
