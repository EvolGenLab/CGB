package egps.module.ncov.util.tree;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import egps.bosscode.GetSequence;
import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.msaoperator.alignment.sequence.SequenceI;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.likelihood.GenomicRegion;
import egps.module.ncov.calculator.likelihood.GenomicRegionHolder;
import egps.module.ncov.calculator.likelihood.MutationRateCalculator4GenomicRegion;
import egps.module.ncov.calculator.likelihood.MutationRateCalculator4NonCodingRegion;
import egps.module.ncov.calculator.mutationfreq.MarginDateResult;
import egps.module.ncov.calculator.recjudge.RecombinationJudge4Mut;
import egps.module.ncov.calculator.simplot.CalculatorSimilarity;
import egps.module.ncov.calculator.simplot.SimPlotData;
import egps.module.ncov.enums.NodeType;
import egps.module.ncov.gui.tree.layout.TreeDecideUtil;
import egps.module.ncov.model.genome.GenomeInformation;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;

/**
 * 这个类是实现树的一些性质计算或者改变操作！<br>
 *
 * @author yjn, ydl
 */

public class TreePropertyCalculator {

	private static double tempVariable;
	private static GraphicsNode originalNode;
	private static GraphicsNode tempCalculateNode;

	/**
	 * 计算从根到叶子的最长距离（不包括外群）<br>
	 * 不包括，root长度
	 */
	public static TwoTuple<Double, GraphicsNode> getMaxLengthOfRoot2LeafNoOutgroup(GraphicsNode node) {
		tempCalculateNode = null;
		originalNode = node;
		tempVariable = -1;
		recursive2getMaxValueNoOutgroup(node, 0);
		originalNode = null;
		Objects.requireNonNull(tempCalculateNode);
		GraphicsNode retNode = tempCalculateNode;
		tempCalculateNode = null;
		return new TwoTuple<>(tempVariable, retNode);
	}

	/**
	 * 计算从根到叶子的最长距离（不包括外群）调用此递归方法<br>
	 * 不包括，root长度
	 */
	private static void recursive2getMaxValueNoOutgroup(GraphicsNode node, double len) {

		if (node == null) {
			System.err.println("Error here!" + TreePropertyCalculator.class);
		}
		double newLength = len + node.getDisplayedBranchLength();

		NodeType decideNodeType = TreeDecideUtil.decideNodeType(node, originalNode);
		switch (decideNodeType) {
		case LEAF:
			// System.out.println("its leaf\t"+newLength);
			if (node.isOutgroup()) {

			} else {
				if (tempCalculateNode == null || newLength > tempVariable) {

					tempVariable = newLength;
					tempCalculateNode = node;
				}
				break;
			}
		default:
			if (decideNodeType == NodeType.ROOT) {
				newLength = 0;
			}
			int childCount = node.getChildCount();
			for (int j = 0; j < childCount; j++) {
				recursive2getMaxValueNoOutgroup((GraphicsNode) node.getChildAt(j), newLength);
			}
			break;
		}
	}

	/**
	 * 计算从根到叶子的最长距离（包括外群）<br>
	 * 不包括，root长度
	 */
	public static TwoTuple<Double, GraphicsNode> getMaxLengthOfRoot2Leaf(GraphicsNode node) {
		originalNode = node;
		tempVariable = 0;
		recursive2getMaxValue(node, 0);
		originalNode = null;
		GraphicsNode retNode = tempCalculateNode;
		tempCalculateNode = null;
		return new TwoTuple<>(tempVariable, retNode);
	}

	/**
	 * 计算从根到叶子的最长距离（包括外群）调用此递归方法<br>
	 * 不包括，root长度
	 */
	private static void recursive2getMaxValue(GraphicsNode node, double len) {
		double newLength = len + node.getDisplayedBranchLength();
		// System.out.println(newLength);

		NodeType decideNodeType = TreeDecideUtil.decideNodeType(node, originalNode);
		switch (decideNodeType) {
		case LEAF:
			// System.out.println("its leaf\t"+newLength);
			if (newLength > tempVariable) {
				tempVariable = newLength;
				tempCalculateNode = node;
			}
			break;
		default:
			if (decideNodeType == NodeType.ROOT) {
				newLength = 0;
			}
			int childCount = node.getChildCount();
			for (int j = 0; j < childCount; j++) {
				recursive2getMaxValue((GraphicsNode) node.getChildAt(j), newLength);
			}
			break;
		}
	}

	/**
	 * 注意 collapse的node变成了叶子
	 * 
	 * @param rootNode
	 * @return
	 */
	public static List<GraphicsNode> getLeaves(GraphicsNode rootNode) {
		originalNode = rootNode;
		List<GraphicsNode> leaves = new ArrayList<GraphicsNode>(8192);
		recursive2getLeafNumber(rootNode, leaves);
		originalNode = null;

		return leaves;
	}

	/**
	 * 注意 collapse的node变成了叶子
	 * 
	 * @param rootNode
	 * @return
	 */
	public static List<GraphicsNode> getLeavesWithoutOutgroup(GraphicsNode rootNode) {
		originalNode = rootNode;
		List<GraphicsNode> leaves = new ArrayList<GraphicsNode>(8192);
		recursive2getLeafNumber(rootNode, leaves);
		originalNode = null;

		for (GraphicsNode graphicsNode : leaves) {
			if (graphicsNode.isOutgroup()) {
				leaves.remove(graphicsNode);
				break;
			}
		}

		return leaves;
	}

	/**
	 * 注意 collapse的node变成了叶子
	 * 
	 * @param rootNode
	 * @return
	 */
	public static int getLeafNumber(GraphicsNode rootNode) {
		return getLeaves(rootNode).size();
	}

	private static void recursive2getLeafNumber(GraphicsNode node, List<GraphicsNode> leaves) {

		NodeType decideNodeType = TreeDecideUtil.decideNodeType(node, originalNode);
		switch (decideNodeType) {
		case LEAF:
			leaves.add(node);
			break;
		default:
			int childCount = node.getChildCount();
			for (int j = 0; j < childCount; j++) {
				recursive2getLeafNumber((GraphicsNode) node.getChildAt(j), leaves);
			}
			break;
		}
	}

	public static GraphicsNode clone(GraphicsNode root) {
		GraphicsNode newroot = new GraphicsNode();

		newroot.setID(root.getID());
		newroot.setAge(root.getAge());

		newroot.setConfidenceIntervalDownwardOffset(root.getConfidenceIntervalDownwardOffset());
		newroot.setConfidenceIntervalUpwardOffset(root.getConfidenceIntervalUpwardOffset());
		newroot.setCountryCode(root.getCountryCode());
		newroot.setCountryName(root.getCountryName());
		newroot.setLocalDate(root.getLocalDate());
		newroot.setDepth(root.getDepth());
		newroot.setDisplayedBranchLength(root.getDisplayedBranchLength());
		newroot.setDrawUnit(root.getDrawUnit());
		newroot.setMutations(root.getMutations());
		newroot.setName(root.getName());

		newroot.setProvince(root.getProvince());
		newroot.setRealBranchLength(root.getRealBranchLength());
		newroot.setIsOutgroup(root.isOutgroup());
		newroot.setAccessionNumber(root.getAccessionNumber());
		newroot.setSexual(root.getSexual());

		newroot.setSize(root.getSize());
		newroot.setCgbIDFirst(root.getCgbIDFirst());
		newroot.setCgbIDLast(root.getCgbIDLast());

		if (root.getChildCount() != 0) {
			int childcount = root.getChildCount();
			for (int i = 0; i < childcount; i++) {
				newroot.setChildAt(i, clone((GraphicsNode) root.getChildAt(i)));
			}
		}
		return newroot;
	}

	

	

	public static void addBranchLengthForSubrootNode(GraphicsNode zeroPatientNode) {
		double maxLengthOfRoot2Leaf = getMaxLengthOfRoot2LeafNoOutgroup(zeroPatientNode).first;
		double extLen = TreeLayoutProperties.MAIN_VIRUS_ROOT_PERCENTIGE * maxLengthOfRoot2Leaf;
		zeroPatientNode.setRealBranchLength(extLen);

		// GraphicsNode outgroup=zeroPatientNode.getSibling();
		// System.out.println(zeroPatientNode.getID());
		// outgroup.setRealBranchLength(maxLengthOfRoot2Leaf+extLen);
	}

	public static void addBranchLengthForOutgroupNode(GraphicsNode outgroupNode) {
		GraphicsNode parent = (GraphicsNode) outgroupNode.getParent();
		GraphicsNode mrca = null;
		int childCount = parent.getChildCount();
		for (int i = 0; i < childCount; i++) {
			if (parent.getChildAt(i) != outgroupNode) {
				mrca = (GraphicsNode) parent.getChildAt(i);
			}
		}

		double maxLengthOfRoot2Leaf = getMaxLengthOfRoot2LeafNoOutgroup(mrca).first;
		double extLen = TreeLayoutProperties.MAIN_VIRUS_ROOT_PERCENTIGE * maxLengthOfRoot2Leaf;
		mrca.setRealBranchLength(extLen);
//		System.out.println(extLen);
		outgroupNode.setRealBranchLength(maxLengthOfRoot2Leaf + extLen);
//		System.out.println(maxLengthOfRoot2Leaf + extLen);
	}

	/**
	 * 返回 null如果两个node都不是同一个root来的！
	 *
	 * @param node1
	 * @param node2
	 * @return
	 */
	public static GraphicsNode getMostRecentCommonAnsester(GraphicsNode node1, GraphicsNode node2) {
		GraphicsNode tempNode = node1;

		HashSet<GraphicsNode> hashSet = new HashSet<>();
		hashSet.add(tempNode);

		while (tempNode.getParentCount() != 0) {
			tempNode = (GraphicsNode) tempNode.getParent();
			hashSet.add(tempNode);
		}

		tempNode = node2;

		while (tempNode != null) {
			if (hashSet.contains(tempNode)) {
				return tempNode;
			}
			if (tempNode.getParentCount() == 0) {
				tempNode = null;
			} else {
				tempNode = (GraphicsNode) tempNode.getParent();
			}
		}

		return null;
	}

	public static void main(String[] args) throws CloneNotSupportedException {

		GraphicsNode r = new GraphicsNode("root");
		GraphicsNode I1 = new GraphicsNode("I1");
		I1.setRealBranchLength(0.1);
		GraphicsNode I2 = new GraphicsNode("I2");
		I2.setRealBranchLength(0.1);
		r.addChild(I1);
		r.addChild(I2);
		GraphicsNode L1 = new GraphicsNode("L1");
		L1.setRealBranchLength(0.2);
		GraphicsNode L2 = new GraphicsNode("L2");
		L2.setRealBranchLength(0.2);
		I1.addChild(L1);
		I1.addChild(L2);
		GraphicsNode I3 = new GraphicsNode("I3");
		I3.setRealBranchLength(0.1);

		GraphicsNode L3 = new GraphicsNode("L3");
		L3.setRealBranchLength(0.2);
		GraphicsNode L4 = new GraphicsNode("L4");
		L4.setRealBranchLength(0.2);
		GraphicsNode L5 = new GraphicsNode("L5");
		L5.setRealBranchLength(0.2);

		I2.addChild(I3);
		I2.addChild(L5);
		I3.addChild(L3);
		I3.addChild(L4);

		GraphicsNode c2 = TreePropertyCalculator.clone(r);
		System.out.println(r);

		System.out.println(c2);

	}

	public static double obtainOneUnitBranchLenth(double defaultOneUnitBranchLen) {
		double ret = 0;

		if (defaultOneUnitBranchLen < 10) {
			ret = findCloserBestReplaceValue(defaultOneUnitBranchLen);
		} else {
			// [10, )
			int floorInt = (int) Math.floor(defaultOneUnitBranchLen);
			String intString = floorInt + "";
			ret = 10 * (Integer.parseInt(intString) + 1);
		}
		return ret;
	}

	private static double findCloserBestReplaceValue(double defaultOneUnitBranchLen) {
		// [1,10) 1,5,10 and below 1
		double[] bestReplaceValues = { 1e-8, 1e-7, 1e-6, 1e-5, 1e-4, 1e-3, 1e-2, 0.05, 0.1, 1, 5, 10 };

		double bestReplaceValue = 0;
		double tempMinValue = Double.MAX_VALUE;

		int length = bestReplaceValues.length;
		for (int i = 0; i < length; i++) {
			double d = bestReplaceValues[i];
			double tt = Math.abs(d - defaultOneUnitBranchLen);
			if (tt < tempMinValue) {
				bestReplaceValue = d;
				tempMinValue = tt;
			}
		}

		return bestReplaceValue;
	}

	/**
	 * 如何想生成json恢复代码！
	 * 
	 * @param getSequence
	 * @param windowStep
	 * @param windowSize
	 * @return
	 */
	public static SimPlotData getSimplotData(GetSequence getSequence, int windowStep, int windowSize) {

		List<SequenceI> returenedDNASequence = getSequence.returnDNASequence(0, GenomeInformation.GENOME_SIZE);
		getSequence.ridGap(returenedDNASequence);
		SequenceI refSequence = returenedDNASequence.get(0);
		List<SequenceI> altSequence = returenedDNASequence.subList(1, returenedDNASequence.size());

		CalculatorSimilarity calculatorSimilarity = new CalculatorSimilarity();
		calculatorSimilarity.setWindowProperty(windowStep, windowSize);
		int[] comparedSeqIndexes = new int[] { 1, 2, 3, 4, 5 };
		calculatorSimilarity.setSequencesForAnalysis(0, comparedSeqIndexes);

		List<String> seqNames = new ArrayList<String>();
		List<String> seqeuences = new ArrayList<String>();
		seqNames.add(refSequence.getSeqName());
		seqeuences.add(refSequence.getSeqAsString());
		for (SequenceI seq : altSequence) {
			seqNames.add(seq.getSeqName());
			seqeuences.add(seq.getSeqAsString());
		}
		calculatorSimilarity.setSequences(seqNames, seqeuences);
		SimPlotData simPlotData = calculatorSimilarity.calculateSimilarity();

		// 下面的代码用以产生json数据，不要删除。
//		SimPlotJsonData simPlotJsonData = new SimPlotJsonData();
//		simPlotJsonData.setxAxisIntegers(simPlotData.getxAxisIntegers());
//		List<egps.module.ncov.calculator.simplot.ComparedSequenceResultJson> comparedSequenceResultJsons = new ArrayList<>();
//		List<ComparedSequenceResult> comparedSequenceResults = simPlotData.getComparedSequenceResults();
//		for (ComparedSequenceResult comparedSequenceResult : comparedSequenceResults) {
//			egps.module.ncov.calculator.simplot.ComparedSequenceResultJson tt = new egps.module.ncov.calculator.simplot.ComparedSequenceResultJson();
//			tt.setName(comparedSequenceResult.getName());
//			tt.setyAxis(comparedSequenceResult.getyAxis());
//			comparedSequenceResultJsons.add(tt);
//		}
//		simPlotJsonData.setComparedSequenceResults(comparedSequenceResultJsons);
//		
//		JSONObject jsonObject = JSONObject.fromObject(simPlotJsonData);
//		String string = jsonObject.toString();
//		try {
//			FileUtils.writeStringToFile(new File("G:/json/example1.json"), string);
//		} catch (IOException e) {
//			e.printStackTrace();
//		}

		return simPlotData;
	}

	/**
	 * 
	 * 传入一棵树的根，获取该树的叶子节点的日期范围，返回一个MarginDateResult类对象
	 * 
	 * @title getLeavesMarginDate
	 * @createdDate
	 * @lastModifiedDate 2020-10-10 19:07
	 * @author
	 * 
	 * @param rootNode
	 * @return
	 * @return MarginDateResult
	 */
	public static MarginDateResult getLeavesMarginDate(GraphicsNode rootNode) {

		// 存放叶子的ID对应叶子的日期的Map
		Map<Integer, LocalDate> leafID2DateMap = new HashMap<>();

		// 获取除去外群的所有的叶子
		List<GraphicsNode> leavesWithoutOutgroup = getLeavesWithoutOutgroup(rootNode);
		LocalDate earliestDate = null;
		LocalDate laterest = null;

		for (GraphicsNode nn : leavesWithoutOutgroup) {
			LocalDate nodeDate = nn.getLocalDate();

			if (nodeDate == null) {
				System.err.println(SarsCov2ViewerController.class + "   " + nn.getName() + "  " + nn.getID() + "  "
						+ nn.getLocalDate());

				continue;
			}

			if (earliestDate == null) {
				earliestDate = nodeDate;
				laterest = nodeDate;
			} else {
				if (nodeDate.isBefore(earliestDate)) {
					earliestDate = nodeDate;
				}
				if (nodeDate.isAfter(laterest)) {
					laterest = nodeDate;
				}
			}
			leafID2DateMap.put(nn.getID(), nodeDate);
		}

		return new MarginDateResult(earliestDate, laterest, leafID2DateMap, leavesWithoutOutgroup);
	}

	/**
	 * Map 可以重用，因为只要一个包含所有节点的时间的Map即可。 这个Map可以在 图形界面启动后从
	 * TreeLayoutProperties这个类里面获得。 如果是在命令行运行，那么这个Map需要从头生成，可以调用另一个方法。
	 * 
	 * @param rootNode
	 * @param overAllleafID2DateMap
	 * @return
	 */
	public static MarginDateResult getLeavesMarginDate(GraphicsNode rootNode,
			Map<Integer, LocalDate> overAllleafID2DateMap) {

		// 存放叶子的ID对应叶子的日期的Map
		Map<Integer, LocalDate> leafID2DateMap = overAllleafID2DateMap;

		// 获取除去外群的所有的叶子
		List<GraphicsNode> leavesWithoutOutgroup = getLeavesWithoutOutgroup(rootNode);
		LocalDate earliestDate = null;
		LocalDate laterest = null;

		for (GraphicsNode nn : leavesWithoutOutgroup) {
			LocalDate nodeDate = nn.getLocalDate();

			if (nodeDate == null) {
				System.err.println(SarsCov2ViewerController.class + "   " + nn.getName() + "  " + nn.getID() + "  "
						+ nn.getLocalDate());

				continue;
			}

			if (earliestDate == null) {
				earliestDate = nodeDate;
				laterest = nodeDate;
			} else {
				if (nodeDate.isBefore(earliestDate)) {
					earliestDate = nodeDate;
				}
				if (nodeDate.isAfter(laterest)) {
					laterest = nodeDate;
				}
			}
		}

		return new MarginDateResult(earliestDate, laterest, leafID2DateMap, leavesWithoutOutgroup);
	}


	public static Node4BasicNCov19 addRecTag4basicNode(Node4BasicNCov19 currentRoot) {

		long startTime = System.currentTimeMillis(); // 获取开始时间

		RecombinationJudge4Mut recSet = new RecombinationJudge4Mut();
		recSet.initialSize(currentRoot);
		recSet.preMarkRecFlag(currentRoot);
		recSet.releaseUncessaryRecFlags(2, currentRoot);

		long endTime = System.currentTimeMillis(); // 获取结束时间

		System.out.println("A separate call in Class TreePropertyCalculator: Add recTag finish, it takes: "
				+ (endTime - startTime) + "ms");
		return currentRoot;

	}

	public static GraphicsNode addRecTag(GraphicsNode currentRoot) {
		return (GraphicsNode) addRecTag4basicNode(currentRoot);
	}

	public static void calculateMutRate4Genes(Node4BasicNCov19 root_hcov19, GenomicRegionHolder genomicRegionHolder) {

		List<Node4BasicNCov19> leaves = EvolNodeUtil.getLeaves(root_hcov19);

		List<GenomicRegion> genomicRegionList = genomicRegionHolder.getGenomicRegionList();

		LocalDate earlyDate = LocalDate.of(2019, 11, 1);

		List<MutationRateCalculator4GenomicRegion> condingRegionCalculator = genomicRegionHolder
				.getCondingRegionCalculator();
		MutationRateCalculator4NonCodingRegion noncodingRegionCalculator = genomicRegionHolder
				.getNoncodingRegionCalculator();

		for (Node4BasicNCov19 leaf : leaves) {
			LocalDate date = leaf.getLocalDate();
			if (date == null) {
				continue;
			}
			List<IMutation4Rec> allMutationsFromRoot = NodeMutationOperator.getAllMutationsFromRootWithoutAmbiguousBase(leaf);

			int diffDays = (int) ChronoUnit.DAYS.between(earlyDate, date);
			noncodingRegionCalculator.addOneLeaf(allMutationsFromRoot, diffDays);

			for (MutationRateCalculator4GenomicRegion mutationRateCalculator4GenomicRegion : condingRegionCalculator) {
				mutationRateCalculator4GenomicRegion.addOneLeaf(allMutationsFromRoot, diffDays);
			}

		}

		noncodingRegionCalculator.getSlope();

		for (MutationRateCalculator4GenomicRegion mutationRateCalculator4GenomicRegion : condingRegionCalculator) {
			mutationRateCalculator4GenomicRegion.getSlope();
		}

	}

}
