package egps.module.ncov.gui.tree.control;

import java.awt.FlowLayout;

import javax.swing.ButtonGroup;
import javax.swing.JPanel;

import com.jidesoft.swing.JideToggleButton;

import egps.SarsCov2Icons;
import egps.module.ncov.enums.TreeLayoutControlPanel;

public class LayoutSwither extends JPanel {

	private JideToggleButton radialCladogram;
	private JideToggleButton slopeCladogram;
	private JideToggleButton spiralPhyloWithAlphaPhylogram;
	private JideToggleButton circularPhylogram;
	protected JideToggleButton standardPhylogram;

	protected JideToggleButton prevButton;

	public LayoutSwither() {

	}

	public LayoutSwither(LeftTreeLayoutPanel leftTreeLayoutPanel) {
		setLayout(new FlowLayout(FlowLayout.CENTER, 10, 5));

		ButtonGroup group = new ButtonGroup();

		standardPhylogram = new JideToggleButton();
		standardPhylogram.setToolTipText("Rectangular layout");
		standardPhylogram.setIcon(SarsCov2Icons.get("standardPladogram.png"));
		standardPhylogram.setSelected(true);
		prevButton = standardPhylogram;
		standardPhylogram.addActionListener(e -> {
			if (standardPhylogram.isSelected() && prevButton != standardPhylogram) {
				leftTreeLayoutPanel.showCardLayout(TreeLayoutControlPanel.RECTANGULAR_LAYOUT);
				prevButton = standardPhylogram;
			}
		});

		add(standardPhylogram);
		group.add(standardPhylogram);

		circularPhylogram = new JideToggleButton();
		circularPhylogram.setToolTipText("Circular Layout");
		circularPhylogram.setIcon(SarsCov2Icons.get("circularPhylo.png"));
		circularPhylogram.addActionListener(e -> {
			if (circularPhylogram.isSelected() && prevButton != circularPhylogram) {
				leftTreeLayoutPanel.showCardLayout(TreeLayoutControlPanel.CIRCULAR_LAYOUT);
				prevButton = circularPhylogram;
			}
		});

		add(circularPhylogram);
		group.add(circularPhylogram);

		spiralPhyloWithAlphaPhylogram = new JideToggleButton();
		spiralPhyloWithAlphaPhylogram.setToolTipText("Sprial layout");
		spiralPhyloWithAlphaPhylogram.setIcon(SarsCov2Icons.get("sprialAlpha.png"));
		spiralPhyloWithAlphaPhylogram.addActionListener(e -> {
			if (spiralPhyloWithAlphaPhylogram.isSelected() && prevButton != spiralPhyloWithAlphaPhylogram) {
				leftTreeLayoutPanel.showCardLayout(TreeLayoutControlPanel.SPRIAL_LAYOUT);
				prevButton = spiralPhyloWithAlphaPhylogram;
			}
		});
		add(spiralPhyloWithAlphaPhylogram);
		group.add(spiralPhyloWithAlphaPhylogram);

		slopeCladogram = new JideToggleButton();
		slopeCladogram.setToolTipText("Slant layout");
		slopeCladogram.setIcon(SarsCov2Icons.get("slopeCladogram.png"));
		slopeCladogram.addActionListener(e -> {
			if (slopeCladogram.isSelected() && prevButton != slopeCladogram) {
				leftTreeLayoutPanel.showCardLayout(TreeLayoutControlPanel.SLOPE_LAYOUT);
				prevButton = slopeCladogram;
			}
		});

		add(slopeCladogram);
		group.add(slopeCladogram);

		radialCladogram = new JideToggleButton();
		radialCladogram.setToolTipText("Radial layout");
		radialCladogram.setIcon(SarsCov2Icons.get("radicalClado.png"));
		radialCladogram.addActionListener(e -> {
			if (radialCladogram.isSelected() && prevButton != radialCladogram) {
				leftTreeLayoutPanel.showCardLayout(TreeLayoutControlPanel.RADICAL_LAYOUT);
				prevButton = radialCladogram;
			}
		});

		add(radialCladogram);
		group.add(radialCladogram);

	}

	public void enableTreeLayoutSwitherButtons(boolean enable) {
		radialCladogram.setEnabled(enable);
		slopeCladogram.setEnabled(enable);
		spiralPhyloWithAlphaPhylogram.setEnabled(enable);
		circularPhylogram.setEnabled(enable);
		standardPhylogram.setEnabled(enable);
	}

}
