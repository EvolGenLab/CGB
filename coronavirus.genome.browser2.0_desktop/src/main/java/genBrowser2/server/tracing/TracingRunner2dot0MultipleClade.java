package genBrowser2.server.tracing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import egps.common.util.obtain.TopElementFinder;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.analysis.tracing.SimpleTracingResultRecord;
import egps.module.ncov.analysis.treebuilder.TreeBuilderParameter;
import egps.module.parsimonytree.StateAfterMutation;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.model.minimalism.OperationUtil;
import genBrowser2.sample.DirectGridBasedTreeGenerater;
import genBrowser2.server.CGB2dot0PropertyCarrier;

/**
 * 一个新的2.0的tracing方法。融入了appending采用的路径加速搜索策略和multipleClade策略。
 * 选取树上所有size比较大的内节点以作为代表性节点。 通过比较代表性节点和query的距离，确定搜索范围。
 * 
 * @title TracingRunner2dot0
 * @createdDate 2023-03-29 20:25
 * @lastModifiedDate 2023-03-29 20:25
 * @author yjn
 * @since 1.7
 * 
 */
public class TracingRunner2dot0MultipleClade extends TracingRunner2dot0 {

	int mainCladeSizeThreshold = 5000;

	public TracingRunner2dot0MultipleClade(CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier) {
		super(cgb2dot0PropertyCarrier);
	}

	/**
	 * 获取size>sizeThreshold用于起始搜索位置的粗略判定
	 */
	private List<MinimalismNode> initializeMainClade(MinimalismNode novalRoot, boolean isFiltered) {

//		EvolNodeUtil.initializeSize(currentAppendingRoot);
		List<MinimalismNode> representativeNodes = new ArrayList<>();
		OperationUtil.fastIterateTree(novalRoot, n -> {
			List<IMutation4Rec> mutations = n.getMutations();

			/*
			 * 经历过过滤操作和没有经历过的使用不同的size进行mainClade的选取。
			 * 因为只有DirectGridBasedTreeGeneraterWithFullOperations内部会进行nodeSize4filterOperation的初始化。
			 * 无过滤的时候，这个属性都是初始值，不能使用。
			 */
			if (isFiltered) {
				if (mutations.size() > 0 && n.nodeSize4filterOperation > mainCladeSizeThreshold) {
					representativeNodes.add(n);
				}
			} else {
				if (mutations.size() > 0 && n.nodeSize > mainCladeSizeThreshold) {
					representativeNodes.add(n);
				}
			}

		});
		return representativeNodes;

	}

	@Override
	protected List<SimpleTracingResultRecord> getAllTracingResultRecords(int ambiguousNucletideStrategy,
			int numOfRecords2Keep, MinimalismNode novelRoot, DirectGridBasedTreeGenerater currentTreeGenerater,
			boolean checkFiltered, Map<String, List<StateAfterMutation>> queryName2StateMap) throws InternalError {
		List<MinimalismNode> representiveNodes = initializeMainClade(novelRoot, checkFiltered);
		List<SimpleTracingResultRecord> allTracingResultRecords = new ArrayList<>();

		Comparator<SimpleTracingResultRecord> comp = new Comparator<SimpleTracingResultRecord>() {
			@Override
			public int compare(SimpleTracingResultRecord o1, SimpleTracingResultRecord o2) {
				return o2.getMismatch() - o1.getMismatch();
			}
		};

		for (Map.Entry<String, List<StateAfterMutation>> query : queryName2StateMap.entrySet()) {

			List<MinimalismNode> searchCladesList = search4Candidates(novelRoot, query.getValue(), representiveNodes,
					numOfRecords2Keep);

			TopElementFinder<SimpleTracingResultRecord> topElementFinder = new TopElementFinder<>(comp,
					numOfRecords2Keep);

			// =============对每个searchClades进行tracing的搜索===============================
			boolean whetherUseStopSearchAccelerate = true;
			for (MinimalismNode s : searchCladesList) {
				iterate2Trace(s, ambiguousNucletideStrategy, numOfRecords2Keep, query.getValue(), query.getKey(),
						Integer.MAX_VALUE, currentTreeGenerater, checkFiltered, topElementFinder,
						whetherUseStopSearchAccelerate);
			}

			// ====和append一样，如果第一次搜索搜到的最小记录的mismatch>3，就把停止搜索阈值从5调整到7再搜索一次。如果直接大于等于10，就不用停止搜索策略。====
			int currentMinMismatch = topElementFinder.getFinalElements().get(0).getMismatch();
			if (currentMinMismatch > TreeBuilderParameter.MINI_MISMATCH_SEARCH_ACCELERATE_CUTOFF
					&& currentMinMismatch < TreeBuilderParameter.STOP_SEARCH_ACCELERATE_THRESHOLD) {
				TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE = 7;
				logger.log(Level.INFO, "Start tracing use TOLERATE_DIFF_SITE_NUMBER_LINEAGE {}",
						new Object[] { TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE });

			} else if (currentMinMismatch >= TreeBuilderParameter.STOP_SEARCH_ACCELERATE_THRESHOLD) {
				// 目前找到的最佳添加位置如果带有的minMismatch较大，大于等于STOP_SEARCH_ACCELERATE_THRESHOLD个，就不再使用LINEAGE加速策略
				whetherUseStopSearchAccelerate = false;
				logger.log(Level.INFO, "Not use stop search accelerate.",
						new Object[] { TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE });
			}

			topElementFinder = new TopElementFinder<>(comp, numOfRecords2Keep);
			for (MinimalismNode s : searchCladesList) {
				iterate2Trace(s, ambiguousNucletideStrategy, numOfRecords2Keep, query.getValue(), query.getKey(),
						Integer.MAX_VALUE, currentTreeGenerater, checkFiltered, topElementFinder,
						whetherUseStopSearchAccelerate);
			}
			TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE = 5;
//			===============
			allTracingResultRecords.addAll(topElementFinder.getFinalElements());

			if (numOfRecords2Keep != topElementFinder.getFinalElements().size()) {
				throw new InternalError("Plese developeres to handle!");
			}

			logger.log(Level.INFO, "Finish tracing for: {0} ", new Object[] { query.getKey() });

		}
		return allTracingResultRecords;
	}

	/**
	 * 
	 * 遍历树进行trace的主方法，其中进行了相关加速
	 * 
	 * @title iterate2Trace
	 * @createdDate 2024-08-03 11:55
	 * @lastModifiedDate 2024-08-03 11:55
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param ambiguousNucletideStrategy
	 * @param numOfRecords2Keep
	 * @param queryStates
	 * @param alignedRefGenomeString
	 * @param queryName
	 * @param lineageMin
	 * @param currentTreeGenerater
	 * @param checkFiltered
	 * @param topElementFinder
	 * @return void
	 */
	private void iterate2Trace(MinimalismNode node, int ambiguousNucletideStrategy, int numOfRecords2Keep,
			List<StateAfterMutation> queryStates, String queryName, int lineageMin,
			DirectGridBasedTreeGenerater currentTreeGenerater, boolean checkFiltered,
			TopElementFinder<SimpleTracingResultRecord> topElementFinder, boolean wetherUseStopSearchAccelerate) {
		int currMismatch = calculateMismatch(node, ambiguousNucletideStrategy, queryStates, queryName, checkFiltered,
				topElementFinder);

		// 注意不要忘记更新这个谱系最小的错配数
		if (currMismatch < lineageMin) {
			lineageMin = currMismatch;
		}

		MinimalismNode[] children = node.children;
		if (children != null) {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {
				int numOfAlien = currMismatch - lineageMin;

				// 如果增加太厉害，且已有的记录已经满足numOfRecords2Keep，就不往下遍历了。一定要加第二个条件，否则可能出现记录数不够的情况。
				if (numOfAlien > TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE
						&& topElementFinder.getFinalElements().size() == numOfRecords2Keep
						&& wetherUseStopSearchAccelerate) {
					return;
				}
				iterate2Trace(children[i], ambiguousNucletideStrategy, numOfRecords2Keep, queryStates, queryName,
						lineageMin, currentTreeGenerater, checkFiltered, topElementFinder,
						wetherUseStopSearchAccelerate);
			}
		}

	}

	/**
	 * 
	 * 为当前query在主干节点representativeNodes中搜索候选节点
	 * 
	 * @title search4Candidates
	 * @createdDate 2024-09-19 10:01
	 * @lastModifiedDate 2024-09-19 10:01
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param innerVirusNode
	 * @param queryStates
	 * @param representativeNodes
	 * @param numOfRecords2Keep
	 * @return
	 * @return List<MinimalismNode>
	 */
	protected List<MinimalismNode> search4Candidates(MinimalismNode innerVirusNode,
			List<StateAfterMutation> queryStates, List<MinimalismNode> representativeNodes, int numOfRecords2Keep) {

		int minMismatch = Integer.MAX_VALUE;
		// 记录所有splited的点和query的mismatch
		Map<MinimalismNode, Integer> spliteNode2MismatchMap = new HashMap<MinimalismNode, Integer>();
		// 从splitedCladeNode中计算和query距离最近的点的距离
		for (MinimalismNode c : representativeNodes) {
			int num = getNumberOfQuery2MainCladeMuts(queryStates, c);
			spliteNode2MismatchMap.put(c, num);
			if (num < minMismatch) {
				minMismatch = num;
			}
		}

		// =====获取mismatch<=minMismatch+TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE的======
		List<MinimalismNode> searchClades = new ArrayList<>();

		int maxSize = 0;

		int threshold = TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE;
		// 要注意这里searchClades筛选出来的样本量不一定能满足numOfRecords2Keep。至少应该保证选够numOfRecords2Keep。所以和append有点不一样，如果searchClades比较小，会扩大阈值再搜索。
		// 而且这里的searchClades里面会有包含关系，所以直接看最大clade的size好了
		while (maxSize < numOfRecords2Keep) {
			maxSize = 0;
			searchClades.clear();
			for (Map.Entry<MinimalismNode, Integer> entry : spliteNode2MismatchMap.entrySet()) {
				int node2QueryMismatch = entry.getValue();
				MinimalismNode node = entry.getKey();

				if (node2QueryMismatch <= minMismatch + threshold) {
					searchClades.add(node);
				}

			}

			for (MinimalismNode search : searchClades) {
				if (maxSize < search.nodeSize) {
					maxSize = search.nodeSize;
				}
			}
			threshold++;

		}

		// ============== 查看searchCandidateClades的size不满足阈值的sibling是否在mismatch阈值内=======
//		List<MinimalismNode> searchedSiblings = new ArrayList<>();
//		for (MinimalismNode search : searchClades) {
//
//			List<MinimalismNode> siblings = getSibling(search, innerVirusNode);
//			for (MinimalismNode s : siblings) {
//				if (s.nodeSize <= mainCladeSizeThreshold) {
//					int num = getNumberOfQuery2MainCladeMuts(queryStates, s);
//					if (num <= minMismatch + TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE) {
//						searchedSiblings.add(s);
//					}
//
//				}
//			}
//
//		}
//
//		searchClades.addAll(searchedSiblings);

//		================移除后代节点=========
		removeDesendants(searchClades);

		return searchClades;
	}

	/**
	 * 
	 * 移除给定list中有嵌套关系的后代节点，只保留祖先节点
	 * 
	 * @title removeDesendants
	 * @createdDate 2024-08-03 11:13
	 * @lastModifiedDate 2024-08-03 11:13
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param checkList
	 * @return
	 * @return List<MinimalismNode>
	 */
	public List<MinimalismNode> removeDesendants(List<MinimalismNode> checkList) {

		// 获取list的Iterator

		List<MinimalismNode> toRemovedList = new ArrayList<>();
		Iterator<MinimalismNode> iterator = checkList.iterator();

		// 使用Iterator遍历集合
		while (iterator.hasNext()) {
			MinimalismNode element = iterator.next();
			OperationUtil.fastIterateTree(element, n -> {
				MinimalismNode[] childreNodes = n.children;
				if (childreNodes != null) {
					for (MinimalismNode c : childreNodes) {
						if (checkList.contains(c)) {

							toRemovedList.add(c);
						}
					}
				}

			});
		}

		checkList.removeAll(toRemovedList);

		return checkList;
	}

	public List<MinimalismNode> getSibling(MinimalismNode node, MinimalismNode root) {
		List<MinimalismNode> ret = new ArrayList<>();
		OperationUtil.fastIterateTree(root, n -> {
			MinimalismNode[] childreNodes = n.children;
			if (childreNodes != null) {
				for (MinimalismNode c : childreNodes) {
					if (c.equals(node)) {
						ret.addAll(Arrays.asList(childreNodes));
						ret.remove(node);
					}
				}
			}

		});

		return ret;
	}

	private int getNumberOfQuery2MainCladeMuts(List<StateAfterMutation> queryStates, MinimalismNode mainClade) {

		List<StateAfterMutation> mainCladeStates = mainClade.getStates();
		List<IMutation4Rec> mutations = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
				mainCladeStates, queryStates, wholeGenomeRecover.getRefGenomeSequence());

		return mutations.size();
	}

}
