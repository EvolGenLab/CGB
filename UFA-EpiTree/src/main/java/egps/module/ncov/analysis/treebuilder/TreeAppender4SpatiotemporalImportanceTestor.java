package egps.module.ncov.analysis.treebuilder;

import static java.util.logging.Level.INFO;
import static java.util.logging.Level.WARNING;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.parsimonytree.StateAfterMutation;

/**
 *
 * @ClassName: TreeAppender4SpatiotemporalImportanceTestor
 * @Description: 用来验证时空信息对于添加样本的重要性
 * @author zjw
 * @date 2024-09-20 04:13:18
 */
public class TreeAppender4SpatiotemporalImportanceTestor extends TreeAppender4SarsCov2ByMultipleClade {
	private static Logger log = Logger.getLogger(TreeAppender4SpatiotemporalImportanceTestor.class.getName());;
	private static int numberOfTestSamples;
	private static String inputFileString;
	private String currentAppendingAccNum;
	private List<String> summaryOfTheScreeningProcessList = new ArrayList<>();

	/**
	 * 主分析方法：导入数据，配置待添加序列，执行添加并输出时空重要性筛选摘要
	 */
	public Node4AppendTree runAnalysis() throws Exception {
		// 导入已有树，赋值给NCov19Data<Node4BasicNCov19> data
		importSarsCov2Data();
		List<SequenceAppendingEntery> enteries = configSequences4Appending();
		if (enteries.isEmpty()) {
			throw new Exception("No sequences need to appending, please check your input files.");
		}
		log.log(Level.INFO, "Total number of sequences to appending is {0}", enteries.size());

		if (whetherMultiT4multiClades) {
			executor = Executors.newFixedThreadPool(SIZE_OF_THREADS);
		}

		appendingSequences(enteries);

		if (whetherMultiT4multiClades) {
			executor.shutdown();
		}

		return imutableWholeRoot;
	}

	/**
	 * 配置待添加序列：选择节点 → 构建SequenceAppendingEntery列表
	 */
	protected List<SequenceAppendingEntery> configSequences4Appending() {
		return buildEntriesFromNodes(selectNodes4Appending());
	}

	/**
	 * 选择待添加的节点：优先从指定文件中读取，否则从候选叶子节点中随机选取
	 */
	protected List<Node4AppendTree> selectNodes4Appending() {
		List<Node4AppendTree> nodesFromFile = new ArrayList<>();
		if (getInputFileString() != null) {
			// 如果有指定输入文件，则从文件中读取指定的样本
			nodesFromFile = GetLeavesFromFile(getInputFileString());
		} else {
			// 否则从所有候选叶子节点中随机选取
			return selectRandomNodes(getCandidateLeaves4Appending());
		}
		return nodesFromFile;
	}

	/**
	 * 获取候选叶子节点（子类可重写以筛选特定条件的节点）
	 */
	protected List<Node4AppendTree> getCandidateLeaves4Appending() {
		
		/**
		 * lastAppendingLeaves这个是临时加的，为的是之前添加的过的样本，不要再继续添加尝试浪费时间，
		 * 所以就简单的加了一下，后面没用的话要记得注释掉。
		 */
		List<String> lastAppendingLeaves = null;
		try {
			lastAppendingLeaves = FileUtils.readLines(new File("leaves4LastAppending.txt"));
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		HashSet<String> lastAppendingLeavesSet = new HashSet<>(lastAppendingLeaves);
		
		/**
         * 这面这95行代码是为了寻找靠地理信息区分最终target的实际例子，正常是只需要这一行被注释掉的代码
         * return EvolNodeUtil.getLeaves(currentAppendingRoot);
         */
		List<Node4AppendTree> eligibleLeaves = new ArrayList<>();
		List<Node4AppendTree> leaves = EvolNodeUtil.getLeaves(currentAppendingRoot);
		for(Node4AppendTree leaf : leaves) {
			
			if(lastAppendingLeavesSet.contains(leaf.getAccessionNumber())) {
				continue;
			}
			
			List<Node4AppendTree> siblings = EvolNodeUtil.getSibling(leaf);
			if(siblings.size() == 1) {
				eligibleLeaves.add(leaf);
			}
		}
		return eligibleLeaves;
		
//		// 默认选取所有叶子节点
//		return EvolNodeUtil.getLeaves(currentAppendingRoot);
	}

	/**
	 * 如果候选叶子数量超过测试样本数，随机打乱后截取前numberOfTestSamples个
	 */
	protected List<Node4AppendTree> selectRandomNodes(List<Node4AppendTree> nodesNeedToReappend) {
		if (nodesNeedToReappend.size() > getNumberOfTestSamples()) {
			Collections.shuffle(nodesNeedToReappend);
			return nodesNeedToReappend.subList(0, getNumberOfTestSamples());
		}
		return nodesNeedToReappend;
	}

	/**
	 * 将节点列表转换为SequenceAppendingEntery列表：构建突变信息、添加"_2"后缀的accessionNumber、
	 * 保留原始的stateAfterMutations和date，并将原始accessionNumber写入文件
	 */
	protected List<SequenceAppendingEntery> buildEntriesFromNodes(List<Node4AppendTree> nodes4Appending) {
		List<SequenceAppendingEntery> listSequence2appending = new LinkedList<>();
		List<String> leaves4currentAppending = new ArrayList<>();
		for (Node4AppendTree node : nodes4Appending) {
			List<IMutation4Rec> mutations = globalStatesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
					Collections.emptyList(), node.getListOfStateAfterMutations(), refGenomeSequence);
			SequenceAppendingEntery entry = new SequenceAppendingEntery();
			entry.accessionNumber = node.getAccessionNumber() + "_2";
			entry.mutationsAccording2RefGenome = mutations;
			entry.stateAfterMutations = node.getListOfStateAfterMutations();
			entry.date = node.getLocalDate();
			listSequence2appending.add(entry);
			leaves4currentAppending.add(node.getAccessionNumber());
		}

		try {
			FileUtils.writeLines(new File("leaves4currentAppending.txt"), leaves4currentAppending);
		} catch (IOException e) {
			e.printStackTrace();
		}
		return listSequence2appending;
	}

	/**
	 * 返回测试样本数量（子类可重写）
	 */
	protected int getNumberOfTestSamples() {
		return numberOfTestSamples;
	}

	/**
	 * 返回输入文件路径（子类可重写）
	 */
	protected String getInputFileString() {
		return inputFileString;
	}

	/**
	 * 准备查询节点：根据待添加条目创建新的Node4AppendTree，设置accessionNumber（原始号+_2）、
	 * 日期等属性，并组装AppenderParameterObj
	 */
	protected AppenderParameterObj prepareQueryNode(SequenceAppendingEntery sequenceAppendingEntery,
			StatesDissector statesDissector, TreeAppender4SarsCov2ByTracingSummary summary) {

		summary.refreshAppendingProcedure();
		log.log(INFO, "Start to appending query {0}", sequenceAppendingEntery.accessionNumber);

		// 配置新生成的一个 Node
		Node4AppendTree query = new Node4AppendTree();
		String newAccessionNumber = sequenceAppendingEntery.accessionNumber;
		String oldAccessionNumber = newAccessionNumber.substring(0, newAccessionNumber.length() - 2);
		query.setAccessionNumber(newAccessionNumber);
		// 新产生的Node, Date属性还是要赋值进去的。
		VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(oldAccessionNumber);
		Objects.requireNonNull(virusStrain, "Sorry, please check your meta file for " + query.getAccessionNumber());

		TreeAppenderHelper.assignQueryProperties(query, virusStrain);

		List<StateAfterMutation> refGenome2queryListOfStateAfterMutations = sequenceAppendingEntery.stateAfterMutations;
		List<IMutation4Rec> refGenome2queryListOfMutations = sequenceAppendingEntery.mutationsAccording2RefGenome;

		int numberOfAmbiguousNucleotides = sequenceAppendingEntery.numberOfAmbiguousNucleotides;

		AppenderParameterObj ret = new AppenderParameterObj();
		ret.refGenome2queryListOfMutations = refGenome2queryListOfMutations;
		ret.queryNode = query;
		ret.refGenome2queryListOfStateAfterMutations = refGenome2queryListOfStateAfterMutations;
		ret.numberOfAmbiguousNucleotides = numberOfAmbiguousNucleotides;

		return ret;
	}

	/**
	 * 添加单条序列：准备查询节点 → 获取最佳匹配结果 → 若mismatch过大则放宽条件重新搜索
	 */
	protected void appendingOneSequence(SequenceAppendingEntery sequenceAppendingEntery,
			StatesDissector statesDissector) throws Exception {

		AppenderParameterObj appenderParameterObj = prepareQueryNode(sequenceAppendingEntery, statesDissector,
				getGlobalSummary());
		if (appenderParameterObj == null) {
			return;
		}

		appenderParameterObj = getBestTracingResult(statesDissector, appenderParameterObj);
		if (appenderParameterObj == null) {
			return;
		}

		int minMismatch = appenderParameterObj.bestTracingResult.getMinMismatch();
		if (minMismatch > TreeBuilderParameter.MINI_MISMATCH_SEARCH_ACCELERATE_CUTOFF) {
			// 目前找到的最佳添加位置如果带有的minMismatch较大，大于3个。考虑可能是因为TOLERATE_DIFF_SITE_NUMBER_LINEAGE设置的太小跑偏了，将TOLERATE_DIFF_SITE_NUMBER_LINEAGE设置为7，再寻找一遍。
			log.log(Level.INFO, "Enter the re-search process, current mismatch is {0}", minMismatch);
			TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE = 7;
			appenderParameterObj = getBestTracingResult(statesDissector, appenderParameterObj);
			TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE = 5;
		}
		return;
	}

	/**
	 * 批量添加序列：遍历enteries，逐条调用appendingOneSequence进行添加， 最后输出时空重要性筛选摘要文件
	 */
	protected void appendingSequences(List<SequenceAppendingEntery> enteries) throws Exception {
		int index = 0;

		long stime = System.currentTimeMillis();
		// 将enteries内的每条序列进行添加
		for (SequenceAppendingEntery sequenceAppendingEntery : enteries) {
			index++;
			log.info("==========================================================");
			log.log(Level.INFO, "This appending index {0}", index);
			String accNum = sequenceAppendingEntery.accessionNumber;
			currentAppendingAccNum = accNum.substring(0, accNum.length() - 2);
			appendingOneSequence(sequenceAppendingEntery, globalStatesDissector);
		}

		summaryOfTheScreeningProcessList.add(0, getSummaryHeader());
		FileUtils.writeLines(new File("summaryOfSpatiotemporalImportance.txt"), summaryOfTheScreeningProcessList);
		long etime = System.currentTimeMillis();
		System.out.println("Time taken to append all samples:" + (etime - stime) + "ms");
	}

	/**
	 * 获取摘要文件的表头，包含queryname、minmismatch、时空信息的各项统计等
	 */
	protected String getSummaryHeader() {
		StringJoiner stringJoiner = new StringJoiner("\t");
		stringJoiner.add("queryname").add("minmismatch").add("queryDate").add("cloestDateCGBIDs").add("cloestDate")
				.add("farthestDateCGBIDs").add("farthestDate").add("farthestDateDistance").add("sameParsimonySize")
				.add("sameTimeSize").add("sameCountrySize").add("sameReigonSize").add("finalTargetNodeCGBID")
				.add("sameParsimonyCGBIDs").add("sameTimeCGBIDs").add("sameCountryCGBIDs").add("sameReigonCGBIDs");
		return stringJoiner.toString();
	}

	/**
	 * 将筛选过程的摘要记录添加到列表中
	 */
	protected void addSummaryOfTheScreeningProcess(String summaryOfTheScreeningProcess) {
		if (summaryOfTheScreeningProcess != null) {
			summaryOfTheScreeningProcessList.add(summaryOfTheScreeningProcess);
		}
	}

	/**
	 * 递归遍历树节点，搜索具有最小mismatch的节点。 跳过多线程中当前正在添加的节点（通过currentAppendingAccNum判断）。
	 * 当节点或其状态列表为null时等待（多线程并发场景）。 使用搜索加速时，若当前节点mismatch与谱系最小mismatch的差值超过阈值则剪枝返回。
	 */
	protected void iterateSearch4nodesWithMinmunMismatch(Node4AppendTree currNode,
			List<StateAfterMutation> refGenome2queryState4pos2StateMap, int lineageMin,
			List<IMutation4Rec> parentTarget2queryMutationsStrict, StatesDissector statesDissector,
			BestPlaceToAppendHandler handler) {

		if (currNode.getChildCount() == 0 && currNode.getAccessionNumber().equals(currentAppendingAccNum)) {
			return;
		}

		while (currNode == null || currNode.getListOfStateAfterMutations() == null) {
			// 多线程调用的时候，上面的两者有可能为null，所以这里空循环一下直到不为 null。
			log.log(WARNING,
					"This is {0} when we search for the nodes with min mismatch, wait for the currNode and list state to be non-null.",
					currNode.getCGBID());
		}

		TwoTuple<Integer, List<IMutation4Rec>> twoTuple = search4nodesWithMinmunMismatch(currNode,
				refGenome2queryState4pos2StateMap, parentTarget2queryMutationsStrict, statesDissector, handler);
		int currMismatch = twoTuple.first;
		List<IMutation4Rec> candidate2queryMutsStrict = twoTuple.second;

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

				iterateSearch4nodesWithMinmunMismatch(child, refGenome2queryState4pos2StateMap, lineageMin,
						candidate2queryMutsStrict, statesDissector, handler);
			}
		}
	}

	/**
	 * 搜索最佳添加位置：获取候选clade → 使用时空重要性测试专用的筛选方法进行筛选，
	 * 记录筛选过程摘要（不返回实际RecordOfMinMismatchPair，仅用于收集筛选信息）
	 */
	protected RecordOfMinMismatchPair search4bestPlace2Appending(Node4AppendTree innerVirusNode,
			List<IMutation4Rec> refGenome2queryListOfMutations, List<StateAfterMutation> queryStates,
			Node4AppendTree query, StatesDissector statesDissector) {

		getCandidates4BestPlace(innerVirusNode, refGenome2queryListOfMutations, queryStates, query, statesDissector);

		// 使用时空重要性测试专用的筛选方法，记录筛选过程摘要
		String summaryOfTheScreeningProcess = TreeAppenderHelper
				.screenBestPlaceFromCandidates4SpatiotemporalImportanceTestor(bestPlaceToAppendHandler,
						TreeBuilderParameter.getTheDaysNeeded4theNumberOfMuts(), query, true);
		addSummaryOfTheScreeningProcess(summaryOfTheScreeningProcess);
		return null;
	}

	/**
	 * 获取最佳追踪结果：清空handler → 从根节点开始搜索最佳添加位置。 返回null因为本测试器仅收集筛选摘要信息，不执行实际添加。
	 */
	protected AppenderParameterObj getBestTracingResult(StatesDissector statesDissector,
			AppenderParameterObj appenderParameterObj) {

		List<StateAfterMutation> refGenome2queryListOfStateAfterMutations = appenderParameterObj.refGenome2queryListOfStateAfterMutations;
		List<IMutation4Rec> refGenome2queryListOfMutations = appenderParameterObj.refGenome2queryListOfMutations;
		bestPlaceToAppendHandler.clear();
		RecordOfMinMismatchPair bestTracingResult = search4bestPlace2Appending(currentAppendingRoot,
				refGenome2queryListOfMutations, refGenome2queryListOfStateAfterMutations,
				appenderParameterObj.queryNode, statesDissector);

		return null;
	}

	/**
	 * 从文件中读取指定的accession number，在树中找到对应的叶子节点
	 */
	protected List<Node4AppendTree> GetLeavesFromFile(String inputFile) {
		List<Node4AppendTree> nodesNeedToAppend = new ArrayList<>();
		try {
			List<String> accNumList = FileUtils.readLines(new File(inputFile));
			HashSet<String> accNumSet = new HashSet<>(accNumList);
			EvolNodeUtil.recursiveIterateTreeLF(currentAppendingRoot, n -> {
				if (n.getChildCount() == 0 && accNumSet.contains(n.getAccessionNumber())) {
					nodesNeedToAppend.add(n);
				}
			});
		} catch (IOException e) {
			e.printStackTrace();
		}

		return nodesNeedToAppend;
	}

	/**
	 * 入口方法：args[0]=mainDataFile, args[1]=accessionNumFile, args[2]=inforFile,
	 * args[3]=numberOfTestSamples(数字)或inputFileString(文件路径)
	 */
	public static void main(String[] args) throws Exception {
		TreeAppenderDefaultImp.mainDataFile = new File(args[0]);
		TreeAppenderDefaultImp.accessionNumFile = new File(args[1]);
		TreeAppenderDefaultImp.inforFile = new File(args[2]);
		// 第4个参数：如果是数字则为numberOfTestSamples，如果是文件路径则为inputFileString
		try {
			numberOfTestSamples = Integer.parseInt(args[3]);
		} catch (NumberFormatException e) {
			inputFileString = args[3];
		}

		TreeAppenderDefaultImp.whetherSearchAccelerate = true;
		TreeAppenderDefaultImp.whetherMultiT4multiClades = true;
		TreeAppenderDefaultImp.SIZE_OF_THREADS = 8;
		TreeAppenderDefaultImp.whetherSearchLateralBranch = true;

		TreeAppenderDefaultImp testor = new TreeAppender4SpatiotemporalImportanceTestor();
		testor.runAnalysis();
	}

}
