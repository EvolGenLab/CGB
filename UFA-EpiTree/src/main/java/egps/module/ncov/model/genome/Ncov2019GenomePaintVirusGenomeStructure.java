package egps.module.ncov.model.genome;

import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class Ncov2019GenomePaintVirusGenomeStructure {


    private String trackName;

    private float trackNameXLocation;
    private float trackNameYLocation;

    private Line2D.Double tickLine;

    private List<Scale> xAxisLocations;

    private List<PaintVirusStrainsInfo> firstPaintBlockColors;

    private List<PaintVirusStrainsInfo> secondPaintBlockColors;

    private List<Rectangle2D.Double> secondBlankBlock;

    private Line2D.Double starSlashtLine;

    private Line2D.Double endSlashtLine;

    private DragedRealPaintRegionData regionData;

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

	public Line2D.Double getTickLine() {
		return tickLine;
	}

	public void setTickLine(Line2D.Double tickLine) {
		this.tickLine = tickLine;
	}

	public List<Scale> getXAxisLocations() {
		return xAxisLocations;
	}

	public void setXAxisLocations(List<Scale> xAxisLocations) {
		this.xAxisLocations = xAxisLocations;
	}

	public List<PaintVirusStrainsInfo> getFirstPaintBlockColors() {
		return firstPaintBlockColors;
	}

	public void setFirstPaintBlockColors(List<PaintVirusStrainsInfo> firstPaintBlockColors) {
		this.firstPaintBlockColors = firstPaintBlockColors;
	}

	public List<PaintVirusStrainsInfo> getSecondPaintBlockColors() {
		return secondPaintBlockColors;
	}

	public void setSecondPaintBlockColors(List<PaintVirusStrainsInfo> secondPaintBlockColors) {
		this.secondPaintBlockColors = secondPaintBlockColors;
	}

	public List<Rectangle2D.Double> getSecondBlankBlock() {
		return secondBlankBlock;
	}

	public void setSecondBlankBlock(List<Rectangle2D.Double> secondBlankBlock) {
		this.secondBlankBlock = secondBlankBlock;
	}

	public Line2D.Double getStarSlashtLine() {
		return starSlashtLine;
	}

	public void setStarSlashtLine(Line2D.Double starSlashtLine) {
		this.starSlashtLine = starSlashtLine;
	}

	public Line2D.Double getEndSlashtLine() {
		return endSlashtLine;
	}

	public void setEndSlashtLine(Line2D.Double endSlashtLine) {
		this.endSlashtLine = endSlashtLine;
	}

	public DragedRealPaintRegionData getRegionData() {
		return regionData;
	}

	public void setRegionData(DragedRealPaintRegionData regionData) {
		this.regionData = regionData;
	}
    
    

}
