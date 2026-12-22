package egps.module.ncov.model.genome;

import java.util.List;

/**
 * 存错Ncov2019GenomeElementModel的集合信息,但是本身也可能会有多条信息
 */
public class Ncov2019GenomePaintElementModelItem {
    private List<Ncov2019GenomePaintElement> genomeElementModels;
    private String header;
	public List<Ncov2019GenomePaintElement> getGenomeElementModels() {
		return genomeElementModels;
	}
	public void setGenomeElementModels(List<Ncov2019GenomePaintElement> genomeElementModels) {
		this.genomeElementModels = genomeElementModels;
	}
	public String getHeader() {
		return header;
	}
	public void setHeader(String header) {
		this.header = header;
	}
    
    
}
