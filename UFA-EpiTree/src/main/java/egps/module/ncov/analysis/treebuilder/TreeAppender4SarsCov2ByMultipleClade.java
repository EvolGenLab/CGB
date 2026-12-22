package egps.module.ncov.analysis.treebuilder;

import static java.util.logging.Level.WARNING;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 
 * 通过比较树上所有size比较大的内节点和query的距离，确定搜索范围
 * 
 * @title TreeAppender4SarsCov2ByMultipleClade
 * @createdDate 2024-07-17 15:24
 * @lastModifiedDate 2024-07-17 15:24
 * @author yjn,zjw
 * @since 1.7
 *
 */
public class TreeAppender4SarsCov2ByMultipleClade extends TreeAppender4SarsCov2ByTracingInputAcc {

	private List<Node4AppendTree> backboneNodes = new ArrayList<>();	
	private static Logger log = Logger.getLogger(TreeAppender4SarsCov2ByMultipleClade.class.getName());
	private MutableInt calculateMismatchTimes = new MutableInt();
	// 寻找符合条件的representative node的size要大于5000
	protected static int representativeNodeSizeThreshold = 5000;
	// 分割searchClade时，如果size小于5000，就不再需要分割
	private static int splitedNodeSizeThreshold = 5000;	
	// 寻找符合条件的侧分枝时，向上遍历的半径
	private static int radius = 30;
	// 寻找符合条件的侧分枝时，向下遍历的步数
	private static int totalNumberOfSteps = 4;
	// 寻找符合条件的侧分枝时，向下遍历的步长
	private static int stepLength = 1;
	// 判断是否需要重新计算backboneNodes
	private boolean reinitializeMainClade = false;
	/**
	 * <p>
	 * Title: importSarsCov2Data
	 * </p>
	 * <p>
	 * Description: 比父类多了一个划分clade的步骤
	 * </p>
	 * 
	 * @throws Exception
	 * @see egps.module.ncov.analysis.treebuilder.TreeAppenderDefaultImp#importSarsCov2Data()
	 *
	 */
	@Override
	protected void importSarsCov2Data() throws Exception {
		// 当其中一个线程报错，整个程序停止运行
		Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
			data.setRootNode(imutableWholeRoot);
			File outMainFile = new File("mainDataFile_err.txt");
			File outAccFile = new File("accessionNumbers_err.txt");
			try {
				IOEncapsulator.exportRootNode2standardV2(data, outMainFile, outAccFile);
			} catch (IOException | ParseException e1) {
				e1.printStackTrace();
			}
			throwable.printStackTrace();			
			System.exit(1); // 停止程序
		});
		
		super.importSarsCov2Data();
		// =======获取mainClade=======
		initializeMainClade();

	}

	/**
	 * 
	 * <p>
	 * Title: search4bestPlace2Appending
	 * </p>
	 * <p>
	 * Description: 找到 距离较近的clades 然后在这些clades范围内搜索最佳添加位置。
	 * 
	 * </p>
	 * 
	 * @param innerVirusNode
	 * @param refGenome2queryListOfMutations
	 * @param queryStates
	 * @param queryDate
	 * @param country
	 * @param region
	 * @param statesDissector
	 * @return
	 * @see egps.module.ncov.analysis.treebuilder.TreeAppenderDefaultImp#search4bestPlace2Appending(egps.module.ncov.analysis.treebuilder.Node4AppendTree,
	 *      java.util.List, java.util.List, java.time.LocalDate, java.lang.String,
	 *      java.lang.String, egps.module.ncov.model.mutation.StatesDissector)
	 *
	 */
	protected RecordOfMinMismatchPair search4bestPlace2Appending(Node4AppendTree innerVirusNode,
			List<IMutation4Rec> refGenome2queryListOfMutations, List<StateAfterMutation> queryStates,
			Node4AppendTree query, StatesDissector statesDissector) {

		getCandidates4BestPlace(innerVirusNode, refGenome2queryListOfMutations, queryStates, query, statesDissector);

		RecordOfMinMismatchPair bestPlace = TreeAppenderHelper.screenBestPlaceFromCandidates(bestPlaceToAppendHandler,
				TreeBuilderParameter.getTheDaysNeeded4theNumberOfMuts(), query);
		return bestPlace;
	}

	/**
	 * 因为TreeAppender4SpatiotemporalImportanceTestor中重写了search4bestPlace2Appending，但是只需要将
	 * screenBestPlaceFromCandidates改为screenBestPlaceFromCandidates4SpatiotemporalImportanceTestor，
	 * 所以我就将前面的给提取出来了。
	 * @param innerVirusNode
	 * @param refGenome2queryListOfMutations
	 * @param queryStates
	 * @param query
	 * @param statesDissector
	 */
	protected void getCandidates4BestPlace(Node4AppendTree innerVirusNode,
			List<IMutation4Rec> refGenome2queryListOfMutations, List<StateAfterMutation> queryStates,
			Node4AppendTree query, StatesDissector statesDissector) {

		if (reinitializeMainClade) {
			backboneNodes.clear();
			// 新生成的节点没有赋值size属性, 在某一轮成为node of
			// interest，那么那一轮就是<5000，不会初始化backbone,然后当轮摘掉了一个backbone,
			// 就会出现backbone不在树上的问题，所以必须及时更新size
			EvolNodeUtil.initializeSize(currentAppendingRoot);
			initializeMainClade();
			log.log(Level.INFO, "Initialize main clade!");
			reinitializeMainClade = false;
		}

		int minMismatch = Integer.MAX_VALUE;
		// 记录所有representativeNode的点和query的mismatch
		Map<Node4AppendTree, Integer> backboneNodes2queryMismatchMap = new HashMap<Node4AppendTree, Integer>();

		Map<Node4AppendTree, List<IMutation4Rec>> backboneNodes2queryMuts = new HashMap<>();
		backboneNodes2queryMuts.put(currentAppendingRoot, refGenome2queryListOfMutations);
		for (Node4AppendTree c : backboneNodes) {

			if (c.equals(currentAppendingRoot)) {
				int num = refGenome2queryListOfMutations.size();
				backboneNodes2queryMismatchMap.put(c, num);
				if (num < minMismatch) {
					minMismatch = num;
				}
				continue;
			}

			Optional<Node4AppendTree> parentOptional = EvolNodeUtil.getParent(c);
			Node4AppendTree parent = null;
			if (parentOptional.isPresent()) {
				parent = parentOptional.get();
			} else {
				System.err.println("Backbone is detached from the tree and CGBID is as follows:");
				System.err.println(c.getCGBID());
			}
			
			while (parent.getMutations().size() == 0 && !parent.equals(currentAppendingRoot)) {
				parent = EvolNodeUtil.getParent(parent).get();
			}

			List<IMutation4Rec> currentNodeMuts = c.getMutations();
			List<IMutation4Rec> parent2queryMuts = null;
			if (backboneNodes2queryMuts.containsKey(parent)) {
				parent2queryMuts = backboneNodes2queryMuts.get(parent);
			} else {
				parent2queryMuts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						parent.getListOfStateAfterMutations(), queryStates, refGenomeSequence);
			}

			Pair<Integer, List<IMutation4Rec>> pair = getNumberOfQuery2nodeMutsAccelerated(parent2queryMuts,
					currentNodeMuts, queryStates, c, true);
			List<IMutation4Rec> currentNode2queryMuts = pair.getRight();
			backboneNodes2queryMuts.put(c, currentNode2queryMuts);
			int num = pair.getLeft();
			
			backboneNodes2queryMismatchMap.put(c, num);
			if (num < minMismatch) {
				minMismatch = num;
			}
		}
		backboneNodes2queryMuts.clear();
		
		// 获取mismatch<=minMismatch+TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE的searchCaldes
		HashSet<Node4AppendTree> representiveClades = new HashSet<>();
		for (Map.Entry<Node4AppendTree, Integer> entry : backboneNodes2queryMismatchMap.entrySet()) {
			int node2QueryMismatch = entry.getValue();
			Node4AppendTree node = entry.getKey();

			if (node2QueryMismatch <= minMismatch + TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE) {
				boolean hasAncestorInSearchCandidate = false;
				List<Node4AppendTree> descendantsInCandidates = new ArrayList<>();
				for (Node4AppendTree s : representiveClades) {
					// 看已有candidate里是否有他的后代，有的话需要移除
					if (EvolNodeUtil.isExtensionRelationship(node, s) != -1) {
						descendantsInCandidates.add(s);
					}

					if (EvolNodeUtil.isExtensionRelationship(s, node) != -1) {
						// s是node的祖先
						hasAncestorInSearchCandidate = true;
					}
				}

				representiveClades.removeAll(descendantsInCandidates);
				if (!hasAncestorInSearchCandidate) {
					// 没有祖先节点已经是candidate了，那么将该节点设置为搜索节点
					representiveClades.add(node);

				}
			}
		}

		log.log(Level.INFO, "Representive clades:{0}", representiveClades);

		if (whetherSearchLateralBranch) {
			log.log(Level.INFO, "Search lateral branch.");
			/**
			 * 为了使添加序列时搜寻更精确，添加了搜索侧分枝，但是李老师说没必要，所以暂时没加
			 */
			calculateMismatchTimes.setValue(0);
			// 以searchClade为圆心，以一定的半径将范围扩大，搜索侧分枝是否满足
			// mismatch<=minMismatch+TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE
			HashSet<Node4AppendTree> searchLateralBranch = getLateralBranch4search(representiveClades, minMismatch,
					query, queryStates);
			log.log(Level.INFO, "Number of nodes calculated mismatch when searching for Siblings:{0}",
					calculateMismatchTimes.getValue());
			representiveClades.addAll(searchLateralBranch);
		}

		// bestPlaceToAppendHandler.clear();//在getBestTracingResult已经clear过了
		// 搜索所有candidateClades
		if (whetherMultiT4multiClades) {
			log.log(Level.INFO, "Search representive clades in multiple threads.");
			HashSet<Node4AppendTree> splitedSearchClades = new HashSet<>();
			// 这里面存储的是已经计算过与query之间的突变的节点
			HashMap<Node4AppendTree, List<IMutation4Rec>> calculatedNode2queryMuts = new HashMap<>();
			getSplitedSearchClades(calculatedNode2queryMuts, representiveClades, splitedSearchClades,
					refGenome2queryListOfMutations, queryStates, statesDissector);
			if (splitedSearchClades.size() == 1) {
				searchMultipleClade(splitedSearchClades, queryStates, refGenome2queryListOfMutations, statesDissector);
			} else {
				searchMultipleCladeWithMultipleThreads(calculatedNode2queryMuts, splitedSearchClades, queryStates,
						refGenome2queryListOfMutations, statesDissector);
			}
			splitedSearchClades.clear();
		} else {
			log.log(Level.INFO, "Search representive clades in single thread.");
			searchMultipleClade(representiveClades, queryStates, refGenome2queryListOfMutations, statesDissector);
		}

		printRecordOfMinMismatchPair();
	}

	/**
	 * 
	 * @ClassName: NodeSizeComparator
	 * @Description: 根据node的size从大到小进行排序
	 * @author zjw
	 * @date 2024-09-06 03:11:13
	 */
	private class NodeSizeComparator implements Comparator<Node4AppendTree> {
	    @Override
	    public int compare(Node4AppendTree node1, Node4AppendTree node2) {
	        return Integer.compare(node2.getSize(), node1.getSize());
	    }
	}
	
	/**
	 * 
	 * @MethodName: getSplitedSearchClades
	 * @Description: 对SearchClades进行分割，得到最终的SplitedSearchClades
	 * @author zjw
	 * @param calculatedNode2queryMuts
	 * @param searchCladesSet
	 * @param splitedSearchClades
	 * @param refGenome2queryListOfMutations
	 * @param queryStates
	 * @param statesDissector void
	 * @date 2024-09-06 03:11:49
	 */
	private void getSplitedSearchClades(HashMap<Node4AppendTree, List<IMutation4Rec>> calculatedNode2queryMuts,
			HashSet<Node4AppendTree> searchCladesSet, HashSet<Node4AppendTree> splitedSearchClades,
			List<IMutation4Rec> refGenome2queryListOfMutations, List<StateAfterMutation> queryStates,
			StatesDissector statesDissector) {

		for (Node4AppendTree node : searchCladesSet) {
			if (node.getSize() < splitedNodeSizeThreshold) {
				splitedSearchClades.add(node);
			} else {
				if (node.equals(currentAppendingRoot)) {
					iterateSearch4getSplitedSearchClades(currentAppendingRoot, queryStates, 1000000,
							refGenome2queryListOfMutations, statesDissector, bestPlaceToAppendHandler,
							splitedSearchClades, calculatedNode2queryMuts);
				} else {

					Node4AppendTree parentOfStartNode = EvolNodeUtil.getParent(node).get();
					List<IMutation4Rec> parentOfStartNode2queryMutations = statesDissector
							.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
									parentOfStartNode.getListOfStateAfterMutations(), queryStates, refGenomeSequence);
					iterateSearch4getSplitedSearchClades(node, queryStates, 1000000, parentOfStartNode2queryMutations,
							statesDissector, bestPlaceToAppendHandler, splitedSearchClades, calculatedNode2queryMuts);
				}
			}
		}

	}
	
	protected void iterateSearch4getSplitedSearchClades(Node4AppendTree currNode,
			List<StateAfterMutation> refGenome2queryState4pos2StateMap, int lineageMin,
			List<IMutation4Rec> parentTarget2queryMutationsStrict, StatesDissector statesDissector,
			BestPlaceToAppendHandler handler, HashSet<Node4AppendTree> splitedSearchClades,
			HashMap<Node4AppendTree, List<IMutation4Rec>> calculatedNode2queryMuts) {

		if(currNode.getSize() < splitedNodeSizeThreshold) {
			splitedSearchClades.add(currNode);				
			return;
		}
		
		while (currNode == null || currNode.getListOfStateAfterMutations() == null) {
			// 多线程调用的时候，上面的两者有可能为null，所以这里空循环一下直到不为 null。
			log.log(WARNING,
					"This is {0} when we search for the nodes with min mismatch, wait for the currNode and list state to be non-null.",
					currNode.getCGBID());
		}

		TwoTuple<Integer, List<IMutation4Rec>> twoTuple = search4nodesWithMinmunMismatch(currNode, refGenome2queryState4pos2StateMap,
				parentTarget2queryMutationsStrict, statesDissector, handler);
		int currMismatch = twoTuple.first;
		List<IMutation4Rec> candidate2queryMutsStrict = twoTuple.second;
		calculatedNode2queryMuts.put(currNode, candidate2queryMutsStrict);
		
		// 注意不要忘记更新这个谱系最小的错配数
		if (currMismatch < lineageMin) {
			lineageMin = currMismatch;
		}
		
		int childCount = currNode.getChildCount();
		if (childCount > 0) {
			if (whetherSearchAccelerate) {
				int numOfAlien = currMismatch - lineageMin;
				if (numOfAlien > TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE) {
					return;
				}
			}
			
			for (int i = 0; i < childCount; i++) {
				Node4AppendTree child = (Node4AppendTree) currNode.getChildAt(i);
				iterateSearch4getSplitedSearchClades(child, refGenome2queryState4pos2StateMap, lineageMin,
						candidate2queryMutsStrict, statesDissector, handler, splitedSearchClades, calculatedNode2queryMuts);
			}
		}
	}
	
	/**
	 * 
	 * @MethodName: searchMultipleClade
	 * @Description: 对最终的searchClade进行遍历，搜索query的最佳添加位置。
	 * @author zjw
	 * @param searchCladesSet
	 * @param queryStates
	 * @param refGenome2queryListOfMutations
	 * @param statesDissector void
	 * @date 2024-09-06 03:12:51
	 */
	private void searchMultipleClade(HashSet<Node4AppendTree> searchCladesSet, List<StateAfterMutation> queryStates,
			List<IMutation4Rec> refGenome2queryListOfMutations, StatesDissector statesDissector) {

		for (Node4AppendTree searchNode : searchCladesSet) {
			log.log(Level.FINE, "We search with clade {0}.", searchNode.getCGBID());
			if (searchNode.equals(currentAppendingRoot)) {
				iterateSearch4nodesWithMinmunMismatch(currentAppendingRoot, queryStates, 1000000,
						refGenome2queryListOfMutations, statesDissector, bestPlaceToAppendHandler);
			} else {

				Node4AppendTree parentOfStartNode = EvolNodeUtil.getParent(searchNode).get();
				List<IMutation4Rec> parentOfStartNode2queryMutations = statesDissector
						.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
								parentOfStartNode.getListOfStateAfterMutations(), queryStates, refGenomeSequence);
				iterateSearch4nodesWithMinmunMismatch(searchNode, queryStates, 1000000,
						parentOfStartNode2queryMutations, statesDissector, bestPlaceToAppendHandler);
			}
		}

	}
	
	/**
	 * 
	 * @MethodName: searchMultipleCladeWithMultipleThreads
	 * @Description: 和searchMultipleClade一样，只不过是多线程
	 * @author zjw
	 * @param calculatedNode2queryMuts
	 * @param searchCladesSet
	 * @param queryStates
	 * @param refGenome2queryListOfMutations
	 * @param statesDissector void
	 * @date 2024-09-06 03:14:38
	 */
	private void searchMultipleCladeWithMultipleThreads(
			HashMap<Node4AppendTree, List<IMutation4Rec>> calculatedNode2queryMuts,
			HashSet<Node4AppendTree> searchCladesSet, List<StateAfterMutation> queryStates,
			List<IMutation4Rec> refGenome2queryListOfMutations, StatesDissector statesDissector) {

		// 根据clade的size进行排序
		List<Node4AppendTree> sortedSearchClades = new ArrayList<>(searchCladesSet);
		Collections.sort(sortedSearchClades, new NodeSizeComparator());

		int searchCladeCounts = sortedSearchClades.size();
		log.log(Level.INFO, "The size of main clades list is {0}.", searchCladeCounts);
		BestPlaceToAppendHandler[] handlers = new BestPlaceToAppendHandler[searchCladeCounts];
		for (int i = 0; i < searchCladeCounts; i++) {
			handlers[i] = new BestPlaceToAppendHandler(K_NUMBER_OF_ELEMENT_TO_KEEP);
		}
		
		CountDownLatch latch = new CountDownLatch(searchCladeCounts);		
		List<StateAfterMutation> queryStates4MultipleSearch = new CopyOnWriteArrayList<>(queryStates);
		int numOfSearchClade = 0;
		for (Node4AppendTree searchNode : sortedSearchClades) {
			//log.log(Level.FINE, "We search with clade {0}.", searchNode.getCGBID());
			BestPlaceToAppendHandler oneThreadHandler = handlers[numOfSearchClade];
			Runnable thread = () -> {
				if (searchNode.equals(currentAppendingRoot)) {					
					iterateSearch4nodesWithMinmunMismatch(currentAppendingRoot, queryStates4MultipleSearch, 1000000,
							refGenome2queryListOfMutations, statesDissector, oneThreadHandler);
				} else {
					Node4AppendTree parentOfStartNode = EvolNodeUtil.getParent(searchNode).get();
					List<StateAfterMutation> parentStates = new ArrayList<>(
							parentOfStartNode.getListOfStateAfterMutations());
					List<IMutation4Rec> parentOfStartNode2queryMutations = new ArrayList<>();
					if(calculatedNode2queryMuts.containsKey(parentOfStartNode)) {
						parentOfStartNode2queryMutations = calculatedNode2queryMuts.get(parentOfStartNode);
					}else {
						parentOfStartNode2queryMutations = statesDissector
								.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(parentStates,
										queryStates4MultipleSearch, refGenomeSequence);
					}
					iterateSearch4nodesWithMinmunMismatch(searchNode, queryStates4MultipleSearch, 1000000,
							parentOfStartNode2queryMutations, statesDissector, oneThreadHandler);
				}
				latch.countDown();
			};
			executor.execute(thread);
			numOfSearchClade++;
		}
		
		// 等待多线程的每个线程运行完毕
		try {
			latch.await();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}

		for (int i = 0; i < searchCladeCounts; i++) {
			BestPlaceToAppendHandler oneThreadHandler = handlers[i];
			List<RecordOfMinMismatchPair>[] topElement2record = oneThreadHandler.getTopElement2record();
			for (int j = 0; j < topElement2record.length; j++) {
				List<RecordOfMinMismatchPair> records = topElement2record[j];
				for (RecordOfMinMismatchPair record : records) {
					bestPlaceToAppendHandler.addOneEntery(record);
				}
			}
		}

	}
	
	/**
	 * 
	 * @MethodName: getNumberOfQuery2nodeMuts
	 * @Description: 计算mismatch时都是通过状态推断的突变
	 * @author zjw
	 * @param queryStates
	 * @param mainClade
	 * @param whetherGetSplitedMuts
	 * @return int
	 * @date 2024-08-30 01:56:58
	 */
	private int getNumberOfQuery2nodeMuts(List<StateAfterMutation> queryStates, Node4AppendTree mainClade,
			Boolean whetherGetSplitedMuts) {

		List<StateAfterMutation> mainCladeStates = mainClade.getListOfStateAfterMutations();
		List<IMutation4Rec> mutations = globalStatesDissector.inferMutationsOfTwoListsOfStateAfterMutations(
				mainCladeStates, queryStates, wholeGenomeRecover.getRefGenomeSequence());

		int splitedMismatch = Integer.MAX_VALUE;
		if (whetherGetSplitedMuts) {
			if (!mainClade.equals(currentAppendingRoot)) {
				Node4AppendTree parentOfMainClade = EvolNodeUtil.getParent(mainClade).get();
				List<IMutation4Rec> parent2queryMuts = globalStatesDissector
						.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
								parentOfMainClade.getListOfStateAfterMutations(), queryStates,
								wholeGenomeRecover.getRefGenomeSequence());
				splitedMismatch = getNumberOfQuery2nodeSplitedMuts(parent2queryMuts, mainClade.getMutations());
			}

			if (splitedMismatch < mutations.size()) {
				return splitedMismatch;
			} else {
				return mutations.size();
			}

		} else {
			return mutations.size();
		}
	}

	/**
	 * 
	 * @MethodName: getNumberOfQuery2nodeMutsAccelerated
	 * @Description: 对于两个突变列表全部是严格的snp时，在计算mismatch时只通过两个突变列表进行突变的推断
	 * @author zjw
	 * @param parent2queryMuts
	 * @param currentNodeMuts
	 * @param queryStates
	 * @param currentNode
	 * @param whtherCalculateSplitedMuts
	 * @return Pair<Integer,List<IMutation4Rec>>
	 * @date 2024-08-30 02:04:27
	 */
	private Pair<Integer, List<IMutation4Rec>> getNumberOfQuery2nodeMutsAccelerated(
			List<IMutation4Rec> parent2queryMuts, List<IMutation4Rec> currentNodeMuts,
			List<StateAfterMutation> queryStates, Node4AppendTree currentNode, Boolean whtherCalculateSplitedMuts) {

		List<IMutation4Rec> currentNode2queryMuts = new ArrayList<>();
		if (MutationOperator.isAllMutsAreSNPStrictly(parent2queryMuts, true)
				&& MutationOperator.isAllMutsAreSNPStrictly(currentNodeMuts, true)) {
			// 如果全部是SNP，直接通过P->Q和P->C突变列表推断C->Q
			currentNode2queryMuts = globalStatesDissector.inferMutationsOfTwoListsOfMutsAreSNPStrictly(parent2queryMuts,
					currentNodeMuts);
		} else {
			currentNode2queryMuts = globalStatesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
					currentNode.getListOfStateAfterMutations(), queryStates, refGenomeSequence);
		}
		int currentNode2queryMismatch = MutationOperator.getMutationsCountWithoutAmbiguousBase(currentNode2queryMuts);
		int mismatch = currentNode2queryMismatch;

		if (whtherCalculateSplitedMuts) {
			int splitedMismatch = getNumberOfQuery2nodeSplitedMuts(parent2queryMuts, currentNodeMuts);
			if (splitedMismatch < mismatch) {
				mismatch = splitedMismatch;
			}
		}

		return Pair.of(mismatch, currentNode2queryMuts);
	}
	
	/**
	 * 
	 * @MethodName: getNumberOfQuery2nodeSplitedMuts
	 * @Description: 用于计算query是否会以裂开的形式加在node上的mismatch。如果不存在裂开的情况，会return int的最大值
	 * @author zjw
	 * @param parent2queryMuts
	 * @param currentNodeMuts
	 * @return int
	 * @date 2024-08-30 02:06:43
	 */
	private int getNumberOfQuery2nodeSplitedMuts(List<IMutation4Rec> parent2queryMuts,
			List<IMutation4Rec> currentNodeMuts) {

		Pair<List<IMutation4Rec>, List<IMutation4Rec>> intersectionAndComplement = TreeAppenderHelper
				.getIntersectionAndComplement(parent2queryMuts, currentNodeMuts);
		if (intersectionAndComplement.getLeft().size() > 0) {
			int ancestor2queryMutsSize = MutationOperator
					.getMutationsCountWithoutAmbiguousBase(intersectionAndComplement.getRight());
			return ancestor2queryMutsSize;
		} else {
			return Integer.MAX_VALUE;
		}

	}
	
	/**
	 * 
	 * @MethodName: getSearchSiblings
	 * @Description: 以searchClade为圆心，以一定的半径将范围扩大，搜索侧分枝
	 * 是否满足mismatch<=minMismatch+TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE
	 * @author zjw
	 * @param representiveClades
	 * @param minMismatch
	 * @param query
	 * @param queryStates
	 * @return HashSet<Node4AppendTree>
	 * @date 2024-08-30 02:10:19
	 */
	private HashSet<Node4AppendTree> getLateralBranch4search(HashSet<Node4AppendTree> representiveClades, int minMismatch,
			Node4AppendTree query, List<StateAfterMutation> queryStates) {
		EvolNodeUtil.initializeDoubleVariable(currentAppendingRoot);

		HashSet<Node4AppendTree> searchLateralBranch = new HashSet<>();
		HashSet<Node4AppendTree> representiveCladeNeedToRemove = new HashSet<>();
		for (Node4AppendTree representiveNode : representiveClades) {
			List<Node4AppendTree> ancestors = getParentInRadiusAndSelf(representiveNode, radius);
			for (Node4AppendTree ancestor : ancestors) {

				List<Node4AppendTree> lateralBranchs = EvolNodeUtil.getSibling(ancestor);

				for (Node4AppendTree s : lateralBranchs) {

					if (representiveClades.contains(s) || searchLateralBranch.contains(s)) {
						continue;
					}

					int currentStep = 1;
					Node4AppendTree parentOfs = EvolNodeUtil.getParent(s).get();
					List<IMutation4Rec> parentOfs2queryMuts = globalStatesDissector
							.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
									parentOfs.getListOfStateAfterMutations(), queryStates,
									wholeGenomeRecover.getRefGenomeSequence());
					List<IMutation4Rec> accumulateIntervalMut = new ArrayList<>();
					iterateMutInterval(s, currentStep, accumulateIntervalMut, parentOfs2queryMuts, searchLateralBranch,
							representiveCladeNeedToRemove, representiveClades, minMismatch, s, queryStates);
				}
			}
		}

		representiveClades.removeAll(representiveCladeNeedToRemove);
		return searchLateralBranch;
	}
	
	/**
	 * 
	 * @MethodName: iterateMutInterval
	 * @Description: 向下遍历每一个侧分枝是否需要添加到candidateClades
	 * @author zjw,yjn
	 * @param node
	 * @param currentStep
	 * @param accumulateIntervalMut
	 * @param ancestor2queryMuts
	 * @param searchLateralBranch
	 * @param representiveCladeNeedToRemove
	 * @param representiveClades
	 * @param minMismatch
	 * @param lateralBranch
	 * @param queryStates
	 * @return boolean
	 * @date 2024-08-30 02:13:18
	 */
	private boolean iterateMutInterval(Node4AppendTree node, int currentStep, List<IMutation4Rec> accumulateIntervalMut,
			List<IMutation4Rec> ancestor2queryMuts, HashSet<Node4AppendTree> searchLateralBranch,
			HashSet<Node4AppendTree> representiveCladeNeedToRemove, HashSet<Node4AppendTree> representiveClades,
			int minMismatch, Node4AppendTree lateralBranch, List<StateAfterMutation> queryStates) {

		List<IMutation4Rec> currentNodeAccMuts = new ArrayList<>();
		currentNodeAccMuts.addAll(accumulateIntervalMut);
		currentNodeAccMuts.addAll(node.getMutations());
//		if (accumulateIntervalMut.size() >= currentStep * stepLength ||
//		node.getChildCount() == 0) {
		if (currentNodeAccMuts.size() >= currentStep * stepLength) {
			currentStep += 1;

			if (node.getDoubleVariable() != -1) {
				// 只有没有与query计算过mismatch的节点才需要计算
				Pair<Integer, List<IMutation4Rec>> pair = getNumberOfQuery2nodeMutsAccelerated(ancestor2queryMuts,
						currentNodeAccMuts, queryStates, node, false);
				ancestor2queryMuts = pair.getRight();
				int num = pair.getLeft();
				// 将与query计算过mismatch的节点的DoubleVariable赋值为-1，打上标签，下次就不需要再次计算
				node.setDoubleVariable(-1);
				calculateMismatchTimes.increment();
				if (num < minMismatch) {
					minMismatch = num;
					whetherAddNode4search(searchLateralBranch, representiveClades, lateralBranch,
							representiveCladeNeedToRemove);
					return true;
				} else if (num <= minMismatch + TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE) {
					whetherAddNode4search(searchLateralBranch, representiveClades, lateralBranch,
							representiveCladeNeedToRemove);
					return true;
				}
			}

			currentNodeAccMuts.clear();
		}

		if (currentStep > totalNumberOfSteps) {
			return false;
		}

		List<Node4AppendTree> children = EvolNodeUtil.getChildren(node);
		for (Node4AppendTree c : children) {
			if (iterateMutInterval(c, currentStep, currentNodeAccMuts, ancestor2queryMuts, searchLateralBranch,
					representiveCladeNeedToRemove, representiveClades, minMismatch, lateralBranch, queryStates)) {
				return true;
			}
		}

		return false;
	}
	
	/**
	 * 
	 * @MethodName: whetherAddNode4search
	 * @Description: 查看需要新加到candidateClades的节点，是否和已在candidateClades的节点有继承关系
	 * @author zjw
	 * @param searchLateralBranch
	 * @param representiveClades
	 * @param lateralBranch
	 * @param representiveCladeNeedToRemove void
	 * @date 2024-08-30 02:13:55
	 */
	private void whetherAddNode4search(HashSet<Node4AppendTree> searchLateralBranch,
			HashSet<Node4AppendTree> representiveClades, Node4AppendTree lateralBranch,
			HashSet<Node4AppendTree> representiveCladeNeedToRemove) {

		Boolean whetherToAdd = true;
		Iterator<Node4AppendTree> iterator = searchLateralBranch.iterator();
		while (iterator.hasNext()) {
			Node4AppendTree clade = iterator.next();
			if (EvolNodeUtil.isExtensionRelationship(lateralBranch, clade) != -1) {
				iterator.remove();
			}
			if (EvolNodeUtil.isExtensionRelationship(clade, lateralBranch) != -1) {
				whetherToAdd = false;
				break;
			}
		}

		Iterator<Node4AppendTree> iterator2 = representiveClades.iterator();
		while (iterator2.hasNext()) {
			Node4AppendTree clade = iterator2.next();
			if (EvolNodeUtil.isExtensionRelationship(lateralBranch, clade) != -1) {
				// 如果最初的searchClade是当前的节点的子代，就需要最后将这个searchClade从candidateClades移除
				representiveCladeNeedToRemove.add(clade);
			}
			if (EvolNodeUtil.isExtensionRelationship(clade, lateralBranch) != -1) {
				whetherToAdd = false;
				break;
			}
		}

		if (whetherToAdd) {
			searchLateralBranch.add(lateralBranch);
		}

	}
	
	/**
	 * 
	 * @MethodName: getParentInRadiusAndSelf
	 * @Description: 给定节点和半径，向上遍历找到所有在半径以内的祖先节点
	 * @author yjn
	 * @param node
	 * @param radius
	 * @return List<Node4AppendTree>
	 * @date 2024-08-30 02:14:02
	 */
	private List<Node4AppendTree> getParentInRadiusAndSelf(Node4AppendTree node, int radius) {
		List<Node4AppendTree> parents = new ArrayList<>();
		parents.add(node);
		int accumulateMutCount = node.getMutations().size();
		Optional<Node4AppendTree> parentOptional = EvolNodeUtil.getParent(node);
		while (parentOptional.isPresent() && accumulateMutCount < radius) {
			Node4AppendTree parent = parentOptional.get();
			
			if(parent.equals(currentAppendingRoot)) {
				break;
			}
			
			if (parent.getLocalDate() != null) {
				parents.add(parent);
				accumulateMutCount += parent.getMutations().size();
			}
			parentOptional = EvolNodeUtil.getParent(parent);
		}
		return parents;
	}
	
	protected void splitBranchToAddNewNodeLikeLeaf(Node4AppendTree targetNode, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, StatesDissector statesDissector,
			TreeAppender4SarsCov2ByTracingSummary summary2) {
		super.splitBranchToAddNewNodeLikeLeaf(targetNode, queryNode, recordOfMinMismatchPair, statesDissector,
				summary2);
		Node4AppendTree parentOfTarget = (Node4AppendTree) targetNode.getParent();
		if (parentOfTarget.getSize() > representativeNodeSizeThreshold) {
			// 如果新添加的样本在backboneNodes附近，会生成新的节点，这些节点的size会大于5000，
			// 而且有可能很大，可能会有十万，二十万这么大由于这两种情况，需要更新backboneNodes
			reinitializeMainClade = true;
		}
	}

	protected void addQueryToNodeOfInterestAQTNI(Node4AppendTree nodeOfInterest, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, Node4AppendTree assistant,
			List<IMutation4Rec> mutsOfNodeOfInterest2query, StatesDissector statesDissector,
			boolean hasTolerateAmbiNucl) {
		super.addQueryToNodeOfInterestAQTNI(nodeOfInterest, queryNode, recordOfMinMismatchPair, assistant,
				mutsOfNodeOfInterest2query, statesDissector, hasTolerateAmbiNucl);
		if (nodeOfInterest.getSize() > representativeNodeSizeThreshold) {
			// 拓扑结构重推后先前选取的backboneNodes可能会从树上摘掉，并且如果新添加的样本在backboneNodes
			// 附近，会生成新的节点，这些节点的size会大于5000，而且有可能很大，可能会有十万，二十万这么大
			// 由于这两种情况，需要更新backboneNodes
			reinitializeMainClade = true;
		}
	}
	
	/**
	 * 获取size>sizeThreshold用于起始搜索位置的粗略判定
	 */
	private void initializeMainClade() {

//		EvolNodeUtil.initializeSize(currentAppendingRoot);

		backboneNodes.add(currentAppendingRoot);
		EvolNodeUtil.recursiveIterateTreeIF(currentAppendingRoot, n -> {
			List<IMutation4Rec> mutations = n.getMutations();
			if (mutations.size() > 0 && n.getSize() > representativeNodeSizeThreshold) {	
				backboneNodes.add(n);

			}

		});

		log.log(Level.INFO, "There are {0} main clades need to choose.", backboneNodes.size());
	}

}
