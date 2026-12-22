package egps.module.ncov.calculator;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import egps.bosscode.GetSequence;
import egps.module.msaoperator.alignment.sequence.SequenceI;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.genome.LeftGenomeBrowser;
import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;
import egps.module.ncov.gui.genome.Ncov2019GenomerAlignment;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.model.genome.Ncov2019GenomePaintAlignment;
import egps.module.ncov.model.genome.Ncov2019GenomePaintAlignmentItem;
import egps.module.ncov.model.genome.Ncov2019GenomePaintAlignmentNucleotide;
import egps.module.ncov.model.genome.SequenceBaseColorEnum;
import egps.module.ncov.model.genome.Triangle;

public class CalculatorAlignment implements LocationCalculator<Ncov2019GenomePaintAlignment> {

    private double seqNameWidth = LocationCalculator.BLINKLEFTSPACELENGTH;
    private SarsCov2ViewerController controller;
    protected final String indel = "-";

    public CalculatorAlignment(SarsCov2ViewerController controller) {
        this.controller = controller;
    }

    @Override
    public Ncov2019GenomePaintAlignment calculatePaintingLocations(Ncov2019GenomeDrawProperties drawProperties,
                                                                   Ncov2019GenomeDataModel dataModel, int width, int height) {

        int drawStart = drawProperties.getDrawStart();
        int drawEnd = drawProperties.getDrawEnd();
        if (drawStart == drawEnd) {
            return null;
        }
        Ncov2019GenomePaintAlignment paintAlignment = new Ncov2019GenomePaintAlignment();
        double availableWidth = width - BLINKLEFTSPACELENGTH - BLINKRIGHTSPACELENGTH;
        int showCountlength = drawEnd - drawStart;
        double xRange = availableWidth / showCountlength;
        double charHeight = drawProperties.getCharHeight();
        double charWidth = drawProperties.getCharWidth();

        GetSequence sequence = dataModel.getSequence();
        LeftGenomeBrowser leftGenomeBrowser = controller.getLeftGenomeBrowser();
        if (leftGenomeBrowser.getRdbtnNeclotide().isSelected()) {
            calculatorNucleotide(paintAlignment, drawStart, drawEnd, charWidth, xRange, charHeight, sequence);
        } else {
            calculatorProteinSequence(paintAlignment, drawStart, drawEnd, charWidth, xRange, charHeight, sequence);
        }
        return paintAlignment;
    }

    /**
     * 计算蛋白质位置绘制区域
     *
     * @Author: mhl
     */
    public void calculatorProteinSequence(Ncov2019GenomePaintAlignment paintAlignment, int drawStart, int drawEnd, double charWidth, double xRange, double charHeight, GetSequence sequence) {
        Ncov2019GenomerAlignment genomerAlignment = controller.getNcov2019GenomeMain().getGenomerAlignment();
        double threeXRange = xRange * 3;
        boolean drawAlignmentNucleotide = threeXRange >= charWidth;
        genomerAlignment.isDrawAlignmentNucleotide(drawAlignmentNucleotide);
        genomerAlignment.setSingleSequenceWidth(threeXRange);
        List<Ncov2019GenomePaintAlignmentItem> paintAlignmentItems = new ArrayList<>();
        List<List<SequenceI>> proteinSeqs = sequence.returnProteinSequence(drawStart - 1, drawEnd - 1);

        if (proteinSeqs == null || proteinSeqs.size() == 0) {
            return;
        }
        int[] bothEndsCodonLack = sequence.getBothEndsCodonLack();
        int[] bothSecondEndsCodonLack = sequence.getBothSecondEndsCodonLack();

        List<List<Integer>> gapPoses = new ArrayList<>(); //存储所有gap位置
        List<List<List<Character>>> gapBases = new ArrayList<>(); //存储gap的碱基
        for (List<SequenceI> singlePro : proteinSeqs) {
            sequence.ridGap(singlePro);
            gapPoses.add(sequence.getGapPos());
            gapBases.add(sequence.getGapBase());
        }
        int proteinSeqSize = proteinSeqs.size();
        List<SequenceI> sequenceIS = proteinSeqs.get(0);
        int size = sequenceIS.size();
        int yOffset = 0;
        for (int i = 0; i < size; i++) { //总行数
            yOffset += charHeight;
            Ncov2019GenomePaintAlignmentItem paintAlignmentItem = new Ncov2019GenomePaintAlignmentItem();
            List<Ncov2019GenomePaintAlignmentNucleotide> sequences = new ArrayList<>();
            double x1 = 0;
            double y1 = yOffset;
            double w = seqNameWidth;
            for (int k = 0; k < proteinSeqSize; k++) { //总个体数
                List<SequenceI> proteinSeq = proteinSeqs.get(k);
                List<Integer> gapPos = gapPoses.get(k);
                List<List<Character>> gapBase = gapBases.get(k);
                SequenceI sequenceI = proteinSeq.get(i);
                int startRes = sequenceI.getStartRes() + 1;
                int startPro = sequenceI.getStartPro();
                double xOffset = 0;
                double tempStart = (startRes > drawStart ? startRes - drawStart : 0) * xRange + BLINKLEFTSPACELENGTH;
                int showSeqLength = sequenceI.getLength();
                for (int j = 0; j < showSeqLength; j++) { //每个个体的列数
                    double x2 = tempStart + xOffset;
                    Ncov2019GenomePaintAlignmentNucleotide paintAlignmentSequence = new Ncov2019GenomePaintAlignmentNucleotide();
                    paintAlignmentSequence.setProteinName(sequenceI.getProteinName());
                    String tempCharSeq = sequenceI.getCharAt(j) + "";
                    paintAlignmentSequence.setCharSeq(tempCharSeq);
                    int location = startPro + j + 1;
                    paintAlignmentSequence.setProLocation(location);
                    double seqWidth;
                    if (j == 0 && k == 0 && bothEndsCodonLack[0] != 0) {
                        int tempIndex = 3 - bothEndsCodonLack[0];
                        x2 -= xRange * bothEndsCodonLack[0];
                        seqWidth = tempIndex * xRange;
                    } else if (j == showSeqLength - 1 && k == 0 && bothSecondEndsCodonLack[1] != 0) {
                        int tempIndex = 3 - bothSecondEndsCodonLack[1];
                        seqWidth = tempIndex * xRange;
                    } else if (j == 0 && k == proteinSeqs.size() - 1 && bothSecondEndsCodonLack[0] != 0) {
                        int tempIndex = 3 - bothSecondEndsCodonLack[0];
                        x2 -= xRange * bothSecondEndsCodonLack[0];
                        seqWidth = tempIndex * xRange;
                    } else if (j == showSeqLength - 1 && k == proteinSeqs.size() - 1 && bothEndsCodonLack[1] != 0) {
                        int tempIndex = 3 - bothEndsCodonLack[1];
                        seqWidth = tempIndex * xRange;
                    } else {
                        seqWidth = threeXRange;
                    }

                    paintAlignmentSequence.setBaseColor(SequenceBaseColorEnum.getBaseColor(tempCharSeq));
                    //  paintAlignmentSequence.setSeqLocation(new Rectangle2D.Double(x2, y1, threeXRange, charHeight));
                    paintAlignmentSequence.setX(x2);
                    paintAlignmentSequence.setY(y1);
                    paintAlignmentSequence.setW(threeXRange);
                    paintAlignmentSequence.setH(charHeight);

                    //绘制三角形
                    if (drawAlignmentNucleotide) {
                        int gapPosSize = gapPos.size();
                        StringBuffer buffer = new StringBuffer();
                        for (int num = 0; num < gapPosSize; num++) {
                            Integer pos = gapPos.get(num);
                            if (pos + startPro + 1 == location) {
                                List<Character> characters = gapBase.get(i); //当前物种gap碱基信息
                                Character character = characters.get(num);
                                buffer.append(character);
                            }
                        }
                        String currentGapBase = buffer.toString().replace(indel, "").trim(); //当前位置的gapBase信息
                        if (currentGapBase != null && !"".equals(currentGapBase)) {
                            Point2D.Double p1 = new Point2D.Double(x2 + threeXRange, y1 + charHeight * 2 / 3);
                            Point2D.Double p2 = new Point2D.Double(x2 + threeXRange * 2 / 3, y1 + charHeight);
                            Point2D.Double p3 = new Point2D.Double(x2 + threeXRange, y1 + charHeight);
                            Triangle triangle = new Triangle(p1, p2, p3);
                            paintAlignmentSequence.setContainGapBase(true);
                            paintAlignmentSequence.setGapBase(currentGapBase);
                            paintAlignmentSequence.setTriangle(triangle);
                        }
                    }
                    sequences.add(paintAlignmentSequence);
                    xOffset += seqWidth;
                }
            }
            paintAlignmentItem.setAlignmentName(sequenceIS.get(i).getSeqName());
            paintAlignmentItem.setAlignmentNameLocation(new Rectangle2D.Double(x1, y1, w, charHeight));
            paintAlignmentItem.setSequence(sequences);
            paintAlignmentItems.add(paintAlignmentItem);

        }
        paintAlignment.setPaintAlignmentItems(paintAlignmentItems);
    }

    /**
     * 计算DNA位置信息
     *
     * @Author: mhl
     * @Date Created on: 2020-05-18 14:20
     */
    private void calculatorNucleotide(Ncov2019GenomePaintAlignment paintAlignment, int drawStart, int drawEnd, double charWidth, double xRange, double charHeight, GetSequence sequence) {

        Ncov2019GenomerAlignment genomeAlignment = controller.getNcov2019GenomeMain().getGenomerAlignment();
        boolean drawAlignmentNucleotide = xRange >= charWidth;
        genomeAlignment.isDrawAlignmentNucleotide(drawAlignmentNucleotide);
        genomeAlignment.setSingleSequenceWidth(xRange);
        List<Ncov2019GenomePaintAlignmentItem> paintAlignmentItems = new ArrayList<>();
        List<SequenceI> DNASeq = sequence.returnDNASequence(drawStart - 1, drawEnd - 1);
        sequence.ridGap(DNASeq);
        List<Integer> gapPos = sequence.getGapPos();
        List<List<Character>> gapBase = sequence.getGapBase();
        int startRes = DNASeq.get(0).getStartRes();
        int endRes = DNASeq.get(0).getEndRes();
        int yOffset = 0;
        // for (SequenceI sequenceI : DNASeq) {
        int size = DNASeq.size();
        for (int i = 0; i < size; i++) {
            SequenceI sequenceI = DNASeq.get(i);
            yOffset += charHeight;
            double x1 = 0;
            double y1 = yOffset;
            double w = seqNameWidth;
            Ncov2019GenomePaintAlignmentItem paintAlignmentItem = new Ncov2019GenomePaintAlignmentItem();
            paintAlignmentItem.setAlignmentName(sequenceI.getSeqName());
            paintAlignmentItem.setAlignmentNameLocation(new Rectangle2D.Double(x1, y1, w, charHeight));
            List<Ncov2019GenomePaintAlignmentNucleotide> sequences = new ArrayList<>();
            double xOffset = 0;
            for (int k = 0; k < endRes - startRes; k++) {
                double x2 = BLINKLEFTSPACELENGTH + xOffset;
                Ncov2019GenomePaintAlignmentNucleotide paintAlignmentSequence = new Ncov2019GenomePaintAlignmentNucleotide();
                String tempCharSeq = sequenceI.getCharAt(k) + "";
                paintAlignmentSequence.setCharSeq(tempCharSeq);
                int location = startRes + k + 1;
                paintAlignmentSequence.setProLocation(location);
                paintAlignmentSequence.setBaseColor(SequenceBaseColorEnum.getBaseColor(tempCharSeq));
                // paintAlignmentSequence.setSeqLocation(new Rectangle2D.Double(x2, y1, xRange, charHeight));
                paintAlignmentSequence.setX(x2);
                paintAlignmentSequence.setY(y1);
                paintAlignmentSequence.setW(xRange);
                paintAlignmentSequence.setH(charHeight);

                //绘制gap三角形
                if (drawAlignmentNucleotide) {
                    int gapPosSize = gapPos.size();
                    StringBuffer buffer = new StringBuffer();
                    for (int j = 0; j < gapPosSize; j++) {
                        Integer pos = gapPos.get(j);
                        if (pos + startRes == location) {
                            List<Character> characters = gapBase.get(i); //当前物种gap碱基信息
                            Character character = characters.get(j);
                            buffer.append(character);
                        }
                    }
                    String currentGapBase = buffer.toString().replace(indel, "").trim(); //当前位置的gapBase信息
                    if (currentGapBase != null && !"".equals(currentGapBase)) {
                        Point2D.Double p1 = new Point2D.Double(x2 + xRange, y1 + charHeight * 2 / 3);
                        Point2D.Double p2 = new Point2D.Double(x2 +xRange * 2 / 3, y1 + charHeight);
                        Point2D.Double p3 = new Point2D.Double(x2 +xRange, y1 + charHeight);
                        Triangle triangle = new Triangle(p1, p2, p3);
                        paintAlignmentSequence.setTriangle(triangle);
                        paintAlignmentSequence.setContainGapBase(true);
                        paintAlignmentSequence.setGapBase(currentGapBase);
                    }
                }
                sequences.add(paintAlignmentSequence);
                xOffset += xRange;
            }
            paintAlignmentItem.setSequence(sequences);
            paintAlignmentItems.add(paintAlignmentItem);
        }
        paintAlignment.setPaintAlignmentItems(paintAlignmentItems);
    }

}