package genBrowser2.sample;

import java.awt.Dimension;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableDouble;
import org.apache.commons.lang3.mutable.MutableInt;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.InternalNodeCodeDecoder;
import egps.module.ncov.model.tree.GraphicsNode;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.model.minimalism.OperationUtil;
import genBrowser2.server.ByteInformationDecoder;
import genBrowser2.server.CGB2ParsedResult;
import genBrowser2.server.getsampletree.SampleResults;

/**
 * 直接网格化抽样，不依赖于层次抽样。最后在可视化的时候根据size进行可视化
 * 
 * @author yudalang
 *
 */
public class DirectGridBasedTreeGenerater {

	/**
	 * 不需要进行抽样的阈值
	 */
	public int NO_NEEDTO_SAMPLE_CRITERION = 20000;

	protected boolean[][] fulledSizeVisualArray;

	/**
	 * Keep in mind that: rows equal to height cols equal to width
	 */
	protected double width = 0;
	protected double height = 0;

	protected boolean isBranchTypeIsTime = true;

	protected final InternalNodeCodeDecoder<GraphicsNode> internalNodeCoderDecoder = new InternalNodeCodeDecoder<>();

	protected final ByteInformationDecoder byteInformationParser;
	private static Logger log = Logger.getLogger(DirectGridBasedTreeGenerater.class.getName());

	// 这个变量是给子类使用的，虽然现在的抽样器 不会搜索 节点
	protected List<CGBID> searchedCGBIDs = new ArrayList<>();
	protected Integer MINIMALVALUE=-1;
	//yjn:最小取值需要统一,之前一会-1，一会Integer.MIN_VALUE导致了一些问题
	protected MutableInt ageMin = new MutableInt(Integer.MAX_VALUE), ageMax = new MutableInt(MINIMALVALUE);
	protected MutableInt dateMin = new MutableInt(Integer.MAX_VALUE), dateMax = new MutableInt(MINIMALVALUE);

	public DirectGridBasedTreeGenerater(ByteInformationDecoder byteInformationParser) {
		this.byteInformationParser = byteInformationParser;
		internalNodeCoderDecoder.setAssignEmptyMutationsWithConstantValue(true);
	}

	public void clear() {
		ageMin.setValue(Integer.MAX_VALUE);
		ageMax.setValue(MINIMALVALUE);
		dateMin.setValue(Integer.MAX_VALUE);
		dateMax.setValue(MINIMALVALUE);
		searchedCGBIDs.clear();
	}

	public void setBranchTypeIsTime(boolean isBranchTypeIsTime) {
		this.isBranchTypeIsTime = isBranchTypeIsTime;
	}

	/**
	 * 
	 * 对于不需要过滤的树生成器，直接返回null，这时候直接使用原始根节点即可。
	 * 
	 * @title filterDataWithoutSampling
	 * @createdDate 2023-04-03 13:01
	 * @lastModifiedDate 2023-04-03 13:01
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param novelRoot
	 * @return
	 * @throws Exception
	 * @return MinimalismNode
	 */
	public MinimalismNode filterDataWithoutSampling(MinimalismNode novelRoot) throws Exception {
		return null;
	}

	public SampleResults sample(Dimension dim, int firstID, int secondID) throws Exception {

		CGB2ParsedResult result = byteInformationParser.getResult();

		MinimalismNode novelRoot = byteInformationParser.getInterestedNode(firstID, secondID);

		SampleNode sampleRoot = sampleTreeWorkProcess(result.root, novelRoot, dim);
		SampleResults ret = new SampleResults();
		ret.setRootNode(sampleRoot);

		if (!searchedCGBIDs.isEmpty()) {
			ret.setSearchedNodes(getSearchNodesStrings());
		}

		ret.setAgeMax(ageMax.intValue());

		ret.setAgeMin(ageMin.intValue());

		ret.setDateMax(dateMax.intValue());

		if (dateMin.intValue() == Integer.MAX_VALUE) {
			ret.setDateMin(MINIMALVALUE);
		} else {
			ret.setDateMin(dateMin.intValue());
		}
		return ret;

	}

	private List<String> getSearchNodesStrings() {
		List<String> ret = new ArrayList<>();
		for (CGBID cgbid : searchedCGBIDs) {
			ret.add(cgbid.getSimpleIDString());
		}
		return ret;
	}

	/**
	 * 
	 * 实现抽样的主方法
	 * 
	 * @title realSampleProcess
	 * @param root
	 * @param novelRoot
	 * @param dim
	 * @return
	 * @return SampleNode
	 * @throws Exception
	 */
	protected SampleNode sampleTreeWorkProcess(MinimalismNode root, MinimalismNode novelRoot, Dimension dim)
			throws Exception {
		log.config("Enter the method realSampleProcess.");
		// 小于抽样阈值则抽出全部节点，否则根据条件选择性抽出节点
		if (novelRoot.nodeSize <= NO_NEEDTO_SAMPLE_CRITERION) {
			return notSampleNodeButDirectCloneRootAndGetAgeAndDateRange(novelRoot);
		} else {
			return doSampleProcess(root, novelRoot, dim);
		}
	}

	protected SampleNode doSampleProcess(MinimalismNode root, MinimalismNode novelRoot, Dimension dim)
			throws Exception {
		height = dim.height;
		width = dim.width;
		// 这里加一是因为边界需要处理好，加了之后扩展一下，就可以使得到达 width和hight的节点能正确处理。
		fulledSizeVisualArray = new boolean[dim.height + 1][dim.width + 1];

		log.config("Finish preparation, start to iterateTree2markNodesWithVisualEffectNotDenoveCalculate.");
		SampleNode generateNodeWithOneForkNode = sampleNodeAfterPreparation(root, novelRoot);

		obtainAgeAndDateRange4sampleProcedure(novelRoot);

		return generateNodeWithOneForkNode;
	}

	protected void obtainAgeAndDateRange4sampleProcedure(MinimalismNode novelRoot) {
		OperationUtil.fastIterateTree(novelRoot, node -> {
			if (node.children == null) {
				double leafAge = byteInformationParser.getLeafAge(node);
				if (leafAge >= 0) {
					if (leafAge > ageMax.intValue()) {
						ageMax.setValue(leafAge);
					} else if (leafAge < ageMin.intValue()) {
						ageMin.setValue(leafAge);
					}
				}
				int dateIndexCurrentTo20191201 = byteInformationParser.getDateIndexCurrentTo20191201(node);
				if (dateIndexCurrentTo20191201 > dateMax.intValue()) {
					dateMax.setValue(dateIndexCurrentTo20191201);
				} else if (dateIndexCurrentTo20191201 < dateMin.intValue()) {
					dateMin.setValue(dateIndexCurrentTo20191201);
				}
			}
		});

		asignMinMaxValues();

	}

	protected void asignMinMaxValues() {
		if (ageMin.intValue() == Integer.MAX_VALUE && ageMax.intValue() != MINIMALVALUE) {
			ageMin.setValue(ageMax.intValue());
		}
		if (dateMin.intValue() == Integer.MAX_VALUE && dateMax.intValue() != MINIMALVALUE) {
			dateMin.setValue(dateMax.intValue());
		}
	}

	/**
	 * 在这个方法中，直接克隆目标节点不再进行抽样；在克隆节点的同时得到叶子结点的年龄和日期的最大值与最小值。
	 * 
	 * @param novelRoot
	 * @return
	 * @throws Exception
	 */
	protected SampleNode notSampleNodeButDirectCloneRootAndGetAgeAndDateRange(MinimalismNode novelRoot)
			throws Exception {
		OperationUtil.fastIterateTree(novelRoot, node -> {
			node.sampledFlag = true;

			if (node.children == null) {
				double leafAge = byteInformationParser.getLeafAge(node);
				if (leafAge >= 0) {
					if (leafAge > ageMax.intValue()) {
						ageMax.setValue(leafAge);
					} else if (leafAge < ageMin.intValue()) {
						ageMin.setValue(leafAge);
					}
				}

				int dateIndexCurrentTo20191201 = byteInformationParser.getDateIndexCurrentTo20191201(node);
				if (dateIndexCurrentTo20191201 > dateMax.intValue()) {
					dateMax.setValue(dateIndexCurrentTo20191201);
				} else if (dateIndexCurrentTo20191201 < dateMin.intValue()) {
					dateMin.setValue(dateIndexCurrentTo20191201);
				}
			}

		});

		asignMinMaxValues();
		return generateNodeWithOneForkNode(novelRoot);

	}

	protected SampleNode sampleNodeAfterPreparation(MinimalismNode root, MinimalismNode novelRoot) throws Exception {
		// 第一步是将目标节点对应的子树重新计算位置坐标，也就是绘图的(x,y坐标)。
		if (root == novelRoot) {
			// 这可以用这个快速遍历的方法
			byteInformationParser.getResult().fastIterateTree(node -> {
				node.validateXPercentage = getXPercentage(node);
				node.validateYPercentage = getYPercentage(node);

//				System.out.printf("Node: %s x is %f y is %f.\n", node.cgbid.toString(), node.validateXPercentage, node.validateYPercentage);
			});
		} else {
			reCalculateNodeLocations(novelRoot);
		}

		iterateTree2markNodesWithVisualEffectNotDenoveCalculate(novelRoot);
		log.info(
				"Acomplis iterateTree2markNodesWithVisualEffectNotDenoveCalculate. Start to generateNodeWithOneForkNode");
		// 根据标签生成抽样树
		SampleNode generateNodeWithOneForkNode = generateNodeWithOneForkNode(novelRoot);
		log.info("Acomplis to generateNodeWithOneForkNode, leave the realSampleProcess method.");
		return generateNodeWithOneForkNode;
	}

	protected void reCalculateNodeLocations(MinimalismNode novelRoot) {
		MinimalismNode topMostNode = novelRoot;
		while (topMostNode.children != null) {
			topMostNode = topMostNode.children[0];
		}
		MinimalismNode buttomMostNode = novelRoot;
		while (buttomMostNode.children != null) {
			buttomMostNode = buttomMostNode.children[buttomMostNode.children.length - 1];
		}

		double yMin = getYPercentage(topMostNode);
		double yMax = getYPercentage(buttomMostNode);
		final double reciprocalValue4Y = 1 / (yMax - yMin);

		double xMin = getXPercentage(novelRoot);
		MutableDouble xMax = new MutableDouble();

		OperationUtil.fastIterateTree(novelRoot, node -> {
			double yPercentage = getYPercentage(node);
			node.validateYPercentage = (yPercentage - yMin) * reciprocalValue4Y;
			if (node.children == null) {
				// xPercentage的最大值一定出现在外节点上,所以这里直接比外节点
				double xPercentage = getXPercentage(node);
				if (xPercentage > xMax.doubleValue()) {
					xMax.setValue(xPercentage);
				}
			}
		});

		final double reciprocalValue4X = 1.0 / (xMax.doubleValue() - xMin);
		OperationUtil.fastIterateTree(novelRoot, node -> {
			node.validateXPercentage = (getXPercentage(node) - xMin) * reciprocalValue4X;
		});

	}

	/**
	 * 根据sampleFlag的属性生成进化树
	 * 
	 * @param node
	 * @return
	 */
	protected SampleNode generateNodeWithOneForkNode(MinimalismNode node) {

		MinimalismNode[] children = node.children;
		SampleNode ret = generateNode();
		LocalDate date = byteInformationParser.getDateFromNodeInformation(node);
		ret.setLocalDate(date);
		if (children == null) {
			// current node is leaf
			ret = generateAndAssignLeafProperties(node, ret);
			ret.setMutations(acquireMutations4LeafNode(node));
		} else {

			ret.setConfidenceIntervalUpwardOffset(byteInformationParser.getInternalNodeFirstBound(node));
			ret.setConfidenceIntervalDownwardOffset(byteInformationParser.getInternalNodeLastBound(node));
			ret.setMutations(acquireMutations4InternalNode(node));

			CGBID publicCGBID = node.cgbid;
			ret.setCgbIDFirst(publicCGBID.getFirstID());
			ret.setCgbIDLast(publicCGBID.getSecondID());

			ret.setSize(getNodeSize(node));
			ret.setNumOfChildren(getNodeNumOfChildren(node));

			ret.setCollapse(node.isCollapsed);
			int childCount = children.length;

			for (int i = 0; i < childCount; i++) {
				MinimalismNode child = children[i];
				if (child.sampledFlag) {
					GraphicsNode convertNode = generateNodeWithOneForkNode(child);
					ret.addChild(convertNode);
				}
			}

		}

		return ret;
	}

	protected int getNodeNumOfChildren(MinimalismNode node) {
		return node.children.length;
	}

	protected int getNodeSize(MinimalismNode node) {
		return node.nodeSize;
	}

	protected double getXPercentage(MinimalismNode node) {
		if (isBranchTypeIsTime) {
			return node.getxPercentage4branchTime();
		} else {
			return node.getxPercentage4branchMutation();
		}
	}

	protected void setXPercentage(MinimalismNode node, double x) {
		if (isBranchTypeIsTime) {
			node.setxPercentage4branchTime(x);
		} else {
			node.setxPercentage4branchMutation(x);
		}
	}

	protected double getYPercentage(MinimalismNode node) {
		if (isBranchTypeIsTime) {
			return node.getyPercentage4branchTime();
		} else {
			return node.getyPercentage4branchMutation();
		}
	}

	protected void setYPercentage(MinimalismNode node, double x) {
		if (isBranchTypeIsTime) {
			node.setyPercentage4branchTime(x);
		} else {
			node.setyPercentage4branchMutation(x);
		}
	}

	private SampleNode generateAndAssignLeafProperties(MinimalismNode node, SampleNode sampleNode) {

		SampleNode ret = null;
		if (sampleNode == null) {
			ret = generateNode();
		} else {
			ret = sampleNode;
		}

		LocalDate date = byteInformationParser.getDateFromNodeInformation(node);
		ret.setLocalDate(date);

		int leafIndex = byteInformationParser.getLeafIndex(node);

		ret.setCgbIDFirst(leafIndex);
		ret.setName(byteInformationParser.getLeafIsolateName(leafIndex));
		ret.setAccessionNumber(byteInformationParser.getLeafAccessionNumberString(leafIndex));
		ret.setProvince(byteInformationParser.getLeafProvinceString(leafIndex));

		ret.setSexual(byteInformationParser.getLeafSexual(node));
		ret.setAge(byteInformationParser.getLeafAge(node));

		int leafCountryCode = byteInformationParser.getLeafCountryCode(node);
		ret.setCountryCode(leafCountryCode);
		String leafCountryString = byteInformationParser.getLeafCountryString(leafCountryCode);
		ret.setCountryName(leafCountryString);

		// size 属性也直接在这里设置
		ret.setSize(1);

		return ret;
	}

	private SampleNode generateNode() {
		return new SampleNode();
	}

	private boolean iterateTree2markNodesWithVisualEffectNotDenoveCalculate(MinimalismNode node) {
		MinimalismNode[] children = node.children;

		boolean ret = false;

		int x = (int) (node.validateXPercentage * width), y = (int) (node.validateYPercentage * height);

		// System.out.printf(getClass() + "\tThis is node %s, location is %s\n" ,
		// Arrays.toString(node.information), x + "\t" + y);

		if (children == null) {
			if (fulledSizeVisualArray[y][x]) {
				// not mark the node
			} else {
				node.sampledFlag = true;
				fulledSizeVisualArray[y][x] = true;
				ret = true;
			}
		} else {

			boolean isSelected = false;
			// 如果有叶子被选出，那么内节点需要被连通，打上isSeleted=true.
			for (MinimalismNode child : children) {
				boolean childRet = iterateTree2markNodesWithVisualEffectNotDenoveCalculate(child);

				if (childRet) {
					isSelected = true;
				}
			}

			// 下面第一次标记
			// yjn-20250516,为了在抽样树中不产生内节点类型的叶子，对于这种没有后代节点被抽出的内节点不抽出。
//			if (fulledSizeVisualArray[y][x]) {
//				// not mark the node
//			} else {
				// mark the node , also is the node to retained.
//				fulledSizeVisualArray[y][x] = true;
//				isSelected = true;
//			}

			if (isSelected) {
				ret = true;
				node.sampledFlag = true;
			}
		}

		return ret;

	}

	private List<IMutation4Rec> acquireMutations4LeafNode(MinimalismNode miniNode) {
//		byte[] information = miniNode.information;
//		byte offset = miniNode.indexOfEachField[INDEX_OF_MUTATION_INFORMATION_IN_INDEX_BYTE_ARRAY_FOR_LEAF];
//
//		if (offset != information.length) {
//			String mutString = new String(information, offset, information.length - offset, StandardCharsets.US_ASCII);
//			List<IMutation4Rec> assignMutation = internalNodeCoderDecoder.assignMutation(mutString);
//			return assignMutation;
//		}
//
//		return Collections.emptyList();

		return miniNode.getMutations();
	}

	private List<IMutation4Rec> acquireMutations4InternalNode(MinimalismNode miniNode) {
//		byte[] information = miniNode.information;
//		byte offset = miniNode.indexOfEachField[INDEX_OF_MUTATION_INFORMATION_IN_INDEX_BYTE_ARRAY_FOR_INTERNAL_NODE];
//
//		if (offset != information.length) {
//			String mutString = new String(information, offset, information.length - offset, StandardCharsets.US_ASCII);
//			List<IMutation4Rec> assignMutation = internalNodeCoderDecoder.assignMutation(mutString);
//			return assignMutation;
//		}

		return miniNode.getMutations();

	}

	public List<CGBID> getSearchedCGBIDs() {
		return searchedCGBIDs;
	}
}
