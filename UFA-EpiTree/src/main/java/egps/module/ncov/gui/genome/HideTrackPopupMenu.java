package egps.module.ncov.gui.genome;

import java.util.List;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.dialog.TreePopupMenu;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.plugin.unified.SarsCov2MainFrame;

/**
 * 隐藏/显示track
 *
 * @Author: mhl
 */
public class HideTrackPopupMenu {
	private Ncov2019GenomeMain genomeMain;

	public HideTrackPopupMenu(Ncov2019GenomeMain genomeMain) {
		this.genomeMain = genomeMain;

	}

	/**
	 * 隐藏/显示指定track
	 *
	 * @Author: mhl
	 */

	public JPopupMenu setTrackHidePopupMenu(AbstractTrack track) {
		JPopupMenu viewGenePopupMenu = new JPopupMenu();
		JMenuItem viewAmplifiedFragmentMenuItem = new JMenuItem("View amplified fragment");
		viewAmplifiedFragmentMenuItem.addActionListener(e -> {
			track.setVisible(!track.isVisible());
			SwingUtilities.invokeLater(() -> {
				genomeMain.getController().getDrawProperties().setReCalculator(true);
				genomeMain.updateUI();
			});
		});
		viewGenePopupMenu.add(viewAmplifiedFragmentMenuItem);
		return viewGenePopupMenu;
	}

	/**
	 * 显示或隐藏track
	 *
	 * @Author: mhl
	 */
	public JPopupMenu setTracksHidePopupMenu() {
		JPopupMenu viewGenePopupMenu = new JPopupMenu();
		JMenuItem structureMenuItem = new JMenuItem(LocationCalculator.GENOMESTRUCTURE);
		structureMenuItem.addActionListener(e -> {
			VirusGenomeStructure track = genomeMain.getVirusGeomeStructure();
			track.setVisible(!track.isVisible());
			SwingUtilities.invokeLater(() -> {
				genomeMain.getController().getDrawProperties().setReCalculator(true);
				genomeMain.updateUI();
			});
		});
		viewGenePopupMenu.add(structureMenuItem);

		JMenuItem elementtructureMenuItem = new JMenuItem(LocationCalculator.KEYDOMAINS);
		elementtructureMenuItem.addActionListener(e -> {
			ElementStructure track = genomeMain.getElementStructure();
			track.setVisible(!track.isVisible());
			SwingUtilities.invokeLater(() -> {
				genomeMain.getController().getDrawProperties().setReCalculator(true);
				genomeMain.updateUI();
			});
		});
		viewGenePopupMenu.add(elementtructureMenuItem);

		JMenuItem barPlotMenuItem = new JMenuItem(LocationCalculator.SNPFREQUENCY);
		barPlotMenuItem.addActionListener(e -> {
			Ncov2019GenomeBarPlot track = genomeMain.getGenomeBarPlot();
			track.setVisible(!track.isVisible());
			SwingUtilities.invokeLater(() -> {
				genomeMain.getController().getDrawProperties().setReCalculator(true);
				genomeMain.updateUI();
			});
		});
		viewGenePopupMenu.add(barPlotMenuItem);

		JMenuItem seqIdentityMenuItem = new JMenuItem(LocationCalculator.COVSEQIDENTITY);
		seqIdentityMenuItem.addActionListener(e -> {
			Ncov2019GenomePolylinePlot track = genomeMain.getGenomePolylinePlot();
			track.setVisible(!track.isVisible());
			SwingUtilities.invokeLater(() -> {
				genomeMain.getController().getDrawProperties().setReCalculator(true);
				genomeMain.updateUI();
			});
		});
		viewGenePopupMenu.add(seqIdentityMenuItem);

		JMenuItem alignmentMenuItem = new JMenuItem(LocationCalculator.COVALIGNMENT);
		alignmentMenuItem.addActionListener(e -> {
			Ncov2019GenomerAlignment track = genomeMain.getGenomerAlignment();
			track.setVisible(!track.isVisible());
			SwingUtilities.invokeLater(() -> {
				genomeMain.getController().getDrawProperties().setReCalculator(true);
				genomeMain.updateUI();
			});
		});
		viewGenePopupMenu.add(alignmentMenuItem);
		JMenuItem primerMenuItem = new JMenuItem(LocationCalculator.PRIMERSETS);
		primerMenuItem.addActionListener(e -> {
			Ncov2019GenomePrimers track = genomeMain.getGenomePrimers();
			track.setVisible(!track.isVisible());
			SwingUtilities.invokeLater(() -> {
				genomeMain.getController().getDrawProperties().setReCalculator(true);
				genomeMain.updateUI();
			});
		});
		viewGenePopupMenu.add(primerMenuItem);
		viewGenePopupMenu.addSeparator();
		JMenuItem viewAllMenuItem = new JMenuItem("Show all");
		viewAllMenuItem.addActionListener(e -> {
			List<AbstractTrack> tracks = genomeMain.getTracks();
			for (AbstractTrack track : tracks) {
				track.setVisible(true);
			}
			SwingUtilities.invokeLater(() -> {
				genomeMain.getController().getDrawProperties().setReCalculator(true);
				genomeMain.updateUI();
			});
		});
		viewGenePopupMenu.add(viewAllMenuItem);
		viewGenePopupMenu.addSeparator();
		JMenuItem refreshMutationFreq = new JMenuItem("Refresh mutation freq");
		// refreshMutationFreq.setIcon(SarsCov2Icons.get("Export.png"));
		refreshMutationFreq.setToolTipText("Refresh the mutation freq tarck in the genome browser.");
		refreshMutationFreq.addActionListener(e -> {
			SarsCov2ViewerController controller = genomeMain.getController();
			TreePopupMenu treePopupMenu = controller.getTreeLayoutProperties().getTreePopupMenu();
			treePopupMenu.refreshMutationFrequency();

		});
		viewGenePopupMenu.add(refreshMutationFreq);

		return viewGenePopupMenu;
	}
}
