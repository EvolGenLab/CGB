package egps.module.ncov.analysis.polish;

import java.io.File;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableObject;

import egps.common.model.datatransfer.Tuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.analysis.dataoptimize.datavalidate.TreeValidator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeAppenderHelper;
import egps.module.ncov.analysis.treebuilder.TreeBuilderParameter;
import egps.module.ncov.calculator.likelihood.InternalNodeTimeEstimator;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.valuable.CGBNodeUtil;

/**
 * <pre>
 *在运行完嫁接、mergeScatter等其他polish必须要运行的polish。
 *因为其他几个polish有可能产生平行无突变路径。
 *且这些polish对于调整后是否需要调整拓扑结构生成无突变节点也未在当下处理，需要靠MergeParallelNoMutPathAndRearrangeTopology处理。
 *
 *这样决策的原因：
 *1. 在其他polish内部直接操作树会影响遍历，尤其mergeScatter方法内部无法赋值stateAfterMutation,需要在结束后整体赋值。
*2. 有时候合并产生了并列无突变路径就要对子树全部重推。这样最后全树重推，反而可以减少计算。
 *
 *这个polish会先进行无突变路径的合并，然后会重推无突变节点 的拓扑结构。
 * 
 * 之前因为嫁接polish的不完善，合并子节点后遗留了一些节点下带有两个无突变的内节点，这个polish主要是对这些情况的一个补丁。
 * 以后如果发现树上出现并列的无突变路径时，可以调用这个polish进行处理。
 * </pre>
 * 
 * @title ManuallyPolish_MergeParallelNoMutPath
 * @createdDate 2023-11-16 14:57
 * @lastModifiedDate 2023-11-16 14:57
 * @author yjn
 * @since 1.7
 * 
 */
public class RoutinePolish_MergeParallelNoMutPathAndRearrangeTopology implements ITreePolishment {
	protected Node4BasicNCov19 imutableWholeRoot;

	private static Logger log = Logger
			.getLogger(RoutinePolish_MergeParallelNoMutPathAndRearrangeTopology.class.getName());

	/**
	 * <pre>
	 * 先把当前树上如果有节点有一个以上的无突变的内节点时进行合并， 为后续重新计算拓扑做一些准备，否则后面无法完全处理掉两条无突变路径。
	 * 如果经历过平行无突变路径的合并就返回true,否则返回false.
	 * </pre>
	 * 
	 * @title mergeParalleNoMutPath
	 * @createdDate 2023-11-16 19:15
	 * @lastModifiedDate 2023-11-16 19:15
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return boolean
	 */
	private boolean mergeParalleNoMutPath() {
		Tuple<Boolean> hasMerged = new Tuple<Boolean>(false);
		EvolNodeUtil.recursiveIterateTreeIF(imutableWholeRoot, nodeOfInterest -> {
			List<Node4BasicNCov19> noMutInternalChildren = TreeAppenderHelper.checkNoMutInternalChild(nodeOfInterest);

			if (noMutInternalChildren.size() > 1) {
				hasMerged.setElement(true);
				Node4BasicNCov19 earliestNoMutInternalChild = noMutInternalChildren.get(0);

				for (Node4BasicNCov19 n : noMutInternalChildren) {
					if (n.equals(earliestNoMutInternalChild)) {
						// 因此earliestNoMutInternalChild初始化为了第一个child，遇到自身不用处理
						continue;
					}

					if (n.getLocalDate().isEqual(earliestNoMutInternalChild.getLocalDate())) {
						// 两个无突变的节点的时间一样，就进行子节点合并,把n的子节点移到earliestNoMutInternalChild后面
						Node4BasicNCov19[] childrenArray = EvolNodeUtil.getChildrenArray(n);
						nodeOfInterest.removeChild(n);
						n.removeAllChild();
						for (Node4BasicNCov19 c : childrenArray) {
							earliestNoMutInternalChild.addChild(c);
						}

					} else if (n.getLocalDate().isAfter(earliestNoMutInternalChild.getLocalDate())) {
						// n的时间比earliestNoMutInternalChild晚，直接把n接到earliestNoMutInternalChild后面
						nodeOfInterest.removeChild(n);
						earliestNoMutInternalChild.addChild(n);
					} else {
						// n的时间比earliestNoMutInternalChild早，把现在的earliestNoMutInternalChild接到n后面，然后n设置成新的earliest
						nodeOfInterest.removeChild(earliestNoMutInternalChild);
						n.addChild(earliestNoMutInternalChild);
						earliestNoMutInternalChild = n;
					}
				}

				// 如果本身的子节点都是无突变的内节点，接完后就是一叉树了，需要处理一下
				int childCount = nodeOfInterest.getChildCount();
				if (childCount == 1) {
					// 注意：这里只能撤掉earliestNoMutInternalChild，不能撤掉nodeOfInterest，会影响遍历过程。
					Node4BasicNCov19[] childrenArray = EvolNodeUtil.getChildrenArray(earliestNoMutInternalChild);
					nodeOfInterest.removeChild(earliestNoMutInternalChild);
					earliestNoMutInternalChild.removeAllChild();
					for (Node4BasicNCov19 c : childrenArray) {
						nodeOfInterest.addChild(c);
					}

				}

			}
		});

		return hasMerged.getElement();
	}

	/**
	 * <pre>
	 *对node进行拓扑结构重推。
	 *如果reInferAllTopology为ture,就是一定会推断。如果为false,则只有节点的子节点中有无突变的内节点时才推断。
	 * </pre>
	 * 
	 * @title singleNodeTopologyRearrangement
	 * @createdDate 2023-11-24 15:33
	 * @lastModifiedDate 2023-11-24 15:33
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param reInferAllTopology
	 * @return void
	 */
	private void singleNodeTopologyRearrangement(Node4BasicNCov19 node, boolean reInferAllTopology) {

		boolean hasNoMutInternalChild = false;
		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(node);
		for (Node4BasicNCov19 c : children) {
			// 如果子节点是带有无突变的内枝，需要把内枝拆掉，同时后面进行拓扑结构重推断
			if (c.getChildCount() != 0 && c.getMutations().size() == 0) {
				hasNoMutInternalChild = true;
				Node4BasicNCov19[] childrenArray = EvolNodeUtil.getChildrenArray(c);
				node.removeChild(c);
				c.removeAllChild();
				for (Node4BasicNCov19 cc : childrenArray) {
					node.addChild(cc);
				}
			}
		}

		if (reInferAllTopology) {
			// 不管带不带有无突变的内枝子节点都重推拓扑结构
			TreeAppenderHelper.generateNoMutInternalNode(node);
		} else {
			// 只对带有无突变的内枝子节点重推拓扑结构
			if (hasNoMutInternalChild) {
				TreeAppenderHelper.generateNoMutInternalNode(node);
			}
		}

	}

	/**
	 * 
	 * 当需要单个节点重新推断拓扑结构时，可调用这个方法。 会先判定当前子树上是否存在平行无突变路径。 存在时，需要子树整个对于无突变节点推拓扑结构。
	 * 不存在时可以直接单个节点重推拓扑结构。 这个方面目前没在用。
	 * 
	 * @title mergeParalleNoMutPathAndRearrangeSingleNode
	 * @createdDate 2023-11-23 13:48
	 * @lastModifiedDate 2023-11-23 13:48
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param round
	 * @param root
	 * @return void
	 */
	public void method4NewGeneratedNoMutNodeInPolish(int round, Node4BasicNCov19 root) {
		imutableWholeRoot = root;
		// 合并平行无突变路径
		boolean hasMerged = mergeParalleNoMutPath();

		if (hasMerged) {
			// 在平行无突变路径合并后，得多运行几轮拓扑重排，无突变路径才能稳定。轮数可以调整
			do {
				EvolNodeUtil.recursiveIterateTreeLF(imutableWholeRoot, n -> {
					singleNodeTopologyRearrangement(n, false);
				});
				round--;
			} while (round > 0);

		} else {
			singleNodeTopologyRearrangement(root, true);
		}

	}

	/**
	 * <pre>
	 * 当进行整棵树check时调用的方法，主要用于这个类的polish
	 * 如果reInferAllTopology为ture,就是全部节点都会判断和重推。
	 * 如果为false,则只有节点的子节点中有无突变的内节点时才推断。
	 * </pre>
	 * 
	 * @title method4WholeTreeCheck
	 * @createdDate 2023-11-23 13:52
	 * @lastModifiedDate 2023-11-23 13:52
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param round
	 * @param root
	 * @param reInferAllTopology
	 * @return void
	 */
	public void method4WholeTreeCheck(int round, Node4BasicNCov19 root, boolean reInferAllTopology) {
		imutableWholeRoot = root;
		// 合并平行无突变路径
		mergeParalleNoMutPath();

		int count = 1;
		// 在平行无突变路径合并后，得多运行几轮拓扑重排，无突变路径才能稳定。轮数可以调整
		do {
			log.log(Level.INFO, "This is round {0}", count);
			// 需要遍历处理每个无突变的节点，进行拓扑重推
			EvolNodeUtil.recursiveIterateTreeLF(imutableWholeRoot, n -> {
				singleNodeTopologyRearrangement(n, reInferAllTopology);
			});
			round--;
			count++;
		} while (round > 0);
	}

	public void polish(Node4BasicNCov19 root) throws ParseException {

		log.info("================================\nStart to run class ManuallyPolish_MergeParallelNoMutPath...");

		Node4BasicNCov19 mrca = OutgroupOperator.getSARSCov2MRCA(root);
		boolean reInferAllTopology = true;
		int round = 10;
		method4WholeTreeCheck(round, mrca, reInferAllTopology);

	}

	public static void main(String[] args) {

//		 一次性创建PrintStream输出流
//		try {
//
//			PrintStream ps = new PrintStream(new FileOutputStream(
//					"E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\generateNoMutMidNode\\全树check的脚本\\results.txt"));
//
//			System.setOut(ps);
//		} catch (FileNotFoundException e) {
//			e.printStackTrace();
//		}
////
//		String mainDataFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\generateNoMutMidNode\\全树check的脚本\\mainDataFile.sampled.v2.0.txt";
//		String accFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\generateNoMutMidNode\\全树check的脚本\\accessionNumbers.sampled.v2.0.txt";
//		String outPutPathString = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\重要功能模块和额外分析脚本\\样本的排查和树的优化\\generateNoMutMidNode\\全树check的脚本\\";

		String mainDataFilePath = args[0];
		String accFilePath = args[1];
		String outPutPathString = args[2];

		File mainDataFile = new File(mainDataFilePath);
		File accFile = new File(accFilePath);

		long startTime = System.currentTimeMillis();
		try {

			NCov19Data<Node4BasicNCov19> data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
			Node4BasicNCov19 root = data.getRootNode();

			// 初始化TreeBuilderParameter
			Node4BasicNCov19 mrca = OutgroupOperator.getSARSCov2MRCA(root);
			double genomoWideMutationRatePerSitePerYear = Double
					.parseDouble(data.getMutationRateValues().get(0).second);
			double mutationRatePerGenomePerDay = genomoWideMutationRatePerSitePerYear * (29800 - 100 + 1) / 365;
			double reciprocalMutationRatePerGenomePerDay = 1 / mutationRatePerGenomePerDay;

			int[] theDaysNeeded4theNumberOfMuts = new int[TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH];

			for (int i = 0; i < theDaysNeeded4theNumberOfMuts.length; i++) {
				theDaysNeeded4theNumberOfMuts[i] = (int) (i * reciprocalMutationRatePerGenomePerDay);
			}

			TreeBuilderParameter.setMutationRatePerGenomePerDay(mutationRatePerGenomePerDay);
			TreeBuilderParameter.setTheDaysNeeded4theNumberOfMuts(theDaysNeeded4theNumberOfMuts);

			MutableObject<LocalDate> latestDate = new MutableObject<LocalDate>(LocalDate.MIN);
			EvolNodeUtil.recursiveIterateTreeIF(mrca, node -> {
				if (node.getChildCount() == 0 && node.getLocalDate() != null) {
					if (node.getLocalDate().isAfter(latestDate.getValue())) {
						latestDate.setValue(node.getLocalDate());
					}
				}
			});
			InternalNodeTimeEstimator internalNodeTimeEstimator = InternalNodeTimeEstimator.getEstimatorInstance(
					LocalDate.of(2019, 7, 1), mutationRatePerGenomePerDay, latestDate.getValue(), null);
			TreeBuilderParameter.setInternalNodeTimeEstimator(internalNodeTimeEstimator);

			// 进行polish
			RoutinePolish_MergeParallelNoMutPathAndRearrangeTopology test = new RoutinePolish_MergeParallelNoMutPathAndRearrangeTopology();
			Node4AppendTree imutableWholeRoot = CGBNodeUtil.convertBasicNode2appendNode(root);
			imutableWholeRoot.setCumulatedMutations(new LinkedList<>());
			CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(imutableWholeRoot, false, log);
			test.polish(OutgroupOperator.getSARSCov2MRCA(imutableWholeRoot));
			TreeValidator.validate(root);
			TreeValidator.validateParallelNoMutPath(root);
			File afterPolishMainFile = new File(outPutPathString + "mainDataFile_afterPolish.txt");
			File afterPolishAccFile = new File(outPutPathString + "accessionNumbers_afterPolish.txt");
			IOEncapsulator.exportRootNode2standardV2(data, afterPolishMainFile, afterPolishAccFile);
		} catch (Exception e) {

			e.printStackTrace();
		}

		long endTime = System.currentTimeMillis();
		System.out.println("运行时间：" + (endTime - startTime) + "ms");
	}

}
