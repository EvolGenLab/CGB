package egps.module.ncov.analysis.treebuilder;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.InputMismatchException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.EvolTreeOperator;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.model.Tuple;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 通过mainClade的方法进行添加序列的加速
 * 
 * @title TreeAppender4SarsCov2ByMainClade
 * @createdDate 2022-08-30 18:16
 * @lastModifiedDate 2022-08-30 18:16
 * @author yjn
 * @since 1.7
 * 
 */
public class TreeAppender4SarsCov2ByMainClade extends TreeAppender4SarsCov2ByTracingInputAcc {
	public static File mainCladesFile = new File(
			"E:\\桌面的临时文件夹\\CGB运行测试\\accelerate_appending_by_mainClades\\mainClades\\mainCladesByProgram.txt");

	private List<Node4AppendTree> initialMianClades = new ArrayList<>();
	private List<Pair<Node4AppendTree, Map<Integer, StateAfterMutation>>> mainCladeStates = new ArrayList<>();
	private HashMap<Node4AppendTree, List<Node4AppendTree>> initialMainClade2Assistant = new HashMap<>();

	private static Logger log = Logger.getLogger(TreeAppender4SarsCov2ByMainClade.class.getName());

	/**
	 * <p>
	 * Title: importSarsCov2Data
	 * </p>
	 * <p>
	 * Description: 比父类多了一个mainClade的读取步骤
	 * </p>
	 * 
	 * @throws Exception
	 * @see egps.module.ncov.analysis.treebuilder.TreeAppenderDefaultImp#importSarsCov2Data()
	 *
	 */
	@Override
	protected void importSarsCov2Data() throws Exception {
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
	 * Description: 找到 最方便搜索的mainClade 然后从这个子树的根节点出发去搜索最佳添加位置。详见《累加新序列》。
	 * 
	 * </p>
	 * 
	 * @param innerVirusNode
	 * @param refGenome2queryListOfMutations
	 * @param refGenome2queryState4pos2StateMap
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
			List<IMutation4Rec> refGenome2queryListOfMutations,
			List<StateAfterMutation> refGenome2queryState4pos2StateMap, Node4AppendTree query,
			StatesDissector statesDissector) {

		Node4AppendTree searchMainClade = innerVirusNode;

		int minMuts = Integer.MAX_VALUE;
		for (Pair<Node4AppendTree, Map<Integer, StateAfterMutation>> entry : mainCladeStates) {
			int num = getNumberOfQuery2MainCladeMuts(refGenome2queryState4pos2StateMap, entry.getLeft());
			if (num < minMuts) {
				minMuts = num;
				initialMianClades.clear();
				initialMianClades.add(entry.getLeft());
			} else if (num == minMuts) {
				initialMianClades.add(entry.getLeft());
			}
		}

		if (initialMianClades.size() == 1) {
			Node4AppendTree initialMainClade = initialMianClades.get(0);
			if (!initialMainClade.equals(currentAppendingRoot)) {
				log.log(Level.FINE, "We choose {0} as initial mian clade.", initialMainClade.getCGBID());

				List<Node4AppendTree> assistantNodes = initialMainClade2Assistant.get(initialMainClade);
				Node4AppendTree adjustedMainClade = getAdjustedMainClade(initialMainClade, assistantNodes,
						refGenome2queryState4pos2StateMap);
				log.log(Level.FINE, "We choose {0} as adjusted mian clade.", adjustedMainClade.getCGBID());

				Node4AppendTree initialSearchNode = getSearchMainClade(adjustedMainClade,
						refGenome2queryState4pos2StateMap);
				log.log(Level.FINE, "We choose {0} as initial search main clade.", adjustedMainClade.getCGBID());

				List<StateAfterMutation> listOfStateAfterMutations = initialSearchNode.getListOfStateAfterMutations();
				Map<Integer, StateAfterMutation> pos2stateMap = new HashMap<>();
				for (StateAfterMutation state : listOfStateAfterMutations) {
					pos2stateMap.put(state.getPosition(), state);
				}
				int num = getNumberOfQueryNotContainsVarSites(refGenome2queryState4pos2StateMap, pos2stateMap);
				if (num > 0) {
					while (initialSearchNode.getParentCount() > 0) {
						initialSearchNode = (Node4AppendTree) initialSearchNode.getParent();
						listOfStateAfterMutations = initialSearchNode.getListOfStateAfterMutations();
						pos2stateMap.clear();
						for (StateAfterMutation state : listOfStateAfterMutations) {
							pos2stateMap.put(state.getPosition(), state);
						}
						num = getNumberOfQueryNotContainsVarSites(refGenome2queryState4pos2StateMap, pos2stateMap);
						if (num == 0) {
							break;
						}
					}

				}

				// 当搜索到达根节点的时候
				// num 肯定就等于 0
				isSearchWithRoot = false;
				searchMainClade = initialSearchNode;
			} else {
				isSearchWithRoot = true;
				log.log(Level.FINE, "Root is more closer to query than other main clades!");
			}

		} else {
			isSearchWithRoot = true;
			log.log(Level.SEVERE, "Severe, the query has more than one main clade with same minimum mismatch.");
		}

		if (!isSearchWithRoot) {
			log.log(Level.FINE, "We accelarate the search process, now search with {0}", searchMainClade.toString());
		} else {
			log.log(Level.FINE, "We do not accelarate the search process, now search with root.");
		}

		return super.search4bestPlace2Appending(searchMainClade, refGenome2queryListOfMutations,
				refGenome2queryState4pos2StateMap, query, statesDissector);
	}
	
	private int getNumberOfQueryNotContainsVarSites(List<StateAfterMutation> queryStates,
			Map<Integer, StateAfterMutation> map) {
		int totalSize = map.size();

		for (StateAfterMutation stateAfterMutation : queryStates) {
			StateAfterMutation stateAfterMutation2 = map.get(stateAfterMutation.getPosition());
			if (stateAfterMutation2 != null && stateAfterMutation.equals(stateAfterMutation2)) {
				totalSize--;
			}
		}

		return totalSize;
	}

	
	private Node4AppendTree getSearchMainClade(Node4AppendTree adjustedMainClade,
			List<StateAfterMutation> queryStates) {

		List<IMutation4Rec> totalMuts = new ArrayList<>();
		List<Node4AppendTree> candidates = new ArrayList<>();
		Node4AppendTree searchNodecandidate = EvolNodeUtil.getParent(adjustedMainClade).get();
		candidates.add(searchNodecandidate);
		totalMuts.addAll(searchNodecandidate.getMutations());
		while (totalMuts.size() < TreeBuilderParameter.MAX_NUMBER_TENTATIVE_MUTATIONS
				&& !searchNodecandidate.equals(imutableWholeRoot)) {
			searchNodecandidate = EvolNodeUtil.getParent(searchNodecandidate).get();
			candidates.add(searchNodecandidate);
			totalMuts.addAll(searchNodecandidate.getMutations());
		}

		Boolean wehtherChooseAdjustedMainClade = true;
		Node4AppendTree searchMainClade = null;
		for (Node4AppendTree candidate : candidates) {
			List<IMutation4Rec> candidate2QueryMuts = globalStatesDissector
					.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(candidate.getListOfStateAfterMutations(),
							queryStates, wholeGenomeRecover.getRefGenomeSequence());
			int candidate2QueryMutsSize = candidate2QueryMuts.size();
			Boolean whetherFind = whetherHaveNodesFewerMismatch(candidate, 0, adjustedMainClade,
					candidate2QueryMutsSize, queryStates);
			if (whetherFind) {
				wehtherChooseAdjustedMainClade = false;
				searchMainClade = getSearchMainClade(candidate, queryStates);
				break;
			}
		}

		if (wehtherChooseAdjustedMainClade) {
			return adjustedMainClade;
		} else {
			return searchMainClade;
		}

	}

	/**
	 * 
	 * @MethodName: whetherHaveNodesFewerMismatch
	 * @Description: 查看当前节点下是否有节点与query的距离比adjusted mian clade与query的距离更近
	 * @author zjw
	 * @param node
	 * @param totalMutsSize
	 * @param adjustedMainClade
	 * @param ancestorOfAdjustedMainClade2QueryMismatch
	 * @param queryStates
	 * @return boolean
	 * @date 2024-07-12 08:10:57
	 */
	private boolean whetherHaveNodesFewerMismatch(Node4AppendTree node, int totalMutsSize,
			Node4BasicNCov19 adjustedMainClade, int ancestorOfAdjustedMainClade2QueryMismatch,
			List<StateAfterMutation> queryStates) {

		List<Node4AppendTree> children = EvolNodeUtil.getChildren(node);
		for (Node4AppendTree child : children) {
			if (child.equals(adjustedMainClade)) {
				continue;
			}

			List<IMutation4Rec> child2QueryMuts = globalStatesDissector
					.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(child.getListOfStateAfterMutations(),
							queryStates, wholeGenomeRecover.getRefGenomeSequence());
			int mismatch = child2QueryMuts.size();

			if (mismatch >= ancestorOfAdjustedMainClade2QueryMismatch) {
				int cumulativeMutsFromAncestorMain = child.getMutations().size() + totalMutsSize;
				if (child.getChildCount() == 0
						|| cumulativeMutsFromAncestorMain >= TreeBuilderParameter.MAX_NUMBER_TENTATIVE_MUTATIONS) {
					continue;
				} else {
					Boolean whetherFind = whetherHaveNodesFewerMismatch(child, cumulativeMutsFromAncestorMain,
							adjustedMainClade, ancestorOfAdjustedMainClade2QueryMismatch, queryStates);
					if (whetherFind) {
						return whetherFind;
					} else {
						continue;
					}
				}
			} else {
				return true;
			}
		}

		return false;
	}

	
	private Node4AppendTree getAdjustedMainClade(Node4AppendTree initialMainClade, List<Node4AppendTree> assistantNodes,
			List<StateAfterMutation> refGenome2queryState4pos2StateMap) {

		List<Node4AppendTree> minMisMatchNode = new ArrayList<>();
		int minMisMatch = getNumberOfQuery2MainCladeMuts(refGenome2queryState4pos2StateMap, initialMainClade);
		minMisMatchNode.add(initialMainClade);

		// 找到与query最小的assistant node或者main clade
		for (Node4AppendTree node : assistantNodes) {
			int numOfMisMatch = getNumberOfQuery2MainCladeMuts(refGenome2queryState4pos2StateMap, node);
			if (numOfMisMatch < minMisMatch) {
				minMisMatch = numOfMisMatch;
				minMisMatchNode.clear();
				minMisMatchNode.add(node);
			} else if (numOfMisMatch == minMisMatch) {
				minMisMatchNode.add(node);
			}
		}

		StringJoiner sJoiner = new StringJoiner(",");
		for (Node4AppendTree node : minMisMatchNode) {
			sJoiner.add(node.getCGBID());
		}
		log.log(Level.FINE, "The following nodes are the closest to the query: {0}.", sJoiner.toString());

		/**
		 * 找到adjusted main clade
		 */
		if (minMisMatchNode.size() == 1) {
			return minMisMatchNode.get(0);
		} else if (minMisMatchNode.size() == 2) {
			/**
			 * 这里包括两种情况：1.这两个与query最近的节点中一个是assistant node，另一个是initialMainClade，这时只要取这两个节点的
			 * mrca就可；2.这两个与query最近的节点都是assistant node，这时应该取这两个assistant node和initialMainClade的mrca。
			 * 但是这两个assistant node的mrca也就是两个assistant node和initialMainClade的mrca。
			 */
			Node4AppendTree node1 = minMisMatchNode.get(0);
			Node4AppendTree node2 = minMisMatchNode.get(1);
			return EvolTreeOperator.getMostRecentCommonAncestor(node1, node2);
		} else {
			// 这里与（minMisMatchNode.size() == 2）的情况一样
			return EvolTreeOperator.getMostRecentCommonAncestor(minMisMatchNode);
		}

	}	
	
	private int getNumberOfQuery2MainCladeMuts(List<StateAfterMutation> queryStates,
			Node4AppendTree mainClade) {
		
		List<StateAfterMutation> mainCladeStates = mainClade.getListOfStateAfterMutations();
		List<IMutation4Rec> mutations = globalStatesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
				mainCladeStates, queryStates, wholeGenomeRecover.getRefGenomeSequence());
		
		return mutations.size();
	}
	
	/**
	 * 从外部的文件中取得一些重要的子树根节点，下面称为 mainClade 根节点的格式为直接输入CGBID，用换行符分割。
	 */
	private void initializeMainClade() {
		mainCladeStates = new ArrayList<>();

		List<Node4AppendTree> mainClades = new ArrayList<Node4AppendTree>();

		Set<CGBID> targetIDSet = new HashSet<>();

		List<String> readLines = null;
		try {
			readLines = FileUtils.readLines(mainCladesFile);
		} catch (IOException e) {
			e.printStackTrace();
		}
		final String HEADER_STRING = "CGB";
		for (String string : readLines) {
			if (!string.startsWith(HEADER_STRING)) {
				throw new InputMismatchException("Sorry, the input string should be a CGBID, like CGB12.35");
			}

			int indexOf = string.indexOf(".");
			int firstID = Integer.parseInt(string.substring(HEADER_STRING.length(), indexOf));
			int secondID = Integer.parseInt(string.substring(indexOf + 1));
			CGBID cgbid = new CGBID();
			cgbid.setFirstID(firstID);
			cgbid.setSecondID(secondID);
			targetIDSet.add(cgbid);
		}

		//先保证用于多线程加速的节点都在树上
		EvolNodeUtil.recursiveIterateTreeIF(currentAppendingRoot, node -> {
			if (targetIDSet.contains(node.getCGBIDInstance())) {
				mainClades.add(node);
				targetIDSet.remove(node.getCGBIDInstance());
			}

		});

		if (!targetIDSet.isEmpty()) {
			System.err.println("Sorry, following string do not includes in the tree: " + targetIDSet);
		}
		
		// 对于给定的mainClade的序列状态，需要判定这些状态是否真的和参考基因组不一样
		for (Node4AppendTree node : mainClades) {
			List<StateAfterMutation> listOfStateAfterMutations = node.getListOfStateAfterMutations();

			Iterator<StateAfterMutation> iterator = listOfStateAfterMutations.iterator();
			while (iterator.hasNext()) {
				StateAfterMutation state = iterator.next();
				if (state.getInsertionState().isEmpty()) {
					StateAfterMutation refState = globalStatesDissector.getStateSameAsReferenceGenome(refGenomeSequence,
							state.getPosition());
					if (refState.getInsutePlaceState() == state.getInsutePlaceState()) {
						log.log(Level.INFO, "The state is remove because the state is same as ref genome.",
								state.toString());
						iterator.remove();
					}
				}
			}

		}

		// 将mainClades所带的突变存储成 Map<Integer,StateAfterMutations>
		// 的形式，先判断一定位置的state存不存在，存在的基础上再判断是否包含
		for (Node4AppendTree clade : mainClades) {
			List<StateAfterMutation> listOfStateAfterMutations = clade.getListOfStateAfterMutations();
			Map<Integer, StateAfterMutation> pos2stateMap = new HashMap<>();
			for (StateAfterMutation state : listOfStateAfterMutations) {
				pos2stateMap.put(state.getPosition(), state);
			}
			mainCladeStates.add(Pair.of(clade, pos2stateMap));
		}

		// 获取assistant node
		findAssistantOnLineage(mainClades);
		
		log.log(Level.INFO,"There are {0} main clades need to choose.", mainClades.size() );
	}
	
	/**
	 * 
	 * @MethodName: findAssistantOnLineage
	 * @Description: 找到每个initial mian clade一个lineage上的所有带有突变的assistant
	 * @author zjw
	 * @param mainClades void
	 * @date 2024-07-12 08:28:44
	 */
	private void findAssistantOnLineage(List<Node4AppendTree> mainClades) {
		for (Node4AppendTree initialMainNode : mainClades) {

			List<Node4AppendTree> assistants = new ArrayList<>();
			if (!initialMainNode.equals(currentAppendingRoot)) {
				Node4AppendTree ancestorOfInitialMainNode = EvolNodeUtil.getParent(initialMainNode).get();
				assistants.add(ancestorOfInitialMainNode);
				while (!ancestorOfInitialMainNode.equals(imutableWholeRoot)) {
					ancestorOfInitialMainNode = EvolNodeUtil.getParent(ancestorOfInitialMainNode).get();
					if (ancestorOfInitialMainNode.getMutations().size() > 0) {
						assistants.add(ancestorOfInitialMainNode);
					}
				}
			}

			initialMainClade2Assistant.put(initialMainNode, assistants);
		}
	}
}
