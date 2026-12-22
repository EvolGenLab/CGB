package egps.module.ncov.gui.tree.control;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ItemEvent;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeListener;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.TreeLayoutControlPanel;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.tree.OutgroupOperator;

public class ZoomAndRotateContainner extends JPanel implements Turn2ThisLayoutPanel {

	private static final long serialVersionUID = -1683962941392360651L;

	private final SarsCov2ViewerController controller;

	private JSpinner spinnerVerticalOrWholeZoom;
	private JSpinner spinnerHorizontalChange;

	private ChangeListener ChangeListenerSpinnerVerticalZoom;
	private ChangeListener ChangeListenerSpinnerHorizontal;

	private JLabel lblHorizontalZoom;
	private JLabel labelVerticalZoom;
	private JCheckBox chckbxShowOutgroup;

	private final int defaultInitializeValue = 100;

	TreeLayoutControlPanel lastTreeLayoutControlPanel;
	private JLabel lblNewLabel;
	private JLabel lblNewLabel_1;
	private JCheckBox chckbxLockAspectRatio;

	public ZoomAndRotateContainner(SarsCov2ViewerController controller) {
		this.controller = controller;
		Font globalFont = SarsCov2ViewerController.getGlobalFont();

		GridBagLayout gbl_zoomAndRotate_1 = new GridBagLayout();
		gbl_zoomAndRotate_1.columnWidths = new int[] { 0, 0, 0 };
		gbl_zoomAndRotate_1.rowHeights = new int[] { 0, 0, 23, 23, 0, 12, 0 };
		gbl_zoomAndRotate_1.columnWeights = new double[] { 0.0, 0.0, 0.0 };
		gbl_zoomAndRotate_1.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		setLayout(gbl_zoomAndRotate_1);

		chckbxShowOutgroup = new JCheckBox("Show outgroup");
		chckbxShowOutgroup.setFocusable(false);
		chckbxShowOutgroup.setSelected(true);
		chckbxShowOutgroup.setFont(globalFont);
		GridBagConstraints gbc_chckbxShowOutgroup = new GridBagConstraints();
		gbc_chckbxShowOutgroup.gridwidth = 2;
		gbc_chckbxShowOutgroup.anchor = GridBagConstraints.WEST;
		gbc_chckbxShowOutgroup.insets = new Insets(0, 0, 5, 5);
		gbc_chckbxShowOutgroup.gridx = 0;
		gbc_chckbxShowOutgroup.gridy = 0;

//		shouldAddShowOutgroupCheckBox()主要是为了区分在2.0中是否绘制
		if (shouldAddShowOutgroupCheckBox()) {
			add(chckbxShowOutgroup, gbc_chckbxShowOutgroup);
		}

		chckbxShowOutgroup.addItemListener(e -> {
			boolean checkBoxSelected = e.getStateChange() == ItemEvent.SELECTED;
			action4checkBoxShowOutgroup(controller, checkBoxSelected);
		});

		JSeparator separator = new JSeparator();
		GridBagConstraints gbc_separator = new GridBagConstraints();
		gbc_separator.fill = GridBagConstraints.HORIZONTAL;
		gbc_separator.gridwidth = 2;
		gbc_separator.insets = new Insets(5, 0, 5, 5);
		gbc_separator.gridx = 0;
		gbc_separator.gridy = 1;
		if (shouldAddShowOutgroupCheckBox()) {
			add(separator, gbc_separator);
		}

		labelVerticalZoom = new JLabel("Height scale");
		labelVerticalZoom.setToolTipText("Zoom in or zoom out!");
		labelVerticalZoom.setFont(globalFont);
		GridBagConstraints gbc_labelVerticalZoom = new GridBagConstraints();
		gbc_labelVerticalZoom.anchor = GridBagConstraints.WEST;
		gbc_labelVerticalZoom.insets = new Insets(0, 0, 5, 5);
		gbc_labelVerticalZoom.gridx = 0;
		gbc_labelVerticalZoom.gridy = 2;
		add(labelVerticalZoom, gbc_labelVerticalZoom);

		spinnerVerticalOrWholeZoom = new JSpinner();
		spinnerVerticalOrWholeZoom
				.setModel(new SpinnerNumberModel(defaultInitializeValue, defaultInitializeValue, 100000, 1));
		spinnerVerticalOrWholeZoom.setFont(globalFont);
		GridBagConstraints gbc_spinnerVerticalZoom = new GridBagConstraints();
		gbc_spinnerVerticalZoom.insets = new Insets(0, 0, 5, 5);
		gbc_spinnerVerticalZoom.gridx = 1;
		gbc_spinnerVerticalZoom.gridy = 2;
		add(spinnerVerticalOrWholeZoom, gbc_spinnerVerticalZoom);

		lblNewLabel = new JLabel("%");
		GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
		gbc_lblNewLabel.insets = new Insets(0, 0, 5, 0);
		gbc_lblNewLabel.gridx = 2;
		gbc_lblNewLabel.gridy = 2;
		add(lblNewLabel, gbc_lblNewLabel);

		lblHorizontalZoom = new JLabel("Width  scale");
		lblHorizontalZoom.setToolTipText("Zoom in or zoom out!");
		lblHorizontalZoom.setFont(globalFont);
		GridBagConstraints gbc_lblHorizontalZoom = new GridBagConstraints();
		gbc_lblHorizontalZoom.anchor = GridBagConstraints.WEST;
		gbc_lblHorizontalZoom.insets = new Insets(0, 0, 5, 5);
		gbc_lblHorizontalZoom.gridx = 0;
		gbc_lblHorizontalZoom.gridy = 3;
		add(lblHorizontalZoom, gbc_lblHorizontalZoom);

		spinnerHorizontalChange = new JSpinner();
		spinnerHorizontalChange
				.setModel(new SpinnerNumberModel(defaultInitializeValue, defaultInitializeValue, 100000, 1));
		spinnerHorizontalChange.setFont(globalFont);
		GridBagConstraints gbc_spinnerHorizontalChange = new GridBagConstraints();
		gbc_spinnerHorizontalChange.fill = GridBagConstraints.HORIZONTAL;
		gbc_spinnerHorizontalChange.anchor = GridBagConstraints.WEST;
		gbc_spinnerHorizontalChange.insets = new Insets(0, 0, 5, 5);
		gbc_spinnerHorizontalChange.gridx = 1;
		gbc_spinnerHorizontalChange.gridy = 3;
		add(spinnerHorizontalChange, gbc_spinnerHorizontalChange);

		lblNewLabel_1 = new JLabel("%");
		GridBagConstraints gbc_lblNewLabel_1 = new GridBagConstraints();
		gbc_lblNewLabel_1.insets = new Insets(0, 0, 5, 0);
		gbc_lblNewLabel_1.gridx = 2;
		gbc_lblNewLabel_1.gridy = 3;
		add(lblNewLabel_1, gbc_lblNewLabel_1);

		chckbxLockAspectRatio = new JCheckBox("Lock aspect ratio");
		chckbxLockAspectRatio.setFont(globalFont);
		GridBagConstraints gbc_chckbxLockAspectRatio = new GridBagConstraints();
		gbc_chckbxLockAspectRatio.fill = GridBagConstraints.HORIZONTAL;
		gbc_chckbxLockAspectRatio.gridwidth = 2;
		gbc_chckbxLockAspectRatio.insets = new Insets(0, 0, 5, 5);
		gbc_chckbxLockAspectRatio.gridx = 0;
		gbc_chckbxLockAspectRatio.gridy = 4;
		add(chckbxLockAspectRatio, gbc_chckbxLockAspectRatio);

		JSeparator separator_1 = new JSeparator();
		GridBagConstraints gbc_separator_1 = new GridBagConstraints();
		gbc_separator_1.insets = new Insets(0, 0, 0, 5);
		gbc_separator_1.fill = GridBagConstraints.HORIZONTAL;
		gbc_separator_1.anchor = GridBagConstraints.WEST;
		gbc_separator_1.gridwidth = 2;
		gbc_separator_1.gridx = 0;
		gbc_separator_1.gridy = 5;
		add(separator_1, gbc_separator_1);

		ChangeListenerSpinnerHorizontal = e -> {
			JSpinner source = (JSpinner) e.getSource();
			int value = (int) source.getValue();

			Dimension heightAndWidthChangeDimension = getHeightAndWidthChangeDimension(value);
			if (chckbxLockAspectRatio.isSelected()) {
				controller.discreteZoomInOrOut(heightAndWidthChangeDimension.height,
						heightAndWidthChangeDimension.width);

				spinnerVerticalOrWholeZoom.removeChangeListener(ChangeListenerSpinnerVerticalZoom);
				spinnerVerticalOrWholeZoom.setValue(value);
				spinnerVerticalOrWholeZoom.addChangeListener(ChangeListenerSpinnerVerticalZoom);
			} else {
				controller.discreteZoomInOrOut(0, heightAndWidthChangeDimension.width);
			}
		};

		ChangeListenerSpinnerVerticalZoom = e -> {
			Object source = e.getSource();
			JSpinner slider = (JSpinner) source;
			int value = (int) slider.getValue();

			Dimension heightAndWidthChangeDimension = getHeightAndWidthChangeDimension(value);
			if (chckbxLockAspectRatio.isSelected()) {
				controller.discreteZoomInOrOut(heightAndWidthChangeDimension.height,
						heightAndWidthChangeDimension.width);

				spinnerHorizontalChange.removeChangeListener(ChangeListenerSpinnerHorizontal);
				spinnerHorizontalChange.setValue(value);
				spinnerHorizontalChange.addChangeListener(ChangeListenerSpinnerHorizontal);
			} else {
				controller.discreteZoomInOrOut(heightAndWidthChangeDimension.height, 0);
			}
		};

		// 初始化状态与监听
		actionsTurn2ThisLayout(TreeLayoutControlPanel.RECTANGULAR_LAYOUT);

	}

	protected boolean shouldAddShowOutgroupCheckBox() {
		return true;
	}

	protected void action4checkBoxShowOutgroup(SarsCov2ViewerController controller, boolean checkBoxSelected) {
		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();
		GraphicsNode root = treeLayoutProperties.getRoot();

		if (checkBoxSelected) {
			treeLayoutProperties.setShowOutgroup(true);

			GraphicsNode newRoot = OutgroupOperator.dealWithOutgroup(true, treeLayoutProperties.getOutgroupProperty(),
					root);
			controller.letGlobalTreePanelChangeRoot(newRoot);
		} else {
			treeLayoutProperties.setShowOutgroup(false);
			GraphicsNode newRoot = OutgroupOperator.dealWithOutgroup(false, treeLayoutProperties.getOutgroupProperty(),
					root);
			controller.letGlobalTreePanelChangeRoot(newRoot);
		}
	}

	public Dimension getHeightAndWidthChangeDimension(int value) {
		Dimension treePanelDimensize = controller.getGlobalPhylogeneticTreePanel().getTreePanelDimensize();

		double increaseFactor = 0.01 * (value - defaultInitializeValue);
		int heightChange = (int) (increaseFactor * treePanelDimensize.getHeight());
		int widthChange = (int) (increaseFactor * treePanelDimensize.getWidth());

		// System.out.println(heightChange+"\t"+widthChange);
		return new Dimension(widthChange, heightChange);
	}

	@Override
	public void actionsTurn2ThisLayout(TreeLayoutControlPanel conPanl) {
		removeAllListeners();
		switch (conPanl) {
		case SLOPE_LAYOUT:
			switchBetweenLayout(conPanl);
			addAllListeners(conPanl);
			chckbxShowOutgroup.setEnabled(true);
			break;
		case RECTANGULAR_LAYOUT:
			switchBetweenLayout(conPanl);
			addAllListeners(conPanl);
			chckbxShowOutgroup.setEnabled(true);
			break;
		case CIRCULAR_LAYOUT:
			switchBetweenLayout(conPanl);
			addAllListeners(conPanl);
			chckbxShowOutgroup.setEnabled(true);
			break;
		case RADICAL_LAYOUT:
			switchBetweenLayout(conPanl);
			addAllListeners(conPanl);

			SwingUtilities.invokeLater(() -> {
				chckbxShowOutgroup.setSelected(false);
				chckbxShowOutgroup.setEnabled(false);
			});
			break;
		case SPRIAL_LAYOUT:
			switchBetweenLayout(conPanl);
			addAllListeners(conPanl);
			chckbxShowOutgroup.setEnabled(true);
			break;
		default:
			break;
		}

		lastTreeLayoutControlPanel = conPanl;

	}

	private boolean isWholeZoomLayout(TreeLayoutControlPanel controlPanel) {
		if (controlPanel == TreeLayoutControlPanel.SLOPE_LAYOUT
				|| controlPanel == TreeLayoutControlPanel.RECTANGULAR_LAYOUT) {
			return false;
		}

		return true;
	}

	private void switchBetweenLayout(TreeLayoutControlPanel conPanl) {

		// Vertical就是whole
		int verticalValue = (int) spinnerVerticalOrWholeZoom.getValue();
		if (isWholeZoomLayout(conPanl)) {
			if (!isWholeZoomLayout(lastTreeLayoutControlPanel)) {
				// 从rectangular或者 slope 变成whole
				int horizontalValue = (int) spinnerHorizontalChange.getValue();

				if (verticalValue > horizontalValue) {
					spinnerHorizontalChange.setValue(verticalValue);
				} else if (verticalValue < horizontalValue) {
					spinnerVerticalOrWholeZoom.setValue(horizontalValue);
				}
			}

		} else {
			if (isWholeZoomLayout(lastTreeLayoutControlPanel)) {
				// 从whole变成分开的的slope 或者 rectangular layout
				spinnerHorizontalChange.setValue(verticalValue);
			}
		}

	}

	private void removeAllListeners() {

		spinnerVerticalOrWholeZoom.removeChangeListener(ChangeListenerSpinnerVerticalZoom);
		spinnerHorizontalChange.removeChangeListener(ChangeListenerSpinnerHorizontal);

	}

	private void addAllListeners(TreeLayoutControlPanel conPanl) {
		spinnerVerticalOrWholeZoom.addChangeListener(ChangeListenerSpinnerVerticalZoom);
		spinnerHorizontalChange.addChangeListener(ChangeListenerSpinnerHorizontal);

		if (isWholeZoomLayout(conPanl)) {
			chckbxLockAspectRatio.setSelected(true);
			chckbxLockAspectRatio.setEnabled(false);
		} else {
			chckbxLockAspectRatio.setSelected(false);
			chckbxLockAspectRatio.setEnabled(true);
		}

	}

	public void resetZoomInAndOut2zero() {
		removeAllListeners();

		spinnerVerticalOrWholeZoom.setValue(defaultInitializeValue);
		spinnerHorizontalChange.setValue(defaultInitializeValue);

		spinnerVerticalOrWholeZoom.addChangeListener(ChangeListenerSpinnerVerticalZoom);
		spinnerHorizontalChange.addChangeListener(ChangeListenerSpinnerHorizontal);
	}

	public void resetZoomLayoutPanel(int newHeight, int newWidth) {
		PhylogeneticTreePanel globalPhylogeneticTreePanel = controller.getGlobalPhylogeneticTreePanel();
		int oriWidth = globalPhylogeneticTreePanel.getWidth();
		int oriHeight = globalPhylogeneticTreePanel.getHeight();
		removeAllListeners();

		double d1 = newHeight / (double) oriHeight;
		double d2 = newWidth / (double) oriWidth;
		spinnerVerticalOrWholeZoom.setValue((int) (d1 * 100));
		spinnerHorizontalChange.setValue((int) (d2 * 100));

		spinnerVerticalOrWholeZoom.addChangeListener(ChangeListenerSpinnerVerticalZoom);
		spinnerHorizontalChange.addChangeListener(ChangeListenerSpinnerHorizontal);
	}

}
