package egps.module.ncov.analysis.polish;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableInt;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeAppenderDefaultImp;
import egps.module.ncov.analysis.treebuilder.TreeAppenderHelper;
import egps.module.ncov.analysis.treebuilder.TreeBuilderParameter;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.FinalNodeStatesConsumer;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;

/**
 * 寻找state一样的节点，并进行嫁接合并，从而降低全树的总突变数
 * 
 * @title RoutinePolish_FindSameStateNodePair
 * @createdDate 2023-08-14 16:24
 * @lastModifiedDate 2023-08-14 16:24
 * @author yjn,zjw
 * @since 1.7
 * 
 */
public class RoutinePolish_EngraftSameStateNodes implements ITreePolishment {

	private Logger log = Logger.getLogger(RoutinePolish_EngraftSameStateNodes.class.getName());
	protected boolean shouldRunAgain = false;
	protected MutableInt totalCase = new MutableInt();
	protected Node4BasicNCov19 imutableWholeRoot;
	protected Map<Node4BasicNCov19, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = new HashMap<>(2097152);

	/**
	 * 
	 * 获取节点到突变状态的map。 注意：这里使用了懒加载，如果树和节点状态发生变化后，要重新更新这个map。可以通过赋空让它重新初始化。
	 * 
	 * @title getNodeID2ListOfStateAfterMutations
	 * @createdDate
	 * @lastModifiedDate 2023-08-21 14:24
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @throws ParseException
	 * @return Map<Node4BasicNCov19,List<StateAfterMutation>>
	 */
	protected Map<Node4BasicNCov19, List<StateAfterMutation>> getNodeID2ListOfStateAfterMutations()
			throws ParseException {

		if (nodeID2ListOfStateAfterMutations.isEmpty()) {
			WholeGenomeRecover0304 wholeGenomeRecover0304 = new WholeGenomeRecover0304();
			FinalNodeStatesConsumer con = new FinalNodeStatesConsumer() {
				@Override
				public void accept(Node4BasicNCov19 currNode, List<IMutation> cumulatedMutations,
						List<StateAfterMutation> states) {
					if (currNode.getLocalDate() != null) {
						Collections.sort(states);
						nodeID2ListOfStateAfterMutations.put(currNode, states);
					}

				}
			};
			try {
				wholeGenomeRecover0304.memorySaveIterateWholeTree2doSomeThing(imutableWholeRoot, con);
			} catch (ParseException e) {
				e.printStackTrace();
				throw e;
			}
		}
		return nodeID2ListOfStateAfterMutations;
	}
	
	
	


	/**
	 * 
	 * 寻找相同状态并进行嫁接的主程序
	 * 
	 * @title runAnalysis
	 * @createdDate
	 * @lastModifiedDate 2023-08-21 14:25
	 * @author yjn,zjw
	 * @since 1.7
	 * 
	 * @throws ParseException
	 * @return void
	 */
	public void runAnalysis() throws ParseException {

		// ================1. 寻找状态一样的节点对=============================
		Map<List<StateAfterMutation>, List<Node4BasicNCov19>> listOfStateAfterMutations2NodeList = new HashMap<>();
		iterate2GetSameStateNodes(imutableWholeRoot, listOfStateAfterMutations2NodeList);

		// =================2.进行嫁接==================================
		for (Map.Entry<List<StateAfterMutation>, List<Node4BasicNCov19>> entry : listOfStateAfterMutations2NodeList
				.entrySet()) {
			if (entry.getValue().size() <= 1) {
				// 状态一样的节点不超过1个，不需要嫁接
				continue;
			}

			List<Node4BasicNCov19> nodes = entry.getValue();
			int samllestAccMutSize = Integer.MAX_VALUE;
			Node4BasicNCov19 samllestAccMutNode = null;

			// 找到累积突变最少的节点
			for (Node4BasicNCov19 n : nodes) {
				int accMutSize = NodeMutationOperator.getAllMutationsFromRoot(n).size();
				if (accMutSize < samllestAccMutSize) {
					samllestAccMutSize = accMutSize;
					samllestAccMutNode = n;
				} else if (accMutSize == samllestAccMutSize) {
					if (samllestAccMutNode.getLocalDate().isAfter(n.getLocalDate())) {
						samllestAccMutSize = accMutSize;
						samllestAccMutNode = n;
					}
				}
			}

			// 开始嫁接树
			if (samllestAccMutNode != null) {
				for (Node4BasicNCov19 n : nodes) {
					if (!n.equals(samllestAccMutNode) && samllestAccMutNode.getParent() != null
							&& n.getParent() != null) {
//						if (whetherEngraftNode(samllestAccMutNode, n)) {
						moveSameStateClade(samllestAccMutNode, n);
//						} else {
//							log.log(Level.INFO, "{0} date is too early, so don't engraft {0}",
//									new Object[] { n.getCGBID() });
//						}
					}
				}
			}

		}

	}

	/**
	 * 是用来判断是否可以嫁接，如果need2engraft时间比target的generationThreshold代祖先节点时间还要早就不在进行嫁接。
	 * 
	 * @param target
	 * @param need2engraft
	 * @return
	 */
	protected boolean whetherTimePermit(Node4BasicNCov19 target, Node4BasicNCov19 need2engraft,int generationThreshold) {
		Node4BasicNCov19 parent = EvolNodeUtil.getParent(target).get();
		LocalDate parentDate = parent.getLocalDate();

		int generation = 0;
		while (!need2engraft.getLocalDate().isAfter(parentDate)) {
			parent = EvolNodeUtil.getParent(parent).get();
			parentDate = parent.getLocalDate();
			generation++;
		}

		if (generation >generationThreshold) {
			return false;
		} else {
			return true;
		}
	}

	private void moveSameStateClade(Node4BasicNCov19 target, Node4BasicNCov19 need2engraft) {

		totalCase.increment();
		shouldRunAgain = true;
		log.log(Level.INFO, "Move {0} to {1}", new Object[] { need2engraft.getCGBID(), target.getCGBID() });
		log.log(Level.INFO, "The date of target and the date of node need to move {0} / {1}",
				new Object[] { target.getLocalDate(), need2engraft.getLocalDate() });

		if (need2engraft.getLocalDate().isAfter(target.getLocalDate())) {
			// 寻找Target的后代节点中无突变且时间和Need2Engraft更接近的点作为新的Target
			target = adjustTargetNodeAccording2date(target, need2engraft.getLocalDate());
		}

		if (target.getChildCount() == 0) {
			log.log(Level.INFO, "Target {0} is a leaf, we need generate a midnode.",
					new Object[] { target.getCGBID() });
			LocalDate targetDate = target.getLocalDate();
			Node4AppendTree midNode = new Node4AppendTree();
			Node4BasicNCov19 parentOfTarget = EvolNodeUtil.getParent(target).get();
			List<IMutation4Rec> commonMuts = new ArrayList<>(target.getMutations());
			midNode.setMutations(commonMuts);
			target.removeAllParent();
			target.getMutations().clear();
			parentOfTarget.addChild(midNode);
			midNode.addChild(target);
			midNode.setLocalDate(targetDate.minusDays(1));
			QuickUtil.adjustParentDate(midNode);

			TreeAppenderHelper.assignNodeWithStatesAndMuts(midNode);

			moveSameStateCladeWithTimeAdjust(midNode, need2engraft);
		} else {
			moveSameStateCladeWithTimeAdjust(target, need2engraft);
		}

	}

	protected void moveSameStateCladeWithTimeAdjust(Node4BasicNCov19 realTarget, Node4BasicNCov19 need2engraft) {

		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(need2engraft);
		need2engraft.removeAllChild();
		// 将要嫁接的realEngraft从树上脱离
		CGBNodeUtil.deleteOneNode(need2engraft);
		if (children.size() == 0) {// need2engraft是叶子，直接接在target后即可
			log.log(Level.INFO, "Need2engraft {0} is a leaf. ", new Object[] { need2engraft.getCGBID() });
			need2engraft.getMutations().clear();
			engraftNode(realTarget, need2engraft);
		} else {
			log.log(Level.INFO, "Need2engraft {0} is an internal node, so we move its children to real target {1}. ",
					new Object[] { need2engraft.getCGBID(), realTarget.getCGBID() });
			for (Node4BasicNCov19 child : children) {
				engraftNode(realTarget, child);
			}
		}

		// 因为是两个节点下子节点的合并，可能产生平行的无突变枝，需要处理并重排拓扑结构
		// *****现在统一在RoutainPolish_MergeParallelNoMutPathAndRearrangeTopology解决******
//		mergeParallelNoMutPath.method4NewGeneratedNoMutNodeInPolish(10, realTarget);

	}

	protected void engraftNode(Node4BasicNCov19 destination, Node4BasicNCov19 source) {
		log.log(Level.INFO, "Start to engraft node.");
		log.log(Level.INFO, "Engraft {0} to {1}. ", new Object[] { source.getCGBID(), destination.getCGBID() });

		// 如果source的时间要早于或者等于destination，就需要进行时间调整
//		if (!source.getLocalDate().isAfter(destination.getLocalDate())) {
//			log.log(Level.INFO, "Source's date {0} isn't after destination's date {1}. So we need adjust time.",
//					new Object[] { source.getLocalDate(), destination.getLocalDate() });
//			timeAdjust(destination, source);
//			log.log(Level.INFO, "After time adjustation, source's date is {0}, destination's date is {1}",
//					new Object[] { source.getLocalDate(), destination.getLocalDate() });
//		}

		destination.addChild(source);

		// 进行局部时间推断，重新赋值时间
		TreeBuilderParameter.getInternalNodeTimeEstimator().inferLocalDate4node((Node4AppendTree) destination);
	}

	private void timeAdjust(Node4BasicNCov19 destination, Node4BasicNCov19 source) {

		if (source.getChildCount() == 0) {
			destination.setLocalDate(source.getLocalDate().minusDays(1));
			QuickUtil.adjustParentDate(destination);
		} else {
			source.setLocalDate(destination.getLocalDate().plusDays(1));
			LocalDate childOfSourceDate = getEarliestChildDate(source);
			if (!source.getLocalDate().isBefore(childOfSourceDate)) {
				source.setLocalDate(childOfSourceDate.minusDays(1));
				destination.setLocalDate(source.getLocalDate().minusDays(1));
				QuickUtil.adjustParentDate(destination);
			}
		}

	}

	/**
	 * 得到最早的的child的的时间
	 * 
	 * @param need2Engraft
	 * @return
	 */
	private LocalDate getEarliestChildDate(Node4BasicNCov19 need2Engraft) {
		Node4BasicNCov19 ret = need2Engraft;
		LocalDate earlisetLeafDate = LocalDate.of(2030, 8, 15);
		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(ret);

		for (Node4BasicNCov19 node4BasicNCov19 : children) {
			LocalDate childDate = node4BasicNCov19.getLocalDate();
			if (childDate.isBefore(earlisetLeafDate)) {
				earlisetLeafDate = childDate;
			}
		}

		return earlisetLeafDate;
	}

	private Node4BasicNCov19 adjustTargetNodeAccording2date(Node4BasicNCov19 target, LocalDate localDate) {
		Node4BasicNCov19 ret = target;

		while (ret.getChildCount() > 0) {
			List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(ret);

			boolean shouldContine = false;
			for (Node4BasicNCov19 node4BasicNCov19 : children) {
				if (node4BasicNCov19.getMutations().isEmpty()) {
					if (node4BasicNCov19.getLocalDate().isBefore(localDate)) {
						shouldContine = true;
						ret = node4BasicNCov19;
						break;
					}
				}
			}

			if (!shouldContine) {
				break;
			}
		}

		return ret;
	}

	/**
	 * 
	 * 遍历树，查找状态一样的节点组
	 * 
	 * @title iterate2GetSameStateNodes
	 * @createdDate
	 * @lastModifiedDate 2023-08-21 14:22
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param listOfStateAfterMutations2NodeList
	 * @throws ParseException
	 * @return void
	 */
	private void iterate2GetSameStateNodes(Node4BasicNCov19 node,
			Map<List<StateAfterMutation>, List<Node4BasicNCov19>> listOfStateAfterMutations2NodeList)
			throws ParseException {
		boolean isSameState = false;
		List<StateAfterMutation> states = getNodeID2ListOfStateAfterMutations().get(node);

		// 给listOfStateAfterMutations2NodeList这个map赋值，这个过程中要排除无突变路径。无突变路径只有最祖先的节点放入map。
		if (node.getLocalDate() != null && node.getMutations().size() != 0) {
			//现在直接加到了 getNodeID2ListOfStateAfterMutations()方法里
//			Collections.sort(states);
			if (listOfStateAfterMutations2NodeList.get(states) != null) {// map中已有这个状态的节点
				List<Node4BasicNCov19> nodeList = listOfStateAfterMutations2NodeList.get(states);
				nodeList.add(node);
				isSameState = true;
			} else {
				List<Node4BasicNCov19> nodeList = new ArrayList<Node4BasicNCov19>();
				nodeList.add(node);

				listOfStateAfterMutations2NodeList.put(states, nodeList);
			}
		}

		if (node.getChildCount() != 0 && !isSameState) {// 如果父节点已经是sameState，则子节点不再遍历
			List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(node);
			for (Node4BasicNCov19 c : children) {
				iterate2GetSameStateNodes(c, listOfStateAfterMutations2NodeList);
			}
		}
	}

	public void polish(Node4BasicNCov19 root) throws ParseException {
		imutableWholeRoot = root;

		log.info("================================\nStart to run class RoutinePolish_EngraftSameStateNodes...");
		int round = 1;
		do {
			shouldRunAgain = false;
			log.log(Level.INFO, "This is round {0}", round);
			nodeID2ListOfStateAfterMutations.clear();
			runAnalysis();
			round++;

		} while (shouldRunAgain);
		log.log(Level.INFO, "Total cases are: {0} \n================================", totalCase.getValue());
	}

	public static void main(String[] args) {

		String mainDataFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\sampleDebug\\mainDataFile.sampled.v2.0.txt";
		String accFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\sampleDebug\\accessionNumbers.sampled.v2.0.txt";
		String outPutFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\sampleDebug\\";

//		String mainDataFilePath = args[0];
//		String accFilePath = args[1];
//		String outPutFilePath = args[2];

		try {
			PrintStream ps = new PrintStream(new FileOutputStream(outPutFilePath + "out.txt"));
			System.setOut(ps);
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}

		File mainDataFile = new File(mainDataFilePath);
		File accFile = new File(accFilePath);
		NCov19Data data;
		RoutinePolish_EngraftSameStateNodes test = new RoutinePolish_EngraftSameStateNodes();
		try {
			data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();
			Node4AppendTree imutableWholeRoot = CGBNodeUtil.convertBasicNode2appendNode(root);

			// 初始化已有树的属性
			imutableWholeRoot.setCumulatedMutations(new LinkedList<>());
			TreeAppenderDefaultImp treeAppenderDefaultImp = new TreeAppenderDefaultImp();
//			treeAppenderDefaultImp.initializeProperties(imutableWholeRoot , false);
			test.imutableWholeRoot = imutableWholeRoot;
			test.runAnalysis();
			data.setRootNode(imutableWholeRoot);

			File afterPolishMainFile = new File(outPutFilePath + "mainDataFile_afterPolish.txt");
			File afterPolishAccFile = new File(outPutFilePath + "accessionNumbers_afterPolish.txt");
			IOEncapsulator.exportRootNode2standardV2(data, afterPolishMainFile, afterPolishAccFile);

		} catch (Exception e) {
			e.printStackTrace();
		}
	}

}
