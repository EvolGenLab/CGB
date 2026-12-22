package egps.module.ncov.listener;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseEvent;

import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.gui.genome.Ncov2019GenomeBarJShap;
import egps.module.ncov.gui.genome.Ncov2019GenomeBarPlot;
import egps.module.ncov.gui.genome.Ncov2019GenomeJShap;
import egps.module.ncov.model.genome.Ncov2019GenomePaintBar;

public class Ncov2019GenomeBarPlotMouseListener extends Ncov2019GenomeMouseListener {

	public Ncov2019GenomeBarPlotMouseListener(Ncov2019GenomeMain genomeMain) {
		super(genomeMain);
	}

	@Override
	public void mouseMoved(MouseEvent e) {
		super.mouseMoved(e);
		Ncov2019GenomeBarPlot genomeBarPlot = genomeMain.getGenomeBarPlot();
		Ncov2019GenomeJShap shape = genomeBarPlot.getShape();
		Point point = e.getPoint();
		if (shape.contains(point.getX(), point.getY())) {
			genomeMain.setCursor(new Cursor(Cursor.HAND_CURSOR));
		} else {
			genomeMain.setCursor(Cursor.getDefaultCursor());
		}

		if (moveBlankArea(point, genomeBarPlot)) {
			genomeBarPlot.setHighlightShow(true);
		} else {
			genomeBarPlot.setHighlightShow(false);
		}

		genomeMain.updateUI();
	}

	@Override
	public void mouseExited(MouseEvent e) {

		genomeMain.getGenomeBarPlot().setHighlightShow(false);

		genomeMain.updateUI();
	}

	@Override
	public void mouseClicked(MouseEvent e) {
		Ncov2019GenomeBarPlot genomeBarPlot = genomeMain.getGenomeBarPlot();
		setTrack(genomeBarPlot);
		super.mouseClicked(e);

		Point point = e.getPoint();

		Ncov2019GenomePaintBar genomePaintBar = genomeBarPlot.getPaintBar();
		if (genomePaintBar == null) {
			return;
		}
		SarsCov2ViewerController controller = genomeMain.getController();

		Ncov2019GenomeBarJShap shape = (Ncov2019GenomeBarJShap) genomeBarPlot.getShape();

		if (shape.contains(point.getX(), point.getY())) {
			int pos = shape.getPos();
			//Ncov2019GenomeDrawProperties drawProperties = genomeBarPlot.getDrawProperties();
			//int selectPostion = drawProperties.getSelectPostion() == pos ? -1 : pos;
			
			controller.letPhyloTreeHighlightNodesAndLines(pos);
			controller.getLeftColorSchemePanel().letCustomizedRadioButtonBeSelected();
			// 现在改成了单向操作，点击后只会染色，然后将染色状态改成自定义。不需要再点一下恢复染色，所以这里去掉了选中位置设置。
//			drawProperties.setSelectPostion(selectPostion);
		}

//        List<Ncov2019GenomePaintLine> paintLines = genomePaintBar.getNcov2019GenomePaintLine();
//        for (Ncov2019GenomePaintLine paintLine : paintLines) {
//            Double rect = paintLine.getRect();
//            if (rect.contains(point.getX(), point.getY())) {
//                int pos = paintLine.getPos();
//                Ncov2019GenomeDrawProperties drawProperties = genomeBarPlot.getDrawProperties();
//                int selectPostion = drawProperties.getSelectPostion() == pos ? -1 : pos;
//                controller.letPhyloTreeHighlightNodesAndLines(selectPostion);
//                drawProperties.setSelectPostion(selectPostion);
//                break;
//            }
//        }

		if ((e.getX() > LocationCalculator.BLINKLEFTSPACELENGTH)
				& (e.getX() < (genomeMain.getGenomeBarPlot().getWidth() - LocationCalculator.BLINKRIGHTSPACELENGTH))) {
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
