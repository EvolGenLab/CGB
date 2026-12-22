package egps.module.ncov.analysis.polish;

import java.awt.Color;
import java.awt.Dimension;
import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import org.apache.commons.lang3.mutable.MutableDouble;
import org.apache.commons.lang3.tuple.Triple;

import egps.common.model.EvolutionaryProperties;
import egps.module.evoldistoperator.util.QuickDistUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.graphics.FastSingleTreeVisulizer;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.model.mutation.StateAfterMutationOperator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.FinalNodeStatesConsumer;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;

/**
 * 
 * @author yudalang
 */
public class RoutinePolish_ResolveAmbiguousNeclotide {

	private WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
	private Map<StateAfterMutation, StateAfterMutation> sharedStateAfterMutationsMap = new HashMap<>(1 << 21);

	SequeceStateObtainer sequeceStateObtainer = new SequeceStateObtainer();
	StatesDissector statesDissector = new StatesDissector();

	public static final double NUMBER_OF_STATES_TO_RESOLVE_AMBIGUOUS_NUCLOTIDE_RATIO = 0.4;
	public static final int LENGTH_OF_EXTENSION_STRENGTH = 50;
	public static final int MINMUN_NUMBER_OF_SEQUENCE_TO_RESOLVE = 5;

	Node4AppendTree rootWithStates = null;
	Logger logger = Logger.getLogger(getClass().getName());

	Map<String, List<StateAfterMutation>> sequenceStatesInSpecificPositionsTemp = null;

	public RoutinePolish_ResolveAmbiguousNeclotide() {
		File finalLeafStatesFile = new File(
				"/Users/yudalang/hugeDataRepo/sarsCov2fastaData/indexData/20220711/allLeafStates_20220711_adj1.txt");
		sequeceStateObtainer.setFinalLeafStatesFile(finalLeafStatesFile);

	}

	public RoutinePolish_ResolveAmbiguousNeclotide(File finalLeafStatesFile) {
		sequeceStateObtainer.setFinalLeafStatesFile(finalLeafStatesFile);
	}
	
	{
		logger.setUseParentHandlers(false);
		logger.setLevel(Level.ALL);
		
		FileHandler fileHandler = null;
		try {
			fileHandler = new FileHandler("infered.information.log.txt");
			fileHandler.setLevel(Level.FINE);
			SimpleFormatter simpleFormatter = new SimpleFormatter();
		    fileHandler.setFormatter(simpleFormatter);
		} catch (SecurityException | IOException e) {
			e.printStackTrace();
		}
		logger.addHandler(fileHandler);
	}

	private Map<String, List<StateAfterMutation>> getInterestSequenceStates(List<String> acces,
			List<Integer> positions) {

		if (sequenceStatesInSpecificPositionsTemp == null) {

			try {
				sequenceStatesInSpecificPositionsTemp = sequeceStateObtainer
						.getSequenceStatesInSpecificPositionsWithWholeCache(acces, positions);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		return sequenceStatesInSpecificPositionsTemp;
	}

	private void clearSequenceStatesInSpecificPositions() {
		sequenceStatesInSpecificPositionsTemp = null;
	}

	public Node4BasicNCov19 polish(Node4BasicNCov19 root) {

		logger.config("Start to run the polish method.");
		logger.config("Start to infer leaf nodes with ambiguous states.");		
		initializeRootNode(root);
		inferLeafNodesWithAmbiguousStates(rootWithStates);
		logger.config(
				"Finish the states initializing procedure, next start to search for internal nodes with ambiguous nucl");
		List<Triple<Node4AppendTree, List<IMutation4Rec>, List<Integer>>> nodesWithAmbiguousNucl = collectNodesWithAmbiguousStates();

		logger.config("Finish searching for internal nodes with ambiguous nucl, start to handle the nodes.");
		int numOfIndex = 0;
		int totalNodes2handle = nodesWithAmbiguousNucl.size();
		for (Triple<Node4AppendTree, List<IMutation4Rec>, List<Integer>> entry : nodesWithAmbiguousNucl) {
			Node4AppendTree node4BasicNCov19 = entry.getLeft();

			String cgbid = node4BasicNCov19.getCGBID();
			if (node4BasicNCov19.getChildCount() == 0) {
				logger.log(Level.FINER, "{0} is a leaf, so it can not be infered now.", cgbid);
			} else {
				numOfIndex++;

				logger.log(Level.INFO, "Current index of internal node is {0}, we have total {1} nodes to handle.",
						new Object[] { numOfIndex, totalNodes2handle });
				List<Node4BasicNCov19> leaves = EvolNodeUtil.getLeaves(node4BasicNCov19);
				List<String> acces = new ArrayList<>();
				for (Node4BasicNCov19 node : leaves) {
					acces.add(node.getAccessionNumber());
				}
				logger.config("Start to get the sequence states of interest.");
				List<Integer> targetPositions = entry.getRight();
				getInterestSequenceStates(acces, targetPositions);
				logger.config("Finish to get the sequence states of interest. Start to infer the state.");

				boolean hasInfered = false;
				for (Integer pos : targetPositions) {
					boolean inferTheStates = inferTheStates(node4BasicNCov19, pos, new HashSet<>(targetPositions));
					if (inferTheStates) {
						hasInfered = true;
					}
				}
				if (hasInfered) {
					logger.info("Finish to infer the state, start to assign mutations.");
					// 重新赋予突变
					EvolNodeUtil.recursiveIterateTreeIF(node4BasicNCov19, node -> {
						Node4AppendTree parent = (Node4AppendTree) node.getParent();
						List<IMutation4Rec> inferedMuts = statesDissector
								.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
										parent.getListOfStateAfterMutations(), node.getListOfStateAfterMutations(),
										wholeGenomeRecover.getRefGenomeSequence());

						node.setMutations(inferedMuts);

					});

					System.out.printf("The node %s has mutations to be infered, now %s\n", cgbid,
							MutationOperator.mutation4RecList2FullString(node4BasicNCov19.getMutations()));
					logger.config("Finish  to assign mutations.");
				}

				clearSequenceStatesInSpecificPositions();
			}
		}
		
		return rootWithStates;
	}

	/**
	 * 现在我们树上残留的模糊碱基基本都是以插入突变的形式存在。
	 * 
	 * 这个方法就是找出现有的插入突变。
	 * 
	 * 1）带有模糊突变的节点。2）模糊突变。3）模糊位点
	 * 
	 * @return
	 */
	List<Triple<Node4AppendTree, List<IMutation4Rec>, List<Integer>>> collectNodesWithAmbiguousStates() {
		List<Triple<Node4AppendTree, List<IMutation4Rec>, List<Integer>>> nodesWithAmbiguousNucl = new LinkedList<>();

		Predicate<Node4AppendTree> func = node -> {
			List<IMutation4Rec> mutations = node.getMutations();
			if (mutations.isEmpty()) {
				return false;
			}
			List<Integer> positionWithAmbiguousNucl = new ArrayList<>();

			List<IMutation4Rec> amMuts = new ArrayList<>();

			for (IMutation4Rec iMutation4Rec : mutations) {

				if (QuickDistUtil.hasAmbiguousNucleotide(iMutation4Rec.getDerivedState())) {
					amMuts.add(iMutation4Rec);

					String derivedState = iMutation4Rec.getDerivedState();
					int length = derivedState.length();
					if (length > 1 && iMutation4Rec.getAncestralState().charAt(0) == EvolutionaryProperties.GAP_CHAR) {
						for (int i = 0; i < length; i++) {
							// 需要用复杂的方式来判定最终状态是否为模糊碱基
							int postion = iMutation4Rec.getPosition() + i;
							Optional<StateAfterMutation> stateOfSpecificPosition = StateAfterMutationOperator
									.getStateOfSpecificPosition(node.getListOfStateAfterMutations(), postion);
							if (stateOfSpecificPosition.isPresent()) {
								StateAfterMutation stateAfterMutation = stateOfSpecificPosition.get();
								boolean hasAmbiguousNucleotide = QuickDistUtil
										.hasAmbiguousNucleotide(stateAfterMutation.getStringOfOneStateAfterMutation());
								if (hasAmbiguousNucleotide) {
									positionWithAmbiguousNucl.add(postion);
								} else {
									break;
								}
							} else {
								break;
							}
						}
					} else {
						positionWithAmbiguousNucl.add(iMutation4Rec.getPosition());
					}
				}
			}

			if (!amMuts.isEmpty()) {
				nodesWithAmbiguousNucl.add(Triple.of(node, amMuts, positionWithAmbiguousNucl));
				return true;
			}

			return false;
		};
		EvolNodeUtil.recursiveIterateTreeIFWithStop(rootWithStates, func);
		return nodesWithAmbiguousNucl;
	}

	/**
	 * 
	 * @MethodName: collectLeafNodesWithAmbiguousStates
	 * @Description: 只处理叶子上的模糊碱基突变，并且只有该叶子只有一个sibling且相同位置有不是模糊碱基的突变才会处理
	 * 通过sibling的状态进行推断
	 * @author zjw
	 * @param root void
	 * @date 2025-09-23 04:31:47
	 */
	private void inferLeafNodesWithAmbiguousStates(Node4AppendTree root) {

		//EvolNodeUtil.initializeSize(root);
		RoutinePolish_ProcessLateralBranchMergeableMuts processLateralBranchMergeableMuts = new RoutinePolish_ProcessLateralBranchMergeableMuts();		
		
		/**
		 * <pre>
		 * 
		 * |---------A1T----------(node1)
		 * |
		 * |                                 =======（推断模糊碱基，并合并侧分枝相同突变）=======>   
		 * |       |----A1T,A2N---(node2)
		 * |-------|(node4)
		 *         |--------------(node3)
		 * 
		 *                                  
		 * |          |-----------(node1)
		 * |---A1T----|(node5)
		 * |          |-----------(node2)
		 * |
		 * |
		 * |----------------------(node3)
		 * 
		 * 这里不用后序遍历的原因是因为在遍历到node2时，推断模糊碱基后会对node2的侧分枝相同突变进行处理。
		 * 合并玩侧分枝相同突变后，node4就会从树上消失。但由于是后序遍历，所以还会遍历到node4，但是node4
		 * 已经不在树上了，就会出现问题。如果改成前序遍历就不会出现这种问题。
		 * 
		 * </pre>
		 */		
		EvolNodeUtil.recursiveIterateTreeIFWithUpdatedChild(root, node -> {
			if (node.getChildCount() == 0) {
				Boolean hasAmMuts = false;
				List<StateAfterMutation> currNodestates = node.getListOfStateAfterMutations();
				for (StateAfterMutation s : currNodestates) {
					if (QuickDistUtil.hasAmbiguousNucleotide(s.getStringOfOneStateAfterMutation())) {
						hasAmMuts = true;
						// 只要有一个模糊碱基突变就需要推断
						break;
					}
				}

				if (hasAmMuts) {
					List<Node4AppendTree> siblings = EvolNodeUtil.getSibling(node);					
					ListIterator<StateAfterMutation> iterator = currNodestates.listIterator();
					Boolean whetherHandle = false;
					while (iterator.hasNext()) {
						StateAfterMutation s = iterator.next();
						String sString = s.getStringOfOneStateAfterMutation();
						if (QuickDistUtil.hasAmbiguousNucleotide(sString)) {

							HashSet<StateAfterMutation> siblingCurrentStates = new HashSet<>();
							for (Node4AppendTree sibling : siblings) {

								List<StateAfterMutation> siblingStates = sibling.getListOfStateAfterMutations();
								Optional<StateAfterMutation> optional = StateAfterMutationOperator
										.getStateOfSpecificPosition(siblingStates, s.getPosition());
								StateAfterMutation siblingState;
								if (optional.isPresent()) {
									siblingState = optional.get();
								} else {
									siblingState = sequeceStateObtainer.getStateSameAsReferenceGenome(s.getPosition());
								}
								siblingCurrentStates.add(siblingState);				
							}

							if (siblingCurrentStates.size() == 1) {
								// 如果当前节点的所有sibling在当前位置的状态都一样且不是模糊状态，也可以推断当前节点当前位置的状态
								StateAfterMutation siblingState = siblingCurrentStates.iterator().next();
								String siblingStateString = siblingState.getStringOfOneStateAfterMutation();
								if (siblingStateString.length() == sString.length()
										&& !QuickDistUtil.hasAmbiguousNucleotide(siblingStateString)
										&& QuickDistUtil.judgeTwoAllelesIdentities(siblingStateString, sString)) {
									// 只要sibling的状态不是模糊碱基，且长度一样的话，就可以直接将sibling的状态赋值过来
									whetherHandle = true;
									iterator.remove();
									iterator.add(siblingState);
								}
							}
						}
					}

					if (whetherHandle) {
						List<IMutation4Rec> oldMuts = node.getMutations();
						Optional<Node4AppendTree> parentOptional = EvolNodeUtil.getParent(node);

						if (parentOptional.isPresent()) {
							Node4AppendTree parent = parentOptional.get();
							List<IMutation4Rec> newMuts = statesDissector
									.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
											parent.getListOfStateAfterMutations(), currNodestates,
											wholeGenomeRecover.getRefGenomeSequence());
							node.setMutations(newMuts);
							StringBuilder sBuilder = new StringBuilder();
							sBuilder.append("Node with ambiguous nucleotide:").append(node.getCGBID()).append("\t")
									.append("Ambiguous mutations:").append(oldMuts).append("\t")
									.append("New mutations:").append(newMuts);
							logger.info(sBuilder.toString());

							// 需要处理一下侧分枝相同的突变
							processLateralBranchMergeableMuts.processLateralBranchMergeableMuts(node);
						}
					}
				}
			}

		});

	}
	
	void initializeRootNode(Node4BasicNCov19 root) {
		if (rootWithStates == null) {
			if (root instanceof Node4AppendTree) {
				rootWithStates = (Node4AppendTree) root;
			} else {
				rootWithStates = CGBNodeUtil.convertBasicNode2appendNode(root);
				try {
					wholeGenomeRecover.iterateWholeTree2doSomeThing(rootWithStates, new FinalNodeStatesConsumer() {
						@Override
						public void accept(Node4BasicNCov19 node, List<IMutation> cumulatedMutations,
								List<StateAfterMutation> states) {

							List<StateAfterMutation> reuseableStateAfterMutations = new ArrayList<>();
							for (StateAfterMutation stateAfterMutation : states) {
								StateAfterMutation ss = sharedStateAfterMutationsMap.get(stateAfterMutation);
								if (ss == null) {
									sharedStateAfterMutationsMap.put(stateAfterMutation, stateAfterMutation);
									reuseableStateAfterMutations.add(stateAfterMutation);
								} else {
									reuseableStateAfterMutations.add(ss);
								}
							}

							Node4AppendTree node4app = (Node4AppendTree) node;
							node4app.setListOfStateAfterMutations(reuseableStateAfterMutations);

						}
					});
				} catch (ParseException e) {
					e.printStackTrace();
				}
			}
			EvolNodeUtil.initializeSize(rootWithStates);
		}
	}

	private boolean inferTheStates(Node4AppendTree node4BasicNCov19, int pos, Set<Integer> targetPositions) {
		int lowBound = pos - LENGTH_OF_EXTENSION_STRENGTH;
		int highBound = pos + LENGTH_OF_EXTENSION_STRENGTH;

		List<Node4AppendTree> valideJuries = new ArrayList<>();
		Triple<Integer, Integer, Integer> boundTriple = Triple.of(lowBound, pos, highBound);

		iterate2judgeValideReferenceLeaves(node4BasicNCov19, boundTriple, node4BasicNCov19.getLocalDate(),
				new ArrayList<>(), valideJuries, targetPositions);

		logger.log(Level.CONFIG, "Get {0} jury for inference.", valideJuries.size());
		// 进一步从序列中筛选带有明确碱基的序列
		Map<StateAfterMutation, Integer> state2countMap = new HashMap<>();

		if (sequenceStatesInSpecificPositionsTemp == null) {
			throw new InternalError();
		}

		Optional<StateAfterMutation> stateOfSpecificPositionWithAmbiguousNucl = StateAfterMutationOperator
				.getStateOfSpecificPosition(node4BasicNCov19.getListOfStateAfterMutations(), pos);
		if (!stateOfSpecificPositionWithAmbiguousNucl.isPresent()) {
			/**
			 * 出现这种问题，我们来看一个实际的例子：EPI_ISL_2968263 突变过程是这样的: GATTTC28248-, -28248ATCTNNN
			 * 序列实际的状态是这样的:
			 * A28248,T28249,C28250,TN28251,N28252,N28253,N28254,N28255,N28256,N28257
			 * 这很有可能是比对造成的问题，我们来看原始的比对信息 AATCTNNNNNNN AGATT-TCATCT 原始就是这样的麻烦
			 * 
			 * 现在修复了，理论上还是应该抛出异常。
			 */
			throw new InternalError("Please tell developers to solve this problem.");
		}
		String ambiguousState = stateOfSpecificPositionWithAmbiguousNucl.get().getStringOfOneStateAfterMutation();

		int numOfEffectiveCandidate = 0;
		Iterator<Node4AppendTree> iterator = valideJuries.iterator();
		while (iterator.hasNext()) {
			Node4AppendTree node4AppendTree = iterator.next();

			List<StateAfterMutation> list = sequenceStatesInSpecificPositionsTemp
					.get(node4AppendTree.getAccessionNumber());
			Optional<StateAfterMutation> stateOfSpecificPositionInStateFile = StateAfterMutationOperator
					.getStateOfSpecificPosition(list, pos);
			StateAfterMutation currentPosState = null;
			if (stateOfSpecificPositionInStateFile.isPresent()) {
				currentPosState = stateOfSpecificPositionInStateFile.get();
			} else {
				currentPosState = sequeceStateObtainer.getStateSameAsReferenceGenome(pos);
			}

			String stringOfOneStateAfterMutation = currentPosState.getStringOfOneStateAfterMutation();
			boolean hasAmbiguousNucleotide = QuickDistUtil.hasAmbiguousNucleotide(stringOfOneStateAfterMutation);

			boolean shouldDelete = true;
			if (!hasAmbiguousNucleotide) {
				// 对了，有可能推测出来的状态 不属于这个模糊的状态集合
				boolean judgeTwoAllelesIdentities = QuickDistUtil
						.judgeTwoAllelesIdentities(stringOfOneStateAfterMutation, ambiguousState);

				if (judgeTwoAllelesIdentities) {
					Integer integer = state2countMap.get(currentPosState);
					if (integer == null) {
						state2countMap.put(currentPosState, 1);
					} else {
						state2countMap.put(currentPosState, ++integer);
					}
					numOfEffectiveCandidate++;
					shouldDelete = false;
				}
			}

			if (shouldDelete) {
				iterator.remove();
			}
		}

		double validateRatio = numOfEffectiveCandidate;

		if (validateRatio < MINMUN_NUMBER_OF_SEQUENCE_TO_RESOLVE) {
			logger.log(Level.INFO,
					"This is node: {0} pos {1} . Can not infer state owing to not enough clear state leaves to minimun number.",
					new Object[] { node4BasicNCov19.getCGBID(), pos });
			return false;
		}
		validateRatio /= node4BasicNCov19.getSize();
		// System.out.println("-----------------------------------");

		if (validateRatio >= NUMBER_OF_STATES_TO_RESOLVE_AMBIGUOUS_NUCLOTIDE_RATIO) {
			// 还需要判定，这些有效的状态参考序列是否都是AN的一个child的后代

			if (whetherValidateReferenceLevesAreTheDesendentsOfOneANChild(node4BasicNCov19, valideJuries)) {
				logger.log(Level.INFO,
						"This is node: {0} Can not infer state owing to the validate ref. sequence all in one clade of AN node.",
						new Object[] { node4BasicNCov19.getCGBID(), pos });
				return false;
			}

			ArrayList<Entry<StateAfterMutation, Integer>> arrayList = new ArrayList<>(state2countMap.entrySet());
			arrayList.sort(new Comparator<Entry<StateAfterMutation, Integer>>() {
				@Override
				public int compare(Entry<StateAfterMutation, Integer> o1, Entry<StateAfterMutation, Integer> o2) {
					return o2.getValue().compareTo(o1.getValue());
				}
			});

			if (whetherBecomeTieFirst(arrayList)) {
				logger.log(Level.INFO,
						"This is node: {0} pos {1} . Can not infer state owing to tied first candidate states.",
						new Object[] { node4BasicNCov19.getCGBID(), pos });
				return false;
			}

			Entry<StateAfterMutation, Integer> entry = arrayList.get(0);
			StateAfterMutation inferedState = entry.getKey();
			// assign the state for the clade
			iterateAssignTheState4clade(node4BasicNCov19, inferedState, stateOfSpecificPositionWithAmbiguousNucl.get());

			return true;
		} else {
			logger.log(Level.INFO,
					"This is node: {0} pos {1} . Can not infer state owing to not enough clear state leaves to reach ratio.",
					new Object[] { node4BasicNCov19.getCGBID(), pos });
		}

		return false;
	}

	private boolean whetherBecomeTieFirst(ArrayList<Entry<StateAfterMutation, Integer>> arrayList) {
		if (arrayList.size() > 1) {
			return arrayList.get(0).getValue().equals(arrayList.get(1).getValue());
		}
		return false;
	}

	private boolean whetherValidateReferenceLevesAreTheDesendentsOfOneANChild(Node4AppendTree node4BasicNCov19,
			List<Node4AppendTree> valideJuries) {
		int childCount = node4BasicNCov19.getChildCount();
		for (int i = 0; i < childCount; i++) {
			Node4AppendTree child = EvolNodeUtil.getChildrenAt(node4BasicNCov19, i);

			List<Node4AppendTree> leaves = EvolNodeUtil.getLeaves(child);
			if (leaves.containsAll(valideJuries)) {
				return true;
			}
		}
		return false;
	}

	private void iterateAssignTheState4clade(Node4AppendTree node, StateAfterMutation inferedState,
			StateAfterMutation ambiguousState) {
		int childCount = node.getChildCount();

		// 当位点状态不是模糊的时候不用再进行循环了
		List<StateAfterMutation> listOfStateAfterMutations = node.getListOfStateAfterMutations();
		Optional<StateAfterMutation> stateOfSpecificPosition = StateAfterMutationOperator
				.getStateOfSpecificPosition(listOfStateAfterMutations, inferedState.getPosition());

		boolean shouldContinue = false;
		if (stateOfSpecificPosition.isPresent() && ambiguousState.equals(stateOfSpecificPosition.get())) {
			shouldContinue = true;
			listOfStateAfterMutations.remove(stateOfSpecificPosition.get());
			listOfStateAfterMutations.add(inferedState.clone());
		}

		if (childCount > 0 && shouldContinue) {

			for (int i = 0; i < childCount; i++) {
				Node4AppendTree child = EvolNodeUtil.getChildrenAt(node, i);

				iterateAssignTheState4clade(child, inferedState, ambiguousState);
			}
		}

	}

	private void iterate2judgeValideReferenceLeaves(Node4AppendTree node4BasicNCov19,
			Triple<Integer, Integer, Integer> boundTriple, LocalDate cladeRootDate, List<IMutation4Rec> mutations,
			List<Node4AppendTree> valideJuries, Set<Integer> targetPositions) {

		List<IMutation4Rec> currentMutations = null;

		List<IMutation4Rec> muts = node4BasicNCov19.getMutations();
		if (muts == null || muts.isEmpty()) {
			currentMutations = mutations;
		} else {
			currentMutations = new ArrayList<>(mutations);
			currentMutations.addAll(muts);
		}

		int childCount = node4BasicNCov19.getChildCount();
		if (childCount == 0) {

//			List<IMutation4Rec> extraMutations = new LinkedList<>();
//			for (IMutation4Rec mm : currentMutations) {
//				int position = mm.getPosition();
//				if (position >= boundTriple.getLeft() && position <= boundTriple.getRight()
//						&& position != boundTriple.getMiddle()) {
//					if (!targetPositions.contains(position)) {
//						extraMutations.add(mm);
//					}
//				}
//			}
//
//			if (extraMutations.isEmpty()) {
//				valideJuries.add(node4BasicNCov19);
//			} else {
//				long between = ChronoUnit.DAYS.between(cladeRootDate, node4BasicNCov19.getLocalDate());
//				double ceil = Math.ceil(between / 15.0);
//
//				if (extraMutations.size() < ceil) {
//					valideJuries.add(node4BasicNCov19);
//				}
//			}

			// 先不需要搞这些判断了，直接用
			valideJuries.add(node4BasicNCov19);

		} else {
			for (int i = 0; i < childCount; i++) {
				Node4AppendTree child = EvolNodeUtil.getChildrenAt(node4BasicNCov19, i);
				iterate2judgeValideReferenceLeaves(child, boundTriple, cladeRootDate, currentMutations, valideJuries,
						targetPositions);
			}
		}

	}

	private void visuilizeTheClade(Triple<Node4AppendTree, List<IMutation4Rec>, List<Integer>> entry, String cgbid,
			Map<String, List<StateAfterMutation>> sequenceStatesInSpecificPositions) {

		Node4BasicNCov19 node4BasicNCov19 = entry.getLeft();

		FastSingleTreeVisulizer.plotTree(node4BasicNCov19, cgbid, new Dimension(800, 600), (g2d, node) -> {
			float xSelf = (float) node.getXSelf();
			float xParent = (float) (0.5 * node.getXParent() + 0.5 * xSelf);
			float ySelf = (float) node.getYSelf();
			Node4BasicNCov19 reflectNode = node.getReflectNode();

			List<IMutation4Rec> mutations = reflectNode.getMutations();

			int xOffset = 10;
			g2d.setColor(Color.blue);
			for (IMutation4Rec mut : mutations) {
//				if (hashSet.contains(mut.getPosition())) {
				g2d.drawString(mut.getFullInformation(), (float) (xParent + xOffset), (float) (ySelf + xOffset));
				xOffset += 12;
//				}
			}
			g2d.setColor(Color.black);

			if (node.getChildCount() == 0) {
				List<StateAfterMutation> list = sequenceStatesInSpecificPositions.get(reflectNode.getAccessionNumber());

				String string = list.toString();
				int stringWidth = g2d.getFontMetrics().stringWidth(string);
				g2d.setColor(Color.green);
				g2d.drawString(string, xSelf - stringWidth / 2, ySelf - 9);
				g2d.setColor(Color.black);
			}
		}, g2d -> {
			g2d.drawString("Green is final states, blue is mutation infor.", 50, 30);
		});

	}

	public void calculate(Node4BasicNCov19 root) {
		MutableDouble totalNumberOfNode = new MutableDouble();
		MutableDouble nodeWithOneMutation = new MutableDouble();
		MutableDouble nodeWithNoMutation = new MutableDouble();

		EvolNodeUtil.recursiveIterateTreeIF(root, node -> {
			totalNumberOfNode.increment();

			int size = node.getMutations().size();
			if (size == 1) {
				nodeWithOneMutation.increment();
			} else if (size == 0) {
				nodeWithNoMutation.increment();
			}
		});

		System.out.printf("Total nodes\tnode with one mutation\tratio\n%f\t%f\t%f\n", totalNumberOfNode.doubleValue(),
				nodeWithOneMutation.doubleValue(), nodeWithOneMutation.doubleValue() / totalNumberOfNode.doubleValue());

		System.out.printf("no muts is %f , ratio is %f\n", nodeWithNoMutation.doubleValue(),
				nodeWithNoMutation.doubleValue() / totalNumberOfNode.doubleValue());
	}

	public static File mainDataFile = new File("mainDataFile_adj.txt");
	public static File accFile = new File("accessionNumbers_adj.txt");

	public static void main(String[] args) throws Exception {
		
		if (args.length < 3) {
			System.err.println("Usage:\n java -cp needed.jar main.class mainDataFile accFile finalStatesFile.txt");
			return;
		}
		
		File finalStatesFile = new File(args[2]);
		RoutinePolish_ResolveAmbiguousNeclotide routinePolish_ResolveAmbiguousNeclotide = new RoutinePolish_ResolveAmbiguousNeclotide(finalStatesFile);

		long currentTimeMillis = System.currentTimeMillis();

		NCov19Data<Node4BasicNCov19> data = IOEncapsulator.parseSarscovFromDataFile(new File(args[0]), new File(args[1]));
//		NCov19Data<Node4BasicNCov19> data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);

		Node4BasicNCov19 polished = routinePolish_ResolveAmbiguousNeclotide.polish(data.getRootNode());
		data.setRootNode(polished);
		
		IOEncapsulator.exportRootNode2standardV2(data, new File("mainDataFile_inferedMuts.txt"), new File("accessionNumbers_inferedMuts.txt"));
		
		System.out.printf("Take %d second to process.", (System.currentTimeMillis() - currentTimeMillis) / 1000);

	}

}
