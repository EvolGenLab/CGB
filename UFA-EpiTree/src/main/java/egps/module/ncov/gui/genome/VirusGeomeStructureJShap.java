package egps.module.ncov.gui.genome;

import java.awt.geom.Rectangle2D;
import java.util.List;

import egps.module.ncov.model.genome.PaintVirusStrainsInfo;

public class VirusGeomeStructureJShap extends Ncov2019GenomeJShap {

    private VirusGenomeStructure virusGenomeStructure;

    public VirusGeomeStructureJShap(VirusGenomeStructure virusGenomeStructure) {
        this.virusGenomeStructure = virusGenomeStructure;
    }

    @Override
    public boolean contains(double x, double y) {
        List<PaintVirusStrainsInfo> secondPaintBlocks = virusGenomeStructure.getSecondPaintBlocks();
        if (secondPaintBlocks == null) {
            return false;
        }
        for (PaintVirusStrainsInfo secondPaintBlock : secondPaintBlocks) {
            Rectangle2D.Double rectangle = secondPaintBlock.getRectangle();
            if (rectangle.contains(x, y)) {
                toolTip = "startPose: " + secondPaintBlock.getStartPose() + " endPose: " + (secondPaintBlock.getEndPose() - 1);
                return true;
            }
        }
        return false;
    }

}
