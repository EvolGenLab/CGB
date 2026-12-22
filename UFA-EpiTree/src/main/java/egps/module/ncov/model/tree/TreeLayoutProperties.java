package egps.module.ncov.model.tree;

import java.awt.Font;
import java.awt.Image;
import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.CellRendererPane;

import org.apache.commons.lang3.tuple.Pair;

import egps.common.util.EGPSUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.mutationfreq.MarginDateResult;
import egps.module.ncov.dialog.TreePopupMenu;
import egps.module.ncov.enums.BranchLengthType;
import egps.module.ncov.enums.NodeType;
import egps.module.ncov.enums.TreeLayout;
import egps.module.ncov.gui.tree.layout.TreeDecideUtil;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.readonlydata.BasicNeedDataObtainer;

/**
 * 存放树的相关信息
 *
 */
public class TreeLayoutProperties {

	public static final String OUTGROUP_NAME_PREFIX = NeededResource4SARSCov2.OUTGROUP_PREFIX;
	public static final double MAIN_VIRUS_ROOT_PERCENTIGE = 0.01;

	protected final SarsCov2ViewerController controller;

	protected LocalDate earliestDateString;

	protected GraphicsNode currentRoot;

	protected Map<Integer, CollapseProperty> collapseProportyMaps;
	/**
	 * 这里存储的是： key : Node name value : number of leaves 直接是它的子节点！
	 */
	protected Map<Integer, Integer> node2numOfLeavesMap;

	private List<GraphicsNode> selectedNodes = new LinkedList<>();
	protected List<GraphicsNode> leavesNodes;

	private HighlightProperties highlightProperties = new HighlightProperties();

	private DecimalFormat deciFor = new DecimalFormat("0.000000");

	public static double WIDTH_COMPRESS_FACTOR = 0.3;
	public static double HEIGHT_COMPRESS_FACTOR = 0.5;

	/**
	 * 这个是绘制底部坐标轴用的
	 */
	private final double[] divergencesIntervalValues = { 0.0002, 0.0005, 0.001, 0.002, 0.005, 0.01 };

	// Painting proporties!
	private int slopeLayoutRotationDeg = 0;
	private int radicalLayoutRotationDeg = 0;

	private boolean showScaleBar = false;
	private boolean showRoot = false;
	private double rootTipLength = 10;

	protected String outgroupProperty;
	private boolean showOutgroup = true;

	private String updateDateString = "2020/11/16";

	private boolean showBranchLabel = false;
	/**
	 * yudalang: 0 is Mutation 1 is the vertical line 2 is the branch length
	 */
	private int branchLabelIndex = 0;
	private boolean showLeaveLabel = false;
	private boolean showTitle = true;
	private boolean showAxisBar = true;

	private TreeLayout myLayout = TreeLayout.RECT_CLADO_ALIGNED_LEFT;

	private RectangularLayoutProperty rectangularLayoutPropertiy = new RectangularLayoutProperty();
	private CircularLayoutProperty circularLayoutPropertiy = new CircularLayoutProperty();
	private SprialLayoutProperty sprialLayoutPropertiy = new SprialLayoutProperty();
	private SlopeLayoutProperty slopeLayoutProperety = new SlopeLayoutProperty();

	// Render utils
	private CellRendererPane leafLabelRendererPane = null;

	private TreePopupMenu treePopupMenu;

	private Font globalFont = SarsCov2ViewerController.getGlobalFont().deriveFont(12f);
	private Font titleFont = new Font("Microsoft YaHei UI", Font.PLAIN, 14);
	private Font axisFont = SarsCov2ViewerController.getGlobalFont().deriveFont(10f);

	private MarginDateResult leavesMarginDate;

	private final Image image;

	private boolean isAddRecFinish = false;
	private boolean highlightBackMuts = false;

	protected Logger global = Logger.getLogger(TreeLayoutProperties.class.getName());

	
	public TreeLayoutProperties(SarsCov2ViewerController controller) {
		this.controller = controller;
		image = new BasicNeedDataObtainer().getOutgroupImage();
		
	}
	public TreeLayoutProperties(SarsCov2ViewerController controller, GraphicsNode roots) throws Exception {

		this(controller);
		
		this.leavesNodes = new ArrayList<GraphicsNode>();
		this.collapseProportyMaps = new HashMap<Integer, CollapseProperty>(8);

		global.log(Level.CONFIG, "Start to initializeOutgroupInformation(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		
		Pair<GraphicsNode, String> initializeOutgroupInformation = OutgroupOperator.initializeOutgroupInformation(roots);
		currentRoot = initializeOutgroupInformation.getLeft();
		String str = initializeOutgroupInformation.getRight();
		
		this.outgroupProperty = str;
		this.earliestDateString = currentRoot.getLocalDate();

		controller.setBranchLengthTimeWorkCode(currentRoot);
		currentRoot = OutgroupOperator.dealWithOutgroup(true, outgroupProperty, currentRoot);

		// yudalang20211101: 现在不需要打重组标签,在计算突变速率的时候才打重组标签。
//		if (SarsCov2MainFrame.isDev) {
//			if (NeededResource4SARSCov2.calculateRecombinationFlag) {
//				addRecTag();
//			}
//		} else {
//			// 不是开发的话，一定要打重组标签
//			addRecTag();
//		}

		initializeRoot();
		controller.independentThreadLoadingProcudure();

		global.log(Level.CONFIG, "Start to setOriginalRoot(), memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());
		controller.setOriginalRoot(currentRoot);
		global.log(Level.CONFIG, "Finish to setOriginalRoot(), memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		controller.setEarliestAndLatestDatesTwoTuple(earliestDateString, getLeavesMarginDate().getLatestDate());

	}

	

	public void clearCollapseProproties() {
		initializeRoot();
		this.collapseProportyMaps = new HashMap<Integer, CollapseProperty>(8);
	}

	/**
	 * 一个重要的新的方法！
	 */
	public void resetNewRootNode(GraphicsNode newRoot) {
		currentRoot = newRoot;
		initializeRoot();
	}

	/**
	 * 现在需要调用这个方法的情况：0427 1. 这个对象被New出来的时候！ 2. 当有节点被 collapse的时候！
	 */
	public void initializeRoot() {
		leavesNodes.clear();

		if (node2numOfLeavesMap != null) {
			node2numOfLeavesMap.clear();
		}

		recursive2initializeParameters(currentRoot);
		EvolNodeUtil.initializeSize(currentRoot);
	}

	/**
	 * 给每个节点的每个突变添加重组标签
	 */
//	protected void addRecTag() {
//		new Thread(new Runnable() {
//			public void run() {
//				TreePropertyCalculator.addRecTag(currentRoot);
//				isAddRecFinish = true;
//			}
//		}).start();
//	}

	public boolean isAddRecFinish() {
		return isAddRecFinish;
	}

	public void setAddRecFinish(boolean isAddRecFinish) {
		this.isAddRecFinish = isAddRecFinish;
	}

	/**
	 * 这个是很长的遍历节点函数，包含了如下功能！第一次载入数据会被调用！ 1. set Depth 属性 2. 把叶子节点加入到全局变量中，供后面快捷调用！
	 * 3. 为每个Node初始化 TreeDrawUnit
	 * 
	 * @param root
	 */
	protected void recursive2initializeParameters(GraphicsNode root) {

		NodeType decideNodeType = TreeDecideUtil.decideNodeType(root, currentRoot);

		switch (decideNodeType) {
		case LEAF:
			leavesNodes.add(root);
			root.setDepth(0);
			break;
		default:

			int childCount = root.getChildCount();
			for (int i = 0; i < childCount; i++) {
				GraphicsNode child = (GraphicsNode) root.getChildAt(i);
				recursive2initializeParameters(child);
			}
			root.setDepth(getCurrNodeDepth(root));
			break;
		}
	}

	private int getCurrNodeDepth(GraphicsNode curr) {
		int count = curr.getChildCount();
		int max = -1;
		for (int i = 0; i < count; i++) {
			int tt = ((GraphicsNode) curr.getChildAt(i)).getDepth() + 1;
			if (tt > max) {
				max = tt;
			}
		}
		return max;
	}

	/**
	 * 内节点的纵坐标取子节点的纵坐标的平均.
	 * 这里的base有可能是角度！
	 * 
	 * 
	 * @param input the parent node
	 * @return the average number of base Y!
	 */
	public double averageValueOfChildrenForParent(GraphicsNode base) {
		double sum = 0.0;
		int size = base.getChildCount();
		for (int i = 0; i < size; i++) {
			sum += base.getChildAt(i).getDoubleVariable();
		}
		return sum / size;
	}

	public Font getDefaultLeafFont() {
		return new Font("Arial", Font.PLAIN, 12);
	}

	public GraphicsNode getRoot() {
		return currentRoot;
	}

	/**
	 * <pre>
	 * 也就是root的深度加一！
	 * 例如：
	 *    |---Leaf1
	 * ---|（root）
	 *    |---Leaf2
	 *    
	 * 那么这个函数返回2!
	 * </pre>
	 * 
	 * @return 最大深度加1
	 */
	public double getMaxDepthPlusOne() {
		return currentRoot.getDepth() + 1.0;
	}

	public DecimalFormat getDeciFor() {
		return deciFor;
	}

	public BigDecimal getEfficientDigits(double a, int num) {
		BigDecimal b = new BigDecimal(String.valueOf(a));
		BigDecimal divisor = BigDecimal.ONE;
		MathContext mc = new MathContext(num);
		return b.divide(divisor, mc);
	}

	public void setDeciFor(DecimalFormat deciFor) {
		this.deciFor = deciFor;
	}

	public Map<Integer, Integer> getNode2numOfLeavesMap() {

		if (node2numOfLeavesMap == null) {
			this.node2numOfLeavesMap = new HashMap<Integer, Integer>();
		}
		return node2numOfLeavesMap;
	}

	public TreeLayout getMyLayout() {
		return myLayout;
	}

	public void setMyLayout(TreeLayout myLayout) {
		this.myLayout = myLayout;
	}

	public List<GraphicsNode> getLeaves() {
		return leavesNodes;
	}

	public CellRendererPane getLeafLabelPan() {
		if (leafLabelRendererPane == null) {
			this.leafLabelRendererPane = new CellRendererPane();
		}
		return leafLabelRendererPane;
	}

	public boolean isShowRoot() {
		return showRoot;
	}

	public void setShowRoot(boolean showRoot) {
		this.showRoot = showRoot;
	}

	/**
	 * 很多时候需要得到一个内节点对应的叶子节点数！这个方法可以缓存！ 它要被多次调用！
	 */
	public final int getOrCalculateLeafNumOfNode(GraphicsNode node) {
		int id = node.getID();
		Integer numOfLeafs = getNode2numOfLeavesMap().get(id);
		if (numOfLeafs == null) {
			int leafNum = TreePropertyCalculator.getLeafNumber(node);
			getNode2numOfLeavesMap().put(id, leafNum);
			return leafNum;
		} else {
			return numOfLeafs;
		}

	}

	public double getRootTipLength() {
		return rootTipLength;
	}

	public void setRootTipLength(double rootTipLength) {
		this.rootTipLength = rootTipLength;
	}

	public RectangularLayoutProperty getRectangularLayoutPropertiy() {
		return rectangularLayoutPropertiy;
	}

	public CircularLayoutProperty getCircularLayoutPropertiy() {
		return circularLayoutPropertiy;
	}

	public SprialLayoutProperty getSprialLayoutPropertiy() {
		return sprialLayoutPropertiy;
	}

	public SlopeLayoutProperty getSlopeLayoutProperety() {
		return slopeLayoutProperety;
	}

	public void setShowOutgroup(boolean showOutgroup) {
		this.showOutgroup = showOutgroup;
	}

	public boolean isShowOutgroup() {
		return showOutgroup;
	}

	public String getOutgroupProperty() {
		return outgroupProperty;
	}

	public List<GraphicsNode> getSelectedNodes() {
		return selectedNodes;
	}

	public boolean isShowBranchLabel() {
		return showBranchLabel;
	}

	public void setShowBranchLabel(boolean showBranchLabel, boolean highlightBackMuts, int index) {
		this.showBranchLabel = showBranchLabel;
		this.highlightBackMuts = highlightBackMuts;
		this.branchLabelIndex = index;
	}

	public int getBranchLabelIndex() {
		return branchLabelIndex;
	}

	public TreePopupMenu getTreePopupMenu() {
		return treePopupMenu;
	}

	public void setTreePopupMenu(TreePopupMenu leafLabelPopupMenu) {
		this.treePopupMenu = leafLabelPopupMenu;
	}

	public Map<Integer, CollapseProperty> getCollapseProportyMaps() {
		return collapseProportyMaps;
	}

	public boolean isShowLeaveLabel() {
		return showLeaveLabel;
	}

	public void setShowLeaveLabel(boolean showLeaveLabel) {
		this.showLeaveLabel = showLeaveLabel;
	}

	/**
	 * Include internal node!
	 * 
	 * @return
	 */
	public LocalDate getEarliestDateString() {
		return earliestDateString;
	}

	public LocalDate getEarliestLeafDate() {
		return getLeavesMarginDate().getEarliestDate();
	}

	public LocalDate getLatestLeafDate() {
		return getLeavesMarginDate().getLatestDate();
	}

	public Map<Integer, LocalDate> getLeafID2DateMap() {
		return getLeavesMarginDate().getLeafID2DateMap();
	}

	public List<GraphicsNode> getLeavesWithoutOutgroup() {
		return getLeavesMarginDate().getLeavesWithoutOutgroup();
	}

	public void setGlobalFont(Font font) {
		this.globalFont = font;
	}

	public Font getGlobalFont() {
		return globalFont;
	}

	public void setTitleFont(Font font) {
		titleFont = font;
	}

	public Font getTitleFont() {
		return titleFont;
	}

	public void setAxisFont(Font font) {
		axisFont = font;
	}

	public Font getAxisFont() {
		return axisFont;
	}

	/**
	 * 全局性的显示要不要画，这是由 控制面板传过来的指令。 每个layout内在有控制的，phlogram是要画的
	 * 
	 * @return the showScaleBar
	 */
	public boolean isShowScaleBar() {
		return showScaleBar;
	}

	/**
	 * @param showScaleBar the showScaleBar to set
	 */
	public void setShowScaleBar(boolean showScaleBar) {
		this.showScaleBar = showScaleBar;
	}

	/**
	 * 全局性的显示要不要画，这是由 控制面板传过来的指令。 每个layout内在有控制的，phlogram是要画的
	 * 
	 * @return the showAxisBar
	 */
	public boolean isShowAxisBar() {
		return showAxisBar;
	}

	/**
	 * @param showAxisBar the AxisBar to set
	 */
	public void setShowAxisBar(boolean showAxisBar) {
		this.showAxisBar = showAxisBar;
	}

	public boolean isShowTitle() {
		return showTitle;
	}

	public void setShowTitle(boolean b) {
		this.showTitle = b;
	}

	public double[] getDivergencesIntervalValues() {
		return divergencesIntervalValues;
	}

	public MarginDateResult getLeavesMarginDate() {
		if (leavesMarginDate == null) {
			leavesMarginDate = TreePropertyCalculator.getLeavesMarginDate(controller.getOriginalRootNode());
		}
		return leavesMarginDate;
	}

	/**
	 * @return the slopeLayoutRotationDeg
	 */
	public int getSlopeLayoutRotationDeg() {
		return slopeLayoutRotationDeg;
	}

	/**
	 * @param slopeLayoutRotationDeg the slopeLayoutRotationDeg to set
	 */
	public void setSlopeLayoutRotationDeg(int slopeLayoutRotationDeg) {
		this.slopeLayoutRotationDeg = slopeLayoutRotationDeg;
	}

	/**
	 * @return the radicalLayoutRotationDeg
	 */
	public int getRadicalLayoutRotationDeg() {
		return radicalLayoutRotationDeg;
	}

	/**
	 * @param radicalLayoutRotationDeg the radicalLayoutRotationDeg to set
	 */
	public void setRadicalLayoutRotationDeg(int radicalLayoutRotationDeg) {
		this.radicalLayoutRotationDeg = radicalLayoutRotationDeg;
	}

	public Image getOutgroupImage() {
		return image;
	}

	public HighlightProperties getHighlightProperties() {
		return highlightProperties;
	}

	public String getUpdateDateString() {
		return updateDateString;
	}

	public void setUpdateDateString(String updateDateString) {
		this.updateDateString = updateDateString;
	}

	public boolean isHighlightBackMuts() {
		return highlightBackMuts;
	}

	public void recover2defaultFont() {
		globalFont = SarsCov2ViewerController.getGlobalFont().deriveFont(5f);
		titleFont = new Font("Microsoft YaHei UI", Font.PLAIN, 14);
		axisFont = SarsCov2ViewerController.getGlobalFont().deriveFont(10f);
	}
}
