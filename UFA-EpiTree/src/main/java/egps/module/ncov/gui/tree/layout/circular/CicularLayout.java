package egps.module.ncov.gui.tree.layout.circular;

import java.awt.Color;
import java.awt.geom.Arc2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.module.ncov.gui.tree.layout.TracningPaintingProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeDrawUnit;

public abstract class CicularLayout extends BaseLayout {
	public CicularLayout(SarsCov2ViewerController controller, GraphicsNode rootNode,
			PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode, phylogeneticTreePanel);
	}

	@Override
	protected TracningPaintingProperty configurateTracingShape(GraphicsNode node,Color color) {
		TracningPaintingProperty tracningPaintingProperty = new TracningPaintingProperty();
		
		GeneralPath generalPath = new GeneralPath();

		double xSelf = node.getXSelf();
		double ySelf = node.getYSelf();

		int centerX = (int) (currentWidth / 2);
		int centerY = (int) (currentHeight / 2);

		TreeDrawUnit drawUnit = node.getDrawUnit();

		generalPath.moveTo(xSelf, ySelf);

		drawUnit.setNodeSelected(true);

		GraphicsNode tempNode = node;
		while (tempNode.getParentCount() > 0) {
			double currentAngle = tempNode.getAngleIfNeeded();

			tempNode = (GraphicsNode) tempNode.getParent();

			double radicus = tempNode.getRadicusIfNeeded();
			double parentAngle = tempNode.getAngleIfNeeded();

			Arc2D.Double arcDrawer = new Arc2D.Double(Arc2D.OPEN);

			arcDrawer.setArcByCenter(centerX, centerY, radicus, Math.max(currentAngle, parentAngle),
					-Math.abs(currentAngle - parentAngle), Arc2D.OPEN);

			generalPath.append(arcDrawer, true);
		}

		tracningPaintingProperty.path = generalPath;
		tracningPaintingProperty.pointOfNode = new Point2D.Double(node.getXSelf(), node.getYSelf());
		tracningPaintingProperty.fillColor = color;

		return tracningPaintingProperty;
	}

	/**
	 * @param leaves
	 * @return
	 * @category annotation
	 */
	protected double getRadicusForAnnotation(GraphicsNode[] leaves) {
		double radicus = 0;
		for (GraphicsNode nn : leaves) {
			double tmp = nn.getRadicusIfNeeded();
			if (tmp > radicus) {
				radicus = tmp;
			}
		}

		if (treeLayoutProperties.isShowLeaveLabel()) {
			int maxLengthLeafNameWidthAccording2CurrentGlobalFont = getMaxLengthLeafNameWidthAccording2CurrentGlobalFont();
			radicus += maxLengthLeafNameWidthAccording2CurrentGlobalFont;
		} else {
			radicus += 15;

		}

		return radicus;
	}
}
