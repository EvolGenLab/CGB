package egps.module.ncov.calculator;

import java.awt.Color;
import java.util.List;
import java.util.function.Consumer;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;

public class HighlightNode {

	private SarsCov2ViewerController sarsCov2ViewerController;
	final TreeLayoutProperties treeLayoutProperties;
	int targetPosition;

	private final Consumer<GraphicsNode> hightLight = (node) -> {
		node.getDrawUnit().setLineColor(Color.RED);
	};

	public HighlightNode(SarsCov2ViewerController sarsCov2ViewerController) {
		this.treeLayoutProperties = sarsCov2ViewerController.getTreeLayoutProperties();
		this.sarsCov2ViewerController = sarsCov2ViewerController;
	}

	public void highlight(int pos) {
		
//		System.out.println("Search pos is :" + pos);
		if (pos < 0) {
			sarsCov2ViewerController.doLastColorSchemeRendering();
		}else {
			targetPosition = pos;
			iterateFinding(treeLayoutProperties.getRoot());
		}
	}

	private void iterateFinding(GraphicsNode node) {
		if (judgeMutationFit(node, targetPosition)) {
			
			
			TreeOperationUtil.recursiveIterateTreeIF(node, hightLight);
			return;
		}

		int childCount = node.getChildCount();
		if (childCount != 0) {
			for (int i = 0; i < childCount; i++) {
				iterateFinding((GraphicsNode) node.getChildAt(i));
			}
		}

	}

	private boolean judgeMutationFit(GraphicsNode node, int pos) {
		List<IMutation4Rec> mutation = node.getMutations();
		if (mutation == null) {
			return false;
		}
		
		for (IMutation mu : mutation) {
			int position = mu.getPosition();
			if (position == pos) {
				return true;
			}
		}

		return false;
	}
}
