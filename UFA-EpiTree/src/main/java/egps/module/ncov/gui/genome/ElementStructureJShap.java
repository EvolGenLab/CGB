package egps.module.ncov.gui.genome;

import java.awt.geom.RoundRectangle2D;
import java.util.List;

import egps.module.ncov.model.genome.Ncov2019GenomePaintElement;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElementModelItem;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElements;

public class ElementStructureJShap extends Ncov2019GenomeJShap {

    private ElementStructure elementStructure;
    public static final String STARTWITH = "PF";

    public ElementStructureJShap(ElementStructure elementStructure) {

        this.elementStructure = elementStructure;
    }

    @Override
    public boolean contains(double x, double y) {
        Ncov2019GenomePaintElements paintElements = elementStructure.getPaintElements();
        if (paintElements == null) {
            return false;
        }
        List<Ncov2019GenomePaintElementModelItem> paintElementItems = paintElements.getGenomePaintElementItems();

        if (paintElementItems == null || paintElementItems.size() == 0) {
            return false;
        }

        for (Ncov2019GenomePaintElementModelItem paintElementItem : paintElementItems) {
            List<Ncov2019GenomePaintElement> genomeElementModels = paintElementItem.getGenomeElementModels();
            for (Ncov2019GenomePaintElement genomeElementModel : genomeElementModels) {
                RoundRectangle2D.Double roundRect = genomeElementModel.getRoundRect();
                if (roundRect.contains(x, y)) {
                    toolTip = genomeElementModel.getName() + " start: " + genomeElementModel.getNt_start() + " end: " + genomeElementModel.getNt_end();
                    StringBuffer sb = new StringBuffer();
                    String name = genomeElementModel.getName();
                    sb.append("Name: ").append(name).append("<br>");
                    String gene = genomeElementModel.getGene();
                    sb.append("Gene: ").append(gene).append("<br>");
                    int start = genomeElementModel.getAa_start();
                    int end = genomeElementModel.getAa_end();
                    sb.append("Aa_position: ").append(start).append("...").append(end).append("<br>");
                    int nt_start = genomeElementModel.getNt_start();
                    int nt_end = genomeElementModel.getNt_end();
                    sb.append("Nt_position: ").append(nt_start).append("...").append(nt_end).append("<br>");
                    String pfam_idOrCDD_id = genomeElementModel.getPfam_IdOrCDD_Id();
                    String text = pfam_idOrCDD_id.toUpperCase().startsWith(STARTWITH) ? "Pfam_ID: " : "CDD_ID: ";
                    sb.append(text).append(pfam_idOrCDD_id).append("<br>");
                    String note = genomeElementModel.getNote().replace("\"", "");
                    sb.append("Note: ").append(note);
                    toolTip = sb.toString();
                    return true;
                }
            }
        }

        return false;
    }

}
