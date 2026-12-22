package egps.module.ncov.analysis.treebuilder;

import static java.util.logging.Level.FINE;
import static java.util.logging.Level.FINEST;
import static java.util.logging.Level.INFO;
import static java.util.logging.Level.SEVERE;
import static java.util.logging.Level.WARNING;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.InputMismatchException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.polish.NotRoutinePolishment;
import egps.module.ncov.analysis.polish.RoutinePolishmentAfterAppendingSequences;
import egps.module.ncov.calculator.likelihood.InternalNodeTimeEstimator;
import egps.module.ncov.model.mutation.StateAfterMutationOperator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.model.ncov19.VirusStrainsMetaInfoReader;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;

/**
 * 
 * 在已有树上添加序列的核心实现方法，应对不同添加情况还有一些派生类，此类为父类。
 * 
 * @title TreeAppenderDefaultImp
 * @since 1.7
 *
 */
public class TreeAppenderDefaultImp {

	public static File inforFile = new File("totalDoc/currentDATA/lastInforFile/20210301/total-infor-sort.txt");
	public static File mainDataFile = new File("totalDoc/currentDATA/lastMainDataFiles/mainDataFile.txt");
	public static File accessionNumFile = new File("totalDoc/currentDATA/lastMainDataFiles/accessionNumbers.txt");
	public static File outputDir = new File("/Users/yudalang/Desktop/");

	public static File inputFile;

	public static boolean whetherSearchAccelerate = false;
	public static boolean whetherMultiT4multiClades = false;
	public static boolean whetherSearchLateralBranch = false;
	
	public static boolean whetherRunMinHashPolishment = false;
	public static boolean whetherRunPolishment = false;

	private static Logger log = Logger.getLogger(TreeAppenderDefaultImp.class.getName());

	/**
	 * 对待添加序列进行排序
	 */
	protected Comparator<SequenceAppendingEntery> inputSequencesComparator = new Comparator<SequenceAppendingEntery>() {
		@Override
		public int compare(SequenceAppendingEntery o1, SequenceAppendingEntery o2) {
			int ret = o1.date.compareTo(o2.date);

			if (ret == 0) {
				ret = o1.numberOfAmbiguousNucleotides - o2.numberOfAmbiguousNucleotides;
			}

			if (ret == 0) {
				ret = o1.mutationsAccording2RefGenome.size() - o2.mutationsAccording2RefGenome.size();
			}

			if (ret == 0) {
				ret = o2.accessionNumber.compareTo(o1.accessionNumber);
			}
			return ret;
		}
	};

	/**
	 * 有些时候，需要看看加入的数据是否是从头增加的。 例如有些情况下，需要递归调用 dealWithMutation的方法。
	 */
	protected StatesDissector globalStatesDissector = new StatesDissector();
	protected WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
	protected String refGenomeSequence = wholeGenomeRecover.getRefGenomeSequence();

	protected TreeAppender4SarsCov2ByTracingCalculator calculator = new TreeAppender4SarsCov2ByTracingCalculator();

	public static boolean isSearchWithRoot = true;
	protected Node4AppendTree currentAppendingRoot;
	protected Node4AppendTree imutableWholeRoot;

	protected TreeAppender4SarsCov2ByTracingSummary getGlobalSummary() {
		return calculator.getSummary();
	}

	protected NCov19Data<Node4BasicNCov19> data;
	/**
	 * 存放关于没有添加成功的可能存在潜在问题的序列的信息
	 */
	protected final List<String> strings4output = new LinkedList<>();
	protected final List<String> strings4appendTimes = new LinkedList<>();

	protected VirusStrainsMetaInfoReader readVirusStrainsInfo4Builder;

	private ThreadLocal<Boolean> shouldCheckTheNodeParentIsReseaonableLocal = new ThreadLocal<>();
	// private RoutinePolish_MergeSiblingsSharingSameMutations
	// mergeSiblingsSharingSameMutations = new
	// RoutinePolish_MergeSiblingsSharingSameMutations();

	protected boolean whetherTestUsedMemoryAndTime = false;
	protected final List<String> strings4memoryConsumption = new LinkedList<>();
	protected double usedMemoryInCGB;
	
	protected final int K_NUMBER_OF_ELEMENT_TO_KEEP = 2;
	protected BestPlaceToAppendHandler bestPlaceToAppendHandler = new BestPlaceToAppendHandler(
			K_NUMBER_OF_ELEMENT_TO_KEEP);
	
	protected ExecutorService executor;
	public static int SIZE_OF_THREADS = 1;

	protected class SequenceAppendingEntery {

		protected SequenceAppendingEntery() {

		}

		String accessionNumber;
		List<StateAfterMutation> stateAfterMutations;
		List<IMutation4Rec> mutationsAccording2RefGenome;

		LocalDate date;
		int numberOfAmbiguousNucleotides;

		@Override
		public String toString() {
			return accessionNumber + "\t" + stateAfterMutations + "\t" + mutationsAccording2RefGenome + "\t" + date
					+ "\t" + numberOfAmbiguousNucleotides;
		}

	}

	/**
	 * 
	 * 添加序列的入口方法
	 * 
	 * @title runAnalysis
	 * @since 1.7
	 * 
	 * @return
	 * @throws Exception
	 * @return Node4AppendTree
	 */
	public Node4AppendTree runAnalysis() throws Exception {
		long stime = System.currentTimeMillis();
		// 导入已有树，赋值给NCov19Data<Node4BasicNCov19> data
		importSarsCov2Data();
		
		if(whetherTestUsedMemoryAndTime) {
			Runtime runtime = Runtime.getRuntime();
			long usedMemory = runtime.totalMemory() - runtime.freeMemory();
			usedMemoryInCGB = usedMemory / (double)(1024 * 1024 * 1024);
			strings4memoryConsumption.add(String.valueOf(usedMemoryInCGB));
		}
		
		/*
		 * 从文件中获取要添加的序列的信息，存入List<SequenceAppendingEntery>。
		 * 注意：各派生类的此方法不同，通过不同类型的文件获取到List<SequenceAppendingEntery>。
		 */
		List<SequenceAppendingEntery> enteries = configSequences4Appending();
		
		if(whetherTestUsedMemoryAndTime) {
			Runtime runtime = Runtime.getRuntime();
			long usedMemory = runtime.totalMemory() - runtime.freeMemory();
			usedMemoryInCGB = usedMemory / (double)(1024 * 1024 * 1024);
			strings4memoryConsumption.add(String.valueOf(usedMemoryInCGB));
		}
		
//		if (enteries.isEmpty()) {
//			throw new Exception("No sequences need to appending, please check your input files.");
//		}
		

		if (whetherMultiT4multiClades) {
			executor = Executors.newFixedThreadPool(SIZE_OF_THREADS);
		}
		long etime = System.currentTimeMillis();
		System.out.println("Time taken to config Sequences before appending:" + (etime - stime) + "ms");
		
		// 将enteries内的每条序列添加到已有树上
		appendingSequences(enteries);
			
		if (whetherMultiT4multiClades) {
			executor.shutdown();
		}
		
		// polish步骤：去除当前枝的突变数超过150的节点.如果是内节点的话就整簇摘除，但一般不会形成这样的内节点，他们在还是叶子的时候就被移除了。
		//new RoutinePolish_DeleteNodeWithMutationsGreater150().polish(imutableWholeRoot);		
		
		if (whetherTestUsedMemoryAndTime && !strings4memoryConsumption.isEmpty()) {

			FileUtils.writeLines(new File("strings4memoryConsumption.txt"), strings4memoryConsumption, true);
		}
		
		return imutableWholeRoot;
	}

	// EPI_ISL_8097423
//	Set<String> set4debug = new HashSet<>(Arrays.asList("EPI_ISL_8097455", "EPI_ISL_8097435", "EPI_ISL_8097593"));

	protected void appendingSequences(List<SequenceAppendingEntery> enteries) throws Exception {
		
		if(!enteries.isEmpty()) {
			int index = 0;
			long stime3 = System.currentTimeMillis();
			TreeAppender4SarsCov2ByTracingSummary summary = getGlobalSummary();
			List<AppenderParameterObj> queryNodesInfo = prepareQueryNodes(enteries, summary);
			long etime3 = System.currentTimeMillis();
			System.out.println("Time taken to prepare query nodes:" + (etime3 - stime3) + "ms");
			readVirusStrainsInfo4Builder = null;
			
			long stime = System.currentTimeMillis();
			log.log(Level.INFO, "Total number of sequences to appending is {0}", queryNodesInfo.size());
			for(AppenderParameterObj oneQueryNodeInfo : queryNodesInfo) {
				index++;
				summary.refreshAppendingProcedure();
				log.info("==========================================================");
				log.log(Level.INFO, "This appending index {0}", index);
				log.log(INFO, "Start to appending query {0}", oneQueryNodeInfo.queryNode.getAccessionNumber());
				long oneQueryStime = System.currentTimeMillis();
				appendingOneSequence(oneQueryNodeInfo, globalStatesDissector);
				long oneQueryEtime = System.currentTimeMillis();
				
				if(whetherTestUsedMemoryAndTime) {
					StringJoiner sJoiner = new StringJoiner("\t");
					sJoiner.add(oneQueryNodeInfo.queryNode.getAccessionNumber())
							.add(String.valueOf(oneQueryEtime - oneQueryStime));
					strings4appendTimes.add(sJoiner.toString());
				}
								
				oneQueryNodeInfo = null;
				
				if(whetherTestUsedMemoryAndTime) {
					Runtime runtime = Runtime.getRuntime();
					long usedMemory = runtime.totalMemory() - runtime.freeMemory();
					usedMemoryInCGB = usedMemory / (double)(1024 * 1024 * 1024);
					strings4memoryConsumption.add(String.valueOf(usedMemoryInCGB));
				}
				
			}
			long etime = System.currentTimeMillis();
			System.out.println("Time taken to append all samples:" + (etime - stime) + "ms");
		}
				
		// If you want to export the node before infer internal node time
//		data.setRootNode(appendingRoot);
//		IOEncapsulator.exportRootNode2standardV2(data, new File("mainDataFile_beforeRunOpt.txt"),
//				new File("accessionNumbers_beforeRunOpt.txt"));		
		long stime2 = System.currentTimeMillis();		
		// 输出没有添加成功的可能存在潜在问题的序列
		StringJoiner sJoiner = new StringJoiner("\t");
		sJoiner.add("Type").add("Query").add("Date");
		strings4output.add(0, sJoiner.toString());
		FileUtils.writeLines(new File("putative_error_sequences.txt"), strings4output);

		if(whetherTestUsedMemoryAndTime) {
			StringJoiner sJoiner2appendTime = new StringJoiner("\t");
			sJoiner2appendTime.add("accNum").add("time");
			strings4appendTimes.add(0, sJoiner2appendTime.toString());
			FileUtils.writeLines(new File("append_sample_time.txt"), strings4appendTimes);
		}			
		
		runOptimalProcedure();	
		
		long etime2 = System.currentTimeMillis();
		System.out.println("Time taken to polish:" + (etime2 - stime2) + "ms");
		System.out.println("!!!! Now print all about the sequence appending types. !!!!");
		getGlobalSummary().printInformation(true);
	}

	/**
	 * 
	 * @MethodName: prepareQueryNodes
	 * @Description: 提前准备要添加序列的各种信息
	 * @author ydl,zjw
	 * @param enteries
	 * @param summary
	 * @return List<AppenderParameterObj>
	 * @date 2024-11-21 02:55:11
	 */
	protected List<AppenderParameterObj> prepareQueryNodes(List<SequenceAppendingEntery> enteries,
			TreeAppender4SarsCov2ByTracingSummary summary) {

		List<AppenderParameterObj> queryNodesInfo = new ArrayList<>();
		for (SequenceAppendingEntery sequenceAppendingEntery : enteries) {
			Node4AppendTree query = new Node4AppendTree();
			query.setAccessionNumber(sequenceAppendingEntery.accessionNumber);
			VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(query.getAccessionNumber());
			TreeAppenderHelper.assignQueryProperties(query, virusStrain);

			List<StateAfterMutation> refGenome2queryListOfStateAfterMutations = sequenceAppendingEntery.stateAfterMutations;
			List<IMutation4Rec> refGenome2queryListOfMutations = sequenceAppendingEntery.mutationsAccording2RefGenome;
			int numberOfAmbiguousNucleotides = sequenceAppendingEntery.numberOfAmbiguousNucleotides;

			AppenderParameterObj ret = new AppenderParameterObj();
			ret.refGenome2queryListOfMutations = refGenome2queryListOfMutations;
			ret.queryNode = query;
			ret.refGenome2queryListOfStateAfterMutations = refGenome2queryListOfStateAfterMutations;
			ret.numberOfAmbiguousNucleotides = numberOfAmbiguousNucleotides;
			queryNodesInfo.add(ret);
		}

		return queryNodesInfo;
	}
	

	protected AppenderParameterObj getBestTracingResult(StatesDissector statesDissector,
			AppenderParameterObj appenderParameterObj) {

		List<StateAfterMutation> refGenome2queryListOfStateAfterMutations = appenderParameterObj.refGenome2queryListOfStateAfterMutations;
		List<IMutation4Rec> refGenome2queryListOfMutations = appenderParameterObj.refGenome2queryListOfMutations;
		bestPlaceToAppendHandler.clear();
		RecordOfMinMismatchPair bestTracingResult = search4bestPlace2Appending(currentAppendingRoot,
				refGenome2queryListOfMutations, refGenome2queryListOfStateAfterMutations,
				appenderParameterObj.queryNode, statesDissector);
		if (bestTracingResult == null) {
			log.log(Level.SEVERE, "{0} may have many mutations! Please check it! Not append it to the tree!",
					new Object[] { appenderParameterObj.queryNode.getAccessionNumber() });
			return null;
		}

		Node4AppendTree targetNode = bestTracingResult.getTargetNode();
		log.log(Level.CONFIG, "Summary of search4bestPlace2Appending: Has closest target {0}", targetNode.getCGBID());
		if (targetNode.getChildCount() == 0) {
			log.log(Level.FINEST, "Closest target is leaf, accession number is {0}", targetNode.getAccessionNumber());
		}
		log.log(Level.CONFIG, "The minimum mismatch from target to query is {0}", bestTracingResult.getMinMismatch());

		appenderParameterObj.bestTracingResult = bestTracingResult;
		return appenderParameterObj;
	}
	
	/**
	 * 
	 * 添加一条序列的主方法
	 * 
	 * @title appendingOneSequence
	 * @since 1.7
	 * 
	 * @param sequenceAppendingEntery
	 * @param statesDissector
	 * @throws Exception
	 * @return void
	 */
	protected void  appendingOneSequence(AppenderParameterObj appenderParameterObj,
			StatesDissector statesDissector) throws Exception {

		if (appenderParameterObj == null) {
			return;
		}

		appenderParameterObj = getBestTracingResult(statesDissector, appenderParameterObj);		
		if (appenderParameterObj == null) {
			return;
		}
		
		int minMismatch = appenderParameterObj.bestTracingResult.getMinMismatch();
		if(whetherSearchAccelerate) {
			if (minMismatch > TreeBuilderParameter.MINI_MISMATCH_SEARCH_ACCELERATE_CUTOFF && 
					minMismatch < TreeBuilderParameter.STOP_SEARCH_ACCELERATE_THRESHOLD) {
				// 目前找到的最佳添加位置如果带有的minMismatch较大，大于3个。考虑可能是因为TOLERATE_DIFF_SITE_NUMBER_LINEAGE设置的太小跑偏了，将TOLERATE_DIFF_SITE_NUMBER_LINEAGE设置为7，再寻找一遍。
				log.log(Level.INFO, "Enter the re-search process, current mismatch is {0}, "
						+ "TOLERATE_DIFF_SITE_NUMBER_LINEAGE is 7.", minMismatch);
				TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE = 7;
				appenderParameterObj = getBestTracingResult(statesDissector, appenderParameterObj);
				TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE = 5;
			}else if (minMismatch >= TreeBuilderParameter.STOP_SEARCH_ACCELERATE_THRESHOLD ) {
				// 目前找到的最佳添加位置如果带有的minMismatch较大，大于等于STOP_SEARCH_ACCELERATE_THRESHOLD个，就不再使用LINEAGE加速策略
				log.log(Level.INFO, "Enter the re-search process, current mismatch is {0}, no acceleration.", minMismatch);
				whetherSearchAccelerate = false;
				appenderParameterObj = getBestTracingResult(statesDissector, appenderParameterObj);
				whetherSearchAccelerate = true;
			}
		}		

		nextStep2appending(statesDissector, appenderParameterObj, getGlobalSummary());		
	}

	protected void printRecordOfMinMismatchPair() {
		if (log.isLoggable(FINEST)) {
			List<RecordOfMinMismatchPair>[] topElement2record = bestPlaceToAppendHandler.getTopElement2record();
			log.finest("The top element found to be:");
			for (List<RecordOfMinMismatchPair> list : topElement2record) {
				int size = list.size();
				log.log(FINEST, "Size is {0}.", size);
				if (size > 20) {
					log.finest("Size is more than 20, so only first 20 elements will be displayed.");
					StringJoiner sJ = new StringJoiner(",");
					for (int i = 0; i < 20; i++) {
						RecordOfMinMismatchPair ele = list.get(i);
						sJ.add(ele.toString());
					}
					log.finest(sJ.toString());
				} else {
					log.finest(list.toString());
				}
			}
		}
	}
	
	protected void nextStep2appending(StatesDissector statesDissector, AppenderParameterObj prepareAndRunFirstStep,
			TreeAppender4SarsCov2ByTracingSummary summary) throws ParseException, Exception {
		RecordOfMinMismatchPair bestTracingResult = prepareAndRunFirstStep.bestTracingResult;
		List<IMutation4Rec> refGenome2queryListOfMutations = prepareAndRunFirstStep.refGenome2queryListOfMutations;
		Node4AppendTree query = prepareAndRunFirstStep.queryNode;
		List<StateAfterMutation> refGenome2queryListOfStateAfterMutations = prepareAndRunFirstStep.refGenome2queryListOfStateAfterMutations;

		/**
		 * 如果有模糊碱基就推断模糊碱基
		 */
		// Deal with ambiguous base
		Node4AppendTree targetNode = bestTracingResult.getTargetNode();
		Node4AppendTree parentTargetNode = (Node4AppendTree) targetNode.getParent();
		boolean changed = calculator.dealWithAmbiguousBases(targetNode, refGenome2queryListOfMutations, query,
				bestTracingResult);

		// 如果有碱基被删除了,那么就应该重新调整这个变量。因为原先的这个List<StateAfterMutation> 还是包含模糊碱基的。
		if (changed) {
			List<IMutation> intermediate = new LinkedList<>();
			for (IMutation4Rec iMutation : refGenome2queryListOfMutations) {
				intermediate.add(iMutation);
			}
			refGenome2queryListOfStateAfterMutations = wholeGenomeRecover.processAllMutation(intermediate);
			reInferMuts(statesDissector, bestTracingResult, refGenome2queryListOfStateAfterMutations, targetNode);
			log.log(FINE, "Has ambigugous neclotide in Q: novel number of mismatch is {0}",
					bestTracingResult.getMinMismatch());

		} else {
			List<StateAfterMutation> targetListOfStateAfterMutations = targetNode.getListOfStateAfterMutations();
			List<StateAfterMutation> parentTargetListOfStateAfterMutations = parentTargetNode
					.getListOfStateAfterMutations();
			int targetIndexOfAmbiguousBase = calculator.hasSiteContainsAmbiguousBase(targetListOfStateAfterMutations);
			int parentTargentIndexOfAmbiguousBase = calculator
					.hasSiteContainsAmbiguousBase(parentTargetListOfStateAfterMutations);
			if (targetIndexOfAmbiguousBase > -1 || parentTargentIndexOfAmbiguousBase > -1) {
				reInferMuts(statesDissector, bestTracingResult, refGenome2queryListOfStateAfterMutations, targetNode);
				log.log(FINE, "Has ambigugous neclotide in T: novel number of mismatch is {0}",
						bestTracingResult.getMinMismatch());
			}
		}

		log.finest("Start to append Q to the around of T");
		/**
		 * 开始实际去追加进化树，即将Query添加到Target位置附近（文档的第6部分） 不需要重新再生成一个ArrayList()
		 */
		query.setListOfStateAfterMutations(refGenome2queryListOfStateAfterMutations);

		// 设置后续是否进行父节点的时间验证
		shouldCheckTheNodeParentIsReseaonableLocal.set(Boolean.TRUE);

		if (bestTracingResult.isGetMinMismatchBySplit()) {
			appendingQuery2TargetDirectlyBySplit(bestTracingResult, query, statesDissector, summary);
		} else {
			try {
				log.finest("Enter the procedure of appending #appendingQuery2Target.");
				appendingQuery2Target(targetNode, query, bestTracingResult, statesDissector, summary,
						prepareAndRunFirstStep.numberOfAmbiguousNucleotides);
			} catch (Exception e) {
				log.severe("-------------------------------------------------------------------------");
				log.log(Level.SEVERE, "This is {0} Date is: {1}.",
						new Object[] { query.getAccessionNumber(), query.getLocalDate() });
				Collections.sort(refGenome2queryListOfMutations);
				log.log(Level.SEVERE, "refGenome2queryListOfMutations:\t{0}",
						MutationOperator.mutation4RecList2FullString(refGenome2queryListOfMutations));

				List<IMutation4Rec> list = new LinkedList<>();
				List<IMutation4Rec> mutation = bestTracingResult.getTargetNode().getMutations();
				if (mutation != null) {
					list.addAll(mutation);
				}
				Collections.sort(list);
				log.log(Level.SEVERE,
						"Closest result is : ID {0} MinNumberOfMismatch {1}. Target Mutations: {2} Name:{3}\t{4}",
						new Object[] { bestTracingResult.getTargetNode().getCGBID(), bestTracingResult.getMinMismatch(),
								MutationOperator.mutation4RecList2FullString(list),
								bestTracingResult.getTargetNode().getName(),
								bestTracingResult.getTargetNode().getAccessionNumber() });

				log.log(Level.SEVERE, "Target to query mutations:\t{0}",
						MutationOperator.mutation4RecList2FullString(bestTracingResult.getMutations()));

				throw e;
			}
		}

		Optional<Node4AppendTree> parentOpt = EvolNodeUtil.getParent(query);
		if (parentOpt.isPresent()) {
			Node4AppendTree parent = (Node4AppendTree) query.getParent();
			if (shouldCheckTheNodeParentIsReseaonableLocal.get()) {
				if (parent != currentAppendingRoot) {
					checkIfNodeTimeIsReasonable(parent, query);
				}			
			}
//			TreeAppenderHelper.assignCumulatedMutations(query, parent);
		} else {
			// 这种情况应该还是比较常见的
			log.info("Ooh, the node is not appending to the tree.");
		}

		log.finest("Finish the procedure of apending one sequence.");
	}

	/**
	 * 因为模糊碱基的关系，重新推断突变
	 * 
	 * @param statesDissector
	 * @param bestTracingResult
	 * @param refGenome2queryListOfStateAfterMutations
	 * @param targetNode
	 */
	private void reInferMuts(StatesDissector statesDissector, RecordOfMinMismatchPair bestTracingResult,
			List<StateAfterMutation> refGenome2queryListOfStateAfterMutations, Node4AppendTree targetNode) {
		List<IMutation4Rec> inferMutationsOfTwoListsOfStateAfterMutations = statesDissector
				.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(targetNode.getListOfStateAfterMutations(),
						refGenome2queryListOfStateAfterMutations, refGenomeSequence);

		List<IMutation4Rec> target2queryMutations = bestTracingResult.getMutations();
		target2queryMutations.clear();
		target2queryMutations.addAll(inferMutationsOfTwoListsOfStateAfterMutations);
		bestTracingResult.setMinMismatch(target2queryMutations.size());

		bestTracingResult.setShouldReInferMutationsInAppending(true);
	}

	/**
	 * 有些时候，添加完一条序列之后时间赋值会不合理，我们需要重新推断节点的时间。 但是有不能直接就调用局部推断时间的程序，否则太慢。
	 * 
	 * @param defendant 可能时间不合理的节点
	 * @param query
	 */
	private void checkIfNodeTimeIsReasonable(Node4AppendTree defendant, Node4AppendTree query) {

		int exp = getExpectedDaysAccording2mutCount(query.getMutations().size());
		long queryLeftPotential = exp - ChronoUnit.DAYS.between(defendant.getLocalDate(), query.getLocalDate());

		if (Math.abs(queryLeftPotential) > TreeBuilderParameter.TREE_NOT_REASONABLE_CRITERION_DAYS) {
			Node4AppendTree parentOfDefendant = EvolNodeUtil.getParent(defendant).get();
			long defendantPot = ChronoUnit.DAYS.between(parentOfDefendant.getLocalDate(), defendant.getLocalDate())
					- getExpectedDaysAccording2mutCount(defendant.getMutations().size());

			defendantPot += queryLeftPotential;

			log.log(WARNING, "The value for the defandant is {0}", defendantPot);
			if (Math.abs(defendantPot) > TreeBuilderParameter.TREE_NOT_REASONABLE_CRITERION_DAYS) {
				inferLocalDate4node(defendant);
			}
		}
	}

	/**
	 * 
	 * @param size 0 should return NEIGHBOR_CRITERION_DAYS
	 * @return
	 */
	private int getExpectedDaysAccording2mutCount(int size) {
		if (size == 0) {
			return TreeBuilderParameter.NEIGHBOR_CRITERION_DAYS;
		}
		return TreeBuilderParameter.getTheDaysNeeded4theNumberOfMuts()[size];
	}

	/**
	 * <pre>
	 *                                         |------
	 *    |------*                    |-------*|
	 * ---|              ====>     ---|        |------
	 *    |                           |
	 *    |-------                    |------------
	 * </pre>
	 * 
	 * 这个※的地方有可能是一个内节点
	 * 
	 * @param numberOfAmbiguousNucleotides
	 */
	protected void appendingQuery2TargetDirectlyBySplit(RecordOfMinMismatchPair bestTracingResult,
			Node4AppendTree query, StatesDissector statesDissector, TreeAppender4SarsCov2ByTracingSummary summary2) {

		log.finest(
				"The best node to appending is by Spliting the node, Enter method appendingQuery2TargetDirectlyBySplit()");

		Node4AppendTree targetNode = bestTracingResult.getTargetNode();
		LocalDate parentDate = EvolNodeUtil.getParent(targetNode).get().getLocalDate();

		if (query.getLocalDate().isAfter(parentDate)) {
			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type_special_appendByDirectSplit, bestTracingResult,
					query.getAccessionNumber());
			splitBranchToAddNewNodeLikeLeaf(targetNode, query, bestTracingResult, statesDissector, summary2);
		} else {
			log.finest("Because the date is not meet the command, so the sequence is not append to the existing tree.");
			summary2.error2appendingRecord(query.getAccessionNumber());
			error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type_special_appendByDirectSplit, targetNode,
					query, bestTracingResult);
		}
	}

	/**
	 * 查找最接近的节点的主要方法。
	 * 
	 * @param innerVirusNode
	 * @param refGenome2queryListOfMutations
	 * @param refGenome2queryState4pos2StateMap
	 * @param queryDate
	 * @param country
	 * @param region
	 * @return RecordOfMinMismatchPair : 最接近的内节点
	 */
	protected RecordOfMinMismatchPair search4bestPlace2Appending(Node4AppendTree innerVirusNode,
			List<IMutation4Rec> refGenome2queryListOfMutations,
			List<StateAfterMutation> refGenome2queryState4pos2StateMap, Node4AppendTree query,
			StatesDissector statesDissector) {

		//bestPlaceToAppendHandler.clear();//在getBestTracingResult已经clear过了
		if (isSearchWithRoot) {
			iterateSearch4nodesWithMinmunMismatch(innerVirusNode, refGenome2queryState4pos2StateMap, 1000000,
					refGenome2queryListOfMutations, statesDissector, bestPlaceToAppendHandler);
		} else {
			// 搜索起始点不是root时，传到iterateSearch4nodesWithMinmunMismatch应该是innerVirusNode的parent到query的突变
			Node4AppendTree parentOfInnerVirusNode = EvolNodeUtil.getParent(innerVirusNode).get();
			List<IMutation4Rec> parentOfInnerVirusNode2queryMutations = statesDissector
					.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
							parentOfInnerVirusNode.getListOfStateAfterMutations(), refGenome2queryState4pos2StateMap,
							refGenomeSequence);
			iterateSearch4nodesWithMinmunMismatch(innerVirusNode, refGenome2queryState4pos2StateMap, 1000000,
					parentOfInnerVirusNode2queryMutations, statesDissector, bestPlaceToAppendHandler);
		}

		if (log.isLoggable(FINEST)) {
			List<RecordOfMinMismatchPair>[] topElement2record = bestPlaceToAppendHandler.getTopElement2record();
			log.finest("The top element found to be:");
			for (List<RecordOfMinMismatchPair> list : topElement2record) {
				int size = list.size();
				log.log(FINEST, "Size is {0}.", size);
				if (size > 20) {
					log.finest("Size is more than 20, so only first 20 elements will be displayed.");
					StringJoiner sJ = new StringJoiner(",");
					for (int i = 0; i < 20; i++) {
						RecordOfMinMismatchPair ele = list.get(i);
						sJ.add(ele.toString());
					}
					log.finest(sJ.toString());
				} else {
					log.finest(list.toString());
				}
			}
		}

		RecordOfMinMismatchPair bestPlace = TreeAppenderHelper.screenBestPlaceFromCandidates(bestPlaceToAppendHandler,
				TreeBuilderParameter.getTheDaysNeeded4theNumberOfMuts(), query);
		return bestPlace;

	}

	protected void iterateSearch4nodesWithMinmunMismatch(Node4AppendTree currNode,
			List<StateAfterMutation> refGenome2queryState4pos2StateMap, int lineageMin,
			List<IMutation4Rec> parentTarget2queryMutationsStrict, StatesDissector statesDissector, BestPlaceToAppendHandler handler) {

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
	 * 
	 * @MethodName: search4nodesWithMinmunMismatch
	 * @Description: 计算当前节点与query的mismatch
	 * @author ydl,zjw
	 * @param currNode
	 * @param refGenome2queryState4pos2StateMap
	 * @param lineageMin
	 * @param parentTarget2queryMutationsStrict
	 * @param statesDissector void
	 * @return 
	 * @date 2024-07-22 02:29:53
	 */
	protected TwoTuple<Integer, List<IMutation4Rec>> search4nodesWithMinmunMismatch(Node4AppendTree currNode,
			List<StateAfterMutation> refGenome2queryState4pos2StateMap,
			List<IMutation4Rec> parentTarget2queryMutationsStrict, StatesDissector statesDissector, BestPlaceToAppendHandler handler) {

		List<StateAfterMutation> ListOfStateAfterMutations4currentNode = currNode.getListOfStateAfterMutations();

		/**
		 * 为了保持程序的可读性，我做了如下的取舍。 将裂开所需的属性单独生成一个类，而不是零散地挂在一边。
		 */
		// 20250424-yjn:这个列表后面都会赋值，这里仅申明，不用new占用空间。
		List<IMutation4Rec> candidate2queryMutsStrict;
		List<IMutation4Rec> curretNodeMutationsStrict = currNode.getMutations();
		List<IMutation4Rec> curretNodeMutations = MutationOperator.removeAmbiguousBaseMuts(curretNodeMutationsStrict);
		List<IMutation4Rec> parentTarget2queryMutations = MutationOperator
				.removeAmbiguousBaseMuts(parentTarget2queryMutationsStrict);
		int sizeOfCurrNodeMutsStrict = curretNodeMutationsStrict.size();
		int sizeOfCurrNodeMuts = MutationOperator.getMutationsCountWithoutAmbiguousBase(curretNodeMutationsStrict);
		// int sizeOfparentTarget2queryMuts = parentTarget2queryMutationsStrict.size();

		RecordOfMinMismatchPair recordBySplitTheMutationsOfCandidate = null;

		if (sizeOfCurrNodeMutsStrict == 0) {
			candidate2queryMutsStrict = parentTarget2queryMutationsStrict;
		} else if (sizeOfCurrNodeMutsStrict == 1) {
			if (MutationOperator.isAllMutsAreSNPStrictly(parentTarget2queryMutationsStrict, false)
					&& MutationOperator.isAllMutsAreSNPStrictly(curretNodeMutationsStrict, false)) {
				// 如果全部是SNP，直接通过P->Q和P->C突变列表推断C->Q
				candidate2queryMutsStrict = statesDissector.inferMutationsOfTwoListsOfMutsAreSNPStrictly(
						parentTarget2queryMutationsStrict, curretNodeMutationsStrict);
			} else {
				candidate2queryMutsStrict = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						ListOfStateAfterMutations4currentNode, refGenome2queryState4pos2StateMap, refGenomeSequence);
			}
		} else {
			// Candidate to query
			if (MutationOperator.isAllMutsAreSNPStrictly(parentTarget2queryMutationsStrict, false)
					&& MutationOperator.isAllMutsAreSNPStrictly(curretNodeMutationsStrict, false)) {
				// 如果全部是SNP，直接通过P->Q和P->C突变列表推断C->Q
				candidate2queryMutsStrict = statesDissector.inferMutationsOfTwoListsOfMutsAreSNPStrictly(
						parentTarget2queryMutationsStrict, curretNodeMutationsStrict);
			} else {
//				if (sizeOfCurrNodeMuts + sizeOfparentTarget2queryMuts < 5) {
//				// 如果P->Q和P->C的突变总和小于5，采用片段化的方式通过状态推断突变
//				candidate2queryMuts = statesDissector
//						.inferMutationsFromTwoStateListsIndelRestorableAccelateByMutations(
//								ListOfStateAfterMutations4currentNode, refGenome2queryState4pos2StateMap,
//								curretNodeMutations, parentTarget2queryMutations, refGenomeSequence, false);
//				} else {
//				candidate2queryMuts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutations(
//						ListOfStateAfterMutations4currentNode, refGenome2queryState4pos2StateMap, refGenomeSequence);
//				}
				candidate2queryMutsStrict = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						ListOfStateAfterMutations4currentNode, refGenome2queryState4pos2StateMap, refGenomeSequence);
			}

			Pair<List<IMutation4Rec>, List<IMutation4Rec>> intersectionAndComplement = TreeAppenderHelper
					.getIntersectionAndComplement(parentTarget2queryMutations, curretNodeMutations);
			Pair<List<IMutation4Rec>, List<IMutation4Rec>> intersectionAndComplementStrict = TreeAppenderHelper
					.getIntersectionAndComplement(parentTarget2queryMutationsStrict, curretNodeMutationsStrict);
			List<IMutation4Rec> commonMutsStrict = intersectionAndComplementStrict.getLeft();
			List<IMutation4Rec> commonMuts = intersectionAndComplement.getLeft();

			int mismatchToAdjIfBySplit = 0;

			int intersectionSize = commonMuts.size();
			int intersectionStrictSize = commonMutsStrict.size();
			if (intersectionStrictSize > 0 && intersectionStrictSize < sizeOfCurrNodeMutsStrict) {

				// indeed should split the mutations of Candidate
				List<IMutation4Rec> splitMutationPartAStrict = commonMutsStrict;
				// 注意这里的B是新的C->Q的突变，也就是Q挂到树上之后新的突变集合
				List<IMutation4Rec> splitMutationPartBStrict = intersectionAndComplementStrict.getRight();
				List<IMutation4Rec> splitMutationPartB = intersectionAndComplement.getRight();
				int querySpecificMismatch = splitMutationPartB.size();

				// mismatchToAdjIfBySplit = querySpecificMuts - candidateSpecificMuts
				mismatchToAdjIfBySplit = querySpecificMismatch - (sizeOfCurrNodeMuts - intersectionSize);

				recordBySplitTheMutationsOfCandidate = RecordOfMinMismatchPair.buildRecord(true, currNode,
						mismatchToAdjIfBySplit, querySpecificMismatch, candidate2queryMutsStrict,
						splitMutationPartAStrict, splitMutationPartBStrict);
			}
		}


		int candidate2queryMutsSize = MutationOperator.getMutationsCountWithoutAmbiguousBase(candidate2queryMutsStrict);
		int currMismatch = candidate2queryMutsSize;


		boolean isMismatchOfSplitAndNonSplitNOTSame = true;
		if (recordBySplitTheMutationsOfCandidate != null) {
			int misMatchOfRecordBySplit = recordBySplitTheMutationsOfCandidate.getMinMismatch();
			if (misMatchOfRecordBySplit < currMismatch) {
				currMismatch = misMatchOfRecordBySplit;
			}
			isMismatchOfSplitAndNonSplitNOTSame = misMatchOfRecordBySplit != currMismatch;
			handler.addOneEntery(misMatchOfRecordBySplit, recordBySplitTheMutationsOfCandidate, false,
					currNode, Integer.MIN_VALUE, null, null, null);
		}

		if (isMismatchOfSplitAndNonSplitNOTSame) {
			// log.finest("Found the situation the mismatch of split and non-split is the
			// same.");
			// 注意这里也要把 splitMutationPartB传入进去
			handler.addOneEntery(candidate2queryMutsSize, null, false, currNode, Integer.MIN_VALUE,
					candidate2queryMutsStrict, null, parentTarget2queryMutationsStrict);
			// 注意如何裂开和不裂开的mismatch相同的话，那么我们直接用裂开的record。
			// 直接就不考虑不裂开的情况了。
		}

		TwoTuple<Integer, List<IMutation4Rec>> twoTuple = new TwoTuple<>(currMismatch, candidate2queryMutsStrict);

		return twoTuple;
	}


	protected List<SequenceAppendingEntery> configSequences4Appending() {
		List<SequenceAppendingEntery> ret = new ArrayList<>();

		// following are examples
		SequenceAppendingEntery entery1 = new SequenceAppendingEntery();
		entery1.accessionNumber = "EPI_ISL_1090177";
		entery1.mutationsAccording2RefGenome = new LinkedList<>();
		entery1.stateAfterMutations = new LinkedList<>();
		entery1.date = LocalDate.now();
		entery1.numberOfAmbiguousNucleotides = 1;
		ret.add(entery1);

		SequenceAppendingEntery entery2 = new SequenceAppendingEntery();
		entery2.accessionNumber = "EPI_ISL_1090175";
		entery2.mutationsAccording2RefGenome = new LinkedList<>();
		entery2.stateAfterMutations = new LinkedList<>();
		entery2.date = LocalDate.now().minusDays(3);
		entery2.numberOfAmbiguousNucleotides = 2;
		ret.add(entery2);

		Collections.sort(ret, inputSequencesComparator);

		log.info(ret.toString());
		// 不能直接使用这个方法，这个异常就是为了防止直接调用这里的方法。
		// 子类应该要重载这个方法
		throw new UnsupportedOperationException();
	}

	/**
	 * 
	 * 1. 除去已存在于树上的查询序列防止出现重复 2.检查突变数目是否远超理论阈值 3.对待添加序列进行排序
	 * 
	 * @title removeDuplicationAndSort
	 * @since 1.7
	 * 
	 * @param listSequence2appending
	 * @return void
	 */
	protected void removePutativeErrorSeqsAndSort(List<SequenceAppendingEntery> listSequence2appending) {
		// 根据accession number，从需要添加的序列中删除进化树上已经有的序列
		List<Node4AppendTree> leaves = EvolNodeUtil.getLeaves(imutableWholeRoot);
		Set<String> leafAccessionNumbers = new HashSet<>(leaves.size());
		for (Node4AppendTree ele : leaves) {
			leafAccessionNumbers.add(ele.getAccessionNumber());
		}

		double reciprocalMutationRatePerGenomePerDay = 1 / TreeBuilderParameter.getMutationRatePerGenomePerDay();
		LocalDate startDate = LocalDate.of(2019, 12, 30);

		Iterator<SequenceAppendingEntery> iterator = listSequence2appending.iterator();
		outerLoop: while (iterator.hasNext()) {
			SequenceAppendingEntery next = iterator.next();

			// 1.根据isolate strain，从需要添加的序列中删除进化树上已经有的序列
			if (leafAccessionNumbers.contains(next.accessionNumber)) {
				log.log(WARNING, "Remove the duplicated sequence according to accessionNumber: {0}",
						next.accessionNumber);
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add(
						TreeAppender4SarsCov2ByTracingSummary.type_special_duplicatedSequenceAccordingToAccessionNumber);
				sJoiner.add(next.accessionNumber);
				sJoiner.add(next.date.toString());
				strings4output.add(sJoiner.toString());
				iterator.remove();
				continue;
			}

			// 2.删除突变太多的记录
			// 变异位点超过一定个数的样本，从2019-12-30开始到收集日期，这个变异位点数量远远超过理论的变异位点数量。
			List<IMutation4Rec> mutationsAccording2RefGenome = next.mutationsAccording2RefGenome;
			LocalDate date = next.date;
			long between = ChronoUnit.DAYS.between(startDate, date);
			int expectedMutationsCount = (int) (between / reciprocalMutationRatePerGenomePerDay);
			int mutationCount = mutationsAccording2RefGenome.size();
			if (mutationCount - expectedMutationsCount >= 130) {
				log.log(WARNING, "Remove the sequences that has too many mutations (greater 130 then ref genome) : {0}",
						next.accessionNumber);
				log.log(FINEST, "expected #mutations {0} , while total is {1}",
						new Object[] { expectedMutationsCount, mutationCount });
				log.log(FINEST, "Display header of mutations: {0}",
						mutationsAccording2RefGenome.subList(0, 5).toString());
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_tooManyMutationsCompared2RefGenome);
				sJoiner.add(next.accessionNumber);
				sJoiner.add(next.date.toString());
				strings4output.add(sJoiner.toString());
				iterator.remove();
				continue;
			}

			// 3.计算每条需要添加序列的模糊位点数，删除模糊碱基过多的样本
			int numberOfAmbiguousNucleotides = calculator.getNumberOfAmbiguousNucleotides(next.stateAfterMutations);
			if (numberOfAmbiguousNucleotides > TreeBuilderParameter.TOLERATE_AMBIGUOUS_NUECLOTIDE) {
				log.log(WARNING,
						"!!!!!!!!!!!!!!!!!!!!!!!!!!{0} contains too much ambiguous site: remove the sequence due to the ambiguous nucleotide!!!!!!!!!!!!!!!!!!!!!",
						next.accessionNumber);
				log.log(WARNING, "This is in the before process, numberOfAmbiguousNucleotides is {0}.",
						numberOfAmbiguousNucleotides);
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_tooManyAmbiguousNucleotide);
				sJoiner.add(next.accessionNumber);
				sJoiner.add(next.date.toString());
				strings4output.add(sJoiner.toString());
				iterator.remove();
				continue;
			}
			next.numberOfAmbiguousNucleotides = numberOfAmbiguousNucleotides;

			List<IMutation4Rec> muts = next.mutationsAccording2RefGenome;
			for (IMutation4Rec m : muts) {
				if (MutationOperator.isDeletion(m)) {
					if (m.getAncestralState().length() > 1000) {
						// 4.删除有太长deletion的样本
						log.log(WARNING, "{0}'s deletion is too long!", next.accessionNumber);
						log.log(FINEST, "Too long deletion are as follows: {0}", m.getFullInformation());
						StringJoiner sJoiner = new StringJoiner("\t");
						sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_tooLongDeletion);
						sJoiner.add(next.accessionNumber);
						sJoiner.add(next.date.toString());
						strings4output.add(sJoiner.toString());
						iterator.remove();
						continue outerLoop;
					}
				}

				if (MutationOperator.isInsertion(m)) {
					if (m.getDerivedState().length() > 1000) {
						// 5.删除有太长insertion的样本
						log.log(WARNING, "{0}'s insertion is too long!", next.accessionNumber);
						log.log(FINEST, "Too long insertion are as follows: {0}", m.getFullInformation());
						StringJoiner sJoiner = new StringJoiner("\t");
						sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_tooLongInsertion);
						sJoiner.add(next.accessionNumber);
						sJoiner.add(next.date.toString());
						strings4output.add(sJoiner.toString());
						iterator.remove();
						continue outerLoop;
					}
				}
			}
		}

		// 对待添加序列进行排序
		Collections.sort(listSequence2appending, inputSequencesComparator);
	}

	/**
	 * 
	 * 数据读取和相关初始化
	 * 
	 * @title importSarsCov2Data
	 * @since 1.7
	 * 
	 * @throws Exception
	 * @return void
	 */
	protected void importSarsCov2Data() throws Exception {

		log.finest("Start to loading data ...");
		readVirusStrainsInfo4Builder = new VirusStrainsMetaInfoReader();
		readVirusStrainsInfo4Builder.loadVirusStrainsInfo(inforFile);

		log.log(Level.FINEST, " Loading main data file: {0} ", mainDataFile.getName());
		data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accessionNumFile);
		double genomoWideMutationRatePerSitePerYear = Double.parseDouble(data.getMutationRateValues().get(0).second);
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

		// 初始化polish参数中的突变速率相关的属性
		TreeBuilderParameter.setMutationRatePerGenomePerDay(mutationRatePerGenomePerDay);
		TreeBuilderParameter.setTheDaysNeeded4theNumberOfMuts(theDaysNeeded4theNumberOfMuts);

		// 获取根
		Node4BasicNCov19 basicRoot = data.getRootNode();
		// 初始化size
		EvolNodeUtil.initializeSize(basicRoot);
		
		// 将节点从Node4BasicNCov19的数据类型转换成添加程序需要的Node4AppendTree类型
		imutableWholeRoot = CGBNodeUtil.convertBasicNode2appendNode(basicRoot);
		imutableWholeRoot.setCumulatedMutations(new LinkedList<>());
		currentAppendingRoot = OutgroupOperator.getSARSCov2MRCA(imutableWholeRoot);
		
		LocalDate[] latestHolder = { readVirusStrainsInfo4Builder.getMostRecentCollectionLocalDate() };
		if (latestHolder[0] == null) {
		    latestHolder[0] = LocalDate.MIN;
		}
		EvolNodeUtil.recursiveIterateTreeIF(currentAppendingRoot, n -> {
			if (n.getChildCount() == 0 && n.getLocalDate().isAfter(latestHolder[0])) {
				latestHolder[0] = n.getLocalDate();
			}
		});
		LocalDate mostRecentCollectionLocalDate = latestHolder[0];
		// 初始化时间推断器
		TreeBuilderParameter
				.setInternalNodeTimeEstimator(InternalNodeTimeEstimator.getEstimatorInstance(LocalDate.of(2019, 7, 1),
						mutationRatePerGenomePerDay, mostRecentCollectionLocalDate, readVirusStrainsInfo4Builder));
		
		// 初始化已有树的属性
		initializeProperties(imutableWholeRoot, false);
	
		/**
		 * 如果想要更换搜索的节点，那么从这里设置
		 */
//		Optional<Node4BasicNCov19> pickOneNode = CGBNodeUtil.pickOneNodeAccording2AccOrCGB(imutableWholeRoot, "CGB4673823.4762664");
//		if (pickOneNode.isPresent()) {
//			currentAppendingRoot = (Node4AppendTree) pickOneNode.get();
//		} else {
//			throw new InputMismatchException("can not found sars cov 2 mrca");
//		}
//		isSearchWithRoot = false;
//		TOLERATE_DIFF_SITE_NUMBER_LINEAGE = 3;

		log.log(INFO, "SarsCov2 mrca is {0} ; size is {1}",
				new Object[] { currentAppendingRoot.getCGBID(), currentAppendingRoot.getSize() });
		log.log(INFO, "Search accelerate tolerate {0}", TreeBuilderParameter.TOLERATE_DIFF_SITE_NUMBER_LINEAGE);

		log.finest("Finish loading data.");

	}

	protected void runOptimalProcedure() throws Exception {
		// 下面这些输出的代码可以用来debug
		{
			data.setRootNode(imutableWholeRoot);
			File outMainFile = new File("mainDataFile_before_runOptimalProcedure.main.txt");
			File outAccFile = new File("accessionNumbers_before_runOptimalProcedure.acc.txt");
			try {
				IOEncapsulator.exportRootNode2standardV2(data, outMainFile, outAccFile);
			} catch (IOException | ParseException e1) {
				e1.printStackTrace();
			}
		}

		imutableWholeRoot.setCumulatedMutations(new ArrayList<>());
		runOptimalProcedure(imutableWholeRoot);
	}

	/**
	 * 
	 * 传入的参数是病毒的MRCA，而不是传入其子节点。
	 * 
	 * @param node
	 * @throws Exception
	 */
	protected void runOptimalProcedure(Node4BasicNCov19 node) throws Exception {
		
		if (whetherRunPolishment) {
			
			if (whetherRunMinHashPolishment) {
				log.finest("Running complete polish=====================================");
				// 跑一次完整的polish
				NotRoutinePolishment notRoutinePolishment = new NotRoutinePolishment();
				notRoutinePolishment.runAnalysis((Node4AppendTree) node);
			} else {
				log.finest("Running simple polish=====================================");
				RoutinePolishmentAfterAppendingSequences polishment = new RoutinePolishmentAfterAppendingSequences();
				polishment.polish(node);
			}
		}				

		IOEncapsulator.initializeCGBIDs(node);
		Node4AppendTree temp = (Node4AppendTree) node;

		try {
			initializeProperties(temp, true);
		} catch (Exception e) {
			log.log(SEVERE, "Parse list of mutations error!", e);
			log.info("Start to export data because of the parsing error.");
			if (data != null && imutableWholeRoot != null) {
				data.setRootNode(imutableWholeRoot);
				File outMainFile = new File("mainDataFile_error.main.txt");
				File outAccFile = new File("accessionNumbers_err.acc.txt");
				try {
					IOEncapsulator.exportRootNode2standardV2(data, outMainFile, outAccFile);
				} catch (IOException | ParseException e1) {
					e1.printStackTrace();
				}
			}
			log.info("Finish to export data because of the parsing error.");
			throw e;
		}

	}

	public NCov19Data<?> getData() {
		return data;
	}

	/**
	 * 
	 * 以node为根的树的属性初始化。
	 * 如果shouldCompare为true，会比较节点的stateAfterMutation和根据突变转换的stateAfterMutation.对添加程序进行验证时设置为true。
	 * 
	 * @title initializeProperties
	 * @since 1.7
	 * 
	 * @param node
	 * @param shouldCompare
	 * @throws ParseException
	 * @return void
	 */
	protected void initializeProperties(Node4AppendTree node, boolean shouldCompare) throws ParseException {

		List<IMutation4Rec> cumulatedMutations = node.getCumulatedMutations();

		List<IMutation4Rec> mutation = node.getMutations();
		if (mutation != null) {
			for (IMutation4Rec mm : mutation) {
				cumulatedMutations.add(mm);
			}
		}

		List<StateAfterMutation> listOfStateAfterMutations = new ArrayList<>();

		for (IMutation tMutation : cumulatedMutations) {
			try {
				wholeGenomeRecover.processOneMutation(tMutation, listOfStateAfterMutations);
			} catch (ParseException e) {
				// 处理再抛出
				log.log(SEVERE, "This is node {0} , acc number is {1} ",
						new Object[] { node.getCGBID(), node.getAccessionNumber() });
				log.severe("Cumulated Mutations are: ");
				log.severe(MutationOperator.mutation4RecList2FullString(cumulatedMutations));

				throw e;
			}
		}
		int childCount = node.getChildCount();
		if (childCount == 0) {
			// 20250422：在append过程中不存储节点的累积突变了，这里计算只是为了获取stateAfterMutation,用完就能赋空
			node.setCumulatedMutations(null);
		}

		List<StateAfterMutation> memorySaveStates = MutationOperator
				.useStateAfterMutationFactoryClone(listOfStateAfterMutations);
		Collections.sort(memorySaveStates);
		if (shouldCompare && node.getListOfStateAfterMutations() != null) {
			Collections.sort(node.getListOfStateAfterMutations());

			// 比较根据突变恢复的stateAfterMutation和添加过程中生成的stateAfterMutation是否一致
			if (!Objects.equals(memorySaveStates, node.getListOfStateAfterMutations())) {
				log.log(SEVERE, "This is node {0} , acc number is {1} ",
						new Object[] { node.getCGBID(), node.getAccessionNumber() });

				log.severe("See following list, first is new inferred, next is appended.");
				log.severe(StateAfterMutationOperator.stateList2FullString(memorySaveStates));
				log.severe(StateAfterMutationOperator.stateList2FullString(node.getListOfStateAfterMutations()));
				throw new InputMismatchException("The new infered states is different from old. ");
			}
		}

		node.setListOfStateAfterMutations(memorySaveStates);
		// log.trace("end infer states:\t"+node.getCGBID()+"\t"+node.getID() +
		// "\t"+node.getAccessionNumber());



		// 下面这部分为根据子节点国家身份信息判定能够给内节点赋值国家省份信息
		boolean useCountry = true, useProvince = true;
		LinkedList<String> contryStrings = new LinkedList<>();
		LinkedList<String> regionStrings = new LinkedList<>();
		if (childCount > 0) {

			int size = 0;
			for (int i = 0; i < childCount; i++) {
				Node4AppendTree child = (Node4AppendTree) node.getChildAt(i);
				child.setCumulatedMutations(new LinkedList<>(cumulatedMutations));

				// 20250422：在append过程中不存储节点的累积突变了，这里计算只是为了获取stateAfterMutation,用完就能赋空				
				node.setCumulatedMutations(null);

				// 子节点的属性初始化
				initializeProperties(child, shouldCompare);

				String countryName = child.getCountryName();
				String province = child.getProvince();

				if (countryName == null || countryName.isEmpty()) {
					useCountry = false;
				}

				if (province == null || province.isEmpty()) {
					useProvince = false;
				}

				if (useCountry) {
					contryStrings.add(countryName);
				}
				if (useProvince) {
					regionStrings.add(province);
				}

				size += child.getSize();
			}

			if (useCountry) {
				String countryName = contryStrings.getFirst();
				for (String string : contryStrings) {
					if (!countryName.equals(string)) {
						countryName = null;
						break;
					}
				}

				if (countryName != null) {
					node.setCountryName(countryName);
				}
			}
			if (useProvince) {
				String regionName = regionStrings.getFirst();
				for (String string : contryStrings) {
					if (!regionName.equals(string)) {
						regionName = null;
						break;
					}
				}

				if (regionName != null) {
					node.setProvince(regionName);
				}
			}

			node.setSize(size);
		} else {
			node.setSize(1);
		}

	}

	/**
	 * <pre>
	 * 在找到了target后，将Query添加到树上的实现方法
	 * 
	 * 总共有如下的一些情况（较为复杂，可查看说明文档）：
	 * 
	 * 1 targetNode如果是内节点 1.1 targetNode与addedNode 无差异 ：
	 * addedNode直接加到targetNode后面，并且 addedNode的长度为0，addedNode突变什么的都不用赋值。 1.2
	 * targetNode与addedNode 有差异 ： addedNode直接加到targetNode后面，并且
	 * addedNode的长度即为差异突变，addedNode即为差异突变。
	 * 
	 * 2 targetNode如果是叶子节点 2.1 targetNode与addedNode 无差异 ：addedNode与targetNode并列放置。
	 * 2.2 targetNode与addedNode 有差异 ：那么就是下列这种情况：
	 * 
	 * 
	 *              |------- a                                    |---------a
	 *     |--------|                                    |--------|
	 *     |        |------- b                           |        |---------b
	 *     |                               ==>           |
	 *     |                                             |        |------- c
	 *     |        |------- c                           |        |
	 *     |--------|                                    |--------|
	 *              |---------d                                   |                 |----d (targetNode)
	 *                                                            |---(mergedNode)--|
	 *                                                                              |----e (addedNode)
	 * </pre>
	 * 
	 * @title dealWithMutation
	 * @createdDate 2020-11-26 09:56
	 * @lastModifiedDate 2020-11-26 09:56
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param targetNode                     : The closest node with query sequence.
	 * @param queryNode                      : Node of added sequence.
	 * @param refGenome2queryListOfMutations
	 * @param recordOfMinMismatchPair
	 * @param queryStates
	 * @param summary2
	 * @return void
	 */
	protected void appendingQuery2Target(Node4AppendTree targetNode, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, StatesDissector statesDissector,
			TreeAppender4SarsCov2ByTracingSummary summary2, int numberOfAmbiguousNucleotides) {

		int mismatch = recordOfMinMismatchPair.getMinMismatch();

		boolean isTargetNodeIsLeaf = targetNode.getChildCount() == 0;

		if (isTargetNodeIsLeaf) {
			if (mismatch == 0) {
				log.finest("Enter the leaf node identical.");
				dealWithMutation4LeafIdentical(targetNode, queryNode, recordOfMinMismatchPair, statesDissector,
						summary2);
			} else {
				log.finest("Enter the leaf node with diff.");
				dealWithMutation4LeafWithDiff(targetNode, queryNode, recordOfMinMismatchPair, statesDissector,
						summary2);
			}
		} else {
			if (mismatch == 0) {
				log.finest("Enter the internal node identical.");
				dealWithMutation4InternalNodeIdentical(targetNode, queryNode, recordOfMinMismatchPair, statesDissector,
						summary2);
			} else {
				log.finest("Enter the internal node with diff.");
				dealWithMutation4InternalNodeWithDiff(targetNode, queryNode, recordOfMinMismatchPair, statesDissector,
						summary2);
			}

		}

	}

	private void dealWithMutation4LeafWithDiff(Node4AppendTree targetNode, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, StatesDissector statesDissector,
			TreeAppender4SarsCov2ByTracingSummary summary2) {

		Node4AppendTree parentNode = EvolNodeUtil.getParent(targetNode).get();
		LocalDate parentDate = parentNode.getLocalDate();
		LocalDate queryDate = queryNode.getLocalDate();

		if (queryDate.isAfter(parentDate)) {
			log.log(Level.FINEST,
					"Enter the sit 1.2.1 direct from dealWithMutation4LeafWithDiff. isShouldReInferMutationsInAppending {0}.",
					recordOfMinMismatchPair.isShouldReInferMutationsInAppending());
			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type1_2_1, recordOfMinMismatchPair,
					queryNode.getAccessionNumber());

			List<IMutation4Rec> mutsOfNodeOfInterest2query = null;

			if (recordOfMinMismatchPair.isShouldReInferMutationsInAppending()
					|| calculator.hasSiteContainsAmbiguousBase(parentNode.getListOfStateAfterMutations()) > -1) {
				log.warning("Should check for this");
				mutsOfNodeOfInterest2query = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						parentNode.getListOfStateAfterMutations(), queryNode.getListOfStateAfterMutations(),
						wholeGenomeRecover.getRefGenomeSequence());
			} else {
				mutsOfNodeOfInterest2query = recordOfMinMismatchPair.getSplitMutationPartB();

			}
			addQueryToNodeOfInterestAQTNI(parentNode, queryNode, recordOfMinMismatchPair, targetNode,
					mutsOfNodeOfInterest2query, statesDissector,
					recordOfMinMismatchPair.isShouldReInferMutationsInAppending());
		} else {
			summary2.error2appendingRecord(queryNode.getAccessionNumber());
			error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type1_2_2, targetNode, queryNode,
					recordOfMinMismatchPair);
		}

	}

	private void dealWithMutation4LeafIdentical(Node4AppendTree targetNode, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, StatesDissector statesDissector,
			TreeAppender4SarsCov2ByTracingSummary summary2) {

		Node4AppendTree parentNode = EvolNodeUtil.getParent(targetNode).get();
		LocalDate parentDate = parentNode.getLocalDate();
		LocalDate queryDate = queryNode.getLocalDate();

		if (queryDate.isAfter(parentDate)) {
			log.finest("enter the Sit 1.1.1");
			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type1_1_1, recordOfMinMismatchPair,
					queryNode.getAccessionNumber());
			addQueryToNodeOfInterestAQTNI(parentNode, queryNode, recordOfMinMismatchPair, targetNode,
					targetNode.getMutations(), statesDissector, false);
		} else {
			summary2.error2appendingRecord(queryNode.getAccessionNumber());
			error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type1_1_2, targetNode, queryNode,
					recordOfMinMismatchPair);
		}

	}

	protected void addQueryToNodeOfInterestAQTNI(Node4AppendTree nodeOfInterest, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, Node4AppendTree assistant,
			List<IMutation4Rec> mutsOfNodeOfInterest2query, StatesDissector statesDissector,
			boolean hasTolerateAmbiNucl) {

		if(mutsOfNodeOfInterest2query.size() > TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH) {
			error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type_special_tooManyMutationsInOneBranch, nodeOfInterest, queryNode,
					recordOfMinMismatchPair);
			log.log(Level.SEVERE,"{0} has too many mutations! Mutation size is {1)", new Object[] { queryNode.getAccessionNumber(), mutsOfNodeOfInterest2query.size() });
			return;
		}
		
		if (assistant == null || assistant.getMutations().isEmpty() || mutsOfNodeOfInterest2query.isEmpty()) {
			// nothing to do
		} else {
			// 也就是
			// !mutsOfNodeOfInterest2query.isEmpty() && assistant != null &&
			// !assistant.getMutations().isEmpty()
			List<IMutation4Rec> assistantMuts = assistant.getMutations();

			Pair<List<IMutation4Rec>, List<IMutation4Rec>> intersectionAndComplement = TreeAppenderHelper
					.getIntersectionAndComplement(mutsOfNodeOfInterest2query, assistantMuts);
			List<IMutation4Rec> commonMutations = intersectionAndComplement.getLeft();

			if (log.isLoggable(FINEST)) {
				// 这样的话就不会直接调用了
				log.log(Level.FINEST, "Muts of assistant {0}",
						MutationOperator.mutation4RecList2FullString(assistantMuts));
				log.log(Level.FINEST, "Muts of nodeOfInterest2query {0}",
						MutationOperator.mutation4RecList2FullString(mutsOfNodeOfInterest2query));
			}

			if (commonMutations.size() == 0) {
				
				if(recordOfMinMismatchPair.getMinMismatch() != mutsOfNodeOfInterest2query.size()) {
					log.finest("The deletion position of Assistant node contains many query to interest node mutation positions.");
					Node4AppendTree newParent = new Node4AppendTree();
					newParent.setMutations(assistantMuts);
					assistant.setMutations(new ArrayList<>());
					queryNode.setMutations(recordOfMinMismatchPair.getMutations());

					nodeOfInterest.removeChild(assistant);
					nodeOfInterest.addChild(newParent);

					newParent.addChild(assistant);
					newParent.addChild(queryNode);
					TreeAppenderHelper.assignValues(newParent, queryNode.getLocalDate());

					inferLocalDate4node(newParent);
					return;
				}
				
				// 不用处理，是正常现象
				log.finest("No intesection for the muts between muts NodeOfInterest->Query and muts of assistant node");
			} else if (commonMutations.size() == assistantMuts.size()) {
				log.finest("The muts NodeOfInterest->Query contains muts of assistant node");
				// NodeOfInterest -> Q 包含 NodeOfInterest to Assistant
				Node4AppendTree newParent = new Node4AppendTree();
				newParent.setMutations(commonMutations);

				assistantMuts.clear();

				queryNode.setMutations(intersectionAndComplement.getRight());

				nodeOfInterest.removeChild(assistant);
				nodeOfInterest.addChild(newParent);

				newParent.addChild(assistant);
				newParent.addChild(queryNode);
				TreeAppenderHelper.assignValues(newParent, queryNode.getLocalDate());

				inferLocalDate4node(newParent);
				return;
			} else {
				Node4AppendTree newParent = new Node4AppendTree();
				if (hasTolerateAmbiNucl) {
					log.finest(
							"Should looklook, Intesection for the muts between muts NodeOfInterest->Query and muts of assistant node");
					// NodeOfInterest -> Q 包含 NodeOfInterest to Assistant
					newParent.setMutations(commonMutations);
					assistantMuts.removeAll(commonMutations);

					queryNode.setMutations(intersectionAndComplement.getRight());

					nodeOfInterest.removeChild(assistant);
					nodeOfInterest.addChild(newParent);

					newParent.addChild(assistant);
					newParent.addChild(queryNode);
					TreeAppenderHelper.assignValues(newParent, queryNode.getLocalDate());

					inferLocalDate4node(newParent);

				} else {
					// 详细解释见添加文档（V20）的AQTNI部分，大约位于文档的364-366之间
					log.finest(
							"There is overlap between indels, leading to common mutations.");				
					newParent.setMutations(assistantMuts);
					assistant.setMutations(new ArrayList<>());
					queryNode.setMutations(recordOfMinMismatchPair.getMutations());

					nodeOfInterest.removeChild(assistant);
					nodeOfInterest.addChild(newParent);

					newParent.addChild(assistant);
					newParent.addChild(queryNode);
					TreeAppenderHelper.assignValues(newParent, queryNode.getLocalDate());

					inferLocalDate4node(newParent);
				}
				// do not forget to return.
				return;
			}
		}

		// 这个突变的赋值步骤千万不要忘记啊啊啊
		queryNode.setMutations(mutsOfNodeOfInterest2query);

		// 先把query接在nodeOfInterest后面,并进行突变赋值
		nodeOfInterest.addChild(queryNode);
		TreeAppenderHelper.assignValues(queryNode, queryNode.getLocalDate());

		// 在query添加后，判定是否需要提取一个无突变的内节点，判定前需要将无突变的sibling先拆掉
		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(nodeOfInterest);
		for (Node4BasicNCov19 c : children) {
			// 如果子节点是带有无突变的内枝，需要把内枝拆掉，同时后面进行拓扑结构重推断
			if (c.getChildCount() != 0 && c.getMutations().size() == 0) {
				Node4BasicNCov19[] childrenArray = EvolNodeUtil.getChildrenArray(c);
				nodeOfInterest.removeChild(c);
				c.removeAllChild();
				for (Node4BasicNCov19 cc : childrenArray) {
					nodeOfInterest.addChild(cc);
				}
			}
		}

//		boolean neededCheckParentdate=TreeAppenderHelper.generateNoMutInternalNode(nodeOfInterest,mutsOfNodeOfInterest2query.size(),TreeBuilderParameter.getInternalNodeTimeEstimator());

		boolean neededCheckParentdate = TreeAppenderHelper.generateNoMutInternalNode(nodeOfInterest);
		shouldCheckTheNodeParentIsReseaonableLocal.set(neededCheckParentdate);
	}

	private void dealWithMutation4InternalNodeWithDiff(Node4AppendTree targetNode, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, StatesDissector statesDissector,
			TreeAppender4SarsCov2ByTracingSummary summary2) {

		LocalDate targetDate = targetNode.getLocalDate();
		LocalDate queryDate = queryNode.getLocalDate();

		Node4AppendTree parentNode = EvolNodeUtil.getParent(targetNode).get();
		LocalDate parentDate = parentNode.getLocalDate();

		if (queryDate.isAfter(targetDate)) {
			log.finest("Enter the Sit 2.2.1");
			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type2_2_1, recordOfMinMismatchPair,
					queryNode.getAccessionNumber());
			addQueryToNodeOfInterestAQTNI(targetNode, queryNode, recordOfMinMismatchPair, null,
					recordOfMinMismatchPair.getMutations(), statesDissector,
					recordOfMinMismatchPair.isShouldReInferMutationsInAppending());
		} else if (queryDate.isAfter(parentDate)) {
			log.finest("Enter the Sit 2.2.2");
			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type2_2_2, recordOfMinMismatchPair,
					queryNode.getAccessionNumber());
			/**
			 * 进入Sit 1.2.1过程，但是该过程同AQTNI
			 */
			List<IMutation4Rec> mutsOfNodeOfInterest2query = null;

			if (recordOfMinMismatchPair.isShouldReInferMutationsInAppending()
					|| calculator.hasSiteContainsAmbiguousBase(parentNode.getListOfStateAfterMutations()) > -1) {
				log.warning("Should check for this");
				mutsOfNodeOfInterest2query = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						parentNode.getListOfStateAfterMutations(), queryNode.getListOfStateAfterMutations(),
						wholeGenomeRecover.getRefGenomeSequence());
			} else {
				mutsOfNodeOfInterest2query = recordOfMinMismatchPair.getSplitMutationPartB();
			}

			addQueryToNodeOfInterestAQTNI(parentNode, queryNode, recordOfMinMismatchPair, targetNode,
					mutsOfNodeOfInterest2query, statesDissector,
					recordOfMinMismatchPair.isShouldReInferMutationsInAppending());
		} else {
			log.finest("Enter the Sit 2.2.3");
//			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type2_2_3, recordOfMinMismatchPair,
//					queryNode.getAccessionNumber());
			// 输出不可能的情况
			summary2.error2appendingRecord(queryNode.getAccessionNumber());
			error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type2_2_3, targetNode, queryNode,
					recordOfMinMismatchPair);
		}

	}

//
//	private void process4Sit12211(Node4AppendTree targetNode, Node4AppendTree queryNode,
//			RecordOfMinMismatchPair recordOfMinMismatchPair, StatesDissector statesDissector,
//			TreeAppender4SarsCov2ByTracingSummary summary2) {
//
//		LocalDate targetDate = targetNode.getLocalDate();
//		LocalDate queryDate = queryNode.getLocalDate();
//
//		List<IMutation4Rec> target2queryMutations = recordOfMinMismatchPair.getMutations();
//
//		// 必须要去掉，否则会有问题，不需要这么做
////		target2queryMutations.removeAll(targetNode.getMutations());
//
//		if (queryDate.isAfter(targetDate)) {
//			// new Way to simplify the process
//			log.finest("Enter the sit 1.2.2.1.1.1");
//			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type1_2_2_1_1_1, recordOfMinMismatchPair,
//					queryNode.getAccessionNumber());
//			appendingQueryWithEssentialSit2211(targetNode, queryNode, target2queryMutations);
//		} else {
//			Node4AppendTree parentNode = EvolNodeUtil.getParent(targetNode).get();
//			LocalDate parentDate = parentNode.getLocalDate();
//
//			log.finest("Enter the sit 1.2.2.1.1.2");
//			if (queryDate.isAfter(parentDate)) {
//				log.finest("Enter the sit 1.2.2.1.1.2.1");
//
//				int size = targetNode.getMutations().size();
//				int criterion2split = getExpectedDaysAccording2mutCount(size) + NEIGHBOR_CRITERION_DAYS;
//				long branchLengthOfTarget = ChronoUnit.DAYS.between(parentDate, targetDate);
//
//				if (branchLengthOfTarget >= criterion2split) {
//					log.finest("Enter the sit Sit 1.2.2.1.1.2.1.1");
//					summary2.record(TreeAppender4SarsCov2ByTracingSummary.type1_2_2_1_1_2_1_1, recordOfMinMismatchPair,
//							queryNode.getAccessionNumber());
//
//					Node4AppendTree newParent = new Node4AppendTree();
//					newParent.setMutations(targetNode.getMutations());
//					targetNode.setMutations(new ArrayList<>());
//					queryNode.setMutations(target2queryMutations);
//
//					parentNode.removeChild(targetNode);
//					parentNode.addChild(newParent);
//					newParent.addChild(queryNode);
//					newParent.addChild(targetNode);
//
//					assignValues(newParent, queryNode.getLocalDate());
//					inferLocalDate4node(newParent);
//
//				} else {
//					log.finest("Enter the sit Sit 1.2.2.1.1.2.1.2");
//					summary2.record(TreeAppender4SarsCov2ByTracingSummary.type1_2_2_1_1_2_1_2, recordOfMinMismatchPair,
//							queryNode.getAccessionNumber());
//
//					queryNode.setMutations(target2queryMutations);
//					targetNode.addChild(queryNode);
//					// 必须要重新推断，否则时间会出现问题
//					inferLocalDate4node(targetNode);
//				}
//
//			} else {
//				log.finest("Enter the sit 1.2.2.1.1.2.2");
//				error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type1_2_2_1_1_2_2, targetNode, queryNode,
//						recordOfMinMismatchPair);
//			}
//
//		}
//
//	}

	/**
	 * 以裂开的方式来添加进化树
	 * 
	 * @param targetNode
	 * @param queryNode
	 * @param recordOfMinMismatchPair
	 * @param statesDissector
	 * @param summary2
	 * @param numberOfAmbiguousNucleotides
	 */
	protected void splitBranchToAddNewNodeLikeLeaf(Node4AppendTree targetNode, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, StatesDissector statesDissector,
			TreeAppender4SarsCov2ByTracingSummary summary2) {

		Node4AppendTree parentOfTarget = (Node4AppendTree) targetNode.getParent();
		List<StateAfterMutation> parentOfTListOfStateAfterMutations = parentOfTarget.getListOfStateAfterMutations();
		// 如果没有模糊碱基那么直接可以用已经算好的核苷酸
		// 注意，我们不仅需要查看Q有没有模糊碱基，还要看一下P有没有，这个信息在RecordOfMinMismatchPair类里面

		Node4AppendTree newParent = new Node4AppendTree();
		if (recordOfMinMismatchPair.isShouldReInferMutationsInAppending()) {
			List<IMutation4Rec> mutationsOfTarget = targetNode.getMutations();

			List<IMutation4Rec> mutationsOfTargetParent2query = statesDissector
					.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(parentOfTListOfStateAfterMutations,
							queryNode.getListOfStateAfterMutations(), wholeGenomeRecover.getRefGenomeSequence());

			log.log(Level.FINEST, "splitBranchToAddNewNodeLikeLeaf() with has ambiguous nucleotides.",
					mutationsOfTargetParent2query);

			Pair<List<IMutation4Rec>, List<IMutation4Rec>> intersectionAndComplement = TreeAppenderHelper
					.getIntersectionAndComplement(mutationsOfTargetParent2query, mutationsOfTarget);
			List<IMutation4Rec> commonMutations = intersectionAndComplement.getLeft();

			if(intersectionAndComplement.getRight().size() > TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH) {
				error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type_special_tooManyMutationsInOneBranch, targetNode, queryNode,
						recordOfMinMismatchPair);
				log.log(Level.SEVERE,"{0} has too many mutations! Mutation size is {1)", new Object[] { queryNode.getAccessionNumber(), intersectionAndComplement.getRight().size() });
				return;
			}
			
			mutationsOfTarget.removeAll(commonMutations);
			newParent.setMutations(commonMutations);

			targetNode.setMutations(mutationsOfTarget);
			queryNode.setMutations(intersectionAndComplement.getRight());

			parentOfTarget.removeChild(targetNode);
			parentOfTarget.addChild(newParent);
			newParent.addChild(targetNode);
			newParent.addChild(queryNode);
		} else {
			log.finest("splitBranchToAddNewNodeLikeLeaf() with no ambiguous nucleotides.");
			List<IMutation4Rec> commonMuts = recordOfMinMismatchPair.getSplitMutationPartA();
			List<IMutation4Rec> querySpecificMuts = recordOfMinMismatchPair.getSplitMutationPartB();

			if(querySpecificMuts.size() > TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH) {
				error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type_special_tooManyMutationsInOneBranch, targetNode, queryNode,
						recordOfMinMismatchPair);
				log.log(Level.SEVERE,"{0} has too many mutations! Mutation size is {1)", new Object[] { queryNode.getAccessionNumber(), querySpecificMuts.size() });
				return;
			}
			
			newParent.setMutations(commonMuts);

			targetNode.getMutations().removeAll(commonMuts);
			queryNode.setMutations(querySpecificMuts);

			parentOfTarget.removeChild(targetNode);
			parentOfTarget.addChild(newParent);
			newParent.addChild(targetNode);
			newParent.addChild(queryNode);
		}
		TreeAppenderHelper.assignValues(newParent, queryNode.getLocalDate());
		inferLocalDate4node(newParent);
	}

	private void dealWithMutation4InternalNodeIdentical(Node4AppendTree targetNode, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair, StatesDissector statesDissector,
			TreeAppender4SarsCov2ByTracingSummary summary2) {

		LocalDate targetDate = targetNode.getLocalDate();
		LocalDate queryDate = queryNode.getLocalDate();

		Node4AppendTree parentNode = EvolNodeUtil.getParent(targetNode).get();
		LocalDate parentDate = parentNode.getLocalDate();

		if (queryDate.isAfter(targetDate)) {
			log.finest("Enter the Sit 2.1.1");
			List<IMutation4Rec> emptyList = new ArrayList<>();
			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type2_1_1, recordOfMinMismatchPair,
					queryNode.getAccessionNumber());
			addQueryToNodeOfInterestAQTNI(targetNode, queryNode, recordOfMinMismatchPair, null, emptyList,
					statesDissector, false);
		} else if (queryDate.isAfter(parentDate)) {
			log.finest("Enter the Sit 2.1.2");
			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type2_1_2, recordOfMinMismatchPair,
					queryNode.getAccessionNumber());
			/**
			 * 进入Sit 1.1.1过程，但是该过程同AQTNI
			 */
			addQueryToNodeOfInterestAQTNI(parentNode, queryNode, recordOfMinMismatchPair, targetNode,
					targetNode.getMutations(), statesDissector, false);
		} else {
			log.finest("Enter the Sit 2.1.3");
//			summary2.record(TreeAppender4SarsCov2ByTracingSummary.type2_1_3, recordOfMinMismatchPair,
//					queryNode.getAccessionNumber());
			// 输出不可能的情况
			summary2.error2appendingRecord(queryNode.getAccessionNumber());
			error2appendingNode(TreeAppender4SarsCov2ByTracingSummary.type2_1_3, targetNode, queryNode,
					recordOfMinMismatchPair);
		}

	}

	protected synchronized void error2appendingNode(String type, Node4AppendTree targetNode, Node4AppendTree queryNode,
			RecordOfMinMismatchPair recordOfMinMismatchPair) {

		log.log(Level.INFO, "Enter the Sit error2appendingNode , type is {0} ", type);
		StringJoiner sJoiner = new StringJoiner("\t");
		sJoiner.add(type).add(queryNode.getAccessionNumber()).add(queryNode.getLocalDate().toString());
		strings4output.add(sJoiner.toString());
	}

//	private void mergeSameMutationsWithSiblingsIfNeeded(Node4AppendTree queryNode) {
//		List<IMutation4Rec> queryMutations = queryNode.getMutations();
//		if (queryMutations.isEmpty()) {
//			return;
//		}
//
//		Node4AppendTree parent = EvolNodeUtil.getParent(queryNode).get();
//		List<Node4AppendTree> children = EvolNodeUtil.getChildren(parent);
//		for (Node4AppendTree node : children) {
//			if (node == queryNode) {
//				continue;
//			}
//
//			// i.e. sibling
//			List<IMutation4Rec> mutations = node.getMutations();
//			if (!mutations.isEmpty()) {
//				List<IMutation4Rec> intersection = new LinkedList<>(mutations);
//				intersection.retainAll(queryMutations);
//
//				if (!intersection.isEmpty()) {
//
//					Node4AppendTree createdNode = mergeSiblingsSharingSameMutations
//							.dealWithTransferNodes(parent.getChildCount(), intersection, queryNode, node, parent);
//
//					log.log(Level.SEVERE,
//							"The merge event has happen, please check if previous has : repeat the process!! Let parent to be the target.");
//
//					if (createdNode != null) {
//						assignNodeWithStatesAndMuts(createdNode);
//						// 重新赋值内节点的时间，但是看起来不需要，因为上面的方法自己就会推断一次。
//						// inferLocalDate4node(createdNode);
//					}
//					return;
//				}
//			}
//		}
//
//	}

	/**
	 * 
	 * @param node
	 * @return 返回是否已经推断出来被赋值了
	 */
//	public boolean inferLocalDate4nodeSimpleButQuick(Node4AppendTree node) {
//		Node4BasicNCov19 parentNode = (Node4BasicNCov19) node.getParent();
//		long epochDayOfEarliest4LateDate = LocalDate.MAX.toEpochDay();
//		// 注意: 这个lateDate应该是最早的
//		Node4BasicNCov19 nodeWithLateDate = null;
//
//		LocalDate start = parentNode.getLocalDate();
//		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(node);
//
//		for (Node4BasicNCov19 child : children) {
//			long epochDay = child.getLocalDate().toEpochDay();
//			if (epochDay < epochDayOfEarliest4LateDate) {
//				epochDayOfEarliest4LateDate = epochDay;
//				nodeWithLateDate = child;
//			}
//		}
//
//		LocalDate end = nodeWithLateDate.getLocalDate();
//		long between = ChronoUnit.DAYS.between(start, end);
//		if (between < 2) {
//			log.log(Level.SEVERE,
//					"The date interval of node {0} to assign date is too narrow (< 2), we direct assig the late one",
//					node.getCGBID());
//			node.setLocalDate(end);
//			return false;
//		} else if (between == 2) {
//			node.setLocalDate(start.plusDays(1));
//		} else {
//			int maxJudgeDays = (int) (ChronoUnit.DAYS.between(start, end));
//
//			double[] logliOfNode = internalNodeTimeEstimator
//					.getLogLiklihoodAccordingToObsNumberOfMuts(node.getMutations().size());
//
//			
//			double maxValue = Integer.MIN_VALUE;
//			int bestJudgeDays = 0;
//			for (int i = 1; i < maxJudgeDays; i++) {
//				double likeli = logliOfNode[i];
//				log.log(Level.FINEST, "judge day is {0} , logLikelihood  of node is {1}",
//						new Object[] { i, String.valueOf(likeli) });
//				for (Node4BasicNCov19 child : children) {
//					LocalDate localDate = child.getLocalDate();
//					int t = (int) (ChronoUnit.DAYS.between(start, localDate) - i);
//					int obsMuts = child.getMutations().size();
//					double[] childLikeLi = internalNodeTimeEstimator.getLogLiklihoodAccordingToObsNumberOfMuts(obsMuts);
//					double childLikeli = childLikeLi[t];
//					likeli += childLikeli;
//
//					log.log(Level.FINEST,
//							"judge day is {0} , child {1} , branch length is {2} child logLil {3},cumulated logLikelihood is {4}",
//							new Object[] { i, child.getCGBID(), t, String.valueOf(childLikeli),
//									String.valueOf(likeli) });
//				}
//
//				if (likeli > maxValue) {
//					maxValue = likeli;
//					bestJudgeDays = i;
//				}
//				log.log(Level.FINEST, "judge day is {0} , all logLikelihood is {1}",
//						new Object[] { i, String.valueOf(likeli) });
//			}
//
//			log.log(Level.FINEST, "Best judge day is {0} and maximun logLikelihood is {1}",
//					new Object[] { bestJudgeDays, String.valueOf(maxValue) });
//			node.setLocalDate(start.plusDays(bestJudgeDays));
//		}
//
//		return true;
//
//	}

	/**
	 * 
	 * @param node: This is node need to infer time.
	 */
	protected void inferLocalDate4node(Node4AppendTree node) {
		TreeBuilderParameter.getInternalNodeTimeEstimator().inferLocalDate4node(node);
		shouldCheckTheNodeParentIsReseaonableLocal.set(Boolean.FALSE);
	}

}
