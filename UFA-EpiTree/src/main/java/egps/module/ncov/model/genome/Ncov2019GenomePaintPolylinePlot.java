package egps.module.ncov.model.genome;

import java.awt.geom.Line2D;
import java.util.List;

public class Ncov2019GenomePaintPolylinePlot {
	private String trackName;

	private float trackNameXLocation;
	private float trackNameYLocation;
	private Line2D.Double xLine;// 横坐标线段

	private Line2D.Double yLine;// 纵坐标线段

	private List<Scale<Integer>> xAxisLocations; // 横坐标刻度

	private List<Scale<Double>> yAxisLocations;// 纵坐标刻度

	/**
	 * 具体的内容线段，现在是五条
	 */
	private List<Ncov2019GenomePaintPolyLine> ncov2019GenomePaintPolyLine;

	public String getTrackName() {
		return trackName;
	}

	public void setTrackName(String trackName) {
		this.trackName = trackName;
	}

	public float getTrackNameXLocation() {
		return trackNameXLocation;
	}

	public void setTrackNameXLocation(float trackNameXLocation) {
		this.trackNameXLocation = trackNameXLocation;
	}

	public float getTrackNameYLocation() {
		return trackNameYLocation;
	}

	public void setTrackNameYLocation(float trackNameYLocation) {
		this.trackNameYLocation = trackNameYLocation;
	}

	public Line2D.Double getxLine() {
		return xLine;
	}

	public void setxLine(Line2D.Double xLine) {
		this.xLine = xLine;
	}

	public Line2D.Double getyLine() {
		return yLine;
	}

	public void setyLine(Line2D.Double yLine) {
		this.yLine = yLine;
	}

	public List<Scale<Integer>> getxAxisLocations() {
		return xAxisLocations;
	}

	public void setxAxisLocations(List<Scale<Integer>> xAxisLocations) {
		this.xAxisLocations = xAxisLocations;
	}

	public List<Scale<Double>> getyAxisLocations() {
		return yAxisLocations;
	}

	public void setyAxisLocations(List<Scale<Double>> yAxisLocations) {
		this.yAxisLocations = yAxisLocations;
	}

	public List<Ncov2019GenomePaintPolyLine> getNcov2019GenomePaintPolyLine() {
		return ncov2019GenomePaintPolyLine;
	}

	public void setNcov2019GenomePaintPolyLine(List<Ncov2019GenomePaintPolyLine> ncov2019GenomePaintPolyLine) {
		this.ncov2019GenomePaintPolyLine = ncov2019GenomePaintPolyLine;
	}

}
