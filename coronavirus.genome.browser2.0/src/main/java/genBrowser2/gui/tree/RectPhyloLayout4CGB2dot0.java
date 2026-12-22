package genBrowser2.gui.tree;

import java.awt.Graphics2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.NodeType;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.layout.TreeDecideUtil;
import egps.module.ncov.gui.tree.layout.rectangular.RectPhyloLayout;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.CollapseProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.tree.OutgroupOperator;
import genBrowser2.sample.SampleNode;

/**
 * CGB2.0用于返回抽样数据的矩形布局绘制
 * 
 * @title RectPhyloLayout4CGB2dot0
 * @createdDate 2022-09-16 14:30
 * @lastModifiedDate 2022-09-16 14:30
 * @author yjn,yudalang
 * @since 1.7
 * 
 */
public class RectPhyloLayout4CGB2dot0 extends RectPhyloLayout {

	private Map<CGBID, CollapseProperty> collapseProportyMaps;

	// 给折叠节点使用
	private List<Pair<GraphicsNode, Integer>> listOfNode2Size4substrctMap = new ArrayList<>();

	public RectPhyloLayout4CGB2dot0(SarsCov2ViewerController controller, GraphicsNode rootNode,
			PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode, phylogeneticTreePanel);

		TreeLayoutProperties.WIDTH_COMPRESS_FACTOR = 1.0;
		TreeLayoutProperties.HEIGHT_COMPRESS_FACTOR = 1.0;
	}

	public void setDateInterval(LocalDate startDate, LocalDate endDate) {
		DateTimeFormatter simpleDateFormat = DateTimeFormatter.ofPattern("yyyy/MM/dd");

		earliestDateString = simpleDateFormat.format(startDate);
		laterestDateString = simpleDateFormat.format(endDate);

	}

//	/**
//	 * yjn：在前端对于抽样树的叶子，如果是内节点生成的就不绘制圆。
//	 *最后没有采用这个方案，为了考虑网页版，在后端处理了。
//	 */
//	protected void drawLeafCircle(Graphics2D g2d, GraphicsNode node, double x2, double y2) {
//		TreeDrawUnit drawUnit = node.getDrawUnit();
//		int circleRadius = drawUnit.getCircleRadius();
//
//		// 处理折叠
//		if (!node.getCollapse() && node.getAccessionNumber() != null) {
//			DrawUtil.drawRoundClassifiedColor(g2d, (int) x2, (int) y2, circleRadius);
//		}
//	}

	protected void drawEachLines(Graphics2D g2d, GraphicsNode node) {
		double x1 = node.getXParent();
		double x2 = node.getXSelf();
		double y1 = node.getYParent();
		double y2 = node.getYSelf();

		GraphicsNode parent = (GraphicsNode) node.getParent();
		double parentX = parent.getXSelf();
		double parentY = parent.getYSelf();

		if (node.getLocalDate() != null) {
			SampleNode ret = (SampleNode) node;
			// 如果是因为抽样返回了一叉树，绘制一个示意这里是有分叉的效果
			// 注意，如果是过滤后真实的一叉树则不用绘制示意分叉
			if (node.getChildCount() == 1 && ret.getNumOfChildren() != 1) {
				// 画个小竖线
				double childY = ((GraphicsNode) node.getChildAt(0)).getYSelf();
				g2d.drawLine((int) x2, (int) y2, (int) x2, (int) (y2 - (childY - y2)));

			}

		}

		commonDrawEachUnit(g2d, node, false);
		configCuratureCurve(g2d, parentX, parentY, x1, y1, x2, y2);

	}
//	

	@Override
	public void setRootNode(GraphicsNode rootNode) {
		this.rootNode = rootNode;

		// 这里日期的区间和最大叶子名字长度的值在其它地方初始化
		// 日期的区间初始化直接在 SampleResult对象初始化
		// 最大叶子名字长度的初始化化，可以移动到按钮那

//		MutableObject<String> maxLengthLeafName = new MutableObject<>("");
//		MutableObject<LocalDate> earliestDate = new MutableObject<>(LocalDate.MAX);
//		MutableObject<LocalDate> latest = new MutableObject<>(LocalDate.MIN);
//
//		Consumer<GraphicsNode> func = node -> {
//			LocalDate localDate = node.getLocalDate();
//			if (node.getChildCount() == 0 && !node.getCollapse() && localDate != null) {
//				if (localDate.isBefore(earliestDate.getValue())) {
//					earliestDate.setValue(localDate);
//				} else if (localDate.isAfter(latest.getValue())) {
//					latest.setValue(localDate);
//				}
//
//				String name = node.getName();
//				if (name.length() > maxLengthLeafName.getValue().length()) {
//					maxLengthLeafName.setValue(name);
//				}
//			}
//		};
//		EvolNodeUtil.recursiveIterateTreeIF(rootNode, func);
//
//		// insure the latest date is not correct.
//		if (LocalDate.MIN == latest.getValue()) {
//			latest.setValue(earliestDate.getValue());
//		}
//
//		DateTimeFormatter simpleDateFormat = DateTimeFormatter.ofPattern("yyyy/MM/dd");
//
//		earliestDateString = simpleDateFormat.format(earliestDate.getValue());
//		laterestDateString = simpleDateFormat.format(latest.getValue());
//
//		this.maxLengthLeafName = maxLengthLeafName.getValue();

		// 这里的根节点有可能是添加了外群的
		GraphicsNode[] childrenArray = EvolNodeUtil.getChildrenArray(rootNode);
		numOfLeavesWithoutOutgroup = 0;
		for (GraphicsNode graphicsNode : childrenArray) {
			numOfLeavesWithoutOutgroup += graphicsNode.getSize();
		}
		tracingPaintingShapes.clear();
		// yudalang:20230130 不要忘记初始化下面这个属性
		// 注意，这个值在CGB2.0里面在计算属性的时候暂时得不到，这里设置一个默认的值先
		// 例如下面的这个，因为accession number 的大小一般都是这样的，所以赞赏先用这样的值代替
		this.maxLengthLeafName = "ON626015.1";
	}

	@Override
	public void paintGraphics(Graphics2D g2d) {
		/**
		 * 在从网络获取数据的过程中，其实不需要再进行绘制
		 */
		if (!phylogeneticTreePanel.isPaintingAvailableIndicator()) {
			return;
		}

		super.paintGraphics(g2d);
	}

	@Override
	protected void beforeCalculate(int width, int height) {
		super.beforeCalculate(width, height);

		loop = 0;
		// y axis

		GraphicsNode innerTreeRoot = OutgroupOperator.getInnerTreeRoot(rootNode);

		listOfNode2Size4substrctMap.clear();

		/**
		 * <pre>
		 * 对于折叠节点这个问题，其实有两个解决办法： 
		 * 第一是在size属性的基础上，额外再增加一个属性，类似与现在branchLength的做法
		 * 例如增加一个size4visualize的属性，把折叠节点及其祖先都减去 (折叠节点的size - 1) 
		 * 第二是不增加属性，但是记录折叠节点及其 size - 1， 在算坐标之前减去这个值，然后在算完之后加上这个值。
		 * 
		 * </pre>
		 */
		int allSampleSize = innerTreeRoot.getSize();
		MutableInt totalSizeInt = new MutableInt(allSampleSize);

		Consumer<GraphicsNode> collapsedNodeHandler = node -> {
			if (node.getChildCount() == 0 && node.getCollapse()) {
				int value2substruct = node.getSize() - 1;
				totalSizeInt.subtract(value2substruct);

				GraphicsNode parentNode = node;
				while (parentNode != null) {
					parentNode.setSize(parentNode.getSize() - value2substruct);
					parentNode = (GraphicsNode) parentNode.getParent();
				}

				listOfNode2Size4substrctMap.add(Pair.of(node, value2substruct));
			}
		};
		EvolNodeUtil.recursiveIterateTreeIF(innerTreeRoot, collapsedNodeHandler);

		// yjn:初始化返回的抽样树的节点的size，这个属性主要用户绘图时防止大型gap的产生
		inalizeVisualizeSize(innerTreeRoot);

		// 根据全样本树的样本量定叶子间的间隔长度
		if (totalSizeInt.intValue() == 1) {
			eachYGapLength = (currentHeight - topVerticalBlank - buttomVerticalBlank);
		} else {
			eachYGapLength = (currentHeight - topVerticalBlank - buttomVerticalBlank) / (totalSizeInt.intValue() - 1.0);
		}

	}

	private int inalizeVisualizeSize(GraphicsNode node) {
		if (node.getChildCount() == 0) {
			node.setVisualizeSize(1);
			return 1;
		} else {
			int cumulate = 0;
			for (int i = 0; i < node.getChildCount(); i++) {
				GraphicsNode child = EvolNodeUtil.getChildrenAt(node, i);
				int cladeSize = inalizeVisualizeSize(child);
				cumulate += cladeSize;
			}
			node.setVisualizeSize(cumulate);
			return cumulate;
		}
	}

	public void calculateForPainting(int width, int height) {
		beforeCalculate(width, height);

		GraphicsNode root = rootNode;
		// 将root的branchLength设置为0；否则会影响可视化
		root.setDisplayedBranchLength(0);

		firstRecursiveCalculate(root, 0, 0);

		if (treeLayoutProperties.isShowOutgroup()) {
			GraphicsNode outgroupNode = OutgroupOperator.getOutgroupNode(root);
			int offsetDistance = 20;

			if (outgroupNode != null) {
				double yParent = outgroupNode.getYParent();
				if (yParent > 0.5 * currentHeight) {
					yParent += offsetDistance;
				} else {
					yParent -= offsetDistance;
				}
				outgroupNode.setYParent(yParent);
				outgroupNode.setYSelf(yParent);

				outgroupNode.setXSelf(0.8 * outgroupNode.getXSelf());
			}
		}
		this.scaleBarProperty.setIfDrawScaleBar(true);

		afterCalculation();

	}

	@Override
	protected void afterCalculation() {
		super.afterCalculation();

		// yudalang: 还是把所有的点都显示出来吧
		EvolNodeUtil.recursiveIterateTreeIF(rootNode, node -> {
			node.setIfHideNode(false);
		});

		for (Pair<GraphicsNode, Integer> pair : listOfNode2Size4substrctMap) {
			GraphicsNode parentNode = pair.getLeft();
			int value2increase = pair.getRight();
			while (parentNode != null) {
				parentNode.setSize(parentNode.getSize() + value2increase);
				parentNode = (GraphicsNode) parentNode.getParent();
			}
		}

	}

	/**
	 * 
	 * 获取真实树中node下为叶子节点的子节点数目
	 * 
	 * @title getLeafChildSize
	 * @createdDate 2023-05-23 09:35
	 * @lastModifiedDate 2023-05-23 09:35
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return int
	 */
	private int getLeafChildSize(GraphicsNode node) {
		int nodeSize = node.getSize();
		for (int i = 0; i < node.getChildCount(); i++) {
			GraphicsNode child = EvolNodeUtil.getChildrenAt(node, i);
			if (child.getChildCount() != 0) {
				nodeSize -= child.getSize();
			}
		}
		return nodeSize;
	}

	/**
	 * 
	 * 获取返回的抽样中node下为叶子节点的子节点数目
	 * 
	 * @title getVisualizedLeafChildSize
	 * @createdDate 2023-05-23 09:36
	 * @lastModifiedDate 2023-05-23 09:36
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return int
	 */
	private int getVisualizedLeafChildSize(GraphicsNode node) {
		int nodeSize = node.getVisualizeSize();
		for (int i = 0; i < node.getChildCount(); i++) {
			GraphicsNode child = EvolNodeUtil.getChildrenAt(node, i);
			if (child.getChildCount() != 0) {
				nodeSize -= child.getVisualizeSize();
			}
		}
		return nodeSize;
	}

	/**
	 * 
	 * 递归计算每个节点的x,y坐标
	 * 
	 * @title firstRecursiveCalculate
	 * @createdDate 2023-05-23 09:40
	 * @lastModifiedDate 2023-05-23 09:40
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param cumulateBranchLengthExceptCurrent
	 * @param cumulateY
	 * @return void
	 */
	protected void firstRecursiveCalculate(GraphicsNode node, double cumulateBranchLengthExceptCurrent,
			double cumulateY) {

		NodeType nodeType = TreeDecideUtil.decideNodeType(node, rootNode);
		double basey;
		switch (nodeType) {
		case LEAF:
			basey = topVerticalBlank + eachYGapLength * cumulateY;
			assignLocation(node, cumulateBranchLengthExceptCurrent, basey);
			break;

		default:
			int visualizedLeafChildSize = 1;
			int leafChildSize = 1;
			if (!node.getCGBID().equals("CGB-100")) {
				// 排除带外群的根和外群
				visualizedLeafChildSize = getVisualizedLeafChildSize(node);
				leafChildSize = getLeafChildSize(node);
			}
			double nextRealGap = 1;
			if (visualizedLeafChildSize != 0 && leafChildSize != 0) {
				// 注意：realNoLeafChildSize和noLeafChildSize可能为0，即当前内节点下没有子节点为叶子。
				nextRealGap = leafChildSize / visualizedLeafChildSize;
			}
			for (int i = 0; i < node.getChildCount(); i++) {
				GraphicsNode child = EvolNodeUtil.getChildrenAt(node, i);

				firstRecursiveCalculate(child, cumulateBranchLengthExceptCurrent + node.getDisplayedBranchLength(),
						cumulateY);
				// 根据全样本树中的size确定累积的Y
				if (child.getChildCount() == 0) {
					if (child.getCGBID().equals("CGB-100")) {
						// 外群下面正常加1格就行，没必要加nextRealGap
						cumulateY += child.getSize();
					} else {
						// 对于叶子，要把没抽到的叶子的格数平分，然后占上，否则留出的格子都会堆积在clade末端成为很大的gap
						cumulateY += nextRealGap;
					}
				} else {
					cumulateY += child.getSize();

				}
			}

			// 纵坐标后序遍历
			basey = treeLayoutProperties.averageValueOfChildrenForParent(node);

			// 赋值初始位置
			assignLocation(node, cumulateBranchLengthExceptCurrent, basey);

			// 对于抽样产生的一叉树，调整其Y坐标，让其显示折线
			recaculateOneForkY(node);

			if (nodeType == NodeType.ROOT) {
				node.setXParent(node.getXSelf() - treeLayoutProperties.getRootTipLength());
			}
			break;
		}
	}

	/**
	 * 
	 * 对于抽样返回的一叉树，调整Y坐标，使其绘制时显示是有分叉的效果，即有一个折线
	 * 
	 * @title recaculateOneForkY
	 * @createdDate 2023-07-25 16:50
	 * @lastModifiedDate 2023-07-25 16:50
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param basey
	 * @return void
	 */
	private void recaculateOneForkY(GraphicsNode node) {
		if (node.getLocalDate() != null) {
			SampleNode ret = (SampleNode) node;
			// 如果是因为抽样返回了一叉树，绘制一个示意这里是有分叉的效果
			// 注意，如果是过滤后真实的一叉树则不用绘制示意分叉
			if (node.getChildCount() == 1 && ret.getNumOfChildren() != 1) {

				GraphicsNode child = EvolNodeUtil.getChildrenAt(node, 0);

				double upBoundY = getCladeUpBound(child);
				double downBoundY = child.getDoubleVariable();
				double moveUp = (downBoundY - upBoundY) / 2;

				// 上移
				double basey = node.getDoubleVariable() - moveUp;

				// 根据新的计算结果重新赋值Y
				node.setDoubleVariable(basey);
				node.setYParent(basey);
				node.setYSelf(basey);
			}
		}
	}

	/**
	 * 
	 * 获取一个clade的下边沿的y
	 * 
	 * @title getCladeDownBound
	 * @createdDate 2023-07-25 16:53
	 * @lastModifiedDate 2023-07-25 16:53
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return double
	 */
	private double getCladeDownBound(GraphicsNode node) {

		while (node.getChildCount() != 0) {
			node = (GraphicsNode) node.getLastChild();
		}
		return node.getDoubleVariable();
	}

	/**
	 * 
	 * 获取一个clade的上边沿的y
	 * 
	 * @title getCladeUpBound
	 * @createdDate 2023-07-25 16:53
	 * @lastModifiedDate 2023-07-25 16:53
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return double
	 */
	private double getCladeUpBound(GraphicsNode node) {

		while (node.getChildCount() != 0) {
			node = (GraphicsNode) node.getChildAt(0);
		}
		return node.getDoubleVariable();
	}

	/**
	 * 
	 * 基于上下bound的绘制
	 * 
	 * @title recursiveCalculateWithYBound
	 * @createdDate 2022-09-28 13:49
	 * @lastModifiedDate 2022-09-28 13:49
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param cumulateBranchLengthExceptCurrent
	 * @param upBoundY
	 * @param downBoundY
	 * @param gapY
	 * @return void
	 */
	protected void recursiveCalculateWithYBound(GraphicsNode node, double cumulateBranchLengthExceptCurrent,
			double upBoundY, double downBoundY, double gapY) {

		NodeType nodeType = TreeDecideUtil.decideNodeType(node, rootNode);

		double basey;
		switch (nodeType) {
		case LEAF:

			basey = topVerticalBlank + upBoundY;
			assignLocation(node, cumulateBranchLengthExceptCurrent, basey);

			break;
		default:

			for (int i = 0; i < node.getChildCount(); i++) {

				GraphicsNode child = EvolNodeUtil.getChildrenAt(node, i);
				downBoundY = upBoundY + child.getSize() * eachYGapLength;
				gapY = (downBoundY - upBoundY) / EvolNodeUtil.getChildren(child).size();
				recursiveCalculateWithYBound(child, cumulateBranchLengthExceptCurrent + node.getDisplayedBranchLength(),
						upBoundY, downBoundY, gapY);
				// 根据全样本树中的size确定累积的Y

				upBoundY += child.getSize() * eachYGapLength;

			}

			// 纵坐标后序遍历
			basey = treeLayoutProperties.averageValueOfChildrenForParent(node);
			assignLocation(node, cumulateBranchLengthExceptCurrent, basey);

			if (nodeType == NodeType.ROOT) {
				node.setXParent(node.getXSelf() - treeLayoutProperties.getRootTipLength());
			}
			break;
		}
	}

	protected CollapseProperty getCollapseProporty(GraphicsNode node) {
		if (collapseProportyMaps == null) {
			collapseProportyMaps = ((PhylogeneticTreePanel2dot0) phylogeneticTreePanel).getCollapseProperty();
		}
		CollapseProperty collapseProperty = collapseProportyMaps.get(node.getCGBIDInstance());
		return collapseProperty;
	}

}
