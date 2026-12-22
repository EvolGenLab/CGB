package egps.module.ncov.gui.tree.layout.circular;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;

public class InnerCircularCladoAligned extends InnerCircularPhylo{

	public InnerCircularCladoAligned(SarsCov2ViewerController controller, GraphicsNode rootNode,PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode,phylogeneticTreePanel);
	}

	@Override
	public void calculateForPainting(int width, int height) {
		
		TreeOperationUtil.letAllNodesBeEqualLength(rootNode);
		
		super.calculateForPainting(width, height);
		// 恢复枝长
		int innerCircleRadicus = treeLayoutProperties.getCircularLayoutPropertiy().getInnerCircleRadicus();
		TreeOperationUtil.recursiveIterateTreeIF(rootNode, node -> {
			node.setDisplayedBranchLength(node.getRealBranchLength());

			if (node.getChildCount() == 0) {
				node.setRadicusIfNeeded(innerCircleRadicus);
				assignLocation(node);
			}
		});
		this.scaleBarProperty.setIfDrawScaleBar(false);
	}

}
