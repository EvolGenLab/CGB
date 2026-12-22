package egps.module.ncov.analysis.polish;

import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;

import egps.common.util.EGPSStringUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.dataoptimize.datavalidate.TreeValidator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeAppenderHelper;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;

/**
 * 当出现，如下情况时直接merge:
 * 
 * <pre>
 * 
 *                                               |---M2
 *        |-------M1, M2                 |-----M1|
 *    ----|                              |       |---0
 *        |-------M1          ===>       |
 *        |                              |
 *        |-------M3                     |--------M3
 * </pre>
 * 如果祖先节点没有突变，就不局限在当前节点的sibling
 * <pre>
 * 
 *                                                          |---M2
 *       |-------M1, M2                           |-------M1|
 *       |                                        |         |---0
 *  ---- |     |-------M1                     ----|
 *       | ----|                                  |    |-------M3
 *             |-------M3          ===>           |----|
 *             |                                       |-------M4
 *             |-------M4                     
 * </pre>
 * 
 * @title MergeSamePositionMutations
 * @createdDate 2024-10-11
 * @lastModifiedDate 2024-10-11
 * @author zjw,yjn,ydl
 * @since 1.7
 * 
 */
public class RoutinePolish_ProcessLateralBranchMergeableMuts implements ITreePolishment {

	private boolean shouldContinue = false;
	private MutableInt totalCase = new MutableInt();
	private static Logger log = Logger.getLogger(RoutinePolish_ProcessLateralBranchMergeableMuts.class.getName());
	WholeGenomeRecover0304 wholeGenomeRecover;
	private StatesDissector statesDissector = new StatesDissector();

	public WholeGenomeRecover0304 getWholeGenomeRecover() {
		if (wholeGenomeRecover == null) {
			wholeGenomeRecover = new WholeGenomeRecover0304();
		}
		return wholeGenomeRecover;
	}

	@Override
	public void polish(Node4BasicNCov19 root) throws ParseException {

		int roundIndex = 1;
		log.info(
				"=====================================================\nStart to run ...RoutinePolish_ProcessLateralBranchMergeableMuts...");

		do {
			shouldContinue = false;
			log.log(Level.INFO, "This is round {0}", roundIndex);
			processLateralBranchMergeableMuts((Node4AppendTree) root);
			roundIndex++;
		} while (shouldContinue);

		try {
			TreeValidator.validate(root);
		} catch (Exception e) {
			log.severe("Sorry, there is an excetion, the tree not correct. ");
			throw e;
		}

		log.log(Level.INFO, "Total cases are: {0} \n================================", totalCase.getValue());
	}

	protected void processLateralBranchMergeableMuts(Node4AppendTree root) {
		EvolNodeUtil.recursiveIterateTreeLFWithUpdatedChild(root, node -> {
			Optional<Node4AppendTree> optional = EvolNodeUtil.getParent(node);
			if (optional.isPresent()) {
				List<IMutation4Rec> listOfMutations = node.getMutations();
				int numOfMuts = listOfMutations.size();
				for (int i = numOfMuts - 1; i >= 0; i--) {
					IMutation4Rec mut = listOfMutations.get(i);

					// 1.寻找侧分枝上是否有完全相同的突变
					Boolean isFoundSameMut = searchSameMutation(node, node, mut);
					if (isFoundSameMut) {
						shouldContinue = true;
						totalCase.increment();
						break;
					}

					// 2.寻找侧分枝上是否有位置相同且可以合并的indel
					if (MutationOperator.isDeletion(mut) || MutationOperator.isStrictInsertion(mut)) {
						Boolean isFoundSamePosIndel = searchSamePositionIndel(node, node, mut);
						if (isFoundSamePosIndel) {
							shouldContinue = true;
							totalCase.increment();
							break;
						}
					}

					// 3.寻找侧分枝上是否有位置不同，但是突变位置有重合且可以合并的indel
					if (MutationOperator.isDeletion(mut)) {
						int startIndex = mut.getPosition();
						int endIndex = startIndex + mut.getAncestralState().length() - 1;
						Boolean isFoundSamePosIndel = searchDifferentPositionIndel(node, node, mut, startIndex,
								endIndex);
						if (isFoundSamePosIndel) {
							shouldContinue = true;
							totalCase.increment();
							break;
						}
					} else if (MutationOperator.isInsertion(mut)) {
						int startIndex = mut.getPosition();
						int endIndex = startIndex + mut.getDerivedState().length() - 1
								- mut.getLastPositionInsertLength();
						Boolean isFoundSamePosIndel = searchDifferentPositionIndel(node, node, mut, startIndex,
								endIndex);
						if (isFoundSamePosIndel) {
							shouldContinue = true;
							totalCase.increment();
							break;
						}
					}
				}
			}
		});
	}

	private Boolean searchSameMutation(Node4AppendTree searchNode, Node4AppendTree node, IMutation4Rec mut) {

		Boolean isFoundSameMuts = false;
		Optional<Node4AppendTree> optional = EvolNodeUtil.getParent(node);
		if (optional.isPresent()) {
			Node4AppendTree parent = optional.get();
			List<Node4AppendTree> siblings = EvolNodeUtil.getSibling(node);
			for (int i = siblings.size() - 1; i >= 0; i--) {

				Node4AppendTree neighbor = siblings.get(i);
				List<IMutation4Rec> listOfNeighborMutations = neighbor.getMutations();

				int numOfNeighborMuts = listOfNeighborMutations.size();

				for (int j = 0; j < numOfNeighborMuts; j++) {
					IMutation4Rec candidateMut = listOfNeighborMutations.get(j);

					boolean strictEquals = MutationOperator.strictEquals(candidateMut, mut);
					if (strictEquals) {
						StringBuilder sBuilder = new StringBuilder();
						sBuilder.append("Source node:");
						sBuilder.append(neighbor.getCGBID()).append("\t");
						sBuilder.append("Target mutation:");
						sBuilder.append(mut.getFullInformation()).append("\t");
						log.log(Level.INFO, sBuilder.toString());
						mergeSameMutations(searchNode, neighbor);
						isFoundSameMuts = true;
						break;
					}
				}

				if (isFoundSameMuts) {
					break;
				}
			}

			List<IMutation4Rec> listOfParentMutations = parent.getMutations();
			int numOfParentMuts = listOfParentMutations.size();
			if (!isFoundSameMuts && numOfParentMuts == 0) {
				isFoundSameMuts = searchSameMutation(searchNode, parent, mut);
			}
		}

		return isFoundSameMuts;
	}

	private void mergeSameMutations(Node4AppendTree targetNode, Node4AppendTree sourceNode) {
		Node4AppendTree parentOfTargetNode = EvolNodeUtil.getParent(targetNode).get();
		Node4AppendTree parentOfSourceNode = EvolNodeUtil.getParent(sourceNode).get();
		Node4AppendTree earlyNode = null, lateNode = null, parentOfEarlyNode = null, parentOfLateNode = null;

		if (parentOfTargetNode.getLocalDate() != null && parentOfSourceNode.getLocalDate() != null) {
			if (parentOfTargetNode.getLocalDate().isBefore(parentOfTargetNode.getLocalDate())) {
				earlyNode = targetNode;
				lateNode = sourceNode;
				parentOfEarlyNode = parentOfTargetNode;
				parentOfLateNode = parentOfSourceNode;
			} else {
				earlyNode = sourceNode;
				lateNode = targetNode;
				parentOfEarlyNode = parentOfSourceNode;
				parentOfLateNode = parentOfTargetNode;
			}
		}

		List<IMutation4Rec> commonMutations = new ArrayList<>(earlyNode.getMutations());
		commonMutations.retainAll(lateNode.getMutations());
		earlyNode.getMutations().removeAll(commonMutations);
		lateNode.getMutations().removeAll(commonMutations);

		if (parentOfLateNode.equals(parentOfEarlyNode) && parentOfEarlyNode.getChildCount() == 2) {

			List<IMutation4Rec> mutations = parentOfEarlyNode.getMutations();

			int size = mutations.size();
			mutations.addAll(commonMutations);
			if (size + commonMutations.size() != mutations.size()) {
				InputMismatchException inputMismatchException = new InputMismatchException(
						"Internal error, please contact developers.");
				log.log(Level.SEVERE, "This normally should not happen.", inputMismatchException);
				throw inputMismatchException;
			}
			TreeAppenderHelper.assignNodeWithNewMutations(parentOfEarlyNode);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(parentOfEarlyNode);

		} else {
			Node4AppendTree midNode = new Node4AppendTree();
			parentOfEarlyNode.addChild(midNode);
			CGBNodeUtil.deleteOneNode(lateNode);
			CGBNodeUtil.deleteOneNode(earlyNode);

			midNode.setMutations(commonMutations);
			midNode.addChild(earlyNode);
			midNode.addChild(lateNode);

			LocalDate assginDate = QuickUtil.assignDate4onlyOneInternalNodeQuickButRough(midNode);
			midNode.setLocalDate(assginDate);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);
		}
	}

	/**
	 * <pre>
	 * 搜索并合并sibling上差异度为1的inel。
	 * 比如一对sibling,分别带有突变  -28252TA	和-28252TT，
	 * 可以添加为先发生-28252TA，然后再发生A28253T。
	 * </pre>
	 */
	private Boolean searchSamePositionIndel(Node4AppendTree searchNode, Node4AppendTree node, IMutation4Rec mut) {
		Boolean isFoundSamePosIndel = false;
		Optional<Node4AppendTree> optional = EvolNodeUtil.getParent(node);
		if (optional.isPresent()) {
			Node4AppendTree parent = optional.get();
			List<Node4AppendTree> siblings = EvolNodeUtil.getSibling(node);
			Loop: for (int i = siblings.size() - 1; i >= 0; i--) {

				Node4AppendTree neighbor = siblings.get(i);
				List<IMutation4Rec> listOfNeighborMutations = neighbor.getMutations();

				int numOfNeighborMuts = listOfNeighborMutations.size();

				for (int j = 0; j < numOfNeighborMuts; j++) {
					IMutation4Rec candidateMut = listOfNeighborMutations.get(j);

					// sibiling带有相同位置的indel
					if (mut.getPosition() != candidateMut.getPosition()) {
						continue;
					}

					// 是两个deletion，且长度一样
					if (MutationOperator.isDeletion(mut) && MutationOperator.isDeletion(candidateMut)
							&& mut.getAncestralState().length() == candidateMut.getAncestralState().length()) {

						int difference = EGPSStringUtil.countDifferences(mut.getAncestralState(),
								candidateMut.getAncestralState());
						if (difference == 1) {
							isFoundSamePosIndel = true;

							StringBuilder sBuilder = new StringBuilder();
							sBuilder.append("Target node:");
							sBuilder.append(searchNode.getCGBID()).append("\t");
							sBuilder.append("Source node:");
							sBuilder.append(neighbor.getCGBID()).append("\t");
							sBuilder.append("Target mutation:");
							sBuilder.append(mut.getFullInformation()).append("\t");
							sBuilder.append("Source mutation:");
							sBuilder.append(candidateMut.getFullInformation());
							log.log(Level.INFO, sBuilder.toString());
							dealWithSamePositionIndel(searchNode, neighbor, mut, candidateMut);
							// 一轮只处理一组sibling
							break Loop;
						}
					}

					// 是两个insertion,且长度一样
					if (MutationOperator.isStrictInsertion(mut) && MutationOperator.isStrictInsertion(candidateMut)
							&& mut.getDerivedState().length() == candidateMut.getDerivedState().length()) {
						int difference = EGPSStringUtil.countDifferences(mut.getDerivedState(),
								candidateMut.getDerivedState());
						if (difference == 1) {
							isFoundSamePosIndel = true;

							StringBuilder sBuilder = new StringBuilder();
							sBuilder.append("Target node:");
							sBuilder.append(searchNode.getCGBID()).append("\t");
							sBuilder.append("Source node:");
							sBuilder.append(neighbor.getCGBID()).append("\t");
							sBuilder.append("Target mutation:");
							sBuilder.append(mut.getFullInformation()).append("\t");
							sBuilder.append("Source mutation:");
							sBuilder.append(candidateMut.getFullInformation());
							log.log(Level.INFO, sBuilder.toString());
							dealWithSamePositionIndel(searchNode, neighbor, mut, candidateMut);
							// 一轮只处理一组sibling
							break Loop;
						}
					}
				}
			}

			List<IMutation4Rec> listOfParentMutations = parent.getMutations();
			int numOfParentMuts = listOfParentMutations.size();
			if (!isFoundSamePosIndel && numOfParentMuts == 0) {
				isFoundSamePosIndel = searchSamePositionIndel(searchNode, parent, mut);
			}
		}

		return isFoundSamePosIndel;
	}

	/**
	 * 实际操作和修改sibling上差异度为1的indel的方法
	 * 
	 * @param targetChild
	 * @param sourceChild
	 * @param node
	 * @param targetMut
	 * @param sourceMut
	 */
	private void dealWithSamePositionIndel(Node4AppendTree targetNode, Node4AppendTree sourceNode,
			IMutation4Rec targetMut, IMutation4Rec sourceMut) {
		Node4AppendTree parentOfTargetNode = EvolNodeUtil.getParent(targetNode).get();
		Node4AppendTree parentOfSourceNode = EvolNodeUtil.getParent(sourceNode).get();
		Node4AppendTree earlyNode = null, lateNode = null, parentOfEarlyNode = null, parentOfLateNode = null;
		IMutation4Rec earlyMut = null, lateMut = null;

		if (parentOfTargetNode.getLocalDate() != null && parentOfSourceNode.getLocalDate() != null) {
			if (parentOfTargetNode.getLocalDate().isBefore(parentOfTargetNode.getLocalDate())) {
				earlyNode = targetNode;
				lateNode = sourceNode;
				parentOfEarlyNode = parentOfTargetNode;
				parentOfLateNode = parentOfSourceNode;
				earlyMut = targetMut;
				lateMut = sourceMut;
			} else {
				earlyNode = sourceNode;
				lateNode = targetNode;
				parentOfEarlyNode = parentOfSourceNode;
				parentOfLateNode = parentOfTargetNode;
				earlyMut = sourceMut;
				lateMut = targetMut;
			}
		}

		if (parentOfLateNode.equals(parentOfEarlyNode) && parentOfEarlyNode.getChildCount() == 2) {
			parentOfEarlyNode.getMutations().add(earlyMut);
			TreeAppenderHelper.assignNodeWithNewMutations(parentOfEarlyNode);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(parentOfEarlyNode);
		} else {
			Node4AppendTree midNode = new Node4AppendTree();
			parentOfEarlyNode.addChild(midNode);
			CGBNodeUtil.deleteOneNode(earlyNode);
			CGBNodeUtil.deleteOneNode(lateNode);
			midNode.addChild(earlyNode);
			midNode.addChild(lateNode);
			midNode.getMutations().add(earlyMut);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);
			LocalDate date = QuickUtil.assignDate4onlyOneInternalNodeQuickButRough(midNode);
			midNode.setLocalDate(date);
		}

		earlyNode.getMutations().remove(earlyMut);
		lateNode.getMutations().remove(lateMut);

		Node4AppendTree parent = EvolNodeUtil.getParent(lateNode).get();
		List<IMutation4Rec> muts4Source = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
				parent.getListOfStateAfterMutations(), lateNode.getListOfStateAfterMutations(),
				getWholeGenomeRecover().getRefGenomeSequence());
		lateNode.setMutations(muts4Source);
		TreeAppenderHelper.assignNodeWithStatesAndMuts(earlyNode);
		TreeAppenderHelper.assignNodeWithStatesAndMuts(lateNode);
	}

	private Boolean searchDifferentPositionIndel(Node4AppendTree searchNode, Node4AppendTree node, IMutation4Rec mut,
			int startIndex, int endIndex) {
		Boolean isFoundDifferentPosIndel = false;
		Optional<Node4AppendTree> optional = EvolNodeUtil.getParent(node);
		if (optional.isPresent()) {
			Node4AppendTree parent = optional.get();
			List<Node4AppendTree> siblings = EvolNodeUtil.getSibling(node);
			for (int i = siblings.size() - 1; i >= 0; i--) {
				Node4AppendTree neighbor = siblings.get(i);
				List<IMutation4Rec> listOfNeighborMutations = neighbor.getMutations();
				int count = 0;
				for (IMutation4Rec m : listOfNeighborMutations) {
					Pair<Integer, Integer> posRange = MutationOperator.getMutationPositionRangeRoughly(m);
					if (posRange.getLeft() >= startIndex && posRange.getRight() <= endIndex) {
						count++;
					}
				}
				if (count <= 1) {
					continue;
				}

				WholeGenomeRecover0304 wholeGenomeRecover = getWholeGenomeRecover();
				List<StateAfterMutation> parentStates = parent.getListOfStateAfterMutations();
				List<StateAfterMutation> fromStates = MutationOperator.deepCloneListOfStateAfterMutation(parentStates);
				List<IMutation4Rec> mts = null;
				try {
					wholeGenomeRecover.processOneMutation(mut, fromStates);
				} catch (ParseException e) {
					e.printStackTrace();
				}

				List<StateAfterMutation> toStates = neighbor.getListOfStateAfterMutations();
				mts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(fromStates, toStates,
						wholeGenomeRecover.getRefGenomeSequence());
				int oldIndelCount = MutationOperator.getNumOfINDEL(listOfNeighborMutations);
				int newIndelCount = MutationOperator.getNumOfINDEL(mts);
				if (newIndelCount < oldIndelCount && mts.size() < listOfNeighborMutations.size()) {
					isFoundDifferentPosIndel = true;
					StringBuilder sBuilder = new StringBuilder();
					sBuilder.append("Target node:");
					sBuilder.append(searchNode.getCGBID()).append("\t");
					sBuilder.append("Source node:");
					sBuilder.append(neighbor.getCGBID()).append("\t");
					sBuilder.append("Target mutation:");
					sBuilder.append(mut.getFullInformation()).append("\t");
					sBuilder.append("Source old mutations:");
					sBuilder.append(listOfNeighborMutations).append("\t");
					sBuilder.append("Source new mutations:");
					sBuilder.append(mts).append("\t");
					log.log(Level.INFO, sBuilder.toString());
					dealWithDifferentPositionIndel(searchNode, neighbor, mut, mts);
					break;
				}

			}

			List<IMutation4Rec> listOfParentMutations = parent.getMutations();
			int numOfParentMuts = listOfParentMutations.size();
			if (!isFoundDifferentPosIndel && numOfParentMuts == 0) {
				isFoundDifferentPosIndel = searchDifferentPositionIndel(searchNode, parent, mut, startIndex, endIndex);
			}
		}

		return isFoundDifferentPosIndel;
	}

	private void dealWithDifferentPositionIndel(Node4AppendTree targetNode, Node4AppendTree sourceNode,
			IMutation4Rec targetMut, List<IMutation4Rec> sourceNodeNewMuts) {
		Node4AppendTree parentOfTargetNode = EvolNodeUtil.getParent(targetNode).get();
		Node4AppendTree parentOfSourceNode = EvolNodeUtil.getParent(sourceNode).get();

		targetNode.getMutations().remove(targetMut);
		sourceNode.getMutations().clear();
		sourceNode.setMutations(sourceNodeNewMuts);

		if (parentOfTargetNode.equals(parentOfSourceNode) && parentOfTargetNode.getChildCount() == 2) {
			parentOfTargetNode.getMutations().add(targetMut);
			TreeAppenderHelper.assignNodeWithNewMutations(parentOfTargetNode);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(parentOfTargetNode);
		} else {
			Node4AppendTree parentOfEarlyNode = null;
			if (parentOfTargetNode.getLocalDate() != null && parentOfSourceNode.getLocalDate() != null) {
				if (parentOfTargetNode.getLocalDate().isBefore(parentOfTargetNode.getLocalDate())) {
					parentOfEarlyNode = parentOfTargetNode;
				} else {
					parentOfEarlyNode = parentOfSourceNode;
				}
			}
			Node4AppendTree midNode = new Node4AppendTree();
			parentOfEarlyNode.addChild(midNode);
			CGBNodeUtil.deleteOneNode(targetNode);
			CGBNodeUtil.deleteOneNode(sourceNode);
			midNode.addChild(targetNode);
			midNode.addChild(sourceNode);
			midNode.getMutations().add(targetMut);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);
			LocalDate date = QuickUtil.assignDate4onlyOneInternalNodeQuickButRough(midNode);
			midNode.setLocalDate(date);
		}
		TreeAppenderHelper.assignNodeWithStatesAndMuts(sourceNode);
	}

}
