package egps.module.ncov.gui.tree.layout;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Ellipse2D.Double;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Function;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.mutationfreq.MarginDateResult;
import egps.module.ncov.enums.BranchLengthType;
import egps.module.ncov.enums.NodeType;
import egps.module.ncov.gui.tree.DrawUtil;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.annotation.DrawPropInternalNode2LeafAnno;
import egps.module.ncov.gui.tree.annotation.DrawPropInternalNodeInsituAnno;
import egps.module.ncov.gui.tree.annotation.DrawPropOutterSidewardAnno;
import egps.module.ncov.gui.tree.annotation.DrawPropOutterSidewardAnno4LinageType;
import egps.module.ncov.gui.tree.annotation.OutterSidewardLocation;
import egps.module.ncov.gui.tree.annotation.SidewardNodeAnnotation;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.AnnotationsProperties4LinageType;
import egps.module.ncov.model.tree.ButtomScaleBarDrawProperty;
import egps.module.ncov.model.tree.CollapseProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.ITreeLayout;
import egps.module.ncov.model.tree.LineLabel;
import egps.module.ncov.model.tree.ScaleBarProperty;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.plugin.unified.MainTab;

/**
 * TreeLayout的抽象类，所有树的布局方式都继承这个类
 * 
 * @author ydl
 *
 */
public abstract class BaseLayout implements ITreeLayout {

	protected final TreeLayoutProperties treeLayoutProperties;
	protected final MainTab main;
	protected final PhylogeneticTreePanel phylogeneticTreePanel;
	protected final ScaleBarProperty scaleBarProperty;

	protected ButtomScaleBarDrawProperty buttomScaleBarDrawProperty = new ButtomScaleBarDrawProperty();

	protected Font annotationFont;

	protected double currentHeight;
	protected double currentWidth;

	protected int leftHorizontalBlank = 80;
	protected int rightHorizontalBlank = 80;
	private final int defaultRightHorizontalBlank = 160;
	protected int topVerticalBlank = 50;
	protected int buttomVerticalBlank = 100;

	protected boolean isForGlobalPhyoloTree = false;
	protected boolean is4AnnotationDialog = false;
	protected boolean isShowAnnotation = true;

	/** 比例尺 */
	protected double ratio = 0.0;
	protected double adjOneUnitBranchLength = 0.0;

	private GeneralPath generalPath = new GeneralPath();
	protected Line2D.Double lineDrawUtil = new Line2D.Double();

	protected GraphicsNode rootNode;

	protected String earliestDateString;
	protected String laterestDateString;

	protected Function<LinkedList<GraphicsNode>, OutterSidewardLocation> linageTypeSidewardAnnotationCalculator;
	protected Function<LinkedList<GraphicsNode>, OutterSidewardLocation> linageTypeNode2LeafAnnotationCalculator;
	private Function<LinkedList<GraphicsNode>, OutterSidewardLocation> linageTypeNode2leavesAnnotationCalculator;
	protected String maxLengthLeafName;

	protected boolean[][] hideNodeArray;

	protected Collection<TracningPaintingProperty> tracingPaintingShapes = new LinkedList<>();

	protected int numOfLeavesWithoutOutgroup;

	private BranchLengthType branchLengthType = BranchLengthType.REAL_TIME;

	public int getVerticalBlank() {
		return topVerticalBlank + buttomVerticalBlank;
	}

	public int getHorizontalBlank() {
		return leftHorizontalBlank + rightHorizontalBlank;
	}

	public BaseLayout(SarsCov2ViewerController controller, GraphicsNode rootNode,
			PhylogeneticTreePanel phylogeneticTreePanel) {
		this.main = controller.getMain();
		// treepanelHeight = controller.getGlobalPhylogeneticTreePanel().getHeight();
		// treepanelWidth = controller.getGlobalPhylogeneticTreePanel().getWidth();

		this.treeLayoutProperties = controller.getTreeLayoutProperties();
		this.scaleBarProperty = phylogeneticTreePanel.getScaleBarProperty();
		this.phylogeneticTreePanel = phylogeneticTreePanel;
		setRootNode(rootNode);

		setShowLeafLabel(treeLayoutProperties.isShowLeaveLabel());
		annotationFont = treeLayoutProperties.getAxisFont();
	}

	public void setRootNode(GraphicsNode rootNode) {
		this.rootNode = rootNode;

		MarginDateResult leavesMarginDate = TreePropertyCalculator.getLeavesMarginDate(rootNode,
				treeLayoutProperties.getLeavesMarginDate().getLeafID2DateMap());

		LocalDate earliestDate = leavesMarginDate.getEarliestDate();
		LocalDate laterest = leavesMarginDate.getLatestDate();

		numOfLeavesWithoutOutgroup = leavesMarginDate.getLeavesWithoutOutgroup().size();

		if (leavesMarginDate.isHasMarginDate()) {
			DateTimeFormatter simpleDateFormat = DateTimeFormatter.ofPattern("yyyy/MM/dd");

			earliestDateString = simpleDateFormat.format(earliestDate);
			laterestDateString = simpleDateFormat.format(laterest);
		}

		List<GraphicsNode> leavesWithoutOutgroup = leavesMarginDate.getLeavesWithoutOutgroup();

		// 更新最大的叶子名字！
		String maxLengthLeafName = "";
		for (GraphicsNode tt : leavesWithoutOutgroup) {
			if (tt.getName().length() > maxLengthLeafName.length()) {
				maxLengthLeafName = tt.getName();
			}
		}
		this.maxLengthLeafName = maxLengthLeafName;

		tracingPaintingShapes.clear();

	}

	/**
	 * 所有layout计算之前的公共部分！现在只是赋值height与width
	 */
	protected void beforeCalculate(int width, int height) {
		currentHeight = height;
		currentWidth = width;

		int realWidth = width - leftHorizontalBlank - rightHorizontalBlank;
		int realHeight = height - topVerticalBlank - buttomVerticalBlank;

		int arrayWidth = (int) (TreeLayoutProperties.WIDTH_COMPRESS_FACTOR * realWidth);
		int arrayHeight = (int) (TreeLayoutProperties.HEIGHT_COMPRESS_FACTOR * realHeight);
		hideNodeArray = new boolean[arrayWidth][arrayHeight];

	}

	protected void afterCalculation() {
		if (isShowAnnotation) {
			configurateMainAnnotation(phylogeneticTreePanel.getMainAnnotationsProperties());
		}

		AnnotationsProperties4LinageType linageTypeAnnotationsProperties = phylogeneticTreePanel
				.getLinageTypeAnnotationsProperties();
		if (linageTypeAnnotationsProperties.hasAnnotation()) {
			configurateLinageTypeAnnotation(linageTypeAnnotationsProperties);
		}

		Map<CGBID, Color> nodes2highlight = treeLayoutProperties.getHighlightProperties().getNodes2highlight();

		tracingPaintingShapes.clear();
		// Tuple<Integer> sizeOfError = new Tuple<Integer>(0);
		recursive2doSth4eachNode(rootNode, node -> {

			// 配置tracing
			Color color = nodes2highlight.get(node.getCGBIDInstance());
			if (color != null) {
				tracingPaintingShapes.add(configurateTracingShape(node, color));
			}

			// 下面是优化显示
			// yudalang 优化显示,注意这里的 x 和 y的系数可以自己选择。
			// 越接近于0 ，显示的点约少，显示越快。

			int intXSelf = (int) (TreeLayoutProperties.WIDTH_COMPRESS_FACTOR * (node.getXSelf() - leftHorizontalBlank));
			int intYSelf = (int) (TreeLayoutProperties.HEIGHT_COMPRESS_FACTOR * (node.getYSelf() - topVerticalBlank));

			if (intXSelf < 0) {
				if (node.getParentCount() == 0) {
					node.setIfHideNode(false);
				}
			} else if (intXSelf >= hideNodeArray.length) {
				node.setIfHideNode(false);
			} else {
				boolean[] bsArray = hideNodeArray[intXSelf];
				int length = bsArray.length;

				if (intYSelf < 0) {
					if (node.isOutgroup()) {
						node.setIfHideNode(false);
					}
				} else if (intYSelf >= length) {
					node.setIfHideNode(false);
				} else {
					if (bsArray[intYSelf]) {

						// 20241022,yjn:如果有叶子被绘制了，那么该内节点不能隐藏，否则会出现重要clade的连线消失的问题
						List<GraphicsNode> childreNodes = EvolNodeUtil.getChildren(node);
						boolean nodeKeep = false;
						for (GraphicsNode c : childreNodes) {
							if (!c.hideNode()) {
								nodeKeep = true;
							}
						}
						if (!nodeKeep) {
							node.setIfHideNode(true);
						} else {
							node.setIfHideNode(false);
						}

					} else {
						node.setIfHideNode(false);
						if (node.getRealBranchLength() != 0) {
							// 需要加上这个枝长不为0的判定，否则枝长为0的点占据格子，会导致和他在一个格子的点无论怎样都显示不出来
							bsArray[intYSelf] = true;
						}

					}
				}

			}

		});

	}

	/**
	 * 递归的画每个节点，从而画树
	 * 
	 * @param g2D
	 * @param node
	 */
	protected void recursive2doSth4eachNode(GraphicsNode node, Consumer<GraphicsNode> consumer) {

		NodeType nodeType = TreeDecideUtil.decideNodeType(node, rootNode);
		switch (nodeType) {
		case LEAF:
			consumer.accept(node);
			break;
		default:
			for (int i = 0; i < node.getChildCount(); i++) {
				recursive2doSth4eachNode((GraphicsNode) node.getChildAt(i), consumer);
			}

			// 改成后续遍历
			consumer.accept(node);
			break;
		}
	}

	protected void configurateMainAnnotation(AnnotationsProperties annotationsProperties) {
	};

	protected void configurateLinageTypeAnnotation(AnnotationsProperties4LinageType annotationsProperties) {

		GraphicsNode[] leavesArrayWithoutOutgroup = TreePropertyCalculator.getLeavesWithoutOutgroup(rootNode)
				.toArray(new GraphicsNode[1]);

		if (annotationsProperties.isShowInsituAnno()) {
			annotationsProperties.clearAllInsituAnnos();
			linageTypeNode2leavesAnnotationCalculator = new Function<LinkedList<GraphicsNode>, OutterSidewardLocation>() {
				@Override
				public OutterSidewardLocation apply(LinkedList<GraphicsNode> t) {

					GraphicsNode first = t.getFirst();
					GraphicsNode last = t.getLast();
					GraphicsNode mrca = TreePropertyCalculator.getMostRecentCommonAnsester(first, last);
					annotationsProperties.configurateOneInsituAnno(first.getID(), mrca.getXSelf(), mrca.getYSelf());
					return null;
				}
			};
			annotationsProperties.configurateDrawPropOutterSidewardAnno4LinageTypes(2, leavesArrayWithoutOutgroup,
					linageTypeNode2leavesAnnotationCalculator);
		}
		// leaf name annotation
		annotationsProperties.configurateLeafNamesAnnotaion();

		if (annotationsProperties.isShowSidewardAnno()) {
			annotationsProperties.configurateDrawPropOutterSidewardAnno4LinageTypes(0, leavesArrayWithoutOutgroup,
					linageTypeSidewardAnnotationCalculator);
		}

		if (annotationsProperties.isShowInternalNode2leafAnno()) {
			annotationsProperties.configurateDrawPropOutterSidewardAnno4LinageTypes(1, leavesArrayWithoutOutgroup,
					linageTypeNode2LeafAnnotationCalculator);
		}
	};

	protected void configurateButtomScaleBarDrawProperty(double maxLengthOfRoot2Leaf, GraphicsNode maxLengthLeaf) {

		int defaultOneUnitScreenLength = 80;
		double ratioOfEachLine = 0;
		buttomScaleBarDrawProperty.clear();
		final int drawCount = 5;

		BranchLengthType branchLengthType = getBranchLengthType();
		switch (branchLengthType) {
		case DIVERGENCE:
			double interval = maxLengthOfRoot2Leaf / drawCount;

			double bestIntervalValue = 0, tempMix = java.lang.Double.MAX_VALUE;

			for (double d : treeLayoutProperties.getDivergencesIntervalValues()) {
				double abs = Math.abs(d - interval);
				if (abs < tempMix) {
					tempMix = abs;
					bestIntervalValue = d;
				}
			}

			buttomScaleBarDrawProperty.addElement("0", 0.0);

			int index = 1;
			double value = 0;
			while ((value = index * bestIntervalValue) < maxLengthOfRoot2Leaf) {
				buttomScaleBarDrawProperty.addElement(java.lang.Double.toString(value), value / maxLengthOfRoot2Leaf);
				index++;
			}
			// System.out.println("while loop: " + index);
			// top scale bar
			double defaultOneUnitBranchLen = defaultOneUnitScreenLength / ratio;
			adjOneUnitBranchLength = TreePropertyCalculator.obtainOneUnitBranchLenth(defaultOneUnitBranchLen);

			break;
		case REAL_TIME:
			GraphicsNode leaf = maxLengthLeaf;
			LocalDate leafDate = leaf.getLocalDate();

			LocalDate earlyDate = null;

			if (isForGlobalPhyoloTree) {
				earlyDate = treeLayoutProperties.getEarliestDateString();
			} else {
				LocalDate dateString = rootNode.getLocalDate();
				if (dateString == null) {
					GraphicsNode innerTreeRoot = OutgroupOperator.getInnerTreeRoot(rootNode);
					earlyDate = innerTreeRoot.getLocalDate();
				} else {
					earlyDate = dateString;
				}
			}
			LocalDate laterDate = leafDate;

			long time = ChronoUnit.DAYS.between(earlyDate, laterDate);
			long intervalTime = (long) Math.ceil((time * 1.0) / drawCount);
			ratioOfEachLine = intervalTime / (double) time;

			DateTimeFormatter df = main.getController().getHumanReadableDataFormat();

			for (int i = 0; i < drawCount; i++) {
				int elapsingDays = (int) (intervalTime * i);
				LocalDate tmpDate = earlyDate.plusDays(elapsingDays);

				buttomScaleBarDrawProperty.addElement(df.format(tmpDate), i * ratioOfEachLine);
			}

			long lastIntervalDay = time - intervalTime * (drawCount - 1);
			buttomScaleBarDrawProperty.addElement(df.format(laterDate),
					(drawCount - 1) * ratioOfEachLine + lastIntervalDay / (double) time);
			// top scale bar
			double floor = Math.floor(defaultOneUnitScreenLength / ratio);
			if (floor <= 1) {
				adjOneUnitBranchLength = 1;
			} else {
				adjOneUnitBranchLength = (int) (floor);
			}

			break;
		default:
			// Mutation count,yudlang:似乎不需要以如此麻烦的方式来计算
			double largestCount = 0;
//			GraphicsNode second = maxLengthLeaf;
//			GraphicsNode tmp = second;
//			while (true) {
//				List<IMutation4Rec> mutation = tmp.getMutations();
//				if (mutation != null && mutation.size() > 0) {
//					largestCount += mutation.size();
//				}
//				if (tmp.getParentCount() == 0) {
//					break;
//				} else {
//					tmp = (GraphicsNode) tmp.getParent();
//				}
//			}

			largestCount = maxLengthOfRoot2Leaf;
			// System.out.println("largestCount:\t"+largestCount);
			interval = largestCount / drawCount;
			int intInterval = interval < 1 ? 1 : (int) Math.ceil(interval);
			// System.out.println(intInterval+"\t"+largestCount + "\t"+drawCount);
			// ratioOfEachLine = intInterval / (double) largestCount;

			int cumulatedVariable = 0;
			while (cumulatedVariable <= largestCount) {
				buttomScaleBarDrawProperty.addElement(String.valueOf(cumulatedVariable),
						cumulatedVariable / largestCount);
				// System.out.println(String.valueOf(cumulatedVariable));
				cumulatedVariable += intInterval;
			}

			// System.out.println(System.currentTimeMillis());
			// top scale bar
			floor = Math.floor(defaultOneUnitScreenLength / ratio);
			if (floor <= 1) {
				adjOneUnitBranchLength = 1;
			} else {
				adjOneUnitBranchLength = (int) (floor);
			}
			break;
		}
	}

	public void setBranchLengthType(BranchLengthType branchLengthType) {
		this.branchLengthType = branchLengthType;
	}

	public BranchLengthType getBranchLengthType() {
		return branchLengthType;
	}

	public void setIsShowAnnotation(boolean b) {
		this.isShowAnnotation = b;

	}

	/**
	 * 画比例尺
	 * 
	 * @param g2d
	 */
	private void drawScaleBar(Graphics2D g2d) {
		if (treeLayoutProperties.isShowScaleBar()) {
			drawScaleBar(g2d, scaleBarProperty, ratio);
		}
	}

	public void assignmentThisIsGLobalTree(boolean isGlobalPhylogeneticTreePanel) {
		isForGlobalPhyoloTree = isGlobalPhylogeneticTreePanel;
	}

	public void setIs4AnnotationDialog(boolean is4AnnotationDialog) {
		this.is4AnnotationDialog = is4AnnotationDialog;
	}

	/**
	 * 给选中的节点加一个选中了的表示框 这个方法的作用就是说：
	 * 
	 * <pre>
	 * 
	 *  ----.  对于这个Node，调用后的结果就是：
	 *  
	 *        -
	 *   ----|.| 加一个框框
	 *        -
	 * </pre>
	 * 
	 * @param g2d
	 * @param x
	 * @param y
	 */
	private void paintSelectedRectangularSignatureDashLine(Graphics2D g2d, double x, double y) {
		int xx = (int) x;
		int yy = (int) y;
		Component selpan = LineLabel.getInstance().getRendLabel();
		treeLayoutProperties.getLeafLabelPan().paintComponent(g2d, selpan, phylogeneticTreePanel, xx - 7, yy - 7, 14,
				14, false);
	}

	/**
	 * 
	 * 当现实叶子名称的时候经常需要得到最长的叶子名称所占的长度。
	 * 
	 * @title getMaxLengthLeafNameWidthAccording2CurrentGlobalFont
	 * @createdDate 2020-11-06 14:06
	 * @lastModifiedDate 2020-11-06 14:06
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @return int
	 */
	protected int getMaxLengthLeafNameWidthAccording2CurrentGlobalFont() {
		FontMetrics fontMetrics = phylogeneticTreePanel.getFontMetrics(treeLayoutProperties.getGlobalFont());
		int stringWidth = fontMetrics.stringWidth(maxLengthLeafName);
		return stringWidth;
	}

	/**
	 * 
	 * 我们再来回顾一下五大Layout: 矩形，环形，螺旋形，倾斜型，无根树型
	 * 
	 * <pre>
	 * 
	 *     |------  这一段是一个节点应该绘制的。
	 *     |
	 * ----|
	 * </pre>
	 * 
	 * 
	 * 
	 * @title commonDrawEachUnit
	 * @createdDate 2020-11-06 15:32
	 * @lastModifiedDate 2020-11-06 15:32
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param g2d
	 * @param node
	 * @param drawLine
	 * @return void
	 */
	protected void commonDrawEachUnit(Graphics2D g2d, GraphicsNode node, boolean drawLine) {
		double x1 = node.getXParent();
		double y1 = node.getYParent();

		double x2 = node.getXSelf();
		double y2 = node.getYSelf();

		TreeDrawUnit drawUnit = node.getDrawUnit();
		g2d.setColor(drawUnit.getLineColor());
		g2d.setStroke(drawUnit.getbStroke());

		if (drawLine) {

			lineDrawUtil.setLine(x1, y1, x2, y2);
			g2d.draw(lineDrawUtil);
		}

		// 处理Collapse
		if (node.getCollapse()) {
			int triangleSize = 15;
			CollapseProperty collapseProperty = getCollapseProporty(node);
			if (collapseProperty != null) {
				triangleSize = collapseProperty.getTriangleSize();
				g2d.setColor(collapseProperty.getColor());
			}
			generalPath.reset();
			generalPath.moveTo(x2, y2);
			generalPath.lineTo(x2 + triangleSize, y2 + triangleSize);
			generalPath.lineTo(x2 + triangleSize, y2 - triangleSize);
			generalPath.closePath();

			double angleIfNeeded = node.getAngleIfNeeded();
			if (angleIfNeeded != 0) {
				double radians = Math.toRadians(angleIfNeeded);
				g2d.rotate(-radians, x2, y2);
				g2d.fill(generalPath);
				g2d.rotate(radians, x2, y2);
			} else {
				g2d.fill(generalPath);
			}

		}

		// 如果isShowBranchLabel()为true就在枝上显示branch label
		List<IMutation4Rec> mutations = node.getMutations();
		if (treeLayoutProperties.isShowBranchLabel() && mutations != null) {
			g2d.setColor(Color.black);
			int branchLabelIndex = treeLayoutProperties.getBranchLabelIndex();
			if (branchLabelIndex == 0) {
				g2d.setFont(treeLayoutProperties.getGlobalFont());

				StringBuilder stringBuilder = new StringBuilder();
				for (int i = 0; i < mutations.size(); i++) {
					stringBuilder.append("[").append(mutations.get(i).toString()).append("]");
				}
				String mutation = stringBuilder.toString();
				int stringWidth = g2d.getFontMetrics().stringWidth(mutation);
				int stringHeight = g2d.getFontMetrics().getHeight();
				int fontXPosition = (int) ((x1 + x2) / 2 - stringWidth / 2);
				int fontYPosition = (int) ((y1 + y2) / 2 - stringHeight / 2);
				g2d.drawString(mutation, fontXPosition, fontYPosition);

				if (treeLayoutProperties.isHighlightBackMuts()) {
					boolean ret = hasBackMutations(node, mutations, stringBuilder);
					if (ret) {
						g2d.setColor(new Color(255, 0, 0, 40));
						int yy = fontYPosition - stringHeight;
						g2d.fillRect(fontXPosition, yy, stringWidth, stringHeight);

						g2d.setColor(new Color(255, 0, 0, 100));
						g2d.drawString(stringBuilder.toString(), fontXPosition, yy);
					}
				}

			} else if (branchLabelIndex == 1) {
				// yudalang : 现实突变的bars
				int size = mutations.size();
				if (size > 0) {
					final int interval = 6;
					final int halfLeng = 3;
					int leng = size * (interval - 1);
					int startXPosition = (int) (0.5 * (x1 + x2 - leng));
					int yMiddlePosition = (int) (0.5 * (y1 + y2));
					int lowYPos = yMiddlePosition - halfLeng;
					int highYPos = yMiddlePosition + halfLeng;

					for (int i = 0; i < size; i++) {
						int xPos = startXPosition + i * interval;
						g2d.drawLine(xPos, lowYPos, xPos, highYPos);
					}
				}
			} else {
				// 显示一个branch length
				g2d.setFont(treeLayoutProperties.getGlobalFont());

				String mutation = doubleTransInteger(node.getLength());
				int stringWidth = g2d.getFontMetrics().stringWidth(mutation);
				int stringHeight = g2d.getFontMetrics().getHeight();
				int fontXPosition = (int) (0.5 * (x1 + x2) - 0.5 * stringWidth);
				int fontYPosition = (int) (0.5 * (y1 + y2) - 0.5 * stringHeight);
				g2d.drawString(mutation, fontXPosition, fontYPosition);
			}

			g2d.setColor(drawUnit.getLineColor());

		}

	}

	/**
	 * 
	 * 因为CGB2.0和CGB1.0 collapseProportyMaps的记录位置不同，故将此部分分离出来
	 * 
	 * @title getCollapseProporty
	 * @createdDate 2022-11-30 11:18
	 * @lastModifiedDate 2022-11-30 11:18
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return CollapseProperty
	 */
	protected CollapseProperty getCollapseProporty(GraphicsNode node) {
		Map<Integer, CollapseProperty> collapseProportyMaps = treeLayoutProperties.getCollapseProportyMaps();
		CollapseProperty collapseProperty = collapseProportyMaps.get(node.getID());
		return collapseProperty;
	}

	private String doubleTransInteger(double num) {
		if (num % 1.0 == 0) {
			return String.valueOf((long) num);
		}
		return String.valueOf(num);
	}

	private boolean hasBackMutations(GraphicsNode node, List<IMutation4Rec> a, StringBuilder stringBuilder) {
		stringBuilder.setLength(0);

		boolean ret = false;
		List<IMutation> allMutationsFromRoot = NodeMutationOperator
				.getAllMutationsFromRoot((GraphicsNode) node.getParent());
		int index = 0;
		for (IMutation iMutation : a) {
			boolean temp = false;
			for (IMutation mm : allMutationsFromRoot) {
				if (mm.getPosition() == iMutation.getPosition()) {
					temp = true;
					break;
				}

			}
			index++;

			if (temp) {
				ret = true;
				stringBuilder.append(index).append(',');
			}

		}

		if (ret) {
			stringBuilder.deleteCharAt(stringBuilder.length() - 1);
		}

		return ret;
	}

	protected void drawLeafCircle(Graphics2D g2d, GraphicsNode node, double x2, double y2) {
		TreeDrawUnit drawUnit = node.getDrawUnit();
		int circleRadius = drawUnit.getCircleRadius();

		// 处理折叠
		if (!node.getCollapse()) {
			DrawUtil.drawRoundClassifiedColor(g2d, (int) x2, (int) y2, circleRadius);
		}
	}

	/**
	 * 如果需要的话给叶子加上标签
	 * 
	 * @param g2d
	 * @param node
	 * @param x2
	 * @param y2
	 */
	protected void drawEachLeafNameGraphicsIfNeeded(Graphics2D g2d, GraphicsNode node, double x2, double y2) {

		TreeDrawUnit drawUnit = node.getDrawUnit();
		g2d.setColor(drawUnit.getLineColor());
		int circleRadius = drawUnit.getCircleRadius();
		drawLeafCircle(g2d, node, x2, y2);
		// 如果是外群，画外群的图片
		if (node.isOutgroup()) {
			double angleIfNeeded = node.getAngleIfNeeded();
			if (angleIfNeeded != 0) {
				double radians = Math.toRadians(angleIfNeeded);
				g2d.rotate(-radians, x2, y2);
				g2d.drawImage(treeLayoutProperties.getOutgroupImage(), (int) x2 + 5, (int) y2 - 22, null);// 图片高38像素
				g2d.rotate(radians, x2, y2);
			} else {
				g2d.drawImage(treeLayoutProperties.getOutgroupImage(), (int) x2 + 5, (int) y2 - 22, null);// 图片高38像素
			}
		}

		// 如果isShowLeaveLabel()为true就显示leave label
		// String drawString = node.getName();
		// 现在显示 accession number
		String drawString = node.getAccessionNumber();
		if (treeLayoutProperties.isShowLeaveLabel() && node.getChildCount() == 0 && drawString != null) {
			// 如果是叶子节点才画leave label
			g2d.setColor(Color.black);
			g2d.setFont(treeLayoutProperties.getGlobalFont());

			AnnotationsProperties annotationsProperties = phylogeneticTreePanel.getMainAnnotationsProperties();
			Map<Integer, Color> leafNameRenderMap = annotationsProperties.getLeafNameRenderMap();

			AnnotationsProperties4LinageType linageTypeAnnotationsProperties = phylogeneticTreePanel
					.getLinageTypeAnnotationsProperties();
			Map<Integer, Color> leafNameRenderMap2 = linageTypeAnnotationsProperties.getLeafNameRenderMap();

			FontMetrics fontMetrics = g2d.getFontMetrics();
			int height = fontMetrics.getAscent();
			double angleIfNeeded = node.getAngleIfNeeded();
			int xx = (int) (x2 + circleRadius + 4);
			int yy = (int) (y2 + 0.5 * height);

			if (angleIfNeeded != 0) {// 如果存在旋转角，就旋转
				double radians = Math.toRadians(angleIfNeeded);
				g2d.rotate(-radians, x2, y2);
				/**
				 * 如果是外群，因为要画图片，所以标签要画在图片下面
				 */
				if (node.isOutgroup()) {
					g2d.drawString(drawString, xx, yy + 17);
				} else {
					g2d.drawString(drawString, xx, yy);
				}
				Color color = leafNameRenderMap.get(node.getID());
				if (color != null) {
					int stringWidth = fontMetrics.stringWidth(drawString);
					g2d.setColor(color);
					g2d.fillRect(xx, yy - height, stringWidth, height);
				} else {
					color = leafNameRenderMap2.get(node.getID());
					if (color != null) {
						int stringWidth = fontMetrics.stringWidth(drawString);
						g2d.setColor(color);
						g2d.fillRect(xx, yy - height, stringWidth, height);
					}
				}

				g2d.rotate(radians, x2, y2);
			} else {
				if (node.isOutgroup()) {
					g2d.drawString(drawString, xx, yy + 17);
				} else {
					g2d.drawString(drawString, xx, yy);
				}
				Color color = leafNameRenderMap.get(node.getID());
				if (color != null) {
					int stringWidth = fontMetrics.stringWidth(drawString);
					g2d.setColor(color);
					g2d.fillRect(xx, yy - height, stringWidth, height);
				} else {
					color = leafNameRenderMap2.get(node.getID());
					if (color != null) {
						int stringWidth = fontMetrics.stringWidth(drawString);
						g2d.setColor(color);
						g2d.fillRect(xx, yy - height, stringWidth, height);
					}
				}

			}
		}

	}

	private void drawScaleBar(Graphics2D g2d, ScaleBarProperty scaleBarProperty, double ratio) {
		g2d.setStroke(new BasicStroke(2.0f));
		g2d.setColor(Color.black);

		double SHOW_LENGTH = adjOneUnitBranchLength * ratio;

		if (SHOW_LENGTH == 0) {
			SHOW_LENGTH = 80;
		}
		int xAxis = (int) scaleBarProperty.getxLocation();
		int yAxis = (int) scaleBarProperty.getyLocation();

		g2d.drawLine(xAxis, yAxis, xAxis, yAxis + 4);
		g2d.drawLine(xAxis, yAxis + 2, (int) (xAxis + SHOW_LENGTH), yAxis + 2);
		g2d.drawLine((int) (xAxis + SHOW_LENGTH), yAxis, (int) (xAxis + SHOW_LENGTH), yAxis + 4);
		scaleBarProperty.setFont(treeLayoutProperties.getAxisFont());
		g2d.setFont(scaleBarProperty.getFont());
		String displayedStr = null;

		int intAdjOneUnitBranchLength = (int) adjOneUnitBranchLength;
		if (adjOneUnitBranchLength - intAdjOneUnitBranchLength == 0) {
			displayedStr = intAdjOneUnitBranchLength + "";

			BranchLengthType branchLengthType = getBranchLengthType();
			if (branchLengthType == BranchLengthType.REAL_TIME) {
				displayedStr = intAdjOneUnitBranchLength + " Day";
			} else {
				displayedStr = intAdjOneUnitBranchLength + "";
			}
		} else {
			displayedStr = adjOneUnitBranchLength + "";
		}

		int strX = (int) (xAxis + SHOW_LENGTH / 2.0 - 0.5 * g2d.getFontMetrics().stringWidth(displayedStr));

		g2d.drawString(displayedStr, strX, yAxis - 5);
	}

	public void setShowLeafLabel(boolean selected) {
		if (selected) {
			int stringWidth = getMaxLengthLeafNameWidthAccording2CurrentGlobalFont();
			rightHorizontalBlank = defaultRightHorizontalBlank + stringWidth;
		} else {
			rightHorizontalBlank = defaultRightHorizontalBlank;
		}

	}

	/**
	 * 
	 * <p>
	 * Title: paintGraphics
	 * </p>
	 * <p>
	 * Description: 这里的抽象类，提供一个基础的实现，绘制的时候会有开头与结尾有一些公共的绘制流程。
	 * </p>
	 * 
	 * @param g2d
	 * @see egps.module.ncov.model.tree.ITreeLayout#paintGraphics(java.awt.Graphics2D)
	 *
	 */
	@Override
	public void paintGraphics(Graphics2D g2d) {

		drawScaleBar(g2d);
		specificTreeDrawingProcess(g2d);
		firstRecursiveDraw(g2d, rootNode);
		lastRecursiveDraw(g2d, rootNode);
		// yjn:选中节点的绘制得放在第三次遍历中得进行，否则会被点绘制覆盖一些
		recursiveDrawSelectedNode(g2d, rootNode);
		commonTailInDrawingProcess(g2d);

	}

	/**
	 * 
	 * 每个子类只需要绘制公共需要绘制的东西。
	 * 
	 * @title treeDrawingProcess
	 * @createdDate 2020-11-05 21:13
	 * @lastModifiedDate 2020-11-05 21:13
	 * @author yudalang
	 * @param g2d
	 * 
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected abstract void specificTreeDrawingProcess(Graphics2D g2d);

	/**
	 * 20220915 yjn:这个方法里只进行叶子节点的线的绘制。叶子节点的点的绘制为方法drawEachLeafNameGraphicsIfNeeded()
	 */
	protected abstract void leafLineDrawingProcess(Graphics2D g2d, GraphicsNode node);

	protected abstract void rootDrawingProcess(Graphics2D g2d, GraphicsNode node);

	protected abstract void innerNodeDrawingProcess(Graphics2D g2d, GraphicsNode node);

	/**
	 * 递归的画每个节点，从而画树
	 * 
	 * @param g2D
	 * @param node
	 */
	private void firstRecursiveDraw(Graphics2D g2d, GraphicsNode node) {
		TreeDrawUnit drawUnit = node.getDrawUnit();

		NodeType nodeType = TreeDecideUtil.decideNodeType(node, rootNode);
		switch (nodeType) {
		case LEAF:
			boolean shouldDraw = false;
			if (drawUnit.isCollapse()) {
				shouldDraw = true;
			} else {
				// Draw the node if node not hide!
				shouldDraw = !node.hideNode();
			}
			if (shouldDraw) {
				// 这里先只画叶子节点的线，叶子节点的点再lastRecursiveDraw()里绘制，以防止后绘制的节点的线覆盖先绘制节点的点
				leafLineDrawingProcess(g2d, node);
			}
			break;
		default:
			if (nodeType == NodeType.ROOT) {
				rootDrawingProcess(g2d, node);
			} else {
				shouldDraw = false;
				if (drawUnit.isCollapse()) {
					shouldDraw = true;
				} else {
					// Draw the node if node not hide!
					shouldDraw = !node.hideNode();
				}
				if (shouldDraw) {
					innerNodeDrawingProcess(g2d, node);
				}
			}

			for (int i = 0; i < node.getChildCount(); i++) {
				firstRecursiveDraw(g2d, (GraphicsNode) node.getChildAt(i));
			}
			break;
		}
	}

	protected TracningPaintingProperty configurateTracingShape(GraphicsNode node, Color color) {

		TracningPaintingProperty tracningPaintingProperty = new TracningPaintingProperty();
		GeneralPath generalPath = new GeneralPath();

		double xSelf = node.getXSelf();
		double ySelf = node.getYSelf();

		TreeDrawUnit drawUnit = node.getDrawUnit();

		generalPath.moveTo(xSelf, ySelf);

		drawUnit.setNodeSelected(true);

		GraphicsNode tempNode = node;
		while (tempNode.getParentCount() > 0) {
			generalPath.lineTo(tempNode.getXParent(), tempNode.getYParent());
			tempNode = (GraphicsNode) tempNode.getParent();
			generalPath.lineTo(tempNode.getXSelf(), tempNode.getYSelf());
		}

		tracningPaintingProperty.path = generalPath;
		tracningPaintingProperty.pointOfNode = new Point2D.Double(node.getXSelf(), node.getYSelf());
		tracningPaintingProperty.fillColor = color;

		return tracningPaintingProperty;
	}

	/**
	 * 画顶上显示样本量的title 现在移到底部了，一个数据说明
	 * 
	 * @param g2d
	 */
	public void drawFixedTitle(Graphics2D g2d, int width, int height) {
		if (!is4AnnotationDialog && treeLayoutProperties.isShowTitle()) {
			g2d.setColor(new Color(255, 235, 205, 200));
			int threeDRectHeight = 30;

			g2d.fill3DRect(0, (int) (height - threeDRectHeight), (int) width, threeDRectHeight, true);

			Font titleFont = treeLayoutProperties.getTitleFont();
			g2d.setFont(titleFont);
			g2d.setColor(Color.darkGray);
			String lineOne = "Data powered by National Genomics Data Center, China. ";

			DecimalFormat df = SarsCov2ViewerController.HUMAN_DECIMAL_INTEGER_FORMAT;
//			int size = TreePropertyCalculator.getLeavesWithoutOutgroup(rootNode).size();
//			int size = treeLayoutProperties.getLeaves().size();
//			System.out.println(size);
			String treeInfor = df.format(numOfLeavesWithoutOutgroup) + " high-quality genomes sampled between "
					+ earliestDateString + " and " + laterestDateString + ". Updated on "
					+ treeLayoutProperties.getUpdateDateString() + ".";

			String drawString = lineOne + treeInfor;
			FontMetrics fontMetrics = g2d.getFontMetrics();

			int startXAxis = (int) (0.5 * width - 0.5 * fontMetrics.stringWidth(drawString));
			g2d.drawString(drawString, startXAxis,
					(int) (height - 0.5 * threeDRectHeight + 0.5 * fontMetrics.getHeight() - 3));

		}
	}

	/**
	 * Now drawing the annotation and lineage tracing highlight!
	 * 
	 * @param g2d
	 */
	private void commonTailInDrawingProcess(Graphics2D g2d) {

		if (isShowAnnotation) {
			AnnotationsProperties annotationsProperties = phylogeneticTreePanel.getMainAnnotationsProperties();

			List<DrawPropInternalNode2LeafAnno> internalNode2LeafAnnos = annotationsProperties
					.getInternalNode2LeafAnnos();
			for (DrawPropInternalNode2LeafAnno tt : internalNode2LeafAnnos) {
				if (tt.shouldConfigurateAndPaint()) {
					tt.drawAnnotation(g2d);
				}
			}

			List<DrawPropOutterSidewardAnno> outterSidewardAnnos = annotationsProperties.getOutterSidewardAnnos();
			for (DrawPropOutterSidewardAnno tt : outterSidewardAnnos) {
				if (tt.shouldConfigurateAndPaint()) {
					tt.drawAnnotation(g2d);
				}
			}
			List<DrawPropInternalNodeInsituAnno> internalNode2LeafInsituAnnos = annotationsProperties
					.getInternalNode2LeafInsituAnnos();
			for (DrawPropInternalNodeInsituAnno tt : internalNode2LeafInsituAnnos) {
				if (tt.shouldConfigurateAndPaint()) {
					tt.drawAnnotation(g2d);
				}
			}
		}

		if (isShowAnnotation) {
			AnnotationsProperties4LinageType linageTypeAnnotationsProperties = phylogeneticTreePanel
					.getLinageTypeAnnotationsProperties();
			// In-situ annotations
			List<DrawPropInternalNodeInsituAnno> linageTypeinternalNode2LeafInsituAnnos = linageTypeAnnotationsProperties
					.getInternalNode2LeafInsituAnnos();
			for (DrawPropInternalNodeInsituAnno tt : linageTypeinternalNode2LeafInsituAnnos) {
				tt.drawAnnotation(g2d);
			}
			// Side ward annotation
			List<DrawPropOutterSidewardAnno4LinageType> outterSidewardAnnos = linageTypeAnnotationsProperties
					.getOutterSidewardAnnos();
			for (DrawPropOutterSidewardAnno4LinageType tt : outterSidewardAnnos) {
				tt.drawAnnotation(g2d);
			}
			// node2leaf annotation
			List<DrawPropOutterSidewardAnno4LinageType> internalNode2leafAnno4LinageTypes = linageTypeAnnotationsProperties
					.getInternalNode2leafAnno4LinageTypes();
			for (DrawPropOutterSidewardAnno4LinageType tt : internalNode2leafAnno4LinageTypes) {
				tt.drawAnnotation(g2d);
			}

			g2d.setStroke(new BasicStroke(1f));
			g2d.setFont(annotationFont);
			Map<String, Color> categ2colorMap = linageTypeAnnotationsProperties.getCateg2colorMap();
			if (linageTypeAnnotationsProperties.getLeafNameRenderMap().size() > 0 && categ2colorMap.size() > 0) {
				List<TwoTuple<String, Color>> list = new ArrayList<TwoTuple<String, Color>>();

				for (Entry<String, Color> entry : categ2colorMap.entrySet()) {
					list.add(new TwoTuple<String, Color>(entry.getKey(), entry.getValue()));
				}
				DrawUtil.drawLegend4Annotations(currentWidth, currentHeight, list, g2d);
			}
			// 这两者应该互斥
			Map<String, SidewardNodeAnnotation> categlory2SidewardNodeAnnotation = linageTypeAnnotationsProperties
					.getCateglory2SidewardNodeAnnotation();
			if (categlory2SidewardNodeAnnotation.size() > 0) {
				List<TwoTuple<String, Color>> list = new ArrayList<TwoTuple<String, Color>>();
				for (Entry<String, SidewardNodeAnnotation> entry : categlory2SidewardNodeAnnotation.entrySet()) {
					SidewardNodeAnnotation value = entry.getValue();
					Color lineColor = value.getLineColor();
					list.add(new TwoTuple<String, Color>(entry.getKey(), lineColor));
				}
				DrawUtil.drawLegend4Annotations(currentWidth, currentHeight, list, g2d);
			}

		}

		// highlight lineages

		if (!tracingPaintingShapes.isEmpty()) {
			BasicStroke basicStroke = new BasicStroke(2f);
			g2d.setStroke(basicStroke);

			for (TracningPaintingProperty bs : tracingPaintingShapes) {
				g2d.setColor(bs.fillColor);
				g2d.draw(bs.path);

				int circleRadicus = DrawUtil.size;
				Double double1 = new Ellipse2D.Double(bs.pointOfNode.x - circleRadicus,
						bs.pointOfNode.y - circleRadicus, 2 * circleRadicus, 2 * circleRadicus);
				g2d.fill(double1);

//				g2d.setColor(Color.black);
//				g2d.draw(double1);

			}
		}

	}

	private void lastRecursiveDraw(Graphics2D g2d, GraphicsNode node) {
		NodeType nodeType = TreeDecideUtil.decideNodeType(node, rootNode);

		if (nodeType == NodeType.LEAF) {
			if (!node.hideNode()) {
				drawEachLeafNameGraphicsIfNeeded(g2d, node, node.getXSelf(), node.getYSelf());
			}

			// 这里要return掉，不然collapse掉的点还会递归下去。collpase后用NodeType判定会判定为LEAF
			return;
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			lastRecursiveDraw(g2d, (GraphicsNode) node.getChildAt(i));
		}

	}

	private void recursiveDrawSelectedNode(Graphics2D g2d, GraphicsNode node) {

		double x1 = node.getXParent();
		double y1 = node.getYParent();

		double x2 = node.getXSelf();
		double y2 = node.getYSelf();

		TreeDrawUnit drawUnit = node.getDrawUnit();

		if (drawUnit.isBranchSelected()) {
			paintSelectedRectangularSignatureDashLine(g2d, x1, y1);
			paintSelectedRectangularSignatureDashLine(g2d, x2, y2);
		}

		if (drawUnit.isNodeSelected()) {
			DrawUtil.paintSelectedRectangularSignatureSolidLine(g2d, x2, y2);
		}

		NodeType nodeType = TreeDecideUtil.decideNodeType(node, rootNode);

		if (nodeType == NodeType.LEAF) {
			// collpase后用NodeType判定会判定为LEAF。这里要return掉，这样collapse掉的内节点不会递归下去。
			return;
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			recursiveDrawSelectedNode(g2d, (GraphicsNode) node.getChildAt(i));
		}

	}
}
