package egps.module.ncov.analysis.polish;

import java.io.File;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import egps.common.util.EGPSListUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeAppenderDefaultImp;
import egps.module.ncov.analysis.treebuilder.TreeAppenderHelper;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.module.parsimonytree.StateAfterMutationWithCacheHash;
import egps.valuable.CGBNodeUtil;

/**
 * 查找裂开后状态一样的点，采用枚举的方式，突变阈值不能设置的太大，会影响查找速度。一般设置到5，2分钟左右。设置到10时间也还可接受。
 * 
 * @title RoutinePolish_FindSameStateNodesWithSplit2
 * @createdDate 2023-08-28 14:54
 * @lastModifiedDate 2023-08-28 14:54
 * @author yjn
 * @since 1.7
 * 
 */
public class RoutinePolish_FindSameStateNodesWithSplit extends RoutinePolish_EngraftSameStateNodes {

	private Logger log = Logger.getLogger(RoutinePolish_FindSameStateNodesWithSplit.class.getName());

	WholeGenomeRecover0304 wholeGenomeRecover0304 = new WholeGenomeRecover0304();

//	RoutinePolish_FindSameStateNodesWithSplit2(String mainDataFilePath, String accFilePath) {
//		File mainDataFile = new File(mainDataFilePath);
//		File accFile = new File(accFilePath);
//		NCov19Data data;
//		try {
//			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
//			imutableWholeRoot = data.getRootNode();
//
//		} catch (Exception e) {
//
//			e.printStackTrace();
//		}
//	}

	private Map<StateList, List<Bean>> getSplitSameStateNodePair(int thredshold) {
		Node4BasicNCov19 mrca = OutgroupOperator.getSARSCov2MRCA(imutableWholeRoot);
		Map<StateList, List<Bean>> state2NodeAndSplitMutsMap = new HashMap<StateList, List<Bean>>();
		EvolNodeUtil.recursiveIterateTreeIF(mrca, n -> {

			List<IMutation4Rec> muts = n.getMutations();
			if (muts.size() > 1 && muts.size() < thredshold) {// 只考虑突变数目≥2的

				// 获取所有裂开中间态的突变组合,且已按照突变数从多到少排序好
				List<List<IMutation4Rec>> mutsCombination = generateCombinations(muts);

				Node4BasicNCov19 parent = EvolNodeUtil.getParent(n).get();
				if (parent != null && parent.getLocalDate() != null) {
					List<StateAfterMutation> parentStates;
					try {
						parentStates = getNodeID2ListOfStateAfterMutations().get(parent);
						for (List<IMutation4Rec> combination : mutsCombination) {
							List<StateAfterMutation> deepCloneListOfStateAfterMutation_temp = MutationOperator
									.deepCloneListOfStateAfterMutation(parentStates);

							for (IMutation4Rec m : combination) {
								try {
									wholeGenomeRecover0304.processOneMutation(m,
											deepCloneListOfStateAfterMutation_temp);
								} catch (ParseException e) {
									System.err.println(
											n.getCGBID().concat(" has parse exception. ") + n.getAccessionNumber());
									System.err.println("Error mutation is: ".concat(m.getFullInformation()));
									throw e;
								}
							}

							// 采用局部享元，降低内存消耗。同时使用hashcode缓存的StateAfterMutation类
							List<StateAfterMutationWithCacheHash> statesNew = useStateAfterMutationFactoryClone(
									deepCloneListOfStateAfterMutation_temp);
							
							//需要排序再放入map和判定contain，否则一样状态不一样顺序的找不到
							Collections.sort(statesNew);
							StateList stateList = new StateList(statesNew);

							if (state2NodeAndSplitMutsMap.containsKey(stateList)) {
								Bean bean = new Bean(n, combination);

								state2NodeAndSplitMutsMap.get(stateList).add(bean);
								// 找个一个突变组合，其余就不再放入了
								break;
							} else {
								Bean bean = new Bean(n, combination);
								List<Bean> beanList = new ArrayList<>();
								beanList.add(bean);
								state2NodeAndSplitMutsMap.put(stateList, beanList);

							}
						}

					} catch (ParseException e1) {

						e1.printStackTrace();
					}
				}
			}
		});

		return state2NodeAndSplitMutsMap;

	}

	/**
	 * 
	 * 获取一个节点的突变的裂开突变组合。因为可能会有裂开对不裂开的情况，所以这里也放上了全集。
	 * 但一定要在不存在节点对节点状态一样的情况下运行。即刚跑完EngraftSaemStateNodes后，否则一组会有多条裂开记录。
	 * 例：{A1T,A2T,A3T}的裂开组合有{A1T},{A2T},{A3T},{A1T,A2T},{A1T,A3T},{A2T,A3T}，{A1T,A2T,A3T}
	 * 
	 * @title generateCombinations
	 * @createdDate 2023-08-28 14:51
	 * @lastModifiedDate 2023-08-28 14:51
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param nodeMuts
	 * @return void
	 */
	private List<List<IMutation4Rec>> generateCombinations(List<IMutation4Rec> nodeMuts) {
		List<List<IMutation4Rec>> result = new ArrayList<>();
		for (int i = 1; i <= nodeMuts.size(); i++) {
			backtrack(result, new ArrayList<>(), nodeMuts, 0, i);
		}

		// 使用自定义比较器来根据子列表的大小进行排序
		Collections.sort(result, new Comparator<List<IMutation4Rec>>() {
			@Override
			public int compare(List<IMutation4Rec> list1, List<IMutation4Rec> list2) {
				// 比较子列表的大小（元素数量）
				return Integer.compare(list2.size(), list1.size());
			}
		});
		return result;
	}

	private void backtrack(List<List<IMutation4Rec>> result, List<IMutation4Rec> temp, List<IMutation4Rec> nodeMuts,
			int start, int count) {
		if (count == 0) {
			result.add(new ArrayList<>(temp));
			return;
		}

		for (int i = start; i < nodeMuts.size(); i++) {
			temp.add(nodeMuts.get(i));
			backtrack(result, temp, nodeMuts, i + 1, count - 1);
			temp.remove(temp.size() - 1);
		}
	}

	private static HashMap<StateAfterMutationWithCacheHash, StateAfterMutationWithCacheHash> stateAfterMutationFactory = new HashMap<StateAfterMutationWithCacheHash, StateAfterMutationWithCacheHash>(
			1 << 10);

	/**
	 * 
	 * 该方法通过StateAfterMutation的部分享元，来降低内存消耗
	 * 
	 * @title useStateAfterMutationFactoryClone
	 * @createdDate 2021-08-17 18:38
	 * @lastModifiedDate 2021-08-17 18:38
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param states
	 * @return
	 * @return List<StateAfterMutation>
	 */
	protected static List<StateAfterMutationWithCacheHash> useStateAfterMutationFactoryClone(
			List<StateAfterMutation> states) {
		List<StateAfterMutationWithCacheHash> fromFactory = new ArrayList<>();

		for (StateAfterMutation sm : states) {
			StateAfterMutationWithCacheHash getState = stateAfterMutationFactory.get(sm);
			if (getState != null) {
				fromFactory.add(getState);
			} else {
				StateAfterMutationWithCacheHash stateAfterMutationWithCacheHash = new StateAfterMutationWithCacheHash(
						sm.getInsutePlaceState(), sm.getPosition(), sm.getInsertionState());
				stateAfterMutationFactory.put(stateAfterMutationWithCacheHash, stateAfterMutationWithCacheHash);
				fromFactory.add(stateAfterMutationWithCacheHash);
			}
		}

		return fromFactory;

	}

	private static List<StateAfterMutationWithCacheHash> deepCloneListOfStateAfterMutation(
			List<StateAfterMutation> listOfStateAfterMutations) {
		List<StateAfterMutationWithCacheHash> ret = new ArrayList<>();

		for (StateAfterMutation stateAfterMutation : listOfStateAfterMutations) {
			StateAfterMutationWithCacheHash stateAfterMutationWithCacheHash = new StateAfterMutationWithCacheHash(
					stateAfterMutation.getInsutePlaceState(), stateAfterMutation.getPosition(),
					stateAfterMutation.getInsertionState());

			ret.add(stateAfterMutationWithCacheHash);
		}
		return ret;
	}

	/**
	 * 寻找裂开状态一样的节点并进行嫁接
	 * 
	 * @throws ParseException
	 */
	public void runAnalysis(int threshold) throws ParseException {

		// 获取状态相同的位置对
		Map<StateList, List<Bean>> splitSameStateNodePair = getSplitSameStateNodePair(threshold);

		// 用于记录那些已经被操作过的节点，因为可能出现一个节点的两种状态和另外两个节点匹配，这样会出现多条记录，导致操作冲突。
		List<Node4BasicNCov19> nodesProcessed = new ArrayList<Node4BasicNCov19>();

		// 筛选一个状态对应多个裂开节点的记录
		for (Map.Entry<StateList, List<Bean>> entry : splitSameStateNodePair.entrySet()) {
			List<Bean> beans = entry.getValue();

			// ========1.筛选同一状态对应节点数目多余1个的===========
			if (beans.size() < 2) {// 状态相同位置少于2个，不是需要嫁接的节点对，跳过这个entry
				continue;
			}

			// ========2.找到同一状态中累积突变最少的节点==============
			int samllestAccMutSize = Integer.MAX_VALUE;
			Bean samllestAccMutBean = null;

			for (Bean b : beans) {
				Node4BasicNCov19 n = b.getNode();
				int accMutSize = NodeMutationOperator.getAllMutationsFromRoot(n).size();
				if (accMutSize < samllestAccMutSize) {
					samllestAccMutSize = accMutSize;
					samllestAccMutBean = b;
				} else if (accMutSize == samllestAccMutSize) {
					if (samllestAccMutBean.getNode().getLocalDate().isAfter(n.getLocalDate())) {
						samllestAccMutSize = accMutSize;
						samllestAccMutBean = b;
					}
				}
			}

			// ==============3.开始进行同状态节点的嫁接============================
			if (samllestAccMutBean == null) {
				// 按道理bean.size()>1后，samllestAccMutBean不会为null，这里就是加一个保护
				continue;
			}

			// 一组List<Bean> beans 里只能嫁接一对，否则突变会出错。剩下得的等下一轮。
			boolean hasEngrafted = false;
			for (Bean b : beans) {
				Node4BasicNCov19 samllestAccMutNode = samllestAccMutBean.getNode();
				Node4BasicNCov19 n = b.getNode();
				boolean hasProcessed = nodesProcessed.contains(samllestAccMutNode) || nodesProcessed.contains(n);
				if (!n.equals(samllestAccMutBean.getNode()) && samllestAccMutNode.getParent() != null
						&& n.getParent() != null && !hasEngrafted && !hasProcessed) {
					nodesProcessed.add(samllestAccMutNode);
					nodesProcessed.add(n);

//					if (whetherEngraftNode(samllestAccMutNode, n)) {
					moveSameStateClade(samllestAccMutBean, b, nodesProcessed);
					hasEngrafted = true;
//					} else {
//						log.log(Level.INFO, "{0} date is too early, so don't engraft {0}",
//								new Object[] { n.getCGBID() });
//					}
				}
			}
		}
	}

	/**
	 * 
	 * 实现嫁接操作的方法
	 * 
	 * @title moveSameStateClade
	 * @createdDate
	 * @lastModifiedDate 2023-10-20 13:41
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param targetBean
	 * @param need2engraftBean
	 * @param nodesProcessed
	 * @return void
	 */
	private void moveSameStateClade(Bean targetBean, Bean need2engraftBean, List<Node4BasicNCov19> nodesProcessed) {

		totalCase.increment();
		shouldRunAgain = true;

		Node4BasicNCov19 target = targetBean.getNode();
		Node4BasicNCov19 need2engraft = need2engraftBean.getNode();
		log.log(Level.INFO, "Move {0} to {1}", new Object[] { need2engraft.getCGBID(), target.getCGBID() });
		log.log(Level.INFO, "The date of target and the date of node need to move {0} / {1}",
				new Object[] { target.getLocalDate(), need2engraft.getLocalDate() });

		// 注意：移除need2engraft后，如果本身只有一个sibling,会影响sibling的突变，导致实际的和splitSameStateNodePair中记录的信息不一致。这时候sibling在这一轮不能处理，要加入nodesProcessed中。
		Node4BasicNCov19 parentOfEngraft = EvolNodeUtil.getParent(need2engraft).get();

		if (parentOfEngraft.getChildCount() < 3) {
			Node4BasicNCov19 sibling = EvolNodeUtil.getSibling(need2engraft).get(0);
			nodesProcessed.add(sibling);
		}

		// ==========1.获取target和need2engraft节点的特有突变======================
		List<IMutation4Rec> targetSpecificMuts = EGPSListUtil.calculateSubtract(target.getMutations(),
				targetBean.getSplitMuts());
		List<IMutation4Rec> engraftSpecificIMuts = EGPSListUtil.calculateSubtract(need2engraft.getMutations(),
				need2engraftBean.getSplitMuts());

		// ==================2.开始进行嫁接=====================================

		// 不同情况下进入实际嫁接操作方法的有可能是target、need2engraft本身，也可能是新生成的midNode，两个real节点就是记录的最终进入操作方法的节点。
		Node4BasicNCov19 realTarget = target;
		Node4BasicNCov19 realEngraft = need2engraft;

		if (targetSpecificMuts.size() == 0 && target.getChildCount() != 0) {
			// 情况(1)target是不需要裂开的内节点时。target可以作为真实嫁接的目标节点
			log.log(Level.INFO,
					"Situation1,Target {0} is  of an internal node that do not need to split, we do not need to generate a midTargetNode.",
					new Object[] { target.getCGBID() });
			// 这时候对于split方法，need2engraft节点一定是裂开状态和target一致，所以需要生成一个midNode2Engraft
			Node4AppendTree midNode4Engraft = new Node4AppendTree();
			need2engraft.removeAllParent();
			midNode4Engraft.addChild(need2engraft);
			midNode4Engraft.setLocalDate(need2engraft.getLocalDate().minusDays(1));
			parentOfEngraft.addChild(midNode4Engraft);
			need2engraft.setMutations(engraftSpecificIMuts);

			// 设置real节点
			realEngraft = midNode4Engraft;

		} else {
			// 情况(2) target需要裂开或者target是叶子节点时，都需要生成一个midNode2Target
			log.log(Level.INFO, "Situation2,Target {0} is a leaf or need to split, we need generate a midTargetNode.",
					new Object[] { target.getCGBID() });

			// 生成一个midNode2Target
			Node4BasicNCov19 parentOfTarget = EvolNodeUtil.getParent(target).get();
			Node4AppendTree midNode4Target = new Node4AppendTree();
			target.removeAllParent();
			midNode4Target.addChild(target);
			midNode4Target.setLocalDate(target.getLocalDate().minusDays(1));
			parentOfTarget.addChild(midNode4Target);
			QuickUtil.adjustParentDate(midNode4Target);

			// 重新赋值突变
			List<IMutation4Rec> commonMuts = new ArrayList<>(targetBean.getSplitMuts());
			midNode4Target.setMutations(commonMuts);
			target.setMutations(targetSpecificMuts);
			TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode4Target);

			// 设置real节点
			realTarget = midNode4Target;

			/*
			 * 
			 * 情况（2.1）need2engraft不需要裂开。 这时将need2engraft作为realEngraft即可，不用生成midNode4Engraft。
			 */
			// *****不再使用CRITERON_OF_MERGE，拓扑结构统一在RoutainPolish_MergeParallelNoMutPathAndRearrangeTopology解决******
//			long between = ChronoUnit.DAYS.between(target.getLocalDate(), need2engraft.getLocalDate());
//			if (between < TreeBuilderParameter.CRITERON_OF_MERGE && engraftSpecificIMuts.size() == 0) {
			if (engraftSpecificIMuts.size() == 0) {
				log.log(Level.INFO, "Situation2.1,Engraft {0} do not need to split.",
						new Object[] { need2engraft.getCGBID() });
			} else {
				log.log(Level.INFO, "Situation2.2,Engraft {0} need to split, we need generate a midEngraftNode.",
						new Object[] { need2engraft.getCGBID() });
				// 情况（2.2）need2engraft需要裂开，所以需要生成一个midNode2Engraft
				Node4AppendTree midNode4Engraft = new Node4AppendTree();
				need2engraft.removeAllParent();
				midNode4Engraft.addChild(need2engraft);
				midNode4Engraft.setLocalDate(need2engraft.getLocalDate().minusDays(1));
				parentOfEngraft.addChild(midNode4Engraft);

				// 重新赋值突变
				need2engraft.setMutations(engraftSpecificIMuts);

				// 设置real节点
				realEngraft = midNode4Engraft;
			}

		}

		moveSameStateCladeWithTimeAdjust(realTarget, realEngraft);
	}

	public void polish(Node4BasicNCov19 root) throws ParseException {
		this.imutableWholeRoot = root;

		log.info(
				"================================\nStart to run class RoutinePolish_EngraftSameStateNodesWithSplit...");
		int round = 1;
		do {
			shouldRunAgain = false;
			log.log(Level.INFO, "This is round {0}", round);
			nodeID2ListOfStateAfterMutations.clear();
			int threshold = 10;
			runAnalysis(threshold);
			round++;
		} while (shouldRunAgain);
		log.log(Level.INFO, "Total cases are: {0} \n================================", totalCase.getValue());

	}

	class Bean {
		Node4BasicNCov19 node;
		List<IMutation4Rec> splitMuts;
		List<StateAfterMutation> splitState;

		public Bean(Node4BasicNCov19 node, List<IMutation4Rec> splitMuts) {
			this.node = node;
			this.splitMuts = splitMuts;
		}

		public Bean(Node4BasicNCov19 node, List<IMutation4Rec> splitMuts, List<StateAfterMutation> splitState) {
			this.node = node;
			this.splitMuts = splitMuts;
			this.splitState = splitState;
		}

		public Node4BasicNCov19 getNode() {
			return node;
		}

		public void setNode(Node4BasicNCov19 node) {
			this.node = node;
		}

		public List<IMutation4Rec> getSplitMuts() {
			return splitMuts;
		}

		public void setSplitMuts(List<IMutation4Rec> splitMuts) {
			this.splitMuts = splitMuts;
		}

		public List<StateAfterMutation> getSplitState() {
			return splitState;
		}

		public void setSplitState(List<StateAfterMutation> splitState) {
			this.splitState = splitState;
		}

	}

	class StateList {
		List<StateAfterMutationWithCacheHash> stateList;
		private int cachedHashCode = 0;
		private boolean isHashCodeCached = false;

		public StateList(List<StateAfterMutationWithCacheHash> stateList) {
			this.stateList = stateList;
		}

		@Override
		public int hashCode() {

			if (!isHashCodeCached) {
				cachedHashCode = Objects.hash(stateList);
				isHashCodeCached = true;
			}
			return cachedHashCode;
		}

		@Override
		public boolean equals(Object obj) {
			if (this == obj)
				return true;
			if (obj == null || getClass() != obj.getClass())
				return false;
			StateList other = (StateList) obj;
			if (stateList.size() != other.stateList.size()) {
				return false;
			}
			return Objects.equals(stateList, other.stateList);
		}
	}

	public static void main(String[] args) {
//		 一次性创建PrintStream输出流
//		try {
////			PrintStream ps = new PrintStream(new FileOutputStream(
////					"C:\\Users\\Evolgen\\Desktop\\cgb_data\\0605sampled\\sameStatesNodeWithSplit2.txt"));
//			PrintStream ps = new PrintStream(
//					new FileOutputStream("G:\\yjn\\cgb相关\\cgb树优化\\sameStatesNodeWithSplit2.txt"));
//
////			PrintStream ps = new PrintStream(new FileOutputStream(
////					"C:\\Users\\yjn\\Desktop\\树优化查看\\split\\sameStatesNodeWithSplit.txt"));
//			System.setOut(ps);
//		} catch (FileNotFoundException e) {
//			e.printStackTrace();
//		}

//		String mainDataFilePath = "C:\\Users\\Evolgen\\Desktop\\cgb_data\\data.2023-07-17\\mainDataFile.txt";
//		String accFilePath = "C:\\Users\\Evolgen\\Desktop\\cgb_data\\data.2023-07-17\\accessionNumbers.txt";
//		String outPutFilePath = "G:\\yjn\\cgb相关\\cgb树优化\\sameStatesNodeWithSplit2.txt";
//		int threshold = 5;

//		String mainDataFilePath = args[0];
//		String accFilePath = args[1];
//		String outPutFilePath = args[2];
//		int threshold = Integer.parseInt(args[3]);

//		Map<StateList, List<Bean>> splitSameStateNodePair = test.getSplitSameStateNodePair(threshold);

		// 筛选一个状态对应多个裂开节点的记录

//		BufferedWriter writer;
//		try {
//			writer = new BufferedWriter(new FileWriter(new File(outPutFilePath)));
//			for (Map.Entry<StateList, List<Bean>> entry : splitSameStateNodePair.entrySet()) {
//				List<Bean> node2SplitMuts = entry.getValue();
//				if (node2SplitMuts.size() > 1) {
//					for (Bean b : node2SplitMuts) {
//						writer.write(b.getNode().getCGBID() + "\t" + b.getSplitMuts() + ";");
//					}
//					writer.write("\n");
//
//				}
//
//			}
//			writer.close();
//		} catch (IOException e) {
//
//			e.printStackTrace();
//		}

		String mainDataFilePath = "C:\\Users\\yjn\\Desktop\\data\\data.2021-09-09\\mainDataFile.txt";
		String accFilePath = "C:\\Users\\yjn\\Desktop\\data\\data.2021-09-09\\accessionNumbers.txt";
		File mainDataFile = new File(mainDataFilePath);
		File accFile = new File(accFilePath);

		long startTime = System.currentTimeMillis();
		try {
			NCov19Data data;
			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();
			RoutinePolish_FindSameStateNodesWithSplit test = new RoutinePolish_FindSameStateNodesWithSplit();

			Node4AppendTree imutableWholeRoot = CGBNodeUtil.convertBasicNode2appendNode(root);

			// 初始化已有树的属性
			imutableWholeRoot.setCumulatedMutations(new LinkedList<>());
			TreeAppenderDefaultImp treeAppenderDefaultImp = new TreeAppenderDefaultImp();
//			treeAppenderDefaultImp.initializeProperties(imutableWholeRoot , false);
			test.imutableWholeRoot = imutableWholeRoot;
			test.runAnalysis(5);
			data.setRootNode(imutableWholeRoot);
			File afterPolishMainFile = new File("C:\\Users\\yjn\\Desktop\\splitPolish\\mainDataFile_afterPolish.txt");
			File afterPolishAccFile = new File(
					"C:\\Users\\yjn\\Desktop\\splitPolish\\accessionNumbers_afterPolish.txt");
			IOEncapsulator.exportRootNode2standardV2(data, afterPolishMainFile, afterPolishAccFile);
		} catch (Exception e) {

			e.printStackTrace();
		}

		long endTime = System.currentTimeMillis();
		System.out.println("运行时间：" + (endTime - startTime) + "ms");
	}

}
