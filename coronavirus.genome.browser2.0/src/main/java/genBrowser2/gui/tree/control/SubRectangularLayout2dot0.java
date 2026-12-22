package genBrowser2.gui.tree.control;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JCheckBox;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.control.SubRectangularLayout;
import egps.module.ncov.gui.tree.control.Turn2ThisLayoutPanel;

public class SubRectangularLayout2dot0 extends SubRectangularLayout implements Turn2ThisLayoutPanel {

	/**
	 * Create the panel.
	 *
	 * @param controller
	 */
	public SubRectangularLayout2dot0(SarsCov2ViewerController controller) {
		super(controller);
	}

	@Override
	protected void setPanel() {
		setBorder(new EmptyBorder(0, 10, 0, 10));
		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 100, 0, 0 };
		gridBagLayout.rowHeights = new int[] { 0, 29, 0, 0 };
		gridBagLayout.columnWeights = new double[] { 0.0, 0.0, 0.0 };
		gridBagLayout.rowWeights = new double[] { 0.0, 0.0, 0.0, Double.MIN_VALUE };
		setLayout(gridBagLayout);

		checkBoxShowRoot = new JCheckBox("Show root");
		checkBoxShowRoot.setFocusable(false);
		checkBoxShowRoot.setToolTipText("");
		checkBoxShowRoot.setFont(globalFont);
		GridBagConstraints gbc_checkBoxShowRoot = new GridBagConstraints();
//		gbc_checkBoxShowRoot.fill = GridBagConstraints.HORIZONTAL;
		gbc_checkBoxShowRoot.gridwidth = 2;
		gbc_checkBoxShowRoot.anchor = GridBagConstraints.WEST;
		gbc_checkBoxShowRoot.insets = new Insets(0, 5, 5, 5);
		gbc_checkBoxShowRoot.gridx = 0;
		gbc_checkBoxShowRoot.gridy = 1;
		add(checkBoxShowRoot, gbc_checkBoxShowRoot);
		checkBoxShowRoot.addItemListener(e -> {
			boolean selected = (e.getStateChange() == ItemEvent.SELECTED);
			controller.getTreeLayoutProperties().setShowRoot(selected);
			controller.refreshPhylogeneticTree();
			rootLengthSlider.setEnabled(selected);
			rootLengthSpinner.setEnabled(selected);
		});

		rootLengthSlider = new JSlider();
		rootLengthSlider.setFocusable(false);
		rootLengthSlider.setValue(20);
		rootLengthSlider.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent e) {
				int value = rootLengthSlider.getValue();
				rootLengthSpinner.setValue(value);
			}
		});

		rootLengthSlider.setPreferredSize(new Dimension(100, 23));
		GridBagConstraints gbc_rootLengthSlider = new GridBagConstraints();
		gbc_rootLengthSlider.insets = new Insets(0, 0, 0, 5);
		gbc_rootLengthSlider.gridwidth = 2;
		gbc_rootLengthSlider.gridx = 0;
		gbc_rootLengthSlider.gridy = 2;

		add(rootLengthSlider, gbc_rootLengthSlider);

		rootLengthSpinner = new JSpinner();
		rootLengthSpinner.setFont(globalFont);
		rootLengthSpinner.setModel(new SpinnerNumberModel(20, 0, 100, 1));
		GridBagConstraints gbc_rootLengthSpinner = new GridBagConstraints();
		gbc_rootLengthSpinner.anchor = GridBagConstraints.WEST;
		gbc_rootLengthSpinner.gridx = 2;
		gbc_rootLengthSpinner.gridy = 2;

		add(rootLengthSpinner, gbc_rootLengthSpinner);

		rootLengthSpinnerChangeListener = e -> {
			JSpinner source = (JSpinner) e.getSource();
			int value = (int) source.getValue();
			rootLengthSlider.setValue(value);
			controller.getTreeLayoutProperties().setRootTipLength(value);
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		}

		;
		rootLengthSpinner.addChangeListener(rootLengthSpinnerChangeListener);

		rootLengthSlider.setEnabled(false);
		rootLengthSpinner.setEnabled(false);
	}

}
