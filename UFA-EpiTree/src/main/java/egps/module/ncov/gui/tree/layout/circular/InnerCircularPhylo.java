package egps.module.ncov.gui.tree.layout.circular;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.model.tree.CircularLayoutProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.tree.TreePropertyCalculator;

public class InnerCircularPhylo extends CircularPhylo{

	public InnerCircularPhylo(SarsCov2ViewerController controller, GraphicsNode rootNode,PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode,phylogeneticTreePanel);
	}

	@Override
	protected void calculateRatioAndChooseStartLength() {
		CircularLayoutProperty circularLayoutPropertiy = treeLayoutProperties.getCircularLayoutPropertiy();
		
		double avaliableLength = biggestCircleRadicus -circularLayoutPropertiy.getInnerCircleRadicus();
		ratio = avaliableLength / TreePropertyCalculator.getMaxLengthOfRoot2LeafNoOutgroup(rootNode).first;
		
		recursiveCalculateStartLength = (int) biggestCircleRadicus;
		
		this.scaleBarProperty.setIfDrawScaleBar(false);
		
	}
	
	@Override
	protected double calculateRadicus(double cumulateRealBranchLengthExceptCurrent, GraphicsNode node) {
		double radicus = cumulateRealBranchLengthExceptCurrent - 
				node.getDisplayedBranchLength() * ratio;
		return radicus;
	}

}
