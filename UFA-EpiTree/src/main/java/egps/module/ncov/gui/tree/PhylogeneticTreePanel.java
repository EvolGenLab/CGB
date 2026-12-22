package egps.module.ncov.gui.tree;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Point;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.TreeLayout;
import egps.module.ncov.gui.tree.control.LeftTreeLayoutPanel;
import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.module.ncov.gui.tree.layout.circular.CircularCladoAligned;
import egps.module.ncov.gui.tree.layout.circular.CircularCladoEqual;
import egps.module.ncov.gui.tree.layout.circular.CircularPhylo;
import egps.module.ncov.gui.tree.layout.circular.CircularPhyloAlign2Tip;
import egps.module.ncov.gui.tree.layout.circular.InnerCircularCladoAligned;
import egps.module.ncov.gui.tree.layout.radial.RadialCladoLayout;
import egps.module.ncov.gui.tree.layout.radial.RadialPhyloLayout;
import egps.module.ncov.gui.tree.layout.rectangular.RectCladoAlign2tip;
import egps.module.ncov.gui.tree.layout.rectangular.RectCladoEqual;
import egps.module.ncov.gui.tree.layout.rectangular.RectPhyloAlign2Tip;
import egps.module.ncov.gui.tree.layout.rectangular.RectPhyloLayout;
import egps.module.ncov.gui.tree.layout.slope.SlopeCladoAlignedLeft;
import egps.module.ncov.gui.tree.layout.spiral.SpiralCladoAlignedWithBeta;
import egps.module.ncov.gui.tree.layout.spiral.SpiralPhyloWithAlpha;
import egps.module.ncov.gui.tree.layout.spiral.SpiralPhyloWithBeta;
import egps.module.ncov.gui.tree.layout.spiral.SprialCladoAlignedWithAlpha;
import egps.module.ncov.listener.tree.TreeListener;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.AnnotationsProperties4LinageType;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.ScaleBarProperty;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.plugin.unified.SarsCov2MainFrame;

/**
 * This class is the "Phylogenetic Tree" tab.
 */
@SuppressWarnings("serial")
public class PhylogeneticTreePanel extends JPanel {

	protected SarsCov2ViewerController controller;

	private int currentHeight;
	private int currentWidth;

	private JScrollPane jScrollPane;
	protected PaintingPanel leftPaintingPanel;
	protected BaseLayout currLayout;

	/**
	 * 在 PhylogeneticTreePanel有一个是否显示scaleBar的属性。那个是控制全局是否显示scale bar的。
	 */
	private final ScaleBarProperty scaleBarProperty = new ScaleBarProperty();

	private AnnotationsProperties mainAnnotationsProperties;
	private AnnotationsProperties4LinageType linageTypeAnnotationsProperties;

	protected TreeListener treeListener;
	protected GraphicsNode rootNode;

	private boolean isGlobalPhylogeneticTreePanel = false;
	private boolean is4annotationDialog = false;

	private static Lock lock = new ReentrantLock();

	/**
	 * 这个变量用来指示进化树面板中的进化树是否可以绘制，可能会被派生类使用 现在CGB1.0没有使用。
	 */
	private volatile boolean paintingAvailableIndicator = true;

	public PhylogeneticTreePanel(SarsCov2ViewerController controller, GraphicsNode node,
			AnnotationsProperties4LinageType linageTypeAnnotationsProperties,
			AnnotationsProperties mainAnnotationsProperties) {
		setLayout(new BorderLayout());

		this.rootNode = node;
		this.controller = controller;
		leftPaintingPanel = new PaintingPanel();

		jScrollPane = new JScrollPane(leftPaintingPanel);

		jScrollPane.setBackground(Color.white);
		jScrollPane.getHorizontalScrollBar().addAdjustmentListener(e -> {
			refreshViewPort();
		});
		jScrollPane.getVerticalScrollBar().addAdjustmentListener(e -> {
			refreshViewPort();
		});

		leftPaintingPanel.setAutoscrolls(true);
		add(jScrollPane, BorderLayout.CENTER);

		initializeTreeListener();

		leftPaintingPanel.setBackground(Color.white);
		leftPaintingPanel.requestFocus();

		if (linageTypeAnnotationsProperties == null) {
			this.linageTypeAnnotationsProperties = new AnnotationsProperties4LinageType();
		} else {
			this.linageTypeAnnotationsProperties = linageTypeAnnotationsProperties;
		}

		if (mainAnnotationsProperties == null) {
			this.mainAnnotationsProperties = new AnnotationsProperties();
		} else {
			this.mainAnnotationsProperties = mainAnnotationsProperties;
		}

	}

	protected void initializeTreeListener() {
		treeListener = new TreeListener(controller, rootNode, this);
		leftPaintingPanel.addMouseMotionListener(treeListener);
		leftPaintingPanel.addMouseListener(treeListener);
		leftPaintingPanel.addMouseWheelListener(treeListener);
		leftPaintingPanel.addKeyListener(treeListener);
	}

	@Override
	public void paint(Graphics g) {

		/**
		 * 为什么这里是缩小才会重新计算呢？
		 * 
		 * 因为如果改成放大或者缩小都计算的话，那么1)查看tool tip时候，2)鼠标右击的时候 都是重新refresh，所以先只是放大！
		 */
		if (currentHeight != 0) {
			if (currentHeight < getHeight() || currentWidth < getWidth()) {
				updatePhylogeneticTreePanel4fitFrame();
			}
		}

		super.paint(g);

	}

	public void refreshViewPort() {
		jScrollPane.updateUI();

	}

	public void updatePhylogeneticTreePanel4fitFrame() {

		LeftTreeLayoutPanel treeLayoutPanel = controller.getTreeLayoutPanel();
		treeLayoutPanel.resetZoomInAndOut2zero();

		currentWidth = getWidth();
		currentHeight = getHeight();
		// 防止面板收起来产生非正值。比如树面板完全收起来时高度是-45。
		if (currentWidth <= currLayout.getHorizontalBlank()) {
			// 因为程序默认的画树的左右留的空白边距和是160，如果小于的话减去之后会变成负值。见BaseLayout里的参数。
			currentWidth = currLayout.getHorizontalBlank() + 10;
		}
		if (currentHeight <= currLayout.getVerticalBlank()) {
			// 因为程序默认的画树的上下留的空白边距和是150，如果小于的话减去之后会变成负值
			currentHeight = currLayout.getVerticalBlank() + 10;
		}
		updatePhylogeneticTreePanel();

	}

	/**
	 * 
	 * @Title: updatePhylogeneticTreePanel @Description: 更新树展示面板
	 * 
	 * @param: @return: void @throws
	 */
	public void updatePhylogeneticTreePanel() {
		doInThreadPool(() -> {
			if (NeededResource4SARSCov2.debug) {
				long startTime = System.currentTimeMillis();
				recalculatedInstructions(currentWidth, currentHeight);
				long timeWithMs = System.currentTimeMillis() - startTime;
				System.out.println("This is calculating tree: " + timeWithMs + " ms, ( " + timeWithMs / 1000 + " s )!");
			} else {
				recalculatedInstructions(currentWidth, currentHeight);
			}

		});
	}

	private void doInThreadPool(Runnable doSomething) {
		if (!is4annotationDialog) {
			SarsCov2MainFrame.getInstance().glassPaneStart();
		}
		controller.enableTreeLayoutSwitherButtons(false);

		controller.getNewFixedThreadPool().execute(() -> {

			lock.lock();
			try {
				doSomething.run();
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				controller.enableTreeLayoutSwitherButtons(true);
				SwingUtilities.invokeLater(() -> {
					if (!is4annotationDialog) {
						SarsCov2MainFrame.getInstance().glassPaneStop();
					}
					refreshViewPort();
				});
			}

			lock.unlock();

		});
	}

	/**
	 * 第一次启动本程序之后的调用方法。
	 */
	public void initializeLeftPanel() {
		this.isGlobalPhylogeneticTreePanel = true;
		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();

		treeLayoutProperties.setMyLayout(TreeLayout.RECT_PHYLO_LEFT);
		// CGB2.0的话是加载的定制化的一个矩形布局绘制器。
		// currLayout = new RectPhyloLayout(controller, rootNode, this);
		// currLayout = new
		// SpecificClassLoaderForCGB2dot0().getRectPhyloLayoutClassInstance(controller,
		// rootNode, this);
		// yudalang: 现在不需要以这种方式来创建类了，因为我们创建了一个类继承 PhylogeneticTreePanel，所以直接覆写这个类就行了。
		currLayout = obtainRightLayout(treeLayoutProperties.getMyLayout());

		leftPaintingPanel.setTreeLayout(currLayout);
		updatePhylogeneticTreePanel4fitFrame();
	}

	public void updateViewAccording2TreeLayout(TreeLayout tt) {
		controller.getTreeLayoutProperties().setMyLayout(tt);
		currLayout = obtainRightLayout(tt);

		leftPaintingPanel.setTreeLayout(currLayout);
		updatePhylogeneticTreePanel();
	}

	/**
	 * 注意这里还有一项功能是 controller.getLeftOparetionPanel().enableScaleBarStates(enable);
	 *
	 * @param currLayout
	 * @return
	 */
	protected BaseLayout obtainRightLayout(TreeLayout currLayout) {
		BaseLayout ret = null;
		boolean ifScaleBarenable = false;
		switch (currLayout) {
		case SLOPE_CLADO_ALIGNED_LEFT:
			ret = new SlopeCladoAlignedLeft(controller, rootNode, this);
			break;
		case RECT_CLADO_ALIGNED_LEFT:
			ret = new RectCladoAlign2tip(controller, rootNode, this);
			break;
		case RECT_CLADO_EQUAL_LEFT:
			ret = new RectCladoEqual(controller, rootNode, this);
			break;
		case RECT_PHYLO_ALIGN2TIP:
			ret = new RectPhyloAlign2Tip(controller, rootNode, this);
			ifScaleBarenable = true;
			break;
		case RECT_PHYLO_LEFT:
			ret = new RectPhyloLayout(controller, rootNode, this);
			ifScaleBarenable = true;
			break;
		case INNER_CIR_CLADO:
			ret = new InnerCircularCladoAligned(controller, rootNode, this);
			break;
		case OUTER_CIR_CLADO_ALIGNED:
			ret = new CircularCladoAligned(controller, rootNode, this);
			break;
		case OUTER_CIR_CLADO_EQUAL:
			ret = new CircularCladoEqual(controller, rootNode, this);
			break;
		case OUTER_CIR_PHYLO:
			ret = new CircularPhylo(controller, rootNode, this);
			ifScaleBarenable = true;
			break;
		case OUTER_CIR_PHYLO_ALIGNED:
			ret = new CircularPhyloAlign2Tip(controller, rootNode, this);
			ifScaleBarenable = true;
			break;
		case RADIAL_CLADO:
			ret = new RadialCladoLayout(controller, rootNode, this);
			break;
		case SPRIAL_ALPHA_PHYLO:
			ret = new SpiralPhyloWithAlpha(controller, rootNode, this);
			ifScaleBarenable = true;
			break;
		case SPRIAL_ALPHA_CLADO:
			ret = new SprialCladoAlignedWithAlpha(controller, rootNode, this);
			break;
		case SPRIAL_BETA_PHYLO:
			ret = new SpiralPhyloWithBeta(controller, rootNode, this);
			break;
		case SPRIAL_BETA_CLADO:
			ret = new SpiralCladoAlignedWithBeta(controller, rootNode, this);
			break;
		default:
			// RADIAL_PHYLO
			ret = new RadialPhyloLayout(controller, rootNode, this);
			break;
		}

		controller.getLeftOparetionPanel().enableScaleBarStates(ifScaleBarenable);
		return ret;
	}

	private void recalculatedInstructions(int w, int h) {
		leftPaintingPanel.setPreferredSize(new Dimension(w - 4, h - 4));
		currLayout.assignmentThisIsGLobalTree(isGlobalPhylogeneticTreePanel);
		currLayout.calculateForPainting(w, h);
	}

	/**
	 * 鼠标滚轮的滑动！
	 * 
	 * @param heightChange
	 * @param widthChange
	 * @param p
	 */
	public void continuouslyZoomInOrOut(int heightChange, int widthChange, Point p) {

		// doInThreadPool(() -> {
		int tempHeight = currentHeight + heightChange;
		int tempWidth = currentWidth + widthChange;
		if (tempHeight < 0.5 * getHeight() || tempWidth < 0.5 * getWidth()) {
			return;
		}
		double d1 = tempHeight / (double) currentHeight;
		double d2 = tempWidth / (double) currentWidth;

		currentHeight = tempHeight;
		currentWidth = tempWidth;
		recalculatedInstructions(currentWidth, currentHeight);

		controller.resetZoomLayoutPanel(currentHeight, currentWidth);
		Point location = leftPaintingPanel.getLocation();

		int offX = (int) (p.x * d2) - p.x;
		int offY = (int) (p.y * d1) - p.y;

		leftPaintingPanel.setLocation(location.x - offX, location.y - offY);
		// });
	}

	public void discreteZoomInOrOut(int heightChange, int widthChange) {
		// doInThreadPool(() -> {

		int oriWidth = 0;
		int oriHeight = 0;

		if (heightChange == 0) {
			oriHeight = currentHeight;
		} else {
			oriHeight = getHeight();
		}

		if (widthChange == 0) {
			oriWidth = currentWidth;
		} else {
			oriWidth = getWidth();
		}

		int newWidth = oriWidth + widthChange;
		int newHeight = oriHeight + heightChange;

		newWidth = newWidth < 30 ? 30 : newWidth;
		newHeight = newHeight < 30 ? 30 : newHeight;

		currentHeight = newHeight;
		currentWidth = newWidth;

		recalculatedInstructions(currentWidth, currentHeight);

		int newXLocation = 0;
		int newYLocation = 0;

		List<GraphicsNode> selectedNodes = controller.getTreeLayoutProperties().getSelectedNodes();
		if (selectedNodes.size() > 0) {
			GraphicsNode node = selectedNodes.get(selectedNodes.size() - 1);
			double xSelf = node.getXSelf();
			double ySelf = node.getYSelf();

			newXLocation = (int) (0.5 * oriWidth - xSelf);
			newYLocation = (int) (0.5 * oriHeight - ySelf);
		} else {
			newXLocation = (int) (0.5 * (oriWidth - currentWidth));
			newYLocation = (int) (0.5 * (oriHeight - currentHeight));
		}

		// System.out.println(newXLocation+" "+newYLocation);
		leftPaintingPanel.setLocation(newXLocation, newYLocation);

		// });

	}

	public void resetNewRoot(GraphicsNode newRoot) {
		this.rootNode = newRoot;
		currLayout.setRootNode(newRoot);
		treeListener.setRootNode(newRoot);
	}

	public void updateViewAccording2TreeLayoutForAnnotaionDialog() {
		currLayout = obtainRightLayout(TreeLayout.RECT_CLADO_ALIGNED_LEFT);
		actionsForAnnotationDialog();
		leftPaintingPanel.setTreeLayout(currLayout);
		updatePhylogeneticTreePanel();

	}

	private void actionsForAnnotationDialog() {
		leftPaintingPanel.removeMouseMotionListener(treeListener);
		leftPaintingPanel.removeMouseWheelListener(treeListener);
		leftPaintingPanel.removeMouseListener(treeListener);
		leftPaintingPanel.removeKeyListener(treeListener);

		currLayout.setIs4AnnotationDialog(true);
		this.is4annotationDialog = true;
	}

	public void setGlobalTreeBoolean(boolean b) {
		isGlobalPhylogeneticTreePanel = b;
	}

	public boolean isGlobalPhylogeneticTreePanel() {
		return isGlobalPhylogeneticTreePanel;
	}

	public ScaleBarProperty getScaleBarProperty() {
		return scaleBarProperty;
	}

	public GraphicsNode getRootNode() {
		return rootNode;
	}

	public PaintingPanel getLeftPaintingPanel() {
		return leftPaintingPanel;
	}

	public void setIsShowAnnotation(boolean b) {
		currLayout.setIsShowAnnotation(b);

	}

	public AnnotationsProperties getMainAnnotationsProperties() {
		return mainAnnotationsProperties;
	}

	public void setMainAnnotationsProperties(AnnotationsProperties annotationsProperties) {
		this.mainAnnotationsProperties = annotationsProperties;
	}

	public AnnotationsProperties4LinageType getLinageTypeAnnotationsProperties() {
		return linageTypeAnnotationsProperties;
	}

	public void setLinageTypeAnnotationsProperties(AnnotationsProperties4LinageType linageTypeAnnotationsProperties) {
		this.linageTypeAnnotationsProperties = linageTypeAnnotationsProperties;
	}

	public void setShowLeafLabel(boolean selected) {
		if (currLayout != null) {
			currLayout.setShowLeafLabel(selected);
		}

	}

	public void setWidthAndHeight(int width, int height) {
		currentWidth = width;
		currentHeight = height;
	}

	public Dimension getTreePanelDimensize() {
		return new Dimension(currentWidth, currentHeight);
	}

	public boolean isPaintingAvailableIndicator() {
		return paintingAvailableIndicator;
	}

	public void setPaintingAvailableIndicator(boolean paintingAvailableIndicator) {
		this.paintingAvailableIndicator = paintingAvailableIndicator;
	}

	public BaseLayout getCurrLayout() {
		return currLayout;
	}
}
