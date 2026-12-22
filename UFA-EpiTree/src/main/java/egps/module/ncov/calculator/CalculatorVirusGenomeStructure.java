package egps.module.ncov.calculator;

import java.awt.Color;
import java.awt.Point;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import egps.common.math.Tools;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;
import egps.module.ncov.model.genome.DragedRealPaintRegionData;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.model.genome.Ncov2019GenomePaintVirusGenomeStructure;
import egps.module.ncov.model.genome.PaintVirusStrainsInfo;
import egps.module.ncov.model.genome.Scale;
import egps.module.ncov.model.genome.ScaleAndTickNum;
import egps.module.ncov.model.genome.TicksHandler;
import egps.module.ncov.model.genome.Triangle;
import egps.module.ncov.model.genome.VirusStrainsInfo;

public class CalculatorVirusGenomeStructure implements LocationCalculator<Ncov2019GenomePaintVirusGenomeStructure> {

    private int paintColorHeight = 10;

    private int paintColorDistance = 10;

    private int colorDownMoveDist = 5;

    private int tick = 4;// 刻度尺长度

    private int metrics = 20; // 刻度与value的高度

    private SarsCov2ViewerController controller;

    private VirusStrainsInfo virusInfo;

    public CalculatorVirusGenomeStructure(SarsCov2ViewerController controller) {
        this.controller = controller;
        this.virusInfo = this.controller.getVirusInfo();
    }

    @Override
    public Ncov2019GenomePaintVirusGenomeStructure calculatePaintingLocations(
            Ncov2019GenomeDrawProperties drawProperties, Ncov2019GenomeDataModel dataModel, int width, int height) {

        int drawStart = drawProperties.getDrawStart();

        int drawEnd = drawProperties.getDrawEnd();

        Ncov2019GenomeDataModel newDataModel = dataModel.subGenomeDataModelBarPlot(drawStart - 1, drawEnd - 1);

        int dataLength = dataModel.getDataLength();

        double startDrawlocationY = BLINKTOPSPACELENGTH;

        Ncov2019GenomePaintVirusGenomeStructure paintBlock = calculatePaintColorBlock(newDataModel, dataLength, width,
                startDrawlocationY, drawStart, drawEnd);

        DragedRealPaintRegionData paintRegionData = calculatePaintRegionData(dataModel, width, startDrawlocationY,
                drawStart, drawEnd);

        paintBlock.setRegionData(paintRegionData);

        paintBlock.setTrackName(GENOMESTRUCTURETRACK);
        paintBlock.setTrackNameXLocation(10);
        paintBlock.setTrackNameYLocation(BLINKTOPSPACELENGTH);

        return paintBlock;
    }

    private DragedRealPaintRegionData calculatePaintRegionData(Ncov2019GenomeDataModel dataModel, double width,
                                                               double paintRegionLocationY, int drawStart, int drawEnd) {
        DragedRealPaintRegionData paintRegionData = new DragedRealPaintRegionData();

        double availableWidth = width - BLINKLEFTSPACELENGTH - BLINKRIGHTSPACELENGTH;

        int dataLength = dataModel.getDataLength();

        double perX = availableWidth / dataLength;

        double paintRegionLocationX = perX * drawStart + BLINKLEFTSPACELENGTH;

        double paintRegionWidth = perX * drawEnd + BLINKLEFTSPACELENGTH - paintRegionLocationX;

        // double paintRegionHeight = paintBarAndPaintBlockDist + paintColorHeight;
        double paintRegionHeight = paintColorHeight + paintColorDistance + metrics;

        Rectangle2D.Double rectangle = new Rectangle2D.Double(paintRegionLocationX, paintRegionLocationY,
                paintRegionWidth, paintRegionHeight);

        paintRegionData.setRectangle(rectangle);

        double triangleLocationY = paintRegionLocationY;

        Triangle startTriangle = new Triangle(new Point2D.Double(paintRegionLocationX, triangleLocationY));

        Triangle endTriangle = new Triangle(
                new Point2D.Double(paintRegionLocationX + paintRegionWidth, triangleLocationY));

        paintRegionData.setStartTriangle(startTriangle);

        paintRegionData.setEndTriangle(endTriangle);

        return paintRegionData;
    }

    private Ncov2019GenomePaintVirusGenomeStructure calculatePaintColorBlock(Ncov2019GenomeDataModel dataModel,
                                                                             int dataLength, double width, double startDrawlocationY, int drawStart, int drawEnd) {

        double availableWidth = width - BLINKLEFTSPACELENGTH - BLINKRIGHTSPACELENGTH;

        int showCountlength = drawEnd - drawStart;

        double showXRange = availableWidth / showCountlength;

        double totalXRange = availableWidth / dataLength;

        Ncov2019GenomePaintVirusGenomeStructure paintStructure = new Ncov2019GenomePaintVirusGenomeStructure();

        ArrayList<PaintVirusStrainsInfo> firstPaintBlockColors = new ArrayList<>();

        // 计算第一个colorBlock位置
        paintVirusStrainsInfo(firstPaintBlockColors, paintColorHeight, startDrawlocationY, totalXRange, 1, dataLength,
                false);

        paintStructure.setFirstPaintBlockColors(firstPaintBlockColors);

        ArrayList<PaintVirusStrainsInfo> secondPaintBlockColors = new ArrayList<>();

        double secondColorBlockStartDrawlocationY = startDrawlocationY + paintColorHeight + paintColorDistance + metrics
                + paintColorDistance + 10;
        // 计算第二个colorBlock位置
        paintVirusStrainsInfo(secondPaintBlockColors, paintColorHeight * 2, secondColorBlockStartDrawlocationY, showXRange,
                drawStart, drawEnd, true);

        paintStructure.setSecondPaintBlockColors(secondPaintBlockColors);

        List<Integer[]> calculateBlank = virusInfo.calculateBlank(dataLength);

        ArrayList<Rectangle2D.Double> paintBlanks = new ArrayList<Rectangle2D.Double>();

        //// 计算colorBlock留白区域位置
        calculatorBlanks(paintBlanks, calculateBlank, paintColorHeight * 2, secondColorBlockStartDrawlocationY,
                showXRange, drawStart, drawEnd);

        paintStructure.setSecondBlankBlock(paintBlanks);

        // 计算colorblock中刻度尺的位置
        double yAxisLocation = startDrawlocationY + paintColorHeight + paintColorDistance;

        paintStructure.setTickLine(
                new Line2D.Double(BLINKLEFTSPACELENGTH, yAxisLocation, width - BLINKRIGHTSPACELENGTH, yAxisLocation));

        List<Scale> xAxisLocations = new ArrayList<>();

        calculatorBlockScale(availableWidth, dataLength, yAxisLocation, xAxisLocations);

        paintStructure.setXAxisLocations(xAxisLocations);

        // 计算选中区域
        double perX = availableWidth / dataLength;

        double paintRegionLocationX = perX * drawStart + BLINKLEFTSPACELENGTH;

        double startSlashY = startDrawlocationY + paintColorHeight + paintColorDistance + metrics;

        paintStructure.setStarSlashtLine(new Line2D.Double(paintRegionLocationX, startSlashY, BLINKLEFTSPACELENGTH,
                secondColorBlockStartDrawlocationY));

        double paintRegionLocationX1 = perX * drawEnd + BLINKLEFTSPACELENGTH;

        paintStructure.setEndSlashtLine(new Line2D.Double(paintRegionLocationX1, startSlashY,
                width - BLINKRIGHTSPACELENGTH, secondColorBlockStartDrawlocationY));

        return paintStructure;
    }

    private void calculatorBlanks(ArrayList<Rectangle2D.Double> paintBlanks, List<Integer[]> calculateBlank,
                                  int paintColorHeight, double secondColorBlockStartDrawlocationY, double showXRange, int drawStart,
                                  int drawEnd) {
        Integer[] startPositions = calculateBlank.get(0);
        Integer[] endPositions = calculateBlank.get(1);

        for (int i = 0; i < startPositions.length; i++) {

            int startPos = startPositions[i] + 1;
            int endPos = endPositions[i];

            if (!(endPos < drawStart || startPos > drawEnd)) {
                if (startPos < drawStart && endPos >= drawStart) {
                    startPos = drawStart;
                }
                if (endPos > drawStart && endPos > drawEnd) {
                    endPos = drawEnd;
                }

                double x1 = (startPos - drawStart) * showXRange + BLINKLEFTSPACELENGTH;

                double y1 = secondColorBlockStartDrawlocationY;

                double width1 = (endPos - startPos) * showXRange;

                paintBlanks.add(new Rectangle2D.Double(x1, y1, width1, paintColorHeight));
            }

        }

    }

    private void calculatorBlockScale(double availableWidth, int dataLength, double yAxisLocation,
                                      List<Scale> xAxisLocations) {
        ScaleAndTickNum calculatorScaleAndTikcNumber = calculatorScaleAndTiksNumber(dataLength);

        int scale = (int) calculatorScaleAndTikcNumber.getScale();

        double per = availableWidth / dataLength;

        for (int i = 1; i <= dataLength; i++) {

//			
//			if (drawStart == i && i != 0) {
//				continue;
//			}

            if (i % scale == 0 || i == 1) {

                Scale scaleX = new Scale();

                double xAxisLocation = per * i + BLINKLEFTSPACELENGTH;

                scaleX.setLine(new Line2D.Double(xAxisLocation, yAxisLocation, xAxisLocation, yAxisLocation + tick));

                scaleX.setAxisValue(Tools.formatInteger(i));

                scaleX.setValueLocation(new Point2D.Double(xAxisLocation, yAxisLocation + metrics));

                xAxisLocations.add(scaleX);
            }

        }
    }

    private void paintVirusStrainsInfo(ArrayList<PaintVirusStrainsInfo> paintVirusStrainsInfos, double paintColorHeight,
                                       double startDrawlocationY, double xRange, int drawStart, int drawEnd, boolean isDrawName) {

        String[] geneNames = virusInfo.getGeneNames();

        Integer[] startPoses = virusInfo.getStartPoses();

        Integer[] endPoses = virusInfo.getEndPoses();

        Integer[] listOfNucleotideUsedTwice = virusInfo.getListOfNucleotideUsedTwice();

        Color[] colors = virusInfo.getColors();

        for (int i = 0; i < geneNames.length; i++) {
            int startPose = startPoses[i];
            int endPose = endPoses[i] + 1;
            int nucleotideUsedTwice = listOfNucleotideUsedTwice[i];
            if (!(endPose < drawStart || startPose > drawEnd)) {
                paintVirusStrainsInfos.add(paintVirusStrainsInfo(startPose, endPose, geneNames[i], colors[i], nucleotideUsedTwice,
                        xRange, paintColorHeight, startDrawlocationY, drawStart, drawEnd, isDrawName));
            }
        }
    }

    private PaintVirusStrainsInfo paintVirusStrainsInfo(int startPose, int endPose, String geneName, Color color,
                                                        int nucleotideUsedTwice, double xRange, double paintColorHeight, double startDrawlocationY, int drawStart,
                                                        int drawEnd, boolean isDrawName) {

        if (endPose < drawStart || startPose > drawEnd) {
            return null;
        }
        PaintVirusStrainsInfo paintInfo = new PaintVirusStrainsInfo();
        paintInfo.setStartPose(startPose);
        paintInfo.setEndPose(endPose);

        if (startPose < drawStart) {
            startPose = drawStart;
        }
        if (endPose > drawStart && endPose > drawEnd) {
            endPose = drawEnd;
        }
        double x1 = (startPose - drawStart) * xRange + BLINKLEFTSPACELENGTH;
        //  double x1 = startPose >= drawStart ?(startPose - drawStart) * xRange + BLINKLEFTSPACELENGTH : BLINKLEFTSPACELENGTH - (drawStart - startPose) * xRange;

        double y1 = startDrawlocationY;

        if (nucleotideUsedTwice != -1) {
            y1 += colorDownMoveDist;
        }
        double width1 = (endPose - startPose) * xRange;

        paintInfo.setRectangle(new Rectangle2D.Double(x1, y1, width1, paintColorHeight));


        if (isDrawName) {
            paintInfo.setGeneName(geneName);
        }

        paintInfo.setNameLocationX((float) (width1 / 2 + x1));

        paintInfo.setNameLocationY((float) (paintColorHeight / 2 + y1));

        paintInfo.setColor(color);

        return paintInfo;

    }

    private ScaleAndTickNum calculatorScaleAndTiksNumber(int countLength) {

        ScaleAndTickNum scaleAndTickNum = new ScaleAndTickNum();

        TicksHandler ticksHandler = new TicksHandler();

        int[] scales = ticksHandler.getScalesX();

        int minTickNum = ticksHandler.getMinTickNumX();

        int maxTickNum = ticksHandler.getMaxTickNumX();
        int scale = 0;
        int tickNum = 0;
        for (int i = 0; i < scales.length; i++) {
            scale = scales[i];
            int numOfTicks = countLength / scale;
            if (numOfTicks >= minTickNum && numOfTicks <= maxTickNum) {
                tickNum = numOfTicks;
                break;
            }

            if (numOfTicks < minTickNum) {
                tickNum = numOfTicks;
            }

            if (numOfTicks > maxTickNum) {
                break;
            }

        }
        scaleAndTickNum.setScale(scale);

        scaleAndTickNum.setTickNum(tickNum);
        return scaleAndTickNum;
    }

    public int caculatorDrawLocation(Ncov2019GenomeDataModel dataModel, Point point, double width, double height) {

        int x = point.x - BLINKLEFTSPACELENGTH;

        if (x <= 0) {
            return 1;
        }
        double availableWidth = width - BLINKLEFTSPACELENGTH - BLINKRIGHTSPACELENGTH;
        int dataLength = dataModel.getDataLength();

        if (x >= availableWidth) {

            return dataLength + 1;
        }

        double perX = availableWidth / dataLength;

        int drawLocation = (int) (x / perX);

        return drawLocation + 1;
    }

}
