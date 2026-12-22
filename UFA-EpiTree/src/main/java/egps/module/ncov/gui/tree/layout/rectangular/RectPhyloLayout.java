
package egps.module.ncov.gui.tree.layout.rectangular;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Function;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.NodeType;
import egps.module.ncov.gui.tree.DrawUtil;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.annotation.DrawPropInternalNode2LeafAnno;
import egps.module.ncov.gui.tree.annotation.DrawPropInternalNodeInsituAnno;
import egps.module.ncov.gui.tree.annotation.DrawPropOutterSidewardAnno;
import egps.module.ncov.gui.tree.annotation.OutterSidewardLocation;
import egps.module.ncov.gui.tree.layout.TreeDecideUtil;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.AnnotationsProperties4LinageType;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.ncov.util.tree.TreePropertyCalculator;

public class RectPhyloLayout extends RectangularLayout {

	public RectPhyloLayout(SarsCov2ViewerController controller, GraphicsNode rootNode,
			PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode, phylogeneticTreePanel);
	}

	@Override
	protected void beforeCalculate(int width, int height) {
		super.beforeCalculate(width, height);

		loop = 0;
		// x axis
		TwoTuple<Double, GraphicsNode> maxLengthOfRoot2LeafBean = TreePropertyCalculator
				.getMaxLengthOfRoot2LeafNoOutgroup(rootNode);

		double maxLengthOfRoot2Leaf = maxLengthOfRoot2LeafBean.first;
		ratio = (currentWidth - leftHorizontalBlank - rightHorizontalBlank) / maxLengthOfRoot2Leaf;
		// y axis
		eachYGapLength = (currentHeight - topVerticalBlank - buttomVerticalBlank)
				/ (TreePropertyCalculator.getLeafNumber(rootNode) + 1.0);

		configurateButtomScaleBarDrawProperty(maxLengthOfRoot2LeafBean.first, maxLengthOfRoot2LeafBean.second);
	}

	@Override
	public void calculateForPainting(int width, int height) {
		beforeCalculate(width, height);

		GraphicsNode root = rootNode;
		// 将root的branchLength设置为0；否则会影响可视化
		root.setDisplayedBranchLength(0);
		recursiveCalculate(root, 0);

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
	protected void configurateMainAnnotation(AnnotationsProperties annotationsProperties) {

		List<DrawPropInternalNode2LeafAnno> internalNode2LeafAnnos = annotationsProperties.getInternalNode2LeafAnnos();
		for (DrawPropInternalNode2LeafAnno tt : internalNode2LeafAnnos) {
			if (tt.shouldConfigurateAndPaint()) {
				GraphicsNode currentGraphicsNode = tt.getCurrentGraphicsNode();
				List<GraphicsNode> leaves = TreePropertyCalculator.getLeaves(currentGraphicsNode);
				GraphicsNode firstLeaf = leaves.get(0);
				GraphicsNode lastLeaf = leaves.get(leaves.size() - 1);

				double leftMostX = currentGraphicsNode.getXSelf();
				double topMostY = firstLeaf.getYSelf();
				double buttomMostY = lastLeaf.getYSelf();
				double rightMostX = 0;
				for (GraphicsNode nn : leaves) {
					double xSelf = nn.getXSelf();
					if (xSelf > rightMostX) {
						rightMostX = xSelf;
					}
				}
				Rectangle2D.Double rect = new Rectangle2D.Double(leftMostX, topMostY, rightMostX - leftMostX,
						buttomMostY - topMostY);
				tt.setDrawShape(rect);
			}
		}
		// 这个注释要特殊处理
		// List<DrawPropLeafNameAnno> leafNameAnnos =
		// annotationsProperties.getLeafNameAnnos();
		annotationsProperties.configurateLeafNamesAnnotaion(false);

		List<DrawPropOutterSidewardAnno> outterSidewardAnnos = annotationsProperties.getOutterSidewardAnnos();
		for (DrawPropOutterSidewardAnno tt : outterSidewardAnnos) {
			if (tt.shouldConfigurateAndPaint()) {
				GraphicsNode currentGraphicsNode = tt.getCurrentGraphicsNode();
				List<GraphicsNode> leaves = TreePropertyCalculator.getLeaves(currentGraphicsNode);
				GraphicsNode firstLeaf = leaves.get(0);
				GraphicsNode lastLeaf = leaves.get(leaves.size() - 1);

				double topMostY = firstLeaf.getYSelf();
				double buttomMostY = lastLeaf.getYSelf();

				double xx = getRightMostXLocation(leaves) + 5;
				Line2D.Double rect = new Line2D.Double(xx, topMostY, xx, buttomMostY);
				tt.setTextLocationAndShape(xx, 0.5 * (topMostY + buttomMostY), rect);
			}
		}
		List<DrawPropInternalNodeInsituAnno> internalNode2LeafInsituAnnos = annotationsProperties
				.getInternalNode2LeafInsituAnnos();
		for (DrawPropInternalNodeInsituAnno tt : internalNode2LeafInsituAnnos) {
			if (tt.shouldConfigurateAndPaint()) {
				tt.configurate();
			}
		}

	}

	@Override
	protected void configurateLinageTypeAnnotation(AnnotationsProperties4LinageType annotationsProperties) {
		final double rightMostXLocationOfLeaf = getRightMostXLocation(
				TreePropertyCalculator.getLeavesWithoutOutgroup(rootNode)) + 5;
		linageTypeSidewardAnnotationCalculator = new Function<LinkedList<GraphicsNode>, OutterSidewardLocation>() {

			@Override
			public OutterSidewardLocation apply(LinkedList<GraphicsNode> t) {

				GraphicsNode first = t.getFirst();
				GraphicsNode last = t.getLast();

				double y1 = first.getYSelf();
				double y2 = last.getYSelf();
				if (y1 == y2) {
					y1 -= 1;
					y2 += 1;
				}

				OutterSidewardLocation ret = new OutterSidewardLocation();
				java.awt.geom.Line2D.Double temp = new Line2D.Double(rightMostXLocationOfLeaf, y1,
						rightMostXLocationOfLeaf, y2);

				ret.setShape(temp);
				ret.setTextX((float) rightMostXLocationOfLeaf);
				ret.setTextY((float) (0.5 * (y1 + y2)));
				return ret;
			}
		};

		linageTypeNode2LeafAnnotationCalculator = new Function<LinkedList<GraphicsNode>, OutterSidewardLocation>() {

			@Override
			public OutterSidewardLocation apply(LinkedList<GraphicsNode> t) {

				GraphicsNode first = t.getFirst();
				GraphicsNode last = t.getLast();

				double y1 = first.getYSelf();
				double y2 = last.getYSelf();
				if (y1 == y2) {
					y1 -= 1;
					y2 += 1;
				}

				double rightMostX = getRightMostXLocation4node2leafAnno(t);
				GraphicsNode mrca = TreePropertyCalculator.getMostRecentCommonAnsester(first, last);

				OutterSidewardLocation ret = new OutterSidewardLocation();
				double xSelf = mrca.getXSelf();
				java.awt.geom.Rectangle2D.Double temp = new Rectangle2D.Double(xSelf, y1, rightMostX - xSelf, y2 - y1);
				ret.setShape(temp);
				ret.setTextX((float) (xSelf - 25));
				ret.setTextY((float) (0.5 * (y1 + y2)));
				return ret;
			}
		};

		super.configurateLinageTypeAnnotation(annotationsProperties);

	}

	/**
	 * 
	 * @param node
	 * @param cumulateBranchLengthExceptCurrent
	 * 
	 *                                          这个传入的0不是绝对距离， 而是branch，初始化的branch!!!
	 */
	protected void recursiveCalculate(GraphicsNode node, double cumulateBranchLengthExceptCurrent) {

		NodeType nodeType = TreeDecideUtil.decideNodeType(node, rootNode);
		switch (nodeType) {
		case LEAF:
			loop++;
			double basey = topVerticalBlank + loop * eachYGapLength;
			assignLocation(node, cumulateBranchLengthExceptCurrent, basey);
			break;
		default:
			for (int i = 0; i < node.getChildCount(); i++) {
				recursiveCalculate((GraphicsNode) node.getChildAt(i),
						cumulateBranchLengthExceptCurrent + node.getDisplayedBranchLength());
			}
			basey = treeLayoutProperties.averageValueOfChildrenForParent(node);
			assignLocation(node, cumulateBranchLengthExceptCurrent, basey);

			if (nodeType == NodeType.ROOT) {
				node.setXParent(node.getXSelf() - treeLayoutProperties.getRootTipLength());
			}
			break;
		}
	}

	protected void assignLocation(GraphicsNode node, double cumulateBranchLengthExceptCurrent, double basey) {
		node.setDoubleVariable(basey);

		double xx = leftHorizontalBlank;
		xx += cumulateBranchLengthExceptCurrent * ratio;
		node.setXParent(xx);
		node.setXSelf(node.getDisplayedBranchLength() * ratio + xx);

		double yDrawAxis = basey;
		node.setYParent(yDrawAxis);
		node.setYSelf(yDrawAxis);
		node.setAngleIfNeeded(0.0);
	}

	@Override
	protected void specificTreeDrawingProcess(Graphics2D g2d) {
		drawButtomAxis(g2d);
	}

	protected void drawButtomAxis(Graphics2D g2d) {
		if (!is4AnnotationDialog && treeLayoutProperties.isShowAxisBar()) {
			double yy = currentHeight - buttomVerticalBlank;
			yy += 20;

			double leftBlankLength = leftHorizontalBlank;
			if (treeLayoutProperties.isShowOutgroup() && isForGlobalPhyoloTree) {
				leftBlankLength += TreeLayoutProperties.MAIN_VIRUS_ROOT_PERCENTIGE
						* (currentWidth - leftHorizontalBlank - rightHorizontalBlank);
			}

			lineDrawUtil.setLine(leftBlankLength, yy, currentWidth - rightHorizontalBlank, yy);

			g2d.setColor(Color.black);
			g2d.setStroke(new BasicStroke(1f));
			g2d.setFont(treeLayoutProperties.getAxisFont());
			g2d.draw(lineDrawUtil);

			double width = currentWidth - rightHorizontalBlank - leftBlankLength;
			FontMetrics fontMetrics = g2d.getFontMetrics();
			int fontHeight = fontMetrics.getHeight();

			List<String> displayedStrings = buttomScaleBarDrawProperty.getDisplayedStrings();
			List<Double> displayeDoubles = buttomScaleBarDrawProperty.getDisplayeDoubles();
			int count = displayedStrings.size();

			// System.out.printf("Line: %f %f %f %f \n",leftBlankLength, yy, currentWidth -
			// rightHorizontalBlank, yy);

			for (int i = 0; i < count; i++) {
				Double xValue = displayeDoubles.get(i);

				int xx = (int) (leftBlankLength + xValue * width);
				double verticalTipLength = yy + 10;
				lineDrawUtil.setLine(xx, yy, xx, verticalTipLength);
				g2d.draw(lineDrawUtil);

				// System.out.printf("%d %f %d %f bili%f\n",xx, yy, xx, verticalTipLength,
				// xValue);

				final String str = displayedStrings.get(i);

				float xStr = (float) (xx - 0.5 * fontMetrics.stringWidth(str));
				g2d.drawString(str, xStr, (float) (verticalTipLength + fontHeight));
			}

		}
	}

	@Override
	protected void leafLineDrawingProcess(Graphics2D g2d, GraphicsNode node) {
		g2d.setColor(node.getDrawUnit().getLineColor());
		drawEachLines(g2d, node);

	}

	@Override
	protected void rootDrawingProcess(Graphics2D g2d, GraphicsNode node) {

		List<IMutation4Rec> mutations = node.getMutations();
		DrawUtil.drawRootTip(g2d, node, treeLayoutProperties);
		if (mutations == null || mutations.isEmpty()) {
			
		} else {
			commonDrawEachUnit(g2d, node, true);
		}

	}

	@Override
	protected void innerNodeDrawingProcess(Graphics2D g2d, GraphicsNode node) {
		g2d.setColor(node.getDrawUnit().getLineColor());
		drawEachLines(g2d, node);
	}

}
