package egps.module.ncov.model.genome;

import java.util.List;

/**
 * 绘制Element的信息
 */
public class Ncov2019GenomePaintElements {

    private List<Ncov2019GenomePaintElementModelItem> genomePaintElementItems;
    private String trackName;
    private float trackNameXLocation;
    private float trackNameYLocation;
	public List<Ncov2019GenomePaintElementModelItem> getGenomePaintElementItems() {
		return genomePaintElementItems;
	}
	public void setGenomePaintElementItems(List<Ncov2019GenomePaintElementModelItem> genomePaintElementItems) {
		this.genomePaintElementItems = genomePaintElementItems;
	}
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

    
    
}
