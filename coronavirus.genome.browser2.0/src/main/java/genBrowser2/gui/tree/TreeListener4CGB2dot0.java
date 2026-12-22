package genBrowser2.gui.tree;

import java.awt.event.MouseEvent;
import java.util.List;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.listener.tree.TreeListener;
import egps.module.ncov.model.tree.GraphicsNode;
import genBrowser2.gui.filter.LeftDataOperationPanel2dot0;
import genBrowser2.gui.main.NeededResource4CGB2dot0;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

/**
 * 树的监听类
 * 
 * @title TreeListener4CGB2dot0
 * @createdDate 2022-11-29 14:27
 * @lastModifiedDate 2022-11-29 14:27
 * @author yjn
 * @since 1.7
 * 
 */
public class TreeListener4CGB2dot0 extends TreeListener {

	public TreeListener4CGB2dot0(SarsCov2ViewerController controller, GraphicsNode rootNode,
			PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode, phylogeneticTreePanel);

	}
	
	@Override
	protected void newThreadForMouseClick(MouseEvent e) {
		NeededResource4CGB2dot0.executeTheAction(() -> {
			super.newThreadForMouseClick(e);
		});
	}

	protected void controlPressSelect(GraphicsNode selectedNode) {
		super.controlPressSelect(selectedNode);
	}

	/**
	 * 
	 * <p>
	 * Title: dealWithSelectedNodes
	 * </p>
	 * <p>
	 * Description: CGB2.0的点击选中节点时需要设置userOperator
	 * </p>
	 * 
	 * @param selectedNode
	 * @see egps.module.ncov.listener.tree.TreeListener#dealWithSelectedNodes(egps.module.ncov.model.tree.GraphicsNode)
	 *
	 */
	protected void dealWithSelectedNodes(GraphicsNode selectedNode) {

		// 可视化设置同CGB1.0
		super.dealWithSelectedNodes(selectedNode);
		
		// yudalang 20230306: 用户所需的自我选中节点需要通过右键来主动添加
//		List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
//
//		// 设置userOperator
//		LeftDataOperationPanel2dot0 leftDataOperationPanel2dot0 = (LeftDataOperationPanel2dot0) controller
//				.getLeftControlPanelContainner().getLeftDataOperationPanel();
//		UserOperatorRecoder userOperatorRecoder = leftDataOperationPanel2dot0.getSampleParameters()
//				.getUserOperatorRecoder();
//		String[] selfSelectedNodes = userOperatorRecoder.getSelfSelectedNodes();
//
//		int size = selectedNodes.size();
//		selfSelectedNodes = new String[size];
//		for (int i = 0; i < size; i++) {
//			selfSelectedNodes[i] = selectedNodes.get(i).getCGBIDInstance().getSimpleIDString();
//		}
//
//		userOperatorRecoder.setSelfSelectedNodes(selfSelectedNodes);
//
//		// 刷新左侧控制面板
//		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();

	}

}
