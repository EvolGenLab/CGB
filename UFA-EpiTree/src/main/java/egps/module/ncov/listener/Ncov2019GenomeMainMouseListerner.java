package egps.module.ncov.listener;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseEvent;

import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.gui.genome.HideTrackPopupMenu;

public class Ncov2019GenomeMainMouseListerner extends Ncov2019GenomeMouseListener {

    public Ncov2019GenomeMainMouseListerner(Ncov2019GenomeMain genomeMain) {

        super(genomeMain);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        super.mouseMoved(e);
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        Point point = e.getPoint();
        if (SwingUtilities.isRightMouseButton(e)) {
            Component component = e.getComponent();
            HideTrackPopupMenu popupMenu = new HideTrackPopupMenu(genomeMain);
            JPopupMenu popup = popupMenu.setTracksHidePopupMenu();
            popup.show(component, e.getX(), e.getY());
        }
    }
}
