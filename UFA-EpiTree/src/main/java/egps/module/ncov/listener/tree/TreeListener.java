package egps.module.ncov.listener.tree;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Line2D;
import java.text.ParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.dialog.TreePopupMenu;
import egps.module.ncov.gui.tree.PaintingPanel;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.gui.tree.layout.TreeDecideUtil;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.ScaleBarProperty;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.gui.RectObj;

public class TreeListener extends MouseAdapter implements KeyListener {

	private static final long TIME_DIFFERNCE_FOR_IDLE = 300;
	private long lastMoveTime;

	private TreeLayoutProperties treeLayoutProperties;
	private TreePopupMenu leafLabelPopupMenu;

	protected final SarsCov2ViewerController controller;
	private GraphicsNode rootNode;
	private final PhylogeneticTreePanel phylogeneticTreePanel;

	private Line2D.Double repetLine = new Line2D.Double();

	RectObj scaleBarRectAdjst;
	boolean whetherScaleBarSelectedInDrag = false;

	private Point origin;

	StringBuilder sBuilder = new StringBuilder(1024);
	// String templateHeader = "<html><body bgcolor='black'><pre><font size='5'
	// color='white' style='font-family:courier'>";
	String templateHeader = "<html><body font size='5'>";
	String templatefooter = "</body></html>";

	public TreeListener(SarsCov2ViewerController controller, GraphicsNode rootNode,
			PhylogeneticTreePanel phylogeneticTreePanel) {
		Objects.requireNonNull(controller);
		Objects.requireNonNull(rootNode);
		Objects.requireNonNull(phylogeneticTreePanel);
		this.controller = controller;
		this.rootNode = rootNode;
		this.phylogeneticTreePanel = phylogeneticTreePanel;

	}

	public void setRootNode(GraphicsNode rootNode) {
		this.rootNode = rootNode;
	}

	public TreePopupMenu getTreePopupMenu() {
		if (leafLabelPopupMenu == null) {
			leafLabelPopupMenu = getTreeLayoutProperties().getTreePopupMenu();
		}
		return leafLabelPopupMenu;
	}

	public TreeLayoutProperties getTreeLayoutProperties() {

		if (treeLayoutProperties == null) {
			treeLayoutProperties = controller.getTreeLayoutProperties();
		}
		return treeLayoutProperties;
	}

	public JPanel getPaintingPanel() {
		return phylogeneticTreePanel.getLeftPaintingPanel();
	}

	public RectObj getScaleBarListenerObj() {
		if (scaleBarRectAdjst == null) {
			scaleBarRectAdjst = new ScaleBarRectObject(phylogeneticTreePanel.getScaleBarProperty());
		}

		return scaleBarRectAdjst;
	}

	@Override
	public void mouseDragged(MouseEvent arg0) {
		if (arg0 == null) {
			return;
		}

		if (getTreeLayoutProperties().isShowScaleBar() && whetherScaleBarSelectedInDrag) {
			Point point = arg0.getPoint();
			getScaleBarListenerObj().adjustPaintings(point.getX(), point.getY());
			controller.refreshPhylogeneticTree();
		}

		arg0.getComponent().setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));

		PaintingPanel leftPaintingPanel = phylogeneticTreePanel.getLeftPaintingPanel();
		JViewport viewPort = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, leftPaintingPanel);
		if (viewPort != null) {
			int deltaX = origin.x - arg0.getX();
			int deltaY = origin.y - arg0.getY();

			Rectangle view = viewPort.getViewRect();
			view.x += deltaX;
			view.y += deltaY;

			// System.out.println(view);
			leftPaintingPanel.scrollRectToVisible(view);
		}
	}

	@Override
	public void mouseMoved(MouseEvent e) {

		long currentTime = System.currentTimeMillis();
		long diff = currentTime - lastMoveTime;

		// 每两次tooltip的请求发送需要有一定的间隔
		if (diff <= TIME_DIFFERNCE_FOR_IDLE) {
			return;
		}

		lastMoveTime = System.currentTimeMillis();

		Point point = e.getPoint();

		ScaleBarProperty scaleBarProperty = phylogeneticTreePanel.getScaleBarProperty();
		Component component = e.getComponent();

		if (scaleBarProperty.isIfDrawScaleBar() && getTreeLayoutProperties().isShowScaleBar()) {
			boolean contains = getScaleBarListenerObj().contains(point.getX(), point.getY());
			if (contains) {
				component.setCursor(Cursor.getPredefinedCursor(getScaleBarListenerObj().getCursorType()));
				return;
			} else {
				component.setCursor(Cursor.getDefaultCursor());
			}
		}

		Optional<GraphicsNode> optRet = judgeSelectedNode(point);
		if (!optRet.isPresent()) {
			component.setCursor(Cursor.getDefaultCursor());
			getPaintingPanel().setToolTipText(null);
			return;
		}
		GraphicsNode selectedNode = optRet.get();
		boolean isLeaf = selectedNode.getChildCount() == 0;

		String tooltipString = null;
		// 在进行filter后内节点可能变成叶子节点，所以不能单通过判断是否有child判断叶子，加上了name是否为空的判断
		if (isLeaf && !selectedNode.getName().isEmpty()) {
			tooltipString = getTooltipString(getTreePopupMenu().getLeafTooltipInformation(selectedNode, false));
		} else {
			tooltipString = getTooltipString(getTreePopupMenu().getInternalNodeTooltipInformation(selectedNode, false));
		}

		getPaintingPanel().setToolTipText(tooltipString);

		component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

	}

	public String getTooltipString(List<String> contents) {
		sBuilder.setLength(0);
		sBuilder.append(templateHeader);

		for (String string : contents) {
			sBuilder.append("  ");
			sBuilder.append(string);
			sBuilder.append("  ");
			sBuilder.append("<br>");
		}

//		sBuilder.append("<style=\"font-family:verdana;font-size:4;color:white\">" + 
//				"<i>Click to see more information<br>" + 
//				"Right click and open new tab to see clade</i>" +
//				"</style>");

		sBuilder.append(templatefooter);

		return sBuilder.toString();
	}

	public Optional<GraphicsNode> judgeSelectedNode(Point point) {
		return TreeOperationUtil.nodeTraverseByLevelFirst(rootNode, node -> {
			return ifPointLocatedInNode(point, node);
		});
	}

	@Override
	public void mouseReleased(MouseEvent arg0) {
		arg0.getComponent().setCursor(Cursor.getDefaultCursor());
	}

	@Override
	public void mousePressed(MouseEvent arg0) {

		origin = new Point(arg0.getPoint());

		ScaleBarProperty scaleBarProperty = phylogeneticTreePanel.getScaleBarProperty();
		if (scaleBarProperty.isIfDrawScaleBar()) {
			Point point = arg0.getPoint();
			boolean contains = getScaleBarListenerObj().contains(point.getX(), point.getY());
			if (contains) {
				getScaleBarListenerObj().setFirstPressedPoint(point.x, point.y);
			}
			this.whetherScaleBarSelectedInDrag = contains;
		}
	}

	@Override
	public void mouseClicked(MouseEvent e) {
		// Component component = e.getComponent();
		// 这样键盘事件才能被监听！
		// boolean status = component.requestFocusInWindow();
		newThreadForMouseClick(e);
	}

	protected void newThreadForMouseClick(MouseEvent e) {
//		long start = System.currentTimeMillis();
		Optional<GraphicsNode> optRet = judgeSelectedNode(e.getPoint());
		Component component = e.getComponent();

//		long end = System.currentTimeMillis();
//		System.out.println("------------------------------------");
//		System.out.print("judgeSelection: ");
//		System.out.println((end - start) / 1000.0);

		if (SwingUtilities.isRightMouseButton(e)) {// 鼠标右击操作
			if (optRet.isPresent()) {
				GraphicsNode selectedNode = optRet.get();
				List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
				if (selectedNodes.contains(selectedNode)) {
					
				} else {
					dealWithSelectedNodes(selectedNode);
				}

				boolean isLeaf = TreeDecideUtil.decideNodeTypeOfLeaf(selectedNode);
				// 在进行filter后内节点可能变成叶子节点，所以不能单通过判断是否有child判断叶子，加上了name是否为空的判断
				if (isLeaf && !selectedNode.getName().isEmpty()) {
					JPopupMenu popup = getTreePopupMenu().getLeafRightClickPop(selectedNode, component);
					popup.show(component, e.getX(), e.getY());
				} else {
					JPopupMenu popup = getTreePopupMenu().getInternalNodeRightClickPop(selectedNode);
					popup.show(component, e.getX(), e.getY());
				}

				controller.refreshPhylogeneticTree();
			} else {
				JPopupMenu popup = getTreePopupMenu().getBlinkAreaPop(component);
				popup.show(component, e.getX(), e.getY());
				dealWithSelectedNodes(null);
				controller.refreshPhylogeneticTree();
			}
		} else {
			// 鼠标左键
			boolean controlDown = e.isControlDown();
			boolean altDown = e.isAltDown();

			boolean shiftDown = e.isShiftDown();

			if (controlDown) {
				if (optRet.isPresent()) {
					GraphicsNode selectedNode = optRet.get();
					controlPressSelect(selectedNode);
//					TreeDrawUnit bioLine = selectedNode.getDrawUnit();
//					bioLine.setBranchSelected(true);
//					List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
//					if (!selectedNodes.contains(selectedNode)) {
//						selectedNodes.add(selectedNode);
//					}
//					controller.refreshPhylogeneticTree();
				}
			} else if (altDown) {
				if (optRet.isPresent()) {
					GraphicsNode selectedNode = optRet.get();
					dealWithSelectedNodes(selectedNode);

//					boolean isLeaf = TreeDecideUtil.decideNodeTypeOfLeaf(selectedNode);
					// yudalang: 这里是显示具体的信息，所以判定就直接用 getChildCount==0来好了。
					boolean isLeaf = selectedNode.getChildCount() == 0;
					if (isLeaf) {
						getTreePopupMenu().displayMoreInformation4leaf(selectedNode);
					} else {
						getTreePopupMenu().displayMoreInformation4internalNode(selectedNode);
					}
				} else {
					dealWithSelectedNodes(null);
				}

			} else if (shiftDown) {

				if (optRet.isPresent()) {
					GraphicsNode selectedNode = optRet.get();
					dealWithSelectedNodes(selectedNode);

					boolean isLeaf = TreeDecideUtil.decideNodeTypeOfLeaf(selectedNode);
					// 在进行filter后内节点可能变成叶子节点，所以不能单通过判断是否有child判断叶子，加上了name是否为空的判断
					if (isLeaf && !selectedNode.getName().isEmpty()) {
					} else {
						getTreePopupMenu().collapseThisNode(selectedNode);
					}
				} else {
					dealWithSelectedNodes(null);
				}

			} else {
				// 单纯的左击
				if (optRet.isPresent()) {
					GraphicsNode selectedNode = optRet.get();
					dealWithSelectedNodes(selectedNode);
				} else {
					dealWithSelectedNodes(null);
				}

				controller.refreshPhylogeneticTree();

			}
		}


	}

	/**
	 * 
	 * 按住control的多节点选中
	 * 
	 * @title controlPressSelect
	 * @createdDate 2022-11-29 15:27
	 * @lastModifiedDate 2022-11-29 15:27
	 * @author
	 * @since 1.7
	 * 
	 * @param selectedNode
	 * @return void
	 */
	protected void controlPressSelect(GraphicsNode selectedNode) {

		TreeDrawUnit bioLine = selectedNode.getDrawUnit();
		bioLine.setBranchSelected(true);
		List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
		if (!selectedNodes.contains(selectedNode)) {
			selectedNodes.add(selectedNode);
		}
		controller.refreshPhylogeneticTree();
	}

	protected void dealWithSelectedNodes(GraphicsNode selectedNode) {

		List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
		for (GraphicsNode node : selectedNodes) {
			node.getDrawUnit().setBranchSelected(false);
		}
		selectedNodes.clear();

		if (selectedNode == null) {
			return;
		}

		TreeDrawUnit bioLine = selectedNode.getDrawUnit();
		bioLine.setBranchSelected(true);
		selectedNodes.add(selectedNode);
	}

	private boolean ifPointLocatedInNode(Point point, GraphicsNode node) {
		// 如果是隐藏的属性的话，那么应该直接返回false
		if (node.hideNode()) {
			return false;
		}

		double xSelf = node.getXSelf();
		double ySelf = node.getYSelf();
		double xParent = node.getXParent();
		double yParent = node.getYParent();

		repetLine.setLine(xSelf, ySelf, xParent, yParent);
		double distance = repetLine.ptSegDist(point);

//		System.out.println("------------------------------------------------------");
//		System.out.println(xParent + "\t" + yParent + "\t" + xSelf + "\t" + ySelf);
//		System.out.println(point + "\t" + node.getID() + "\t" + node.getName() + "\t" + distance);
		if (distance <= 1.5) {
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void mouseWheelMoved(MouseWheelEvent e) {
		int scrollAmount = -1 * e.getScrollAmount() * 20 * e.getWheelRotation();
		controller.continuouslyZoomInOrOut(scrollAmount, scrollAmount, e.getPoint());
	}

	@Override
	public void keyTyped(KeyEvent e) {

	}

	@Override
	public void keyPressed(KeyEvent e) {

	}

	@Override
	public void keyReleased(KeyEvent e) {
		int keyCode = e.getKeyCode();
		List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();

		if (selectedNodes.size() == 0) {
			return;
		}

		GraphicsNode node = selectedNodes.get(0);
		boolean isLeaf = node.getChildCount() == 0;
		boolean isRoot = node.getParentCount() == 0;

		GraphicsNode selectedNode = null;

		if (keyCode == KeyEvent.VK_UP) {
			if (!isRoot) {
				Optional<GraphicsNode> sibling = getSibling(node, true);
				if (sibling.isPresent()) {
					selectedNode = sibling.get();
				}
			}
		} else if (keyCode == KeyEvent.VK_DOWN) {
			if (!isRoot) {
				Optional<GraphicsNode> sibling = getSibling(node, false);
				if (sibling.isPresent()) {
					selectedNode = sibling.get();
				}
			}
		} else if (keyCode == KeyEvent.VK_RIGHT) {
			if (!isLeaf) {
				selectedNode = (GraphicsNode) node.getFirstChild();
			}
		} else if (keyCode == KeyEvent.VK_LEFT) {
			if (!isRoot) {
				selectedNode = (GraphicsNode) node.getParent();
			}
		}

		if (selectedNode == null) {
			return;
		}

		dealWithSelectedNodes(selectedNode);

		String tooltipString = null;
		if (isLeaf) {
			tooltipString = getTooltipString(getTreePopupMenu().getLeafTooltipInformation(selectedNode, false));
		} else {
			tooltipString = getTooltipString(getTreePopupMenu().getInternalNodeTooltipInformation(selectedNode, false));
		}
		getPaintingPanel().setToolTipText(tooltipString);
		controller.refreshPhylogeneticTree();
	}

	private Optional<GraphicsNode> getSibling(GraphicsNode node, boolean isUp) {
		GraphicsNode parent = (GraphicsNode) node.getParent();
		int indexOfChild = parent.indexOfChild(node);
		int childCount = parent.getChildCount();
		GraphicsNode ret = null;
		if (isUp) {
			if (indexOfChild > 0) {
				ret = (GraphicsNode) parent.getChildAt(indexOfChild - 1);
			}
		} else {
			if (indexOfChild < childCount - 1) {
				ret = (GraphicsNode) parent.getChildAt(indexOfChild + 1);
			}
		}

		return Optional.ofNullable(ret);
	}

}
