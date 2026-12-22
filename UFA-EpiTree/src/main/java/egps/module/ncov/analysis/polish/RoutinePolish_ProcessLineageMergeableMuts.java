package egps.module.ncov.analysis.polish;

import static java.util.logging.Level.FINEST;

import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableInt;

import egps.common.model.datatransfer.ThreeTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.Mutation0302;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.dataoptimize.datavalidate.TreeValidator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeAppenderHelper;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;

public class RoutinePolish_ProcessLineageMergeableMuts implements ITreePolishment {

	private boolean shouldContinue = false;
	private MutableInt totalCase = new MutableInt();
	private StatesDissector statesDissector = new StatesDissector();
	private static Logger log = Logger
			.getLogger(RoutinePolish_EngraftSameStateNodes.class.getName());
	private WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();

	@Override
	public void polish(Node4BasicNCov19 root) {

		int roundIndex = 1;
		log.info(
				"=====================================================\nStart to run ...RoutinePolish_ProcessLineageMergeableMuts...");
		do {
			shouldContinue = false;
			log.log(Level.INFO, "This is round {0}", roundIndex);
			processLineageMergeableMuts((Node4AppendTree) root);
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

	private void processLineageMergeableMuts(Node4AppendTree root) {
		EvolNodeUtil.recursiveIterateTreeLFWithUpdatedChild(root, secondNode -> {

			// 如果secondNode上当轮有突变被合并，会重头再次遍历secondNodeNewMuts，进行检查
			Boolean processed = false;
			do {
				processed = false;
				List<IMutation4Rec> secondNodeMuts = secondNode.getMutations();
				int numOfMuts = secondNodeMuts.size();
				for (int i = 0; i < numOfMuts; i++) {
					IMutation4Rec secondMut = secondNodeMuts.get(i);

					Node4AppendTree firstNode = secondNode;
					IMutation4Rec firstMut = null;

					boolean isMergeable = false;
					List<IMutation4Rec> sisterNewMuts = null;
					List<IMutation4Rec> secondNodeNewMuts = null;

					while (firstNode != null) {
						firstNode = (Node4AppendTree) firstNode.getParent();
						if (firstNode != null && firstNode.getLocalDate() != null) {
							List<IMutation4Rec> firstNodeMuts = firstNode.getMutations();
							int size = firstNodeMuts.size();
							if (size > 0) {
								for (int j = 0; j < size; j++) {
									firstMut = firstNodeMuts.get(j);
									if (MutationOperator.isPointMutation(firstMut)) {
										// firstMut是严格的snp

										if (MutationOperator.isPointMutation(secondMut)) {
											// secondMut是严格的snp
											if (MutationOperator.isBackMutation(firstMut, secondMut)) {
												// 对应snp与snp情况1
												isMergeable = true;
											} else if (firstMut.getPosition() == secondMut.getPosition() && firstMut
													.getDerivedState().equals(secondMut.getAncestralState())) {
												// 对应snp与snp情况2
												isMergeable = true;
												List<IMutation4Rec> muts = new ArrayList<>(secondNode.getMutations());
												muts.remove(secondMut);
												Mutation0302 mut = new Mutation0302(secondMut.getPosition(),
														firstMut.getAncestralState(), secondMut.getDerivedState());
												muts.add(mut);
												secondNodeNewMuts = muts;
											}
										} else {
											// secondMut是deletion或者insertion
											ThreeTuple<Boolean, List<IMutation4Rec>, List<IMutation4Rec>> tuple = isMergeable(
													firstNode, secondNode, firstMut, secondMut);
											isMergeable = tuple.first;
											secondNodeNewMuts = tuple.second;
											sisterNewMuts = tuple.third;
										}
									} else {
										// firstMut是deletion或者insertion

										if (!MutationOperator.isPointMutation(secondMut)) {
											// secondMut是deletion或者insertion
											ThreeTuple<Boolean, List<IMutation4Rec>, List<IMutation4Rec>> tuple = isMergeable(
													firstNode, secondNode, firstMut, secondMut);
											isMergeable = tuple.first;
											secondNodeNewMuts = tuple.second;
											sisterNewMuts = tuple.third;
										}
									}
									if (isMergeable) {
										break;
									}
								}

								// 节点带有突变了，不再向根部继续回溯
								break;
							}
						}
					}

					if (isMergeable && firstMut != null) {
						processed = true;
						handleMergeableMut(firstNode, secondNode, firstMut, secondMut, sisterNewMuts,
								secondNodeNewMuts);
						totalCase.increment();
						shouldContinue = true;
						break;
					}
				}
			} while (processed);

		});
	}

	private ThreeTuple<Boolean, List<IMutation4Rec>, List<IMutation4Rec>> isMergeable(Node4AppendTree firstNode,
			Node4AppendTree secondNode, IMutation4Rec firstMut, IMutation4Rec secondMut) {
		Boolean isMergeable = false;
		List<IMutation4Rec> secondNodeNewMuts = null;
		List<IMutation4Rec> sisterNodeNewMuts = null;

		List<IMutation4Rec> firstNodeRemoveFirstMut = new ArrayList<>(firstNode.getMutations());
		firstNodeRemoveFirstMut.remove(firstMut);
		Node4AppendTree parentOfFirstNode = EvolNodeUtil.getParent(firstNode).get();

		try {
			List<StateAfterMutation> firstNodeRemoveFirstMutStates = wholeGenomeRecover
					.processMutationList(firstNodeRemoveFirstMut, parentOfFirstNode.getListOfStateAfterMutations());
			secondNodeNewMuts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
					firstNodeRemoveFirstMutStates, secondNode.getListOfStateAfterMutations(),
					wholeGenomeRecover.getRefGenomeSequence());

			int oldAllMutsSize;
			int newAllMutsSize;
			Node4AppendTree parentOfSecondNode = EvolNodeUtil.getParent(secondNode).get();
			if (parentOfSecondNode == firstNode && parentOfSecondNode.getChildCount() == 2) {
				Node4AppendTree sisterNode = EvolNodeUtil.getChildrenAt(parentOfSecondNode, 0);
				if (sisterNode == secondNode) {
					sisterNode = EvolNodeUtil.getChildrenAt(parentOfSecondNode, 1);
				}
				sisterNodeNewMuts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						firstNodeRemoveFirstMutStates, sisterNode.getListOfStateAfterMutations(),
						wholeGenomeRecover.getRefGenomeSequence());
				oldAllMutsSize = secondNode.getMutations().size() + sisterNode.getMutations().size() + 1;
				newAllMutsSize = secondNodeNewMuts.size() + sisterNodeNewMuts.size();

			} else {
				oldAllMutsSize = secondNode.getMutations().size();
				newAllMutsSize = secondNodeNewMuts.size();

			}

			int numOfSecondNodeOldIndel = MutationOperator.getNumOfINDEL(secondNode.getMutations());
			int numOfSecondNodeNewIndel = MutationOperator.getNumOfINDEL(secondNodeNewMuts);
			if (newAllMutsSize <= oldAllMutsSize && numOfSecondNodeNewIndel <= numOfSecondNodeOldIndel) {
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add("oldAllMutsSize:").add(Integer.toString(oldAllMutsSize)).add("newAllMutsSize:")
						.add(Integer.toString(newAllMutsSize));
				log.info(sJoiner.toString());
				isMergeable = true;
			}

		} catch (ParseException e) {
			e.printStackTrace();
		}

		ThreeTuple<Boolean, List<IMutation4Rec>, List<IMutation4Rec>> tuple = new ThreeTuple<>(isMergeable,
				secondNodeNewMuts, sisterNodeNewMuts);

		return tuple;
	}

	private void handleMergeableMut(Node4AppendTree firstNode, Node4AppendTree secondNode, IMutation4Rec firstMut,
			IMutation4Rec secondMut, List<IMutation4Rec> sisterNewMuts, List<IMutation4Rec> secondNodeNewMuts) {

		StringJoiner stringJoiner = new StringJoiner("\t");
		stringJoiner.add("firstNode:").add(firstNode.getCGBID()).add(firstNode.getMutations().toString())
				.add(firstMut.toString()).add("||").add("secondNode:").add(secondNode.getCGBID())
				.add(secondNode.getMutations().toString());
		log.info(stringJoiner.toString());
		
		if (log.isLoggable(FINEST)) {
			String firstNodeMutsFullString = MutationOperator.mutation4RecList2FullString(firstNode.getMutations());
			String secondNodeMutsFullString = MutationOperator.mutation4RecList2FullString(secondNode.getMutations());
			StringBuilder sBuilder = new StringBuilder();
			sBuilder.append("Mutations list before handling:").append("\n");
			sBuilder.append("firstNodeMuts:").append(firstNodeMutsFullString);
			sBuilder.append("\t");
			sBuilder.append("secondNodeMuts:").append(secondNodeMutsFullString);
			log.info(sBuilder.toString());
		}

		double lengthFromNode2root = EvolNodeUtil.isExtensionRelationship(firstNode, secondNode);
		log.log(Level.INFO, "The length between target node and node with back mutation is {0}.", lengthFromNode2root);

		Node4AppendTree parentOfSecondNode = EvolNodeUtil.getParent(secondNode).get();
		if (parentOfSecondNode == firstNode && parentOfSecondNode.getChildCount() == 2) {
			// The simplest case
			// 为什么这要单独分开来呢？ 因为这种情况下，不能和下面的合并在一起。如果合并，deleteNode会出现问题。

			List<IMutation4Rec> secondNodeMuts = secondNode.getMutations();
			secondNodeMuts.remove(secondMut);

			List<IMutation4Rec> listOfMutations4Parent = parentOfSecondNode.getMutations();
			listOfMutations4Parent.remove(firstMut);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(parentOfSecondNode);

			Node4AppendTree sisterNode = EvolNodeUtil.getChildrenAt(parentOfSecondNode, 0);
			if (sisterNode == secondNode) {
				sisterNode = EvolNodeUtil.getChildrenAt(parentOfSecondNode, 1);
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
			List<IMutation4Rec> mts = null;
			if (sisterNewMuts == null) {
				List<StateAfterMutation> fromStates = parentOfSecondNode.getListOfStateAfterMutations();
				try {
					List<StateAfterMutation> toStates = MutationOperator.deepCloneListOfStateAfterMutation(fromStates);
					wholeGenomeRecover.processOneMutation(firstMut, toStates);
					for (IMutation4Rec mm : listOfMutations4Sister) {
						wholeGenomeRecover.processOneMutation(mm, toStates);
					}

					mts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(fromStates, toStates,
							wholeGenomeRecover.getRefGenomeSequence());
				} catch (ParseException e) {
					e.printStackTrace();
				}
			} else {
				mts = sisterNewMuts;
			}
			listOfMutations4Sister.clear();
			listOfMutations4Sister.addAll(mts);
			Collections.sort(listOfMutations4Sister);

			TreeAppenderHelper.assignNodeWithStatesAndMuts(sisterNode);
		} else {

			CGBNodeUtil.deleteOneNode(secondNode);
			reconnectSecondNode(firstNode, secondNode, firstMut, secondMut);
		}

		if (secondNodeNewMuts != null) {
			// 如果不是一对SNP的回复，需要重新赋值secondNode突变
			List<IMutation4Rec> secondNodeMuts = secondNode.getMutations();
			secondNodeMuts.clear();
			secondNodeMuts.addAll(secondNodeNewMuts);
			Collections.sort(secondNodeMuts);
		}
		TreeAppenderHelper.assignNodeWithStatesAndMuts(secondNode);
		
		if (log.isLoggable(FINEST)) {
			String firstNodeMutsFullString = MutationOperator.mutation4RecList2FullString(firstNode.getMutations());
			String secondNodeMutsFullString = MutationOperator.mutation4RecList2FullString(secondNode.getMutations());
			StringBuilder sBuilder = new StringBuilder();
			sBuilder.append("Mutations list after handling:").append("\n");
			sBuilder.append("firstNodeMuts:").append(firstNodeMutsFullString);
			sBuilder.append("\t");
			sBuilder.append("secondNodeMuts:").append(secondNodeMutsFullString);
			log.info(sBuilder.toString());
		}
		
	}

	private void reconnectSecondNode(Node4AppendTree firstNode, Node4AppendTree secondNode, IMutation4Rec firstMut,
			IMutation4Rec secondMut) {
		List<IMutation4Rec> firstNodeMuts = firstNode.getMutations();

		Node4AppendTree parentOfFirstNode = EvolNodeUtil.getParent(firstNode).get();

		if (firstNodeMuts.size() == 1) {
			List<IMutation4Rec> secondNodeMuts = secondNode.getMutations();
			secondNodeMuts.remove(secondMut);
			parentOfFirstNode.addChild(secondNode);

		} else {
			Node4AppendTree midNode = new Node4AppendTree();
			midNode.setMutations(new LinkedList<>());

			List<IMutation4Rec> mutsOfMidNode = midNode.getMutations();

			mutsOfMidNode.addAll(firstNodeMuts);
			Collections.sort(mutsOfMidNode);
			mutsOfMidNode.remove(firstMut);

			firstNodeMuts.clear();
			firstNodeMuts.add(firstMut);
			Collections.sort(firstNodeMuts);

			List<IMutation4Rec> listOfMutations01 = secondNode.getMutations();
			listOfMutations01.remove(secondMut);

			parentOfFirstNode.removeChild(firstNode);
			parentOfFirstNode.addChild(midNode);

			midNode.addChild(firstNode);
			// 需要将nodeWithBackMut之前的parent移除
			secondNode.removeAllParent();
			midNode.addChild(secondNode);

			TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(firstNode);
			// 时间不要忘记设置。
			LocalDate assignDate = QuickUtil.assignDate4onlyOneInternalNodeQuickButRough(midNode);
			midNode.setLocalDate(assignDate);
		}

	}
}
