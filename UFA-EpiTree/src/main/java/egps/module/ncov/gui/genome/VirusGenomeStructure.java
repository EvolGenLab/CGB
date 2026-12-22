package egps.module.ncov.gui.genome;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Rectangle2D;
import java.awt.geom.Rectangle2D.Double;
import java.util.ArrayList;
import java.util.List;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.CalculatorVirusGenomeStructure;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.listener.VirusGenomeStructureMouseListener;
import egps.module.ncov.model.genome.DragedRealPaintRegionData;
import egps.module.ncov.model.genome.Ncov2019GenomePaintVirusGenomeStructure;
import egps.module.ncov.model.genome.PaintVirusStrainsInfo;
import egps.module.ncov.model.genome.Scale;
import egps.module.ncov.model.genome.Triangle;

public class VirusGenomeStructure extends AbstractTrack {

    /**
     *
     */
    private static final long serialVersionUID = 294677916900905497L;

    private LocationCalculator<Ncov2019GenomePaintVirusGenomeStructure> locationCalculator;
    protected Ncov2019GenomePaintVirusGenomeStructure paintStructure;

    private Double rectangle;
    private List<PaintVirusStrainsInfo> secondPaintBlocks;

    public VirusGenomeStructure(Ncov2019GenomeMain genomeMain) {
        super(genomeMain);

        this.locationCalculator = new CalculatorVirusGenomeStructure(genomeMain.getController());

        this.shape = new VirusGeomeStructureJShap(this);

        VirusGenomeStructureMouseListener mouseListener = new VirusGenomeStructureMouseListener(genomeMain);

        addMouseMotionListener(mouseListener);

        addMouseListener(mouseListener);
        // setBackground(Color.white);
    }

    @Override
    public void initialize() {
        paintStructure = locationCalculator.calculatePaintingLocations(drawProperties, dataModel, getWidth(), getHeight());

    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(32767, 120);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        FontMetrics fontMetrics = g2.getFontMetrics();

        int width = getWidth();

        int height = getHeight();

        if (isHighlight) {
            g2.setBackground(backgroundColor);
            g2.clearRect(0, 0, width, height);
        }
//        if (genomeMain.isReCalculator()) {
//
//            paintStructure = locationCalculator.calculatePaintingLocations(drawProperties, dataModel, width, height);
//        }

        if (paintStructure == null) {
            return;
        }

        g2.drawString(paintStructure.getTrackName(),
                paintStructure.getTrackNameXLocation(),
                paintStructure.getTrackNameYLocation());
        paintStructure(g2, fontMetrics);

        paintNcov2019GenomeRegionData(g2);


        g2.dispose();

    }


    private List<PaintVirusStrainsInfo> paintVirusStrainsInfoAll = new ArrayList<>();

    private void paintStructure(Graphics2D g2, FontMetrics fontMetrics) {
        paintVirusStrainsInfoAll.clear();
        List<PaintVirusStrainsInfo> firstPaintBlocks = paintStructure.getFirstPaintBlockColors();
        paintGenomePaintFirstBlock(g2, fontMetrics, firstPaintBlocks);
        secondPaintBlocks = paintStructure.getSecondPaintBlockColors();
        paintGenomePaintSecondBlock(g2, fontMetrics, secondPaintBlocks);
        paintVirusStrainsInfoAll.addAll(firstPaintBlocks);
        paintVirusStrainsInfoAll.addAll(secondPaintBlocks);
        List<Rectangle2D.Double> secondBlankBlock = paintStructure.getSecondBlankBlock();
        for (Rectangle2D.Double double1 : secondBlankBlock) {
            g2.draw(double1);
        }

        g2.draw(paintStructure.getTickLine());

        List<Scale> xAxisLocations = paintStructure.getXAxisLocations();

        for (Scale scale : xAxisLocations) {
            g2.draw(scale.getLine());

            String valueOf = String.valueOf(scale.getAxisValue()).replaceAll("(?<=\\d)(?=(?:\\d{3})+$)", ",");

            int stringWidth = fontMetrics.stringWidth(valueOf);

            g2.drawString(valueOf, (float) (scale.getValueLocation().getX() - stringWidth / 2.0),
                    (float) scale.getValueLocation().getY());
        }

        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Stroke dashed = new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{4}, 0);
        g2.setStroke(dashed);
        g2.setColor(Color.DARK_GRAY);
        g2.draw(paintStructure.getStarSlashtLine());
        g2.draw(paintStructure.getEndSlashtLine());
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    private void paintGenomePaintFirstBlock(Graphics2D g2, FontMetrics fontMetrics,
                                            List<PaintVirusStrainsInfo> paintBlocks) {
        for (PaintVirusStrainsInfo paintInfo : paintBlocks) {
            Rectangle2D.Double rectangle = paintInfo.getRectangle();
            g2.setColor(paintInfo.getColor());
            g2.fill(rectangle);
            g2.setColor(Color.black);
        }

    }

    private void paintGenomePaintSecondBlock(Graphics2D g2, FontMetrics fontMetrics,
                                             List<PaintVirusStrainsInfo> paintBlocks) {
        for (PaintVirusStrainsInfo paintInfo : paintBlocks) {
            Double rectangle = paintInfo.getRectangle();
            g2.draw(rectangle);
            g2.setColor(paintInfo.getColor());
            g2.fill(rectangle);
            g2.setColor(Color.black);
            String geneName = paintInfo.getGeneName();
            if (geneName != null && !"".equals(geneName)) {
                int stringWidth = fontMetrics.stringWidth(geneName);
                g2.drawString(geneName, paintInfo.getNameLocationX() - stringWidth / 2.0f,
                        paintInfo.getNameLocationY() + 2.0f);
            }
        }
    }

    private void paintNcov2019GenomeRegionData(Graphics2D g2) {
        DragedRealPaintRegionData regionData = paintStructure.getRegionData();
        //  g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, 0.1f));
        Color color = g2.getColor();
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 0.1f));
        rectangle = regionData.getRectangle();
        g2.draw(rectangle);
        g2.fill(rectangle);
        //  g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER));

        g2.setColor(color);
        Triangle startTriangle = regionData.getStartTriangle();
        startTriangle.draw(g2);
        startTriangle.fill(g2);
        Triangle endTriangle = regionData.getEndTriangle();
        endTriangle.draw(g2);
        endTriangle.fill(g2);
    }

    public Ncov2019GenomePaintVirusGenomeStructure getPaintStructure() {
        return paintStructure;
    }

    public Double getRectangle() {
        return rectangle;
    }

    public LocationCalculator<Ncov2019GenomePaintVirusGenomeStructure> getLocationCalculator() {
        return locationCalculator;
    }

    public List<PaintVirusStrainsInfo> getSecondPaintBlocks() {
        return secondPaintBlocks;
    }

    public List<PaintVirusStrainsInfo> getPaintVirusStrainsInfoAll() {
        return paintVirusStrainsInfoAll;
    }
}
