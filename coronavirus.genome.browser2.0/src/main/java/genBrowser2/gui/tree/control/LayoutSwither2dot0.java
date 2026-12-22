package genBrowser2.gui.tree.control;

import java.awt.FlowLayout;

import javax.swing.ButtonGroup;

import com.jidesoft.swing.JideToggleButton;

import egps.SarsCov2Icons;
import egps.module.ncov.gui.tree.control.LayoutSwither;
import egps.module.ncov.gui.tree.control.LeftTreeLayoutPanel;

public class LayoutSwither2dot0 extends LayoutSwither {

	public LayoutSwither2dot0(LeftTreeLayoutPanel leftTreeLayoutPanel) {
		setLayout(new FlowLayout(FlowLayout.CENTER, 10, 5));

		ButtonGroup group = new ButtonGroup();

		standardPhylogram = new JideToggleButton();
		standardPhylogram.setToolTipText("Rectangular layout");
		standardPhylogram.setIcon(SarsCov2Icons.get("standardPladogram.png"));
		standardPhylogram.setSelected(true);
		prevButton = standardPhylogram;
		standardPhylogram.addActionListener(e -> {
			if (standardPhylogram.isSelected() && prevButton != standardPhylogram) {
				prevButton = standardPhylogram;
			}
		});

		// 只有一种layout，所以不绘制图标了
//		add(standardPhylogram);
		group.add(standardPhylogram);

	}

	@Override
	public void enableTreeLayoutSwitherButtons(boolean enable) {
		standardPhylogram.setEnabled(enable);
	}

}
