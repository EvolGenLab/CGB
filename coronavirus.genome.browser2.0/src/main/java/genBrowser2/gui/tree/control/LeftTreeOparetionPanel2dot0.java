package genBrowser2.gui.tree.control;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;

import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import egps.SarsCov2Icons;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.ColorScheme;
import egps.module.ncov.gui.colorscheme.DialogFrame;
import egps.module.ncov.gui.tree.LeftTreeOparetionPanel;
import egps.module.ncov.model.entity.CountriesByContinent;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.util.JFontChooser;
import egps.module.ncov.util.render.CountryRender;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.gui.colorscheme.ContentPanelCountry2dot0;
import genBrowser2.gui.filter.LeftDataOperationPanel2dot0;
import genBrowser2.gui.main.NeededResource4CGB2dot0;
import genBrowser2.gui.tree.PhylogeneticTreePanel2dot0;

public class LeftTreeOparetionPanel2dot0 extends LeftTreeOparetionPanel implements ItemListener {

	private JRadioButton rdbtnCountriesRegions;
	private JRadioButton rdbtnNoColorRendering;
	private JRadioButton rdbtnCollectionDate;
	private JRadioButton rdbtnCustomized;
	private JCheckBox checkBranchLabel;
	private JComboBox<String> branchLabelComboBox;
	private JCheckBox checkbxHighlightBackMuts;
	private JButton btnCountryAdj;
	private JButton buttonDateAdj;

	// 这个属性主要供branchLabel的动作判定，要区分是tab切换导致的状态变化还是鼠标点击导致的
	private boolean isTabChanged = false;
	private final LeftTreeOparetionAction leftTreeOparetionAction;

	public LeftTreeOparetionPanel2dot0(SarsCov2ViewerController controller) {
		this.controller = controller;

		leftTreeOparetionAction = new LeftTreeOparetionAction(controller);

		Font globalFont = SarsCov2ViewerController.getGlobalFont();
		Font titleFont = SarsCov2ViewerController.getTitleFont();
		setBorder(new EmptyBorder(15, 15, 15, 15));
		GridBagLayout gbl_panel = new GridBagLayout();
		gbl_panel.columnWidths = new int[] { 60, 60, 60, 60 };

		gbl_panel.rowHeights = new int[] { 0, 0, 0, 34, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 };

		gbl_panel.columnWeights = new double[] { 0.0, 0.0, 0.0, 0.0 };

		gbl_panel.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
				0.0 };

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
				NeededResource4CGB2dot0.executeTheAction(() -> {
					leftTreeOparetionAction.changeFont();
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
				NeededResource4CGB2dot0.executeTheAction(() -> {
					leftTreeOparetionAction.changeColorForSelectedNodesInTreePanel();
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
		gbc_AxisFontButton.insets = new Insets(0, 0, 5, 0);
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
		gbc_nodeDecreaseButton.insets = new Insets(0, 0, 5, 0);
		gbc_nodeDecreaseButton.gridx = 3;
		gbc_nodeDecreaseButton.gridy = 3;
		add(nodeDecreaseButton, gbc_nodeDecreaseButton);
		nodeDecreaseButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.decreaseSizeForSelectedNodesInTreePanel();
			}
		});

		JLabel lblTreeInfromation = new JLabel("Tree infromation");
		lblTreeInfromation.setFont(titleFont);
		GridBagConstraints gbc_lblTreeInfromation = new GridBagConstraints();
		gbc_lblTreeInfromation.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblTreeInfromation.gridwidth = 3;
		gbc_lblTreeInfromation.insets = new Insets(0, 0, 5, 5);
		gbc_lblTreeInfromation.gridx = 0;
		gbc_lblTreeInfromation.gridy = 4;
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
		gbc_btnLeaf.gridy = 5;
		add(scaleBar, gbc_btnLeaf);

		JToggleButton showleaveLabel = new JToggleButton("");
		showleaveLabel.setFocusable(false);
		showleaveLabel.setToolTipText("Show leave label.");
		showleaveLabel.setIcon(SarsCov2Icons.get("showLeafNodeLabel.png"));
		showleaveLabel.addActionListener(new ActionListener() {

			public void actionPerformed(ActionEvent e) {
				NeededResource4CGB2dot0.executeTheAction(() -> {
					boolean success = leftTreeOparetionAction.showLeafLabel(showleaveLabel.isSelected());
					if (!success) {
						showleaveLabel.setSelected(false);
					}
				});
			}
		});
		GridBagConstraints gbc_btnNewButton1 = new GridBagConstraints();
		gbc_btnNewButton1.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnNewButton1.insets = new Insets(0, 0, 5, 5);
		gbc_btnNewButton1.gridx = 1;
		gbc_btnNewButton1.gridy = 5;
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
		gbc_button2.gridy = 5;
		add(displayTitle, gbc_button2);

		axisButton = new JToggleButton("");
		axisButton.setSelected(true);
		GridBagConstraints gbc_axisButton = new GridBagConstraints();
		gbc_axisButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_axisButton.insets = new Insets(0, 0, 5, 5);
		gbc_axisButton.gridx = 3;
		gbc_axisButton.gridy = 5;
		axisButton.setToolTipText("Show the x-axis!");
		axisButton.setIcon(SarsCov2Icons.get("scale.png"));
		add(axisButton, gbc_axisButton);
		axisButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				controller.getTreeLayoutProperties().setShowAxisBar(axisButton.isSelected());
				controller.refreshPhylogeneticTree();
			}
		});

		JLabel lblBranchDisplay = new JLabel("Branch display");
		lblBranchDisplay.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 14));
		GridBagConstraints gbc_lblBranchDisplay = new GridBagConstraints();
		gbc_lblBranchDisplay.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblBranchDisplay.gridwidth = 2;
		gbc_lblBranchDisplay.insets = new Insets(0, 0, 5, 5);
		gbc_lblBranchDisplay.gridx = 0;
		gbc_lblBranchDisplay.gridy = 6;
		add(lblBranchDisplay, gbc_lblBranchDisplay);

		checkBranchLabel = new JCheckBox("Branch label");
		checkBranchLabel.setToolTipText("Show the branch label on the branch, the display type can be set on right.");
		checkBranchLabel.setFocusable(false);
		checkBranchLabel.setFont(globalFont);
		GridBagConstraints gbc_chckbxBranchLabel = new GridBagConstraints();
		gbc_chckbxBranchLabel.fill = GridBagConstraints.HORIZONTAL;
		gbc_chckbxBranchLabel.gridwidth = 2;
		gbc_chckbxBranchLabel.insets = new Insets(0, 0, 5, 5);
		gbc_chckbxBranchLabel.gridx = 0;
		gbc_chckbxBranchLabel.gridy = 7;
		add(checkBranchLabel, gbc_chckbxBranchLabel);

		branchLabelComboBox = new JComboBox<String>();
		branchLabelComboBox.setToolTipText("Set the branch label type");
		branchLabelComboBox.setFocusable(false);
		branchLabelComboBox.setModel(
				new DefaultComboBoxModel<String>(new String[] { "Mutaion string", "Mutation bar", "Branch length" }));
		branchLabelComboBox.setFont(globalFont);
		GridBagConstraints gbc_comboBox = new GridBagConstraints();
		gbc_comboBox.gridwidth = 2;
		gbc_comboBox.insets = new Insets(0, 0, 5, 0);
		gbc_comboBox.fill = GridBagConstraints.HORIZONTAL;
		gbc_comboBox.gridx = 2;
		gbc_comboBox.gridy = 7;
		add(branchLabelComboBox, gbc_comboBox);

		checkbxHighlightBackMuts = new JCheckBox("Highlight multiple hit");
		checkbxHighlightBackMuts.setToolTipText("Hight the mutation that mutate at the postion twice.");
		checkbxHighlightBackMuts.setFont(globalFont);
		GridBagConstraints gbc_chckbxHighlightBackMuts = new GridBagConstraints();
		gbc_chckbxHighlightBackMuts.insets = new Insets(0, 0, 5, 0);
		gbc_chckbxHighlightBackMuts.anchor = GridBagConstraints.WEST;
		gbc_chckbxHighlightBackMuts.gridwidth = 4;
		gbc_chckbxHighlightBackMuts.gridx = 0;
		gbc_chckbxHighlightBackMuts.gridy = 8;
		add(checkbxHighlightBackMuts, gbc_chckbxHighlightBackMuts);

		checkBranchLabel.addActionListener(e -> {
			if (!isTabChanged) {
				boolean selected = checkBranchLabel.isSelected();
				checkbxHighlightBackMuts.setEnabled(selected);
				getCurrentPhylogeneticTreePanel().setShowBrachLabel(selected);
				NeededResource4CGB2dot0.executeTheAction(() -> {
					leftTreeOparetionAction.showBranchLabel(checkBranchLabel.isSelected(),
							checkbxHighlightBackMuts.isSelected(), branchLabelComboBox.getSelectedIndex());
				});
			}

		});

		branchLabelComboBox.addActionListener(e -> {
			if (!isTabChanged) {
				getCurrentPhylogeneticTreePanel().setBranchLabelIndex(branchLabelComboBox.getSelectedIndex());
				NeededResource4CGB2dot0.executeTheAction(() -> {
					leftTreeOparetionAction.showBranchLabel(checkBranchLabel.isSelected(),
							checkbxHighlightBackMuts.isSelected(), branchLabelComboBox.getSelectedIndex());
				});

			}

		});

		checkbxHighlightBackMuts.addActionListener(e -> {
			if (!isTabChanged) {
				getCurrentPhylogeneticTreePanel().setShowHighlightBackMuts(checkbxHighlightBackMuts.isSelected());
				if (!checkBranchLabel.isSelected()) {
					return;
				}

				NeededResource4CGB2dot0.executeTheAction(() -> {
					leftTreeOparetionAction.showBranchLabel(checkBranchLabel.isSelected(),
							checkbxHighlightBackMuts.isSelected(), branchLabelComboBox.getSelectedIndex());
				});
			}
		});

		JLabel lblColorScheme = new JLabel("Color scheme");
		lblColorScheme.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 14));
		GridBagConstraints gbc_lblColorScheme = new GridBagConstraints();
		gbc_lblColorScheme.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblColorScheme.gridwidth = 2;
		gbc_lblColorScheme.insets = new Insets(0, 0, 5, 5);
		gbc_lblColorScheme.gridx = 0;
		gbc_lblColorScheme.gridy = 9;
		add(lblColorScheme, gbc_lblColorScheme);

		ButtonGroup buttonGroup = new ButtonGroup();

		rdbtnNoColorRendering = new JRadioButton("No color rendering");
		rdbtnNoColorRendering.setFocusable(false);
		rdbtnNoColorRendering.setToolTipText("");
		rdbtnNoColorRendering.setFont(globalFont);
		GridBagConstraints gbc_rdbtnNoColorRendering = new GridBagConstraints();
		gbc_rdbtnNoColorRendering.gridwidth = 3;
		gbc_rdbtnNoColorRendering.anchor = GridBagConstraints.WEST;
		gbc_rdbtnNoColorRendering.insets = new Insets(0, 0, 5, 5);
		gbc_rdbtnNoColorRendering.gridx = 0;
		gbc_rdbtnNoColorRendering.gridy = 10;
		add(rdbtnNoColorRendering, gbc_rdbtnNoColorRendering);
		buttonGroup.add(rdbtnNoColorRendering);

		rdbtnCountriesRegions = new JRadioButton("Countries & regions");
		rdbtnCountriesRegions.setFocusable(false);
		rdbtnCountriesRegions.setSelected(true);
		rdbtnCountriesRegions.setToolTipText("Warning: Please take care to interpret the results!");
		rdbtnCountriesRegions.setFont(globalFont);
		GridBagConstraints gbc_rdbtnCountriesRegions = new GridBagConstraints();
		gbc_rdbtnCountriesRegions.gridwidth = 3;
		gbc_rdbtnCountriesRegions.anchor = GridBagConstraints.WEST;
		gbc_rdbtnCountriesRegions.insets = new Insets(0, 0, 5, 5);
		gbc_rdbtnCountriesRegions.gridx = 0;
		gbc_rdbtnCountriesRegions.gridy = 11;
		add(rdbtnCountriesRegions, gbc_rdbtnCountriesRegions);
		buttonGroup.add(rdbtnCountriesRegions);

		btnCountryAdj = new JButton();
		btnCountryAdj.setIcon(SarsCov2Icons.get("color.png"));
		btnCountryAdj.setFocusable(false);
		btnCountryAdj.setFont(globalFont);
		btnCountryAdj.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {

				CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
				CountriesByContinent countriesByContinent = countryJsonOperator.getCountriesByContinent();
				ContentPanelCountry2dot0 filterCountryPanel = new ContentPanelCountry2dot0(countriesByContinent,
						controller);

				DialogFrame countryDialog = new DialogFrame(filterCountryPanel);
				countryDialog.setTitle("Country & region renderer");
				countryDialog.setSize(1500, 800);
				countryDialog.setLocationRelativeTo(SarsCov2MainFrame.getInstance());
				countryDialog.setVisible(true);
			}
		});

		GridBagConstraints gbc_btnCountryAdj = new GridBagConstraints();
		gbc_btnCountryAdj.insets = new Insets(0, 0, 5, 0);
		gbc_btnCountryAdj.gridx = 3;
		gbc_btnCountryAdj.gridy = 11;
		add(btnCountryAdj, gbc_btnCountryAdj);

		rdbtnCollectionDate = new JRadioButton("Collection date");
		rdbtnCollectionDate.setFocusable(false);
		rdbtnCollectionDate.setFont(globalFont);
		GridBagConstraints gbc_rdbtnCollectionDate = new GridBagConstraints();
		gbc_rdbtnCollectionDate.gridwidth = 3;
		gbc_rdbtnCollectionDate.anchor = GridBagConstraints.WEST;
		gbc_rdbtnCollectionDate.insets = new Insets(0, 0, 5, 5);
		gbc_rdbtnCollectionDate.gridx = 0;
		gbc_rdbtnCollectionDate.gridy = 12;
		add(rdbtnCollectionDate, gbc_rdbtnCollectionDate);
		buttonGroup.add(rdbtnCollectionDate);

		buttonDateAdj = new JButton();
		buttonDateAdj.setIcon(SarsCov2Icons.get("color.png"));
		buttonDateAdj.setFocusable(false);
		buttonDateAdj.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				DialogFrame dialog = DialogFrame.obetainDateDialog(controller);
				dialog.setVisible(true);
			}
		});
		buttonDateAdj.setEnabled(false);
		buttonDateAdj.setFont(globalFont);
		GridBagConstraints gbc_buttonDateAdj = new GridBagConstraints();
		gbc_buttonDateAdj.insets = new Insets(0, 0, 5, 0);
		gbc_buttonDateAdj.gridx = 3;
		gbc_buttonDateAdj.gridy = 12;
		add(buttonDateAdj, gbc_buttonDateAdj);

		rdbtnCustomized = new JRadioButton("Customization");
		rdbtnCustomized.setFocusable(false);
		rdbtnCustomized.setEnabled(false);
		rdbtnCustomized.setFont(globalFont);
		GridBagConstraints gbc_rdbtnCustomized = new GridBagConstraints();
		gbc_rdbtnCustomized.gridwidth = 2;
		gbc_rdbtnCustomized.anchor = GridBagConstraints.WEST;
		gbc_rdbtnCustomized.insets = new Insets(0, 0, 5, 5);
		gbc_rdbtnCustomized.gridx = 0;
		gbc_rdbtnCustomized.gridy = 13;
		add(rdbtnCustomized, gbc_rdbtnCustomized);
		buttonGroup.add(rdbtnCustomized);

		rdbtnNoColorRendering.addItemListener(this);
		rdbtnCountriesRegions.addItemListener(this);
		rdbtnCollectionDate.addItemListener(this);
		rdbtnCustomized.addItemListener(this);

		JButton btnAddCustomedScheme = new JButton("Add customized scheme");
		btnAddCustomedScheme.setFocusable(false);
		btnAddCustomedScheme.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Runnable callBack = () -> {
					letCustomizedRadioButtonBeSelected();
				};
				DialogFrame dialog = DialogFrame.obetainCustomizedTreeDialog(controller, callBack);
				dialog.setVisible(true);

			}
		});
		btnAddCustomedScheme.setFont(globalFont);
		GridBagConstraints gbc_btnAddCustomedScheme = new GridBagConstraints();
		gbc_btnAddCustomedScheme.insets = new Insets(0, 0, 0, 5);
		gbc_btnAddCustomedScheme.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnAddCustomedScheme.gridwidth = 4;
		gbc_btnAddCustomedScheme.gridx = 0;
		gbc_btnAddCustomedScheme.gridy = 14;
		add(btnAddCustomedScheme, gbc_btnAddCustomedScheme);

		new Thread(() -> {
			renderAccording2Country();
		}).start();

	}

	public void letCustomizedRadioButtonBeSelected() {
		rdbtnCustomized.setSelected(true);
		controller.setColorScheme(ColorScheme.CUSTOMIZED);

	}

	private void renderAccording2Country() {
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		CountriesByContinent countriesByContinent = countryJsonOperator.getCountriesByContinent();
		CountryRender countryRender = new CountryRender(countriesByContinent);
		countryRender.renderNodes(controller.getTreeLayoutProperties().getRoot());
	}

	private PhylogeneticTreePanel2dot0 getCurrentPhylogeneticTreePanel() {
		LeftDataOperationPanel2dot0 leftDataOperationPanel2dot0 = (LeftDataOperationPanel2dot0) controller
				.getLeftControlPanelContainner().getLeftDataOperationPanel();
		return leftDataOperationPanel2dot0.getCurrentPhylogeneticTreePanel();
	}

	/**
	 * 
	 * 在tab切换时，刷新branchLabel相关参数的显示
	 * 
	 * @title refreshBrachLabelSet
	 * @createdDate 2023-08-16 10:51
	 * @lastModifiedDate 2023-08-16 10:51
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void refreshBrachLabelSet() {
		isTabChanged = true;
		checkBranchLabel.setSelected(getCurrentPhylogeneticTreePanel().isShowBrachLabel());
		branchLabelComboBox.setSelectedIndex(getCurrentPhylogeneticTreePanel().getBranchLabelIndex());

		checkbxHighlightBackMuts.setSelected(getCurrentPhylogeneticTreePanel().isShowHighlightBackMuts());
		isTabChanged = false;

		// 注意要记得重新可视化树
		controller.getTreeLayoutProperties().setShowBranchLabel(checkBranchLabel.isSelected(),
				checkbxHighlightBackMuts.isSelected(), branchLabelComboBox.getSelectedIndex());
		getCurrentPhylogeneticTreePanel().updatePhylogeneticTreePanel();
	}

	/**
	 * 
	 * 当撤销自定义染色的时候，需要调用此方法重新设置别的染色方案的选中
	 * 
	 * @title setButtonSelected
	 * @createdDate 2020-11-11 15:38
	 * @lastModifiedDate 2020-11-11 15:38
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param colorScheme
	 * @return void
	 */
	public void setButtonSelected(ColorScheme colorScheme) {
		switch (colorScheme) {
		case NO_COLOR:
			rdbtnNoColorRendering.setSelected(true);
			break;
		case COUNTRIESREGIONS:
			rdbtnCountriesRegions.setSelected(true);
			break;
		case COLLECTIONDATE:
			rdbtnCollectionDate.setSelected(true);
			break;
		case CUSTOMIZED:
			rdbtnCustomized.setSelected(true);
			break;
		}
	}

	@Override
	public void itemStateChanged(ItemEvent e) {
		boolean isCustomized = false;

		if (e.getStateChange() == ItemEvent.DESELECTED) {
			return;
		}

		ColorScheme colorScheme = null;
		Object source = e.getSource();

		if (source == rdbtnNoColorRendering) {
			btnCountryAdj.setEnabled(false);
			buttonDateAdj.setEnabled(false);
			colorScheme = ColorScheme.NO_COLOR;
		} else if (source == rdbtnCountriesRegions) {
			btnCountryAdj.setEnabled(true);
			buttonDateAdj.setEnabled(false);
			controller.refreshPhylogeneticTree();
			colorScheme = ColorScheme.COUNTRIESREGIONS;
		} else if (source == rdbtnCollectionDate) {
			btnCountryAdj.setEnabled(false);
			buttonDateAdj.setEnabled(true);
			colorScheme = ColorScheme.COLLECTIONDATE;
		} else {
			btnCountryAdj.setEnabled(false);
			buttonDateAdj.setEnabled(false);
			colorScheme = ColorScheme.CUSTOMIZED;
			isCustomized = true;
		}

		if (!isCustomized) {
			final ColorScheme tt = colorScheme;
			new Thread(() -> {
				controller.changeColorScheme(tt);
			}).start();
		}

	}

}
