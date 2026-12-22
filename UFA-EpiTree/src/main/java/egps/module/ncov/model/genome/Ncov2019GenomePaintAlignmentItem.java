package egps.module.ncov.model.genome;

import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * 存储一行alignment信息
 */
public class Ncov2019GenomePaintAlignmentItem {

    private String alignmentName;

    private Rectangle2D.Double alignmentNameLocation;//alignment名称位置

    private List<Ncov2019GenomePaintAlignmentNucleotide> sequence;//sequences序列信息

	public String getAlignmentName() {
		return alignmentName;
	}

	public void setAlignmentName(String alignmentName) {
		this.alignmentName = alignmentName;
	}

	public Rectangle2D.Double getAlignmentNameLocation() {
		return alignmentNameLocation;
	}

	public void setAlignmentNameLocation(Rectangle2D.Double alignmentNameLocation) {
		this.alignmentNameLocation = alignmentNameLocation;
	}

	public List<Ncov2019GenomePaintAlignmentNucleotide> getSequence() {
		return sequence;
	}

	public void setSequence(List<Ncov2019GenomePaintAlignmentNucleotide> sequence) {
		this.sequence = sequence;
	}

    
}
