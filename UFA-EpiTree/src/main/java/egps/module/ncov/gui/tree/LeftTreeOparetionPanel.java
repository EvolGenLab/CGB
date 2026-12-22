package egps.module.ncov.gui.tree;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSeparator;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import egps.SarsCov2Icons;
import egps.common.gui.dialog.SwingDialog;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.lineagetype.LineageTypeOperation;
import egps.module.ncov.gui.tree.annotation.LineageMarkTypeAnnotater;
import egps.module.ncov.gui.tree.annotation.MarkStyle;
import egps.module.ncov.model.tree.AnnotationsProperties4LinageType;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.JFontChooser;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.plugin.unified.SarsCov2MainFrame;

@SuppressWarnings("serial")
public class LeftTreeOparetionPanel extends JPanel {

	protected SarsCov2ViewerController controller;
	protected JToggleButton scaleBar;
	protected JToggleButton axisButton;
	private JRadioButton rdbtnNoClassification;
	private JRadioButton rdbtnLSClassification;
	private JRadioButton rdbtnABCClassification;
	private JRadioButton rdbtnSD614GClassification;
	private JComboBox<String> comboBoxLinageMarkStyle;
	private ItemListener comboBoxLinageMarkStyleItemListener;

	LineageMarkTypeAnnotater lastLineageMarkTypeAnnotater;
	MarkStyle lastMarkStyle;

	final LineageTypeOperation lineageTypeOperator;

	public LeftTreeOparetionPanel() {
		lineageTypeOperator = null;
	}

	public LeftTreeOparetionPanel(SarsCov2ViewerController controller) {
		this.controller = controller;

		lineageTypeOperator = new LineageTypeOperation(NeededResource4SARSCov2.obtainLinageInformation());

		Font globalFont = SarsCov2ViewerController.getGlobalFont();
		Font titleFont = SarsCov2ViewerController.getTitleFont();
		setBorder(new EmptyBorder(15, 15, 15, 15));
		GridBagLayout gbl_panel = new GridBagLayout();
		gbl_panel.columnWidths = new int[] { 60, 60, 60, 60 };

		gbl_panel.rowHeights = new int[] { 0, 0, 0, 34, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 };

		gbl_panel.columnWeights = new double[] { 0.0, 0.0, 0.0, 0.0 };

		gbl_panel.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
				0.0, Double.MIN_VALUE };

		setLayout(gbl_panel);

		JLabel lblGraphicEffects = new JLabel("Graphic effects");
		lblGraphicEffects.setFont(titleFont);
		GridBagConstraints gbc_lblGraphicEffects = new GridBagConstraints();
		gbc_lblGraphicEffects.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblGraphicEffects.gridwidth = 3;
		gbc_lblGraphicEffects.insets = new Insets(0, 0, 5, 5);
		gbc_lblGraphicEffects.gridx = 0;
		gbc_lblGraphicEffects.gridy = 1;
		add(lblGraphicEffects, gbc_lblGraphicEffects);

		JButton btnFont = new JButton();
		btnFont.setFocusable(false);
		btnFont.setToolTipText("Change font of nodes, including leave label and branch label.");
		btnFont.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {

				SwingUtilities.invokeLater(() -> {

					TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();
					
					if (!treeLayoutProperties.isShowBranchLabel() && ! treeLayoutProperties.isShowLeaveLabel()) {
						SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Operation error",
								"You need to show branch label or leaf label first!");
						return;
					}
					
					Font initialFont = treeLayoutProperties.getGlobalFont();
					String[] size = new String[] { "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "14",
							"16", "18", "20" };
					JFontChooser jFontChooser = new JFontChooser(initialFont, size);
					int showDialog = jFontChooser.showDialog(SarsCov2MainFrame.getInstance());

					if (showDialog == JFontChooser.OK_OPTION) {
						Font font = jFontChooser.getSelectedFont();
						controller.getTreeLayoutProperties().setGlobalFont(font);

						boolean showLeaveLabel = controller.getTreeLayoutProperties().isShowLeaveLabel();
						if (showLeaveLabel) {
							controller.showLeaveLabel(showLeaveLabel);
						}
					}
				});
			}
		});

		JButton btnChangeColor = new JButton("");
		btnChangeColor.setFocusable(false);
		btnChangeColor.setToolTipText("<html><body>" + "Change color of selected nodes, including its offsprings."
				+ " <br> " + "(You can use the Color scheme panel below for more customized color scheme)"
				+ "</body></html>");
		btnChangeColor.setIcon(SarsCov2Icons.get("color.png"));
		btnChangeColor.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				SwingUtilities.invokeLater(() -> {
					controller.changeColorForSelectedNodesInTreePanel();
				});
			}
		});
		GridBagConstraints gbc_btnBranchLengthAs = new GridBagConstraints();
		gbc_btnBranchLengthAs.fill = GridBagConstraints.BOTH;
		gbc_btnBranchLengthAs.insets = new Insets(0, 0, 5, 5);
		gbc_btnBranchLengthAs.gridx = 0;
		gbc_btnBranchLengthAs.gridy = 2;
		add(btnChangeColor, gbc_btnBranchLengthAs);
		btnFont.setIcon(SarsCov2Icons.get("font2.png"));
		GridBagConstraints gbc_btnFont = new GridBagConstraints();
		gbc_btnFont.fill = GridBagConstraints.BOTH;
		gbc_btnFont.insets = new Insets(0, 0, 5, 5);
		gbc_btnFont.gridx = 1;
		gbc_btnFont.gridy = 2;
		add(btnFont, gbc_btnFont);

		JButton titleFontButton = new JButton("");
		titleFontButton.setIcon(SarsCov2Icons.get("statementFont.png"));
		titleFontButton.setToolTipText("Change font of the statement below. ");
		GridBagConstraints gbc_titleFontButton = new GridBagConstraints();
		gbc_titleFontButton.fill = GridBagConstraints.BOTH;
		gbc_titleFontButton.insets = new Insets(0, 0, 5, 5);
		gbc_titleFontButton.gridx = 2;
		gbc_titleFontButton.gridy = 2;
		add(titleFontButton, gbc_titleFontButton);
		titleFontButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {

				SwingUtilities.invokeLater(() -> {

					Font initialFont = controller.getTreeLayoutProperties().getTitleFont();
					String[] size = new String[] { "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "14",
							"16", "18", "20", "22" };
					JFontChooser jFontChooser = new JFontChooser(initialFont, size);
					int showDialog = jFontChooser.showDialog(SarsCov2MainFrame.getInstance());

					if (showDialog == JFontChooser.OK_OPTION) {
						Font font = jFontChooser.getSelectedFont();
						controller.getTreeLayoutProperties().setTitleFont(font);
						controller.reCalculateTreeLayoutAndRefreshViewPort();
					}
				});
			}
		});

		JButton axisFontButton = new JButton("");
		axisFontButton.setIcon(SarsCov2Icons.get("scale_font.png"));
		axisFontButton.setToolTipText("Change font of x-axis and plotting scale.");
		GridBagConstraints gbc_AxisFontButton = new GridBagConstraints();
		gbc_AxisFontButton.fill = GridBagConstraints.BOTH;
		gbc_AxisFontButton.insets = new Insets(0, 0, 5, 5);
		gbc_AxisFontButton.gridx = 3;
		gbc_AxisFontButton.gridy = 2;
		add(axisFontButton, gbc_AxisFontButton);
		axisFontButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {

				SwingUtilities.invokeLater(() -> {

					Font initialFont = controller.getTreeLayoutProperties().getAxisFont();
					String[] size = new String[] { "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "14",
							"16", "18", "20", "22" };
					JFontChooser jFontChooser = new JFontChooser(initialFont, size);
					int showDialog = jFontChooser.showDialog(SarsCov2MainFrame.getInstance());

					if (showDialog == JFontChooser.OK_OPTION) {
						Font font = jFontChooser.getSelectedFont();
						controller.getTreeLayoutProperties().setAxisFont(font);
						controller.reCalculateTreeLayoutAndRefreshViewPort();
					}
				});
			}
		});

		JButton lineIncreaseButton = new JButton("");
		lineIncreaseButton.setFocusable(false);
		lineIncreaseButton.setIcon(SarsCov2Icons.get("Line_add.png"));
		GridBagConstraints gbc_lineIncreaseButton = new GridBagConstraints();
		gbc_lineIncreaseButton.insets = new Insets(0, 0, 5, 5);
		gbc_lineIncreaseButton.fill = GridBagConstraints.BOTH;
		gbc_lineIncreaseButton.gridx = 0;
		gbc_lineIncreaseButton.gridy = 3;
		add(lineIncreaseButton, gbc_lineIncreaseButton);

		lineIncreaseButton.setToolTipText(
				"<html><body>Increase the line thickness of selected nodes, including its offsprings.<br>(The line thickness of the whole tree will be changed if no nodes are selected)</html></body>");
		lineIncreaseButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.increaseLineThinknessForSelectedNodesInTreePanel();
			}
		});

		JButton lineDecreaseButton = new JButton("");
		lineDecreaseButton.setToolTipText(
				"<html><body>Decrease the line thickness of selected nodes, including its offsprings.<br> (The line thickness of the whole tree will be changed if no nodes are selected)</html></body>");
		lineDecreaseButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.decreaseLineThinknessForSelectedNodesInTreePanel();
			}
		});
		lineDecreaseButton.setFocusable(false);
		lineDecreaseButton.setIcon(SarsCov2Icons.get("Line_minus.png"));
		GridBagConstraints gbc_lineDecreaseButton = new GridBagConstraints();
		gbc_lineDecreaseButton.insets = new Insets(0, 0, 5, 5);
		gbc_lineDecreaseButton.fill = GridBagConstraints.BOTH;
		gbc_lineDecreaseButton.gridx = 1;
		gbc_lineDecreaseButton.gridy = 3;
		add(lineDecreaseButton, gbc_lineDecreaseButton);

		JButton nodeIncreaseButton = new JButton("");
		nodeIncreaseButton.setIcon(SarsCov2Icons.get("node_add.png"));
		nodeIncreaseButton.setToolTipText(
				"<html><body>Increase the size of selected nodes, including its offsprings.<br>(The node size of the whole tree will be changed if no nodes are selected)</html></body>");
		GridBagConstraints gbc_nodeIncreaseButton = new GridBagConstraints();
		gbc_nodeIncreaseButton.fill = GridBagConstraints.BOTH;
		gbc_nodeIncreaseButton.insets = new Insets(0, 0, 5, 5);
		gbc_nodeIncreaseButton.gridx = 2;
		gbc_nodeIncreaseButton.gridy = 3;
		add(nodeIncreaseButton, gbc_nodeIncreaseButton);
		nodeIncreaseButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.increaseSizeForSelectedNodesInTreePanel();
			}
		});

		JButton nodeDecreaseButton = new JButton("");
		nodeDecreaseButton.setIcon(SarsCov2Icons.get("node_minus.png"));
		nodeDecreaseButton.setToolTipText(
				"<html><body>Decrease the size of selected nodes, including its offsprings.<br>(The node size of the whole tree will be changed if no nodes are selected)</html></body>");
		GridBagConstraints gbc_nodeDecreaseButton = new GridBagConstraints();
		gbc_nodeDecreaseButton.fill = GridBagConstraints.BOTH;
		gbc_nodeDecreaseButton.insets = new Insets(0, 0, 5, 5);
		gbc_nodeDecreaseButton.gridx = 3;
		gbc_nodeDecreaseButton.gridy = 3;
		add(nodeDecreaseButton, gbc_nodeDecreaseButton);
		nodeDecreaseButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.decreaseSizeForSelectedNodesInTreePanel();
			}
		});

		JSeparator separator_2 = new JSeparator();
		GridBagConstraints gbc_separator_2 = new GridBagConstraints();
		gbc_separator_2.fill = GridBagConstraints.HORIZONTAL;
		gbc_separator_2.gridwidth = 4;
		gbc_separator_2.insets = new Insets(0, 0, 5, 0);
		gbc_separator_2.gridx = 0;
		gbc_separator_2.gridy = 4;
		add(separator_2, gbc_separator_2);

		JLabel lblTreeInfromation = new JLabel("Tree infromation");
		lblTreeInfromation.setFont(titleFont);
		GridBagConstraints gbc_lblTreeInfromation = new GridBagConstraints();
		gbc_lblTreeInfromation.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblTreeInfromation.gridwidth = 3;
		gbc_lblTreeInfromation.insets = new Insets(0, 0, 5, 5);
		gbc_lblTreeInfromation.gridx = 0;
		gbc_lblTreeInfromation.gridy = 5;
		add(lblTreeInfromation, gbc_lblTreeInfromation);

		scaleBar = new JToggleButton("");
		scaleBar.setFocusable(false);
		scaleBar.setToolTipText("Show the plotting scale for the phylogram.");
		scaleBar.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.getTreeLayoutProperties().setShowScaleBar(scaleBar.isSelected() && scaleBar.isEnabled());
				controller.refreshPhylogeneticTree();
			}
		});
		scaleBar.setIcon(SarsCov2Icons.get("ruler.png"));
		GridBagConstraints gbc_btnLeaf = new GridBagConstraints();
		gbc_btnLeaf.fill = GridBagConstraints.BOTH;
		gbc_btnLeaf.insets = new Insets(0, 0, 5, 5);
		gbc_btnLeaf.gridx = 0;
		gbc_btnLeaf.gridy = 6;
		add(scaleBar, gbc_btnLeaf);

		JToggleButton showleaveLabel = new JToggleButton("");
		showleaveLabel.setFocusable(false);
		showleaveLabel.setToolTipText("Show leave label.");
		showleaveLabel.setIcon(SarsCov2Icons.get("showLeafNodeLabel.png"));
		showleaveLabel.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.showLeaveLabel(showleaveLabel.isSelected());
			}
		});
		GridBagConstraints gbc_btnNewButton1 = new GridBagConstraints();
		gbc_btnNewButton1.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnNewButton1.insets = new Insets(0, 0, 5, 5);
		gbc_btnNewButton1.gridx = 1;
		gbc_btnNewButton1.gridy = 6;
		add(showleaveLabel, gbc_btnNewButton1);

		JToggleButton displayTitle = new JToggleButton("");
		displayTitle.setFocusable(false);
		displayTitle.setToolTipText("Show the statement below.");
		displayTitle.setIcon(SarsCov2Icons.get("mingpian.png"));
		displayTitle.setSelected(true);
		displayTitle.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.getTreeLayoutProperties().setShowTitle(displayTitle.isSelected());
				controller.refreshPhylogeneticTree();
			}
		});
		GridBagConstraints gbc_button2 = new GridBagConstraints();
		gbc_button2.fill = GridBagConstraints.HORIZONTAL;
		gbc_button2.insets = new Insets(0, 0, 5, 5);
		gbc_button2.gridx = 2;
		gbc_button2.gridy = 6;
		add(displayTitle, gbc_button2);

		axisButton = new JToggleButton("");
		axisButton.setSelected(true);
		GridBagConstraints gbc_axisButton = new GridBagConstraints();
		gbc_axisButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_axisButton.insets = new Insets(0, 0, 5, 5);
		gbc_axisButton.gridx = 3;
		gbc_axisButton.gridy = 6;
		axisButton.setToolTipText("Show the x-axis!");
		axisButton.setIcon(SarsCov2Icons.get("scale.png"));
		add(axisButton, gbc_axisButton);
		axisButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.getTreeLayoutProperties().setShowAxisBar(axisButton.isSelected());
				controller.refreshPhylogeneticTree();
			}
		});

		JSeparator separator_3 = new JSeparator();
		GridBagConstraints gbc_separator_3 = new GridBagConstraints();
		gbc_separator_3.insets = new Insets(0, 0, 5, 0);
		gbc_separator_3.fill = GridBagConstraints.HORIZONTAL;
		gbc_separator_3.gridwidth = 4;
		gbc_separator_3.gridx = 0;
		gbc_separator_3.gridy = 7;
		add(separator_3, gbc_separator_3);

		JLabel lblNewLabel = new JLabel("Lineage marker");
		lblNewLabel.setFont(titleFont);
		GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
		gbc_lblNewLabel.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblNewLabel.gridwidth = 3;
		gbc_lblNewLabel.insets = new Insets(0, 0, 5, 5);
		gbc_lblNewLabel.gridx = 0;
		gbc_lblNewLabel.gridy = 8;
		add(lblNewLabel, gbc_lblNewLabel);

		JLabel lblType = new JLabel("Type");
		lblType.setFont(globalFont);
		GridBagConstraints gbc_lblType = new GridBagConstraints();
		gbc_lblType.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblType.insets = new Insets(0, 0, 5, 5);
		gbc_lblType.gridx = 0;
		gbc_lblType.gridy = 9;
		add(lblType, gbc_lblType);

		ButtonGroup buttonGroup = new ButtonGroup();
		rdbtnNoClassification = new JRadioButton("None");
		rdbtnNoClassification.setFocusable(false);
		rdbtnNoClassification.setFont(globalFont);
		GridBagConstraints gbc_rdbtnNoClassification = new GridBagConstraints();
		gbc_rdbtnNoClassification.fill = GridBagConstraints.HORIZONTAL;
		gbc_rdbtnNoClassification.insets = new Insets(0, 0, 5, 0);
		gbc_rdbtnNoClassification.gridwidth = 3;
		gbc_rdbtnNoClassification.gridx = 1;
		gbc_rdbtnNoClassification.gridy = 9;
		add(rdbtnNoClassification, gbc_rdbtnNoClassification);
		buttonGroup.add(rdbtnNoClassification);
		rdbtnNoClassification.setSelected(true);
		rdbtnNoClassification.addActionListener(e -> {
			if (rdbtnNoClassification.isSelected()) {
				lastLineageMarkTypeAnnotater = null;
				displayLinageTypeInformation();
				/**
				 * comboBoxLinageMarkStyle.removeItemListener(comboBoxLinageMarkStyleItemListener);
				 * comboBoxLinageMarkStyle.removeAllItems();
				 * comboBoxLinageMarkStyle.addItemListener(comboBoxLinageMarkStyleItemListener);
				 */
			}
		});

		rdbtnSD614GClassification = new JRadioButton("S-D614G");
		rdbtnSD614GClassification.setFocusable(false);
		rdbtnSD614GClassification.setFont(globalFont);
		GridBagConstraints gbc_rdbtnSD614GClassification = new GridBagConstraints();
		gbc_rdbtnSD614GClassification.fill = GridBagConstraints.HORIZONTAL;
		gbc_rdbtnSD614GClassification.insets = new Insets(0, 0, 5, 0);
		gbc_rdbtnSD614GClassification.gridwidth = 3;
		gbc_rdbtnSD614GClassification.gridx = 1;
		gbc_rdbtnSD614GClassification.gridy = 10;
		add(rdbtnSD614GClassification, gbc_rdbtnSD614GClassification);
		buttonGroup.add(rdbtnSD614GClassification);
		rdbtnSD614GClassification.addActionListener(e -> {
			if (rdbtnSD614GClassification.isSelected()) {

				lastLineageMarkTypeAnnotater = LineageMarkTypeAnnotater.SD614G;
				/**
				 * comboBoxLinageMarkStyle.removeItemListener(comboBoxLinageMarkStyleItemListener);
				 * comboBoxLinageMarkStyle.removeAllItems(); for (String string :
				 * comboBoxLinageMarkStyleItems) { comboBoxLinageMarkStyle.addItem(string); }
				 * comboBoxLinageMarkStyle.addItemListener(comboBoxLinageMarkStyleItemListener);
				 *
				 * if (lastMarkStyle == null) { lastMarkStyle = MarkStyle.SidewardCladeAnno; }
				 */
				displayLinageTypeInformation();
			}
		});

		rdbtnLSClassification = new JRadioButton("L/S");
		rdbtnLSClassification.setFocusable(false);
		rdbtnLSClassification.setFont(globalFont);
		GridBagConstraints gbc_rdbtnLSClassification = new GridBagConstraints();
		gbc_rdbtnLSClassification.fill = GridBagConstraints.HORIZONTAL;
		gbc_rdbtnLSClassification.insets = new Insets(0, 0, 5, 0);
		gbc_rdbtnLSClassification.gridwidth = 3;
		gbc_rdbtnLSClassification.gridx = 1;
		gbc_rdbtnLSClassification.gridy = 11;
		add(rdbtnLSClassification, gbc_rdbtnLSClassification);
		buttonGroup.add(rdbtnLSClassification);
		rdbtnLSClassification.addActionListener(e -> {
			if (rdbtnLSClassification.isSelected()) {
				lastLineageMarkTypeAnnotater = LineageMarkTypeAnnotater.LS;
				/**
				 * comboBoxLinageMarkStyle.removeItemListener(comboBoxLinageMarkStyleItemListener);
				 * comboBoxLinageMarkStyle.removeAllItems(); for (String string :
				 * comboBoxLinageMarkStyleItems) { comboBoxLinageMarkStyle.addItem(string); }
				 * comboBoxLinageMarkStyle.addItemListener(comboBoxLinageMarkStyleItemListener);
				 *
				 * if (lastMarkStyle == null) { lastMarkStyle = MarkStyle.SidewardCladeAnno; }
				 */
				displayLinageTypeInformation();
			}
		});

		rdbtnABCClassification = new JRadioButton("A/B/C");
		rdbtnABCClassification.setFocusable(false);
		rdbtnABCClassification.setFont(globalFont);
		GridBagConstraints gbc_rdbtnABCClassification = new GridBagConstraints();
		gbc_rdbtnABCClassification.fill = GridBagConstraints.HORIZONTAL;
		gbc_rdbtnABCClassification.insets = new Insets(0, 0, 5, 0);
		gbc_rdbtnABCClassification.gridwidth = 3;
		gbc_rdbtnABCClassification.gridx = 1;
		gbc_rdbtnABCClassification.gridy = 12;
		add(rdbtnABCClassification, gbc_rdbtnABCClassification);
		buttonGroup.add(rdbtnABCClassification);
		rdbtnABCClassification.addActionListener(e -> {
			if (rdbtnABCClassification.isSelected()) {
				lastLineageMarkTypeAnnotater = LineageMarkTypeAnnotater.ABC;
				/**
				 * comboBoxLinageMarkStyle.removeItemListener(comboBoxLinageMarkStyleItemListener);
				 * comboBoxLinageMarkStyle.removeAllItems(); for (String string :
				 * comboBoxLinageMarkStyleItems) { comboBoxLinageMarkStyle.addItem(string); }
				 * comboBoxLinageMarkStyle.addItemListener(comboBoxLinageMarkStyleItemListener);
				 *
				 * if (lastMarkStyle == null) { lastMarkStyle = MarkStyle.SidewardCladeAnno; }
				 */
				displayLinageTypeInformation();
			}
		});

		JLabel lblStyle = new JLabel("Style");
		lblStyle.setFont(globalFont);
		GridBagConstraints gbc_lblStyle = new GridBagConstraints();
		gbc_lblStyle.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblStyle.insets = new Insets(0, 0, 5, 5);
		gbc_lblStyle.gridx = 0;
		gbc_lblStyle.gridy = 13;
		add(lblStyle, gbc_lblStyle);

		comboBoxLinageMarkStyle = new JComboBox<>();
		comboBoxLinageMarkStyle.setFocusable(false);
		comboBoxLinageMarkStyle.setFont(globalFont);
		GridBagConstraints gbc_comboBoxLinageMarkStyle = new GridBagConstraints();
		gbc_comboBoxLinageMarkStyle.insets = new Insets(0, 0, 5, 5);
		gbc_comboBoxLinageMarkStyle.gridwidth = 3;
		gbc_comboBoxLinageMarkStyle.fill = GridBagConstraints.HORIZONTAL;
		gbc_comboBoxLinageMarkStyle.gridx = 1;
		gbc_comboBoxLinageMarkStyle.gridy = 13;
		add(comboBoxLinageMarkStyle, gbc_comboBoxLinageMarkStyle);

		comboBoxLinageMarkStyleItemListener = new ItemListener() {
			@Override
			public void itemStateChanged(ItemEvent e) {

				if (e.getStateChange() == ItemEvent.SELECTED) {
					int selectedIndex = comboBoxLinageMarkStyle.getSelectedIndex();
					lastMarkStyle = MarkStyle.getMarkStyleFormIndex(selectedIndex);

					displayLinageTypeInformation();
				}
			}
		};

		lastMarkStyle = MarkStyle.SidewardCladeAnno;
		final String[] comboBoxLinageMarkStyleItems = MarkStyle.getMarkStyleItems();
		for (String string : comboBoxLinageMarkStyleItems) {
			comboBoxLinageMarkStyle.addItem(string);
		}
		comboBoxLinageMarkStyle.addItemListener(comboBoxLinageMarkStyleItemListener);
	}

	private void displayLinageTypeInformation() {
		controller.showGlobalTreePanel();

		// System.err.println("In display linage type\t"+getClass());

		AnnotationsProperties4LinageType linageTypeAnnotationsProperties = controller.getGlobalPhylogeneticTreePanel()
				.getLinageTypeAnnotationsProperties();

		if (lastLineageMarkTypeAnnotater == null) {

			if (linageTypeAnnotationsProperties.hasAnnotation()) {
				linageTypeAnnotationsProperties.clearAllAnnotation();
				controller.reCalculateTreeLayoutAndRefreshViewPort();
			}
		} else {
			linageTypeAnnotationsProperties.clearAllAnnotation();

			lastLineageMarkTypeAnnotater.configurateAnnotation(controller, linageTypeAnnotationsProperties,
					lastMarkStyle, lineageTypeOperator);
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		}

	}

	/**
	 * 这个按钮的状态是和当前树的布局是否支持显示scale bar和axis bar相关联的。 重构的时候要特别注意！
	 *
	 * @param enable
	 */
	public void enableScaleBarStates(boolean enable) {
		scaleBar.setEnabled(enable);
		axisButton.setEnabled(enable);
	}

}
