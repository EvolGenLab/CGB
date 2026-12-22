package egps.module.ncov.gui.tree.control;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JPanel;

import egps.common.util.EGPSUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.TreeLayout;
import egps.module.ncov.enums.TreeLayoutControlPanel;

public class LeftTreeLayoutPanel extends JPanel {

	private static final long serialVersionUID = -5905102291551865407L;

	protected SarsCov2ViewerController controller;

	protected ZoomAndRotateContainner zoomAndRotateContainner;
	protected JPanel centerPanelContainner;
	protected CardLayout cardLayout = null; // CardLayout布局管理器

	protected SubRectangularLayout subRectLayout;
	private SubCircularLayout subCirLayout;
	private SubRadicalLayout subRadicalLayout;
	private SubSlopeLayout subSlopeLayout;
	private SubSprialLayout subSprialLayout;

	protected LayoutSwither toplayoutSwither;

	protected Logger global = Logger.getGlobal();

	public LeftTreeLayoutPanel(SarsCov2ViewerController controller) {
		this.controller = controller;

		setLayout(new BorderLayout(10, 0));
		setTopPanel();
		setCenterPanel();
	}

	protected void setTopPanel() {
		JPanel topPanelContainner = new JPanel(new BorderLayout());
		toplayoutSwither = new LayoutSwither(this);

		global.log(Level.CONFIG, "After new LayoutSwither, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		topPanelContainner.add(toplayoutSwither, BorderLayout.NORTH);
		controller.setTreeLayoutSwither(toplayoutSwither);

		zoomAndRotateContainner = new ZoomAndRotateContainner(controller);
		topPanelContainner.add(zoomAndRotateContainner, BorderLayout.CENTER);

		global.log(Level.CONFIG, "After new ZoomAndRotateContainner, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		add(topPanelContainner, BorderLayout.NORTH);
	}

	protected void setCenterPanel() {
		global.log(Level.CONFIG, "Before new CardLayout, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		cardLayout = new CardLayout(5, 5);
		centerPanelContainner = new JPanel(cardLayout);
		add(centerPanelContainner, BorderLayout.CENTER);

		global.log(Level.CONFIG, "After new CardLayout, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		subRectLayout = new SubRectangularLayout(controller);
		centerPanelContainner.add(subRectLayout, TreeLayoutControlPanel.RECTANGULAR_LAYOUT.getName());

		global.config("After new SubRectangularLayout");
		subCirLayout = new SubCircularLayout(controller);
		centerPanelContainner.add(subCirLayout, TreeLayoutControlPanel.CIRCULAR_LAYOUT.getName());
		global.config("After new SubCircularLayout");
		subRadicalLayout = new SubRadicalLayout(controller);
		centerPanelContainner.add(subRadicalLayout, TreeLayoutControlPanel.RADICAL_LAYOUT.getName());
		global.config("After new SubRadicalLayout");
		subSlopeLayout = new SubSlopeLayout(controller);
		centerPanelContainner.add(subSlopeLayout, TreeLayoutControlPanel.SLOPE_LAYOUT.getName());
		global.config("After new SubSlopeLayout");
		subSprialLayout = new SubSprialLayout(controller);
		centerPanelContainner.add(subSprialLayout, TreeLayoutControlPanel.SPRIAL_LAYOUT.getName());
		global.log(Level.CONFIG, "After new SubSprialLayout, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());
	}

	void showCardLayout(TreeLayoutControlPanel treeLayoutControlPanel) {
		cardLayout.show(centerPanelContainner, treeLayoutControlPanel.getName());

		switch (treeLayoutControlPanel) {
		case RECTANGULAR_LAYOUT:
			subRectLayout.actionsTurn2ThisLayout(treeLayoutControlPanel);
			zoomAndRotateContainner.actionsTurn2ThisLayout(treeLayoutControlPanel);
			break;
		case CIRCULAR_LAYOUT:
			subCirLayout.actionsTurn2ThisLayout(treeLayoutControlPanel);
			zoomAndRotateContainner.actionsTurn2ThisLayout(treeLayoutControlPanel);
			break;
		case RADICAL_LAYOUT:
			subRadicalLayout.actionsTurn2ThisLayout(treeLayoutControlPanel);
			zoomAndRotateContainner.actionsTurn2ThisLayout(treeLayoutControlPanel);
			break;
		case SPRIAL_LAYOUT:
			subSprialLayout.actionsTurn2ThisLayout(treeLayoutControlPanel);
			zoomAndRotateContainner.actionsTurn2ThisLayout(treeLayoutControlPanel);
			break;
		default:
			// SLOPE_LAYOUT_NAME
			controller.getGlobalPhylogeneticTreePanel()
					.updateViewAccording2TreeLayout(TreeLayout.SLOPE_CLADO_ALIGNED_LEFT);
			zoomAndRotateContainner.actionsTurn2ThisLayout(treeLayoutControlPanel);
			break;
		}

		controller.showGlobalTreePanel();
	}

	public void resetZoomInAndOut2zero() {
		zoomAndRotateContainner.resetZoomInAndOut2zero();

	}

	public void resetZoomLayoutPanel(int newHeight, int newWidth) {
		zoomAndRotateContainner.resetZoomLayoutPanel(newHeight, newWidth);
	}

}
