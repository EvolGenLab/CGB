package egps.module.ncov.model.mutation;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;

public class NodeMutationOperator {
	static int mergeCount = 0;
	static WholeGenomeRecover0304 wholeGenomeRecover0304 = new WholeGenomeRecover0304();

	public static Pair<Integer, List<Node4BasicNCov19>> getMaxNumberOfMutsPerBranch(Node4BasicNCov19 root) {
		MutableInt ret = new MutableInt();
		List<Node4BasicNCov19> nodesWithMostMutsPerBranch = new ArrayList<>();
		EvolNodeUtil.iterateByLevelTraverse(root, node -> {
			int size = node.getMutations().size();
			if (size > ret.intValue()) {
				ret.setValue(size);
				nodesWithMostMutsPerBranch.clear();
				nodesWithMostMutsPerBranch.add(node);
			} else if (size == ret.intValue()) {
				nodesWithMostMutsPerBranch.add(node);
			}
		});
		return Pair.of(ret.toInteger(), nodesWithMostMutsPerBranch);
	}

	/**
	 * Get the mutations from root!
	 * 
	 * Note : it may contains multiple hits!
	 * 
	 * @param Usually this is the leaf node!
	 * @return A list of mutations from leaf to root!
	 */
	public static List<IMutation> getAllMutationsFromRoot(GraphicsNode nn) {
		if (nn == null) {
			return Collections.emptyList();
		}
		List<IMutation> mutations = new ArrayList<>();

		GraphicsNode tmp = nn;

		while (tmp.getParentCount() != 0) {

			List<IMutation4Rec> mm = tmp.getMutations();
			if (mm != null) {
				int size = mm.size();
				for (int i = size - 1; i > -1; i--) {
					mutations.add(mm.get(i));
				}
			}

			tmp = (GraphicsNode) tmp.getParent();
		}

		Collections.reverse(mutations);
		return mutations;
	}

	/**
	 * Get the mutations from root!
	 * 
	 * Note : it may contains multiple hits!
	 * 
	 * @param Usually this is the leaf node!
	 * @return A list of mutations from leaf to root!
	 */
	public static List<IMutation4Rec> getAllMutationsFromRoot(Node4BasicNCov19 nn) {
		List<IMutation4Rec> mutations = new ArrayList<>();

		Node4BasicNCov19 tmp = nn;

		while (tmp.getParentCount() != 0) {

			List<IMutation4Rec> mm = tmp.getMutations();
			if (mm != null) {
				for (int i = mm.size() - 1; i >= 0; i--) {
					mutations.add(mm.get(i));
				}
			}

			tmp = (Node4BasicNCov19) tmp.getParent();
		}

		Collections.reverse(mutations);
		return mutations;

	}

	public static List<IMutation> getAllIMutationsFromRoot(Node4BasicNCov19 nn) {
		List<IMutation> mutations = new ArrayList<>();

		Node4BasicNCov19 tmp = nn;

		while (tmp.getParentCount() != 0) {

			List<IMutation4Rec> mm = tmp.getMutations();
			if (mm != null) {
				for (int i = mm.size() - 1; i >= 0; i--) {
					mutations.add(mm.get(i));
				}
			}

			tmp = (Node4BasicNCov19) tmp.getParent();
		}

		Collections.reverse(mutations);
		return mutations;

	}
	
	/**
	 * 
	 * @MethodName: getAllMutationsFromRootWithoutAmbiguousBase
	 * @Description: 将累积突变中去除带有模糊碱基的并且是包含关系的突变
	 * @author zjw
	 * @param nn void
	 * @return 
	 * @date 2024-04-08 08:05:26
	 */
	public static List<IMutation4Rec> getAllMutationsFromRootWithoutAmbiguousBase(Node4BasicNCov19 nn) {
		List<IMutation4Rec> mutations = getAllMutationsFromRoot(nn);
		MutationOperator.removeMutationsCountWithoutAmbiguousBase(mutations);
		return mutations;
	}
	
	/**
	 * 
	 * @param root : 感兴趣的树，不一定是整个树
	 * @param node : 目标叶子
	 *
	 * @return
	 */
	public static List<IMutation4Rec> getAllMutationsFromInternalNode(GraphicsNode root, GraphicsNode node) {
		List<IMutation4Rec> mutations = new ArrayList<>();

		GraphicsNode tmpNode = node;
		while (true) {
			List<IMutation4Rec> mm = tmpNode.getMutations();
			if (mm != null) {
				for (IMutation4Rec m : mm) {
					mutations.add(m);
				}
			}
			if (tmpNode == root || tmpNode.getParentCount() == 0) {
				break;
			} else {
				tmpNode = (GraphicsNode) tmpNode.getParent();
			}

		}

		return mutations;
	}

	/**
	 * 
	 * @param root     : 感兴趣的树，不一定是整个树
	 * @param nn       : 目标叶子
	 * @param position : 一个位置
	 * @return
	 */
	public static List<IMutation4Rec> getAllMutationsFromInternalNode(GraphicsNode root, GraphicsNode nn,
			int position) {
		List<IMutation4Rec> mutations = new ArrayList<>();

		GraphicsNode tmpNode = nn;
		while (true) {
			List<IMutation4Rec> mm = tmpNode.getMutations();
			if (mm != null) {
				for (IMutation4Rec m : mm) {
					if (m.getPosition() == position) {
						mutations.add(m);
					}
				}
			}
			if (tmpNode == root || tmpNode.getParentCount() == 0) {
				break;
			} else {
				tmpNode = (GraphicsNode) tmpNode.getParent();
			}

		}

		return mutations;
	}

	public static void iterate2mergeMutationsNeedToProduceNewNode2reduceMutationCount(GraphicsNode node) {
		int childCount = node.getChildCount();

		if (childCount > 0) {
			for (int i = 0; i < childCount; i++) {
				GraphicsNode childAt = (GraphicsNode) node.getChildAt(i);
				iterate2mergeMutationsNeedToProduceNewNode2reduceMutationCount(childAt);
			}

			mergeBranchesWithSameMutations(node, childCount);
		}
	}

	public static int getTotalNumberOfMutations(Node4BasicNCov19 root) {

		MutableInt ret = new MutableInt(0);

		EvolNodeUtil.iterateByLevelTraverse(root, node -> {
			List<IMutation4Rec> mutations = node.getMutations();
			if (mutations != null) {
				ret.add(mutations.size());
			}
		});

		return ret.getValue();
	}

	/**
	 * 
	 * 重新生成一个列表。
	 * 
	 * @title createListOfMutationsOfNode
	 * @createdDate 2021-03-05 15:54
	 * @lastModifiedDate 2021-03-05 15:54
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return List<IMutation4Rec>
	 */
	public static List<IMutation4Rec> createListOfMutationsOfNode(GraphicsNode node) {
		List<IMutation4Rec> ret = new LinkedList<>();
		List<IMutation4Rec> mutation = node.getMutations();
		if (mutation != null && mutation.size() > 0) {
			for (IMutation4Rec mutation2 : mutation) {
				ret.add(mutation2);
			}
		}
		return ret;
	}

	private static int mergeBranchesWithSameMutations(GraphicsNode node, int childCount) {

		if (mergeCount > 0) {
			return 0;
		}

		if (childCount < 3) {
			return 0;
		}

		List<IMutation4Rec> commonMutations = null;
		int numOfMaxCommonMutation = Integer.MIN_VALUE;

		GraphicsNode node1OfMaxCommonMutation = null;
		GraphicsNode node2OfMaxCommonMutation = null;

		for (int i = 0; i < childCount; i++) {
			for (int j = i + 1; j < childCount; j++) {
				GraphicsNode child1 = (GraphicsNode) node.getChildAt(i);
				GraphicsNode child2 = (GraphicsNode) node.getChildAt(j);

				List<IMutation4Rec> mutations1 = child1.getMutations();
				List<IMutation4Rec> mutations2 = child2.getMutations();

				LinkedList<IMutation4Rec> linkedList = new LinkedList<>();

				for (IMutation4Rec mutation : mutations2) {
					boolean hasSameMutation = false;
					for (IMutation4Rec temp : mutations1) {
						if (mutation.getPosition() == temp.getPosition()
								&& mutation.getAncestralState().equals(temp.getAncestralState())
								&& mutation.getDerivedState().equals(temp.getDerivedState())) {
							hasSameMutation = true;
							break;
						}
					}

					if (hasSameMutation) {
						linkedList.add(mutation);
					}
				}

				int size = linkedList.size();
				if (size > numOfMaxCommonMutation) {
					numOfMaxCommonMutation = size;
					commonMutations = linkedList;
					node1OfMaxCommonMutation = child1;
					node2OfMaxCommonMutation = child2;
				}

			}
		}

		int size = commonMutations.size();

		if (size == 0) {
			return 0;
		}

		List<GraphicsNode> nodes2merge = new LinkedList<>();
		nodes2merge.add(node1OfMaxCommonMutation);
		nodes2merge.add(node2OfMaxCommonMutation);

//		for (int i = 0; i < childCount; i++) {
//			Node4AppendTree child = (Node4AppendTree) node.getChildAt(i);
//			if (child == node1OfMaxCommonMutation || child == node2OfMaxCommonMutation) {
//				continue;
//			}
//
//			IMutation4Rec[] mutations = child.getMutation();
//			LinkedList<IMutation4Rec> linkedList = new LinkedList<>(Arrays.asList(mutations));
//			linkedList.retainAll(commonMutations);
//
//			if (linkedList.size() != 0) {
//				commonMutations.retainAll(linkedList);
//				nodes2merge.add(child);
//			}
//
//		}

		System.out.println("HHHHHHas merged mutations: " + commonMutations.toString()
				+ "\tnumber of nodes to merge is: " + nodes2merge.size());

		System.out.println("While all node mutations are: ");
		for (int i = 0; i < childCount; i++) {
			GraphicsNode child = (GraphicsNode) node.getChildAt(i);
			List<IMutation4Rec> mutations = child.getMutations();
			String mutationList2string = MutationOperator.mutation4RecList2FullString(mutations);
			System.out.println(mutationList2string);
		}

		GraphicsNode newNode = new GraphicsNode();
		newNode.setMutations(commonMutations);

		if (nodes2merge.size() == childCount) {
			System.err.println("Warnings: all children has the same mutation(s): " + commonMutations.toString() + "\t"
					+ MutationOperator.class);
		} else {
			System.err.println("Child count before: " + node.getChildCount());
			for (GraphicsNode node4AppendTree : nodes2merge) {
				LinkedList<IMutation4Rec> linkedList = new LinkedList<>(node4AppendTree.getMutations());
				linkedList.removeAll(commonMutations);
				node4AppendTree.setMutations(linkedList);
				boolean removeChild = node.removeChild(node4AppendTree);
				if (!removeChild) {
					throw new IllegalArgumentException();
				}
			}

			System.err.println("Child count remove target nodes( nodes that can merge): " + node.getChildCount());

			node.addChild(newNode);
			System.err.println("Child count add new node: " + node.getChildCount());

			for (GraphicsNode node4AppendTree : nodes2merge) {
				newNode.addChild(node4AppendTree);
			}

			System.err.println("Child count add target nodes to new node: " + node.getChildCount());
		}

		mergeCount++;

		return (nodes2merge.size() - 1) * size;
	}

	public static List<IMutation4Rec> getAllMutationsFromInternalNode(Node4BasicNCov19 root, Node4BasicNCov19 node) {
		List<IMutation4Rec> mutations = new ArrayList<>();

		Node4BasicNCov19 tmpNode = node;
		while (true) {
			List<IMutation4Rec> mm = tmpNode.getMutations();
			if (mm != null) {
				for (IMutation4Rec m : mm) {
					mutations.add(m);
				}
			}
			if (tmpNode == root || tmpNode.getParentCount() == 0) {
				break;
			} else {
				tmpNode = (Node4BasicNCov19) tmpNode.getParent();
			}

		}

		return mutations;
	}

	public static List<IMutation4Rec> getAllMutationsFromInternalNodeExcludeRoot(Node4BasicNCov19 root,
			Node4BasicNCov19 node) {
		List<IMutation4Rec> mutations = new ArrayList<>();

		Node4BasicNCov19 tmpNode = node;
		while (true) {
			if (tmpNode == root || tmpNode.getParentCount() == 0) {
				break;
			} else {
				List<IMutation4Rec> mm = tmpNode.getMutations();
				if (mm != null) {
					for (IMutation4Rec m : mm) {
						mutations.add(m);
					}
				}

				tmpNode = (Node4BasicNCov19) tmpNode.getParent();
			}

		}

		return mutations;
	}

	/**
	 * <pre>
	 * 针对indel比较全面的回复突变判定程序，对于也做了比较充分的考量，所以还需要参考删除发生前的状态。
	 * 在传入前要做前置判定，MutationOperator.isBackMutation()判定为true且是一对indel的情况下才需要用此方法
	 * 
	 * 
	 *  examples:
	 *  TTTCTTT27900-  → -27904TTT  -27900TTTC`TTT   
	 * -27900TTTC`TTT  →  CTTT27903C →  TTTCTTT27900-
	 * </pre>
	 * 
	 * @title isBackMutUseState
	 * @createdDate 2024-03-28 18:51
	 * @lastModifiedDate 2024-03-28 18:51
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param insertion
	 * @param deletion
	 * @param stateListBeforeDel
	 * @return
	 * @throws Exception
	 * @return boolean
	 */
	public static boolean isBackMutUseState(IMutation insertion, IMutation deletion,
			List<StateAfterMutation> stateListBeforeDel) throws Exception {
		/*
		 * 要获得stateListBeforeDel其实就得已经知道这是一对indel，
		 * 且谁是deletion,谁是insertion,所以下面注释的部分应该在调用位置前置做
		 */
//		======================================
//		if (!MutationOperator.isBackMutation(firstMut, secondMut)) {
//			// 如果简单判定都不是回复突变，那一定不是回复突变
//			return false;
//		}
//
//		IMutation deletion = null;
//		IMutation insertion = null;
//		if (MutationOperator.isDeletion(firstMut) && MutationOperator.isStrictInsertion(secondMut)) {
//			if (firstMut.getAncestralState().length() > 1 && secondMut.getDerivedState().length() > 1) {
//				deletion = firstMut;
//				insertion = secondMut;
//			}
//
//		}
//
//		if (MutationOperator.isDeletion(secondMut) && MutationOperator.isStrictInsertion(firstMut)) {
//			if (secondMut.getAncestralState().length() > 1 && firstMut.getDerivedState().length() > 1) {
//				deletion = secondMut;
//				insertion = firstMut;
//			}
//		}
//
//		if (deletion == null || insertion == null) {
//			// 要判定的不是一对indel，那在前面简单方法已经判定true的情况下，一定是回复突变
//			return true;
//		}
//		============================================

		if (stateListBeforeDel == null) {
			// 要compare是一对indel，但是没有给deletion前一刻的状态列表
			throw new Exception(
					"When judging pair of indels, please input the stateListBeforeDel!Otherwise, the judgment may be incorrect.");
		}

		// 获取deletion发生后的状态列表

		List<StateAfterMutation> stateListAfterDel = MutationOperator
				.deepCloneListOfStateAfterMutation(stateListBeforeDel);
		wholeGenomeRecover0304.processOneMutation(deletion, stateListAfterDel);

		// 获取插入影响的positon范围
		int insertionStart = insertion.getPosition();
		int insertionEnd = insertionStart - 1 + insertion.getDerivedState().length()
				- insertion.getLastPositionInsertLength();

		// 判定在deletion发生前后end和end+1位置的状态是否一致
		StateAfterMutation endPosInBefore = null;
		StateAfterMutation endPosInAfter = null;
		StateAfterMutation endPlusOneInBefore = null;
		StateAfterMutation endPlusOneInAfter = null;
//		
//		========================

		// 另一种方式：已知insertion的范围，直接根据del前的状态，取这个范围内序列，然后和deletion的字符串比较。
//		String deleteStringAccordingInsertPoString=StateAfterMutationOperator.getSequence(stateListBeforeDel,insertionStart,insertionEnd,wholeGenomeRecover0304.getRefGenomeSequence());

//		if(deleteStringAccordingInsertPoString.equals(deletion.getAncestralState())) {
//			return true;
//		}else {
//			return false;
//		}
//		
//		==================

		for (StateAfterMutation s : stateListBeforeDel) {
			if (s.getPosition() == insertionEnd) {
				endPosInBefore = s;
			}
			if (s.getPosition() == insertionEnd + 1) {
				endPlusOneInBefore = s;
			}
		}

		for (StateAfterMutation s : stateListAfterDel) {
			if (s.getPosition() == insertionEnd) {
				endPosInAfter = s;
			}
			if (s.getPosition() == insertionEnd + 1) {
				endPlusOneInAfter = s;
			}
		}

		boolean endPosEqual = false;

		if (endPosInBefore == null && endPosInAfter == null) {
			// 都是ref状态，相等
			endPosEqual = true;
		}
		if (endPosInBefore != null && endPosInAfter != null) {
			if (endPosInBefore.equals(endPosInAfter)) {
				// 都不是ref状态，但是相等
				endPosEqual = true;
			}
		}

		boolean endPosPlusOneEqual = false;
		if (endPlusOneInBefore == null && endPlusOneInAfter == null) {
			// 都是ref状态，相等
			endPosPlusOneEqual = true;
		}
		if (endPlusOneInBefore != null && endPlusOneInAfter != null) {
			if (endPlusOneInBefore.equals(endPlusOneInAfter)) {
				// 都不是ref状态，但是相等
				endPosPlusOneEqual = true;
			}
		}

		if (!endPosEqual && endPosPlusOneEqual) {
			// end+1一样，说明deletion的end与insertion一致。进入compare
			return true;
		} else {
			return false;
		}

	}

	/**
	 * 
	 * <pre>
	 * 比较全面的回复突变判定程序，对于indel也做了比较充分的考量，所以还需要参考删除发生前的状态。
	 * 在传入前要做前置判定，MutationOperator.isBackMutation()判定为true且是一对indel的情况下才需要用此方法
	 *  
	 *  examples:
	 *  TTTCTTT27900-  → -27904TTT  -27900TTTC`TTT   
	 * -27900TTTC`TTT  →  CTTT27903C →  TTTCTTT27900-
	 * </pre>
	 * 
	 * @title isBackMutUseNode
	 * @createdDate 2024-03-28 18:58
	 * @lastModifiedDate 2024-03-28 18:58
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param insertion
	 * @param deletion
	 * @param nodeWithDel
	 * @return
	 * @return boolean
	 */
	public static boolean isBackMutUseNode(IMutation insertion, IMutation deletion, Node4AppendTree nodeWithDel) {
		if (nodeWithDel == null) {
			try {
				return isBackMutUseState(insertion, deletion, null);
			} catch (Exception e) {
				e.printStackTrace();
			}
		} else {
			Optional<Node4AppendTree> parentOptional = EvolNodeUtil.getParent(nodeWithDel);
			List<StateAfterMutation> parentStateList = new ArrayList<StateAfterMutation>();
			if (parentOptional.isPresent()) {
				parentStateList = parentOptional.get().getListOfStateAfterMutations();
			}

			List<IMutation4Rec> nodeMuts = nodeWithDel.getMutations();

			List<StateAfterMutation> stateListBeforeDel = MutationOperator
					.deepCloneListOfStateAfterMutation(parentStateList);

			for (IMutation m : nodeMuts) {
				if (!m.equals(deletion)) {
					try {
						wholeGenomeRecover0304.processOneMutation(m, stateListBeforeDel);
					} catch (ParseException e) {
						e.printStackTrace();
					}
				} else {
					break;
				}

			}

			try {
				return isBackMutUseState(insertion, deletion, stateListBeforeDel);
			} catch (Exception e) {

				e.printStackTrace();
			}

		}
		return false;
	}

}
