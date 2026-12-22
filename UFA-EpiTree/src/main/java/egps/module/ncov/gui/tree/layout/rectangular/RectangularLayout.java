package egps.module.ncov.gui.tree.layout.rectangular;

import java.awt.Graphics2D;
import java.awt.geom.GeneralPath;
import java.util.List;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.RectangularLayoutProperty;

public abstract class RectangularLayout extends BaseLayout {

	protected double eachYGapLength;
	protected int loop = 0;
	
	private GeneralPath generalPath = new GeneralPath();

	public RectangularLayout(SarsCov2ViewerController controller, GraphicsNode rootNode,
			PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode, phylogeneticTreePanel);
	}

	protected void drawEachLines(Graphics2D g2d, GraphicsNode node) {


		double x1 = node.getXParent();
		double x2 = node.getXSelf();
		double y1 = node.getYParent();
		double y2 = node.getYSelf();

		GraphicsNode parent = (GraphicsNode) node.getParent();
		double parentX = parent.getXSelf();
		double parentY = parent.getYSelf();

		commonDrawEachUnit(g2d, node, false);
		configCuratureCurve(g2d, parentX, parentY, x1, y1, x2, y2);
	}

	protected void configCuratureCurve(Graphics2D g2d, double parentX, double parentY, double x1, double y1, double x2,
			double y2) {
		
		RectangularLayoutProperty rectangularLayoutPropertiy = treeLayoutProperties.getRectangularLayoutPropertiy();
		int curvature = rectangularLayoutPropertiy.getCurvature();

		if (curvature == 0) {
			g2d.drawLine((int) x1, (int) y1, (int) parentX, (int) parentY);
			g2d.drawLine((int) x1, (int) y1, (int) x2, (int) y2);
		} else {
			generalPath.reset();
			generalPath.moveTo(parentX, parentY);
			double controlDist = 0.01 * curvature * (x2 - parentX);
			double xLocation = x1 + controlDist;
			generalPath.quadTo(xLocation, y1, x2, y2);

			g2d.draw(generalPath);
		}
	}

	/**
	 * This is for the annotation utility!
	 * 这个是给 sideward 注释准备的！
	 *
	 * @param leaves
	 * @return
	 * @category annotation
	 */
	protected double getRightMostXLocation(List<GraphicsNode> leaves) {
		double rightMostX = 0;

		for (GraphicsNode nn : leaves) {
			double xSelf = nn.getXSelf() ;
			
			if (xSelf > rightMostX) {
				rightMostX = xSelf;
			}
		}
		if (treeLayoutProperties.isShowLeaveLabel()) {
			int maxLengthLeafNameWidthAccording2CurrentGlobalFont = getMaxLengthLeafNameWidthAccording2CurrentGlobalFont();
			rightMostX += maxLengthLeafNameWidthAccording2CurrentGlobalFont;
		} else {
			rightMostX += 15;
			
		}

		return rightMostX;
	}
	
	protected double getRightMostXLocation4node2leafAnno(List<GraphicsNode> t) {
		double rightMostX = 0;
		for (GraphicsNode graphicsNode : t) {
			if (graphicsNode.getXSelf() > rightMostX) {
				rightMostX = graphicsNode.getXSelf();
			}
		}
		return rightMostX;
	}

}
