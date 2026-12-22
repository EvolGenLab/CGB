package egps.module.ncov.gui.genome;

import java.awt.geom.Rectangle2D.Double;
import java.util.List;

import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.model.genome.Ncov2019GenomePaintBar;
import egps.module.ncov.model.genome.Ncov2019GenomePaintLine;

public class Ncov2019GenomeBarJShap extends Ncov2019GenomeJShap {

    private Ncov2019GenomeBarPlot ncov2019GenomeBarPlot;

    private int pos;

    public Ncov2019GenomeBarJShap(Ncov2019GenomeBarPlot ncov2019GenomeBarPlot) {

        this.ncov2019GenomeBarPlot = ncov2019GenomeBarPlot;
    }

    @Override
    public boolean contains(double x, double y) {
        Ncov2019GenomePaintBar genomePaintBar = ncov2019GenomeBarPlot.getPaintBar();

        if (genomePaintBar == null) {
            return false;
        }
        List<Ncov2019GenomePaintLine> paintLines = genomePaintBar.getNcov2019GenomePaintLine();
        double maxHeight = genomePaintBar.getMaxHeight();
        Double aDouble = new Double();

        for (Ncov2019GenomePaintLine paintLine : paintLines) {
            Double rect = paintLine.getRect();
            // aDouble.setRect(rect.getX(), blinkTopSpaceLength, rect.getWidth() , maxHeight);
//            aDouble.setRect(rect.getX() - 2, rect.getY() - 5, rect.getWidth() + 4, maxHeight + 5);
            
            //识别区高度都加了3，为了让频率极低的bar的tooltip显示能更加灵敏
            aDouble.setRect(rect.getX()-2 , rect.getY()-3, rect.getWidth()+4, rect.getHeight()+3);

            if (aDouble.contains(x, y)) {
                Ncov2019GenomeDataModel dataModel = ncov2019GenomeBarPlot.getDataModel();
//                MutationFrequencyTooltip mutationFrequencyTooltip = dataModel.getMutationFrequencyTooltip();
//                toolTip = mutationFrequencyTooltip.getTooltipString(paintLine.getPos());
                toolTip="";
                this.pos = paintLine.getPos();
                return true;
            }
        }


        return false;
    }

    public int getPos() {
        return pos;
    }
}
