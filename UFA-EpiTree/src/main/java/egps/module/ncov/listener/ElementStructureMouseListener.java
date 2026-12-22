package egps.module.ncov.listener;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.gui.genome.ElementStructure;
import egps.module.ncov.gui.genome.ElementStructurePopupMenu;
import egps.module.ncov.gui.genome.Ncov2019GenomeJShap;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElement;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElementModelItem;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElements;

public class ElementStructureMouseListener extends Ncov2019GenomeMouseListener {

	public ElementStructureMouseListener(Ncov2019GenomeMain genomeMain) {
		super(genomeMain);
	}

	@Override
	public void mouseMoved(MouseEvent e) {
		super.mouseMoved(e);

		ElementStructure elementStructure = genomeMain.getElementStructure();

		Point point = e.getPoint();
		Ncov2019GenomeJShap shape = elementStructure.getShape();
		if (shape.contains(point.getX(), point.getY())) {
			genomeMain.setCursor(new Cursor(Cursor.HAND_CURSOR));
		} else {
			genomeMain.setCursor(Cursor.getDefaultCursor());
		}

		if (moveBlankArea(point, elementStructure)) {
			elementStructure.setHighlightShow(true);
			genomeMain.updateUI();
		} else {
			elementStructure.setHighlightShow(false);
			genomeMain.updateUI();
		}
	}

	@Override
	public void mouseExited(MouseEvent e) {

		genomeMain.getElementStructure().setHighlightShow(false);

		genomeMain.updateUI();
	}

	@Override
	public void mouseClicked(MouseEvent e) {
		ElementStructure elementStructure = genomeMain.getElementStructure();
		setTrack(elementStructure);
		super.mouseClicked(e);
		Ncov2019GenomePaintElements paintElements = elementStructure.getPaintElements();
		if (paintElements == null) {
			return;
		}
		List<Ncov2019GenomePaintElementModelItem> paintElementItems = paintElements.getGenomePaintElementItems();

		if (paintElementItems == null || paintElementItems.size() == 0) {
			return;
		}

		for (Ncov2019GenomePaintElementModelItem paintElementItem : paintElementItems) {
			List<Ncov2019GenomePaintElement> genomeElementModels = paintElementItem.getGenomeElementModels();
			for (Ncov2019GenomePaintElement genomeElementModel : genomeElementModels) {
				RoundRectangle2D.Double roundRect = genomeElementModel.getRoundRect();
				if (roundRect.contains(e.getX(), e.getY())) {
					if (SwingUtilities.isRightMouseButton(e)) {
						Component component = e.getComponent();
						ElementStructurePopupMenu popupMenu = new ElementStructurePopupMenu(genomeMain);
						JPopupMenu popup = popupMenu.getViewGenePopupMenu(genomeElementModel);
						popup.add(getViewPosJMenuItem());
						popup.show(component, e.getX(), e.getY());
					}
					return;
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
}
