package egps.module.ncov.analysis.tracing;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableInt;

import egps.common.model.datatransfer.TwoTuple;
import egps.common.util.obtain.TopElementFinder;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.date.DateHandler;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.NeededResource4SARSCov2;

public class TracingProcedureRunner {

	private static final String REF_SEQUENCE_ACC_IN_TREE = NeededResource4SARSCov2.REFERENCE_GENOME_ID;
	private static final String REF_GENOME_NAME_PREFIX = REF_SEQUENCE_ACC_IN_TREE;

	private final DateHandler dateHandler = new DateHandler();

	private final DateTimeFormatter humanReadableDataFormat = SarsCov2ViewerController.HUMAN_READABLE_FORMAT;

	private final Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations;

	private int constrainedFromLocation = NeededResource4SARSCov2.analysisStartPos;
	private int constrainedToLocation = NeededResource4SARSCov2.analysisEndPos;

	private String alignedRefGenomeString;

	private List<TwoTuple<String, String>> alignedSequenceWithoutRefSeq;

	private static final Logger logger = Logger.getLogger(TracingProcedureRunner.class.getName());

	public TracingProcedureRunner(Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations) {
		this.nodeID2ListOfStateAfterMutations = nodeID2ListOfStateAfterMutations;
	}

	public void setConstrainedLocation(int constrainedFromLocation, int constrainedToLocation) {
		this.constrainedFromLocation = constrainedFromLocation;
		this.constrainedToLocation = constrainedToLocation;

	}

	
	/**
	 * Alog: step1. Get root to ref mutations step2. Get ref to query mutations:
	 * need to parser pairwise alignment step3. Get root to query mutations: step4.
	 * Iterate whole leaves to get best (root to query) and (root to target) pairs
	 * 
	 * @param root
	 * @param numOfRecords2Keep
	 * @return
	 */
	private TracingProcedureResuls calculateSimilarity(GraphicsNode root, int numOfRecords2Keep) {

		WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
		TracingProcedureResuls tracingProcedureResuls = new TracingProcedureResuls();

		if (nodeID2ListOfStateAfterMutations.size() < 10) {
			throw new IllegalArgumentException("Sorry can not find the state after mutation.");
		}

		logger.fine("Start to compare with alignedSequenceWithoutRefSeq!");

		// 遍历比对好的序列
		for (TwoTuple<String, String> twoTuple : alignedSequenceWithoutRefSeq) {
			String queryName = twoTuple.first;
			String querySequence = twoTuple.second.toUpperCase();

			int length = constrainedToLocation - constrainedFromLocation + 1;
			if (alignedRefGenomeString.length() != querySequence.length()) {
				logger.severe("Aligning process has errors! Ref length:" + length + " new string length:"
						+ querySequence.length());
				logger.log(Level.SEVERE,
						"Aligning process has errors! Ref length: {0} new string length: {1}. This means the input sequences are not aligened.",
						new Object[] { length, querySequence.length() });

				continue;
			}

			List<IMutation4Rec> refGenome2queryListOfStateAfterMutations = MutationOperator.getPairwiseSeqMutationsGui(
					wholeGenomeRecover.getRefGenomeSequence(), alignedRefGenomeString, querySequence,
					constrainedFromLocation, constrainedToLocation);

			logger.log(Level.INFO, "{0}    refGenome2queryListOfStateAfterMutations:  {1}",
					new Object[] { queryName, refGenome2queryListOfStateAfterMutations.toString() });

			List<StateAfterMutation> tmp = null;
			try {
				tmp = wholeGenomeRecover.processAllMutation(
						MutationOperator.imutation4Rect2Imutation(refGenome2queryListOfStateAfterMutations));
			} catch (ParseException e) {
				e.printStackTrace();
				continue;
			}

			final List<StateAfterMutation> queryStates = tmp;

			Comparator<TracingResultRecord> comp = new Comparator<TracingResultRecord>() {
				@Override
				public int compare(TracingResultRecord o1, TracingResultRecord o2) {
					return o2.getMismatch() - o1.getMismatch();
				}
			};
			TopElementFinder<TracingResultRecord> topElementFinder = new TopElementFinder<>(comp, numOfRecords2Keep);

			MutableInt minMismatch = new MutableInt(100000);

			StatesDissector statesDissector = new StatesDissector();
			java.util.function.Consumer<GraphicsNode> processConsumer = oneNode -> {
				List<StateAfterMutation> refGenome2targetListOfStateAfterMutations = nodeID2ListOfStateAfterMutations
						.get(oneNode.getCGBIDInstance());

				if (refGenome2targetListOfStateAfterMutations != null) {
					TracingResultRecord resultRecord = new TracingResultRecord();
					List<IMutation4Rec> target2queryMutations = statesDissector
							.inferMutationsOfTwoListsOfStateAfterMutations(refGenome2targetListOfStateAfterMutations,
									queryStates, wholeGenomeRecover.getRefGenomeSequence());
					resultRecord.setMismatch(target2queryMutations.size());
					resultRecord.setSimilarity(1 - resultRecord.getMismatch() / (double) length);

					resultRecord.setQuery(queryName);
					resultRecord.setNodeInTree(oneNode);
					resultRecord.getTarget2queryMutations().addAll(target2queryMutations);
					// System.out.println(target2queryMutations);
					topElementFinder.addOneElement(resultRecord);

				}
			};
			// iterate for every existed sequence!
			EvolNodeUtil.recursiveIterateTreeIF(root, processConsumer);

			List<TracingResultRecord> finalElements = topElementFinder.getFinalElements();
			if (numOfRecords2Keep != finalElements.size()) {
				throw new InternalError("Plese developeres to handle!");
			}
			for (int i = 0; i < numOfRecords2Keep; i++) {
				TracingResultRecord resultRecord = finalElements.get(i);
				resultRecord.setTarget(resultRecord.getNodeInTree().getCGBID());
				// 显式赋值为空
				resultRecord.setTargetNodeID(resultRecord.getNodeInTree().getCGBIDInstance());
				resultRecord.setNodeInTree(null);
				tracingProcedureResuls.getRecords().add(resultRecord);
			}

//			for (TracingResultRecord resultRecord : tempList) {
//				resultRecord.setTarget(getIdentifier((GraphicsNode) resultRecord.getNodeInTree()));
//				// 显式赋值为空
//				resultRecord.setTargetNodeID(resultRecord.getNodeInTree().getID());
//				resultRecord.setNodeInTree(null);
//				tracingProcedureResuls.getRecords().add(resultRecord);
//			}

			logger.finest("Finish one sequence ...");
		}

		return tracingProcedureResuls;
	}

	private String getIdentifier(GraphicsNode a) {

		String stringOfDate = null;
		LocalDate date = a.getLocalDate();
		if (date == null) {
			logger.severe("This node don't have date!");
		}

		stringOfDate = humanReadableDataFormat.format(date);

		String name = "";
		if (a.getChildCount() == 0) {
			name = a.getName();
		} else {
			GraphicsNode tmpNode = a;
			while (tmpNode.getChildCount() != 0) {
				tmpNode = (GraphicsNode) tmpNode.getFirstChild();
			}

			name += ("(" + tmpNode.getName() + ",");

			tmpNode = a;
			while (tmpNode.getChildCount() != 0) {
				tmpNode = (GraphicsNode) tmpNode.getLastChild();
			}

			name += tmpNode.getName() + ")";
		}

		String firstIdentifier = name + " : " + dateHandler.getMouthNameAbbrAndYearMouthDay(stringOfDate);
		return firstIdentifier;
	}

	/**
	 * 
	 * @param readFastaDNASequence: Pairs of key and value!
	 * @param root
	 * @param numOfRecords2Keep
	 * @return
	 * @throws IOException
	 */
	public TracingProcedureResuls runTracingProcedureWithoutAlign(LinkedHashMap<String, String> readFastaDNASequence,
			GraphicsNode root, int numOfRecords2Keep) throws IOException {
		alignedSequenceWithoutRefSeq = new ArrayList<>();

		for (Entry<String, String> ele : readFastaDNASequence.entrySet()) {
			String seqName = ele.getKey();
			if (seqName.startsWith(REF_GENOME_NAME_PREFIX)) {
				alignedRefGenomeString = ele.getValue().toUpperCase();
			} else {
				TwoTuple<String, String> twoTuple = new TwoTuple<>(seqName, ele.getValue());
				alignedSequenceWithoutRefSeq.add(twoTuple);
			}
		}

		return calculateSimilarity(root, numOfRecords2Keep);

	}

	public TracingProcedureResuls runTracingProcedureIncludeAlign(File file, GraphicsNode root, int numOfRecords2Keep)
			throws IOException {

		SequencePreparer sequencePreparer = new SequencePreparer();
		sequencePreparer.mergeTheFile(file);
		PairwiseGlobalSequenceAligner pairwiseGlobalSequenceAligner = new PairwiseGlobalSequenceAligner();
		alignedSequenceWithoutRefSeq = pairwiseGlobalSequenceAligner
				.alignAndGetResults(new File(SequencePreparer.TEMP_FASTA_FILE));
		alignedRefGenomeString = pairwiseGlobalSequenceAligner.getRefAlignedGenomeString().toUpperCase();

		sequencePreparer = null;
		pairwiseGlobalSequenceAligner = null;

		return calculateSimilarity(root, numOfRecords2Keep);
	}

}
