package egps.module.ncov.calculator;

import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;
import egps.module.ncov.io.ReaderDoMain;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElement;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElementModelItem;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElements;
import egps.module.ncov.model.genome.VirusStrainsInfo;

/**
 * 需要注意的是当绘制ElementStructure的位置信息的时候,包含起始位置(左闭右闭原则)
 *
 * @author mhl
 */
public class CalculatorElementStructure implements LocationCalculator<Ncov2019GenomePaintElements> {

    private SarsCov2ViewerController controller;
    private final int lineHeight = 2;
    private double blinkTopSpaceLength = 10; // 顶部留白
    private final int genomeElementModelItemsDist = 5;
    private VirusStrainsInfo virusInfo;
    private List<Ncov2019GenomePaintElementModelItem> genomeElementModelItems = new ArrayList<>();

    public CalculatorElementStructure(SarsCov2ViewerController controller) {
        this.controller = controller;
        this.virusInfo = this.controller.getVirusInfo();
        //   initialDataTest();
        initialData();
    }

    /**
     * 初始化绘制ElementStructure图形的数据
     */
    public void initialData() {
        genomeElementModelItems.clear();
        Ncov2019GenomePaintElementModelItem genomeElementModelItem;
        try {
            ReaderDoMain readerDoMain = new ReaderDoMain();
            genomeElementModelItem = readerDoMain.parse();
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }
        genomeElementModelItems.add(genomeElementModelItem);
    }

    public List<Ncov2019GenomePaintElementModelItem> getGenomeElementModelItems() {
        return genomeElementModelItems;
    }

    public void setGenomeElementModelItems(Ncov2019GenomePaintElementModelItem ncov2019GenomePaintElementModelItems) {
        genomeElementModelItems.clear();
        genomeElementModelItems.add(ncov2019GenomePaintElementModelItems);
    }

    @Override
    public Ncov2019GenomePaintElements calculatePaintingLocations(Ncov2019GenomeDrawProperties drawProperties,
                                                                  Ncov2019GenomeDataModel dataModel, int width, int height) {
        int charHeight = drawProperties.getCharHeight();
        int drawStart = drawProperties.getDrawStart();
        int drawEnd = drawProperties.getDrawEnd();
        double availableWidth = width - BLINKLEFTSPACELENGTH - BLINKRIGHTSPACELENGTH;
        int showCountlength = drawEnd - drawStart;
        double xRange = availableWidth / showCountlength;

        List<Ncov2019GenomePaintElementModelItem> resultElementModelItems = new ArrayList<>();
        for (int i = 0; i < genomeElementModelItems.size(); i++) {
            Ncov2019GenomePaintElementModelItem resultElementModelItem = new Ncov2019GenomePaintElementModelItem();
            List<Ncov2019GenomePaintElement> resultElementModels = new ArrayList<>();

            Ncov2019GenomePaintElementModelItem genomeElementModelItem = genomeElementModelItems.get(i);
            List<Ncov2019GenomePaintElement> genomeElementModels = genomeElementModelItem.getGenomeElementModels();
            for (Ncov2019GenomePaintElement genomeElementModel : genomeElementModels) {
                Ncov2019GenomePaintElement resultElementModel = genomeElementModel.cloneThis();
                
                RoundRectangle2D.Double rectangle = new RoundRectangle2D.Double();
                int startLocation = resultElementModel.getNt_start();
                int endLocation = resultElementModel.getNt_end() + 1;
                if (startLocation > drawEnd || endLocation < drawStart) {
                    continue;
                }
                double x1 = startLocation >= drawStart ? BLINKLEFTSPACELENGTH + (startLocation - drawStart) * xRange : BLINKLEFTSPACELENGTH - (drawStart - startLocation) * xRange;
                double lineWidth = (endLocation - startLocation) * xRange;
                double y1 = blinkTopSpaceLength + i * lineHeight + genomeElementModelItemsDist * i;
                rectangle.setRoundRect(x1, y1, lineWidth, charHeight, charHeight, charHeight);
                resultElementModel.setRoundRect(rectangle);
                resultElementModel.setColor(virusInfo.getColorByPosition(endLocation));
                resultElementModels.add(resultElementModel);
            }
            resultElementModelItem.setGenomeElementModels(resultElementModels);
            resultElementModelItems.add(resultElementModelItem);
        }

        Ncov2019GenomePaintElements paintElements = new Ncov2019GenomePaintElements();
        paintElements.setTrackName(KEYDOMAINSTRACK);
        paintElements.setTrackNameXLocation(10);
        paintElements.setTrackNameYLocation(BLINKTOPSPACELENGTH);
        paintElements.setGenomePaintElementItems(resultElementModelItems);
        return paintElements;
    }

}
