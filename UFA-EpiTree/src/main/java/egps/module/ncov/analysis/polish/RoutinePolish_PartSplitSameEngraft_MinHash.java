package egps.module.ncov.analysis.polish;

import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.collections4.ListUtils;

import egps.common.model.datatransfer.Tuple;
import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.Mutation0302;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;
import info.debatty.java.lsh.LSHMinHash;

/**
 * 部分嫁接。 采用LSH，并结合分治思想不断分桶。 同时考虑了裂开的部分嫁接情况。
 * 
 * @createdDate 2024-01-23 19:35
 * @lastModifiedDate 2024-01-23 19:35
 * @author yjn
 * @since 1.7
 * 
 */
public class RoutinePolish_PartSplitSameEngraft_MinHash extends RoutinePolish_EngraftSameStateNodes {

	private Logger log = Logger.getLogger(RoutinePolish_PartSplitSameEngraft_MinHash.class.getName());
	StatesDissector statesDissector = new StatesDissector();
	WholeGenomeRecover0304 wholeGenomeRecover0304 = new WholeGenomeRecover0304();
	// 创建哈希桶和对应的节点集合
	Map<Integer, List<Node4BasicNCov19>> bucketMap = new HashMap<>();
	List<Node4BasicNCov19> affectedNodes = new ArrayList<Node4BasicNCov19>();

	Map<Node4BasicNCov19, Integer> node2IdMap = new HashMap<Node4BasicNCov19, Integer>();
	List<Node4BasicNCov19> alreadySearchedSource = new ArrayList<Node4BasicNCov19>();

	private void runAnalysis(Node4BasicNCov19 root) {
		Node4BasicNCov19 mrca = OutgroupOperator.getSARSCov2MRCA(root);

//		=================获取所有有突变的节点=================
		Tuple<Integer> nodeCounTuple = new Tuple<Integer>(0);
		List<Node4BasicNCov19> allNodes = new ArrayList<Node4BasicNCov19>();
		EvolNodeUtil.recursiveIterateTreeIF(mrca, n -> {
			if (!n.equals(mrca) && !n.getMutations().isEmpty()) {
				nodeCounTuple.setElement(nodeCounTuple.getElement() + 1);
				allNodes.add(n);
			}

		});
		// Number of sets，就是节点数目
		int count = nodeCounTuple.getElement();

		List<List<Node4BasicNCov19>> finalBucketsList = new ArrayList<List<Node4BasicNCov19>>();

		// Size of dictionary。哈希字典大小
		int dictionarySize = 29903;

		// LSH parameters

		long startTime = System.currentTimeMillis(); // 获取开始时间

//       ============生成特征=============
		// 用这个位点是否带有这个状态的变异来赋值。位点出现在stateList中就是true。默认是false
		boolean[][] vectors = new boolean[count][];

		Tuple<Integer> iTuple = new Tuple<Integer>(0);
		EvolNodeUtil.recursiveIterateTreeIF(mrca, n -> {
			int i = iTuple.getElement();
			if (!n.equals(mrca) && !n.getMutations().isEmpty()) {

				List<StateAfterMutation> nodeStates;
				try {
					nodeStates = getNodeID2ListOfStateAfterMutations().get(n);
					vectors[i] = new boolean[dictionarySize];
					for (StateAfterMutation state : nodeStates) {

						vectors[i][state.getPosition()] = true;
					}
					node2IdMap.put(n, i);
				} catch (ParseException e) {

					e.printStackTrace();
				}
				iTuple.setElement(i + 1);
			}

		});

		long endTime = System.currentTimeMillis(); // 获取结束时间
		System.out.println("特征转化： " + (endTime - startTime) + "ms");

//		============使用分治法分桶====================
		startTime = System.currentTimeMillis(); // 获取开始时间
		int bucketSize = 2000;
		int bucketThreshold = 5000;

		iterate2Split(vectors, allNodes, finalBucketsList, bucketThreshold, bucketSize);

		endTime = System.currentTimeMillis(); // 获取结束时间
		System.out.println("分桶： " + (endTime - startTime) + "ms");

		// 按桶大小进行排序，为保证后续多线程搜索速度均衡
		Collections.sort(finalBucketsList, new Comparator<List<Node4BasicNCov19>>() {
			@Override
			public int compare(List<Node4BasicNCov19> o1, List<Node4BasicNCov19> o2) {
				Integer size1 = o1.size();
				Integer size2 = o2.size();
				return size1.compareTo(size2);
			}

		});

		// =====输出每个桶里的节点信息===================
//		for (List<Node4BasicNCov19> searchList : finalBucketsList) {
//			for (Node4BasicNCov19 n : searchList) {
//				System.out.print(n.getCGBID() + ";");
//			}
//			System.out.println();
//		}

		// ======使用多线程对每个桶内进行搜索，从而达到加速的目的===================
		List<ResultsBean> results = new ArrayList<ResultsBean>();

//		=======
//		Optional<Node4BasicNCov19> pickOneNodeCon = CGBNodeUtil.pickOneNode(root, "CGB1336319");
//		Node4BasicNCov19 nodeOfInterest = pickOneNodeCon.get();
//		pickOneNodeCon = CGBNodeUtil.pickOneNode(root, "CGB1336004");
//		Node4BasicNCov19 nodeOfInterest2 = pickOneNodeCon.get();
//		List<Node4BasicNCov19> t = new ArrayList<Node4BasicNCov19>();
//		t.add(nodeOfInterest);
//		t.add(nodeOfInterest2);
//		=============

		// 200个桶一批，进行多线程运算。需要划分一下，否则线程数会超出。
		List<List<List<Node4BasicNCov19>>> subs = ListUtils.partition(finalBucketsList, 200);
//		subs.get(0).add(t);

		Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
			throwable.printStackTrace();
			System.exit(1); // 停止程序
		});
		
		for (List<List<Node4BasicNCov19>> oneExecutor : subs) {
			ExecutorService executor = Executors.newCachedThreadPool();
			CountDownLatch oneExecutorCount = new CountDownLatch(oneExecutor.size());
			log.log(Level.FINEST, "The number of threads is {0}.", oneExecutor.size());
			for (List<Node4BasicNCov19> searchList : oneExecutor) {

				Runnable thread = () -> {

					// 在每个bucket里面找可优化的
					for (int i = 0; i < searchList.size(); i++) {
						Node4AppendTree n1 = (Node4AppendTree) searchList.get(i);

						for (int j = 0; j < i; j++) {

							Node4AppendTree n2 = (Node4AppendTree) searchList.get(j);

//							if(n1.getCGBID().equals("CGB1336319")&&n2.getCGBID().equals("CGB1336004")) {
//								System.out.println();
//							}
//							
//							if(n1.getCGBID().equals("CGB1336004")&&n2.getCGBID().equals("CGB1336319")) {
//								System.out.println();
//							}

							try {
								// 注意：赋值时mutations是有方向性的，是target状态到source状态
								int bestDecrease = 0;

								Node4BasicNCov19 sourceNode = null;
								Node4BasicNCov19 targetNode = null;
								// ==============先判定n1做target,n2做source的情况=====================
								List<IMutation4Rec> N1ToN2Mutations = statesDissector
										.inferMutationsOfTwoListsOfStateAfterMutationsStrictlyWithAlreadySortedStateList(
												getNodeID2ListOfStateAfterMutations().get(n1),
												getNodeID2ListOfStateAfterMutations().get(n2),
												wholeGenomeRecover0304.getRefGenomeSequence());

								// 判定是否有裂开的部分嫁接
								TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>> N1ToN2BackMut = containBackMut(
										N1ToN2Mutations, n1.getMutations(), n1);
//								TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>> N1ToN2BackMut = containBackMut(
//										N1ToN2Mutations, n1.getMutations());
								List<IMutation4Rec> N1ToN2BackMutInGenerateList = N1ToN2BackMut.first;
								List<IMutation4Rec> N1ToN2BackMutInTargetList = N1ToN2BackMut.second;
								int N1ToN2GenerateCount = N1ToN2Mutations.size() - N1ToN2BackMutInGenerateList.size();
								if (N1ToN2GenerateCount < n2.getMutations().size()) {

									// source不能是target的祖先，target也蹦年是source的父节点
									if (EvolNodeUtil.isExtensionRelationship(n2, n1) != -1
											|| alreadySearchedSource.contains(n2) || n2.getParent().equals(n1)) {
										continue;
									}

									// 进行时间判定
									if (whetherTimePermit(n1, n2, 3)) {
										bestDecrease = n2.getMutations().size() - N1ToN2GenerateCount;
										// 如果只优化了1或2个，要看看是不是反parsimony的情况，即是否有indel的multiplehit

										if (bestDecrease < 3) {

											List<IMutation4Rec> indelsInSource = MutationOperator
													.getINDELMutations(n2.getMutations());

											int indelMultipleHitCountOriginal = getIndelMultipleHit(
													EvolNodeUtil.getParent(n2).get(), indelsInSource);

											List<IMutation4Rec> indelsInGenerate = MutationOperator
													.getINDELMutations(N1ToN2Mutations);

											// 这里移除generate列表中的回复，因为如果multiplehit是对应在target上的回复，后续可以消除
											indelsInGenerate.removeAll(N1ToN2BackMutInGenerateList);

											int indelMultipleHitCountAfterEngraft = getIndelMultipleHit(n1,
													indelsInGenerate);

											if (indelMultipleHitCountAfterEngraft > indelMultipleHitCountOriginal) {
												// 发生了indel的multiplehit，不能作为可嫁接节点对
//												System.out.println("source:" + n2.getCGBID() + " target:"
//														+ n1.getCGBID() + "\t" + indelsInGenerate);
												bestDecrease = 0;

											} else {
												sourceNode = n2;
												targetNode = n1;

											}

										} else {
											sourceNode = n2;
											targetNode = n1;

										}
									}

								}

								// ==============反向判定n2做target,n1做source的情况=====================

								// 直接revert突变列表indel直接反转有时会出问题，因为要确定插入位置'

								TwoTuple<Boolean, List<IMutation4Rec>> revertResults = revertMutList(N1ToN2Mutations);
								boolean contianIndel = revertResults.first;
								List<IMutation4Rec> N2ToN1Mutations = revertResults.second;
								if (contianIndel) {
									N2ToN1Mutations = statesDissector
											.inferMutationsOfTwoListsOfStateAfterMutationsStrictlyWithAlreadySortedStateList(
													getNodeID2ListOfStateAfterMutations().get(n2),
													getNodeID2ListOfStateAfterMutations().get(n1),
													wholeGenomeRecover0304.getRefGenomeSequence());

								}

								// 判定是否有裂开的部分嫁接
								TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>> N2ToN1BackMut = containBackMut(
										N2ToN1Mutations, n2.getMutations(), n2);
//								TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>> N2ToN1BackMut = containBackMut(
//										N2ToN1Mutations, n2.getMutations());
								List<IMutation4Rec> N2ToN1BackMutInGenerateList = N2ToN1BackMut.first;
								List<IMutation4Rec> N2ToN1BackMutInTargetList = N2ToN1BackMut.second;

								int N2ToN1GenerateCount = N2ToN1Mutations.size() - N2ToN1BackMutInGenerateList.size();
								if (N2ToN1GenerateCount < n1.getMutations().size()) {

									if (EvolNodeUtil.isExtensionRelationship(n1, n2) != -1
											|| alreadySearchedSource.contains(n1) || n1.getParent().equals(n2)) {
										// source不能是target的祖先，target也不能是source的parent
										continue;
									}
									// 进行时间判定
									if (whetherTimePermit(n2, n1, 3)) {
										int N2ToN1Decrease = n1.getMutations().size() - N2ToN1GenerateCount;

										if (N2ToN1Decrease > bestDecrease) { // n1嫁接n2突变数降低的更多
											// 如果只优化了1或2个，要看看是不是反parsimony的情况，即是原来没有indel的multiplehit，嫁接后有indel的multiplehit
											if (N2ToN1Decrease < 3) {

												List<IMutation4Rec> indelsInSource = MutationOperator
														.getINDELMutations(n1.getMutations());
												int indelMultipleHitCountOriginal = getIndelMultipleHit(
														EvolNodeUtil.getParent(n1).get(), indelsInSource);

												List<IMutation4Rec> indelsInGenerate = MutationOperator
														.getINDELMutations(N2ToN1Mutations);

												// 这里移除generate列表中的回复，因为如果multiplehit是对应在target上的回复，后续可以消除
												indelsInGenerate.removeAll(N2ToN1BackMutInGenerateList);

												int indelMultipleHitCountAfterEngraft = getIndelMultipleHit(n2,
														indelsInGenerate);

												if (indelMultipleHitCountAfterEngraft > indelMultipleHitCountOriginal) {
													// 发生了indel的multiplehit，不能作为可嫁接节点对
//													System.out.println("source:" + n1.getCGBID() + " target:"
//															+ n2.getCGBID() + "\t" + indelsInGenerate + "\t"
//															+ indelMultipleHitCountAfterEngraft + "\t" + indelsInSource
//															+ "\t" + indelMultipleHitCountOriginal);

												} else {
													sourceNode = n1;
													targetNode = n2;
													bestDecrease = N2ToN1Decrease;
												}
											} else {
												// 优化了很多则都进行嫁接
												sourceNode = n1;
												targetNode = n2;
												bestDecrease = N2ToN1Decrease;

											}
										}

									}

								}

//									==========将可优化节点对记录到results里============
								if (sourceNode != null) {

									ResultsBean r = new ResultsBean();
									r.setSourceNode(sourceNode);
									r.setTargetNode(targetNode);
									r.setDecrease(bestDecrease);

									if (sourceNode.equals(n1)) {
										r.setBackMutationsInGenerate(N2ToN1BackMutInGenerateList);
										r.setBackMutationsInTarget(N2ToN1BackMutInTargetList);
										r.setGenerateMutations(N2ToN1Mutations);

									} else {
										r.setBackMutationsInGenerate(N1ToN2BackMutInGenerateList);
										r.setBackMutationsInTarget(N1ToN2BackMutInTargetList);
										r.setGenerateMutations(N1ToN2Mutations);

									}

									results.add(r);
									alreadySearchedSource.add(sourceNode);

									break;
								}

							} catch (ParseException e) {
								e.printStackTrace();
							}

						}
					}

					oneExecutorCount.countDown();
				};
				executor.execute(thread);
			}

			// 等待多线程的每个线程运行完毕
			try

			{
				oneExecutorCount.await();
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}

//		=============开始嫁接操作===============

		int manipulateCount = 0;
		log.log(Level.INFO, "Found records:{0}", new Object[] { results.size() });
//		System.out.println("Found records:" + results.size());
		for (ResultsBean r : results) {

			Node4BasicNCov19 target = r.getTargetNode();
			Node4BasicNCov19 source = r.getSourceNode();
			if (affectedNodes.contains(target) || affectedNodes.contains(source)) {
				// 因为其他节点嫁接受影响的点，在一个轮次不能再次嫁接
				continue;
			}

			// 嫁接的时候还要再判定一次，因为可能搜索时没问题，前面嫁接操作嫁接完出现了祖先后代关系
			if (EvolNodeUtil.isExtensionRelationship(source, target) != -1 || source.getParent().equals(target)) {
				continue;
			}

			StringBuilder stringBuilder = new StringBuilder();
			stringBuilder.append("Found:").append("\t").append("target:").append(target.getCGBID()).append("\t");
			stringBuilder.append("source:").append(source.getCGBID()).append("\t").append("[");
			for (IMutation4Rec m : r.generateMutations) {
				stringBuilder.append(m.getFullInformation()).append(",");
			}
			stringBuilder.deleteCharAt(stringBuilder.length() - 1);
			stringBuilder.append("]").append("\t").append(r.getDecrease());
			log.log(Level.INFO, stringBuilder.toString());
//			System.out.println("target:" + target.getCGBID() + "\t" + "source:" + source.getCGBID() + "\t"
//					+ r.getGenerateMutations() + "\t" + r.getDecrease());
			boolean hasEngrafted = manipulate(r);

			if (hasEngrafted) {
				totalCase.increment();
				manipulateCount++;
			}
		}

		if (manipulateCount == 0) {
			shouldRunAgain = false;
		} else {
			shouldRunAgain = true;
		}

	}

	private TwoTuple<Boolean, List<IMutation4Rec>> revertMutList(List<IMutation4Rec> mutList) {

		boolean contianIndel = false;

		List<IMutation4Rec> revertMutList = new ArrayList<IMutation4Rec>();
		for (IMutation4Rec mut : mutList) {
			String ancestor = mut.getAncestralState();
			String derived = mut.getDerivedState();
			if (ancestor.length() > 1 || derived.length() > 1 || ancestor.equals("-") || derived.equals("-")) {
				contianIndel = true;
				return new TwoTuple<Boolean, List<IMutation4Rec>>(contianIndel, null);
			}
			IMutation4Rec revertMut = new Mutation0302(mut.getPosition(), derived, ancestor);
			revertMutList.add(revertMut);
		}

		return new TwoTuple<Boolean, List<IMutation4Rec>>(contianIndel, revertMutList);
	}

	/**
	 * 
	 * 查看新生成的突变中有没有target路径上缺失的同位置插入。为了避免反parsimony的情况被嫁接。
	 * 
	 * @title getIndelMultipleHit
	 * @createdDate 2024-03-19 19:05
	 * @lastModifiedDate 2024-03-19 19:05
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param target
	 * @param indelInGenerateMut
	 * @return
	 * @return int
	 */
	private int getIndelMultipleHit(Node4AppendTree node, List<IMutation4Rec> indelInGenerateMut) {
		int ret = 0;

		if (node != null) {
			List<IMutation4Rec> cumulatedMutations = node.getCumulatedMutations();
			for (IMutation4Rec indel : indelInGenerateMut) {
				int position = indel.getPosition();
				for (IMutation4Rec iMutation4Rec : cumulatedMutations) {
					if (iMutation4Rec.getPosition() == position) {
						ret++;

					}
				}
			}
		}

		return ret;
	}

	/**
	 * 
	 * 使用分治的思想迭代分桶
	 * 
	 * @title iterate2Split
	 * @createdDate 2024-03-13 19:38
	 * @lastModifiedDate 2024-03-13 19:38
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param allCharacters
	 * @param nodes2Split
	 * @param finalBucketsList
	 * @param bucketThreshold
	 * @param bucketSize
	 * @return void
	 */
	private void iterate2Split(boolean[][] allCharacters, List<Node4BasicNCov19> nodes2Split,
			List<List<Node4BasicNCov19>> finalBucketsList, int bucketThreshold, int bucketSize) {
		int nodeCount = nodes2Split.size();
		if (nodeCount > bucketThreshold) {

			boolean[][] characters = new boolean[nodeCount][];
			for (int i = 0; i < nodeCount; i++) {
				int index = node2IdMap.get(nodes2Split.get(i));
				characters[i] = allCharacters[index];
			}
			Map<Integer, List<Node4BasicNCov19>> bucketsMap = splitBucket(characters, nodeCount, nodes2Split,
					bucketSize);
			for (Map.Entry<Integer, List<Node4BasicNCov19>> entry : bucketsMap.entrySet()) {
				iterate2Split(allCharacters, entry.getValue(), finalBucketsList, bucketThreshold, bucketSize);
			}

		} else {
			// 输出每个桶的大小
//			System.out.println("bucketSize:" + nodeCount);
			finalBucketsList.add(nodes2Split);
		}

	}

	/**
	 * 
	 * 使用LSH进行分桶
	 * 
	 * @title splitBucket
	 * @createdDate 2024-03-13 19:38
	 * @lastModifiedDate 2024-03-13 19:38
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param vectors
	 * @param nodecount
	 * @param nodes2Split
	 * @param bucketSize
	 * @return
	 * @return Map<Integer,List<Node4BasicNCov19>>
	 */
	private Map<Integer, List<Node4BasicNCov19>> splitBucket(boolean[][] vectors, int nodecount,
			List<Node4BasicNCov19> nodes2Split, int bucketSize) {
		Map<Integer, List<Node4BasicNCov19>> bucketMap = new HashMap<Integer, List<Node4BasicNCov19>>();

		int count = nodes2Split.size();
		// Size of dictionary。哈希字典大小
		int dictionarySize = 29903;

		// Number of buckets

		int buckets = (int) (count / bucketSize);

		// LSH parameters
		// the number of stages is also sometimes called thge number of bands
		int bands = 1;

		// Create and configure LSH algorithm
		LSHMinHash lsh = new LSHMinHash(bands, buckets, dictionarySize);

		int[][] counts = new int[bands][buckets];

		// Now we can proceed to LSH binning
		int[][] hashes = new int[count][];

		for (int i = 0; i < count; i++) {

			hashes[i] = lsh.hash(vectors[i]);
		}

		for (int i = 0; i < count; i++) {
			Node4BasicNCov19 n = nodes2Split.get(i);
			int bucketsIndex = hashes[i][0];
			if (bucketMap.containsKey(bucketsIndex)) {
				bucketMap.get(bucketsIndex).add(n);

			} else {
				List<Node4BasicNCov19> nodeList = new ArrayList<Node4BasicNCov19>();
				nodeList.add(n);
				bucketMap.put(bucketsIndex, nodeList);
			}
		}

		return bucketMap;
	}

//	protected TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>> containBackMut(List<IMutation4Rec> generateMutList,
//			List<IMutation4Rec> targetList) {
//		List<IMutation4Rec> backMutInGenerate = new ArrayList<IMutation4Rec>();
//		List<IMutation4Rec> backMutInTarget = new ArrayList<IMutation4Rec>();
//		for (IMutation4Rec m1 : generateMutList) {
//			for (IMutation4Rec m2 : targetList) {
//				// TODO 不在一个lineage上的indel的回复不是简单的判定祖先和衍生状态就可以的，所以这里先只考虑单位点的回复
//				if (MutationOperator.isBackMutation(m1, m2) && isSinglePositionMut(m1) && isSinglePositionMut(m2)) {
//					backMutInGenerate.add(m1);
//					backMutInTarget.add(m2);
//				}
//			}
//		}
//		TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>> twoTuple = new TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>>(
//				backMutInGenerate, backMutInTarget);
//		return twoTuple;
//	}

	protected TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>> containBackMut(List<IMutation4Rec> generateMutList,
			List<IMutation4Rec> targetList, Node4AppendTree targetNode) {
		List<IMutation4Rec> backMutInGenerate = new ArrayList<IMutation4Rec>();
		List<IMutation4Rec> backMutInTarget = new ArrayList<IMutation4Rec>();
		for (IMutation4Rec m1 : generateMutList) {
			for (IMutation4Rec m2 : targetList) {

				if (!MutationOperator.isBackMutation(m1, m2)) {
					// 如果粗糙的看状态判定已经是false了就不用仔细看了
					continue;
				}

				if (MutationOperator.isSinglePositionMut(m1) && MutationOperator.isSinglePositionMut(m2)) {
					// 单位点情况下，MutationOperator.isBackMutation()为true就一定是回复突变
					backMutInGenerate.add(m1);
					backMutInTarget.add(m2);
				} else if (MutationOperator.isDeletion(m1) && MutationOperator.isStrictInsertion(m2)) {
					if (m1.getAncestralState().length() > 1 && m2.getDerivedState().length() > 1) {
						// 是一对长度大于1的indel，需要根据状态仔细判定

						// 如果deletion在generate列表中，直接用target的状态即可，因为状态列表推出来的generate突变列表中的突变是相互独立的
						try {
							if (NodeMutationOperator.isBackMutUseState(m2, m1,
									targetNode.getListOfStateAfterMutations())) {
								backMutInGenerate.add(m1);
								backMutInTarget.add(m2);
							}
						} catch (Exception e) {
							e.printStackTrace();
						}
					}

				} else if (MutationOperator.isDeletion(m2) && MutationOperator.isStrictInsertion(m1)) {
					if (m2.getAncestralState().length() > 1 && m1.getDerivedState().length() > 1) {

						if (NodeMutationOperator.isBackMutUseNode(m1, m2, targetNode)) {
							backMutInGenerate.add(m1);
							backMutInTarget.add(m2);
						}
					}

				}
				// 如果m1和m2没有一个是deletion，又不满足都为singlePositionMut，那一定不会是回复突变了。

			}
		}
		TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>> twoTuple = new TwoTuple<List<IMutation4Rec>, List<IMutation4Rec>>(
				backMutInGenerate, backMutInTarget);
		return twoTuple;
	}

	private boolean manipulate(ResultsBean result) {
		Node4BasicNCov19 sourceNode = result.getSourceNode();
		Node4BasicNCov19 targetNode = result.getTargetNode();
		List<IMutation4Rec> generateMuts = result.getGenerateMutations();
		List<IMutation4Rec> backIMutation = result.getBackMutationsInGenerate();
		List<Node4BasicNCov19> siblings = EvolNodeUtil.getSibling(sourceNode);

		Optional<Node4BasicNCov19> targetParentOptional = EvolNodeUtil.getParent(targetNode);
		if (!targetParentOptional.isPresent()) {
			log.log(Level.INFO, "Target parent miss,something error found.", new Object[] { targetNode.getCGBID() });
			return false;
		}

		/*
		 * 如果target和source是neighbour也不进行嫁接，本质是mergesibling。
		 * 且如果又恰好parent的子节点只有target和source,
		 * 在deleteOneNode之后如果产生突变合并，合并的突变又在backMutationsInTarget中会导致状态异常。
		 */
		if (siblings.contains(targetNode)) {
			log.log(Level.INFO, "Target {0} and source {1} are sibling. ",
					new Object[] { targetNode.getCGBID(), sourceNode.getCGBID() });
			return false;
		}

		affectedNodes.add(sourceNode);
		affectedNodes.add(targetNode);
		if (siblings.size() == 1) {
//			如果sourceNode移走后产生一叉树，后面的deleteOneNode操作把sourceNode的parent移走，突变放到sibling上。这样map中的sibling和parent节点都产生了影响。不再作为本轮可被查找的节点。
			affectedNodes.addAll(siblings);
			Optional<Node4BasicNCov19> parentOptional = EvolNodeUtil.getParent(sourceNode);
			if (parentOptional.isPresent()) {
				affectedNodes.add(parentOptional.get());
			}
		}
		CGBNodeUtil.deleteOneNode(sourceNode);

		// 注意：parent的父节点的获取必须在deleteOneNode后进行，否则若受到deletOneNode影响发生父节点变动可能导致状态异常
		Node4BasicNCov19 parentOfTarget = EvolNodeUtil.getParent(targetNode).get();
		if (backIMutation.isEmpty()) {

			sourceNode.setMutations(generateMuts);
			// targetNode可能是叶子，这时候需要生成midNode进行嫁接
			if (targetNode.getChildCount() == 0) {
				log.log(Level.INFO, "Target {0} is a leaf, we need generate a midnode.",
						new Object[] { targetNode.getCGBID() });
				LocalDate targetDate = targetNode.getLocalDate();
				Node4AppendTree midNode = new Node4AppendTree();

				List<IMutation4Rec> commonMuts = new ArrayList<>(targetNode.getMutations());
				midNode.setMutations(commonMuts);
				targetNode.removeAllParent();
				targetNode.getMutations().clear();
				parentOfTarget.addChild(midNode);
				midNode.addChild(targetNode);
				midNode.setLocalDate(targetDate.minusDays(1));
				QuickUtil.adjustParentDate(midNode);
//				TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);
//				TreeAppenderHelper.assignNodeWithStatesAndMuts((Node4AppendTree) targetNode);
				engraftNode(midNode, sourceNode);
			} else {
				engraftNode(targetNode, sourceNode);
			}
		} else {
			log.log(Level.INFO, "Target {0} has back mutation of generate list.",
					new Object[] { targetNode.getCGBID() });
			// 是裂开的部分嫁接
			generateMuts.removeAll(backIMutation);
			sourceNode.setMutations(generateMuts);

			LocalDate targetDate = targetNode.getLocalDate();
			Node4AppendTree midNode = new Node4AppendTree();

			List<IMutation4Rec> commonMuts = new ArrayList<>(targetNode.getMutations());
			commonMuts.removeAll(result.getBackMutationsInTarget());
			midNode.setMutations(commonMuts);
			targetNode.removeAllParent();
			targetNode.setMutations(result.getBackMutationsInTarget());
			parentOfTarget.addChild(midNode);
			midNode.addChild(targetNode);
			midNode.setLocalDate(targetDate.minusDays(1));
			QuickUtil.adjustParentDate(midNode);
//			TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);
//			TreeAppenderHelper.assignNodeWithStatesAndMuts((Node4AppendTree) targetNode);
			engraftNode(midNode, sourceNode);
		}
//		TreeAppenderHelper.assignNodeWithStatesAndMuts((Node4AppendTree) sourceNode);
		return true;
	}

	class ResultsBean {
		Node4BasicNCov19 targetNode;
		Node4BasicNCov19 sourceNode;
		List<IMutation4Rec> generateMutations;
		List<IMutation4Rec> backMutationsInGenerate;
		List<IMutation4Rec> backMutationsInTarget;
		int decrease;

		public Node4BasicNCov19 getTargetNode() {
			return targetNode;
		}

		public void setTargetNode(Node4BasicNCov19 targetNode) {
			this.targetNode = targetNode;
		}

		public Node4BasicNCov19 getSourceNode() {
			return sourceNode;
		}

		public void setSourceNode(Node4BasicNCov19 sourceNode) {
			this.sourceNode = sourceNode;
		}

		public List<IMutation4Rec> getGenerateMutations() {
			return generateMutations;
		}

		public void setGenerateMutations(List<IMutation4Rec> generateMutations) {
			this.generateMutations = generateMutations;
		}

		public List<IMutation4Rec> getBackMutationsInGenerate() {
			return backMutationsInGenerate;
		}

		public void setBackMutationsInGenerate(List<IMutation4Rec> backMutationsInGenerate) {
			this.backMutationsInGenerate = backMutationsInGenerate;
		}

		public int getDecrease() {
			return decrease;
		}

		public void setDecrease(int decrease) {
			this.decrease = decrease;
		}

		public List<IMutation4Rec> getBackMutationsInTarget() {
			return backMutationsInTarget;
		}

		public void setBackMutationsInTarget(List<IMutation4Rec> backMutationsInTarget) {
			this.backMutationsInTarget = backMutationsInTarget;
		}

	}

	public void polish(Node4BasicNCov19 root) throws ParseException {
		long startTime = System.currentTimeMillis(); // 获取开始时间

		this.imutableWholeRoot = root;

		log.info("================================\nStart to run class RoutinePolish_PartSplitSameEngraft_MinHash...");
		int round = 2;
		do {
			shouldRunAgain = false;
			log.log(Level.INFO, "This is round {0}", 3 - round);
			nodeID2ListOfStateAfterMutations.clear();
			runAnalysis(imutableWholeRoot);

			bucketMap.clear();
			affectedNodes.clear();
			node2IdMap.clear();
			alreadySearchedSource.clear();

//			================进行全树的状态重新赋值(好像不需要，因为用的不是node的state属性)========================
			IOEncapsulator.initializeCGBIDs(root);
			Node4AppendTree temp = (Node4AppendTree) root;
			EvolNodeUtil.initializeSize(temp);
			temp.setCumulatedMutations(new LinkedList<>());
			try {
				CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(temp, false, log);
				log.log(Level.INFO, "After RoutinePolish_PartSplitSameEngraft_MinHash, we need assign states again.");
			} catch (ParseException e) {

				e.printStackTrace();
			}

			round--;

		} while (shouldRunAgain && round > 0);
		log.log(Level.INFO, "Total cases are: {0} \n================================", totalCase.getValue());
		long endTime = System.currentTimeMillis(); // 获取结束时间
		System.out.println("程序运行时间： " + (endTime - startTime) + "ms");

	}

}
