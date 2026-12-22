package egps.module.ncov.gui.tree.control;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JLabel;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.tree.SlopeLayoutProperty;

public class SubSlopeLayout extends CommonSubLayoutPanel {
	private JSpinner spinner;
	private JSlider slider;
	private JLabel lblRotation;
	private JSlider sliderRotation;
	private JSpinner spinnerRotation;
	private JSeparator separator;

	/**
	 * 什么都没有！
	 *
	 * @param controller
	 */
	public SubSlopeLayout(SarsCov2ViewerController controller) {
		super(controller);
		setBorder(new EmptyBorder(15, 15, 15, 15));

		Font globalFont = SarsCov2ViewerController.getGlobalFont();
		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 0, 0, 0, 0 };
		gridBagLayout.rowHeights = new int[] { 0, 0, 0, 0, 0, 0 };
		gridBagLayout.columnWeights = new double[] { 0.0, 0.0, 0.0, Double.MIN_VALUE };
		gridBagLayout.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		setLayout(gridBagLayout);

		JLabel lblLeafLocationRatio = new JLabel("Leaf location ratio");
		lblLeafLocationRatio.setFont(globalFont);
		GridBagConstraints gbc_lblLeafLocationRatio = new GridBagConstraints();
		gbc_lblLeafLocationRatio.insets = new Insets(0, 0, 5, 5);
		gbc_lblLeafLocationRatio.gridx = 1;
		gbc_lblLeafLocationRatio.gridy = 0;
		add(lblLeafLocationRatio, gbc_lblLeafLocationRatio);

		slider = new JSlider();
		slider.setFocusable(false);
		slider.setValue(80);
		slider.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent e) {
				int value = slider.getValue();
				spinner.setValue(value);
			}
		});
		slider.setPreferredSize(new Dimension(100, 23));
		GridBagConstraints gbc_slider = new GridBagConstraints();
		gbc_slider.anchor = GridBagConstraints.WEST;
		gbc_slider.insets = new Insets(0, 0, 5, 5);
		gbc_slider.gridx = 1;
		gbc_slider.gridy = 1;
		add(slider, gbc_slider);

		spinner = new JSpinner();
		spinner.setFont(globalFont);
		spinner.setModel(new SpinnerNumberModel(80, 0, 100, 1));
		GridBagConstraints gbc_spinner = new GridBagConstraints();
		gbc_spinner.insets = new Insets(0, 0, 5, 0);
		gbc_spinner.gridx = 2;
		gbc_spinner.gridy = 1;
		add(spinner, gbc_spinner);
		
		separator = new JSeparator();
		GridBagConstraints gbc_separator = new GridBagConstraints();
		gbc_separator.gridwidth = 3;
		gbc_separator.fill = GridBagConstraints.HORIZONTAL;
		gbc_separator.insets = new Insets(0, 0, 5, 5);
		gbc_separator.gridx = 1;
		gbc_separator.gridy = 2;
		add(separator, gbc_separator);

		lblRotation = new JLabel("Rotation");
		lblRotation.setFont(globalFont);
		GridBagConstraints gbc_lblRotation = new GridBagConstraints();
		gbc_lblRotation.anchor = GridBagConstraints.WEST;
		gbc_lblRotation.insets = new Insets(0, 0, 5, 5);
		gbc_lblRotation.gridx = 1;
		gbc_lblRotation.gridy = 3;
		add(lblRotation, gbc_lblRotation);

		sliderRotation = new JSlider();
		sliderRotation.setPreferredSize(new Dimension(100, 23));
		sliderRotation.setMaximum(360);
		sliderRotation.setValue(0);
		sliderRotation.setFocusable(false);
		GridBagConstraints gbc_sliderRotation = new GridBagConstraints();
		gbc_sliderRotation.anchor = GridBagConstraints.WEST;
		gbc_sliderRotation.insets = new Insets(0, 0, 0, 5);
		gbc_sliderRotation.gridx = 1;
		gbc_sliderRotation.gridy = 4;
		add(sliderRotation, gbc_sliderRotation);

		spinnerRotation = new JSpinner();
		spinnerRotation.setFont(globalFont);
		spinnerRotation.setModel(new SpinnerNumberModel(0, 0, 360, 1));
		GridBagConstraints gbc_spinnerRotation = new GridBagConstraints();
		gbc_spinnerRotation.gridx = 2;
		gbc_spinnerRotation.gridy = 4;
		add(spinnerRotation, gbc_spinnerRotation);

		sliderRotation.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent e) {
				int value = sliderRotation.getValue();
				spinnerRotation.setValue(value);
			}
		});
		spinnerRotation.addChangeListener(e -> {
			JSpinner source = (JSpinner) e.getSource();
			int value = (int) source.getValue();
			sliderRotation.setValue(value);
			controller.getTreeLayoutProperties().setSlopeLayoutRotationDeg(value);
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		});

		spinner.addChangeListener(e -> {
			JSpinner source = (JSpinner) e.getSource();
			int value = (int) source.getValue();
			slider.setValue(value);
			SlopeLayoutProperty slopeLayoutProperety = controller.getTreeLayoutProperties().getSlopeLayoutProperety();
			slopeLayoutProperety.setLeafLocationRightMostRatio(0.01 * value);
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		});

	}

}
