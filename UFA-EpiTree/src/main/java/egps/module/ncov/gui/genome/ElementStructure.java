package egps.module.ncov.gui.genome;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.CalculatorElementStructure;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.listener.ElementStructureMouseListener;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElement;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElementModelItem;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElements;

/**
 * 绘制ElementStructure信息,可能会有多行
 */
public class ElementStructure extends AbstractTrack {

    /**
     *
     */
    private static final long serialVersionUID = 7484610325476411157L;
    private CalculatorElementStructure calculatorElementStructure;
    private Ncov2019GenomePaintElements paintElements;


    public CalculatorElementStructure getCalculatorElementStructure() {
        return calculatorElementStructure;
    }

    public ElementStructure(Ncov2019GenomeMain genomeMain) {
        super(genomeMain);
        calculatorElementStructure = new CalculatorElementStructure(genomeMain.getController());
        ElementStructureMouseListener structureMouseListener = new ElementStructureMouseListener(genomeMain);
        shape = new ElementStructureJShap(this);
        addMouseMotionListener(structureMouseListener);
        addMouseListener(structureMouseListener);
    }

    @Override
    public void initialize() {
        paintElements = calculatorElementStructure.calculatePaintingLocations(drawProperties, dataModel, getWidth(),
                getHeight());
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        if (isHighlight) {
            g2.setBackground(backgroundColor);
            g2.clearRect(0, 0, width, height);
        }
//        if (genomeMain.isReCalculator()) {
//            paintElements = calculatorElementStructure.calculatePaintingLocations(drawProperties, dataModel, width,
//                    height);
//        }

        if (paintElements == null) {
            return;
        }
        Color tempBackgroundColor = isHighlight ? backgroundColor : getBackground();
        // Font font2 = new Font("Microsoft YaHei UI", Font.PLAIN, 5);
        //  font2.deriveFont(Font.BOLD);
        // g2.setFont(font2);
        Color oldColor = g2.getColor();
        FontMetrics fontMetrics = g2.getFontMetrics();

        List<Ncov2019GenomePaintElementModelItem> paintingLocations = paintElements.getGenomePaintElementItems();
        for (int i = 0; i < paintingLocations.size(); i++) {
            Ncov2019GenomePaintElementModelItem paintElementItem = paintingLocations.get(i);
            List<Ncov2019GenomePaintElement> paintElements = paintElementItem.getGenomeElementModels();
            for (Ncov2019GenomePaintElement paintElement : paintElements) {
                g2.setColor(paintElement.getColor());
                RoundRectangle2D.Double roundRect = paintElement.getRoundRect();
                g2.fill(roundRect);
                g2.setColor(oldColor);
                // 绘制名称
                String name = paintElement.getName();
                int x1 = -1;
                int y1 = -1;
                int stringWidth = fontMetrics.stringWidth(name);
                int stringHeight = fontMetrics.getHeight();
                if (roundRect.width > stringWidth) {
                    x1 = (int) (roundRect.getX() + roundRect.width / 2 - stringWidth / 2);
                    //    y1 = (int) (20 * i + 15);
                    y1 = (int) (roundRect.getY() + stringHeight - 5);
                    g2.drawString(name, x1, y1);
                } else if (roundRect.width < stringWidth) {
                    String[] split = name.split("\\s+");
                    StringBuffer buffer = new StringBuffer();
                    for (int j = 0; j < split.length; j++) {
                        buffer.append(split[j].substring(0, 1));
                    }
                    String newName = buffer.toString();
                    stringWidth = fontMetrics.stringWidth(newName);
                    if (roundRect.width > stringWidth) {
                        x1 = (int) (roundRect.getX() + roundRect.width / 2 - stringWidth / 2 + 1);
                        y1 = (int) (roundRect.getY() + stringHeight - 3);
                        g2.drawString(newName, x1, y1);
                    }
                }
                Rectangle2D.Double aDouble = new Rectangle2D.Double(x1, y1 - stringHeight, stringWidth, stringHeight);
                paintElement.setRectangle(aDouble);
            }
        }
        g2.setColor(tempBackgroundColor);
        Rectangle2D.Double aDouble = new Rectangle2D.Double();
        aDouble.setRect(0, 0, LocationCalculator.BLINKLEFTSPACELENGTH, height);
        g2.fill(aDouble);
        aDouble.setRect(width - LocationCalculator.BLINKRIGHTSPACELENGTH, 0, LocationCalculator.BLINKRIGHTSPACELENGTH, height);
        g2.fill(aDouble);

        g2.setColor(oldColor);
        g2.drawString(paintElements.getTrackName(), paintElements.getTrackNameXLocation(), paintElements.getTrackNameXLocation());

        g2.dispose();
    }

    public Ncov2019GenomePaintElements getPaintElements() {
        return paintElements;
    }


    @Override
    public Dimension getMaximumSize() {

        //	return new Dimension(32767, 40);
        return new Dimension(32767, 40);
    }


}
