package egps.module.ncov.calculator;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import egps.bosscode.GetSequence;
import egps.module.msaoperator.alignment.sequence.SequenceI;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;
import egps.module.ncov.gui.genome.Ncov2019GenomePrimers;
import egps.module.ncov.io.ReaderPrimer;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimerSet;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimers;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimersNucleotide;
import egps.module.ncov.util.PrimerUtil;

/**
 * 需要注意的是当绘制CalculatorPrimers的位置信息的时候,包含起始位置(左闭右闭原则)
 *
 * @author mhl
 */
public class CalculatorPrimers implements LocationCalculator<Ncov2019GenomePaintPrimerSet> {

    private SarsCov2ViewerController controller;

    private Color referencePrimersBackground = new Color(108, 108, 108);
    private final int primersDist = 2;
    private final String gap = "*";
    // private List<Ncov2019GenomePaintPrimers> paintPrimers;
    private Ncov2019GenomePaintPrimerSet paintPrimerSet;
    private int showCountIndex;

    public CalculatorPrimers(SarsCov2ViewerController controller) {
        try {
            this.controller = controller;
            ReaderPrimer readerPrimer = new ReaderPrimer();
            //  this.paintPrimers = readerPrimer.parse(controller.getDataModel());
            this.paintPrimerSet = readerPrimer.parse(controller.getDataModel());
            init();
            PrimerUtil.createColors();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public Ncov2019GenomePaintPrimerSet getPaintPrimerSet() {
        return paintPrimerSet;
    }

    public void init() {
        List<Ncov2019GenomePaintPrimers> paintPrimers = paintPrimerSet.getPrimers();
        int size = paintPrimers.size();
        for (int i = 0; i < size; i++) {
            Ncov2019GenomePaintPrimers paintPrimer1 = paintPrimers.get(i);
            int fStart1 = paintPrimer1.getFStart();
            int rEnd1 = paintPrimer1.getREnd();
            int useCount = 0;
            for (int j = i + 1; j < size; j++) {
                Ncov2019GenomePaintPrimers paintPrimer2 = paintPrimers.get(j);
                int fStart2 = paintPrimer2.getFStart();
                int rEnd2 = paintPrimer2.getREnd();
                if (Math.min(rEnd1, rEnd2) >= Math.max(fStart1, fStart2)) {
                    useCount += 2;
                }
            }
            paintPrimer1.setUsedTwice(-useCount);
        }
        this.showCountIndex = paintPrimers.stream().mapToInt(Ncov2019GenomePaintPrimers::getUsedTwice).min().getAsInt();
        this.showCountIndex = Math.abs(showCountIndex) + 2;
    }


    @Override
    public Ncov2019GenomePaintPrimerSet calculatePaintingLocations(Ncov2019GenomeDrawProperties drawProperties,
                                                                   Ncov2019GenomeDataModel dataModel, int width, int height) {
        int drawStart = drawProperties.getDrawStart();
        int drawEnd = drawProperties.getDrawEnd();
        int charHeight = drawProperties.getCharHeight();
        double charWidth = drawProperties.getCharWidth();
        double availableWidth = width - BLINKLEFTSPACELENGTH - BLINKRIGHTSPACELENGTH;

        int showCountlength = drawEnd - drawStart;
        double xRange = availableWidth / showCountlength;
        Ncov2019GenomePrimers genomePrimers = controller.getNcov2019GenomeMain().getGenomePrimers();
        genomePrimers.setDrawBase(xRange >= charWidth);
        genomePrimers.setXRange(xRange);

        Ncov2019GenomePaintPrimerSet primerSet = new Ncov2019GenomePaintPrimerSet();

        List<Ncov2019GenomePaintPrimers> newPrimers = new ArrayList<>();

        GetSequence sequence = dataModel.getSequence();
        List<SequenceI> DNASeq = sequence.returnDNASequence(drawStart - 1, drawEnd - 1);
        //List<SequenceI> DNASeq1= sequence.returnDNASequence(0, 30000);
        sequence.ridGap(DNASeq);
        SequenceI sequenceI = DNASeq.get(0);
        double peferencePrimerYOffset = 0;
        List<Ncov2019GenomePaintPrimers> paintPrimers = paintPrimerSet.getPrimers();
        int size = paintPrimers.size();
        for (int i = 0; i < size; i++) {
            Ncov2019GenomePaintPrimers paintPrimer = paintPrimers.get(i);
            int fStart = paintPrimer.getFStart();
            int fEnd = paintPrimer.getFEnd() + 1;

            int rStart = paintPrimer.getRStart();
            int rEnd = paintPrimer.getREnd() + 1;
            int usedTwice = paintPrimer.getUsedTwice();
            if (rEnd < drawStart || fStart > drawEnd) {
                continue;
            }
            if (fStart < drawStart) {
                fStart = drawStart;
            }
            if (fEnd > drawEnd) {
                fEnd = drawEnd;
            }
            List<Ncov2019GenomePaintPrimersNucleotide> primersNucleotides = new ArrayList<>();
            double xOffset = 0;
            double yOffset = usedTwice < 0 ? Math.abs(usedTwice) * charHeight : 0;
            double y1 = 0;
            if (fEnd > drawStart) {
                String seqAsString = sequenceI.getSeqAsString(fStart - drawStart, fEnd - drawStart);
                int length = seqAsString.length();
                double drawStartPrimerLocation = BLINKLEFTSPACELENGTH + (fStart - drawStart) * xRange;
                //绘制碱基
                for (int j = 0; j < length; j++) {
                    String charAt = seqAsString.substring(j, j + 1);
                    //正向引物
                    Ncov2019GenomePaintPrimersNucleotide forwardPrimersNucleotide = new Ncov2019GenomePaintPrimersNucleotide();
                    forwardPrimersNucleotide.setBase(charAt);
                    double x1 = drawStartPrimerLocation + xOffset;
                    y1 = BLINKTOPSPACELENGTH / 2 + yOffset;
                    forwardPrimersNucleotide.setX(x1);
                    forwardPrimersNucleotide.setY(y1 + primersDist);
                    forwardPrimersNucleotide.setW(xRange);
                    forwardPrimersNucleotide.setH(charHeight);
                    primersNucleotides.add(forwardPrimersNucleotide);
                    //反向引物
                    Ncov2019GenomePaintPrimersNucleotide reversePrimersNucleotide = new Ncov2019GenomePaintPrimersNucleotide();
                    y1 = y1 + charHeight;
                    if (rStart <= j + drawStart) {
                        reversePrimersNucleotide.setBase(PrimerUtil.forwardPrimersToreversePrimers(charAt));
                    } else {
                        reversePrimersNucleotide.setBase(gap);
                    }
                    reversePrimersNucleotide.setX(x1);
                    reversePrimersNucleotide.setY(y1);
                    reversePrimersNucleotide.setW(xRange);
                    reversePrimersNucleotide.setH(charHeight);
                    primersNucleotides.add(reversePrimersNucleotide);
                    xOffset += xRange;

                }
                //  paintPrimers.setForward(seqAsString);
            }


            if (rStart < drawStart) {
                rStart = drawStart;
            }
            String seqAsString = sequenceI.getSeqAsString(rStart - drawStart, rEnd - drawStart);
            int tempStart = Math.max(fEnd, drawStart);
            int tempREnd = Math.min(rEnd, drawEnd);
            int drawNum = tempREnd - tempStart;
            double drawStartPrimerLocation = BLINKLEFTSPACELENGTH + (tempStart - drawStart) * xRange;
            xOffset = 0;
            int tempIndex = rStart - tempStart;//反向引物绘制开始到包含碱基时gap的数量

            for (int j = 0; j < drawNum; j++) {
                //正向gap
                Ncov2019GenomePaintPrimersNucleotide forwardPrimersNucleotide = new Ncov2019GenomePaintPrimersNucleotide();
                forwardPrimersNucleotide.setBase(gap);
                double x1 = drawStartPrimerLocation + xOffset;
                y1 = BLINKTOPSPACELENGTH / 2 + yOffset;
                forwardPrimersNucleotide.setX(x1);
                forwardPrimersNucleotide.setY(y1 + primersDist);
                forwardPrimersNucleotide.setW(xRange);
                forwardPrimersNucleotide.setH(charHeight);
                primersNucleotides.add(forwardPrimersNucleotide);

                y1 = y1 + charHeight;
                if (tempStart + j >= rStart) {
                    //反向引物有碱基
                    Ncov2019GenomePaintPrimersNucleotide reversePrimersNucleotide = new Ncov2019GenomePaintPrimersNucleotide();
                    String charAt = PrimerUtil.forwardPrimersToreversePrimers(seqAsString.substring(j - tempIndex, j - tempIndex + 1)); //反向引物转换
                    reversePrimersNucleotide.setBase(charAt);
                    reversePrimersNucleotide.setX(x1);
                    reversePrimersNucleotide.setY(y1);
                    reversePrimersNucleotide.setW(xRange);
                    reversePrimersNucleotide.setH(charHeight);
                    primersNucleotides.add(reversePrimersNucleotide);
                } else {
                    //反向引物gap
                    Ncov2019GenomePaintPrimersNucleotide reversePrimersNucleotide = new Ncov2019GenomePaintPrimersNucleotide();
                    reversePrimersNucleotide.setBase(gap);
                    reversePrimersNucleotide.setX(x1);
                    reversePrimersNucleotide.setY(y1);
                    reversePrimersNucleotide.setW(xRange);
                    reversePrimersNucleotide.setH(charHeight);
                    primersNucleotides.add(reversePrimersNucleotide);
                }
                // paintPrimers.setReverse(seqAsString);
                xOffset += xRange;
            }

            //  peferencePrimerYOffset = Math.max(peferencePrimerYOffset, y1);

            paintPrimer.setForwardPrimersNucleotides(primersNucleotides);
            paintPrimer.setReferencePrimers(false);
            paintPrimer.setPrimersColor(PrimerUtil.getColor(i));
            newPrimers.add(paintPrimer);
        }

        peferencePrimerYOffset = showCountIndex * charHeight + showCountIndex / 2 * primersDist;
        //绘制参考引物
        int startRes = sequenceI.getStartRes();
        int endRes = sequenceI.getEndRes();
        // String seqAsString = sequenceI.getSeqAsString(drawStart - 1, drawEnd - 1);
        //int length = seqAsString.length();
        double drawStartPrimerLocation = BLINKLEFTSPACELENGTH;
        double xOffset = 0;
        Ncov2019GenomePaintPrimers newPaintPrimers = new Ncov2019GenomePaintPrimers();

        List<Ncov2019GenomePaintPrimersNucleotide> primersNucleotides = new ArrayList<>();
        //绘制碱基
        for (int i = 0; i < endRes - startRes; i++) {
            String charAt = sequenceI.getCharAt(i) + "";
            //正向引物
            Ncov2019GenomePaintPrimersNucleotide forwardPrimersNucleotide = new Ncov2019GenomePaintPrimersNucleotide();
            forwardPrimersNucleotide.setBase(charAt);
            double x1 = drawStartPrimerLocation + xOffset;
            double y1 = peferencePrimerYOffset + charHeight;
            forwardPrimersNucleotide.setX(x1);
            forwardPrimersNucleotide.setY(y1 + primersDist);
            forwardPrimersNucleotide.setW(xRange);
            forwardPrimersNucleotide.setH(charHeight);
            primersNucleotides.add(forwardPrimersNucleotide);
            //反向引物
            Ncov2019GenomePaintPrimersNucleotide reversePrimersNucleotide = new Ncov2019GenomePaintPrimersNucleotide();
            reversePrimersNucleotide.setBase(PrimerUtil.forwardPrimersToreversePrimers(charAt));
            reversePrimersNucleotide.setX(x1);
            reversePrimersNucleotide.setY(y1 + charHeight);
            reversePrimersNucleotide.setW(xRange);
            reversePrimersNucleotide.setH(charHeight);
            primersNucleotides.add(reversePrimersNucleotide);
            xOffset += xRange;
        }
        newPaintPrimers.setForwardPrimersNucleotides(primersNucleotides);
        newPaintPrimers.setPrimersColor(referencePrimersBackground);
        newPaintPrimers.setReferencePrimers(true);
        newPrimers.add(newPaintPrimers);
        primerSet.setHeader(this.paintPrimerSet.getHeader());
        primerSet.setPrimers(newPrimers);
        primerSet.setTrackName(PRIMERSETSTRACK);
        primerSet.setTrackNameXLocation(10);
        primerSet.setTrackNameYLocation(BLINKTOPSPACELENGTH);

        return primerSet;
    }

    public void setGenomePrimerSet(Ncov2019GenomePaintPrimerSet primerSet) {
        this.paintPrimerSet = primerSet;
        init();
    }
}
