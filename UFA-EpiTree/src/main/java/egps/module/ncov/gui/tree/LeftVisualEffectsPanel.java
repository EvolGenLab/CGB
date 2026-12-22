package egps.module.ncov.gui.tree;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.prefs.Preferences;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;

import org.apache.commons.lang3.tuple.Pair;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.tree.TreeLayoutProperties;

@SuppressWarnings("serial")
public class LeftVisualEffectsPanel extends JPanel {
	private JSpinner spinnerOfWidth;
	private JSpinner spinnerOfHeight;

	private final String WIDTH_KEY = "width";
	private final String HEIGHT_KEY = "height";

	public LeftVisualEffectsPanel(SarsCov2ViewerController controller) {
		setBorder(new EmptyBorder(15, 15, 15, 15));

		Font globalFont = SarsCov2ViewerController.getGlobalFont();
		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 0, 0, 0, 0 };
		gridBagLayout.rowHeights = new int[] { 0, 0, 0, 0 };
		gridBagLayout.columnWeights = new double[] { 0.0, 0.0, 0.0, Double.MIN_VALUE };
		gridBagLayout.rowWeights = new double[] { 0.0, 0.0, 0.0, Double.MIN_VALUE };
		setLayout(gridBagLayout);

		JLabel lblBranchLength = new JLabel("Horizontal display resolution");
		lblBranchLength.setToolTipText("Parameters for number of nodes per unit area. The closer it is to 0, the faster the display speed will be.");
		lblBranchLength.setFont(globalFont);
		GridBagConstraints gbc_lblBranchLength = new GridBagConstraints();
		gbc_lblBranchLength.anchor = GridBagConstraints.EAST;
		gbc_lblBranchLength.insets = new Insets(0, 0, 5, 5);
		gbc_lblBranchLength.gridx = 0;
		gbc_lblBranchLength.gridy = 0;
		add(lblBranchLength, gbc_lblBranchLength);

		spinnerOfWidth = new JSpinner(new SpinnerNumberModel(50, 1, 100, 1));
		GridBagConstraints gbc_spinnerOfWidth = new GridBagConstraints();
		gbc_spinnerOfWidth.insets = new Insets(0, 0, 5, 5);
		gbc_spinnerOfWidth.gridx = 1;
		gbc_spinnerOfWidth.gridy = 0;
		add(spinnerOfWidth, gbc_spinnerOfWidth);

		JLabel lblNewLabel = new JLabel("%");
		lblNewLabel.setFont(globalFont);
		GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
		gbc_lblNewLabel.insets = new Insets(0, 0, 5, 0);
		gbc_lblNewLabel.gridx = 2;
		gbc_lblNewLabel.gridy = 0;
		add(lblNewLabel, gbc_lblNewLabel);

		JLabel lblHieghtDisplayRatio = new JLabel("Vertical display resolution");
		lblHieghtDisplayRatio.setToolTipText("Parameters for number of nodes per unit area. The closer it is to 0, the faster the display speed will be.");
		lblHieghtDisplayRatio.setFont(globalFont);
		GridBagConstraints gbc_lblHieghtDisplayRatio = new GridBagConstraints();
		gbc_lblHieghtDisplayRatio.anchor = GridBagConstraints.EAST;
		gbc_lblHieghtDisplayRatio.insets = new Insets(0, 0, 5, 5);
		gbc_lblHieghtDisplayRatio.gridx = 0;
		gbc_lblHieghtDisplayRatio.gridy = 1;
		add(lblHieghtDisplayRatio, gbc_lblHieghtDisplayRatio);

		spinnerOfHeight = new JSpinner(new SpinnerNumberModel(30, 1, 100, 1));
		GridBagConstraints gbc_spinnerOfHeight = new GridBagConstraints();
		gbc_spinnerOfHeight.insets = new Insets(0, 0, 5, 5);
		gbc_spinnerOfHeight.gridx = 1;
		gbc_spinnerOfHeight.gridy = 1;
		add(spinnerOfHeight, gbc_spinnerOfHeight);

		JLabel lblNewLabel_2 = new JLabel("%");
		lblNewLabel_2.setFont(globalFont);
		GridBagConstraints gbc_lblNewLabel_2 = new GridBagConstraints();
		gbc_lblNewLabel_2.insets = new Insets(0, 0, 5, 0);
		gbc_lblNewLabel_2.gridx = 2;
		gbc_lblNewLabel_2.gridy = 1;
		add(lblNewLabel_2, gbc_lblNewLabel_2);

		Preferences userNodeForPackage = Preferences.userNodeForPackage(this.getClass());
		spinnerOfHeight.setValue((int) ( 100 * userNodeForPackage.getDouble(HEIGHT_KEY, 0.5) ));
		spinnerOfWidth.setValue((int) ( 100 * userNodeForPackage.getDouble(WIDTH_KEY, 0.3)) );

		spinnerOfHeight.addChangeListener(e -> {
			execProcedure(controller);
		});
		spinnerOfWidth.addChangeListener(e -> {
			execProcedure(controller);
		});
	}

	private void execProcedure(SarsCov2ViewerController controller) {
		Pair<Double, Double> displayRatio = getDisplayRatio();
		TreeLayoutProperties.WIDTH_COMPRESS_FACTOR = displayRatio.getLeft();
		TreeLayoutProperties.HEIGHT_COMPRESS_FACTOR = displayRatio.getRight();

		controller.reCalculateTreeLayoutAndRefreshViewPort();
	}

	public Pair<Double, Double> getDisplayRatio() {
		Double width = (Double) (0.01 * (int) spinnerOfWidth.getValue());
		Double height = (Double) (0.01 * (int) spinnerOfHeight.getValue());

		return Pair.of(width, height);
	}

	public void saveProperties() {
		Pair<Double, Double> displayRatio = getDisplayRatio();
		Preferences userNodeForPackage = Preferences.userNodeForPackage(this.getClass());
		userNodeForPackage.putDouble(WIDTH_KEY, displayRatio.getLeft());
		userNodeForPackage.putDouble(HEIGHT_KEY, displayRatio.getRight());
	}

}
