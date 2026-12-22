package genBrowser2.gui.genome;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.text.DecimalFormat;
import java.util.List;

import javax.swing.JTextArea;
import javax.swing.JToolTip;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.gui.genome.Ncov2019GenomeBarJShap;
import egps.module.ncov.gui.genome.Ncov2019GenomeBarPlot;

/**
 * 
 * CGB2.0的barplot的tooltip与CGB1.0不同
 *  
 * @title Ncov2019GenomeBarPlot2dot0
 * @createdDate 2023-06-08 11:14
 * @lastModifiedDate 2023-06-08 11:14
 * @author yjn
 * @since 1.7
 *
 */
public class Ncov2019GenomeBarPlot2dot0 extends Ncov2019GenomeBarPlot {
	DecimalFormat decimalFormat = new DecimalFormat("0.0000");

	public Ncov2019GenomeBarPlot2dot0(Ncov2019GenomeMain genomeMain) {
		super(genomeMain);

	}

	@Override
	public JToolTip createToolTip() {
		JToolTip tip = super.createToolTip();

		List<Double> frequencyList = dataModel.getCharScore();
		int pos = ((Ncov2019GenomeBarJShap) shape).getPos();
		StringBuilder s = new StringBuilder();
		s.append("Frequency:").append(decimalFormat.format(frequencyList.get(pos - 1))).append("\n");
		s.append("Position:").append(pos);

		JTextArea jLabel = new JTextArea(s.toString());
		tip.add(jLabel, BorderLayout.CENTER);

		Dimension preferredSize = tip.getPreferredSize();
		preferredSize.setSize(220, 60);
		tip.setPreferredSize(preferredSize);

		return tip;
	}

}
