package egps.module.ncov.util;

import java.awt.Color;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JColorChooser;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.colorscheme.BaseContentPanel;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.render.CustomizedRenderRecord;
import egps.module.ncov.util.render.CustomizedSaveBean;

/**
 * 自定义的一个colorChooser，增加了一个勾选染色是否应用于子节点的checkbox
 * 
 * @author yjn
 *
 */
public class JColorChooser4Node extends BaseContentPanel {
	JColorChooser colorChooser = null;
	Color color;
	SarsCov2ViewerController controller;
	JCheckBox isApply2Descendant;

	public JColorChooser4Node(SarsCov2ViewerController controller) {
		this.controller = controller;
		colorChooser = new JColorChooser(color.LIGHT_GRAY);
		this.add(colorChooser);
		isApply2Descendant = new JCheckBox("Apply to descendant nodes");
		this.add(isApply2Descendant);
		isApply2Descendant.setSelected(true);
	}

	@Override
	/**
	 * 选择好颜色后对枝进行重新染色的操作，可以争对单枝，也可针对其所有的子节点，同时染色方式跳转自定义染色
	 */
	public void executeRenderProcess() {
		color = colorChooser.getColor();
		if (color == null) {
			return;
		}
		boolean ifAllColorRendering = isApply2Descendant.isSelected();
		List<GraphicsNode> selectedNodes = controller.getTreeLayoutProperties().getSelectedNodes();

		// 处理 customizedSaveBean
		int lastColorSchemeIndex = controller.getLastColorSchemeIndex();
		CustomizedSaveBean customizedSaveBean = controller.getCustomizedSaveBean();
		/**
		 * 如果 lastColorSchemeIndex 是0 ，那么上次就产生的是个定制的配色方案。不需要创建了直接放
		 */
		if (lastColorSchemeIndex != 0) {
			customizedSaveBean.setBeforeRenderingIndex(lastColorSchemeIndex);
			customizedSaveBean.getRecords().clear();
		}

		for (GraphicsNode node : selectedNodes) {
			appendInformation2CustomizedFile(customizedSaveBean, node, color, ifAllColorRendering);
			if (ifAllColorRendering) {
				TreeOperationUtil.recursiveIterateTreeIF(node, tmpNode -> {
					tmpNode.getDrawUnit().setLineColor(color);
				});
			} else {
				node.getDrawUnit().setLineColor(color);
			}

		}
		controller.getLeftControlPanelContainner().setCustomizedRadioButton();
		controller.refreshPhylogeneticTree();

	}
	

	private static void appendInformation2CustomizedFile(CustomizedSaveBean customizedSaveBean,
			GraphicsNode selectedNode, Color color, boolean isAll) {
		String hexFromColor = Colors.toHexFromColor(color);

		CustomizedRenderRecord customizedRenderRecord = new CustomizedRenderRecord();
		customizedRenderRecord.setSelf(!isAll);
		customizedRenderRecord.setHexFormatColor(hexFromColor);
		customizedRenderRecord.setNodeID(selectedNode.getID());

		customizedSaveBean.getRecords().add(customizedRenderRecord);

	}

}
