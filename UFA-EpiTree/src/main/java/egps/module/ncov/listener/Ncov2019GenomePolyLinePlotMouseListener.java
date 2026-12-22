package egps.module.ncov.listener;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseEvent;

import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.gui.genome.Ncov2019GenomeJShap;
import egps.module.ncov.gui.genome.Ncov2019GenomePolylinePlot;

public class Ncov2019GenomePolyLinePlotMouseListener extends Ncov2019GenomeMouseListener {

    public Ncov2019GenomePolyLinePlotMouseListener(Ncov2019GenomeMain genomeMain) {
        super(genomeMain);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        super.mouseMoved(e);
        Ncov2019GenomePolylinePlot genomePolylinePlot = genomeMain.getGenomePolylinePlot();
        Ncov2019GenomeJShap shape = genomePolylinePlot.getShape();
        Point point = e.getPoint();
        if (shape.contains(point.getX(), point.getY())) {
            genomeMain.setCursor(new Cursor(Cursor.HAND_CURSOR));
        } else {
            genomeMain.setCursor(Cursor.getDefaultCursor());
        }
        if (moveBlankArea(point, genomePolylinePlot)) {
            genomePolylinePlot.setHighlightShow(true);
        } else {
            genomePolylinePlot.setHighlightShow(false);
        }
        genomeMain.updateUI();
    }

    @Override
    public void mouseExited(MouseEvent e) {

        genomeMain.getGenomePolylinePlot().setHighlightShow(false);

        genomeMain.updateUI();
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        Ncov2019GenomePolylinePlot genomePolylinePlot = genomeMain.getGenomePolylinePlot();
        setTrack(genomePolylinePlot);
        super.mouseClicked(e);
        Point point = e.getPoint();
       
		if ((e.getX()>LocationCalculator.BLINKLEFTSPACELENGTH)&(e.getX()<(genomeMain.getGenomePolylinePlot().getWidth()-LocationCalculator.BLINKRIGHTSPACELENGTH))){
        if (SwingUtilities.isRightMouseButton(e)) {
            Component component = e.getComponent();
        	JPopupMenu popup = new JPopupMenu();
        	popup.add(getViewPosJMenuItem());
        	 popup.show(component, e.getX(), e.getY());
        	 }
		}
       
        
    }
}
