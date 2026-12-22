package genBrowser2.gui.tracing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.concurrent.ExecutionException;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.apache.commons.io.FileUtils;

import com.jidesoft.utils.SwingWorker;

import egps.SarsCov2Icons;
import egps.common.gui.dialog.EGPSFileChooser;
import egps.common.gui.dialog.SwingDialog;
import egps.common.util.EGPSShellIcons;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.analysis.tracing.SimpleTracingResultRecord;
import egps.module.ncov.gui.tracing.SequenceTraceabilityGUI;
import egps.module.ncov.gui.tracing.TracingFormatStatementSpecification;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.model.Tuple;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.HighlightProperties;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.util.ToolTipComboBoxRenderer;
import egps.module.ncov.util.gui.JTextFieldTransferHandler;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.gui.filter.LeftDataOperationPanel2dot0;
import genBrowser2.gui.main.GenBrowser2ContentPanel;
import genBrowser2.gui.main.NeededResource4CGB2dot0;
import genBrowser2.gui.tree.PhylogeneticTreePanel2dot0;
import genBrowser2.gui.tree.RectPhyloLayout4CGB2dot0;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;
import genBrowser2.server.tracing.TracingResults;

public class SequenceTraceabilityGUI2dot0 extends SequenceTraceabilityGUI {
	SampleParameters sampleParameters;
	LeftDataOperationPanel2dot0 leftDataOperationPanel2dot0;
	TracingResults tracingResults;
	JComboBox<String> tracingModeComboBox;
	public SequenceTraceabilityGUI2dot0(SarsCov2ViewerController controller) {
		super(controller);
		leftDataOperationPanel2dot0 = (LeftDataOperationPanel2dot0) controller.getLeftControlPanelContainner()
				.getLeftDataOperationPanel();
		sampleParameters = leftDataOperationPanel2dot0.getSampleParameters();

	}

	@Override
	protected void generateTraceParameterPanel() {

		Font globalFont = SarsCov2ViewerController.getGlobalFont();
		JPanel jPanel = new JPanel();
		GridBagLayout gbl_jPanel = new GridBagLayout();
		gbl_jPanel.columnWidths = new int[] { 0, 0, 30, 18, 0, 0, 15, 0 };
		gbl_jPanel.rowHeights = new int[] { 27, 0, 0, 0 };
		gbl_jPanel.columnWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		gbl_jPanel.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		jPanel.setLayout(gbl_jPanel);

		JLabel lblImportFile = new JLabel("Import file");
		lblImportFile.setFont(globalFont);
		GridBagConstraints gbc_lblImportFile = new GridBagConstraints();
		gbc_lblImportFile.anchor = GridBagConstraints.WEST;
		gbc_lblImportFile.insets = new Insets(0, 10, 5, 5);
		gbc_lblImportFile.gridx = 0;
		gbc_lblImportFile.gridy = 0;
		jPanel.add(lblImportFile, gbc_lblImportFile);

		textField = new JTextField();
		String absolutePath = "";

		JButton btnFormatStatement = new JButton("");
		btnFormatStatement.setIcon(SarsCov2Icons.get("help_blue.png"));
		btnFormatStatement.setToolTipText(getFormatStatementTooltipText());
		btnFormatStatement.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {

				TracingFormatStatementSpecification dialog = new TracingFormatStatementSpecification(
						getTooltipContents());
				dialog.setTitle("Format statement");
				dialog.setIconImage(EGPSShellIcons.get("eGPS_logo16x16.png").getImage());
				dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
				dialog.setSize(600, 400);
				dialog.setLocationRelativeTo(SarsCov2MainFrame.getInstance());
				dialog.setVisible(true);
			}
		});
		btnFormatStatement.setFont(globalFont);
		GridBagConstraints gbc_btnFormatStatement = new GridBagConstraints();
		gbc_btnFormatStatement.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnFormatStatement.insets = new Insets(0, 0, 5, 5);
		gbc_btnFormatStatement.gridx = 1;
		gbc_btnFormatStatement.gridy = 0;
		jPanel.add(btnFormatStatement, gbc_btnFormatStatement);
		textField.setTransferHandler(new JTextFieldTransferHandler(textField));
		GridBagConstraints gbc_textField = new GridBagConstraints();
		gbc_textField.gridwidth = 5;
		gbc_textField.fill = GridBagConstraints.HORIZONTAL;
		gbc_textField.insets = new Insets(0, 0, 5, 5);
		gbc_textField.gridx = 2;
		gbc_textField.gridy = 0;
		jPanel.add(textField, gbc_textField);
		textField.setFont(globalFont);
		textField.setColumns(10);
		textField.setText(absolutePath);

		add(jPanel, BorderLayout.NORTH);

		JButton btnLoad = new JButton("Load");
		btnLoad.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				EGPSFileChooser egpsFileChooser = new EGPSFileChooser(this.getClass());
				int showOpenDialog = egpsFileChooser.showOpenDialog(SarsCov2MainFrame.getInstance());

				if (showOpenDialog == EGPSFileChooser.APPROVE_OPTION) {
					File file = egpsFileChooser.getSelectedFile();
					textField.setText(file.getAbsolutePath());
				}
			}
		});
		btnLoad.setFont(globalFont);
		GridBagConstraints gbc_btnLoad = new GridBagConstraints();
		gbc_btnLoad.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnLoad.anchor = GridBagConstraints.EAST;
		gbc_btnLoad.insets = new Insets(0, 0, 5, 15);
		gbc_btnLoad.gridx = 7;
		gbc_btnLoad.gridy = 0;
		jPanel.add(btnLoad, gbc_btnLoad);

		highlightButton = new JButton("Highligt all");
		highlightButton.setEnabled(false);
		highlightButton.setFont(globalFont);
		GridBagConstraints gbc_btnHighlightButton = new GridBagConstraints();
		gbc_btnHighlightButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnHighlightButton.gridwidth = 2;
		gbc_btnHighlightButton.insets = new Insets(0, 0, 0, 5);
		gbc_btnHighlightButton.gridx = 0;
		gbc_btnHighlightButton.gridy = 3;
		jPanel.add(highlightButton, gbc_btnHighlightButton);
		highlightButton.addActionListener(e -> {

			highLightAllRecords();

		});

		btnClearGraphicEffects = new JButton("Clear graphic effects");
		btnClearGraphicEffects.addActionListener(e -> {
			clearGraphicEffects();
		});
		btnClearGraphicEffects.setEnabled(false);
		btnClearGraphicEffects.setFont(globalFont);
		GridBagConstraints gbc_btnClearGraphicEffects = new GridBagConstraints();

		gbc_btnClearGraphicEffects.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnClearGraphicEffects.gridwidth = 1;
		gbc_btnClearGraphicEffects.insets = new Insets(0, 0, 0, 20);
		gbc_btnClearGraphicEffects.gridx = 2;
		gbc_btnClearGraphicEffects.gridy = 3;
		jPanel.add(btnClearGraphicEffects, gbc_btnClearGraphicEffects);

		exportTableButton = new JButton("Export table");
		exportTableButton.setFont(globalFont);
		GridBagConstraints gbc_ExportTableButton = new GridBagConstraints();
		gbc_ExportTableButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_ExportTableButton.insets = new Insets(0, 0, 0, 5);
		gbc_ExportTableButton.gridx = 3;
		gbc_ExportTableButton.gridy = 3;
		jPanel.add(exportTableButton, gbc_ExportTableButton);
		exportTableButton.addActionListener(e -> {
			exportTable();
		});
		exportTableButton.setEnabled(false);

		// yudalang, 新增一个针对模糊碱基的处理按钮
		Vector<String> vector = new Vector<>();

		String ignoreStrategyName = "Ignore ambiguities";
		String countStrategyName = "Ambiguous nucl. as diff. nucl.";
		String excludeStrategyName = "Exclude ambiguities";
		vector.add(ignoreStrategyName);
		vector.add(countStrategyName);
		vector.add(excludeStrategyName);

		lbl_ambiguousNucl = new JLabel("Ambiguous nucleotides");
		GridBagConstraints gbc_lbl_ambiguousNucl = new GridBagConstraints();
		lbl_ambiguousNucl.setFont(globalFont);
		gbc_lbl_ambiguousNucl.insets = new Insets(0, 0, 0, 5);
		gbc_lbl_ambiguousNucl.anchor = GridBagConstraints.WEST;
		gbc_lbl_ambiguousNucl.gridwidth = 2;
		gbc_lbl_ambiguousNucl.gridx = 0;
		gbc_lbl_ambiguousNucl.gridy = 1;
		jPanel.add(lbl_ambiguousNucl, gbc_lbl_ambiguousNucl);
		ambiguousNuclComboBox = new JComboBox<>(vector);

		String tooltip4Ignore = "<html><body>" + "When comparing ambiguous nucleotides with homologous sites (such as "
				+ "<br> " + "N/G and R/A), ambiguous nucleotides will not be counted as mismatches" + "</body></html>";
		String tooltip4Count = "<html><body>"
				+ "Ambiguous nucleotides are treated as different nucleotides. For example, " + "<br> "
				+ "N and G will be treated as different nucleotides." + "</body></html>";
		String tooltip4Exclude = "<html><body>" + "Exclude homologous sites if there are ambiguous nucleotides. "
				+ "<br> " + "In this case, the length of considered sequences may be changed." + "</body></html>";
		ambiguousNuclComboBox.setToolTipText(tooltip4Ignore);
//				
		GridBagConstraints gbc_jComboBox = new GridBagConstraints();
		gbc_jComboBox.anchor = GridBagConstraints.EAST;
		gbc_jComboBox.insets = new Insets(0, 0, 0, 20);
		gbc_jComboBox.gridx = 2;
		gbc_jComboBox.gridy = 1;
		jPanel.add(ambiguousNuclComboBox, gbc_jComboBox);
		ambiguousNuclComboBox.setFont(globalFont);
		String[] tooltips = { tooltip4Ignore, tooltip4Count, tooltip4Exclude };
		ToolTipComboBoxRenderer renderer = new ToolTipComboBoxRenderer(tooltips);
		ambiguousNuclComboBox.setRenderer(renderer);

		// 为下拉框添加ItemListener来监听选择事件,保证选中后combox的tooltip能够根据选项变化
		ambiguousNuclComboBox.addItemListener(new ItemListener() {
			public void itemStateChanged(ItemEvent e) {
				Object item = e.getItem();
				if (e.getStateChange() == ItemEvent.SELECTED) {
					// 为选中的条目设置tooltip
					String tooltipText = "";
					if (item.toString().equals(ignoreStrategyName)) {
						tooltipText = tooltip4Ignore;
					}
					if (item.toString().equals(countStrategyName)) {
						tooltipText = tooltip4Count;
					}
					if (item.toString().equals(excludeStrategyName)) {
						tooltipText = tooltip4Exclude;
					}

					ambiguousNuclComboBox.setToolTipText(tooltipText);
				}
			}
		});

		JLabel lblNewLabel = new JLabel("Num. of best matches shown");
		GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
		gbc_lblNewLabel.insets = new Insets(0, 0, 0, 5);
		gbc_lblNewLabel.gridx = 3;
		gbc_lblNewLabel.gridy = 1;
		jPanel.add(lblNewLabel, gbc_lblNewLabel);
		lblNewLabel.setFont(globalFont);

		spinner = new JSpinner();
		spinner.setModel(new SpinnerNumberModel(10, 1, 100, 1));
		spinner.setFont(globalFont);
		GridBagConstraints gbc_spinner = new GridBagConstraints();
		gbc_spinner.fill = GridBagConstraints.HORIZONTAL;
		gbc_spinner.insets = new Insets(0, 0, 0, 5);
		gbc_spinner.gridx = 4;
		gbc_spinner.gridy = 1;
		jPanel.add(spinner, gbc_spinner);

		JLabel lbl_tracingmode = new JLabel("Tracing mode");
		GridBagConstraints gbc_lbl_tracingmode = new GridBagConstraints();
		lbl_tracingmode.setFont(globalFont);
		gbc_lbl_tracingmode.insets = new Insets(0, 15, 0, 5);
		gbc_lbl_tracingmode.anchor = GridBagConstraints.WEST;
		gbc_lbl_tracingmode.gridwidth = 2;
		gbc_lbl_tracingmode.gridx = 5;
		gbc_lbl_tracingmode.gridy = 1;
		jPanel.add(lbl_tracingmode, gbc_lbl_tracingmode);

		Vector<String> tracingModeVector = new Vector<>();

		String highPrecisionName = "Heuristic search";
		String fastTrackName = "Global search";

		tracingModeVector.add(highPrecisionName);
		tracingModeVector.add(fastTrackName);

		tracingModeComboBox = new JComboBox<>(tracingModeVector);

		String tooltip4HeuristicalSearch = "Optimizes speed for quick results with reduced precision.";
		String tooltip4GlobalSearch = "Ensures maximum accuracy for critical applications.";

		tracingModeComboBox.setToolTipText(tooltip4HeuristicalSearch);

		GridBagConstraints gbc_tracingModeComboBox = new GridBagConstraints();
		gbc_tracingModeComboBox.insets = new Insets(0, 0, 0, 15);
		gbc_tracingModeComboBox.fill = GridBagConstraints.HORIZONTAL;
		gbc_tracingModeComboBox.gridx = 7;
		gbc_tracingModeComboBox.gridy = 1;
		jPanel.add(tracingModeComboBox, gbc_tracingModeComboBox);
		tracingModeComboBox.setFont(globalFont);
		String[] tooltips4TracingMode = { tooltip4HeuristicalSearch, tooltip4GlobalSearch };
		ToolTipComboBoxRenderer renderer4TracingModeCombox = new ToolTipComboBoxRenderer(tooltips4TracingMode);
		tracingModeComboBox.setRenderer(renderer4TracingModeCombox);

		// 为下拉框添加ItemListener来监听选择事件,保证选中后combox的tooltip能够根据选项变化
		tracingModeComboBox.addItemListener(new ItemListener() {
			public void itemStateChanged(ItemEvent e) {
				Object item = e.getItem();
				if (e.getStateChange() == ItemEvent.SELECTED) {
					// 为选中的条目设置tooltip
					String tooltipText = "";
					if (item.toString().equals(highPrecisionName)) {
						tooltipText = tooltip4HeuristicalSearch;
					}
					if (item.toString().equals(fastTrackName)) {
						tooltipText = tooltip4GlobalSearch;
					}
					tracingModeComboBox.setToolTipText(tooltipText);
				}
			}
		});

		btnAnalysis = new JButton("Trace");
		btnAnalysis.setFont(globalFont);

		addListenerForAnalysisButton();
		btnAnalysis.setFont(globalFont);
		GridBagConstraints gbc_btnAnalysis = new GridBagConstraints();
		gbc_btnAnalysis.insets = new Insets(0, 0, 0, 15);
		gbc_btnAnalysis.fill = GridBagConstraints.BOTH;
		gbc_btnAnalysis.anchor = GridBagConstraints.WEST;
		gbc_btnAnalysis.gridheight = 2;
		gbc_btnAnalysis.gridx = 8;
		gbc_btnAnalysis.gridy = 0;
		jPanel.add(btnAnalysis, gbc_btnAnalysis);

		JSeparator separator = new JSeparator();
		separator.setForeground(Color.lightGray);
		GridBagConstraints gbc_separator = new GridBagConstraints();
		gbc_separator.gridwidth = 9;
		gbc_separator.fill = GridBagConstraints.HORIZONTAL;
		gbc_separator.insets = new Insets(8, 0, 5, 5);
		gbc_separator.gridx = 0;
		gbc_separator.gridy = 2;

		jPanel.add(separator, gbc_separator);
	}

	@Override
	protected void addListenerForAnalysisButton() {
		btnAnalysis.addActionListener(e -> {

			if (textField.getText().isEmpty()) {
				SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Input error",
						"Please input a fasta file!");
				return;
			}

			boolean run = true;
			// 增加一个给用户的提示，告诉用户计算需要花费一些时间，让用户选择是否现在进行这个计算
			Object[] options = { "Yes", "Cancel" };
			run = SwingDialog.showMSGDialog(SarsCov2MainFrame.getInstance(),
					"Lineage tracing may take a couple of minutes, do you want to continue? If yes, please wait and do nothing.",
					"Note", options);

			if (run) {

				SwingWorker<TracingResults, Object> worker = new SwingWorker<TracingResults, Object>() {

					@Override
					protected TracingResults doInBackground() throws Exception {
						doAnimation(true);
						int numberOfRecord2keep = getNumberOfRecords2keep();
						int ambiguousNucletideStrategy = getAmbiguousNucletideStrategy();
						File fastaFile = new File(textField.getText());
						sampleParameters = leftDataOperationPanel2dot0.getSampleParameters();
						return NeededResource4CGB2dot0.tracing(sampleParameters, numberOfRecord2keep,
								ambiguousNucletideStrategy, tracingModeComboBox.getSelectedIndex(), fastaFile);
					};

					@Override
					protected void done() {
						try {
							tracingResults = get();

							List<SimpleTracingResultRecord> records = tracingResults.getSimpleTracingResultRecords();

							DecimalFormat df = new DecimalFormat("#.######");

							dataModel.setRowCount(0);

							int size = records.size();

							for (int i = 0; i < size; i++) {
								SimpleTracingResultRecord resultRecord = records.get(i);
								// "Query", "Target", "Similarity", "Mismatch", "Mutation"
								String[] rowData = new String[] { resultRecord.getQuery(), resultRecord.getTarget(),
										df.format(resultRecord.getSimilarity()), resultRecord.getMismatch() + "",
										resultRecord.getDifferences() };

								dataModel.addRow(rowData);
							}

							exportTableButton.setEnabled(true);
							highlightButton.setEnabled(true);

//						============
							GenBrowser2ContentPanel main = (GenBrowser2ContentPanel) controller.getMain();
							SampleResults sampleResults = tracingResults.getSampleResults();
							main.initializeSampleResultProperties(sampleResults, sampleParameters);

							PhylogeneticTreePanel2dot0 currentPhylogeneticTreePanel = leftDataOperationPanel2dot0
									.getCurrentPhylogeneticTreePanel();
							currentPhylogeneticTreePanel.resetNewRoot(sampleResults.getRootNode());
							RectPhyloLayout4CGB2dot0 currLayout = (RectPhyloLayout4CGB2dot0) currentPhylogeneticTreePanel
									.getCurrLayout();
							currLayout.setDateInterval(sampleResults.getDateMin(), sampleResults.getDateMax());
							// yudalang: 这个属性需要及时地输入进去。
							currLayout.setBranchLengthType(sampleParameters.getBranchLengthType());
							currentPhylogeneticTreePanel.updatePhylogeneticTreePanel();
							currentPhylogeneticTreePanel.setSampleResults(sampleResults);

						} catch (InterruptedException | ExecutionException e) {
							e.printStackTrace();
						}
						doAnimation(false);
					}

				};

				worker.execute();
			}
		});

	}

	@Override
	protected void actionsForLeftClick(int indexInJtable) {

		// tracing内部设置的setSelfSelectedNodes是在后端进行的，在高亮时需要将前端的参数也设置上，这样才能后续过滤
		String[] orignalSelfSelectedNode = sampleParameters.getUserOperatorRecoder().getSelfSelectedNodes();

		GraphicsNode root = leftDataOperationPanel2dot0.getCurrentPhylogeneticTreePanel().getRootNode();
		SimpleTracingResultRecord resultRecord = tracingResults.getSimpleTracingResultRecords().get(indexInJtable);
		CGBID targetNodeId = CGBID.build(resultRecord.getTarget());
		HighlightProperties highlightProperties = controller.getTreeLayoutProperties().getHighlightProperties();

		Map<CGBID, Color> nodes2highlight = highlightProperties.getNodes2highlight();
		if (nodes2highlight.containsKey(targetNodeId)) {
			// 之前标记过了，再次点击后清除标记
			nodes2highlight.remove(targetNodeId);

			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {
				if (node.getCGBIDInstance().equals(targetNodeId)) {
					node.getDrawUnit().setNodeSelected(false);
				}
			});

			// 修改selfSelectedNodes
			String simpleIDString = resultRecord.getTarget();

			int length = orignalSelfSelectedNode.length;
			String[] tmpSelfSelectedNodes = new String[length - 1];

			int i = 0;
			boolean alreadyDelete = false;
			for (String s : orignalSelfSelectedNode) {
				if (s.equals(simpleIDString) && !alreadyDelete) {
					// 清除一个在Tracing添加的就行，因为还可能因为非Tracing被标记
					alreadyDelete = true;
					continue;
				} else {
					tmpSelfSelectedNodes[i++] = s;
				}
			}
			orignalSelfSelectedNode = tmpSelfSelectedNodes;

		} else {
			// 之前没有标记，点击后进行标记
			Tuple<Boolean> isFound = new Tuple<Boolean>(false);

			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {
				if (node.getCGBIDInstance().equals(targetNodeId)) {
					isFound.setElement(true);
				}
			});

			if (!isFound.getElement()) {
				List<CGBID> notFoundTarget = new ArrayList<CGBID>();
				notFoundTarget.add(targetNodeId);
				showNotFoundTargetDialog(notFoundTarget);
			} else {
				JButton jButton = mapOfJbutton.get(indexInJtable);
				ColorIcon icon = (ColorIcon) jButton.getIcon();
				nodes2highlight.put(targetNodeId, icon.getColor());

				// 修改selfSelectedNodes，标记当前记录的target
				String simpleIDString = resultRecord.getTarget();
				if (orignalSelfSelectedNode == null || orignalSelfSelectedNode.length == 0) {
					orignalSelfSelectedNode = new String[1];
					orignalSelfSelectedNode[0] = simpleIDString;
				} else {
					int length = orignalSelfSelectedNode.length;
					boolean alreadyContain = false;

					for (String s : orignalSelfSelectedNode) {
						if (s.equals(simpleIDString)) {
							alreadyContain = true;
						}
					}
					if (!alreadyContain) {
						String[] tmpSelfSelectedNodes = new String[length + 1];

						System.arraycopy(orignalSelfSelectedNode, 0, tmpSelfSelectedNodes, 0, length);

						tmpSelfSelectedNodes[length] = simpleIDString;

						orignalSelfSelectedNode = tmpSelfSelectedNodes;
					}

				}
			}

		}

		// 要记得重新设置一下，因为重新new了数组，不是引用
		sampleParameters.getUserOperatorRecoder().setSelfSelectedNodes(orignalSelfSelectedNode);
		btnClearGraphicEffects.setEnabled(!nodes2highlight.isEmpty());

		controller.reCalculateTreeLayoutAndRefreshViewPort();

		// 刷新面板
		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();

	}

	@Override
	protected void clearGraphicEffects() {
		GraphicsNode root = leftDataOperationPanel2dot0.getCurrentPhylogeneticTreePanel().getRootNode();
		EvolNodeUtil.recursiveIterateTreeIF(root, node -> {
			TreeDrawUnit drawUnit = node.getDrawUnit();
			drawUnit.setbStrokeSize(1.6f);
			drawUnit.setCircleRadius(4);
		});

		HighlightProperties highlightProperties = controller.getTreeLayoutProperties().getHighlightProperties();
		Map<CGBID, Color> nodes2highlight = highlightProperties.getNodes2highlight();
		if (!nodes2highlight.isEmpty()) {
			nodes2highlight.clear();

			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {
				TreeDrawUnit drawUnit = node.getDrawUnit();
				if (drawUnit.isNodeSelected()) {
					drawUnit.setNodeSelected(false);
				}
				if (drawUnit.isBranchSelected()) {
					drawUnit.setBranchSelected(false);
				}
			});
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		}

		btnClearGraphicEffects.setEnabled(false);
		isFirstClick = true;

		// tracing内部设置的setSelfSelectedNodes是在后端进行的，需要将前端的参数也设置上
		List<SimpleTracingResultRecord> records = tracingResults.getSimpleTracingResultRecords();
		int recordsSize = records.size();
		String[] orignalSelfSelectedNode = sampleParameters.getUserOperatorRecoder().getSelfSelectedNodes();

		String[] newArr = new String[orignalSelfSelectedNode.length];
		int index = 0;
		for (int i = 0; i < orignalSelfSelectedNode.length; i++) {
			boolean isInGroup = false;
			for (int j = 0; j < recordsSize; j++) {
				String anObject = records.get(j).getTarget();
				if (orignalSelfSelectedNode[i].equals(anObject)) {
					isInGroup = true;
					break;
				}
			}
			if (!isInGroup) {
				newArr[index++] = orignalSelfSelectedNode[i];
			}
		}
		String[] finalArr = new String[index];
		for (int i = 0; i < finalArr.length; i++) {
			finalArr[i] = newArr[i];
		}

		// 要记得重新设置一下，因为重新new了数组，不是引用
		sampleParameters.getUserOperatorRecoder().setSelfSelectedNodes(finalArr);

		// 刷新控制面板
		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
	}

	@Override
	protected void highLightAllRecords() {
		GraphicsNode root = leftDataOperationPanel2dot0.getCurrentPhylogeneticTreePanel().getRootNode();
		if (isFirstClick) {
			EvolNodeUtil.recursiveIterateTreeIF(root, node -> {
				TreeDrawUnit drawUnit = node.getDrawUnit();
				drawUnit.setbStrokeSize(1f);
				drawUnit.setCircleRadius(1);
			});

			isFirstClick = false;
		}

		// 检查当前树上是否有所有target节点
		List<SimpleTracingResultRecord> records = tracingResults.getSimpleTracingResultRecords();
		int size = records.size();

		Map<CGBID, Boolean> targetsContained = new HashMap<CGBID, Boolean>();
		for (int i = 0; i < size; i++) {
			SimpleTracingResultRecord tracingResultRecord = records.get(i);
			CGBID targetNodeID = CGBID.build(tracingResultRecord.getTarget());
			targetsContained.put(targetNodeID, false);
		}

		EvolNodeUtil.recursiveIterateTreeIF(root, node -> {
			targetsContained.replace(node.getCGBIDInstance(), true);
		});

		List<CGBID> notFoundTarget = new ArrayList<CGBID>();
		for (Map.Entry<CGBID, Boolean> entry : targetsContained.entrySet()) {
			if (!entry.getValue()) {

				notFoundTarget.add(entry.getKey());
			}
		}

		if (notFoundTarget.size() != 0) {
			showNotFoundTargetDialog(notFoundTarget);
		}

		// 进行高亮
		HighlightProperties highlightProperties = controller.getTreeLayoutProperties().getHighlightProperties();
		Map<CGBID, Color> nodes2highlight = highlightProperties.getNodes2highlight();
		nodes2highlight.clear();
		for (int i = 0; i < size; i++) {
			SimpleTracingResultRecord tracingResultRecord = records.get(i);
			CGBID targetNodeID = CGBID.build(tracingResultRecord.getTarget());
			ColorIcon icon = (ColorIcon) mapOfJbutton.get(i).getIcon();
			nodes2highlight.put(targetNodeID, icon.getColor());
		}

		btnClearGraphicEffects.setEnabled(!nodes2highlight.isEmpty());

		controller.reCalculateTreeLayoutAndRefreshViewPort();

		// tracing内部设置的setSelfSelectedNodes是在后端进行的，需要将前端的参数也设置上
		String[] orignalSelfSelectedNode = sampleParameters.getUserOperatorRecoder().getSelfSelectedNodes();

		String[] selfSelectedNodesPlusTracingTarget;
		int orignalSelfSelectedNodeArrayLength = 0;
		if (orignalSelfSelectedNode != null) {
			orignalSelfSelectedNodeArrayLength = orignalSelfSelectedNode.length;
			selfSelectedNodesPlusTracingTarget = new String[orignalSelfSelectedNodeArrayLength + records.size()];
		} else {
			selfSelectedNodesPlusTracingTarget = new String[records.size()];
		}
		for (int i = 0; i < orignalSelfSelectedNodeArrayLength; i++) {
			selfSelectedNodesPlusTracingTarget[i] = orignalSelfSelectedNode[i];
		}
		for (int i = 0; i < records.size(); i++) {
			selfSelectedNodesPlusTracingTarget[orignalSelfSelectedNodeArrayLength + i] = records.get(i).getTarget();
		}

//		//新数组去重
//	    Set<String> set = new HashSet<>();
//	    for (String str : selfSelectedNodesPlusTracingTarget) {
//	        set.add(str);
//	    }
//	    String[] newArr = new String[set.size()];
//	    int i = 0;
//	    for (String str : set) {
//	        newArr[i++] = str;
//	    }
//	    selfSelectedNodesPlusTracingTarget=newArr;

		// 要记得重新设置一下，因为重新new了数组，不是引用
		sampleParameters.getUserOperatorRecoder().setSelfSelectedNodes(selfSelectedNodesPlusTracingTarget);

		// 刷新控制面板
		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
	}

	/**
	 * 展示树上没有找到目标节点的提示dialog
	 * 
	 * @title showNotFoundTargetDialog
	 * @createdDate 2023-04-13 11:54
	 * @lastModifiedDate 2023-04-13 11:54
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param notFoundTarget
	 * @return void
	 */
	private void showNotFoundTargetDialog(List<CGBID> notFoundTarget) {
		StringBuilder s = new StringBuilder();
		s.append("<html><body>").append("Target ");

		for (CGBID id : notFoundTarget) {
			s.append(id.toString()).append(",");
		}
		s.deleteCharAt(s.length() - 1);
		s.append(" is/are not found in the current evolutionary tree.").append(" <br> ")
				.append("It is likely that the current tree has been changed since the lineage tracing was performed.")
				.append(" <br> ")
				.append("You can switch back to the original tree. Or a new lineage tracing can be re-performed based on the current tree.");
		SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Warning", s.toString());
	}

	@Override
	protected void exportTable() {
		EGPSFileChooser egpsFileChooser = new EGPSFileChooser(this.getClass());
		FileNameExtensionFilter filter = new FileNameExtensionFilter("Tab-separated values(.tsv)", "tsv");
		egpsFileChooser.setFileFilter(filter);

		int showSaveDialog = egpsFileChooser.showSaveDialog(SarsCov2MainFrame.getInstance());

		if (showSaveDialog == EGPSFileChooser.APPROVE_OPTION) {
			File selectedFile = egpsFileChooser.getSelectedFile();
			String fname = egpsFileChooser.getName(selectedFile); // 从文件名输入框中获取文件名
			// 假如用户填写的文件名不带我们制定的后缀名，那么我们给它添上后缀
			if (fname.indexOf(".tsv") == -1) {
				selectedFile = new File(egpsFileChooser.getCurrentDirectory(), fname + ".tsv");
			}

			List<SimpleTracingResultRecord> records = tracingResults.getSimpleTracingResultRecords();

			DecimalFormat df = new DecimalFormat("#.######");
			int size = records.size();

			final String comma = "\t";
			StringBuilder sBuilder = new StringBuilder();
			sBuilder.append(COL_NAME_QUERY).append(comma).append(COL_NAME_TARGET).append(comma)
					.append(COL_NAME_SIMILARITY).append(comma).append(COL_NAME_MISMATCH).append(comma)
					.append(COL_NAME_DIFFERENCE);
			sBuilder.append("\n");

			for (int i = 0; i < size; i++) {
				SimpleTracingResultRecord iRecord = records.get(i);
				sBuilder.append(iRecord.getQuery()).append(comma);
				sBuilder.append(iRecord.getTarget()).append(comma);
				sBuilder.append(df.format(iRecord.getSimilarity())).append(comma);
				sBuilder.append(iRecord.getMismatch()).append(comma);
				sBuilder.append(iRecord.getDifferences());
				sBuilder.append("\n");
			}

			try {
				FileUtils.writeStringToFile(selectedFile, sBuilder.toString());
				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Information", "Output successfully");
			} catch (IOException e1) {
				e1.printStackTrace();
			}
		}
	}

}
