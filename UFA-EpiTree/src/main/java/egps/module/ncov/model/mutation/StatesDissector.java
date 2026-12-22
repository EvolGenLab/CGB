package egps.module.ncov.model.mutation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import egps.common.model.EvolutionaryProperties;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.Mutation0302;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.evoltree.mutation.MutationType;
import egps.module.parsimonytree.StateAfterMutation;

public class StatesDissector {

	private Map<Integer, StateAfterMutation> cacheOfStatesSameWithReferenceGenome = new ConcurrentHashMap<>(20000);
	private List<StateAfterMutation> indeedFromStatesList = new ArrayList<>(1 << 12);
	private List<StateAfterMutation> indeedToStatesList = new ArrayList<>(1 << 12);

	private WholeGenomeRecover0304 recover = new WholeGenomeRecover0304();
	private SortedIntervalChecker sortedIntervalChecker = new SortedIntervalChecker();

	private static Logger log = Logger.getLogger(StatesDissector.class.getName());

	public StatesDissector() {
	}

	public List<IMutation4Rec> inferMutationsOfTwoListsOfStateAfterMutations(List<StateAfterMutation> from,
			List<StateAfterMutation> to, String refGenome) {
		List<IMutation4Rec> inferredMutations = inferMutationsWorkCode(from, to, refGenome, false);
		return inferredMutations;
	}

	public List<IMutation4Rec> inferMutationsOfTwoListsOfStateAfterMutationsStrictly(List<StateAfterMutation> from,
			List<StateAfterMutation> to, String refGenome) {
		List<IMutation4Rec> inferredMutations = inferMutationsWorkCode(from, to, refGenome, true);
		return inferredMutations;
	}
	
	
	/**
	 * 
	 * 和inferMutationsOfTwoListsOfStateAfterMutationsStrictly()方法的区别是要求传入的stateList已经排序，推突变时不会再次对其排序。
	 *  
	 * @title inferMutationsOfTwoListsOfStateAfterMutationsStrictlyWithAlreadySortedStateList
	 * @createdDate 2024-01-29 19:22
	 * @lastModifiedDate 2024-01-29 19:22
	 * @author yjn
	 * @since 1.7
	 *   
	 * @param from
	 * @param to
	 * @param refGenome
	 * @return
	 * @return List<IMutation4Rec>
	 */
	public List<IMutation4Rec> inferMutationsOfTwoListsOfStateAfterMutationsStrictlyWithAlreadySortedStateList(List<StateAfterMutation> from,
			List<StateAfterMutation> to, String refGenome) {
		// 这个地方产生的突变，对于indel还未进行merge
		List<IMutation4Rec> ret = produceSiteDifferenceMutations(from, to, refGenome, true);
		// yudalang: 20220928, 我们针对需要indel可以重复的需求，新写了一个推断算法
		// 这个推断算法使得针对 先缺失 再插入的突变在回复的时候可以知道是哪个地方有插入
//	    MutationOperator.mergeListOfMutation(ret);
		MutationOperator.mergeListOfMutationIndelRestorable(ret);
		return ret;
	}

	// yudalang: 这个暂时先不用
//	/**
//	 * <pre>
//	 * 给定一个MutationList和一个新的Mutation,本仿佛能够将新的mutation添加到List中，更新List.
//	 * 目前只能处理addOneMutation是SNP的情况
//	 * </pre>
//	 * 
//	 * @title inferMutationsOfOneMutationListAndSingleMutation
//	 * @createdDate 2022-07-25 13:31
//	 * @lastModifiedDate 2022-07-25 13:31
//	 * @author yjn
//	 * @since 1.7
//	 * 
//	 * @param from
//	 * @param addOneMutation
//	 * @return
//	 * @return List<IMutation4Rec>
//	 */
//	public List<IMutation4Rec> inferMutationsOfOneMutationListAndSingleMutation(List<IMutation4Rec> from,
//			IMutation4Rec addOneMutation) {
//		List<IMutation4Rec> ret = new ArrayList<IMutation4Rec>();
//		int position4AddMutation = addOneMutation.getPosition();
//
//		boolean position4AddMutationInList = false;
//		for (IMutation4Rec m : from) {
//			int mutationPos = m.getPosition();
//			MutationType mutationType = MutationOperator.judgeMutationType(m);
//			if (position4AddMutation == mutationPos && mutationType == MutationType.SNP) {
//				if (m.getAncestralState().equals(addOneMutation.getAncestralState())) {
//					if (!m.getDerivedState().equals(addOneMutation.getDerivedState())) {
//						IMutation4Rec addNew = new Mutation0302(position4AddMutation, addOneMutation.getDerivedState(),
//								m.getDerivedState());
//						ret.add(addNew);
//					}
//					position4AddMutationInList = true;
//
//				} else {
//					// yudalang
//					System.out.println("From StatesDissector: something wrong in the tree!");
////					throw new InternalError("From StatesDissector: something wrong in the tree!");
//				}
//			} else if (MutationType.DELETION == mutationType) {
//				int endPos = mutationPos + m.getAncestralState().length() - 1;
//				if (position4AddMutation >= mutationPos && position4AddMutation <= endPos) {// 判定是否有情况4
//
//					StringBuilder derived = new StringBuilder(m.getAncestralState());
//					int replacePlace = position4AddMutation - mutationPos;
//
//					if (addOneMutation.getAncestralState().equals(derived.charAt(replacePlace) + "")) {
//						derived.replace(replacePlace, replacePlace + 1, addOneMutation.getDerivedState());
//						IMutation4Rec addNew = new Mutation0302(mutationPos, derived.toString(), "-");
//						ret.add(addNew);
//
//						position4AddMutationInList = true;
//					} else {
//						throw new InternalError("From StatesDissector: something wrong in the tree!");
//					}
//
//				} else {
//					ret.add(m);
//				}
//
//			} else {
//				ret.add(m);
//			}
//
//		}
//
//		if (!position4AddMutationInList) {
//			IMutation4Rec addNew = new Mutation0302(position4AddMutation, addOneMutation.getDerivedState(),
//					addOneMutation.getAncestralState());
//			ret.add(addNew);
//		}
//		return ret;
//	}

	/**
	 * 
	 * 根据StateAfterMutation推断突变，返回的突变是已经merge好indel的
	 * 
	 * <pre>
	 * 记录碰到的特殊情况：
	 * 发现有一条序列的累积突变是这样的：T22204TGAGCCAGAA，TGAGCCAGAA22204T，T22204TNNNNNNNNN，TGAGCCAGAA22204TGAGCCAAAA。
	 * 于是就出现解析异常，java.text.ParseException: Error happened: current StateAfterMutation's state is TNNNNNNNNN .
	 * While new added Mutation's ancester state is TGAGCCAGAA  Pos: 22204。所以我们需要在不同的情况下对模糊碱基有不同的处理方案。
	 * </pre>
	 * 
	 * @param from
	 * @param to
	 * @param refGenome
	 * @param stricEqual true: 那么 A -> N 也算作一个突变; false: 前面的例子不算突变。
	 * @return
	 */
	List<IMutation4Rec> inferMutationsWorkCode(List<StateAfterMutation> from, List<StateAfterMutation> to,
			String refGenome, boolean stricEqual) {

		Collections.sort(from);
		Collections.sort(to);
		// 这个地方产生的突变，对于indel还未进行merge
		List<IMutation4Rec> ret = produceSiteDifferenceMutations(from, to, refGenome, stricEqual);

		// yudalang: 20220928, 我们针对需要indel可以重复的需求，新写了一个推断算法
		// 这个推断算法使得针对 先缺失 再插入的突变在回复的时候可以知道是哪个地方有插入
//		 MutationOperator.mergeListOfMutation(ret);
		MutationOperator.mergeListOfMutationIndelRestorable(ret);

		return ret;
	}

	private int leftBound = 0;
	private int rightBound = 0;

	/**
	 * 
	 * <pre>
	 * 
	 *       |----
	 *     P |        Q (queryStates)
	 *    ---|                |------------ 
	 *       |                |
	 *       |----------------| Node (currentNodeStates)
	 *                        |
	 *                        |-------
	 * 
	 * </pre>
	 *
	 * 已知 P -> Q 突变， P -> Node 有若干个突变，求 Node->Q 是什么？
	 * 
	 * 这是一个借助前序遍历的特征从而加速突变的子程序。
	 * 
	 * 
	 * @param currentNodeStates:              当前节点的状态
	 * @param queryStates:                    Q的状态
	 * @param currentNodeMutations:           P -> Node
	 * @param oldParentTarget2queryMutations: P -> Q
	 * @param refGenome:                      参考基因组
	 * @param stricEqual:                     true
	 * @return
	 * 
	 */
	// 下面的代码勿删
//	public List<IMutation4Rec> inferMutationsFromTwoStateListsIndelRestorableAccelateByMutations(
//			List<StateAfterMutation> fromNodeList, List<StateAfterMutation> toNodeList,
//			List<IMutation4Rec> currentNodeMutations, List<IMutation4Rec> oldParentTarget2queryMutations,
//			String refGenome, boolean stricEqual) {
//
//		if (currentNodeMutations == null || currentNodeMutations.isEmpty()) {
//			return oldParentTarget2queryMutations;
//		}
//
//		leftBound = Integer.MAX_VALUE;
//		rightBound = Integer.MIN_VALUE;
//		obtainInferMutsInterval(currentNodeMutations, true);
//		obtainInferMutsInterval(oldParentTarget2queryMutations, false);
//
//		// 组装需要推断的 statesList
//		indeedFromStatesList.clear();
//		indeedToStatesList.clear();
//
//		Collections.sort(fromNodeList);
//		Collections.sort(toNodeList);
//		for (StateAfterMutation state : fromNodeList) {
//			if (state.getPosition() >= leftBound && state.getPosition() <= rightBound) {
//				indeedFromStatesList.add(state);
//			}
//		}
//		for (StateAfterMutation state : toNodeList) {
//			if (state.getPosition() >= leftBound && state.getPosition() <= rightBound) {
//				indeedToStatesList.add(state);
//			}
//		}
//
//		log.finest(
//				"====================================================================================================InferMuts===");
//		log.log(Level.FINEST, "Previous size of from states list is {0} and previous to states list is {1}.",
//				new Object[] { fromNodeList.size(), toNodeList.size() });
//		log.log(Level.FINEST, "States list of from and to is:\n{0}\n{1}",
//				new Object[] { StateAfterMutationOperator.stateList2FullString(fromNodeList),
//						StateAfterMutationOperator.stateList2FullString(toNodeList) });
//
//		log.log(Level.FINEST, "Mutations for P->C and P->Q is:\n{0}\n{1}",
//				new Object[] { MutationOperator.mutation4RecList2FullString(currentNodeMutations),
//						MutationOperator.mutation4RecList2FullString(oldParentTarget2queryMutations) });
//		log.log(Level.FINEST, "Mutations for P->C is: {0}, Mutations for P->Q is {1}",
//				new Object[] { currentNodeMutations.size(), oldParentTarget2queryMutations.size() });
//
//		log.log(Level.FINEST,
//				"The left bound is {0}, right bound is {1}; the size of from states list is {2} and to states list is {3}.",
//				new Object[] { leftBound, rightBound, indeedFromStatesList.size(), indeedToStatesList.size() });
//
//		// 这里重新生成一个 arrayList实例，这样的话不会影响传入的突变列表。
//		List<IMutation4Rec> parentTarget2queryMutations = new ArrayList<>();
//
//		for (IMutation4Rec curr : oldParentTarget2queryMutations) {
//			if (curr.getPosition() < leftBound || curr.getPosition() > rightBound) {
//				parentTarget2queryMutations.add(curr);
//			}
//		}
//
//		List<IMutation4Rec> ret = produceSiteDifferenceMutations(indeedFromStatesList, indeedToStatesList, refGenome,
//				stricEqual);
//		MutationOperator.mergeListOfMutationIndelRestorable(ret);
//
//		parentTarget2queryMutations.addAll(ret);
//
//		return parentTarget2queryMutations;
//	}

	/**
	 * 
	 * @param fromNodeList
	 * @param toNodeList
	 * @param currentNodeMutations
	 * @param oldParentTarget2queryMutations
	 * @param refGenome
	 * @param stricEqual
	 * @return
	 */
	public List<IMutation4Rec> inferMutationsFromTwoStateListsIndelRestorableAccelateByMutations(
			List<StateAfterMutation> fromNodeList, List<StateAfterMutation> toNodeList,
			List<IMutation4Rec> currentNodeMutations, List<IMutation4Rec> oldParentTarget2queryMutations,
			String refGenome, boolean stricEqual) {

		if (currentNodeMutations == null || currentNodeMutations.isEmpty()) {
			return oldParentTarget2queryMutations;
		}
		
		/**
		 * 计算得到受影响的基因组区域
		 */
		List<IMutation4Rec> consideredMuts = new ArrayList<>(currentNodeMutations);
		consideredMuts.addAll(oldParentTarget2queryMutations);
		Collections.sort(consideredMuts);
		
		int size = consideredMuts.size();
		int[] starts = new int[size];
		int[] ends = new int[size];
		int indexOfPrevIndex = 0;
		// 配置第一个元素
		IMutation4Rec prevMut = consideredMuts.get(0);
		starts[0] = prevMut.getPosition();
		ends[0] = getRightMostBound(prevMut);
		for (int i = 1; i < size; i++) {
			IMutation4Rec curr = consideredMuts.get(i);
			int rightMostBound = getRightMostBound(curr);
			int prevRightBound = ends[indexOfPrevIndex];
			if (curr.getPosition() <= prevRightBound) {
				ends[indexOfPrevIndex] = rightMostBound > prevRightBound ? rightMostBound : prevRightBound;
			}else {
				indexOfPrevIndex ++;
				starts[indexOfPrevIndex] = curr.getPosition();
				ends[indexOfPrevIndex] = rightMostBound;
			}
		}

		// Summary: 最后重要的三个变量为 starts, ends 和 n = indexOfPrevIndex + 1
		/**
		 * 根据受影响的基因组区域，重新组装生产新的 fromStateList和 toStateList
		 */
		sortedIntervalChecker.reset(starts, ends, indexOfPrevIndex + 1);
		Collections.sort(fromNodeList);
		Collections.sort(toNodeList);
		List<StateAfterMutation> novelFromStateList = new ArrayList<>();
		for (StateAfterMutation stateAfterMutation : fromNodeList) {
			boolean check = sortedIntervalChecker.check(stateAfterMutation.getPosition());
			if(check) {
				novelFromStateList.add(stateAfterMutation);
			}
		}
		List<StateAfterMutation> novelToStateList = new ArrayList<>();
		sortedIntervalChecker.reset();
		for (StateAfterMutation stateAfterMutation : toNodeList) {
			boolean check = sortedIntervalChecker.check(stateAfterMutation.getPosition());
			if(check) {
				novelToStateList.add(stateAfterMutation);
			}
		}
		// 新生成的列表是排过序的
		List<IMutation4Rec> ret = produceSiteDifferenceMutations(novelFromStateList, novelToStateList, refGenome,
				stricEqual);
		MutationOperator.mergeListOfMutationIndelRestorable(ret);

		return ret;

	}

	/**
	 * 当P->Q和C->Q所有突变都是严格SNP，可以通过这个方法得到C->Q的突变
	 * 例如A5T,A7-属于这一类情况，而A5A`TTT不属于
	 * @param parentTarget2queryMutations
	 * @param currentNodeMutations
	 * @return
	 */
	public List<IMutation4Rec> inferMutationsOfTwoListsOfMutsAreSNPStrictly(List<IMutation4Rec> parentTarget2queryMutations,
			List<IMutation4Rec> currentNodeMutations) {
		
		List<IMutation4Rec> candidate2queryMuts = new ArrayList<>();
	    List<IMutation4Rec> parentTarget2queryMutationsCopy = new ArrayList<>(parentTarget2queryMutations);
	    List<IMutation4Rec> currentNodeMutationsCopy = new ArrayList<>(currentNodeMutations);
		
		Iterator<IMutation4Rec> parentTarget2queryIterator = parentTarget2queryMutationsCopy.iterator();
		while (parentTarget2queryIterator.hasNext()) {
			//循环P->Q的突变列表
	        IMutation4Rec parentTarget2queryOneMuttation = parentTarget2queryIterator.next();
	        String destinationOfParentTarget2query = parentTarget2queryOneMuttation.getDerivedState();
			int positionOfParentTarget2query = parentTarget2queryOneMuttation.getPosition();
			
			Iterator<IMutation4Rec> parentTarget2currentNodeIterator = currentNodeMutationsCopy.iterator();
			while (parentTarget2currentNodeIterator.hasNext()) {
				//循环P->C的突变列表
				IMutation4Rec parentTarget2currentNodeOneMuttation = parentTarget2currentNodeIterator.next();
				String destinationOfParentTarget2currentNode = parentTarget2currentNodeOneMuttation.getDerivedState();
				int positionOfParentTarget2currentNode = parentTarget2currentNodeOneMuttation.getPosition();
				if(positionOfParentTarget2query == positionOfParentTarget2currentNode) {
					if(!destinationOfParentTarget2query.equals(destinationOfParentTarget2currentNode)) {					
						IMutation4Rec mut = new Mutation0302(positionOfParentTarget2currentNode,destinationOfParentTarget2currentNode, destinationOfParentTarget2query);
						candidate2queryMuts.add(mut);
					}
					parentTarget2queryIterator.remove();
					parentTarget2currentNodeIterator.remove();
					break;
				}
			}
		}
				
		for(IMutation4Rec iMutation4Rec : parentTarget2queryMutationsCopy) {
			IMutation4Rec newMut = new Mutation0302(iMutation4Rec.getPosition(), iMutation4Rec.getAncestralState(),
					iMutation4Rec.getDerivedState());
			candidate2queryMuts.add(newMut);
		}
		
		for(IMutation4Rec iMutation4Rec : currentNodeMutationsCopy) {
			String originOfParentTarget2currentNode = iMutation4Rec.getAncestralState();
			String destinationOfParentTarget2currentNode = iMutation4Rec.getDerivedState();
			int positionOfParentTarget2currentNode = iMutation4Rec.getPosition();
			IMutation4Rec mut = new Mutation0302(positionOfParentTarget2currentNode,destinationOfParentTarget2currentNode, originOfParentTarget2currentNode);
			candidate2queryMuts.add(mut);
		}
		MutationOperator.mergeListOfMutationIndelRestorable(candidate2queryMuts);
		Collections.sort(candidate2queryMuts);
		return candidate2queryMuts;
	}
	
	private int getRightMostBound(IMutation4Rec curr) {
		int maximumPlaceableSite = curr.getPosition();

		int lengthDerived = curr.getDerivedState().length();
		int lengthAncestral = curr.getAncestralState().length();

		if (lengthAncestral > 1) {
			// 注意，需要derived allele也是gap才行
			if (lengthDerived == 1 && curr.getDerivedState().charAt(0) == EvolutionaryProperties.GAP_CHAR) {
				maximumPlaceableSite -= 1;
				maximumPlaceableSite += lengthAncestral;
			}
		} else if (lengthDerived > 1) {
			// 例外，注意 A29768AACCCC 这不是一个插入。
			// 故要更加准确地判定一下
			if (lengthAncestral == 1 && curr.getAncestralState().charAt(0) == EvolutionaryProperties.GAP_CHAR) {

				maximumPlaceableSite -= 1;
				maximumPlaceableSite += lengthDerived;
			}
		}
		return maximumPlaceableSite;
	}

//	/**
//	 * 这个方法相对于前者，它只区分是否全部是SLV，如果是那么就加速，否则还是用最原始的方式。
//	 * 
//	 * @param fromNodeList
//	 * @param toNodeList
//	 * @param currentNodeMutations
//	 * @param oldParentTarget2queryMutations
//	 * @param refGenome
//	 * @param stricEqual
//	 * @return
//	 */
//	public List<IMutation4Rec> inferMutationsFromTwoStateListsIndelRestorableAccelateByMutations(
//			List<StateAfterMutation> fromNodeList, List<StateAfterMutation> toNodeList,
//			List<IMutation4Rec> currentNodeMutations, List<IMutation4Rec> oldParentTarget2queryMutations,
//			String refGenome, boolean stricEqual) {
//		
//		if (currentNodeMutations == null || currentNodeMutations.isEmpty()) {
//			return oldParentTarget2queryMutations;
//		}
//		
//		if (isAllMutsAreSLV(currentNodeMutations, oldParentTarget2queryMutations)) {
//			Collections.sort(currentNodeMutations);
//			Collections.sort(oldParentTarget2queryMutations);
//			List<StateAfterMutation> novelFromStateList = new ArrayList<>();
//			for (IMutation4Rec iMutation4Rec : currentNodeMutations) {
//				String derivedState = iMutation4Rec.getDerivedState();
//				StateAfterMutation ss = new StateAfterMutation(derivedState.charAt(0),
//						iMutation4Rec.getPosition());
//				if (derivedState.length() > 1) {
//					ss.setInsertionState(derivedState.substring(1));
//				}
//				novelFromStateList.add(ss);
//			}
//			List<StateAfterMutation> novelToStateList = new ArrayList<>();
//			for (IMutation4Rec iMutation4Rec : oldParentTarget2queryMutations) {
//				String derivedState = iMutation4Rec.getDerivedState();
//				StateAfterMutation ss = new StateAfterMutation(derivedState.charAt(0),
//						iMutation4Rec.getPosition());
//				if (derivedState.length() > 1) {
//					ss.setInsertionState(derivedState.substring(1));
//				}
//				novelToStateList.add(ss);
//			}
//			
//			List<IMutation4Rec> ret = produceSiteDifferenceMutations(novelFromStateList, novelToStateList, refGenome,
//					stricEqual);
//			MutationOperator.mergeListOfMutationIndelRestorable(ret);
//			
//			return ret;
//		} else {
//			return inferMutationsWorkCode(fromNodeList, toNodeList, refGenome, stricEqual);
//		}
//		
//	}

	private boolean isAllMutsAreSLV(List<IMutation4Rec> currentNodeMutations,
			List<IMutation4Rec> oldParentTarget2queryMutations) {
		for (IMutation4Rec iMutation4Rec : currentNodeMutations) {
			MutationType judgeMutationType = recover.judgeMutationType(iMutation4Rec);
			if (judgeMutationType != MutationType.SNP) {
				return false;
			}
		}
		for (IMutation4Rec iMutation4Rec : oldParentTarget2queryMutations) {
			MutationType judgeMutationType = recover.judgeMutationType(iMutation4Rec);
			if (judgeMutationType != MutationType.SNP) {
				return false;
			}
		}
		return true;
	}

	private boolean obtainInferMutsInterval(List<IMutation4Rec> currentNodeMutations, boolean isFirstTime) {

		for (IMutation4Rec curr : currentNodeMutations) {
			int currPosition = curr.getPosition();

			int maximumPlaceableSite = currPosition;

			int lengthDerived = curr.getDerivedState().length();
			int lengthAncestral = curr.getAncestralState().length();

			if (lengthAncestral > 1) {
				// 注意，需要derived allele也是gap才行
				if (lengthDerived == 1 && curr.getDerivedState().charAt(0) == EvolutionaryProperties.GAP_CHAR) {
					maximumPlaceableSite -= 1;
					maximumPlaceableSite += lengthAncestral;
				}
			} else if (lengthDerived > 1) {
				// 例外，注意 A29768AACCCC 这不是一个插入。
				// 故要更加准确地判定一下
				if (lengthAncestral == 1 && curr.getAncestralState().charAt(0) == EvolutionaryProperties.GAP_CHAR) {

					maximumPlaceableSite -= 1;
					maximumPlaceableSite += lengthDerived;
				}
			}

			if (isFirstTime) {
				isFirstTime = false;
				if (currPosition < leftBound) {
					leftBound = currPosition;
				}
				// 第一次不能直接使用
				if (maximumPlaceableSite > rightBound) {
					rightBound = maximumPlaceableSite;
				}
			} else {
				if (currPosition < leftBound) {
					leftBound = currPosition;
				} else if (maximumPlaceableSite > rightBound) {
					rightBound = maximumPlaceableSite;
				}
			}

		}

		return isFirstTime;
	}

	private void reCalculateInferBound(List<StateAfterMutation> list) {
		Collections.sort(list);

		int key = leftBound;

		int low = 0;
		int listSize = list.size();
		int high = listSize - 1;

		int indexOfKey = -1;
		boolean hasFound = false;

		while (low <= high) {
			int mid = (low + high) >>> 1;
			StateAfterMutation midVal = list.get(mid);
			int cmp = Integer.compare(midVal.getPosition(), key);

			if (cmp < 0) {
				low = mid + 1;
			} else if (cmp > 0) {
				high = mid - 1;
			} else {
				// key found
				indexOfKey = mid;
				hasFound = true;
				break;
			}
		}

		if (hasFound && list.get(indexOfKey).getInsutePlaceState() == EvolutionaryProperties.GAP_CHAR) {
			// key found
			indexOfKey--;
			int currPos = key;
			while (indexOfKey >= 0) {
				StateAfterMutation previousState = list.get(indexOfKey);
				if (previousState.getInsutePlaceState() == EvolutionaryProperties.GAP_CHAR
						&& previousState.getPosition() == currPos - 1) {
					leftBound--;
					currPos = leftBound;
					indexOfKey--;
				} else {
					break;
				}
			}
		}

		// Change key to rightBound, low value still remains, while high value
		// re-initialize.
		high = listSize - 1;
		hasFound = false;
		key = rightBound;
		while (low <= high) {
			int mid = (low + high) >>> 1;
			StateAfterMutation midVal = list.get(mid);
			int cmp = Integer.compare(midVal.getPosition(), key);

			if (cmp < 0) {
				low = mid + 1;
			} else if (cmp > 0) {
				high = mid - 1;
			} else {
				// key found
				indexOfKey = mid;
				hasFound = true;
				break;
			}
		}

		if (hasFound && list.get(indexOfKey).getInsutePlaceState() == EvolutionaryProperties.GAP_CHAR) {
			// key found
			indexOfKey++;
			int currPos = key;
			while (indexOfKey < listSize) {
				StateAfterMutation nextState = list.get(indexOfKey);
				if (nextState.getInsutePlaceState() == EvolutionaryProperties.GAP_CHAR
						&& nextState.getPosition() == currPos + 1) {
					rightBound++;
					currPos = rightBound;
					indexOfKey++;
				} else {
					break;
				}
			}
		}
	}

	/**
	 * 记录碰到的特殊情况：
	 * 
	 * <pre>
	 * 发现有一条序列的累积突变是这样的：T22204TGAGCCAGAA，TGAGCCAGAA22204T，T22204TNNNNNNNNN，TGAGCCAGAA22204TGAGCCAAAA。
	 * 于是就出现解析异常，java.text.ParseException: Error happened: current StateAfterMutation's state is TNNNNNNNNN .
	 * While new added Mutation's ancester state is TGAGCCAGAA  Pos: 22204。所以我们需要在不同的情况下对模糊碱基有不同的处理方案。
	 * </pre>
	 * 
	 * @param from
	 * @param to
	 * @param refGenome
	 * @param stricEqual true: 那么 A -> N 也算作一个突变; false: 前面的例子不算突变。
	 * @return
	 */
	List<IMutation4Rec> inferMutationsWorkCodeIndelRestorable(List<StateAfterMutation> from,
			List<StateAfterMutation> to, String refGenome, boolean stricEqual) {

		Collections.sort(from);
		Collections.sort(to);
		List<IMutation4Rec> ret = produceSiteDifferenceMutations(from, to, refGenome, stricEqual);
		MutationOperator.mergeListOfMutation(ret);

		return ret;
	}

	// 下面是老的推断算法，用了两个HashMap，虽然过程通俗易懂，但是速度比较慢
//	public List<IMutation4Rec> inferMutationsWorkCode(List<StateAfterMutation> from, List<StateAfterMutation> to,
//			String refGenome, boolean stricEqual) {
//		List<IMutation4Rec> ret = new ArrayList<>();
//		
//		refGenome2queryState4pos2StateMap.clear();
//		
//		for (StateAfterMutation stateAfterMutation : from) {
//			refGenome2queryState4pos2StateMap.put(stateAfterMutation.getPosition(), stateAfterMutation);
//		}
//		
//		for (StateAfterMutation toState : to) {
//			
//			int position = toState.getPosition();
//			
//			StateAfterMutation fromState = refGenome2queryState4pos2StateMap.get(position);
//			if (fromState != null) {
//				// query 与target共有
//				// 相同的话什么都不做
//				if (!stateEquals(toState, fromState, stricEqual)) {
//					// 不同才做
//					ret.add(appendOneLocus(toState, fromState, refGenome));
//				}
//				
//				refGenome2queryState4pos2StateMap.remove(position);
//			} else {
//				// query 没有 target有
//				
//				StateAfterMutation queryStateAfterMutation = getStateSameAsReferenceGenome(refGenome, position);
//				
//				if (!stateEquals(toState, queryStateAfterMutation, stricEqual)) {
//					ret.add(appendOneLocus(toState, queryStateAfterMutation, refGenome));
//				}
//			}
//		}
//		
//		// query 有 而 target没有
//		for (Entry<Integer, StateAfterMutation> entry : refGenome2queryState4pos2StateMap.entrySet()) {
//			Integer integer = entry.getKey();
//			StateAfterMutation queryStateAfterMutation = entry.getValue();
//			StateAfterMutation targetStateAfterMutation = getStateSameAsReferenceGenome(refGenome, integer);
//			
//			if (!stateEquals(targetStateAfterMutation, queryStateAfterMutation, stricEqual)) {
//				ret.add(appendOneLocus(targetStateAfterMutation, queryStateAfterMutation, refGenome));
//			}
//		}
//		
//		// target to query mutations应该按照位置来排序。
//		Collections.sort(ret);
//		
//		MutationOperator.mergeListOfMutation(ret);
//		
//		return ret;
//	}

	/**
	 * 注意：这个方法产生的突变的对于indel还未进行merge。后面还需要调用MutationOperator.mergeListOfMutationIndelRestorable(ret)。
	 * 
	 * @param from
	 * @param to
	 * @param refGenome
	 * @param stricEqual
	 * @return
	 */
	List<IMutation4Rec> produceSiteDifferenceMutations(List<StateAfterMutation> from, List<StateAfterMutation> to,
			String refGenome, boolean stricEqual) {

		List<IMutation4Rec> ret = new ArrayList<>();

		Iterator<StateAfterMutation> fromIterator = from.iterator();
		Iterator<StateAfterMutation> toIterator = to.iterator();

		// 如果fromStatesList为空，则直接遍历toStatesList产生所有的位点特异性突变
		if (!fromIterator.hasNext()) {
			while (toIterator.hasNext()) {
				StateAfterMutation next = toIterator.next();
				StateAfterMutation genomeStateAtThisPosition = getStateSameAsReferenceGenome(refGenome,
						next.getPosition());
				IMutation4Rec mut = produceSiteSpecificMutation(next.getPosition(), genomeStateAtThisPosition, next,
						refGenome, stricEqual);
				if (mut != null) {
					ret.add(mut);
				}
			}

			return ret;
		}

		// 如果toStatesList为空，则直接遍历fromStatesList产生所有的位点特异性突变。
		if (!toIterator.hasNext()) {
			while (fromIterator.hasNext()) {
				StateAfterMutation next = fromIterator.next();
				StateAfterMutation genomeStateAtThisPosition = getStateSameAsReferenceGenome(refGenome,
						next.getPosition());
				IMutation4Rec mut = produceSiteSpecificMutation(next.getPosition(), next, genomeStateAtThisPosition,
						refGenome, stricEqual);
				if (mut != null) {
					ret.add(mut);
				}
			}
			return ret;
		}

		// fromStatesList和toStatesList没有一个为空的情况，通过双指针遍历生成突变列表
		StateAfterMutation toState = null;
		int currToPostion = -1;
		StateAfterMutation fromState = null;
		boolean lastToStateShouldHandle = false;
		boolean previousProcedureIs1dot3 = false;
		while (fromIterator.hasNext()) {
			lastToStateShouldHandle = false;
			// A(fromStateMoveProcess):
			fromState = fromIterator.next();
			int currFromPostion = fromState.getPosition();

			if (currToPostion < currFromPostion) {
				// 1
				// B(toStateMoveProcess):

				if (!toIterator.hasNext() && previousProcedureIs1dot3) {
					// 如果没有下一个则
					StateAfterMutation stateSameAsReferenceGenome = getStateSameAsReferenceGenome(refGenome,
							currToPostion);
					IMutation4Rec mut = produceSiteSpecificMutation(currToPostion, stateSameAsReferenceGenome, toState,
							refGenome, stricEqual);
					if (mut != null) {
						ret.add(mut);
					}
					previousProcedureIs1dot3 = false;
				}
				while (toIterator.hasNext()) {
					if (previousProcedureIs1dot3) {
						previousProcedureIs1dot3 = false;
					} else {
						toState = toIterator.next();
					}

					currToPostion = toState.getPosition();
					if (currToPostion < currFromPostion) {
						// 1.1
						StateAfterMutation stateSameAsReferenceGenome = getStateSameAsReferenceGenome(refGenome,
								currToPostion);
						IMutation4Rec mut = produceSiteSpecificMutation(currToPostion, stateSameAsReferenceGenome,
								toState, refGenome, stricEqual);
						if (mut != null) {
							ret.add(mut);
						}
						previousProcedureIs1dot3 = false;
					} else if (currToPostion == currFromPostion) {
						// 1.2
						IMutation4Rec mut = produceSiteSpecificMutation(currToPostion, fromState, toState, refGenome,
								stricEqual);
						if (mut != null) {
							ret.add(mut);
						}
						previousProcedureIs1dot3 = false;
						break;
					} else {
						// 1.3
						lastToStateShouldHandle = true;
						previousProcedureIs1dot3 = true;
						StateAfterMutation stateSameAsReferenceGenome = getStateSameAsReferenceGenome(refGenome,
								currFromPostion);
						IMutation4Rec mut = produceSiteSpecificMutation(currFromPostion, fromState,
								stateSameAsReferenceGenome, refGenome, stricEqual);
						if (mut != null) {
							ret.add(mut);
						}
						break;
					}
				}

				if (currToPostion < currFromPostion) {
					// 这说明toState列表已经空了
					StateAfterMutation stateSameAsReferenceGenome = getStateSameAsReferenceGenome(refGenome,
							currFromPostion);
					IMutation4Rec mut = produceSiteSpecificMutation(currFromPostion, fromState,
							stateSameAsReferenceGenome, refGenome, stricEqual);
					if (mut != null) {
						ret.add(mut);
					}
				}
			} else if (currToPostion == currFromPostion) {
				// 2
				IMutation4Rec mut = produceSiteSpecificMutation(currToPostion, fromState, toState, refGenome,
						stricEqual);
				if (mut != null) {
					ret.add(mut);
				}
				previousProcedureIs1dot3 = false;
			} else {
				// 3
				StateAfterMutation stateSameAsReferenceGenome = getStateSameAsReferenceGenome(refGenome,
						currFromPostion);
				IMutation4Rec mut = produceSiteSpecificMutation(currFromPostion, fromState, stateSameAsReferenceGenome,
						refGenome, stricEqual);
				if (mut != null) {
					ret.add(mut);
				}
				lastToStateShouldHandle = true;
				previousProcedureIs1dot3 = true;
			}

		}

		if (lastToStateShouldHandle) {
			StateAfterMutation toEndState = toState;
			currToPostion = toEndState.getPosition();
			StateAfterMutation stateSameAsReferenceGenome = getStateSameAsReferenceGenome(refGenome, currToPostion);
			IMutation4Rec mut = produceSiteSpecificMutation(currToPostion, stateSameAsReferenceGenome, toEndState,
					refGenome, stricEqual);
			if (mut != null) {
				ret.add(mut);
			}
		}
		// 如果from空了
		while (toIterator.hasNext()) {
			StateAfterMutation toEndState = toIterator.next();
			currToPostion = toEndState.getPosition();
			StateAfterMutation stateSameAsReferenceGenome = getStateSameAsReferenceGenome(refGenome, currToPostion);
			IMutation4Rec mut = produceSiteSpecificMutation(currToPostion, stateSameAsReferenceGenome, toEndState,
					refGenome, stricEqual);
			if (mut != null) {
				ret.add(mut);
			}
		}

		return ret;
	}

	private IMutation4Rec produceSiteSpecificMutation(int position, StateAfterMutation from, StateAfterMutation to,
			String refGenome, boolean stricEqual) {

		if (stateEquals(from, to, stricEqual)) {
			return null;
		}
		IMutation4Rec mutation = new Mutation0302(position, from.getStringOfOneStateAfterMutation(),
				to.getStringOfOneStateAfterMutation());

		return mutation;
	}

	public StateAfterMutation getStateSameAsReferenceGenome(String refGenome, int position) {
		StateAfterMutation stateAfterMutation = cacheOfStatesSameWithReferenceGenome.get(position);
		if (stateAfterMutation == null) {
			stateAfterMutation = new StateAfterMutation(refGenome.charAt(position - 1), position);
			cacheOfStatesSameWithReferenceGenome.put(position, stateAfterMutation);
		}
		return stateAfterMutation;
	}

	/**
	 * 
	 * Note: The format is target position query.
	 * 
	 * @title appendOneLocus
	 * @createdDate 2020-12-15 09:25
	 * @lastModifiedDate 2020-12-15 09:25
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param query
	 * @param target
	 * @param refGenome
	 * @return IMutation4Rec
	 */
	public static IMutation4Rec appendOneLocus(StateAfterMutation query, StateAfterMutation target, String refGenome) {

		IMutation4Rec mutation = null;
		if (query == null) {
			if (target == null) {
				// 不会发生

			} else {
				int position = target.getPosition();
				mutation = new Mutation0302(position, target.getStringOfOneStateAfterMutation(),
						String.valueOf(refGenome.charAt(position - 1)));
			}
		} else {
			if (target == null) {
				int position = query.getPosition();
				mutation = new Mutation0302(position, String.valueOf(refGenome.charAt(position - 1)),
						query.getStringOfOneStateAfterMutation());
			} else {
				int position = query.getPosition();
				mutation = new Mutation0302(position, target.getStringOfOneStateAfterMutation(),
						query.getStringOfOneStateAfterMutation());
			}
		}

		return mutation;

	}

	private static boolean stateEquals(StateAfterMutation s1, StateAfterMutation s2, boolean strict) {
		if (strict) {
			return Objects.equals(s1.getStringOfOneStateAfterMutation(), s2.getStringOfOneStateAfterMutation());
		} else {
			return s1.fuzzyEquals(s2);
		}
	}

}
