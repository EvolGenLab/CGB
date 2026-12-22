package egps.module.ncov.gui.tree.layout.spiral;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;

public class SprialCladoAlignedWithAlpha extends SpiralPhyloWithAlpha {

	
	public SprialCladoAlignedWithAlpha(SarsCov2ViewerController controller, GraphicsNode rootNode,PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode,phylogeneticTreePanel);
	}

	@Override
	public void calculateForPainting(int width, int height) {
		// 让所有的枝长都一样！
		TreeOperationUtil.letAllNodesBeEqualLength(rootNode);

		super.calculateForPainting(width, height);
		// 恢复枝长
		TreeOperationUtil.recursiveIterateTreeIF(rootNode, node -> {
			node.setDisplayedBranchLength(node.getRealBranchLength());

			if (node.getChildCount() == 0) {
				node.setRadicusIfNeeded(maxAlpha);
				assignLocation(node);
			}
		});
		
		scaleBarProperty.setIfDrawScaleBar(false);
	}

}
