package egps.module.ncov.analysis.polish;

import java.io.File;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.mutable.MutableObject;
import org.apache.commons.lang3.tuple.Pair;

import egps.common.model.datatransfer.FourTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.analysis.dataoptimize.datavalidate.TreeValidator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeAppenderHelper;
import egps.module.ncov.analysis.treebuilder.TreeBuilderParameter;
import egps.module.ncov.calculator.likelihood.InternalNodeTimeEstimator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;

/**
 * 
 * @ClassName: RoutinePolish_SPR
 * @Description: 在一定半径范围内进行可以降低parsimony的SPR
 * @author zjw
 * @date 2026-03-23 08:46:22
 */
public class RoutinePolish_SPR_multipleThreads implements ITreePolishment {

	private int SEARCH_RADIUS = 4;// SPR搜索半径
	private int TREE_SPLIT_THRESHOLD = 100_000;// 子树大小阈值，超过此阈值的子树会被拆分到不同线程处理
	private int THREAD_POOL_SIZE = 8;
	private StatesDissector statesDissector = new StatesDissector();
	private WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
	private boolean shouldContinue = false;
	private MutableInt totalCase = new MutableInt();
	private static Logger log = Logger.getLogger(RoutinePolish_SPR_multipleThreads.class.getName());	

	private void runAnalysis(Node4AppendTree imutableWholeRoot) {
	    Node4AppendTree sarsCov2Mrca = OutgroupOperator.getSARSCov2MRCA(imutableWholeRoot);
	    
	    EvolNodeUtil.initializeSize(sarsCov2Mrca);
	    EvolNodeUtil.recursiveIterateTreeIF(sarsCov2Mrca, node -> {
	        node.setDoubleVariable(0);
	    });
	    
	    ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
	    HashSet<Node4AppendTree> splitedClades = new HashSet<Node4AppendTree>();
	    // 当树的大小超过阈值时，循环将树拆分为多个子任务
	    while (sarsCov2Mrca.getSize() > TREE_SPLIT_THRESHOLD) {
	        iterate2getLastClade(sarsCov2Mrca, TREE_SPLIT_THRESHOLD, splitedClades);	        
	        CountDownLatch latch = new CountDownLatch(splitedClades.size());
	        for (Node4AppendTree tempRoot : splitedClades) {        		        	
	        	Runnable thread = () -> {
	        		// 对每个子树的根节点下的节点（不包括根本身）执行SPR优化
	        		EvolNodeUtil.recursiveIterateTreeIFWithUpdatedChildAndStop(tempRoot, node -> {
		            	if(node != tempRoot) {
		            		 return tryPruneAndRegraft(node, tempRoot);
		            	}	            	
		            	return false;
		            });	
	        		latch.countDown();
	        	};
	        	executor.execute(thread);               
	        }
	        
			// 等待多线程的每个线程运行完毕
			try {
				latch.await();
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			
			//因为一些clade被collapse了，所以size需要重新初始化
	        initializeSizeThroughDoubleVariable(sarsCov2Mrca);
	        splitedClades.clear();
	    }
	    executor.shutdown();
	    
	    // 处理剩余的、未拆分的树部分（整体大小已小于等于阈值）
		EvolNodeUtil.recursiveIterateTreeIFWithUpdatedChildAndStop(sarsCov2Mrca, node -> {
			if (node != sarsCov2Mrca) {
				return tryPruneAndRegraft(node, sarsCov2Mrca);
			}
			return false;
		});

	}

    /**
     * 处理单个节点：判断其突变数量是否大于1，若是则在其半径范围内搜索更优的嫁接位置。
     * 返回值用于决定是否继续遍历（若节点被标记为已处理块，则停止向下遍历）。
     *
     * @param node 待处理的节点
     * @param root 当前子树的根节点（用于限制搜索范围）
     * @return 是否停止遍历（true表示节点被标记，不应继续向下）
     */
	private boolean tryPruneAndRegraft(Node4AppendTree node, Node4AppendTree root) {
	    int currentMutCounts = node.getMutations().size();
	    boolean isMarked = node.getDoubleVariable() == 1;
	    
	    if (currentMutCounts > 1) {
	        LinkedHashSet<Node4AppendTree> candidatesWithinRadius = new LinkedHashSet<>();
	        getCandidatesWithinRadius(root, node, candidatesWithinRadius);
	        findGraftTargetAndRegraft(node, candidatesWithinRadius);
	    }
	    
	    return isMarked;
	}
	
	/**
	 * 
	 * @MethodName: findGraftTargetAndRegraftMinMismatchNodes
	 * @Description: 寻找附近最优的添加位置，并进行处理
	 * @author zjw
	 * @param prunedNode
	 * @param candidatesWithinRadius void
	 * @date 2026-03-23 09:04:55
	 */
	private void findGraftTargetAndRegraft(Node4AppendTree prunedNode, LinkedHashSet<Node4AppendTree> candidatesWithinRadius) {
		int minMismatch = MutationOperator.removeAmbiguousBaseMuts(prunedNode.getMutations()).size();
		int currentMutCounts = minMismatch;
		Node4AppendTree graftTarget = null;
		List<IMutation4Rec> finalMutsList = null;
		boolean isSplit = false;
		boolean isFound = false;
		List<IMutation4Rec> commonMuts = null;
		
		/**
		 * 在当前范围内的节点都要去跟prunedNode计算mismatch
		 */
		HashMap<Node4AppendTree, List<IMutation4Rec>> calculatedNode2queryMuts = new HashMap<>();// 这里面存储的是已经计算过与query之间的突变的节点
		HashMap<Node4AppendTree, FourTuple<Integer, List<IMutation4Rec>, Boolean, List<IMutation4Rec>>> candidates = new HashMap<>();
		for (Node4AppendTree n : candidatesWithinRadius) {
			FourTuple<Integer, List<IMutation4Rec>, Boolean, List<IMutation4Rec>> fourTuple = evaluateGraftCandidate(
					prunedNode, n, calculatedNode2queryMuts);
			int currMismatch = fourTuple.first;
			if(currMismatch < minMismatch) {
				minMismatch = currMismatch;
				candidates.clear();
				candidates.put(n, fourTuple);
				isFound = true;
			}else if(currMismatch == minMismatch){
				candidates.put(n, fourTuple);
			}
		}

		if (isFound) {
			
			if(candidates.size() > 1) {
				//log.log(Level.INFO, "There are {0} candidates with the same mismatch.", candidates.size());
				//我们需要选取生成的严格的突变列表最少的candidate
				int strictMinMismatch = Integer.MAX_VALUE;
				for(Entry<Node4AppendTree, FourTuple<Integer, List<IMutation4Rec>, Boolean, List<IMutation4Rec>>> entry : candidates.entrySet()) {
					FourTuple<Integer, List<IMutation4Rec>, Boolean, List<IMutation4Rec>> fourTuple = entry.getValue();
					List<IMutation4Rec>	currenStrictMutsList = fourTuple.second;
					int currentStrictMismatch = currenStrictMutsList.size();
					if(currentStrictMismatch < strictMinMismatch) {
						strictMinMismatch = currentStrictMismatch;
						graftTarget = entry.getKey();
						finalMutsList = fourTuple.second;
						isSplit = fourTuple.third;
						commonMuts = fourTuple.fourth;
					}
				}						
			}else if(candidates.size() == 1){
				Map.Entry<Node4AppendTree, FourTuple<Integer, List<IMutation4Rec>, Boolean, List<IMutation4Rec>>> entry = candidates.entrySet().iterator().next();
				FourTuple<Integer, List<IMutation4Rec>, Boolean, List<IMutation4Rec>> fourTuple = entry.getValue();
				graftTarget = entry.getKey();
				finalMutsList = fourTuple.second;
				isSplit = fourTuple.third;
				commonMuts = fourTuple.fourth;
			}
			
			List<Node4AppendTree> siblings = EvolNodeUtil.getSibling(prunedNode);
			if (siblings.size() == 1 && siblings.get(0) == graftTarget) {
				// 如果新的最佳添加位置是sibling，且prunedNode有且只有这一个sibling，也就不要加了
				return;
			}
			
			int queryIndelCounts = MutationOperator.getNumOfINDEL(prunedNode.getMutations());
			int finalIndelCounts = MutationOperator.getNumOfINDEL(finalMutsList);
			int indelDifference = finalIndelCounts - queryIndelCounts;
			int mismatchDifference = currentMutCounts - minMismatch;
			if (indelDifference * 3 <= mismatchDifference) {
				shouldContinue = true;
				totalCase.increment();

				StringBuilder sBuilder = new StringBuilder();
				sBuilder.append("prunedNode:").append(prunedNode.getCGBID()).append("\t").append("graftTarget:")
						.append(graftTarget.getCGBID()).append("\t").append("minmismatch:").append(minMismatch)
						.append("\t").append("currentMutCounts:").append(currentMutCounts).append("\t")
						.append("currentMutsList:").append(prunedNode.getMutations()).append("\t").append("newMutsList:")
						.append(finalMutsList).append("\t").append("isSplit:").append(isSplit);
				log.info(sBuilder.toString());

				CGBNodeUtil.deleteOneNode(prunedNode);
				prunedNode.setMutations(finalMutsList);

				if (isSplit) {

					Node4AppendTree parentOfgraftTarget = EvolNodeUtil.getParent(graftTarget).get();
					Node4AppendTree midNode = new Node4AppendTree();
					parentOfgraftTarget.addChild(midNode);
					CGBNodeUtil.deleteOneNode(graftTarget);
					midNode.addChild(graftTarget);
					midNode.addChild(prunedNode);
					midNode.setMutations(commonMuts);

					List<IMutation4Rec> graftTargetMuts = graftTarget.getMutations();
					graftTargetMuts.removeAll(commonMuts);

					TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);
					TreeBuilderParameter.getInternalNodeTimeEstimator().inferLocalDate4node(midNode);

				} else {

					if (graftTarget.getChildCount() == 0) {
						Node4AppendTree midNode = new Node4AppendTree();
						midNode.setMutations(graftTarget.getMutations());
						graftTarget.setMutations(new ArrayList<IMutation4Rec>());
						Node4AppendTree parentOfGraftTarget = EvolNodeUtil.getParent(graftTarget).get();
						parentOfGraftTarget.addChild(midNode);
						CGBNodeUtil.deleteOneNode(graftTarget);
						midNode.addChild(graftTarget);
						midNode.addChild(prunedNode);

						TreeBuilderParameter.getInternalNodeTimeEstimator().inferLocalDate4node(midNode);
						TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);						
					} else {
						graftTarget.addChild(prunedNode);
					}
				}
				TreeBuilderParameter.getInternalNodeTimeEstimator().inferLocalDate4node(prunedNode);
				TreeAppenderHelper.assignNodeWithStatesAndMuts(prunedNode);				
			}

		}

	}

	private FourTuple<Integer, List<IMutation4Rec>, Boolean, List<IMutation4Rec>> evaluateGraftCandidate(
			Node4AppendTree prunedNode, Node4AppendTree candidate,
			HashMap<Node4AppendTree, List<IMutation4Rec>> calculatedNode2queryMuts) {

		List<IMutation4Rec> parentOfCandidate2queryMutsStrict = null;
		Optional<Node4AppendTree> parentOptional = EvolNodeUtil.getParent(candidate);
		if (parentOptional.isPresent()) {
			Node4AppendTree parentOfCandidate = parentOptional.get();
			if (calculatedNode2queryMuts.containsKey(parentOfCandidate)) {
				parentOfCandidate2queryMutsStrict = calculatedNode2queryMuts.get(parentOfCandidate);
			} else {
				parentOfCandidate2queryMutsStrict = statesDissector
						.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
								parentOfCandidate.getListOfStateAfterMutations(),
								prunedNode.getListOfStateAfterMutations(), wholeGenomeRecover.getRefGenomeSequence());
				calculatedNode2queryMuts.put(parentOfCandidate, parentOfCandidate2queryMutsStrict);
			}
		}

		List<StateAfterMutation> prunedNodeStates = prunedNode.getListOfStateAfterMutations();
		List<StateAfterMutation> candidateStates = candidate.getListOfStateAfterMutations();
		List<IMutation4Rec> candidate2queryMutsStrict;
		List<IMutation4Rec> curretNodeMutsStrict = candidate.getMutations();
		List<IMutation4Rec> candidateMutations = MutationOperator.removeAmbiguousBaseMuts(curretNodeMutsStrict);
		List<IMutation4Rec> parentOfCandidate2queryMutations = MutationOperator
				.removeAmbiguousBaseMuts(parentOfCandidate2queryMutsStrict);
		int sizeOfCandidateMutsStrict = curretNodeMutsStrict.size();
		List<IMutation4Rec> commonMutsStrict = null;

		int misMatchBySplit = Integer.MAX_VALUE;
		int misMatchBySplitStrict = Integer.MAX_VALUE;
		List<IMutation4Rec> finalMutsList = null;
		if (sizeOfCandidateMutsStrict == 0) {
			candidate2queryMutsStrict = parentOfCandidate2queryMutsStrict;
		} else if (sizeOfCandidateMutsStrict == 1) {
			if (MutationOperator.isAllMutsAreSNPStrictly(parentOfCandidate2queryMutsStrict, false)
					&& MutationOperator.isAllMutsAreSNPStrictly(curretNodeMutsStrict, false)) {
				// 如果全部是SNP，直接通过P->Q和P->C突变列表推断C->Q
				candidate2queryMutsStrict = statesDissector.inferMutationsOfTwoListsOfMutsAreSNPStrictly(
						parentOfCandidate2queryMutsStrict, curretNodeMutsStrict);
			} else {
				candidate2queryMutsStrict = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						candidateStates, prunedNodeStates, wholeGenomeRecover.getRefGenomeSequence());
			}
		} else {
			// Candidate to query
			if (MutationOperator.isAllMutsAreSNPStrictly(parentOfCandidate2queryMutsStrict, false)
					&& MutationOperator.isAllMutsAreSNPStrictly(curretNodeMutsStrict, false)) {
				// 如果全部是SNP，直接通过P->Q和P->C突变列表推断C->Q
				candidate2queryMutsStrict = statesDissector.inferMutationsOfTwoListsOfMutsAreSNPStrictly(
						parentOfCandidate2queryMutsStrict, curretNodeMutsStrict);
			} else {
				candidate2queryMutsStrict = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						candidateStates, prunedNodeStates, wholeGenomeRecover.getRefGenomeSequence());
			}

			Pair<List<IMutation4Rec>, List<IMutation4Rec>> intersectionAndComplement = TreeAppenderHelper
					.getIntersectionAndComplement(parentOfCandidate2queryMutations, candidateMutations);
			Pair<List<IMutation4Rec>, List<IMutation4Rec>> intersectionAndComplementStrict = TreeAppenderHelper
					.getIntersectionAndComplement(parentOfCandidate2queryMutsStrict, curretNodeMutsStrict);
			commonMutsStrict = intersectionAndComplementStrict.getLeft();

			int intersectionStrictSize = commonMutsStrict.size();
			if (intersectionStrictSize > 0 && intersectionStrictSize < sizeOfCandidateMutsStrict) {
				List<IMutation4Rec> splitMutationPartBStrict = intersectionAndComplementStrict.getRight();
				List<IMutation4Rec> splitMutationPartB = intersectionAndComplement.getRight();
				misMatchBySplit = splitMutationPartB.size();
				misMatchBySplitStrict = splitMutationPartBStrict.size();
				finalMutsList = splitMutationPartBStrict;
			}
		}
		calculatedNode2queryMuts.put(candidate, candidate2queryMutsStrict);
		
		
		int candidate2queryMutsSize = MutationOperator.getMutationsCountWithoutAmbiguousBase(candidate2queryMutsStrict);
		int currMismatch = candidate2queryMutsSize;

		boolean isSplit = false;
		if (misMatchBySplit < currMismatch) {
			currMismatch = misMatchBySplit;
			isSplit = true;
		} else if (misMatchBySplit == currMismatch) {
			
			if(misMatchBySplitStrict < candidate2queryMutsStrict.size()) {
				currMismatch = misMatchBySplit;
				isSplit = true;
			}else {
				finalMutsList = candidate2queryMutsStrict;
			}
			
		}else {
			finalMutsList = candidate2queryMutsStrict;
		}

		FourTuple<Integer, List<IMutation4Rec>, Boolean, List<IMutation4Rec>> fourTuple = new FourTuple<>(currMismatch,
				finalMutsList, isSplit, commonMutsStrict);

		return fourTuple;
	}

	/**
	 * 
	 * @MethodName: getcandidatesWithinRadius
	 * @Description: 得到在prunedNode一定半径范围内的节点
	 * @author zjw
	 * @param prunedNode
	 * @param candidatesWithinRadius void
	 * @date 2026-03-23 08:59:33
	 */
	private void getCandidatesWithinRadius(Node4AppendTree tempRoot, Node4AppendTree prunedNode, LinkedHashSet<Node4AppendTree> candidatesWithinRadius) {

		if (prunedNode == tempRoot) {
			return;
		}
		
		int currentDistance = 1;
		List<Node4AppendTree> ancestors = new ArrayList<>();
		Optional<Node4AppendTree> parentOptional = EvolNodeUtil.getParent(prunedNode);
		// 先收集所有祖先
		while (parentOptional.isPresent() && currentDistance <= SEARCH_RADIUS) {
			Node4AppendTree parent = parentOptional.get();
			if (parent == tempRoot) {
				ancestors.add(parent);
				break;
			}
			ancestors.add(parent);
			currentDistance++;
			parentOptional = EvolNodeUtil.getParent(parent);
		}

		// 从最远祖先开始处理
		for (int i = ancestors.size() - 1; i >= 0; i--) {

			Node4AppendTree ancestor = ancestors.get(i);
			/**
			 * 因为ancestors中存的节点依次为{parent,GrandParent,GrandParent}，因此当前离prunedNode的距离就是现在
			 * 索引位置加1
			 */
			currentDistance = i + 1;
			candidatesWithinRadius.add(ancestor);
			iterateGetChildrenWithRadius(prunedNode, ancestor, currentDistance, candidatesWithinRadius);
		}

		Optional<Node4AppendTree> parentOfQueryOptional = EvolNodeUtil.getParent(prunedNode);
		candidatesWithinRadius.remove(parentOfQueryOptional.get());
	}

	private void iterateGetChildrenWithRadius(Node4AppendTree prunedNode, Node4AppendTree ancestor, int currentDistance,
			LinkedHashSet<Node4AppendTree> nodesWithinRadius) {

		if (currentDistance >= SEARCH_RADIUS) {
			return;
		}

		List<Node4AppendTree> children = EvolNodeUtil.getChildren(ancestor);
		currentDistance++;
		for (Node4AppendTree child : children) {

			if (child == prunedNode) {
				// prunedNode后的子节点不需要再遍历了
				continue;
			}

			if (currentDistance < SEARCH_RADIUS) {
				nodesWithinRadius.add(child);
				iterateGetChildrenWithRadius(prunedNode, child, currentDistance, nodesWithinRadius);
			} else if (currentDistance == SEARCH_RADIUS) {
				nodesWithinRadius.add(child);
			}
		}

	}

    /**
     * 递归地将超过大小阈值的子树标记并收集到splitedClades集合中。
     * 用于多线程任务拆分：找到一个大小超过阈值且其所有子节点都不超过阈值的节点作为任务根。
     *
     * @param node           当前遍历的节点
     * @param sizeThreshold  大小阈值
     * @param splitedClades  存储拆分出的子树根节点的集合
     * @return 该节点的子树下是否已经存在被拆分的子任务（用于向上传递标记）
     */
	private boolean iterate2getLastClade(Node4AppendTree node, int sizeThreshold,
			HashSet<Node4AppendTree> splitedClades) {
		boolean descendantHasLastSplitedClade = false;

		if (node.getDoubleVariable() == 1) {
			return false; // 已经被处理过，跳过
		}

		if (node.getChildCount() != 0) {

			boolean isSizeSufficient = false;
			if (node.getSize() > sizeThreshold) {
				isSizeSufficient = true;

			}
			List<Node4AppendTree> children = EvolNodeUtil.getChildren(node);

			for (Node4AppendTree c : children) {

				if (iterate2getLastClade(c, sizeThreshold, splitedClades)) {
					descendantHasLastSplitedClade = true;

				}

			}

			// 如果子节点中没有被拆分的，且当前节点大小超过阈值，则将当前节点作为一个任务块
			if (!descendantHasLastSplitedClade && isSizeSufficient) {
				descendantHasLastSplitedClade = true;
				if (node.getDoubleVariable() == 0) {
					splitedClades.add(node);
					node.setDoubleVariable(1);
				}
			}

		}
		return descendantHasLastSplitedClade;
	}
	
	/**
	 * 
	 * @MethodName: initializeSizeThroughDoubleVariable
	 * @Description: 根据DoubleVariable进行初始化size
	 * @author zjw
	 * @param node void
	 * @date 2026-04-16 08:40:14
	 */
	private void initializeSizeThroughDoubleVariable(Node4AppendTree node) {

		if (node.getDoubleVariable() == 1) {
			node.setSize(1);
			return;
		}
		int childCount = node.getChildCount();
		List<Node4AppendTree> children = EvolNodeUtil.getChildren(node);
		if (childCount > 0) {
			for (int i = 0; i < childCount; i++) {
				Node4AppendTree childAt = children.get(i);
				initializeSizeThroughDoubleVariable(childAt);
			}
		}

		if (childCount == 0) {
			node.setSize(1);
		} else {
			int size = 0;
			for (int i = 0; i < childCount; i++) {
				EvolNode child = node.getChildAt(i);
				size += child.getSize();
			}

			node.setSize(size);
		}
	}
	
	public void polish(Node4BasicNCov19 root) throws ParseException {

		int roundIndex = 1;
		log.info("=====================================================\nStart to run ...RoutinePolish_SPR...");
		do {
			shouldContinue = false;
			log.log(Level.INFO, "This is round {0}", roundIndex);
			runAnalysis((Node4AppendTree) root);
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

	public static void main(String[] args) {

		File mainDataFile = new File(args[0]);
		File accFile = new File(args[1]);

		try {
			NCov19Data<Node4BasicNCov19> data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();
			Node4AppendTree imutableWholeRoot = CGBNodeUtil.convertBasicNode2appendNode(root);
			imutableWholeRoot.setCumulatedMutations(new LinkedList<>());

			Logger log = Logger.getLogger(DetachLeavesAndNodesQuicklyCLI.class.getName());
			CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(imutableWholeRoot, true, log);

			// ============读取突变速率并初始化TreeBuilder参数中的相关的属性=================
			double genomoWideMutationRatePerSitePerYear = Double
					.parseDouble(data.getMutationRateValues().get(0).second);
			double mutationRatePerGenomePerDay = genomoWideMutationRatePerSitePerYear * (29800 - 100 + 1) / 365;
			double reciprocalMutationRatePerGenomePerDay = 1 / mutationRatePerGenomePerDay;

			int[] theDaysNeeded4theNumberOfMuts = new int[TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH];
			/**
			 * 如果突变是0的话，我们定义他是需要7天的，不要在这里更改，要用的地方自然会更改的。
			 */
			// theDaysNeeded4theNumberOfMuts[0] = NEIGHBOR_CRITERION_DAYS;
			for (int i = 0; i < theDaysNeeded4theNumberOfMuts.length; i++) {
				theDaysNeeded4theNumberOfMuts[i] = (int) (i * reciprocalMutationRatePerGenomePerDay);
			}

			TreeBuilderParameter.setMutationRatePerGenomePerDay(mutationRatePerGenomePerDay);
			TreeBuilderParameter.setTheDaysNeeded4theNumberOfMuts(theDaysNeeded4theNumberOfMuts);
			MutableObject<LocalDate> latestDate = new MutableObject<LocalDate>(LocalDate.MIN);
			EvolNodeUtil.recursiveIterateTreeIF(imutableWholeRoot, node -> {
				if (node.getChildCount() == 0 && node.getLocalDate() != null) {
					if (node.getLocalDate().isAfter(latestDate.getValue())) {
						latestDate.setValue(node.getLocalDate());
					}
				}
			});
			InternalNodeTimeEstimator internalNodeTimeEstimator = InternalNodeTimeEstimator.getEstimatorInstance(
					LocalDate.of(2019, 7, 1), mutationRatePerGenomePerDay, latestDate.getValue(), null);

			TreeBuilderParameter.setInternalNodeTimeEstimator(internalNodeTimeEstimator);
			
			RoutinePolish_SPR_multipleThreads test = new RoutinePolish_SPR_multipleThreads();

			long startTime = System.currentTimeMillis();
			test.polish(imutableWholeRoot);
			long endTime = System.currentTimeMillis();
			// 计算运行时间（毫秒）
			long durationMillis = endTime - startTime;

			// 转换为分钟（保留小数）
			double durationMinutes = durationMillis / 60000.0;

			System.out.println("代码运行时间: " + durationMinutes + " 分钟");
			System.out.println("代码运行时间: " + String.format("%.3f", durationMinutes) + " 分钟");
			CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(imutableWholeRoot, true, log);			
			data.setRootNode(imutableWholeRoot);
			IOEncapsulator.exportRootNode2standardV2(data, new File("mainDataFile_spr.txt"),
					new File("accessionNumbers_spr.txt"));

		} catch (Exception e) {

			e.printStackTrace();
		}

	}
}
