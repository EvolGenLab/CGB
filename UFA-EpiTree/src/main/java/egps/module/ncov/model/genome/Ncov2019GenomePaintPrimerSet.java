package egps.module.ncov.model.genome;

import java.util.List;

/**
 * 绘制引物的信息
 */
public class Ncov2019GenomePaintPrimerSet {

    private String trackName;
    private float trackNameXLocation;
    private float trackNameYLocation;
    private String header;

  //primers信息
    private List<Ncov2019GenomePaintPrimers> primers;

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

	public String getHeader() {
		return header;
	}

	public void setHeader(String header) {
		this.header = header;
	}

	public List<Ncov2019GenomePaintPrimers> getPrimers() {
		return primers;
	}

	public void setPrimers(List<Ncov2019GenomePaintPrimers> primers) {
		this.primers = primers;
	}

    
}
