package egps.module.ncov.analysis.treebuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.math3.ml.distance.EuclideanDistance;

import egps.common.util.EGPSObjectCounter;
import egps.module.eheatmap.tree.cluster.KmeansPlusPlus;
import egps.module.evoltree.EvolTreeOperator;
import egps.module.ncov.analysis.datastrut.validate.OneLeafWithAllStates;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 20211122
 * 
 * @author yudalang
 */
public class TreeAppender4SarsCov2ByTracingMultiThreads extends TreeAppender4SarsCov2ByTracingInputAcc {

	private final int SIZE_OF_THREADS;
	private volatile Node4AppendTree[] listOfNodesInAppending;
	private CountDownLatch latch;
	private static final int TwoOTUDistanceCriterion = 18;
	private static Logger log = Logger.getLogger(TreeAppender4SarsCov2ByTracingMultiThreads.class.getName());

	private class SingleThreadAppender extends Thread {
		private final List<AppenderParameterObj> sequences2app;
		private final int indexOfThread;

		private StatesDissector threadStatesDissector = new StatesDissector();
		private TreeAppender4SarsCov2ByTracingSummary summarySingleThread = new TreeAppender4SarsCov2ByTracingSummary();
		private int numOfSequencesAppended = 0;

		public SingleThreadAppender(List<AppenderParameterObj> sequences2app, int indexOfThread) {
			this.sequences2app = sequences2app;
			this.indexOfThread = indexOfThread;
		}

		@Override
		public void run() {
			for (AppenderParameterObj queryNodeInfo : sequences2app) {
				numOfSequencesAppended++;
				try {
					appendOneSequence(queryNodeInfo);
				} catch (Exception e) {
					log.log(Level.SEVERE, "Single thread appending error. stop the whole virtural machine.", e);
					System.exit(0);
					return;
				}
			}

			summarySingleThread.printInformation(false);
			getGlobalSummary().addAnotherSummary(summarySingleThread);

			latch.countDown();
		}

		private void appendOneSequence(AppenderParameterObj appenderParameterObj) throws Exception {

			if (appenderParameterObj == null) {
				return;
			}

			appenderParameterObj = getBestTracingResult(threadStatesDissector, appenderParameterObj);		
			if (appenderParameterObj == null) {
				return;
			}
			
			log.info("Finish prepare and search step.");

			RecordOfMinMismatchPair bestTracingResult = appenderParameterObj.bestTracingResult;
			Node4AppendTree targetNode = bestTracingResult.getTargetNode();

			assignNodeInTheList(targetNode, indexOfThread);
			boolean pass = judgeTheTargetNodePosition2avoidConflict(targetNode);
			if (pass) {
				nextStep2appending(threadStatesDissector, appenderParameterObj, summarySingleThread);
				assignNodeInTheList(null, indexOfThread);
				log.log(Level.INFO, "{0} sequences has appended. Current query is {1}",
						new Object[] { numOfSequencesAppended, appenderParameterObj.queryNode.getAccessionNumber() });
			} else {
				assignNodeInTheList(null, indexOfThread);
				log.log(Level.INFO, "Current query is {0} , this sequence is holding to repeat appending again.",
						appenderParameterObj.queryNode.getAccessionNumber());
				appendOneSequence(appenderParameterObj);
			}

		}

		/**
		 * 返回true 是没有冲突，返回false是有冲突
		 * 
		 * @param targetNode
		 * @return
		 */
		private boolean judgeTheTargetNodePosition2avoidConflict(Node4AppendTree targetNode) {
//			log.info(
//					"Before judge the conflict, let us see the node on-going handling (in the listOfNodesInAppending array): ");
//			for (Node4AppendTree string : listOfNodesInAppending) {
//				log.info("The element is {}", string);
//			}
			for (int i = 0; i < indexOfThread; i++) {
				if (judgeNodeConflict(targetNode, i)) {
					return false;
				}
			}

			for (int i = indexOfThread + 1; i < SIZE_OF_THREADS; i++) {
				if (judgeNodeConflict(targetNode, i)) {
					return false;
				}
			}
			return true;
		}

	}

	public TreeAppender4SarsCov2ByTracingMultiThreads(int numOfThreads) {
		SIZE_OF_THREADS = numOfThreads;
		listOfNodesInAppending = new Node4AppendTree[SIZE_OF_THREADS];
	}

	@Override
	protected void appendingSequences(List<SequenceAppendingEntery> enteries) throws Exception {
		runOptimalProcedure();

		List<List<SequenceAppendingEntery>> partitions = null;

		if (SIZE_OF_THREADS == 2) {
			partitions = getTwoGroupOfSequences4appendingByEnteries(enteries);
		} else {
			partitions = getKGroupsOfSequences4appendingByEnteries(enteries);
		}

		latch = new CountDownLatch(SIZE_OF_THREADS);
		for (int i = 0; i < SIZE_OF_THREADS; i++) {
			List<SequenceAppendingEntery> sequences2app = partitions.get(i);
			// don not forget to sort
			Collections.sort(sequences2app, inputSequencesComparator);
			
			List<AppenderParameterObj> queryNodesInfo = prepareQueryNodes(enteries, getGlobalSummary());			
			new SingleThreadAppender(queryNodesInfo, i).start();

			Thread.sleep(2000);
		}
		try {
			latch.await();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}

		runOptimalProcedure();
		System.out.println("!!!! Now print all about the sequence appending types. !!!!");
		getGlobalSummary().printInformation(true);
	}

	private List<List<SequenceAppendingEntery>> getKGroupsOfSequences4appendingByEnteries(
			List<SequenceAppendingEntery> enteries) {

		List<List<SequenceAppendingEntery>> ret = new ArrayList<>();
		double[][] data = getAllSites(accNumber2leafStatesMap, enteries);

		KmeansPlusPlus kmeansPlusPlus = new KmeansPlusPlus(SIZE_OF_THREADS, 200, new EuclideanDistance());

		kmeansPlusPlus.setK(SIZE_OF_THREADS);
		kmeansPlusPlus.setMatrix(data);
		byte[] doClustering = kmeansPlusPlus.doClustering();

		Map<Byte, List<SequenceAppendingEntery>> byte2enteriesMap = new HashMap<>();
		int index = 0;
		for (byte entry : doClustering) {
			SequenceAppendingEntery string = enteries.get(index);
			List<SequenceAppendingEntery> list = byte2enteriesMap.get(entry);
			if (list == null) {
				List<SequenceAppendingEntery> theList = new ArrayList<>();
				theList.add(string);
				byte2enteriesMap.put(entry, theList);
			} else {
				list.add(string);
			}
			index++;
		}

		System.out.println("The groups to add are:");
		for (Entry<Byte, List<SequenceAppendingEntery>> entry : byte2enteriesMap.entrySet()) {
			ret.add(entry.getValue());
			System.out.println(entry.getValue().size());
		}

		return ret;
	}

	private List<List<SequenceAppendingEntery>> getTwoGroupOfSequences4appendingByEnteries(
			List<SequenceAppendingEntery> enteries) {

		Comparator<Entry<Byte, MutableInt>> comparator = new Comparator<Entry<Byte, MutableInt>>() {
			@Override
			public int compare(Entry<Byte, MutableInt> o1, Entry<Byte, MutableInt> o2) {
				return o2.getValue().compareTo(o1.getValue());
			}
		};

		Pair<List<SequenceAppendingEntery>, List<SequenceAppendingEntery>> twoDistinctPairOfSeqs = Pair
				.of(new ArrayList<>(), new ArrayList<>());

		double[][] data = getAllSites(accNumber2leafStatesMap, enteries);

		int exceptDividedSize = enteries.size() / 2;
		int tolerate = (int) (0.15 * exceptDividedSize);
		if (tolerate < 1) {
			tolerate = 1;
		}

		int k4cluster = 2;
		KmeansPlusPlus kmeansPlusPlus = new KmeansPlusPlus(k4cluster, 200, new EuclideanDistance());
		EGPSObjectCounter<Byte> stringCounter = new EGPSObjectCounter<>();

		boolean suitableResult = false;
		while (!suitableResult) {
			kmeansPlusPlus.setK(k4cluster);
			kmeansPlusPlus.setMatrix(data);
			byte[] doClustering = kmeansPlusPlus.doClustering();

			stringCounter.clear();
			for (byte b : doClustering) {
				stringCounter.addOneEntry(b);
			}
			Map<Byte, MutableInt> counterMap = stringCounter.getCounterMap();
			List<Entry<Byte, MutableInt>> list = new ArrayList<>(counterMap.entrySet());

			Collections.sort(list, comparator);

			System.out.println("K is " + k4cluster);
			System.out.println("print cluster results:\n" + list.toString());

			k4cluster += 2;

			Entry<Byte, MutableInt> biggestEntry = list.get(0);
			if (k4cluster > 10 || Math.abs(exceptDividedSize - biggestEntry.getValue().intValue()) < tolerate) {
				byte chosenClass = biggestEntry.getKey();
				System.out.println("Chosen class' index is " + chosenClass + "\t" + biggestEntry.getValue());

				int index = 0;
				for (byte entry : doClustering) {
					SequenceAppendingEntery string = enteries.get(index);
					if (entry == chosenClass) {
						twoDistinctPairOfSeqs.getLeft().add(string);
					} else {
						twoDistinctPairOfSeqs.getRight().add(string);
					}
					index++;
				}
				break;
			}
		}

		System.out.println(twoDistinctPairOfSeqs.getLeft().size() + "\t" + twoDistinctPairOfSeqs.getRight().size());

		// FileUtils.writeLines(new File("/Users/yudalang/Desktop/11.csv"),
		// outputStrings);

		List<List<SequenceAppendingEntery>> ret = new LinkedList<>();
		ret.add(twoDistinctPairOfSeqs.getLeft());
		ret.add(twoDistinctPairOfSeqs.getRight());

		return ret;
	}

	private double[][] getAllSites(Map<String, OneLeafWithAllStates> finalLeafStatesMapOfInterest,
			List<SequenceAppendingEntery> enteries) {
		// 首先得到所有位置, TreeSet自动会对位置进行排序
		TreeSet<Integer> allSites = new TreeSet<>();
		for (Entry<String, OneLeafWithAllStates> entry : finalLeafStatesMapOfInterest.entrySet()) {
			List<StateAfterMutation> allStates = entry.getValue().getAllStates();
			for (StateAfterMutation state : allStates) {
				allSites.add(state.getPosition());
			}
		}

//				System.out.println("All sites are:");
//				System.out.println(allSites);
		int totalSite = allSites.size();
		int numOfSeqs = enteries.size();
		double[][] ret = new double[numOfSeqs][];

		// 产生一个基因组位置到当前位置的map
		int index = 0;
		Map<Integer, Integer> currentPos2indexMap = new HashMap<>(numOfSeqs);
		for (Integer ds : allSites) {
			currentPos2indexMap.put(ds, index);
			index++;
		}
		// 产生一个序列名字到以 0,1为代表的 haplotype 的map
		Map<String, double[]> seq2haptypeMap = new HashMap<>(numOfSeqs);
		for (Entry<String, OneLeafWithAllStates> entry : finalLeafStatesMapOfInterest.entrySet()) {

			double[] ds = new double[totalSite];
			List<StateAfterMutation> allStates = entry.getValue().getAllStates();
			for (StateAfterMutation state : allStates) {
				Integer integer = currentPos2indexMap.get(state.getPosition());
				ds[integer] = state.getInsutePlaceState();
			}

			seq2haptypeMap.put(entry.getKey(), ds);
		}

		// 最后根据序列名字将这个double数组生成
		index = 0;
		for (SequenceAppendingEntery name : enteries) {
			double[] ds = seq2haptypeMap.get(name.accessionNumber);

			Objects.requireNonNull(ds, name + " can not get haplotype.");
			ret[index] = ds;
			index++;
		}

		return ret;
	}

	/**
	 * 返回true是有冲突，false是没有冲突
	 * 
	 * @param targetNode
	 * @param i
	 * @return true: has conflicts so discard results
	 */
	private boolean judgeNodeConflict(Node4AppendTree targetNode, int i) {
		Node4AppendTree otherNode = listOfNodesInAppending[i];

		log.log(Level.INFO, "Other node is {0}", otherNode);
		if (otherNode == null) {
			return false;
		}
		int distance = EvolTreeOperator.getTwoOTUsLevelsFromMRCA(targetNode, otherNode);
		log.log(Level.INFO, "The distance to other node is {0}", distance);

		if (distance == -1) {
			log.log(Level.WARNING, "Two nodes have no mrca, may by conincident, check {0}/{1} and {2}/{3}",
					new Object[] { targetNode.getCGBID(), targetNode.getAccessionNumber(), otherNode.getCGBID(),
							otherNode.getAccessionNumber() });
			return true;
		}

		if (distance > TwoOTUDistanceCriterion) {
			// 如果两者距离比较大那么会没有冲突
			return false;
		}
		return true;
	}

	public void assignNodeInTheList(Node4AppendTree node, int indexOfThread) {
		listOfNodesInAppending[indexOfThread] = node;
	}

}
