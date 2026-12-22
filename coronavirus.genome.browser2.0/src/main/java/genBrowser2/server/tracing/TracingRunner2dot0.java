package genBrowser2.server.tracing;

import java.awt.Dimension;
import java.io.File;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.InputMismatchException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.tuple.Triple;

import egps.common.model.datatransfer.TwoTuple;
import egps.common.util.obtain.TopElementFinder;
import egps.module.evoldistoperator.util.QuickDistUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.msaoperator.io.seqFormat.parser.EGPSFastaReader;
import egps.module.ncov.analysis.tracing.PairwiseGlobalSequenceAligner;
import egps.module.ncov.analysis.tracing.SequencePreparer;
import egps.module.ncov.analysis.tracing.SimpleTracingResultRecord;
import egps.module.ncov.analysis.tracing.TracingResultRecord;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.NeededResource4SARSCov2;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.sample.DirectGridBasedTreeGenerater;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithFullOperations;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithFullOperationsForTracing;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithOperation1;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithOperationForTracing;
import genBrowser2.server.ByteInformationDecoder;
import genBrowser2.server.CGB2dot0PropertyCarrier;
import genBrowser2.server.ReturnInformationHeaderEm;
import genBrowser2.server.getsampletree.SampleCalculateHelper;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;

/**
 * CGB2.0后端运行的Tracing计算类
 * 
 * @title TracingRunner2dot0
 * @createdDate 2023-03-29 20:25
 * @lastModifiedDate 2023-03-29 20:25
 * @author yjn
 * @since 1.7
 * 
 */
public class TracingRunner2dot0 {
	Logger logger = Logger.getLogger(getClass().getName());

	protected final CGB2dot0PropertyCarrier carrier;
	protected SampleCalculateHelper sampleCalculateHelper;

	/**
	 * 相对于CGB1.0的版本不需要stateAfterMutation的map，但还是需要一个WholeGenomeRecover0304，用于生成query的stateAfterMutation
	 */
	protected WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
	protected StatesDissector statesDissector = new StatesDissector();

	protected final int AMBIGUOUS_NUCLETIDE_STRATEGY_TOLERATE_AMBIGUITY = 0;
	protected final int AMBIGUOUS_NUCLETIDE_STRATEGY_STRICT_COMPARISON = 1;
	protected final int AMBIGUOUS_NUCLETIDE_STRATEGY_DISCARD_SITES = 2;

	public TracingRunner2dot0(CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier) {
		this.carrier = cgb2dot0PropertyCarrier;
		sampleCalculateHelper = cgb2dot0PropertyCarrier.getSampleCalculateHelper();
	}

	/**
	 * 
	 * 读取fasta,获取query的信息并初始化query的stateList
	 * 
	 * @title initializeQueryStateAndAlignedRef
	 * @createdDate 2024-09-18 20:57
	 * @lastModifiedDate 2024-09-18 20:57
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param tracingParameters2dot0
	 * @return
	 * @throws Exception
	 * @return Map<String,List<StateAfterMutation>>
	 */
	protected Map<String, List<StateAfterMutation>> initializeQueryStateAndAlignedRef(
			TracingParameters2dot0 tracingParameters2dot0) throws Exception {

//		========1.读取fasta文件，若没比对进行比对=============================
		File queryFastaFile = tracingParameters2dot0.getFastaFile();

		List<TwoTuple<String, String>> alignedSequenceWithoutRefSeq = null;
		String alignedRefGenomeString = null;

		boolean hasRefSeqName = false, isAligned = true;

		LinkedHashMap<String, String> readFastaDNASequence = EGPSFastaReader.readFastaDNASequence(queryFastaFile);
		int alignedLengthIfPossible = 0;
		int index = 0;
		for (Entry<String, String> entry : readFastaDNASequence.entrySet()) {
			if (NeededResource4SARSCov2.REFERENCE_GENOME_ID.equals(entry.getKey())) {
				hasRefSeqName = true;
			}
			if (index == 0) {
				alignedLengthIfPossible = entry.getValue().length();
			} else {
				isAligned = (alignedLengthIfPossible == entry.getValue().length());
			}
			index++;
		}

		if (hasRefSeqName && isAligned) {
			// The input is already aligned
			alignedSequenceWithoutRefSeq = new ArrayList<>();

			for (Entry<String, String> ele : readFastaDNASequence.entrySet()) {
				String seqName = ele.getKey();
				if (seqName.startsWith(NeededResource4SARSCov2.REFERENCE_GENOME_ID)) {
					alignedRefGenomeString = ele.getValue().toUpperCase();
				} else {
					TwoTuple<String, String> twoTuple = new TwoTuple<>(seqName, ele.getValue());
					alignedSequenceWithoutRefSeq.add(twoTuple);
				}
			}
		} else {
			// align and collect the sequences
			SequencePreparer sequencePreparer = new SequencePreparer();
			// 将序列合并写到temp_fasta_file_for_mafft.fasta中
			sequencePreparer.mergeTheFile(queryFastaFile);
			PairwiseGlobalSequenceAligner pairwiseGlobalSequenceAligner = new PairwiseGlobalSequenceAligner();
			alignedSequenceWithoutRefSeq = pairwiseGlobalSequenceAligner
					.alignAndGetResults(new File(SequencePreparer.TEMP_FASTA_FILE));
			alignedRefGenomeString = pairwiseGlobalSequenceAligner.getRefAlignedGenomeString().toUpperCase();

			sequencePreparer = null;
			pairwiseGlobalSequenceAligner = null;
		}

		logger.fine("Start to compare with alignedSequenceWithoutRefSeq!");
		// =========2.获取每条query的stateList===================================

		Map<String, List<StateAfterMutation>> queryName2StateMap = new HashMap<>();
		// 遍历每一条比对好的序列
		for (TwoTuple<String, String> twoTuple : alignedSequenceWithoutRefSeq) {
			String queryName = twoTuple.first;
			String querySequence = twoTuple.second.toUpperCase();

			if (alignedRefGenomeString.length() != querySequence.length()) {
				logger.log(Level.SEVERE,
						"Aligning process has errors! Ref length: {0} new string length: {1}. This means the input sequences are not aligened.",
						new Object[] { alignedRefGenomeString.length(), querySequence.length() });

				throw new InputMismatchException("Your input sequences are not aligned, please check your input.");
			}

			int constrainedFromLocation = NeededResource4SARSCov2.analysisStartPos;
			int constrainedToLocation = NeededResource4SARSCov2.analysisEndPos;
			List<IMutation4Rec> refGenome2queryMuts = MutationOperator.getPairwiseSeqMutationsGui(
					wholeGenomeRecover.getRefGenomeSequence(), alignedRefGenomeString, querySequence,
					constrainedFromLocation, constrainedToLocation);
			logger.log(Level.INFO, "Query: {0} ", new Object[] { queryName });
			logger.log(Level.FINE, "{0}    refGenome2queryListOfStateAfterMutations:  {1}",
					new Object[] { queryName, refGenome2queryMuts.toString() });

			final List<StateAfterMutation> queryStates = wholeGenomeRecover
					.processAllMutation(MutationOperator.imutation4Rect2Imutation(refGenome2queryMuts));
			queryName2StateMap.put(queryName, queryStates);

		}

		return queryName2StateMap;
	}

	protected TracingResults tracing(NCov19Data<GraphicsNode> sarsCov2Data, TracingParameters2dot0 tracingParameters)
			throws Exception {
		// 从ParametersBean里读取各个参数
		int ambiguousNucletideStrategy = tracingParameters.getAmbiguousNucletideStrategy();
		int numOfRecords2Keep = tracingParameters.getNumberOfRecord2keep();
		SampleParameters sampleParameters = tracingParameters.getSampleParameters();

		TracingResults results = new TracingResults();

		// ======== 1. 根据SampleParameters获取总体树（总体树可能经历过过滤）和总体树的StateList================

		// 根据sampleParameters获取新的根
		Dimension dimension = new Dimension();
		dimension.width = (int) (sampleParameters.width * 0.01 * sampleParameters.x_axix_one_pix_per_node);
		dimension.height = (int) (sampleParameters.height * 0.01 * sampleParameters.y_axix_one_pix_per_node);
		CGBID queryCgbid = CGBID.build(sampleParameters.CGBID);
		int firstID = queryCgbid.getFirstID();
		int secondID = queryCgbid.getSecondID();

		// 获取感兴趣的子树的根
		ByteInformationDecoder byteInformationDecoder = carrier.getByteInformationDecoder();
		MinimalismNode novelRoot = byteInformationDecoder.getInterestedNode(firstID, secondID);

		DirectGridBasedTreeGenerater treeGeneraterNoUserOperation = new DirectGridBasedTreeGenerater(
				byteInformationDecoder);
		DirectGridBasedTreeGeneraterWithOperationForTracing treeGeneraterWithUserOperation1 = new DirectGridBasedTreeGeneraterWithOperationForTracing(
				byteInformationDecoder);
		DirectGridBasedTreeGeneraterWithFullOperationsForTracing treeGeneraterWithUserOperationFull = new DirectGridBasedTreeGeneraterWithFullOperationsForTracing(
				byteInformationDecoder);
		Triple<DirectGridBasedTreeGenerater, DirectGridBasedTreeGeneraterWithOperationForTracing, DirectGridBasedTreeGeneraterWithFullOperationsForTracing> branchAsTimeTreeGenerater = Triple
				.of(treeGeneraterNoUserOperation, treeGeneraterWithUserOperation1, treeGeneraterWithUserOperationFull);
		/**
		 * 对于Tracing来说，可以分成两类抽样器，有过滤操作和没有过滤操作的,没有过滤操作就直接搜索传入的novelRoot即可。
		 * 在下面的判定语句中需要根据两类情况完成如下几件事情： 1. 选择树生成器。 2.如果是进行过滤的需要打上valide标签，供生成stateList时使用
		 *
		 */
		DirectGridBasedTreeGenerater currentTreeGenerater = null;
		// 记录是否经历过过滤，后面遍历树时进行节点是否保留的判定
		boolean checkFiltered = false;
		if (sampleParameters.hasFilterOrCollapseOperations()) {
			// 选择树生成器
			DirectGridBasedTreeGeneraterWithFullOperationsForTracing right = branchAsTimeTreeGenerater.getRight();
			sampleCalculateHelper.assembleFullOperations(sampleParameters.userOperatorRecoder,
					right.getUserOperations());
			currentTreeGenerater = right;

			// 进行过滤操作，给节点打上validate标签。
			currentTreeGenerater.filterDataWithoutSampling(novelRoot);
			checkFiltered = true;

		} else {
			currentTreeGenerater = new DirectGridBasedTreeGenerater(byteInformationDecoder);
		}

//      ==================2. 读取query的信息===================

		Map<String, List<StateAfterMutation>> queryName2StateMap = initializeQueryStateAndAlignedRef(tracingParameters);

//		=================3. 进行tracing的搜索==================

		List<SimpleTracingResultRecord> tracingResultRecords = getAllTracingResultRecords(ambiguousNucletideStrategy,
				numOfRecords2Keep, novelRoot, currentTreeGenerater, checkFiltered, queryName2StateMap);

		// =============4.生成要返回的树=============================================
		// 叶子数量少于NO_NEEDTO_SAMPLE_CRITERION时，直接返回总体树。当数量多时，将Tracing后记录追加到SelfSelectedNodes参数中，在进行抽样。

		if (novelRoot.nodeSize >= currentTreeGenerater.NO_NEEDTO_SAMPLE_CRITERION) {

			// 大于NO_NEEDTO_SAMPLE_CRITERION时，将Tracing后记录追加到SelfSelectedNodes参数中，再进行抽样。这样保证这些targets一定被抽出。
			String[] orignalSelfSelectedNode = sampleParameters.getUserOperatorRecoder().getSelfSelectedNodes();

			String[] selfSelectedNodesPlusTracingTarget;
			int orignalSelfSelectedNodeArrayLength = 0;
			if (orignalSelfSelectedNode != null) {
				orignalSelfSelectedNodeArrayLength = orignalSelfSelectedNode.length;
				selfSelectedNodesPlusTracingTarget = new String[orignalSelfSelectedNodeArrayLength
						+ tracingResultRecords.size()];
			} else {
				selfSelectedNodesPlusTracingTarget = new String[tracingResultRecords.size()];
			}
			for (int i = 0; i < orignalSelfSelectedNodeArrayLength; i++) {
				selfSelectedNodesPlusTracingTarget[i] = orignalSelfSelectedNode[i];
			}
			for (int i = 0; i < tracingResultRecords.size(); i++) {
				selfSelectedNodesPlusTracingTarget[orignalSelfSelectedNodeArrayLength + i] = tracingResultRecords.get(i)
						.getTarget();
			}
			// 要记得重新设置一下，因为重新new了数组，不是引用
			sampleParameters.getUserOperatorRecoder().setSelfSelectedNodes(selfSelectedNodesPlusTracingTarget);

		}

		// 根据新的SampleParameters重新赋值树生成器
		if (sampleParameters.hasFilterOrCollapseOperations()) {
			DirectGridBasedTreeGeneraterWithFullOperations right = branchAsTimeTreeGenerater.getRight();
			sampleCalculateHelper.assembleFullOperations(sampleParameters.userOperatorRecoder,
					right.getUserOperations());
			currentTreeGenerater = right;
		} else if (sampleParameters.hasUserMarkRecords()) {
			DirectGridBasedTreeGeneraterWithOperation1 middle = branchAsTimeTreeGenerater.getMiddle();
			sampleCalculateHelper.assembleFullOperations(sampleParameters.userOperatorRecoder,
					middle.getUserOperations());
			currentTreeGenerater = middle;
		} else {
			currentTreeGenerater = new DirectGridBasedTreeGenerater(byteInformationDecoder);
		}

		SampleResults sampleResults = currentTreeGenerater.sample(dimension, firstID, secondID);

		results.setSampleResults(sampleResults);
		results.setSimpleTracingResultRecords(tracingResultRecords);
		results.setInformation(ReturnInformationHeaderEm.SUCCESS.getInforHeader());

		return results;

	}

	protected List<SimpleTracingResultRecord> getAllTracingResultRecords(int ambiguousNucletideStrategy,
			int numOfRecords2Keep, MinimalismNode novelRoot, DirectGridBasedTreeGenerater currentTreeGenerater,
			boolean checkFiltered, Map<String, List<StateAfterMutation>> queryName2StateMap) throws InternalError {
		List<SimpleTracingResultRecord> tracingResultRecords = new ArrayList<>();

		Comparator<SimpleTracingResultRecord> comp = new Comparator<SimpleTracingResultRecord>() {
			@Override
			public int compare(SimpleTracingResultRecord o1, SimpleTracingResultRecord o2) {
				return o2.getMismatch() - o1.getMismatch();
			}
		};

		for (Map.Entry<String, List<StateAfterMutation>> query : queryName2StateMap.entrySet()) {
			TopElementFinder<SimpleTracingResultRecord> topElementFinder = new TopElementFinder<>(comp,
					numOfRecords2Keep);
			iterate2Trace(novelRoot, ambiguousNucletideStrategy, numOfRecords2Keep, query.getValue(), query.getKey(),
					currentTreeGenerater, checkFiltered, topElementFinder);

			tracingResultRecords.addAll(topElementFinder.getFinalElements());

			if (numOfRecords2Keep != topElementFinder.getFinalElements().size()) {
				throw new InternalError("Plese developeres to handle!");
			}

			logger.log(Level.INFO, "Finish tracing for: {0} ", new Object[] { query.getKey() });
		}
		return tracingResultRecords;
	}

	protected void iterate2Trace(MinimalismNode node, int ambiguousNucletideStrategy, int numOfRecords2Keep,
			List<StateAfterMutation> queryStates, String queryName, DirectGridBasedTreeGenerater currentTreeGenerater,
			boolean checkFiltered, TopElementFinder<SimpleTracingResultRecord> topElementFinder) {
		calculateMismatch(node, ambiguousNucletideStrategy, queryStates, queryName, checkFiltered, topElementFinder);

		MinimalismNode[] children = node.children;
		if (children != null) {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {

				iterate2Trace(children[i], ambiguousNucletideStrategy, numOfRecords2Keep, queryStates, queryName,
						currentTreeGenerater, checkFiltered, topElementFinder);
			}
		}
	}

	protected int calculateMismatch(MinimalismNode node, int ambiguousNucletideStrategy,
			List<StateAfterMutation> queryStates, String queryName, boolean checkFiltered,
			TopElementFinder<SimpleTracingResultRecord> topElementFinder) {
		int analysisLength = NeededResource4SARSCov2.TRIMMED_ANALYSIS_GENOME_SIZE;

		List<StateAfterMutation> candidateStateList = node.getStates();

		SimpleTracingResultRecord resultRecord = new TracingResultRecord();
		List<IMutation4Rec> target2queryMutations = null;

		if (ambiguousNucletideStrategy == AMBIGUOUS_NUCLETIDE_STRATEGY_TOLERATE_AMBIGUITY) {
			// 0. A→N不看做突变
			target2queryMutations = statesDissector.inferMutationsOfTwoListsOfStateAfterMutations(candidateStateList,
					queryStates, wholeGenomeRecover.getRefGenomeSequence());
		} else if (ambiguousNucletideStrategy == AMBIGUOUS_NUCLETIDE_STRATEGY_STRICT_COMPARISON) {
			// 1. A→N看作突变
			target2queryMutations = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
					candidateStateList, queryStates, wholeGenomeRecover.getRefGenomeSequence());
		} else {
			// 2. mask所有带模糊碱基的位点
			target2queryMutations = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
					candidateStateList, queryStates, wholeGenomeRecover.getRefGenomeSequence());
			// 用严格的推，然后再把带有模糊碱基的突变移除,同时分析的长度也-1
			Iterator<IMutation4Rec> iterator = target2queryMutations.iterator();
			while (iterator.hasNext()) {
				IMutation4Rec next = iterator.next();
				// 突变中带有模糊碱基就把该突变移除，同时长度-1
				if (QuickDistUtil.hasAmbiguousNucleotide(next.getAncestralState())
						|| QuickDistUtil.hasAmbiguousNucleotide(next.getDerivedState())) {
					iterator.remove();
					analysisLength--;
				}
			}
		}
		int currMismatch = target2queryMutations.size();
		double reciprocal_factor = (double) 1 / analysisLength;
		resultRecord.setMismatch(currMismatch);
		resultRecord.setSimilarity(1 - reciprocal_factor * resultRecord.getMismatch());

		resultRecord.setQuery(queryName);
		resultRecord.setTarget(node.cgbid.toString());
		resultRecord.setDifferences(target2queryMutations.toString());

		// 如果节点被过滤了，就不计入records
		if (checkFiltered) {
			if (node.isValidateNode()) {
				topElementFinder.addOneElement(resultRecord);
			}
		} else {

			topElementFinder.addOneElement(resultRecord);
		}

		return currMismatch;
	}

	/**
	 * 
	 * 返回TracingResults。同时如果outputStream不为空，则会将结果文件写入outputStream
	 * 
	 * @title getTracingResults
	 * @createdDate 2023-04-01 13:23
	 * @lastModifiedDate 2023-04-01 13:23
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param sarsCov2Data
	 * @param cgb2ParsedResult
	 * @param tracingParameters
	 * @param outputStream
	 * @return
	 * @return TracingResults
	 */
	public TracingResults getTracingResults(NCov19Data<GraphicsNode> sarsCov2Data,
			TracingParameters2dot0 tracingParameters, OutputStream outputStream) throws Exception {

		TracingResults results = tracing(sarsCov2Data, tracingParameters);

		SampleResults sampleResults = results.getSampleResults();
		SampleParameters sampleParameters = tracingParameters.getSampleParameters();

		final int branchLengthTypeIsTime = 0;
		boolean isBranchTypeIsTime = sampleParameters.userOperatorRecoder
				.getBranchLegthType() == branchLengthTypeIsTime;
		sampleResults.setDataUpdateDate(sarsCov2Data.getDate());

		// 现在树的根是CGB1.3
		// 外群不加了，这个让客户端自己去处理吧
		// 导出为接口文件
		if (outputStream != null) {
			// 如果没有输出流的话，那么就不输出
			try {
				sampleCalculateHelper.exportTracingResults2client(sarsCov2Data, isBranchTypeIsTime, outputStream,
						results);
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

		return results;
	}

}
