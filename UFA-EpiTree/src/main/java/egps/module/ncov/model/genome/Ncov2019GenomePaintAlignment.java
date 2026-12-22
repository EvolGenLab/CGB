package egps.module.ncov.model.genome;

import java.util.List;

/**
 * 用于存储全部Ncov2019GenomePaintAlignmentItems的信息
 */
public class Ncov2019GenomePaintAlignment {
    private List<Ncov2019GenomePaintAlignmentItem> paintAlignmentItems;

	public List<Ncov2019GenomePaintAlignmentItem> getPaintAlignmentItems() {
		return paintAlignmentItems;
	}

	public void setPaintAlignmentItems(List<Ncov2019GenomePaintAlignmentItem> paintAlignmentItems) {
		this.paintAlignmentItems = paintAlignmentItems;
	}

    
}
