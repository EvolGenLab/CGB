package egps.module.ncov.model.genome;

import java.awt.geom.Rectangle2D;

public class DragedRealPaintRegionData {

	private Rectangle2D.Double rectangle;

	private Triangle startTriangle;

	private Triangle endTriangle;

	public Rectangle2D.Double getRectangle() {
		return rectangle;
	}

	public void setRectangle(Rectangle2D.Double rectangle) {
		this.rectangle = rectangle;
	}

	public Triangle getStartTriangle() {
		return startTriangle;
	}

	public void setStartTriangle(Triangle startTriangle) {
		this.startTriangle = startTriangle;
	}

	public Triangle getEndTriangle() {
		return endTriangle;
	}

	public void setEndTriangle(Triangle endTriangle) {
		this.endTriangle = endTriangle;
	}

	
}
