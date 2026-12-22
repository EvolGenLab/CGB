package egps.module.ncov.gui.tree.layout.spiral;

import java.awt.Color;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Point2D.Double;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.GuiCalculator;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.module.ncov.gui.tree.layout.TracningPaintingProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.SprialLayoutProperty;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.util.tree.TreePropertyCalculator;

public abstract class SprialLayout extends BaseLayout {

	protected int leafLoop = 0;
	protected double increseDeg;
	protected double biggestCircleRadicus;
	protected int centerX;
	protected int centerY;
	protected int globalStartDegree;
	
	@Override
	protected void beforeCalculate(int width, int height) {
		super.beforeCalculate(width, height);

		leafLoop = 0;
		centerX = (int) (currentWidth / 2);
		centerY = (int) (currentHeight / 2);

		SprialLayoutProperty circularLayoutPropertiy = treeLayoutProperties.getSprialLayoutPropertiy();
		globalStartDegree = circularLayoutPropertiy.getGlobalStartDegree();
		double totolDeg = circularLayoutPropertiy.getGlobalExtendingDegree() - globalStartDegree;
		increseDeg = totolDeg / TreePropertyCalculator.getLeafNumber(rootNode);

		biggestCircleRadicus = 0.5 * Math.min((currentWidth - rightHorizontalBlank), (currentHeight - rightHorizontalBlank)) + 50;
	}

	public SprialLayout(SarsCov2ViewerController controller, GraphicsNode rootNode,PhylogeneticTreePanel phylogeneticTreePanel) {
		super(controller, rootNode,phylogeneticTreePanel);
	}

	protected double averageValueOfAngleFromChildren(GraphicsNode base) {
		double sum = 0.0;
		int size = base.getChildCount();
		for (int i = 0; i < size; i++) {
			sum += ((GraphicsNode) base.getChildAt(i)).getAngleIfNeeded();
		}
		return sum / size;
	}

	/**
	 * If you want to draw a global spiral line, the {@code startDeg} is 0;
	 * {@code extendDeg} is
	 * 
	 * <pre>
	 * SprialLayoutProperty circularLayoutPropertiy = treeLayoutProperties.getSprialLayoutPropertiy();
	 * double totolDeg = circularLayoutPropertiy.getGlobalExtendingDegree();
	 * double eachDeg = totolDeg / numOfPoints2draw;
	 * </pre>
	 * 
	 * @param startDeg
	 * @param extendDeg
	 * @param alpha
	 * @param beta
	 */
//	protected void produceSprial(double startDeg, double extendDeg, double alpha, double beta) {
//		
//		final int numOfPoints2draw = 1000;
//		GeneralPath generalPath = new GeneralPath(numOfPoints2draw);
//
//		double eachDeg = extendDeg / numOfPoints2draw;
//		for (int i = 0; i < numOfPoints2draw; i++) {
//			double currentDeg = startDeg + eachDeg * i;
//			Double point = GuiCalculator.calculateSpiralLocation(alpha, beta, currentDeg, centerX, centerY);
//			if (i == 0) {
//				generalPath.reset();
//				generalPath.moveTo(point.getX(), point.getY());
//			} else {
//				generalPath.lineTo(point.getX(), point.getY());
//			}
//		}
//		
//		Double point = GuiCalculator.calculateSpiralLocation(alpha, beta, startDeg + extendDeg, centerX, centerY);
//		generalPath.lineTo(point.getX(), point.getY());
//	}
	
	
	@Override
	protected TracningPaintingProperty configurateTracingShape(GraphicsNode node,Color color) {
		TracningPaintingProperty tracningPaintingProperty = new TracningPaintingProperty();
		
		GeneralPath localGeneralPath = new GeneralPath();

		double xSelf = node.getXSelf();
		double ySelf = node.getYSelf();

		TreeDrawUnit drawUnit = node.getDrawUnit();

		localGeneralPath.moveTo(xSelf, ySelf);

		drawUnit.setNodeSelected(true);

		GraphicsNode tempNode = node;
		while (tempNode.getParentCount() > 0) {
			double currentAngle = tempNode.getAngleIfNeeded();

			tempNode = (GraphicsNode) tempNode.getParent();

			double radicus = tempNode.getRadicusIfNeeded();
			double parentAngle = tempNode.getAngleIfNeeded();

			
			GeneralPath produceSprial = configGneralPath(radicus,Math.max(currentAngle, parentAngle), -Math.abs(currentAngle - parentAngle));

			localGeneralPath.append(produceSprial, true);
		}

		tracningPaintingProperty.path = localGeneralPath;
		tracningPaintingProperty.pointOfNode = new Point2D.Double(node.getXSelf(), node.getYSelf());
		tracningPaintingProperty.fillColor = color;

		return tracningPaintingProperty;
	}
	
	protected abstract GeneralPath configGneralPath(double radicus, double lowAngle, double extent) ;
	
	protected GeneralPath produceSprial(double startDeg, double extendDeg, double alpha, double beta) {
		GeneralPath generalPath4Sprial = new GeneralPath(GeneralPath.WIND_NON_ZERO,1024);
		final int numOfPoints2draw = 1000;
		double eachDeg = extendDeg / numOfPoints2draw;
		for (int i = 0; i < numOfPoints2draw; i++) {
			double currentDeg = startDeg + eachDeg * i;
			Double point = GuiCalculator.calculateSpiralLocation(alpha, beta, currentDeg, centerX, centerY);
			if (i == 0) {
				generalPath4Sprial.reset();
				generalPath4Sprial.moveTo(point.getX(), point.getY());
			} else {
				generalPath4Sprial.lineTo(point.getX(), point.getY());
			}
		}
		
		Double point = GuiCalculator.calculateSpiralLocation(alpha, beta, startDeg + extendDeg, centerX, centerY);
		generalPath4Sprial.lineTo(point.getX(), point.getY());
		return generalPath4Sprial;
	}

	/**
	 * If you want to draw a global spiral ring.
	 * 
	 * <pre>
	 * SprialLayoutProperty circularLayoutPropertiy = treeLayoutProperties.getSprialLayoutPropertiy();
	 * double totolDeg = circularLayoutPropertiy.getGlobalExtendingDegree();
	 * double eachDeg = totolDeg / numOfPoints2draw;
	 * </pre>
	 * 
	 * @param startDeg 起始的角度
	 * @param extendDeg 延伸的角度
	 * @param minAlpha 最小的螺旋线的alpha
	 * @param minBeta 最小的螺旋线的beta
	 * @param maxAlpha 最大的螺旋线alpha
	 * @param maxBeta 最大的螺旋线beta
	 * @return 
	 */
	protected GeneralPath produceSprialRing(double startDeg, double extendDeg, 
			double minAlpha, double minBeta,
			double maxAlpha, double maxBeta) {

		GeneralPath generalPath4Sprial = new GeneralPath(GeneralPath.WIND_NON_ZERO,1024);
		final int numOfPoints2draw = 1000;
		double eachDeg = extendDeg / numOfPoints2draw;
		for (int i = 0; i < numOfPoints2draw; i++) {
			double currentDeg = startDeg + eachDeg * i;
			Double point = GuiCalculator.calculateSpiralLocation(minAlpha, minBeta, currentDeg, centerX, centerY);
			if (i == 0) {
				generalPath4Sprial.reset();
				generalPath4Sprial.moveTo(point.getX(), point.getY());
			} else {
				generalPath4Sprial.lineTo(point.getX(), point.getY());
			}
		}

		for (int i = numOfPoints2draw - 1; i > -1; i--) {
			double currentDeg = startDeg + eachDeg * i;
			Double point = GuiCalculator.calculateSpiralLocation(maxAlpha, maxBeta, currentDeg, centerX, centerY);
			generalPath4Sprial.lineTo(point.getX(), point.getY());
		}

		generalPath4Sprial.closePath();
		
		return generalPath4Sprial;
	}
}
