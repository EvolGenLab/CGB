package egps.module.ncov.listener;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.gui.genome.Ncov2019GenomeJShap;
import egps.module.ncov.gui.genome.Ncov2019GenomePrimers;
import egps.module.ncov.gui.genome.Ncov2019GenomePrimersPopupMenu;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimerSet;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimers;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimersNucleotide;
import javafx.geometry.Rectangle2D;

public class GenomePrimersMouseListener extends Ncov2019GenomeMouseListener {

    public GenomePrimersMouseListener(Ncov2019GenomeMain genomeMain) {
        super(genomeMain);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        super.mouseMoved(e);
        Ncov2019GenomePrimers genomePrimers = genomeMain.getGenomePrimers();
        Point point = e.getPoint();
        Ncov2019GenomeJShap shape = genomePrimers.getShape();
        if (shape.contains(point.getX(), point.getY())) {
            genomeMain.setCursor(new Cursor(Cursor.HAND_CURSOR));
        } else {
            genomeMain.setCursor(Cursor.getDefaultCursor());
        }

        Rectangle2D rectangle2d = new Rectangle2D(0, 0, trackWidth, genomePrimers.getHeight());
        if (rectangle2d.contains(point.x, point.y)) {
            genomePrimers.setHighlightShow(true);
            genomeMain.updateUI();
        } else {
            genomePrimers.setHighlightShow(false);
            genomeMain.updateUI();
        }

        if (moveBlankArea(point, genomePrimers)) {
            genomePrimers.setHighlightShow(true);
            genomeMain.updateUI();
        } else {
            genomePrimers.setHighlightShow(false);
            genomeMain.updateUI();
        }

    }


    @Override
    public void mouseExited(MouseEvent e) {

        genomeMain.getGenomePrimers().setHighlightShow(false);

        genomeMain.updateUI();
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        Point point = e.getPoint();
        Ncov2019GenomePrimers genomePrimers = genomeMain.getGenomePrimers();
        setTrack(genomePrimers);
        super.mouseClicked(e);
        Ncov2019GenomePaintPrimerSet primerSet = genomePrimers.getPrimerSet();
        if (primerSet == null) {
            return;
        }
        java.awt.geom.Rectangle2D.Double rect = new java.awt.geom.Rectangle2D.Double();
        java.util.List<Ncov2019GenomePaintPrimers> primers = primerSet.getPrimers();


        for (Ncov2019GenomePaintPrimers primer : primers) {
            if (primer.isReferencePrimers()) {
                continue;
            }
            List<Ncov2019GenomePaintPrimersNucleotide> forwardPrimersNucleotides = primer.getForwardPrimersNucleotides();

            for (Ncov2019GenomePaintPrimersNucleotide forwardPrimersNucleotide : forwardPrimersNucleotides) {
                rect.setRect(forwardPrimersNucleotide.getX(), forwardPrimersNucleotide.getY(), forwardPrimersNucleotide.getW(), forwardPrimersNucleotide.getH());
                if (rect.contains(point.getX(), point.getY())) {
                    if (SwingUtilities.isRightMouseButton(e)) {

                        Component component = e.getComponent();
                        Ncov2019GenomePrimersPopupMenu popupMenu = new Ncov2019GenomePrimersPopupMenu(genomeMain);
                        JPopupMenu popup = popupMenu.getViewGenePopupMenu(primer);
                        popup.add(getViewPosJMenuItem());
                        popup.show(component, e.getX(), e.getY());
                        return;
                    }
                    
                }
                
             
            }
           
        }
        if ((e.getX()>LocationCalculator.BLINKLEFTSPACELENGTH)&(e.getX()<(genomeMain.getGenomerAlignment().getWidth()-LocationCalculator.BLINKRIGHTSPACELENGTH))){
			if (SwingUtilities.isRightMouseButton(e)) {
				Component component = e.getComponent();
				JPopupMenu popup = new JPopupMenu();
				popup.add(getViewPosJMenuItem());
				popup.show(component, e.getX(), e.getY());
			}
			genomeMain.updateUI();
		}

    }

}
