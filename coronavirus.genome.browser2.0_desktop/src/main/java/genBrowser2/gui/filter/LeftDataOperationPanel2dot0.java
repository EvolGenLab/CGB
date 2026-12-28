package genBrowser2.gui.filter;

import static java.time.temporal.ChronoUnit.DAYS;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import org.jdesktop.swingx.JXTaskPane;
import org.jdesktop.swingx.JXTaskPaneContainer;

import egps.SarsCov2Icons;
import egps.common.gui.dialog.SwingDialog;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.AgeRangeValueCalculator;
import egps.module.ncov.calculator.DateRangeValueCalculator;
import egps.module.ncov.enums.BranchLengthType;
import egps.module.ncov.gui.colorscheme.DialogFrame;
import egps.module.ncov.gui.filter.CountryElementForFilter;
import egps.module.ncov.gui.filter.FilterCountryRecordor;
import egps.module.ncov.gui.filter.LeftDataOperationPanel;
import egps.module.ncov.gui.filter.NcovLeftBoundedRangeModel;
import egps.module.ncov.gui.filter.NcovLeftDataDefaultBoundedRangeModel;
import egps.module.ncov.gui.filter.NcovLeftSlider;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.gui.main.GenBrowser2ContentPanel;
import genBrowser2.gui.main.NeededResource4CGB2dot0;
import genBrowser2.gui.tree.PhylogeneticTreePanel2dot0;
import genBrowser2.gui.tree.RectPhyloLayout4CGB2dot0;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

/**
 * 
 * 因为还是有部分东西可以共用，所以还是采用了继承
 * 
 * @title LeftDataOperationPanel2dot0
 * @createdDate 2022-11-04 18:50
 * @lastModifiedDate 2022-11-04 18:50
 * @author yjn
 * @since 1.7
 *
 */
public class LeftDataOperationPanel2dot0 extends LeftDataOperationPanel implements Runnable {

	private static final long serialVersionUID = 1L;

	/**
	 * 当前控制面板所对应的 进化树面板
	 */
	PhylogeneticTreePanel2dot0 currentPhylogeneticTreePanel;
	FilterCountryPanel2dot0 filterCountryPanel;
	Map<Integer, Country> countryCode2CountryMap;

	static DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd");
	static final String LINE_FEED_STRING = "\n";

	Font titleFont = SarsCov2ViewerController.getTitleFont();
	Font defaultFont = SarsCov2ViewerController.getGlobalFont();

	JButton btnAgeClear;
	JButton minusAgeButton;
	JButton addAgeButton;

	JTextField textFieldSearchNodes;
	JTextArea currentSearchCriteriaTextArea;
	JTextArea mouseSelectionTextArea;
	JTextArea collapsedNodesTextArea;
	JRadioButton rdbtnDivergence;
	JRadioButton rdbtnMutationCount;
	JRadioButton rdbtnTime;
	private final int preferedTextAreaColumns = 10;

	LeftDataOperationAction leftDataOperationAction = new LeftDataOperationAction(this);

	/**
	 * 
	 * 重写了整个面板的绘制，整个面板的绘制和CGB1.0发生了较大的改动
	 * 
	 * @title LeftDataOperationPanel2dot0
	 * @createdDate 2022-11-09 10:16
	 * @lastModifiedDate 2022-11-09 10:16
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param controller
	 */
	public LeftDataOperationPanel2dot0(SarsCov2ViewerController controller) {
		this.controller = controller;
		controller.getLeftControlPanelContainner().setLeftDataOperationPanel(this);

		this.currentPhylogeneticTreePanel = (PhylogeneticTreePanel2dot0) controller.getGlobalPhylogeneticTreePanel();

		setBorder(null);

		JPanel buttonPanel = new JPanel();
		buttonPanel.setBorder(null);

		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 0 };
		gridBagLayout.rowHeights = new int[] { 0 };
		gridBagLayout.columnWeights = new double[] { Double.MIN_VALUE };
		gridBagLayout.rowWeights = new double[] { 0.0 };
		buttonPanel.setLayout(gridBagLayout);

		JButton btnShowAllSamples = new JButton("Restore all parameters");
		btnShowAllSamples.setFocusable(false);
		btnShowAllSamples.setIcon(SarsCov2Icons.get("show_all.png"));
		btnShowAllSamples.setFont(defaultFont);

		GridBagConstraints gbc_showAllSampleButton = new GridBagConstraints();
		gbc_showAllSampleButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_showAllSampleButton.insets = new Insets(0, 0, 5, 0);
		gbc_showAllSampleButton.gridx = 0;
		gbc_showAllSampleButton.gridy = 0;
		buttonPanel.add(btnShowAllSamples, gbc_showAllSampleButton);

		JButton setParameterButton = new JButton("Set all parameters by text");
		setParameterButton.setFocusable(false);
		setParameterButton.setIcon(SarsCov2Icons.get("show_all.png"));
		setParameterButton.setFont(defaultFont);

		GridBagConstraints gbc_setParametersButton = new GridBagConstraints();
		gbc_setParametersButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_setParametersButton.insets = new Insets(0, 0, 5, 0);
		gbc_setParametersButton.gridx = 0;
		gbc_setParametersButton.gridy = 1;
		buttonPanel.add(setParameterButton, gbc_setParametersButton);

		JXTaskPaneContainer taskPaneContainer = new JXTaskPaneContainer();
		taskPaneContainer.setBackground(null);
		taskPaneContainer.setBackgroundPainter(null);
		taskPaneContainer.setBorder(null);

		taskPaneContainer.add(getMarkAndFilterTaskPanel());
		taskPaneContainer.add(getSampleSelectionTaskPanel());
		taskPaneContainer.add(getBranchLengthTaskPanel());
		taskPaneContainer.add(getCurrentStateTaskPanel());

		GridBagConstraints gbc_buttonPanel = new GridBagConstraints();
		gbc_buttonPanel.fill = GridBagConstraints.BOTH;
		gbc_buttonPanel.gridx = 0;
		gbc_buttonPanel.gridy = 0;
		add(buttonPanel, gbc_buttonPanel);

		GridBagConstraints gbc_taskPane = new GridBagConstraints();
		gbc_taskPane.fill = GridBagConstraints.BOTH;
		gbc_taskPane.gridx = 0;
		gbc_taskPane.gridy = 1;
		add(taskPaneContainer, gbc_taskPane);

		btnShowAllSamples.addActionListener(e -> {
			// 运算过程中filter面板按钮禁用
			startTheIndicatingProcess();
			restoreAllParameters();

		});

		setParameterButton.addActionListener(e -> {
			DialogFrame dialogFrame = new DialogFrame(
					new UserOperatorSetPanel(controller, getParameterText(), getSampleParameters()));
			dialogFrame.setTitle("Set user operator");
			dialogFrame.setSize(600, 500);
			dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());
			dialogFrame.setVisible(true);
		});

	}

	private void restoreAllParameters() {
		SampleParameters sampleParameters = getSampleParameters();
		UserOperatorRecoder userOperatorRecoder = sampleParameters.getUserOperatorRecoder();

		/**
		 * 位点标记记录
		 */
		// 1.搜索和过滤相关参数设置
		userOperatorRecoder.getIsSearchCriteriaFiltered().clear();
		userOperatorRecoder.getSearchCriteria().clear();
		// 2.节点选择，包括本节点选择和子代节点选择
		String[] selfSelectedNodes = userOperatorRecoder.getSelfSelectedNodes();
		if (selfSelectedNodes != null) {
			userOperatorRecoder.setSelfSelectedNodes(null);
		}
		String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();
		if (descendantSelectedNodes != null) {
			userOperatorRecoder.setDescendantSelectedNodes(null);
		}
		// 3. 折叠节点的标记
		List<String> collapsedNodes = userOperatorRecoder.getCollapsedNodes();
		if (collapsedNodes != null && !collapsedNodes.isEmpty()) {
			collapsedNodes.clear();
		}
		// 勿忘PhylogeneticTreePanel的存储信息
		currentPhylogeneticTreePanel.getCollapseProperty().clear();

		// 国家过滤相关参数设置
		userOperatorRecoder.setHasDoneCountryfilter(false);
		userOperatorRecoder.getCountryCodeList().clear();

		// 性别过滤相关参数设置
		chckbxMale.setSelected(true);
		chckbxFemale.setSelected(true);
		chckbxUnknow.setSelected(true);
		userOperatorRecoder.setHadDoneSexfilter(false);
		userOperatorRecoder.setSexSelectlString("MFU");
		btnSexClear.setEnabled(false);

		// 年龄过滤相关参数设置
		userOperatorRecoder.setHasDoneAgefilter(false);
		ageSlider.setCurrentStartValue(getSampleResults().getAgeMin());
		ageSlider.setCurrentEndValue(getSampleResults().getAgeMax());
		userOperatorRecoder.setAgeStart(0);
		userOperatorRecoder.setAgeEnd(0);
		ageSlider.repaint();

		// 日期过滤相关参数设置
		userOperatorRecoder.setHasDoneDatefilter(false);
		dateSlider.setCurrentStartValue(0);
		int between = (int) DAYS.between(getSampleResults().getDateMin(), getSampleResults().getDateMax());
		dateSlider.setCurrentEndValue(between);
		userOperatorRecoder.setDateStart(null);
		userOperatorRecoder.setDateEnd(null);
		dateSlider.repaint();

		refreshAllPanels();
		updateTheTreeAccording2userOperations();
	}

	private JXTaskPane getMarkAndFilterTaskPanel() {
		JXTaskPane markAndFilterTaskPane = new JXTaskPane();
		markAndFilterTaskPane.setFont(defaultFont);
		markAndFilterTaskPane.setTitle("Select and filter");
		JPanel jPanel = getMarkAndFilterJPanel();
		jPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		markAndFilterTaskPane.add(new JScrollPane(jPanel));
		return markAndFilterTaskPane;
	}

	private JPanel getMarkAndFilterJPanel() {
		JPanel markAndFilterJPanel = new JPanel();
		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 0, 0, 0, 0 };
		gridBagLayout.rowHeights = new int[] { 0, 0, 0 };
		gridBagLayout.columnWeights = new double[] { 1.0, 1.0, 0.0, 0.0 };
		gridBagLayout.rowWeights = new double[] { 0.0, 0.0, 0.0 };
		markAndFilterJPanel.setLayout(gridBagLayout);

		JLabel lblSearchNodes = new JLabel("Search virus/mutation/node");
		lblSearchNodes.setFont(titleFont);
		GridBagConstraints gbc_lblSearchNodes = new GridBagConstraints();
		gbc_lblSearchNodes.fill = GridBagConstraints.HORIZONTAL;
		gbc_lblSearchNodes.gridwidth = 2;
		gbc_lblSearchNodes.insets = new Insets(0, 0, 5, 5);
		gbc_lblSearchNodes.gridx = 0;
		gbc_lblSearchNodes.gridy = 0;
		markAndFilterJPanel.add(lblSearchNodes, gbc_lblSearchNodes);

		textFieldSearchNodes = new JTextField();
		textFieldSearchNodes.setForeground(Color.lightGray);
		textFieldSearchNodes.setText(leftDataOperationAction.searchCriteriaExample);
		GridBagConstraints gbc_textFieldSearchNodes = new GridBagConstraints();
		gbc_textFieldSearchNodes.fill = GridBagConstraints.HORIZONTAL;
		gbc_textFieldSearchNodes.insets = new Insets(0, 0, 5, 5);
		gbc_textFieldSearchNodes.gridwidth = 2;
		gbc_textFieldSearchNodes.gridx = 0;
		gbc_textFieldSearchNodes.gridy = 1;
		markAndFilterJPanel.add(textFieldSearchNodes, gbc_textFieldSearchNodes);
		textFieldSearchNodes.setColumns(preferedTextAreaColumns);

		textFieldSearchNodes.addFocusListener(
				new MyFocusListener(leftDataOperationAction.searchCriteriaExample, textFieldSearchNodes));

		textFieldSearchNodes.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_ENTER) {
					String text = textFieldSearchNodes.getText().trim();
					leftDataOperationAction.doMarkSearchAction(text, getSampleParameters());
				}
			}
		});

		JButton btnSearch = new JButton("");
		btnSearch.setFocusable(false);

		btnSearch.setToolTipText("<html><body>" + "Search nodes by viral strain, accession number, mutation, CGB ID."
				+ " <br> " + "Use ';' to represent the relation of 'OR'. Use '+' to represent the relation of 'AND'."
				+ "<br>" + "Use \"\"  for exact search, no \"\" for fuzzy search. " + "<br>"
				+ "Use the prefix 'AccMut=' for a search of cumulative mutations." + "<br>"
				+ "Use the prefix 'Pango=' for a search of pango lineage." + "</body></html>");

		btnSearch.setFont(defaultFont);
		btnSearch.addActionListener(e -> {
			String text = textFieldSearchNodes.getText().trim();
			leftDataOperationAction.doMarkSearchAction(text, getSampleParameters());
		});

		JButton btnSearchClear = new JButton("Clear");
		btnSearchClear.setFocusable(false);
		btnSearchClear.setToolTipText(
				"<html><body>Remove all filters triggered by \"Search\" and \"Keep marked nodes\" actions <br>while collapsed nodes and strain specific filtering will not be affected, <br>such as countries/regions filtering.</body></html>");

		btnSearchClear.setFont(defaultFont);
		btnSearchClear.setIcon(SarsCov2Icons.get("clear.png"));
		GridBagConstraints gbc_btnSearchClear = new GridBagConstraints();
		gbc_btnSearchClear.insets = new Insets(0, 0, 5, 0);
		gbc_btnSearchClear.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnSearchClear.gridwidth = 2;
		gbc_btnSearchClear.gridx = 2;
		gbc_btnSearchClear.gridy = 0;

		markAndFilterJPanel.add(btnSearchClear, gbc_btnSearchClear);
		btnSearchClear.addActionListener(e -> {
			leftDataOperationAction.doClearSearchMarkerFilterAction(getSampleParameters(), getSampleResults());
		});

		GridBagConstraints gbc_btnSearch = new GridBagConstraints();
		gbc_btnSearch.gridwidth = 2;
		gbc_btnSearch.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnSearch.insets = new Insets(0, 0, 5, 0);
		gbc_btnSearch.gridx = 2;
		gbc_btnSearch.gridy = 1;
		markAndFilterJPanel.add(btnSearch, gbc_btnSearch);
		btnSearch.setIcon(SarsCov2Icons.get("search16x16.png"));

		JButton clearMarkerbtn = new JButton("Unselect");
		clearMarkerbtn.setFocusable(false);
		clearMarkerbtn.setToolTipText("<html><body>" + "Clear all highlighted markers on searched and user-selected"
				+ " <br> " + "nodes while collapsed nodes will not be affected."
				+ "</body></html>");
		clearMarkerbtn.setFont(defaultFont);
		clearMarkerbtn.addActionListener(e -> {
			leftDataOperationAction.doClearMarkersAction(getSampleParameters(), getSampleResults());
		});
		clearMarkerbtn.setIcon(SarsCov2Icons.get("no_select.png"));
		GridBagConstraints gbc_clearMarker = new GridBagConstraints();
		gbc_clearMarker.fill = GridBagConstraints.HORIZONTAL;
		gbc_clearMarker.insets = new Insets(0, 0, 0, 5);
		gbc_clearMarker.gridx = 0;
		gbc_clearMarker.gridy = 2;
		markAndFilterJPanel.add(clearMarkerbtn, gbc_clearMarker);

		JButton btnSearchFilterButton = new JButton("Keep marked nodes");
		btnSearchFilterButton.setFocusable(false);
		btnSearchFilterButton.setFont(defaultFont);

		btnSearchFilterButton.setIcon(SarsCov2Icons.get("filter.png"));
		btnSearchFilterButton.setToolTipText("<html><body>"
				+ "Search nodes according to the keyword in the search box above. Then filter the tree and" + " <br> "
				+ "only keep highlighted nodes (i.e., searched, selected, and collapsed nodes)." + "</body></html>");

		GridBagConstraints gbc_btnSearchFilterButton = new GridBagConstraints();
		gbc_btnSearchFilterButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnSearchFilterButton.gridwidth = 3;
		gbc_btnSearchFilterButton.gridx = 1;
		gbc_btnSearchFilterButton.gridy = 2;
		markAndFilterJPanel.add(btnSearchFilterButton, gbc_btnSearchFilterButton);
		btnSearchFilterButton.addActionListener(e -> {
			String text = textFieldSearchNodes.getText().trim();
			leftDataOperationAction.doMarkFilterAction(text, getSampleParameters());
		});

		return markAndFilterJPanel;
	}

	private JXTaskPane getSampleSelectionTaskPanel() {
		JXTaskPane sampleSelectionTaskPane = new JXTaskPane();
		sampleSelectionTaskPane.setFont(defaultFont);
		sampleSelectionTaskPane.setTitle("Sample selection");
		JPanel jPanel = getSampleSelectionJPanel();
		jPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		sampleSelectionTaskPane.add(new JScrollPane(jPanel));

		// yudalang: 这样默认还是关闭吧
		sampleSelectionTaskPane.setCollapsed(false);
		return sampleSelectionTaskPane;
	}

	private JPanel getSampleSelectionJPanel() {
		JPanel sampleSelectionJPanel = new JPanel(new BorderLayout());
		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 0, 0, 0, 77, 57, 0 };
		gridBagLayout.rowHeights = new int[] { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 };
		gridBagLayout.columnWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0 };
		gridBagLayout.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0 };
		sampleSelectionJPanel.setLayout(gridBagLayout);

		JLabel lblCountriesRegions = new JLabel("Countries & regions filter");
		lblCountriesRegions.setFont(titleFont);
		GridBagConstraints gbc_lblCountriesRegions = new GridBagConstraints();
		gbc_lblCountriesRegions.anchor = GridBagConstraints.WEST;
		gbc_lblCountriesRegions.gridwidth = 5;
		gbc_lblCountriesRegions.insets = new Insets(0, 0, 5, 5);
		gbc_lblCountriesRegions.gridx = 0;
		gbc_lblCountriesRegions.gridy = 0;
		sampleSelectionJPanel.add(lblCountriesRegions, gbc_lblCountriesRegions);

		JButton btnChooseRegion = new JButton("Choose");
		btnChooseRegion.setFocusable(false);
		btnChooseRegion.setIcon(SarsCov2Icons.get("region.png"));
		btnChooseRegion.setToolTipText("Choose countries/regions to be inculuded in your analysis.");
		btnChooseRegion.setFont(defaultFont);

		btnChooseRegion.addActionListener(e -> {
			if (!getSampleParameters().getUserOperatorRecoder().hasDoneCountryfilter()) {
				filterCountryPanel = new FilterCountryPanel2dot0(controller.getGloablCountry2numberMap(), controller,
						getSampleParameters().getUserOperatorRecoder());
			}

			countryDialog = new DialogFrame(filterCountryPanel);
			countryDialog.setTitle("Countries/regions* (Regions marked with an asterisk)");
			countryDialog.setSize(1500, 800);
			countryDialog.setLocationRelativeTo(SarsCov2MainFrame.getInstance());
			countryDialog.setVisible(true);

		});

		GridBagConstraints gbc_btnChooseRegion = new GridBagConstraints();
		gbc_btnChooseRegion.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnChooseRegion.gridwidth = 2;
		gbc_btnChooseRegion.insets = new Insets(0, 0, 5, 5);
		gbc_btnChooseRegion.gridx = 0;
		gbc_btnChooseRegion.gridy = 1;
		sampleSelectionJPanel.add(btnChooseRegion, gbc_btnChooseRegion);

		JButton btnCountryClear = new JButton("Clear");
		btnCountryClear.setFocusable(false);
		btnCountryClear.setIcon(SarsCov2Icons.get("clear.png"));
		btnCountryClear.setToolTipText("Undo the application of countries/regions filtering.");
		btnCountryClear.setFont(defaultFont);
		GridBagConstraints gbc_btnCountryClear = new GridBagConstraints();
		gbc_btnCountryClear.gridwidth = 2;
		gbc_btnCountryClear.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnCountryClear.insets = new Insets(0, 0, 5, 0);
		gbc_btnCountryClear.gridx = 4;
		gbc_btnCountryClear.gridy = 1;
		sampleSelectionJPanel.add(btnCountryClear, gbc_btnCountryClear);
		btnCountryClear.addActionListener(e -> {
			startTheIndicatingProcess();

			UserOperatorRecoder userOperatorRecoder = getSampleParameters().getUserOperatorRecoder();
			userOperatorRecoder.setHasDoneCountryfilter(false);
			userOperatorRecoder.getCountryCodeList().clear();
			updateTheTreeAccording2userOperations();
		});

		JLabel lblGender = new JLabel("Sex filter");
		lblGender.setFont(titleFont);
		GridBagConstraints gbc_lblGender = new GridBagConstraints();
		gbc_lblGender.anchor = GridBagConstraints.WEST;
		gbc_lblGender.gridwidth = 3;
		gbc_lblGender.insets = new Insets(0, 0, 5, 5);
		gbc_lblGender.gridx = 0;
		gbc_lblGender.gridy = 3;
		sampleSelectionJPanel.add(lblGender, gbc_lblGender);

		btnSexClear = new JButton("Clear");
		btnSexClear.setFocusable(false);
		btnSexClear.setIcon(SarsCov2Icons.get("clear.png"));
		btnSexClear.setToolTipText("Undo the application of patient sex filtering.");
		btnSexClear.setEnabled(false);
		btnSexClear.setFont(defaultFont);
		GridBagConstraints gbc_btnClear = new GridBagConstraints();
		gbc_btnClear.gridwidth = 2;
		gbc_btnClear.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnClear.insets = new Insets(0, 0, 5, 0);
		gbc_btnClear.gridx = 4;
		gbc_btnClear.gridy = 3;
		sampleSelectionJPanel.add(btnSexClear, gbc_btnClear);
		btnSexClear.addActionListener(e -> {
			startTheIndicatingProcess();

			chckbxMale.setSelected(true);
			chckbxFemale.setSelected(true);
			chckbxUnknow.setSelected(true);
			UserOperatorRecoder userOperatorRecoder = getSampleParameters().getUserOperatorRecoder();
			userOperatorRecoder.setHadDoneSexfilter(false);
			userOperatorRecoder.setSexSelectlString("MFU");
			updateTheTreeAccording2userOperations();
		});

		chckbxMale = new JCheckBox(" Male ");
		chckbxMale.setFocusable(false);
		chckbxMale.setSelected(true);
		chckbxMale.setFont(defaultFont);
		GridBagConstraints gbc_chckbxMale = new GridBagConstraints();
		gbc_chckbxMale.gridwidth = 2;
		gbc_chckbxMale.anchor = GridBagConstraints.WEST;
		gbc_chckbxMale.insets = new Insets(0, 0, 5, 5);
		gbc_chckbxMale.gridx = 0;
		gbc_chckbxMale.gridy = 4;
		sampleSelectionJPanel.add(chckbxMale, gbc_chckbxMale);

		chckbxMale.addActionListener(e -> {
			leftDataOperationAction.doGenderRelatedSequenceSelection(judgeSex(), btnSexClear);
		});

		chckbxFemale = new JCheckBox("Female");
		chckbxFemale.setFocusable(false);
		chckbxFemale.setSelected(true);
		chckbxFemale.setFont(defaultFont);
		GridBagConstraints gbc_chckbxFemale = new GridBagConstraints();
		gbc_chckbxFemale.gridwidth = 2;
		gbc_chckbxFemale.anchor = GridBagConstraints.WEST;
		gbc_chckbxFemale.insets = new Insets(0, 0, 5, 5);
		gbc_chckbxFemale.gridx = 2;
		gbc_chckbxFemale.gridy = 4;
		sampleSelectionJPanel.add(chckbxFemale, gbc_chckbxFemale);
		chckbxFemale.addActionListener(e -> {
			leftDataOperationAction.doGenderRelatedSequenceSelection(judgeSex(), btnSexClear);
		});

		chckbxUnknow = new JCheckBox("Unknown");
		chckbxUnknow.setFocusable(false);
		chckbxUnknow.setSelected(true);
		chckbxUnknow.setFont(defaultFont);
		GridBagConstraints gbc_chckbxUnknow = new GridBagConstraints();
		gbc_chckbxUnknow.anchor = GridBagConstraints.EAST;
		gbc_chckbxUnknow.gridwidth = 2;
		gbc_chckbxUnknow.insets = new Insets(0, 0, 5, 0);
		gbc_chckbxUnknow.gridx = 4;
		gbc_chckbxUnknow.gridy = 4;
		sampleSelectionJPanel.add(chckbxUnknow, gbc_chckbxUnknow);
		chckbxUnknow.addActionListener(e -> {
			leftDataOperationAction.doGenderRelatedSequenceSelection(judgeSex(), btnSexClear);
		});

		JLabel lblAge = new JLabel("Age filter");
		lblAge.setToolTipText("If the age value is -1, it indicates that the information of patient age is missing.");
		lblAge.setFont(titleFont);
		GridBagConstraints gbc_lblAge = new GridBagConstraints();
		gbc_lblAge.anchor = GridBagConstraints.WEST;
		gbc_lblAge.gridwidth = 3;
		gbc_lblAge.insets = new Insets(0, 0, 5, 5);
		gbc_lblAge.gridx = 0;
		gbc_lblAge.gridy = 6;
		sampleSelectionJPanel.add(lblAge, gbc_lblAge);

		GridBagConstraints gbc_btnAgePanel = new GridBagConstraints();
		gbc_btnAgePanel.gridwidth = 4;
		gbc_btnAgePanel.gridheight = 2;
		gbc_btnAgePanel.insets = new Insets(0, 0, 5, 0);
		gbc_btnAgePanel.gridx = 1;
		gbc_btnAgePanel.gridy = 7;

		ageSlider = setAgeSliderPanel();
		sampleSelectionJPanel.add(ageSlider, gbc_btnAgePanel);

		btnAgeClear = new JButton("Clear");
		btnAgeClear.setFocusable(false);
		btnAgeClear.setIcon(SarsCov2Icons.get("clear.png"));
		btnAgeClear.setToolTipText("Undo the application of patient age filtering.");
		btnAgeClear.setEnabled(true);
		btnAgeClear.setFont(defaultFont);
		GridBagConstraints gbc_btnNewButton_2_1_1 = new GridBagConstraints();
		gbc_btnNewButton_2_1_1.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnNewButton_2_1_1.gridwidth = 2;
		gbc_btnNewButton_2_1_1.insets = new Insets(0, 0, 5, 0);
		gbc_btnNewButton_2_1_1.gridx = 4;
		gbc_btnNewButton_2_1_1.gridy = 6;
		sampleSelectionJPanel.add(btnAgeClear, gbc_btnNewButton_2_1_1);

		btnAgeClear.addActionListener(e -> {
			SampleParameters sampleParameters = getSampleParameters();
			sampleParameters.getUserOperatorRecoder().setHasDoneAgefilter(false);
			sampleParameters.getUserOperatorRecoder().setAgeStart(ageSlider.getBoundRangeModel().getStartValue());
			sampleParameters.getUserOperatorRecoder().setAgeEnd(ageSlider.getBoundRangeModel().getEndValue());

			ageSlider.setCurrentStartValue(ageSlider.getBoundRangeModel().getMinimum());
			ageSlider.setCurrentEndValue(ageSlider.getBoundRangeModel().getMaximum());
			ageSlider.repaint();

			updateTheTreeAccording2userOperations();
		});

		minusAgeButton = new JButton("");
		minusAgeButton.setIcon(SarsCov2Icons.get("minus.png"));
		minusAgeButton.setToolTipText("Reduce the lower bound of age range by 1.");
		GridBagConstraints gbc_minusAgeButton = new GridBagConstraints();
		gbc_minusAgeButton.gridheight = 1;
		gbc_minusAgeButton.anchor = GridBagConstraints.NORTHWEST;
		gbc_minusAgeButton.insets = new Insets(0, 0, 5, 5);
		gbc_minusAgeButton.gridx = 0;
		gbc_minusAgeButton.gridy = 7;
		sampleSelectionJPanel.add(minusAgeButton, gbc_minusAgeButton);
		minusAgeButton.addActionListener(e -> {
			if (ageSlider.getBoundRangeModel().getStartValue() > ageSlider.getBoundRangeModel().getMinimum()) {

				ageSlider.getBoundRangeModel().setStartValue(ageSlider.getBoundRangeModel().getStartValue() - 1);

				SampleParameters sampleParameters = getSampleParameters();
				sampleParameters.getUserOperatorRecoder().setAgeStart(ageSlider.getBoundRangeModel().getStartValue());
				sampleParameters.getUserOperatorRecoder().setAgeEnd(ageSlider.getBoundRangeModel().getEndValue());
				sampleParameters.getUserOperatorRecoder().setHasDoneAgefilter(true);
				updateTheTreeAccording2userOperations();

				ageSlider.repaint();
			}
		});

		addAgeButton = new JButton("");
		addAgeButton.setIcon(SarsCov2Icons.get("add.png"));
		addAgeButton.setToolTipText("Increase the upper bound of age range by 1.");
		GridBagConstraints gbc_addAgeButton = new GridBagConstraints();
		gbc_addAgeButton.gridheight = 1;
		gbc_addAgeButton.anchor = GridBagConstraints.NORTHEAST;
		gbc_addAgeButton.insets = new Insets(0, 0, 5, 0);
		gbc_addAgeButton.gridx = 5;
		gbc_addAgeButton.gridy = 7;
		sampleSelectionJPanel.add(addAgeButton, gbc_addAgeButton);
		addAgeButton.addActionListener(e -> {
			if (ageSlider.getBoundRangeModel().getEndValue() < ageSlider.getBoundRangeModel().getMaximum()) {
				ageSlider.getBoundRangeModel().setEndValue(ageSlider.getBoundRangeModel().getEndValue() + 1);
				SampleParameters sampleParameters = getSampleParameters();
				sampleParameters.getUserOperatorRecoder().setAgeStart(ageSlider.getBoundRangeModel().getStartValue());
				sampleParameters.getUserOperatorRecoder().setAgeEnd(ageSlider.getBoundRangeModel().getEndValue());
				sampleParameters.getUserOperatorRecoder().setHasDoneAgefilter(true);
				ageSlider.repaint();
				updateTheTreeAccording2userOperations();
			}
		});

		JLabel lblCollectionDate = new JLabel("Date filter");
		lblCollectionDate.setFont(titleFont);
		GridBagConstraints gbc_lblCollectionDate = new GridBagConstraints();
		gbc_lblCollectionDate.anchor = GridBagConstraints.WEST;
		gbc_lblCollectionDate.gridwidth = 3;
		gbc_lblCollectionDate.insets = new Insets(0, 0, 5, 5);
		gbc_lblCollectionDate.gridx = 0;
		gbc_lblCollectionDate.gridy = 9;
		sampleSelectionJPanel.add(lblCollectionDate, gbc_lblCollectionDate);

		GridBagConstraints gbc_btnDatePanel = new GridBagConstraints();
		gbc_btnDatePanel.gridwidth = 4;
		gbc_btnDatePanel.gridheight = 2;
		gbc_btnDatePanel.insets = new Insets(0, 0, 5, 5);
		gbc_btnDatePanel.gridx = 1;
		gbc_btnDatePanel.gridy = 10;
		dateSlider = setDataSliderPanel();
		sampleSelectionJPanel.add(dateSlider, gbc_btnDatePanel);

		JButton btnDateClear = new JButton("Clear");
		btnDateClear.setFocusable(false);
		btnDateClear.setIcon(SarsCov2Icons.get("clear.png"));
		btnDateClear.setToolTipText("Undo the application of collection date filtering.");
		btnDateClear.setEnabled(true);
		btnDateClear.setFont(defaultFont);
		GridBagConstraints gbc_button_1 = new GridBagConstraints();
		gbc_button_1.gridwidth = 2;
		gbc_button_1.fill = GridBagConstraints.HORIZONTAL;
		gbc_button_1.insets = new Insets(0, 0, 5, 0);
		gbc_button_1.gridx = 4;
		gbc_button_1.gridy = 9;
		sampleSelectionJPanel.add(btnDateClear, gbc_button_1);

		btnDateClear.addActionListener(e -> {
			SampleParameters sampleParameters = getSampleParameters();
			sampleParameters.getUserOperatorRecoder().setHasDoneDatefilter(false);
			sampleParameters.getUserOperatorRecoder().setDateStart(dateSlider.getCurrentStartValueInString());
			sampleParameters.getUserOperatorRecoder().setDateEnd(dateSlider.getCurrentEndValueInString());

			dateSlider.setCurrentStartValue(dateSlider.getBoundRangeModel().getMinimum());
			dateSlider.setCurrentEndValue(dateSlider.getBoundRangeModel().getMaximum());
			dateSlider.repaint();

			updateTheTreeAccording2userOperations();
		});

		JButton addDateButton = new JButton("");
		addDateButton.setIcon(SarsCov2Icons.get("add.png"));
		addDateButton.setToolTipText("Increase the upper bound of date range by 1.");
		GridBagConstraints gbc_addDateButton = new GridBagConstraints();
		gbc_addDateButton.anchor = GridBagConstraints.NORTHEAST;
		gbc_addDateButton.gridheight = 1;
		gbc_addDateButton.insets = new Insets(0, 0, 5, 0);
		gbc_addDateButton.gridx = 5;
		gbc_addDateButton.gridy = 10;

		sampleSelectionJPanel.add(addDateButton, gbc_addDateButton);

		JButton minusDateButton = new JButton("");
		minusDateButton.setIcon(SarsCov2Icons.get("minus.png"));
		minusDateButton.setToolTipText("Reduce the lower bound of date range by 1.");
		GridBagConstraints gbc_minusDateButton = new GridBagConstraints();
		gbc_minusDateButton.gridheight = 1;
		gbc_minusDateButton.anchor = GridBagConstraints.NORTHWEST;
		gbc_minusDateButton.insets = new Insets(0, 0, 0, 5);
		gbc_minusDateButton.gridx = 0;
		gbc_minusDateButton.gridy = 10;
		sampleSelectionJPanel.add(minusDateButton, gbc_minusDateButton);
		minusDateButton.addActionListener(e -> {
			if (dateSlider.getBoundRangeModel().getStartValue() > dateSlider.getBoundRangeModel().getMinimum()) {
				dateSlider.getBoundRangeModel().setStartValue(dateSlider.getBoundRangeModel().getStartValue() - 1);

				SampleParameters sampleParameters = getSampleParameters();
				sampleParameters.getUserOperatorRecoder().setHasDoneDatefilter(true);
				sampleParameters.getUserOperatorRecoder().setDateStart(dateSlider.getCurrentStartValueInString());
				sampleParameters.getUserOperatorRecoder().setDateEnd(dateSlider.getCurrentEndValueInString());
				dateSlider.repaint();

				updateTheTreeAccording2userOperations();
			}

		});

		addDateButton.addActionListener(e -> {
			if (dateSlider.getBoundRangeModel().getEndValue() < dateSlider.getBoundRangeModel().getMaximum()) {
				dateSlider.getBoundRangeModel().setEndValue(dateSlider.getBoundRangeModel().getEndValue() + 1);

				SampleParameters sampleParameters = getSampleParameters();
				sampleParameters.getUserOperatorRecoder().setHasDoneDatefilter(true);
				sampleParameters.getUserOperatorRecoder().setDateStart(dateSlider.getCurrentStartValueInString());
				sampleParameters.getUserOperatorRecoder().setDateEnd(dateSlider.getCurrentEndValueInString());
				dateSlider.repaint();

				updateTheTreeAccording2userOperations();

			}
		});

		return sampleSelectionJPanel;
	}

	private JXTaskPane getBranchLengthTaskPanel() {
		JXTaskPane branchLengthTaskPane = new JXTaskPane();
		branchLengthTaskPane.setFont(defaultFont);
		branchLengthTaskPane.setTitle("Branch length");
		JPanel jPanel = getBranchLengthJPanel();
		jPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		branchLengthTaskPane.add(new JScrollPane(jPanel));

		branchLengthTaskPane.setCollapsed(true);
		return branchLengthTaskPane;
	}

	private JPanel getBranchLengthJPanel() {
		JPanel branchLengthJPanel = new JPanel();
		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 0 };
		gridBagLayout.rowHeights = new int[] { 0 };
		gridBagLayout.columnWeights = new double[] { Double.MIN_VALUE };
		gridBagLayout.rowWeights = new double[] { 0.0 };
		setLayout(gridBagLayout);
		ButtonGroup buttonGroup = new ButtonGroup();
		rdbtnDivergence = new JRadioButton("Divergence");
		rdbtnDivergence.setFont(defaultFont);
		rdbtnDivergence.setFocusable(false);
		GridBagConstraints gbc_rdbtnDivergence = new GridBagConstraints();
		gbc_rdbtnDivergence.fill = GridBagConstraints.HORIZONTAL;
		gbc_rdbtnDivergence.insets = new Insets(0, 0, 5, 5);
		gbc_rdbtnDivergence.gridx = 0;
		gbc_rdbtnDivergence.gridy = 0;
		branchLengthJPanel.add(rdbtnDivergence, gbc_rdbtnDivergence);
		buttonGroup.add(rdbtnDivergence);
		rdbtnDivergence.addActionListener(e -> {
			if (rdbtnDivergence.isSelected()) {
				leftDataOperationAction.doBranchLengthChangeAction(BranchLengthType.DIVERGENCE);
			}
		});

		rdbtnMutationCount = new JRadioButton("Mutation");
		rdbtnMutationCount.setFocusable(false);
		rdbtnMutationCount.setFont(defaultFont);
		GridBagConstraints gbc_rdbtnMutationCount = new GridBagConstraints();
		gbc_rdbtnMutationCount.fill = GridBagConstraints.HORIZONTAL;
		gbc_rdbtnMutationCount.insets = new Insets(0, 0, 5, 5);
		gbc_rdbtnMutationCount.gridx = 0;
		gbc_rdbtnMutationCount.gridy = 1;
		branchLengthJPanel.add(rdbtnMutationCount, gbc_rdbtnMutationCount);
		buttonGroup.add(rdbtnMutationCount);
		rdbtnMutationCount.addActionListener(e -> {

			if (rdbtnMutationCount.isSelected()) {
				leftDataOperationAction.doBranchLengthChangeAction(BranchLengthType.MUTATION_COUNT);
			}
		});

		rdbtnTime = new JRadioButton("Time");
		rdbtnTime.setFocusable(false);
		rdbtnTime.setFont(defaultFont);
		GridBagConstraints gbc_rdbtnTime = new GridBagConstraints();
		gbc_rdbtnTime.fill = GridBagConstraints.HORIZONTAL;
		gbc_rdbtnTime.insets = new Insets(0, 0, 0, 5);
		gbc_rdbtnTime.gridx = 0;
		gbc_rdbtnTime.gridy = 2;
		branchLengthJPanel.add(rdbtnTime, gbc_rdbtnTime);
		rdbtnTime.setSelected(true);
		buttonGroup.add(rdbtnTime);
		rdbtnTime.addActionListener(e -> {
			if (rdbtnTime.isSelected()) {
				leftDataOperationAction.doBranchLengthChangeAction(BranchLengthType.REAL_TIME);
			}
		});
		return branchLengthJPanel;
	}

	private JXTaskPane getCurrentStateTaskPanel() {
		JXTaskPane currentStateTaskPane = new JXTaskPane();
		currentStateTaskPane.setFont(defaultFont);
		currentStateTaskPane.setTitle("Current state");
		JPanel jPanel = getCurrentStateJPanel();
		jPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		currentStateTaskPane.add(new JScrollPane(jPanel));

		currentStateTaskPane.setCollapsed(true);
		return currentStateTaskPane;
	}

	private JPanel getCurrentStateJPanel() {

		JPanel currentStateJPanel = new JPanel();
		currentStateJPanel.setLayout(new BoxLayout(currentStateJPanel, BoxLayout.Y_AXIS));

		JLabel mouseSelectionLabel = new JLabel("Nodes selected by mouse click");
		mouseSelectionLabel.setHorizontalAlignment(SwingConstants.LEFT);
		mouseSelectionLabel.setFont(titleFont);
		currentStateJPanel.add(mouseSelectionLabel);

		mouseSelectionTextArea = new JTextArea();
		mouseSelectionTextArea.setAlignmentX(Component.LEFT_ALIGNMENT);
		mouseSelectionTextArea.setBorder(BorderFactory.createLineBorder(Color.gray, 1));
		currentStateJPanel.add(mouseSelectionTextArea);
		mouseSelectionTextArea.setEnabled(false);
		mouseSelectionTextArea.setSize(preferedTextAreaColumns, preferedTextAreaColumns);
		mouseSelectionTextArea.setLineWrap(true);

		JLabel currentSearchCriteriaLabel = new JLabel("Search criteria for current tree");
		currentSearchCriteriaLabel.setHorizontalAlignment(SwingConstants.LEFT);
		currentSearchCriteriaLabel.setFont(titleFont);
		currentStateJPanel.add(currentSearchCriteriaLabel);

		currentSearchCriteriaTextArea = new JTextArea();
		currentSearchCriteriaTextArea.setAlignmentX(Component.LEFT_ALIGNMENT);
		currentSearchCriteriaTextArea.setBorder(BorderFactory.createLineBorder(Color.gray, 1));
		currentStateJPanel.add(currentSearchCriteriaTextArea);
		currentSearchCriteriaTextArea.setEnabled(false);
		currentSearchCriteriaTextArea.setSize(preferedTextAreaColumns, preferedTextAreaColumns);
		currentSearchCriteriaTextArea.setLineWrap(true);

		JLabel collapsedNodesLabel = new JLabel("Collapsed nodes");
		collapsedNodesLabel.setHorizontalAlignment(SwingConstants.LEFT);

		collapsedNodesLabel.setFont(titleFont);
		currentStateJPanel.add(collapsedNodesLabel);

		collapsedNodesTextArea = new JTextArea();
		collapsedNodesTextArea.setAlignmentX(Component.LEFT_ALIGNMENT);
		collapsedNodesTextArea.setBorder(BorderFactory.createLineBorder(Color.gray, 1));
		currentStateJPanel.add(collapsedNodesTextArea);
		collapsedNodesTextArea.setEnabled(false);
		collapsedNodesTextArea.setSize(preferedTextAreaColumns, preferedTextAreaColumns);
		collapsedNodesTextArea.setLineWrap(true);

		return currentStateJPanel;
	}

	protected void startTheIndicatingProcess() {
		SarsCov2MainFrame.getInstance().glassPaneStart();
		for (java.awt.Component c : getComponents()) {
			c.setEnabled(false);
		}
	}

	public void setCurrentPhylogeneticTreePanel(PhylogeneticTreePanel2dot0 currentPhylogeneticTreePanel) {
		this.currentPhylogeneticTreePanel = currentPhylogeneticTreePanel;
	}

	public PhylogeneticTreePanel2dot0 getCurrentPhylogeneticTreePanel() {
		return currentPhylogeneticTreePanel;
	}

	/**
	 * Invoke the thread pool to execute the action of sending user records to
	 * server and than update the tree.
	 */
	public void updateTheTreeAccording2userOperations() {
		NeededResource4CGB2dot0.executeTheAction(this);
	}

	@Override
	public void run() {

		startTheIndicatingProcess();

		Logger global = Logger.getGlobal();

		try {
			global.fine("Before filter");
			currentPhylogeneticTreePanel.setPaintingAvailableIndicator(false);
			// 获取抽样请求参数
			SampleParameters sampleParameters = getSampleParameters();

			Dimension size = currentPhylogeneticTreePanel.getSize();

			// 防止面板收起来产生非正值。比如树面板完全收起来时高度是-45。
			if (size.width <= currentPhylogeneticTreePanel.getCurrLayout().getHorizontalBlank()) {
				// 因为程序默认的画树的左右留的空白边距和是160，如果小于的话减去之后会变成负值。见BaseLayout里的参数。
				size.width = currentPhylogeneticTreePanel.getCurrLayout().getHorizontalBlank();
			}
			if (size.height <= currentPhylogeneticTreePanel.getCurrLayout().getVerticalBlank()) {
				// 因为程序默认的画树的上下留的空白边距和是150，如果小于的话减去之后会变成负值
				size.height = currentPhylogeneticTreePanel.getCurrLayout().getVerticalBlank();
			}

			// yjn:绘数面板的长宽要记得重新赋值，否则没法fitFrame
			currentPhylogeneticTreePanel.setWidthAndHeight(size.width, size.height);
			sampleParameters.width = size.width;
			sampleParameters.height = size.height;

			global.log(Level.INFO, "width is {0} and {1}",
					new Object[] { sampleParameters.width, sampleParameters.height });
			// 获取抽样树
			SampleResults sample = NeededResource4CGB2dot0.sample(sampleParameters);

			/**
			 * 注意：这里有获取节点之后的初始化过程，改了这个方法，不要忘记改 GenBrowser2ContentPanel
			 * 这个类的addPhylogeneticTreeTab()方法
			 */
			GenBrowser2ContentPanel main = (GenBrowser2ContentPanel) controller.getMain();
			main.initializeSampleResultProperties(sample, sampleParameters);

			currentPhylogeneticTreePanel.resetNewRoot(sample.getRootNode());
			RectPhyloLayout4CGB2dot0 currLayout = (RectPhyloLayout4CGB2dot0) currentPhylogeneticTreePanel
					.getCurrLayout();
			currLayout.setDateInterval(sample.getDateMin(), sample.getDateMax());
			// yudalang: 这个属性需要及时地输入进去。
			currLayout.setBranchLengthType(sampleParameters.getBranchLengthType());
			currentPhylogeneticTreePanel.updatePhylogeneticTreePanel();
			currentPhylogeneticTreePanel.setSampleResults(sample);

			global.fine("Enable GUIs");

			if (true) {
				GraphicsNode rootNode = sample.getRootNode();
				List<GraphicsNode> leaves = EvolNodeUtil.getLeaves(rootNode);
				global.log(Level.INFO, "Total sampled number of leaves are {0} .", leaves.size());
			}

		} catch (Exception e) {
			e.printStackTrace();
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Sample Error", e.getMessage());
			global.log(Level.SEVERE, "Loading new tree error.", e);
			restoreAllParameters();
		} finally {
			for (java.awt.Component c : getComponents()) {
				c.setEnabled(true);
			}

			SarsCov2MainFrame.getInstance().glassPaneStop();
			currentPhylogeneticTreePanel.setPaintingAvailableIndicator(true);
		}
	}

	private String getParameterText() {
		StringBuilder stringBuilder = new StringBuilder();
		stringBuilder.append("#This is the parameter setting panel.").append(LINE_FEED_STRING);
		stringBuilder.append("#Lines start with '#' is annotation, start with '$' is parameter.")
				.append(LINE_FEED_STRING);
		stringBuilder.append("#The filter parameters only work when the \"hasDone\" parameter is \"true\".")
				.append(LINE_FEED_STRING);
		stringBuilder.append("#For table-like data, each column is separated with tab key.").append(LINE_FEED_STRING);
		stringBuilder.append(LINE_FEED_STRING);
		stringBuilder
				.append("#Search nodes by viral strain, accession number, mutation, CGB ID." + " <br> "
						+ "Use ';' to represent the relation of 'OR'. Use '+' to represent the relation of 'AND'."
						+ "<br>" + "Use \"\"  for exact search, no \"\" for fuzzy search. " + "<br>"
						+ "Use the prefix 'AccMut=' for a search of cumulative mutations." + "</body></html>")
				.append(LINE_FEED_STRING);

		SampleParameters sampleParameters = getSampleParameters();

		stringBuilder.append("#CGBID").append(LINE_FEED_STRING);
		stringBuilder.append("$CGBID=").append(sampleParameters.CGBID).append(LINE_FEED_STRING);
		stringBuilder.append("#Following two parameters can not be adjusted, just for displaying")
				.append(LINE_FEED_STRING);
		stringBuilder.append("#height=").append(sampleParameters.height).append(LINE_FEED_STRING);
		stringBuilder.append("#width=").append(sampleParameters.width).append(LINE_FEED_STRING);

		stringBuilder.append("#Following two are advanced parameters").append(LINE_FEED_STRING);
		stringBuilder.append("$xDensity=").append(sampleParameters.x_axix_one_pix_per_node).append(LINE_FEED_STRING);
		stringBuilder.append("$yDensity=").append(sampleParameters.y_axix_one_pix_per_node).append(LINE_FEED_STRING);
		stringBuilder.append(LINE_FEED_STRING);

		UserOperatorRecoder userOperatorRecoder = sampleParameters.userOperatorRecoder;

		stringBuilder.append("#Important note: seperator should be tab key white spaces.").append(LINE_FEED_STRING);
		stringBuilder.append("#SearchTerms can be viral strain, accession number, mutation, CGB ID.")
				.append(LINE_FEED_STRING);
		stringBuilder.append("#Use ';' to represent the relation of 'OR'. Use '+' to represent the relation of 'AND'.")
				.append(LINE_FEED_STRING);
		stringBuilder.append("#Use \"\"  for exact search, no \"\" for fuzzy search. ").append(LINE_FEED_STRING);
		stringBuilder.append("#Use the prefix 'AccMut=' for a search of cumulative mutations.")
				.append(LINE_FEED_STRING);
		stringBuilder.append("$searchCriteria").append(LINE_FEED_STRING);
		stringBuilder.append("#searchTerms").append("\t").append("isFiltered").append(LINE_FEED_STRING);

		List<String> searchCriteriaList = userOperatorRecoder.getSearchCriteria();
		List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();
		for (int i = 0; i < searchCriteriaList.size(); i++) {
			stringBuilder.append(searchCriteriaList.get(i)).append("\t").append(isSearchCriteriaFiltered.get(i))
					.append(LINE_FEED_STRING);
		}
		stringBuilder.append(LINE_FEED_STRING);

		stringBuilder.append("$hasDoneSexFilter=").append(userOperatorRecoder.hasDoneSexFilter())
				.append(LINE_FEED_STRING);
		stringBuilder.append("#The sexSelectString can be (M,F,U,MF,MU,FU,MFU).").append(LINE_FEED_STRING);
		stringBuilder.append("$sexSelectString=").append(userOperatorRecoder.getSexSelectlString())
				.append(LINE_FEED_STRING);
		stringBuilder.append(LINE_FEED_STRING);

		stringBuilder.append("$hasDoneDateFilter=").append(userOperatorRecoder.hasDoneDatefilter())
				.append(LINE_FEED_STRING);
		stringBuilder.append("$dateStart=").append(userOperatorRecoder.getDateStart()).append(LINE_FEED_STRING);
		stringBuilder.append("$dateEnd=").append(userOperatorRecoder.getDateEnd()).append(LINE_FEED_STRING);
		stringBuilder.append(LINE_FEED_STRING);

		stringBuilder.append("$hasDondAgeFilter=").append(userOperatorRecoder.hasDoneAgefilter())
				.append(LINE_FEED_STRING);
		stringBuilder.append("$ageStart=").append(userOperatorRecoder.getAgeStart()).append(LINE_FEED_STRING);
		stringBuilder.append("$ageEnd=").append(userOperatorRecoder.getAgeEnd()).append(LINE_FEED_STRING);
		stringBuilder.append(LINE_FEED_STRING);

		stringBuilder.append("$hasDoneCountryFilter=").append(userOperatorRecoder.hasDoneCountryfilter())
				.append(LINE_FEED_STRING);
		stringBuilder.append("$continent").append(LINE_FEED_STRING);

		Map<String, JCheckBox> continent2SelectAllCheckBoxMap = filterCountryPanel.getContinentSelectAllCheckBox();
		Map<String, List<CountryElementForFilter>> continent2CountryElementsMap = filterCountryPanel
				.getContinent2CountryElementsMap();
		List<String> countryName = new ArrayList<String>();
		for (Map.Entry<String, JCheckBox> entry : continent2SelectAllCheckBoxMap.entrySet()) {
			if (entry.getValue().isSelected()) {
				stringBuilder.append(entry.getKey()).append(LINE_FEED_STRING);
			} else {
				for (CountryElementForFilter c : continent2CountryElementsMap.get(entry.getKey())) {
					if (c.getSelected()) {
						countryName.add(c.getCountry().getCountryName());
					}
				}
			}
		}

		stringBuilder.append("$country").append(LINE_FEED_STRING);

		for (String c : countryName) {
			stringBuilder.append(c).append(LINE_FEED_STRING);
		}
		stringBuilder.append(LINE_FEED_STRING);

		stringBuilder.append("$selfSelectedNodes").append(LINE_FEED_STRING);
		String[] selfSelectedNodes = sampleParameters.getUserOperatorRecoder().getSelfSelectedNodes();
		if (selfSelectedNodes != null) {
			for (int i = 0; i < selfSelectedNodes.length; i++) {
				stringBuilder.append("CGB").append(selfSelectedNodes[i]).append(LINE_FEED_STRING);
			}
		}

		stringBuilder.append("$descendantSelectedNodes").append(LINE_FEED_STRING);
		String[] descendantSelectedNodes = sampleParameters.getUserOperatorRecoder().getDescendantSelectedNodes();
		if (descendantSelectedNodes != null) {
			for (int i = 0; i < descendantSelectedNodes.length; i++) {
				stringBuilder.append("CGB").append(descendantSelectedNodes[i]).append(LINE_FEED_STRING);
			}
		}
		stringBuilder.append(LINE_FEED_STRING);

		stringBuilder.append("$collapsedNodes").append(LINE_FEED_STRING);
		List<String> collapsedNodes = sampleParameters.getUserOperatorRecoder().getCollapsedNodes();
		for (String s : collapsedNodes) {
			stringBuilder.append("CGB").append(s).append(LINE_FEED_STRING);
		}
		stringBuilder.append(LINE_FEED_STRING);

		stringBuilder.append("$branchLegthType=").append(userOperatorRecoder.getBranchLegthType())
				.append(LINE_FEED_STRING);

		return stringBuilder.toString();
	}

	/**
	 * 
	 * 设置和初始化年龄的slider
	 * 
	 * @title setAgeSliderPanel
	 * @createdDate
	 * @lastModifiedDate 2020-11-30 16:54
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return NcovLeftSlider
	 */
	private NcovLeftSlider setAgeSliderPanel() {

		SampleParameters sampleParameters = getSampleParameters();
		NcovLeftSlider2dot0 ageSlider = new NcovLeftSlider2dot0("", controller, "age",
				sampleParameters.getUserOperatorRecoder());

		SampleResults sampleResults = getSampleResults();
		// 设置slider的允许调整的最大最小值
		AgeRangeValueCalculator ageRangeValue = new AgeRangeValueCalculator();
		ageRangeValue.setMaxAge(sampleResults.getAgeMax());
		ageRangeValue.setMinAge(sampleResults.getAgeMin());

		// 根据样本年龄范围重新设置slider的NcovLeftBoundedRangeModel
		NcovLeftBoundedRangeModel ageBoundedRangeModel = new NcovLeftDataDefaultBoundedRangeModel(
				sampleResults.getAgeMin(), sampleResults.getAgeMax(), sampleResults.getAgeMin(),
				sampleResults.getAgeMax());
		ageSlider.setBoundRangeModel(ageBoundedRangeModel);
		ageSlider.setNcovLeftSliderCalculatorRangeValue(ageRangeValue);

		ageSlider.setPreferredSize(new Dimension(240, 40));
		ageSlider.setFont(defaultFont);

		return ageSlider;

	}

	/**
	 * 
	 * 设置和初始日期的slider
	 * 
	 * @title setDataSliderPanel
	 * @createdDate
	 * @lastModifiedDate 2020-11-30 16:55
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return NcovLeftSlider
	 */
	private NcovLeftSlider setDataSliderPanel() {

		SampleParameters sampleParameters = getSampleParameters();
		SampleResults sampleResults = getSampleResults();
		NcovLeftSlider2dot0 dateSlider = new NcovLeftSlider2dot0("", controller, "date",
				sampleParameters.getUserOperatorRecoder());
		// 设置slider的允许调整的最大最小值
		DateRangeValueCalculator dateRangeValue = new DateRangeValueCalculator();

		dateRangeValue.setMaxDate(sampleResults.getDateMax());
		dateRangeValue.setMinDate(sampleResults.getDateMin());
		// 根据样本时间范围重新设置slider的NcovLeftBoundedRangeModel
		int dateMax = (int) DAYS.between(sampleResults.getDateMin(), sampleResults.getDateMax());
		NcovLeftDataDefaultBoundedRangeModel dateBoundedRangeModel = new NcovLeftDataDefaultBoundedRangeModel(0,
				dateMax, 0, dateMax);
		dateSlider.setBoundRangeModel(dateBoundedRangeModel);
		dateSlider.setNcovLeftSliderCalculatorRangeValue(dateRangeValue);
		dateSlider.setPreferredSize(new Dimension(240, 40));
		dateSlider.setFont(defaultFont);
		return dateSlider;
	}

	private void refreshSexSet() {
		SampleParameters sampleParameters = getSampleParameters();
		switch (sampleParameters.getUserOperatorRecoder().getSexSelectlString()) {
		case "MF":
			chckbxMale.setSelected(true);
			chckbxFemale.setSelected(true);
			chckbxUnknow.setSelected(false);
			break;
		case "MU":
			chckbxMale.setSelected(true);
			chckbxFemale.setSelected(false);
			chckbxUnknow.setSelected(true);
			break;
		case "FU":
			chckbxMale.setSelected(false);
			chckbxFemale.setSelected(true);
			chckbxUnknow.setSelected(true);
			break;
		case "M":
			chckbxMale.setSelected(true);
			chckbxFemale.setSelected(false);
			chckbxUnknow.setSelected(false);
			break;
		case "F":
			chckbxMale.setSelected(false);
			chckbxFemale.setSelected(true);
			chckbxUnknow.setSelected(false);
			break;
		case "U":
			chckbxMale.setSelected(false);
			chckbxFemale.setSelected(false);
			chckbxUnknow.setSelected(true);
			break;
		case "MFU":
			chckbxMale.setSelected(true);
			chckbxFemale.setSelected(true);
			chckbxUnknow.setSelected(true);
			break;
		}

	}

	private void refreshAgeSet() {

		SampleParameters sampleParameters = getSampleParameters();
		SampleResults sampleResults = getSampleResults();
		AgeRangeValueCalculator ageRangeValue = new AgeRangeValueCalculator();

		// 面板切换时一定要重新设置slider的UserOperator，否则拖动游标后的结果才能记录到正确的UserOperator
		((NcovLeftSlider2dot0) ageSlider).setUserOperator(sampleParameters.getUserOperatorRecoder());
		// 一定要把当前面板的userOperator设置给NcovLeftMouseMotionListener，这样才能将鼠标拖动结果记录在对应的userOperator上
		NcovLeftMouseMotionListener2dot0 mouseMotionListener2dot0 = (NcovLeftMouseMotionListener2dot0) ageSlider
				.getMouseMotionListener();
		mouseMotionListener2dot0.setUserOperatorRecoder(sampleParameters.getUserOperatorRecoder());

		if (sampleResults.getAgeMax() == -1 && sampleResults.getAgeMin() == Integer.MAX_VALUE) {
			// 当前树的样本的年龄均为空，不支持进一步的年龄过滤
			btnAgeClear.setEnabled(false);
			minusAgeButton.setEnabled(false);
			addAgeButton.setEnabled(false);

			ageSlider.getBoundRangeModel().setMinimum(0);
			ageSlider.getBoundRangeModel().setMaximum(0);
			ageSlider.getBoundRangeModel().setStartValue(0);
			ageSlider.getBoundRangeModel().setEndValue(0);
			ageRangeValue.setMaxAge(0);
			ageRangeValue.setMinAge(0);

		} else {// 样本年龄非均空，支持年龄过滤操作
			btnAgeClear.setEnabled(true);
			minusAgeButton.setEnabled(true);
			addAgeButton.setEnabled(true);

			// 设置slider的最大最小值
			ageSlider.getBoundRangeModel().setMinimum(sampleResults.getAgeMin());
			ageSlider.getBoundRangeModel().setMaximum(sampleResults.getAgeMax());

			ageRangeValue.setMaxAge(sampleResults.getAgeMax());
			ageRangeValue.setMinAge(sampleResults.getAgeMin());

			// 设置slider游标的位置
			if (sampleParameters.getUserOperatorRecoder().hasDoneAgefilter()) {
				// 做过年龄过滤操作的会留下操作记录，使用操作记录更新NcovLeftBoundedRangeModel
				// 注意：赋值value时要减去min，min不一定等于0
				ageSlider.getBoundRangeModel().setStartValue(
						sampleParameters.getUserOperatorRecoder().getAgeStart() - sampleResults.getAgeMin());
				ageSlider.getBoundRangeModel()
						.setEndValue(sampleParameters.getUserOperatorRecoder().getAgeEnd() - sampleResults.getAgeMin());

				// 注意：如果年龄过滤参数的范围大于了取值范围，那么要用取值范围覆盖。这种情况主要出现在（View clade in another
				// tab）,因为会继承父面板的用户操作参数。
				if (sampleParameters.getUserOperatorRecoder().getAgeStart() < sampleResults.getAgeMin()) {
					ageSlider.getBoundRangeModel().setStartValue(0);
				}
				if (sampleParameters.getUserOperatorRecoder().getAgeEnd() > sampleResults.getAgeMax()) {
					ageSlider.getBoundRangeModel().setEndValue(sampleResults.getAgeMax() - sampleResults.getAgeMin());
				}
			} else {
				// 没做过年龄过滤操作的，UserOperatorRecorder内的对应值都为0，需要使用取值范围的最大最小值更新slider的游标
				ageSlider.getBoundRangeModel().setStartValue(sampleResults.getAgeMin() - sampleResults.getAgeMin());
				ageSlider.getBoundRangeModel().setEndValue(sampleResults.getAgeMax() - sampleResults.getAgeMin());

			}

		}

		ageSlider.setNcovLeftSliderCalculatorRangeValue(ageRangeValue);

		ageSlider.repaint();

	}

	private void refreshDateSet() {

		SampleParameters sampleParameters = getSampleParameters();
		SampleResults sampleResults = getSampleResults();

		// 面板切换时一定要重新设置slider的UserOperator，否则拖动游标后的结果才能记录到正确的UserOperator
		((NcovLeftSlider2dot0) dateSlider).setUserOperator(sampleParameters.getUserOperatorRecoder());

		// 一定要把当前面板的userOperator设置给NcovLeftMouseMotionListener，这样才能将鼠标拖动结果记录在对应的userOperator上
		NcovLeftMouseMotionListener2dot0 mouseMotionListener2dot0 = (NcovLeftMouseMotionListener2dot0) dateSlider
				.getMouseMotionListener();
		mouseMotionListener2dot0.setUserOperatorRecoder(sampleParameters.getUserOperatorRecoder());
		dateSlider.repaint();

		// 设置slider的最大最小值范围
		dateSlider.getBoundRangeModel().setMinimum(0);
		dateSlider.getBoundRangeModel()
				.setMaximum((int) DAYS.between(sampleResults.getDateMin(), sampleResults.getDateMax()));

		DateRangeValueCalculator dateRangeValue = new DateRangeValueCalculator();

		dateRangeValue.setMaxDate(sampleResults.getDateMax());
		dateRangeValue.setMinDate(sampleResults.getDateMin());
		dateSlider.setNcovLeftSliderCalculatorRangeValue(dateRangeValue);

		// 设置slider游标的位置
		if (sampleParameters.getUserOperatorRecoder().hasDoneDatefilter()) {
			// 做过时间过滤操作的会留下操作记录，使用操作记录更新NcovLeftBoundedRangeModel
			LocalDate dateStart = LocalDate.parse(sampleParameters.getUserOperatorRecoder().getDateStart(), format);
			int startValue = (int) DAYS.between(sampleResults.getDateMin(), dateStart);
			LocalDate dateEnd = LocalDate.parse(sampleParameters.getUserOperatorRecoder().getDateEnd(), format);
			int endValue = (int) DAYS.between(sampleResults.getDateMin(), dateEnd);
			dateSlider.getBoundRangeModel().setStartValue(startValue);
			dateSlider.getBoundRangeModel().setEndValue(endValue);

			// 注意：如果日期过滤参数的范围大于了取值范围，那么要用取值范围覆盖。这种情况主要出现在（View clade in another
			// tab）,因为会继承父面板的用户操作参数。
			if (startValue < 0) {
				dateSlider.getBoundRangeModel().setStartValue(0);
			}
			if (dateEnd.isAfter(sampleResults.getDateMax())) {
				dateSlider.getBoundRangeModel()
						.setEndValue((int) DAYS.between(sampleResults.getDateMin(), sampleResults.getDateMax()));
			}

		} else {
			// 没做过时间过滤操作的，UserOperatorRecorder内的对应值都为0，需要使用取值范围的最大最小值更新slider的游标。这里的value为和最小时间的天数差。
			dateSlider.getBoundRangeModel().setStartValue(0);
			dateSlider.getBoundRangeModel()
					.setEndValue((int) DAYS.between(sampleResults.getDateMin(), sampleResults.getDateMax()));
		}

	}

	private FilterCountryPanel2dot0 getFilterCountryPanel() {
		if (filterCountryPanel == null) {

			SampleParameters sampleParameters = getSampleParameters();
			filterCountryPanel = new FilterCountryPanel2dot0(controller.getGloablCountry2numberMap(), controller,
					sampleParameters.getUserOperatorRecoder());
		}
		return filterCountryPanel;
	}

	/**
	 * 
	 * 因为UserOperatorRecordor里存的是countryCode,
	 * 而FilterCountryPanel2dot0里存的是List<Country>， 所以需要存这样一个Map，方便快速转换。
	 * 
	 * @title getCountryCode2CountryMap
	 * @createdDate 2022-11-08 21:25
	 * @lastModifiedDate 2022-11-08 21:25
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return Map<Integer,Country>
	 */
	private Map<Integer, Country> getCountryCode2CountryMap() {
		if (countryCode2CountryMap == null) {
			countryCode2CountryMap = new HashMap<Integer, Country>();
			CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
			try {
				List<Country> countryList = countryJsonOperator.getAllCountryCountries();
				for (Country c : countryList) {
					countryCode2CountryMap.put(c.getDiallingCode(), c);
				}

			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		return countryCode2CountryMap;

	}

	private void refreshCountrySet() {

		SampleParameters sampleParameters = getSampleParameters();

		List<Integer> countryCodeList = sampleParameters.getUserOperatorRecoder().getCountryCodeList();
		if (!sampleParameters.getUserOperatorRecoder().hasDoneCountryfilter()) {// 当前tab没有进行过国家过滤
			filterCountryPanel = new FilterCountryPanel2dot0(controller.getGloablCountry2numberMap(), controller,
					sampleParameters.getUserOperatorRecoder());
		} else {// 当前tab做过国家过滤

			// 用新tab的UserOperatorRecoder设置filterCountryPanel
			filterCountryPanel.setUserOperatorRecoder(sampleParameters.getUserOperatorRecoder());

			FilterCountryRecordor filterCountryRecordor = getFilterCountryPanel().getFilterCountryRecordor();
			filterCountryRecordor.clearAllCountry();
			for (Integer code : countryCodeList) {
				filterCountryRecordor.addCountry(getCountryCode2CountryMap().get(code));
			}
			// 必须有个refreshPanel，否则界面上按钮的勾选不会改变
			filterCountryPanel.refreshPanel();

		}

	}

	private void refreshBranchLengthPanel() {
		SampleParameters sampleParameters = getSampleParameters();
		BranchLengthType branchLengthType = sampleParameters.getBranchLengthType();
		if (branchLengthType == branchLengthType.DIVERGENCE) {
			rdbtnDivergence.setSelected(true);
		} else if (branchLengthType == branchLengthType.MUTATION_COUNT) {
			rdbtnMutationCount.setSelected(true);
		} else {
			rdbtnTime.setSelected(true);
		}
	}

	/**
	 * Refresh the corresponding panels according to the SampleParameters class.
	 */
	public void refreshMarkFilterPanelAndCurrentStatePanel() {

		SampleParameters sampleParameters = getSampleParameters();
		// yudalang: 使用同一个stringBuilder以提高字符串拼接的效率
		StringBuilder sBuilder = new StringBuilder();
		sBuilder.append("#searchTerms").append("\t").append("isFiltered").append(LINE_FEED_STRING);
		List<String> searchCriteriaList = sampleParameters.getUserOperatorRecoder().getSearchCriteria();
		List<Boolean> isSearchCriteriaFilteredList = sampleParameters.getUserOperatorRecoder()
				.getIsSearchCriteriaFiltered();
		int seachCriteriaListsize = searchCriteriaList.size();
		for (int i = 0; i < seachCriteriaListsize; i++) {
			sBuilder.append(searchCriteriaList.get(i)).append("\t").append(isSearchCriteriaFilteredList.get(i))
					.append(LINE_FEED_STRING);
		}
		currentSearchCriteriaTextArea.setText(sBuilder.toString());

		sBuilder.setLength(0);
		sBuilder.append("$selfSelectedNodes").append(LINE_FEED_STRING);
		String[] selfSelectedStrings = sampleParameters.getUserOperatorRecoder().getSelfSelectedNodes();
		if (selfSelectedStrings != null) {
			for (int i = 0; i < selfSelectedStrings.length; i++) {
				sBuilder.append(CGBID.CGBID_PREFIX).append(selfSelectedStrings[i]).append(LINE_FEED_STRING);
			}
		}

		sBuilder.append("$descendantSelectedNodes").append(LINE_FEED_STRING);
		String[] descendantSelectedStrings = sampleParameters.getUserOperatorRecoder().getDescendantSelectedNodes();
		if (descendantSelectedStrings != null) {
			for (int i = 0; i < descendantSelectedStrings.length; i++) {
				sBuilder.append(CGBID.CGBID_PREFIX).append(descendantSelectedStrings[i]).append(LINE_FEED_STRING);
			}
		}

		mouseSelectionTextArea.setText(sBuilder.toString());

		sBuilder.setLength(0);
		List<String> collapsedList = sampleParameters.getUserOperatorRecoder().getCollapsedNodes();
		if (collapsedList != null) {
			for (String string : collapsedList) {
				sBuilder.append(CGBID.CGBID_PREFIX).append(string).append(LINE_FEED_STRING);
			}
		}

		collapsedNodesTextArea.setText(sBuilder.toString());

		// yudalang: 这个搜索框的赋值逻辑:
		// 1 搜索记录非空，那么直接将最后一个搜索记录赋值给搜索框；
		// 2 搜索记录为空，那么先查看当前搜索框用户有无输入字符串。
		// 2.1 如果有字符串，那么不做处理
		// 2.2 如果没有字符串，那么赋予示例的字符串

		Optional<String> hasPreviousSearchCriterion = hasPreviousSearchCriterion(searchCriteriaList);
		if (hasPreviousSearchCriterion.isPresent()) {
			// 有上一个搜索记录
			textFieldSearchNodes.setText(hasPreviousSearchCriterion.get());

		} else {
			// 没有搜索记录
//			String text = textFieldSearchNodes.getText();
//			if (text.isEmpty()) {
//				textFieldSearchNodes.setForeground(Color.lightGray);
//				textFieldSearchNodes.setText(leftDataOperationAction.searchCriteriaExample);
//			} else {
//				// nothing to do
//			}

		}

	}

	public LeftDataOperationAction getLeftDataOperationAction() {
		return leftDataOperationAction;
	}

	private Optional<String> hasPreviousSearchCriterion(List<String> searchCriterion) {
		String ret = null;
		int size = searchCriterion.size();

		if (size > 0) {
			for (int i = size - 1; i > 0; i--) {
				String string = searchCriterion.get(i);

				if (string.isEmpty()) {
					ret = string;
					break;
				} else if (string.charAt(0) != NeededResource4CGB2dot0.DESCENDENT_SELECTION_CHAR) {
					ret = string;
					break;
				}
			}
		}

		return Optional.ofNullable(ret);
	}

	/**
	 * 
	 * 在tab间切换时，需要调用此方法来重新读取tab对应的SampleParameters和SampleResults更新LeftDataOperaionPanel.
	 * 调用这个方法之前先要调用
	 * {@link #setCurrentPhylogeneticTreePanel(PhylogeneticTreePanel2dot0)}
	 * 
	 * @title refreshPanel
	 * @createdDate 2022-10-31 11:16
	 * @lastModifiedDate 2022-10-31 11:16
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void refreshAllPanels() {
		refreshSexSet();
		refreshDateSet();
		refreshAgeSet();
		refreshCountrySet();
		refreshMarkFilterPanelAndCurrentStatePanel();
		refreshBranchLengthPanel();

	}

	public SampleParameters getSampleParameters() {
		return currentPhylogeneticTreePanel.getSampleParameters();
	}

	public SampleResults getSampleResults() {
		return currentPhylogeneticTreePanel.getSampleResults();
	}

}

/**
 * 
 * 供搜索查询的默认提示例子增加的类
 * 
 * @title MyFocusListener
 * @createdDate
 * @lastModifiedDate 2020-11-30 15:41
 * @author yjn
 * @since 1.7
 *
 */
class MyFocusListener implements FocusListener {

	String info;
	JTextField jtf;

	public MyFocusListener(String info, JTextField jtf) {
		this.info = info;
		this.jtf = jtf;
	}

	@Override
	public void focusGained(FocusEvent e) {
		jtf.setForeground(Color.black);
	}

	@Override
	public void focusLost(FocusEvent e) {
//		String temp=jtf.getText();
//		if(temp.equals("")) {
//			jtf.setText(info);
//			jtf.setForeground(Color.lightGray);
//		}
	}

}
