package egps.module.ncov.analysis.polish;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableInt;

import egps.common.model.datatransfer.Tuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.Mutation0302;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;

/**
 * <pre>
 * 如果一个突变发生后，后面又发生了多个分支回复，如果把当前突变下移，如果新生成的recurrent数目少于消除的回复数目+1，就可以降低parsimony。
 * 就算相等，也可以降低一些样本的累计突变数目。
 * 这个版本是每个突变遍历的版本。
 * 
 * 
 *               |----
 *        |--**--|
 *        |      |--T1A-
 *        |
 * --A1T--|
 *        |              |-------
 *        |       |--**--|---T1A----
 *        |--** --|
 *                |---T1A---
 * （**是其他突变，这个例子里，A1T下移，可以消除4个突变，再新生成2个recurrent mutation）
 * 
 * </pre>
 * 
 * @title RoutinePolish_MergeSparkleBackMut
 * @createdDate 2023-10-09 16:40
 * @lastModifiedDate 2023-10-09 16:40
 * @author yjn
 * @since 1.7
 * 
 */
public class RoutinePolish_MergeScatteredMut implements ITreePolishment {

	private Logger log = Logger.getLogger(RoutinePolish_MergeScatteredMut.class.getName());
	protected boolean shouldRunAgain = false;
	protected MutableInt totalCase = new MutableInt();

	StatesDissector statesDissector = new StatesDissector();
	WholeGenomeRecover0304 wholeGenomeRecover0304 = new WholeGenomeRecover0304();
	Node4BasicNCov19 mrca;

	/**
	 * 
	 * 遍历树，获得backMut和Recurrent Mut的相关信息
	 * 
	 * @title traverseTree
	 * @createdDate 2023-10-10 10:03
	 * @lastModifiedDate 2023-10-10 10:03
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	private boolean getSearchBean4ScatteredBackMut(SearchBean bean, Node4BasicNCov19 node) {

		if (!node.equals(bean.getStartNode())) {
			// 检查当前节点是否满足带有回复
			List<IMutation4Rec> muts = node.getMutations();
			List<String> mutStringList = new ArrayList<>();
			for (IMutation4Rec m : muts) {
				mutStringList.add(m.toString());
			}

			if (mutStringList.contains(bean.getBackMutString())) {
				bean.setRemovedMutCount(bean.getRemovedMutCount() + 1);
				bean.getNodeWithMutationNeededMerge().add(node);
				return false;
			}

			// 如果不带回复，但是带有影响关注突变对应位点的突变，则也不再继续遍历子节点
			// 当前节点带有影响当前位点的突变时，就不能再往前回溯parent了，因为往前提取就会状态异常。
			boolean isEffected = isPosConflict(node, bean.getMut());
			if (isEffected) {
				// 这里return true，相当于当前节点添加interested mutation
				return true;
			}
		}

		// 如果不带有影响关注突变对应位点的突变，继续遍历子节点
		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(node);
		int noBackMutCladeCount = 0;
		List<Node4BasicNCov19> noBackMutCladeList = new ArrayList<>();
		IMutation4Rec interestedMut = bean.getMut();
		for (Node4BasicNCov19 child : children) {
			if (getSearchBean4ScatteredBackMut(bean, child)) {

				List<IMutation4Rec> childMuts = child.getMutations();
				boolean containSamePosMut = false;

				/*
				 * 对于interestedMut如果是A1T的情况，如果当前枝带有T1C,那么不用多生成A1T,把T1C变成A1C就行，不会增加突变数目。
				 * 且带有回复的在前面已经判定并return了,所以这里判定m.getAncestralState().equals(interestedMut.
				 * getDerivedState()就可以了。
				 */
				for (IMutation4Rec m : childMuts) {
					if (MutationOperator.isPointMutation(m)) {
						if (m.getPosition() == interestedMut.getPosition()
								&& m.getAncestralState().equals(interestedMut.getDerivedState())) {
							containSamePosMut = true;
							bean.getNodeNeedChangeMutState().add(child);
						}

					}

				}

				if (!containSamePosMut) {
					noBackMutCladeCount++;
					noBackMutCladeList.add(child);
				}

			}

		}

		if (noBackMutCladeCount == children.size()) {
			// 如果所有子节点都不满足带有回复突变，返回true
			return true;
		} else {
			// 在children这一层的生成一个recurrentMut就行，如果noBackMutCladeList里节点多于1个，则后面需要生成midNode,然后赋值这个recurrentMut
			if (noBackMutCladeCount > 0) {
				/**
				 * <pre>
				 *                        |-----
				 *        |--T1A(false)---|
				 *        |               |-----
				 * --A1T--|
				 *        |               |-----T1A(false)----
				 *        |----(false)----|
				 *                        |-----(true)---
				 * 
				 * 
				 * 注意这里一定要加一个大于0的判定，等于0的情况是generate的突变位于下一层，这时候noBackMutCladeCount是0也不等于child.size，会进入这里
				 * </pre>
				 */

				bean.setGeneratedMutCount(bean.getGeneratedMutCount() + 1);
				bean.getNodeWithMutationNeededGenerate().add(noBackMutCladeList);
			}

		}

		return false;
	}

	private boolean isPosConflict(Node4BasicNCov19 node, IMutation4Rec interestedMut) {
		int interestedPos = interestedMut.getPosition();
		List<IMutation4Rec> muts4SubTreeRoot = node.getMutations();
		boolean isEffected = false;
		for (IMutation4Rec m : muts4SubTreeRoot) {
			if (MutationOperator.isPointMutation(m)) {
				if (m.getPosition() == interestedPos) {
					isEffected = true;
				}
			} else if (MutationOperator.isDeletion(m)) {
				if (interestedPos >= m.getPosition()
						&& interestedPos <= m.getPosition() + m.getAncestralState().length()) {
					isEffected = true;
				}
			} else {
				if (interestedPos >= m.getPosition()
						&& interestedPos <= m.getPosition() + m.getDerivedState().length()) {
					isEffected = true;
				}
			}

		}

		return isEffected;
	}

	/**
	 * 
	 * 对每个节点进行判定和实际调整的方法
	 * 
	 * @title processScatteredBackMut
	 * @createdDate 2023-11-24 16:02
	 * @lastModifiedDate 2023-11-24 16:02
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param currentNode
	 * @return void
	 */
	private void processScatteredBackMut(Node4BasicNCov19 currentNode) {
		List<IMutation4Rec> mutList4CurrentNode = currentNode.getMutations();

		// 用迭代器，是因为后面要进行remove操作
		Iterator<IMutation4Rec> iterator = mutList4CurrentNode.iterator();
		while (iterator.hasNext()) {
			IMutation4Rec interestedMut = iterator.next();
			SearchBean bean = new SearchBean(currentNode, interestedMut);
			// 遍历以currentNode为根的子树，判定当前的interestedMut是否需要优化
			getSearchBean4ScatteredBackMut(bean, bean.startNode);

			// ========对于可以降低parsimony或者降低累积突变的情况进行处理========
			if (bean.getStartNode().getChildCount() != 0 && bean.getRemovedMutCount() != 0
					&& bean.getRemovedMutCount() + 1 >= bean.getGeneratedMutCount()) {

				totalCase.increment();
				shouldRunAgain = true;
				StringJoiner stringJoiner = new StringJoiner(" ");
				stringJoiner.add("The scattered back mutation is").add(interestedMut.toString());
				log.log(Level.INFO, "{0} has scattered back mutation.",
						new Object[] { bean.getStartNode().getCGBID() });
				log.log(Level.INFO, stringJoiner.toString());

//				System.out.println(bean.getStartNode().getCGBID() + "\t" + bean.getMut().toString() + "\t"
//						+ bean.getRemovedMutCount() + "\t" + bean.getGeneratedMutCount());

				// 1. currentNode上的interestedMut要移除
				iterator.remove();

				// 2. 删除backMutation列表里的节点上带有的回复突变

				for (Node4BasicNCov19 nodeRemoveBackMut : bean.getNodeWithMutationNeededMerge()) {

					log.log(Level.INFO, "{0} needs remove back mutation.",
							new Object[] { nodeRemoveBackMut.getCGBID() });
					List<IMutation4Rec> muts4NodeRemoveBackMut = nodeRemoveBackMut.getMutations();

					Iterator<IMutation4Rec> iterator4NodeWithBackMut = muts4NodeRemoveBackMut.iterator();
					while (iterator4NodeWithBackMut.hasNext()) {
						IMutation4Rec candidate = iterator4NodeWithBackMut.next();
						IMutation4Rec backMut = bean.getBackMut();
						if (candidate.toString().equals(backMut.toString())) {
							iterator4NodeWithBackMut.remove();
						}
					}

				}

				// 3. 在recurrent列表的节点上生成recurrent突变，且因为这个突变是下移来的，所以必须放在突变列表的第一个

				for (List<Node4BasicNCov19> nodeAddRecurrentList : bean.getNodeWithMutationNeededGenerate()) {

					if (nodeAddRecurrentList.size() == 0) {// 其实不会有0的情况，这里只是加个保险
						continue;
					}

					if (nodeAddRecurrentList.size() > 1) {
						// 一个层级上有多个节点要获得recurrent,则生成一个midNode赋值interestedMut
						Node4AppendTree midNode = new Node4AppendTree();
						Node4BasicNCov19 parent = EvolNodeUtil.getParent(nodeAddRecurrentList.get(0)).get();
						List<IMutation4Rec> muts4MidNode = new ArrayList<>();
						/*
						 * 20250121-yjn:注意这里下移的突变一定要克隆，因为两个merge
						 * scatter在突变下移碰到同一位点的突变时会进行突变的修改。如果不克隆，共用地址的话会导致状态异常。
						 */
						muts4MidNode.add(MutationOperator.cloneOneMutation(interestedMut));
						midNode.setMutations(muts4MidNode);

						parent.addChild(midNode);

						for (Node4BasicNCov19 nn : nodeAddRecurrentList) {
							log.log(Level.INFO, "{0} needs add recurrent mutation.", new Object[] { nn.getCGBID() });
							nn.removeAllParent();
							midNode.addChild(nn);
						}

						LocalDate assginDate = QuickUtil.assignDate4onlyOneInternalNodeQuickButRough(midNode);
						log.log(Level.INFO, " midNode date {0}", new Object[] { assginDate.toString() });
						// yjn:midNod的时间不能简单parent+1去赋值。因为有时候本身空间就只有1，会导致在拓扑结构重推的时候出问题
						midNode.setLocalDate(assginDate);

					} else {
						// 一个层级上只有一节点要获得recurrent,则直接添加interestedMut。但注意因为这个突变是下移来的，所以必须放在突变列表的第一个
						Node4BasicNCov19 nodeAddRecurrent = nodeAddRecurrentList.get(0);
						log.log(Level.INFO, "{0} needs add recurrent mutation.",
								new Object[] { nodeAddRecurrent.getCGBID() });
						List<IMutation4Rec> muts4NodeAddRecurrent = nodeAddRecurrent.getMutations();
						muts4NodeAddRecurrent.add(0, bean.getMut());

						// 更新完突变列表后，需要重新计算父节点的累计突变，然后获得状态，然后加上当前节点的突变，获得当前节点的状态，然后重新推断突变。因为会有A1T,T1C的情况。
						Node4BasicNCov19 parent = EvolNodeUtil.getParent(nodeAddRecurrent).get();
						List<IMutation4Rec> mutsFromRoot = NodeMutationOperator.getAllMutationsFromRoot(parent);
						List<StateAfterMutation> parentStates = new ArrayList<>();
						try {
							parentStates = wholeGenomeRecover0304.processAllMutation(mutsFromRoot);
							List<StateAfterMutation> nodeStates = MutationOperator
									.deepCloneListOfStateAfterMutation(parentStates);

							for (IMutation mm : muts4NodeAddRecurrent) {
								wholeGenomeRecover0304.processOneMutation(mm, nodeStates);
							}

							List<IMutation4Rec> reInferedMuts = statesDissector
									.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(parentStates, nodeStates,
											wholeGenomeRecover0304.getRefGenomeSequence());
							nodeAddRecurrent.setMutations(reInferedMuts);
						} catch (ParseException e) {
							e.printStackTrace();
						}
					}

				}

				// 4. 在needChangeState列表的节点上修改位点对应的突变的状态
				for (Node4BasicNCov19 nodeNeedChangeState : bean.getNodeNeedChangeMutState()) {
					List<IMutation4Rec> muts = nodeNeedChangeState.getMutations();
					// 对于interestedMut如果是A1T的情况，如果当前枝带有T1C,那么不用多生成T1A,把T1C变成A1C就行，不会增加突变数目。
					for (IMutation4Rec m : muts) {
						if (!MutationOperator.isPointMutation(m)) {
							continue;
						}

						if (m.getPosition() == interestedMut.getPosition()
								&& m.getAncestralState().equals(interestedMut.getDerivedState())) {

							m.setAncestralState(interestedMut.getAncestralState());
							log.log(Level.INFO, "mergeState:{0} ", new Object[] { bean.getStartNode().getCGBID() });

						}

					}
				}

//				5. 突变移除后，可能产生无突变的枝，需要进行拓扑结构重推。
				// *****不再使用CRITERON_OF_MERGE，拓扑结构统一在RoutainPolish_MergeParallelNoMutPathAndRearrangeTopology解决******
				// 如果移除后内枝上没有突变，需要重新进行拓扑结构的推断。且如果本身sibling有一个无突变的路径，还会形成平行的无突变路径。
//				for (Node4BasicNCov19 nodeRemoveBackMut : bean.getNodeBackMutationNeededMerge()) {
//					// 如果内枝移除回复突变后枝上没有突变，需要重推拓扑结构，且可能出现平行的无突变的路径，需要处理。
//				
//				//		============旧的，稳定后删除=============
//					List<IMutation4Rec> muts4NodeRemoveBackMut = nodeRemoveBackMut.getMutations();
//					if (muts4NodeRemoveBackMut.size() == 0 && nodeRemoveBackMut.getChildCount() != 0) {
//				
////						List<Node4BasicNCov19> children4NodeRemoveBackMut = EvolNodeUtil
////								.getChildren(nodeRemoveBackMut);
////
////						Node4BasicNCov19 parent4NodeRemoveBackMut = EvolNodeUtil.getParent(nodeRemoveBackMut).get();
////						long between = ChronoUnit.DAYS.between(parent4NodeRemoveBackMut.getLocalDate(),
////								nodeRemoveBackMut.getLocalDate());
////
////						if (between < TreeBuilderParameter.CRITERON_OF_MERGE) {
////							nodeRemoveBackMut.removeAllChild();
////							parent4NodeRemoveBackMut.removeChild(nodeRemoveBackMut);
////							for (Node4BasicNCov19 c : children4NodeRemoveBackMut) {
////								parent4NodeRemoveBackMut.addChild(c);
////							}
////						}
//
//				//=======新的============
//						Node4BasicNCov19 parentNode = EvolNodeUtil.getParent(nodeRemoveBackMut).get();
//						if (parentNode != null) {
//							mergeParallelNoMutPath.method4NewGeneratedNoMutNodeInPolish(10, parentNode);
//						}
//					}
//
//				}

//				if (mutList4CurrentNode.size() == 0 && currentNode.getChildCount() != 0) {
////					============旧的，稳定后删除=============
//					
////					List<Node4BasicNCov19> children4CurrentNode = EvolNodeUtil.getChildren(currentNode);
////					Node4BasicNCov19 parent4CurrentNode = EvolNodeUtil.getParent(currentNode).get();
////					long between = ChronoUnit.DAYS.between(parent4CurrentNode.getLocalDate(),
////							currentNode.getLocalDate());
////
////					if (between < TreeBuilderParameter.CRITERON_OF_MERGE) {
////						currentNode.removeAllChild();
////						parent4CurrentNode.removeChild(currentNode);
////						for (Node4BasicNCov19 c : children4CurrentNode) {
////							parent4CurrentNode.addChild(c);
////						}
////					}
////					=======新的============
//					Node4BasicNCov19 parentNode = EvolNodeUtil.getParent(currentNode).get();
//					if (parentNode != null) {
//						mergeParallelNoMutPath.method4NewGeneratedNoMutNodeInPolish(10, parentNode);
//					}
//
//				}

			}
		}

	}

	/**
	 * 
	 * 遍历树，获得backMut和Recurrent Mut的相关信息。因为是合并散落的recurrent mutation,需要给一个向下判定的层级数目。
	 * 
	 * 
	 * @title getSearchBean4ScatteredRecurrentMut
	 * @createdDate 2023-12-10 16:07
	 * @lastModifiedDate 2023-12-10 16:07
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param bean
	 * @param node
	 * @param iterateDepth
	 * @return
	 * @return boolean
	 */
	private boolean getSearchBean4ScatteredRecurrentMut(SearchBean bean, Node4BasicNCov19 node, int iterateDepth) {

		// 检查当前节点是否满足带interested mut
		List<IMutation4Rec> muts = node.getMutations();
		IMutation4Rec interestedMut = bean.getMut();
		if (muts.contains(interestedMut)) {// 当前节点带有recurrent突变
			bean.setRemovedMutCount(bean.getRemovedMutCount() + 1);
			bean.getNodeWithMutationNeededMerge().add(node);
			return false;
		}

		if (iterateDepth <= 0) {
			// 深度达到了，不用再遍历了。且节点不带recurrent,返回true.
			return true;
		}

		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(node);
		int noRecurrentMutCladeCount = 0;
		List<Node4BasicNCov19> noRecurrentMutCladeList = new ArrayList<>();
		int depth = iterateDepth - 1;
		for (Node4BasicNCov19 child : children) {
			if (getSearchBean4ScatteredRecurrentMut(bean, child, depth)) {
				List<IMutation4Rec> childMuts = child.getMutations();
				boolean containSamePosMut = false;

				// 对于interestedMut如果是A1T的情况，如果当前枝带有A1C,那么不用多生成T1A,把A1C变成T1C就行，不会增加突变数目。
				for (IMutation4Rec m : childMuts) {
					if (MutationOperator.isPointMutation(m)) {
						if (m.getPosition() == interestedMut.getPosition()
								&& m.getAncestralState().equals(interestedMut.getAncestralState())) {
							containSamePosMut = true;
							bean.getNodeNeedChangeMutState().add(child);
						}

					}

				}

				if (!containSamePosMut) {
					noRecurrentMutCladeCount++;
					noRecurrentMutCladeList.add(child);
				}

			}
		}

		if (noRecurrentMutCladeCount == children.size()) {
			// 如果当前所有子节点都不满足带有recurrent突变，返回true
			return true;
		} else {
			// 在children这一层的生成一个backMut就行，如果noRecurrentCladeList里节点多于1个，则后面需要生成midNode,然后赋值这个backMut
			if (noRecurrentMutCladeCount > 0) {
				/**
				 * <pre>
				 * 注意这里一定要加一个大于0的判定，等于0的情况是generate的突变位于下一层，这时候noBackMutCladeCount是0也不等于child.size，会进入这里
				 *                        |-----
				 *        |--T1A(false)---|
				 *        |               |-----
				 * -------|
				 *        |               |-----T1A(false)----
				 *        |----(false)----|              |-----(true)----
				 *                        |-----(false)--|
				 *                                       |------T1A(false)-------
				 * 
				 * 
				 * 
				   * 还有另一种情况
				 * 
				 * 				          |-----
				 *        |--T1A(false)---|
				 *        |               |-----
				 * -------|
				 *        |        |-----T1A(false)----
				 *        |--------|-----T1C(false)----
				 *                 |-----T1G(false)----
				 * 
				 * </pre>
				 */

				bean.getNodeWithMutationNeededGenerate().add(noRecurrentMutCladeList);

				if (!node.equals(bean.getStartNode())) {
					/**
					 * 如果是startNode的child生成回复，那实际上后面可以提取到前面去，会消掉一个突变。
					 * 虽然当前parsimony优化值是0,但回复突变处理完是降的。所以这种情况不记入new generate
					 */
					bean.setGeneratedMutCount(bean.getGeneratedMutCount() + 1);
				}
			}
		}

		return false;
	}

	private boolean getSearchBean4ScatteredRecurrentMutWithKnownBean(SearchBean bean, Node4BasicNCov19 node,
			int iterateDepth, SearchBean knownBean) {

		// 检查当前节点是否满足带interested mut
		List<IMutation4Rec> muts = node.getMutations();
		if (muts.contains(bean.getMut())) {// 当前节点带有recurrent突变
			bean.setRemovedMutCount(bean.getRemovedMutCount() + 1);
			bean.getNodeWithMutationNeededMerge().add(node);
			return false;
		}

		if (iterateDepth <= 0) {
			// 深度达到了，不用再遍历了。且节点不带recurrent,返回true.
			return true;
		}

		// 如果不带有回复，继续遍历子节点

		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(node);
		int noRecurrentMutCladeCount = 0;
		List<Node4BasicNCov19> noRecurrentMutCladeList = new ArrayList<>();
		int depth = iterateDepth - 1;
		for (Node4BasicNCov19 child : children) {
			if (knownBean.getStartNode().equals(child)) {
				bean.setRemovedMutCount(bean.getRemovedMutCount() + knownBean.getRemovedMutCount());
				bean.setGeneratedMutCount(bean.getGeneratedMutCount() + knownBean.getGeneratedMutCount());
				bean.getNodeWithMutationNeededMerge().addAll(knownBean.getNodeWithMutationNeededMerge());
				bean.getNodeWithMutationNeededGenerate().addAll(knownBean.getNodeWithMutationNeededGenerate());
			} else {
				if (getSearchBean4ScatteredRecurrentMut(bean, child, depth)) {
					noRecurrentMutCladeCount++;
					noRecurrentMutCladeList.add(child);
				}
			}

		}

		if (noRecurrentMutCladeCount == children.size()) {
			// 如果当前所有子节点都不满足带有recurrent突变，返回true
			return true;
		} else {
			// 在children这一层的生成一个backMut就行，如果noRecurrentCladeList里节点多于1个，则后面需要生成midNode,然后赋值这个backMut
			if (noRecurrentMutCladeCount > 0) {
				bean.setGeneratedMutCount(bean.getGeneratedMutCount() + 1);
				bean.getNodeWithMutationNeededGenerate().add(noRecurrentMutCladeList);
			}
		}

		return false;
	}

	/**
	 * 
	 * 获取祖先节点，depth=1就是获取parent,depth=2就是获取grandParent
	 * 
	 * @title getAncestorWithDepth
	 * @createdDate 2023-12-10 15:04
	 * @lastModifiedDate 2023-12-10 15:04
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param depth
	 * @return
	 * @return Node4BasicNCov19
	 */
	private Node4BasicNCov19 getAncestorWithDepth(Node4BasicNCov19 node, int depth) {
		Node4BasicNCov19 ancstor = node;
		Optional<Node4BasicNCov19> parentOptional = EvolNodeUtil.getParent(node);
		while (parentOptional.isPresent() && depth > 0) {
			ancstor = parentOptional.get();
			parentOptional = EvolNodeUtil.getParent(ancstor);
			depth--;
		}
		return ancstor;
	}

	private List<Node4BasicNCov19> getAncestorListWithDepth(Node4BasicNCov19 node, int depth) {
		List<Node4BasicNCov19> ancestorList = new ArrayList<Node4BasicNCov19>();
		Node4BasicNCov19 ancestor = node;
		Optional<Node4BasicNCov19> parentOptional = EvolNodeUtil.getParent(node);
		while (parentOptional.isPresent() && depth > 0) {
			ancestor = parentOptional.get();
			ancestorList.add(ancestor);
			parentOptional = EvolNodeUtil.getParent(ancestor);
			depth--;
		}
		return ancestorList;
	}

	/**
	 * 
	 * 对潜在的优化突变进行实际的判断和操作的方法 返回值为是否经历过优化操作
	 * 
	 * @title manipulatingScatteredRecurrentMuts
	 * @createdDate 2023-12-10 15:28
	 * @lastModifiedDate 2023-12-10 15:28
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param currentNode
	 * @param interestedMut
	 * @param parentSearchDepth
	 * @param childSearchDepth
	 * @param parentSearchAccelearteThreshold
	 * @param iterator
	 * @param parentStart
	 * @return
	 * @return boolean
	 */
	private boolean manipulatingScatteredRecurrentMuts(Node4BasicNCov19 currentNode, IMutation4Rec interestedMut,
			int parentSearchDepth, int childSearchDepth, Iterator<IMutation4Rec> iterator) {

		// 记录是否经历了优化
		boolean isOptimized = false;
		SearchBean optimzedBean = null;

		Node4BasicNCov19 subTreeRoot = EvolNodeUtil.getParent(currentNode).get();

		int getParentDepth = parentSearchDepth;

		int bestDecrease = Integer.MIN_VALUE;

		// subTreeRoot也不能是mrca或者root
		while (getParentDepth > 0 && subTreeRoot != null && !subTreeRoot.equals(mrca)
				&& subTreeRoot.getLocalDate() != null) {

			// 搜索每个子节点深度
			for (int i = 1; i < childSearchDepth; i++) {
				SearchBean bean = new SearchBean(subTreeRoot, interestedMut);
				getSearchBean4ScatteredRecurrentMut(bean, bean.startNode, i);

				int decrease = bean.getRemovedMutCount() - bean.getGeneratedMutCount() - 1;

				if (bean.getRemovedMutCount() != 0 && decrease > 0) {
					optimzedBean = bean;
					isOptimized = true;
					break;

				} else if (decrease > bestDecrease) {
					bestDecrease = decrease;
				}
			}

			// 当前节点带有影响当前位点的突变时，就不能再往前回溯parent了，因为往前提取就会状态异常。
			boolean isEffected = isPosConflict(subTreeRoot, interestedMut);
			if (isEffected) {
				break;
			}

			if (optimzedBean == null && bestDecrease + EvolNodeUtil.getSibling(currentNode).size() > 0) {// 当前parent如果距离降parsimony差距很大，那完全没必要继续往上搜索
				// 第二个条件是优化加速，如果当前的优化值是-2，只有一个sibling，就算个一个sibling也提出一个，然后可以merge，那在pp层优化值也就是-1,就直接不用看了
				Optional<Node4BasicNCov19> parentOptional = EvolNodeUtil.getParent(subTreeRoot);
				if (parentOptional.isPresent()) {
					subTreeRoot = parentOptional.get();
					getParentDepth--;
				} else {
					break;
				}
			} else {
				break;
			}

		}

		if (optimzedBean != null) {
			// 找到了可以优化的
			totalCase.increment();
			shouldRunAgain = true;
			StringJoiner stringJoiner = new StringJoiner(" ");
			stringJoiner.add("The scattered recurrent mutation is").add(optimzedBean.getMut().toString());
			log.log(Level.INFO, "{0} has scattered recurrent mutation.",
					new Object[] { optimzedBean.getStartNode().getCGBID() });
			log.log(Level.INFO, stringJoiner.toString());

			// 输出了一下那些parsimony当前为0，但是可以再消除回复突变后降低parsimony的
//			for (List<Node4BasicNCov19> list : optimzedBean.getNodeWithMutationNeededGenerate()) {
//				if (list.get(0).getParent().equals(optimzedBean.getStartNode())) {
//					System.out.println(optimzedBean.getStartNode().getCGBID() + "\t" + optimzedBean.getMut().toString()
//							+ "\t" + optimzedBean.getRemovedMutCount() + "\t" + optimzedBean.getGeneratedMutCount());
//				}
//			}

//			System.out.println(optimzedBean.getStartNode().getCGBID() + "\t" + optimzedBean.getMut().toString() + "\t"
//					+ optimzedBean.getRemovedMutCount() + "\t" + optimzedBean.getGeneratedMutCount());


			// 1.bean.startNode上的要增加interestedNode，且因为这个突变是上移来的，所以放在突变列表的最后一个即可。
			Node4BasicNCov19 startNode = optimzedBean.getStartNode();
			List<IMutation4Rec> muts4StartNode = startNode.getMutations();
			// yjn:使用克隆的突变，以防在未知处的突变修改造成状态异常
			muts4StartNode.add(MutationOperator.cloneOneMutation(optimzedBean.getMut()));

			// 但可能可以突变合并，要根据状态重推突变。
			Optional<Node4BasicNCov19> parentOptional = EvolNodeUtil.getParent(startNode);
			if (parentOptional.isPresent()) {
				Node4BasicNCov19 parentOfStartNode = EvolNodeUtil.getParent(startNode).get();
				List<IMutation4Rec> mutsFromRoot4ParentOfStartNode = NodeMutationOperator
						.getAllMutationsFromRoot(parentOfStartNode);
				List<StateAfterMutation> parentOfStartNodeState = new ArrayList<>();
				try {
					parentOfStartNodeState = wholeGenomeRecover0304.processAllMutation(mutsFromRoot4ParentOfStartNode);
					List<StateAfterMutation> nodeStates = MutationOperator
							.deepCloneListOfStateAfterMutation(parentOfStartNodeState);

					for (IMutation mm : muts4StartNode) {
						wholeGenomeRecover0304.processOneMutation(mm, nodeStates);
					}

					List<IMutation4Rec> reInferedMuts = statesDissector
							.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(parentOfStartNodeState, nodeStates,
									wholeGenomeRecover0304.getRefGenomeSequence());
					startNode.setMutations(reInferedMuts);
				} catch (ParseException e) {
					e.printStackTrace();
				}
			}

			// 2. 删除recurrentMutation列表里的节点上带有的interestedMut

			for (Node4BasicNCov19 nodeRemoveRecurrentMut : optimzedBean.getNodeWithMutationNeededMerge()) {

				log.log(Level.INFO, "{0} needs remove recurrent mutation.",
						new Object[] { nodeRemoveRecurrentMut.getCGBID() });
				List<IMutation4Rec> muts4NodeRemoveRecurrentMut = nodeRemoveRecurrentMut.getMutations();
				Iterator<IMutation4Rec> iterator4NodeWithRecurrentMut;
				if (nodeRemoveRecurrentMut.equals(currentNode)) {
					// 如果就是currentNode，就不要再创建一个迭代器去remove了。用新的迭代器remove后会出现问题。直接当前迭代器remove就行。
					iterator.remove();
				} else {
					iterator4NodeWithRecurrentMut = muts4NodeRemoveRecurrentMut.iterator();

					while (iterator4NodeWithRecurrentMut.hasNext()) {
						IMutation4Rec candidate = iterator4NodeWithRecurrentMut.next();
						if (candidate.equals(optimzedBean.getMut())) {
							iterator4NodeWithRecurrentMut.remove();
							break;
						}
					}
				}

			}

			// 3. 在backMut列表的节点上生成backMut，且因为这个突变是下移来的，所以必须放在突变列表的第一个

			for (List<Node4BasicNCov19> nodeAddBackMutList : optimzedBean.getNodeWithMutationNeededGenerate()) {

				if (nodeAddBackMutList.size() == 0) {// 其实不会有0的情况，这里只是加个保险
					continue;
				}

				// nodeAddBackMut为将要添加回复突变的节点，可能是新生成的midNode,也可能是已有节点，取决于nodeAddBackMutList的size
				Node4BasicNCov19 nodeAddBackMut;

				if (nodeAddBackMutList.size() > 1) {
					// 一个层级上有多个节点要获得backMut,则生成一个midNode赋值backMut
					Node4AppendTree midNode = new Node4AppendTree();
					Node4BasicNCov19 parent = EvolNodeUtil.getParent(nodeAddBackMutList.get(0)).get();
					List<IMutation4Rec> muts4MidNode = new ArrayList<>();
					// yjn:使用克隆的突变，以防在未知处的突变修改造成状态异常
					muts4MidNode.add(MutationOperator.cloneOneMutation(optimzedBean.getBackMut()));
					midNode.setMutations(muts4MidNode);
					parent.addChild(midNode);

					for (Node4BasicNCov19 nn : nodeAddBackMutList) {
						log.log(Level.INFO, "{0} needs add back mutation.", new Object[] { nn.getCGBID() });
						nn.removeAllParent();
						midNode.addChild(nn);
					}

					LocalDate assginDate = QuickUtil.assignDate4onlyOneInternalNodeQuickButRough(midNode);
					log.log(Level.INFO, " midNode date {0}", new Object[] { assginDate.toString() });
					// yjn:midNod的时间不能简单parent+1去赋值。因为有时候本身空间就只有1，会导致在拓扑结构重推的时候出问题
					midNode.setLocalDate(assginDate);

					nodeAddBackMut = midNode;
				} else {
					// 一个层级上只有一节点要获得backMut,则直接添加backMut。但注意因为这个突变是下移来的，所以必须放在突变列表的第一个
					nodeAddBackMut = nodeAddBackMutList.get(0);
					log.log(Level.INFO, "{0} needs add back mutation.", new Object[] { nodeAddBackMut.getCGBID() });
					List<IMutation4Rec> muts4NodeAddRecurrent = nodeAddBackMut.getMutations();
					muts4NodeAddRecurrent.add(0, optimzedBean.getBackMut());

					// 更新完突变列表后，需要重新计算父节点的累计突变，然后获得状态，然后加上当前节点的突变，获得当前节点的状态，然后重新推断突变。因为会有A1T,T1C的情况。
					Node4BasicNCov19 parent = EvolNodeUtil.getParent(nodeAddBackMut).get();
					List<IMutation4Rec> mutsFromRoot = NodeMutationOperator.getAllMutationsFromRoot(parent);
					List<StateAfterMutation> parentStates = new ArrayList<>();
					try {
						parentStates = wholeGenomeRecover0304.processAllMutation(mutsFromRoot);
						List<StateAfterMutation> nodeStates = MutationOperator
								.deepCloneListOfStateAfterMutation(parentStates);

						for (IMutation mm : muts4NodeAddRecurrent) {
							wholeGenomeRecover0304.processOneMutation(mm, nodeStates);
						}

						List<IMutation4Rec> reInferedMuts = statesDissector
								.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(parentStates, nodeStates,
										wholeGenomeRecover0304.getRefGenomeSequence());
						nodeAddBackMut.setMutations(reInferedMuts);
					} catch (ParseException e) {
						e.printStackTrace();
					}
				}

				/**
				 * <pre>
				 * 
				 * 注意：如果是要生成回复的节点是startNode的子节点，这种情况前面是没有countGenerate的。
				 * 当下也不需要生成回复，需要把它往前移动，成为startNode的sibling。还要注意一叉树的处理。
				 * 
				 *                                  |----2
				 *        |---------1             --|     
				 * --A1T--|               ----->    |--A1T--|-------1  
				 *        |---T1A---2
				 * 
				 * 
				 * 另外下面的处理判定条件中还添加了startNode.getMutations().contains(interestedMut)的判定。
				 * 是因为：
				 *           如果startNode上原始带有T1A，提取的interestedMut是A1T，
				 *           那么在前面的第一步处理中状态重推突变时，就已经将T1A,A1T合并，startNode上将不再带有A1T。
				 *           这种个情况就不需要做回复前移的操作了，前移会导致状态异常。也就是下图示例中带*的突变不用做前移处理。
				 *           
				 *                  
				 * 
				 *         |----                                          |--T1A*--
				 * --T1A---|     |---A1T--                   --(T1A,A1T)--|     |-----
				 *         |-----|    |---A1T--                           |-----|    |----
				 *               |----|    |---A1T---      →                    |----|    |------
				 *                    |----|    |--A1T--                             |----|   |------
				 *                         |----|                                         |---|
				 *                              |-------                                      |------
				 * 
				 * 
				 * 判定条件中还增加了nodeAddBackMut.getMutations().contains(optimzedBean.getBackMut())条件。
				 * 和前一个条件类似，向前移动的前提是生成回复突变的节点上的回复突变也还存在，没有和当前节点的其他突变合并。比如AAA1-和A2T2
				 * 
				 * </pre>
				 */
				Node4BasicNCov19 parent4NodeAddBackMut = EvolNodeUtil.getParent(nodeAddBackMut).get();
				if (parent4NodeAddBackMut.equals(startNode) && startNode.getMutations().contains(interestedMut)
						&& nodeAddBackMut.getMutations().contains(optimzedBean.getBackMut())) {

					/*
					 * 这里把waysToReduceTotalMutationCount2021里的handleBackMut()方法拷贝过来了。
					 * 采用了拷贝没有调用是因为waysToReduceTotalMutationCount2021里有进行assignNodeWithStatesAndMuts
					 * ，而这里不需要。 且不在每个节点突变发生变化时都重新设置List<State>,单单在handleBackMut()里设置就会出现状态异常。
					 */
					handleBackMut(nodeAddBackMut, parent4NodeAddBackMut, optimzedBean.getBackMut(),
							optimzedBean.getMut());
				}

			}

			// 4. 在needChangeState列表的节点上修改位点对应的突变的状态
			for (Node4BasicNCov19 nodeNeedChangeState : optimzedBean.getNodeNeedChangeMutState()) {
				List<IMutation4Rec> muts = nodeNeedChangeState.getMutations();
				// 对于interestedMut如果是A1T的情况，如果当前枝带有A1C,那么不用多生成T1A,把A1C变成T1C就行，不会增加突变数目。
				for (IMutation4Rec m : muts) {
					if (!MutationOperator.isPointMutation(m)) {
						continue;
					}

					if (m.getPosition() == interestedMut.getPosition()
							&& m.getAncestralState().equals(interestedMut.getAncestralState())) {
						m.setAncestralState(interestedMut.getDerivedState());
					}

				}
			}

		}

		return isOptimized;
	}

	private void reconnectNodeWithBackMut(Node4BasicNCov19 nodeWithBackMut, Node4BasicNCov19 targetProgenitor,
			IMutation4Rec backMut, IMutation4Rec targetMut) {
		List<IMutation4Rec> mutsOfTargetProgenitor = targetProgenitor.getMutations();

		Node4BasicNCov19 parentOfTargetProgenitor = (Node4BasicNCov19) targetProgenitor.getParent();

		if (mutsOfTargetProgenitor.size() == 1) {
			List<IMutation4Rec> mutationsOfNodeWithBackMut = nodeWithBackMut.getMutations();
			mutationsOfNodeWithBackMut.remove(backMut);
			parentOfTargetProgenitor.addChild(nodeWithBackMut);
		} else {
			Node4AppendTree midNode = new Node4AppendTree();
			midNode.setMutations(new LinkedList<>());

			List<IMutation4Rec> mutsOfMidNode = midNode.getMutations();

			mutsOfMidNode.addAll(mutsOfTargetProgenitor);
			mutsOfMidNode.remove(targetMut);

			mutsOfTargetProgenitor.clear();
			mutsOfTargetProgenitor.add(targetMut);

			List<IMutation4Rec> listOfMutations01 = nodeWithBackMut.getMutations();
			listOfMutations01.remove(backMut);

			parentOfTargetProgenitor.removeChild(targetProgenitor);
			parentOfTargetProgenitor.addChild(midNode);

			midNode.addChild(targetProgenitor);
			// 需要将nodeWithBackMut之前的parent移除
			nodeWithBackMut.removeAllParent();
			midNode.addChild(nodeWithBackMut);

			// 时间不要忘记设置。
			LocalDate assignDate = QuickUtil.assignDate4onlyOneInternalNodeQuickButRough(midNode);
			midNode.setLocalDate(assignDate);

		}

	}

	protected void handleBackMut(Node4BasicNCov19 nodeWithBackMut, Node4BasicNCov19 target, IMutation4Rec backMut,
			IMutation4Rec targetMut) {

		StringJoiner stringJoiner = new StringJoiner("\t");
		// targetProgenitor 的所有突变，targetMut，CGBID ||
		// nodeWithBackMutation的所有突变，backMut,CGBID
		stringJoiner.add("targetProgenitor:").add(target.getCGBID()).add(target.getMutations().toString())
				.add(targetMut.toString()).add("||").add("nodeWithBackMutation:").add(nodeWithBackMut.getCGBID())
				.add(nodeWithBackMut.getMutations().toString()).add(backMut.toString());

		log.info(stringJoiner.toString());

		double lengthFromNode2root = EvolNodeUtil.isExtensionRelationship(target, nodeWithBackMut);
		log.log(Level.INFO, "The length between target node and node with back mutation is {0}.", lengthFromNode2root);

		Node4BasicNCov19 parentOfNodeWithBackMut = (Node4BasicNCov19) nodeWithBackMut.getParent();
		if (parentOfNodeWithBackMut == target && parentOfNodeWithBackMut.getChildCount() == 2) {
			// The simplest case
			// 为什么这要单独分开来呢？ 因为这种情况下，不能和下面的合并在一起。如果合并，deleteNode会出现问题。
			List<IMutation4Rec> listOfMutations4NodeWithBackMut = nodeWithBackMut.getMutations();
			listOfMutations4NodeWithBackMut.remove(backMut);

			List<IMutation4Rec> listOfMutations4Parent = parentOfNodeWithBackMut.getMutations();
			listOfMutations4Parent.remove(targetMut);

			Node4BasicNCov19 sisterNode = (Node4BasicNCov19) parentOfNodeWithBackMut.getChildAt(0);
			if (sisterNode == nodeWithBackMut) {
				sisterNode = (Node4BasicNCov19) parentOfNodeWithBackMut.getChildAt(1);
			}

			List<IMutation4Rec> listOfMutations4Sister = sisterNode.getMutations();

			/**
			 * 这里需要考虑一种特殊情况，如果两个child都带有一个突变那么都要去掉。
			 * 
			 * <pre>
			 * 
			 *     |-----A5T
			 * ----|T5A
			 *     |---------A5T
			 * </pre>
			 */

			List<IMutation4Rec> allMutationsFromRoot = NodeMutationOperator
					.getAllMutationsFromRoot(parentOfNodeWithBackMut);
			List<IMutation> imutation4Rect2Imutation = MutationOperator.imutation4Rect2Imutation(allMutationsFromRoot);
			WholeGenomeRecover0304 wholeGenomeRecover2 = wholeGenomeRecover0304;
			List<StateAfterMutation> fromStates = null;
			List<IMutation4Rec> mts = null;
			try {
				fromStates = wholeGenomeRecover2.processAllMutation(imutation4Rect2Imutation);
				List<StateAfterMutation> toStates = MutationOperator.deepCloneListOfStateAfterMutation(fromStates);
				wholeGenomeRecover2.processOneMutation(targetMut, toStates);
				for (IMutation4Rec mm : listOfMutations4Sister) {
					wholeGenomeRecover2.processOneMutation(mm, toStates);
				}

				mts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(fromStates, toStates,
						wholeGenomeRecover2.getRefGenomeSequence());
			} catch (ParseException e) {
				e.printStackTrace();
			}

			listOfMutations4Sister.clear();
			listOfMutations4Sister.addAll(mts);

		} else {
			CGBNodeUtil.deleteOneNode(nodeWithBackMut);
			reconnectNodeWithBackMut(nodeWithBackMut, target, backMut, targetMut);
		}

	}

	/**
	 * 
	 * parentDepth建议设置2，增大会明显增加时间 searchCriteria建议设置4，增大会明显增加时间
	 * childDepth可以设置5-10，运行时长从1-4m.
	 * 
	 * @title processScatteredRecurrentMut
	 * @createdDate 2023-12-12 17:22
	 * @lastModifiedDate 2023-12-12 17:22
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param parentDepth
	 * @param childDepth
	 * @param searchCriteria
	 * @return void
	 */
	private void processScatteredRecurrentMut(Node4BasicNCov19 node, int parentDepth, int childDepth,
			int sameMutSearchLevel) {

		List<IMutation4Rec> mutList4CurrentNode = node.getMutations();
		Iterator<IMutation4Rec> mutIterator = mutList4CurrentNode.iterator();

		while (mutIterator.hasNext()) {
			IMutation4Rec interestedMut = mutIterator.next();

			Node4BasicNCov19 ancestor = EvolNodeUtil.getParent(node).get();
			Tuple<Boolean> contain = new Tuple<Boolean>(false);
			// 从ancestor到包括node所在层的范围内是否有相同突变
			iterateTreeWithDepthWithStop(ancestor, sameMutSearchLevel, n -> {
				if (!n.equals(node) && n.getMutations().contains(interestedMut)) {
					contain.setElement(true);
					return true;
				}
				return false;
			});

			if (contain.getElement()) {

				// 用迭代器，是因为后面要进行remove操作
				manipulatingScatteredRecurrentMuts(node, interestedMut, parentDepth, childDepth, mutIterator);

			}
		}

	}

	public <T extends EvolNode> void iterateTreeWithDepthWithStop(T rootNode, int iterateDepth, Predicate<T> func) {
		boolean test = func.test(rootNode);
		if (iterateDepth <= 0 || test) {
			// 深度达到了，不用再遍历了。
			return;
		}
		// 继续遍历子节点
		int depth = iterateDepth - 1;
		int childCount = rootNode.getChildCount();
		if (childCount != 0) {
			for (int i = 0; i < childCount; i++) {
				iterateTreeWithDepthWithStop((T) rootNode.getChildAt(i), depth, func);
			}
		}
	}

	/**
	 * 
	 * 分析入口方法。
	 * 
	 * @title analysis
	 * @createdDate 2023-11-24 16:14
	 * @lastModifiedDate 2023-11-24 16:14
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param root
	 * @return void
	 */
	public void analysis(Node4BasicNCov19 root) {
		long startTime = System.currentTimeMillis(); // 获取开始时间
		mrca = OutgroupOperator.getSARSCov2MRCA(root);

		// 合并散落的回复突变
		EvolNodeUtil.recursiveIterateTreeIFWithUpdatedChild(mrca, currentNode -> {
			processScatteredBackMut(currentNode);
		});

		// 合并散落的recurrent突变
		int parentDepth = 2;
		int childDepth = 10;
		int sameMutSearchLevel = 4;
		EvolNodeUtil.recursiveIterateTreeLFWithUpdatedChild(mrca, currentNode -> {
			processScatteredRecurrentMut(currentNode, parentDepth, childDepth, sameMutSearchLevel);
		});

		long endTime = System.currentTimeMillis(); // 获取结束时间

		log.log(Level.INFO, "RoutinePolish_MergeScatteredBackMut运行一轮时间： " + (endTime - startTime) + "ms");
	}

	public static void main(String[] args) {

//		String mainDataFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\sampleDebug\\mainDataFile.sampled.v2.0.txt";
//		String accFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\sampleDebug\\accessionNumbers.sampled.v2.0.txt";
//		String outPutFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\sampleDebug\\";

//		String mainDataFilePath = "G:\\yjn\\cgb相关\\cgb树优化\\全树突变计算增加mask\\accessionNumbers.ucsc\\mainDataFile.ucsc.txt";
//		String accFilePath = "G:\\yjn\\cgb相关\\cgb树优化\\全树突变计算增加mask\\accessionNumbers.ucsc\\accessionNumbers.ucsc.txt";
//		String outPutFilePath = "G:\\yjn\\cgb相关\\cgb树优化\\全树突变计算增加mask\\accessionNumbers.ucsc\\";

//		String mainDataFilePath ="E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\balanceBetweenBackAndRecurrent\\mergeRecurrentMut\\test10\\2,10\\关于报错的debug\\mainDataFile.sampled.v2.0.txt";
//		String accFilePath ="E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\balanceBetweenBackAndRecurrent\\mergeRecurrentMut\\test10\\2,10\\关于报错的debug\\accessionNumbers.sampled.v2.0.txt";
//		String outPutFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\balanceBetweenBackAndRecurrent\\mergeRecurrentMut\\test10\\2,10\\关于报错的debug\\";

		String mainDataFilePath = args[0];
		String accFilePath = args[1];
		String outPutFilePath = args[2];

		try {
			PrintStream ps = new PrintStream(new FileOutputStream(outPutFilePath + "spark.txt"));
			System.setOut(ps);
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}

		File mainDataFile = new File(mainDataFilePath);
		File accFile = new File(accFilePath);
		NCov19Data data;
		RoutinePolish_MergeScatteredMut polish_MergeSparkleBackMut = new RoutinePolish_MergeScatteredMut();
		try {
			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();
			polish_MergeSparkleBackMut.analysis(root);

			File afterPolishMainFile = new File(outPutFilePath + "mainDataFile_afterPolish.txt");
			File afterPolishAccFile = new File(outPutFilePath + "accessionNumbers_afterPolish.txt");
			IOEncapsulator.exportRootNode2standardV2(data, afterPolishMainFile, afterPolishAccFile);

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	public void polish(Node4BasicNCov19 root) {

		log.info("================================\nStart to run class RoutinePolish_MergeSparkleBackMut...");
		int round = 1;
		do {
			shouldRunAgain = false;
			log.log(Level.INFO, "This is round {0}", round);
			analysis(root);
			round++;
		} while (shouldRunAgain);
		log.log(Level.INFO, "Total cases are: {0} \n================================", totalCase.getValue());
		IOEncapsulator.initializeCGBIDs(root);
		Node4AppendTree temp = (Node4AppendTree) root;
		EvolNodeUtil.initializeSize(temp);
		temp.setCumulatedMutations(new LinkedList<>());
		try {
			CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(temp, false, log);
			log.log(Level.INFO, "After RoutinePolish_MergeSparkleBackMut, we need assign states again.");
		} catch (ParseException e) {

			e.printStackTrace();
		}

	}

	/**
	 * 存储每个突变是否可以下移优化的bean类
	 * 
	 * @author yjn
	 *
	 */
	class SearchBean {
		Node4BasicNCov19 startNode;
		IMutation4Rec interestedMut;
		IMutation4Rec backMut;
		String backMutString;
		// 初始化计数器
		int removedMutCount = 0;
		int generatedMutCount = 0;
		List<Node4BasicNCov19> nodeWithMutationNeededMerge = new ArrayList<>();
		List<List<Node4BasicNCov19>> nodeWithMutationNeededGenerate = new ArrayList<>();
		/*
		 * 假设interestedMut为A1T，这个列表用于存储那些需要放置一个T1A，而当前带有A1C的节点
		 */
		List<Node4BasicNCov19> nodeNeedChangeMutState = new ArrayList<Node4BasicNCov19>();

		public SearchBean(Node4BasicNCov19 startNode, IMutation4Rec mut) {
			this.startNode = startNode;
			this.interestedMut = mut;
			backMutString = mut.getDerivedState() + mut.getPosition() + mut.getAncestralState();
		}

		public Node4BasicNCov19 getStartNode() {
			return startNode;
		}

		public void setStartNode(Node4BasicNCov19 startNode) {
			this.startNode = startNode;
		}

		public IMutation4Rec getMut() {
			return interestedMut;
		}

		public String getBackMutString() {
			return backMutString;
		}

		public IMutation4Rec getBackMut() {
			if (backMut == null) {
				backMut = new Mutation0302(getMut().getPosition(), getMut().getDerivedState(),
						getMut().getAncestralState());
			}

			return backMut;
		}

		public int getRemovedMutCount() {
			return removedMutCount;
		}

		public void setRemovedMutCount(int removedMutCount) {
			this.removedMutCount = removedMutCount;
		}

		public int getGeneratedMutCount() {
			return generatedMutCount;
		}

		public void setGeneratedMutCount(int generatedMutCount) {
			this.generatedMutCount = generatedMutCount;
		}

		public List<Node4BasicNCov19> getNodeWithMutationNeededMerge() {
			return nodeWithMutationNeededMerge;
		}

		public void setNodeWithMutationNeededMerge(List<Node4BasicNCov19> nodeWithMutationNeededMerge) {
			this.nodeWithMutationNeededMerge = nodeWithMutationNeededMerge;
		}

		public List<List<Node4BasicNCov19>> getNodeWithMutationNeededGenerate() {
			return nodeWithMutationNeededGenerate;
		}

		public void setNodeWithMutationNeededGenerate(List<List<Node4BasicNCov19>> nodeWithMutationNeededGenerate) {
			this.nodeWithMutationNeededGenerate = nodeWithMutationNeededGenerate;
		}

		public List<Node4BasicNCov19> getNodeNeedChangeMutState() {
			return nodeNeedChangeMutState;
		}

		public void setNodeNeedChangeMutState(List<Node4BasicNCov19> nodeNeedChangeMutState) {
			this.nodeNeedChangeMutState = nodeNeedChangeMutState;
		}

	}
}
