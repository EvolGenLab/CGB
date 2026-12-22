package egps.module.ncov.gui.tree.annotation;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.tree.TreePropertyCalculator;

public class DrawPropLeafNameAnno extends AnnotationRender{
	final Color color;
	
	public DrawPropLeafNameAnno(Color color, GraphicsNode node) {
		super(node);
		this.color = color;
	}

	@Override
	public void drawAnnotation(Graphics2D g2d) {
		throw new UnsupportedOperationException();
	}
	
	public Color getColor() {
		return color;
	}
	
	public List<GraphicsNode> getLeaves() {
		return TreePropertyCalculator.getLeaves(node);
	}

	public GraphicsNode getCurrentGraphicsNode() {
		return node;
	}

}
