package egps.module.ncov.gui.tracing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

import org.apache.commons.io.FileUtils;

import com.jidesoft.utils.SwingWorker;

import egps.SarsCov2Icons;
import egps.common.gui.dialog.EGPSFileChooser;
import egps.common.gui.dialog.SwingDialog;
import egps.common.util.EGPSShellIcons;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.analysis.tracing.TracingProcedureFastaEnCapsulator;
import egps.module.ncov.analysis.tracing.TracingProcedureResuls;
import egps.module.ncov.analysis.tracing.TracingProcedureRunner;
import egps.module.ncov.analysis.tracing.TracingResultRecord;
import egps.module.ncov.gui.ITabChanged;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.HighlightProperties;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.util.ToolTipComboBoxRenderer;
import egps.module.ncov.util.gui.JTextFieldTransferHandler;
import egps.plugin.unified.SarsCov2MainFrame;

public class SequenceTraceabilityGUI extends JPanel implements ITabChanged {
	private static final long serialVersionUID = -716983776700046891L;

	protected SarsCov2ViewerController controller;

	protected JTextField textField;
	protected JTable table;
	protected DefaultTableModel dataModel;

	protected JProgressBar progressBar;
	protected JButton btnAnalysis;

	protected JButton btnClearGraphicEffects;

	private TracingProcedureFastaEnCapsulator tracingRunner;
	private TracingProcedureResuls tracingProcedureResuls;
	protected JSpinner spinner;
	protected JComboBox<String> ambiguousNuclComboBox;

	protected boolean isFirstClick = true;

	protected JButton exportTableButton;
	protected Map<Integer, JButton> mapOfJbutton = new HashMap<>();

	protected JButton highlightButton;

	protected final String COL_NAME_QUERY = "Query";
	protected final String COL_NAME_TARGET = "Target";
	protected final String COL_NAME_SIMILARITY = "Similarity";
	protected final String COL_NAME_MISMATCH = "Mismatch";
	protected final String COL_NAME_DIFFERENCE = "Difference [target position query]";
	protected final String COL_NAME_COLOR = "Color";
	protected JLabel lbl_ambiguousNucl;
	Font globalFont = SarsCov2ViewerController.getGlobalFont();

	/**
	 * Create the panel.
	 *
	 * @param controller
	 * @param mutationHeader
	 */
	public SequenceTraceabilityGUI(SarsCov2ViewerController controller) {
		setBorder(new EmptyBorder(15, 15, 0, 5));
		setLayout(new BorderLayout(0, 10));

		// 恢复注释就可以在 WindowBuilder里面调整了
//		 action4tabChanged();

		this.controller = controller;
	}

	protected int getNumberOfRecords2keep() {
		Object value = spinner.getValue();
		return (int) value;
	}

	protected int getAmbiguousNucletideStrategy() {
		return ambiguousNuclComboBox.getSelectedIndex();
	}


	protected String getFormatStatementTooltipText() {
		StringBuilder sBuilder = new StringBuilder();
		sBuilder.append("<html><body>");
		List<String> tooltipContents = getTooltipContents();
		for (String string : tooltipContents) {
			sBuilder.append(string).append("<br>");
		}
		sBuilder.append("</html></body>");

		return sBuilder.toString();
	}

	/**
	 * 
	 * 点击Tracing结果表后对单条记录进行高亮或者取消高亮
	 * 
	 * @title actionsForLeftClick
	 * @lastModifiedDate 2023-04-12 15:10
	 * @since 1.7
	 * 
	 * @param indexInJtable
	 * @return void
	 */
	protected void actionsForLeftClick(int indexInJtable) {

		TracingResultRecord resultRecord = tracingProcedureResuls.getRecords().get(indexInJtable);
		CGBID queryNodeId = resultRecord.getTargetNodeID();
		HighlightProperties highlightProperties = controller.getTreeLayoutProperties().getHighlightProperties();

		Map<CGBID, Color> nodes2highlight = highlightProperties.getNodes2highlight();
		if (nodes2highlight.containsKey(queryNodeId)) {
			nodes2highlight.remove(queryNodeId);

			TreeOperationUtil.recursiveIterateTreeIF(controller.getTreeLayoutProperties().getRoot(), node -> {
				if (node.getCGBIDInstance().equals(queryNodeId)) {
					node.getDrawUnit().setNodeSelected(false);
				}
			});
		} else {

			JButton jButton = mapOfJbutton.get(indexInJtable);
			ColorIcon icon = (ColorIcon) jButton.getIcon();
			// System.out.println("Color is "+ icon.getColor());

			nodes2highlight.put(queryNodeId, icon.getColor());
		}

		btnClearGraphicEffects.setEnabled(!nodes2highlight.isEmpty());

		controller.reCalculateTreeLayoutAndRefreshViewPort();

	}

	protected void doAnimation(boolean isStart) {
		if (isStart) {
			setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
			progressBar.setIndeterminate(true);
		} else {
			setCursor(Cursor.getDefaultCursor());
			progressBar.setIndeterminate(false);
		}
	}

	/**
	 * 
	 * 点击Tracing按钮后，实际进行Tracing运算调用的方法
	 * 
	 * @title addListenerForAnalysisButton
	 * @lastModifiedDate 2023-04-12 15:13
	 * @author
	 * @since 1.7
	 * 
	 * @return void
	 */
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

				SwingWorker<TracingProcedureResuls, Object> worker = new SwingWorker<TracingProcedureResuls, Object>() {

					@Override
					protected TracingProcedureResuls doInBackground() throws Exception {
						doAnimation(true);

						File file = new File(textField.getText());

						TracingProcedureResuls runTracingProcedure = null;

						try {

							TracingProcedureFastaEnCapsulator tracingRunner = getTracingRunner();
							GraphicsNode currentRoot = controller.getTreeLayoutProperties().getRoot();
							runTracingProcedure = tracingRunner.runTracingProcedure(file, currentRoot,
									getNumberOfRecords2keep());

						} catch (Exception e2) {
							e2.printStackTrace();
							SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Running error",
									e2.getMessage());
							runTracingProcedure = new TracingProcedureResuls();
						}

						return runTracingProcedure;
					}

					@Override
					protected void done() {

						try {
							tracingProcedureResuls = get();

							List<TracingResultRecord> records = tracingProcedureResuls.getRecords();

							DecimalFormat df = new DecimalFormat("#.######");

							dataModel.setRowCount(0);

							int size = records.size();

							for (int i = 0; i < size; i++) {
								TracingResultRecord resultRecord = records.get(i);
								// "Query", "Target", "Similarity", "Mismatch", "Mutation"
								String[] rowData = new String[] { resultRecord.getQuery(), resultRecord.getTarget(),
										df.format(resultRecord.getSimilarity()), resultRecord.getMismatch() + "",
										resultRecord.getMutation() };

								dataModel.addRow(rowData);
							}

							exportTableButton.setEnabled(true);
							highlightButton.setEnabled(true);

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

	protected List<String> getTooltipContents() {
		List<String> ret = new ArrayList<String>();
		ret.add("The lineage tracing find leafs and internal nodes closest to query genomes.");
		ret.add("The input file must be in FASTA format. It is recommended to use aligned genomes");
		ret.add("and please ensure NC_045512 as the reference sequence of SARS-CoV-2. If the file ");
		ret.add("is not aligned, it will be aligned with NC_045512 and more waiting time is needed.");

		return ret;
	}

	@Override
	public void action4tabChanged() {
		if (table != null) {
			return;
		}

		generateTraceParameterPanel();

		table = new JTable();
		dataModel = new DefaultTableModel(null, new Object[] { COL_NAME_QUERY, COL_NAME_TARGET, COL_NAME_SIMILARITY,
				COL_NAME_MISMATCH, COL_NAME_DIFFERENCE, COL_NAME_COLOR });

		table.setModel(dataModel);
		table.setFont(globalFont);

		JScrollPane previewPanelScrollPane = new JScrollPane();
		TitledBorder titledBorder2 = BorderFactory.createTitledBorder("Trace results: ");
		titledBorder2.setTitleFont(globalFont.deriveFont(Font.BOLD));
		previewPanelScrollPane.setBorder(titledBorder2);

		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		table.setFont(globalFont);
		JTableHeader tableHeader = table.getTableHeader();
		tableHeader.setFont(globalFont.deriveFont(Font.BOLD));
		tableHeader.setOpaque(false);
		tableHeader.setBackground(new Color(32, 136, 203));
		tableHeader.setForeground(new Color(255, 255, 255));
		table.setRowHeight(20);
		previewPanelScrollPane.setViewportView(table);

		// table.setAutoResizeMode(JTable.AUTO_RESIZE_NEXT_COLUMN);
		TableColumnModel columnModel = table.getColumnModel();

		int columnCount = columnModel.getColumnCount();

		// "Query", "Target", "Similarity", "Mismatch", "Difference [query position
		// target]","Color"
		for (int i = 0; i < columnCount; i++) {
			int preferWidth = 500;
			if (i == 2 || i == 3) {
				preferWidth = 100;
			}

			if (i == 4) {
				preferWidth = 600;
			}

			if (i == 5) {
				preferWidth = 100;
			}
			// System.out.println(preferWidth);
			TableColumn column = columnModel.getColumn(i);
			column.setPreferredWidth(preferWidth);

			if (i == 5) {
				MyRender buttonRender = new MyRender(mapOfJbutton);
				column.setCellEditor(buttonRender);
				column.setCellRenderer(buttonRender);
			}
		}

		Color blue = new Color(0, 0, 255, 50);
		Color red = new Color(255, 0, 0, 50);
		table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
			private static final long serialVersionUID = 8405857562914258863L;

			@Override
			public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
					boolean hasFocus, int row, int column) {
				Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

				int qvZhen = row / getNumberOfRecords2keep();
				int zeroOrOne = qvZhen % 2;
				c.setBackground(zeroOrOne == 0 ? blue : red);
				return c;
			}
		});
		table.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {

				if (isFirstClick) {

					TreeOperationUtil.recursiveIterateTreeIF(controller.getTreeLayoutProperties().getRoot(), node -> {
						TreeDrawUnit drawUnit = node.getDrawUnit();
						drawUnit.setbStrokeSize(1f);
						drawUnit.setCircleRadius(1);
					});

					isFirstClick = false;
				}
				// actionsForLeftClick(1);
				// 获取被点击的行
				int row = table.getSelectedRow();
				// 获取点击行的内容
//				        DefaultTableModel dtm = (DefaultTableModel) table.getModel();        
//				        String value = (String) dtm.getValueAt(row, 0);         
//				        JOptionPane.showMessageDialog(null, value, "系统信息",           
//				        		JOptionPane.INFORMATION_MESSAGE); 
				actionsForLeftClick(row);

			}
		});

		add(previewPanelScrollPane, BorderLayout.CENTER);

		progressBar = new JProgressBar();
		add(progressBar, BorderLayout.SOUTH);

	}

	protected void generateTraceParameterPanel() {
		JPanel jPanel = new JPanel();
		GridBagLayout gbl_jPanel = new GridBagLayout();
		gbl_jPanel.columnWidths = new int[] { 0, 0, 30, 0, 0, 0, 80, 18, 87, 0 };
		gbl_jPanel.rowHeights = new int[] { 27, 0, 0 };
		gbl_jPanel.columnWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		gbl_jPanel.rowWeights = new double[] { 0.0, 0.0, Double.MIN_VALUE };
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
		gbc_textField.gridwidth = 6;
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
		gbc_btnLoad.insets = new Insets(0, 0, 5, 0);
		gbc_btnLoad.gridx = 8;
		gbc_btnLoad.gridy = 0;
		jPanel.add(btnLoad, gbc_btnLoad);

		btnAnalysis = new JButton("Trace");
		btnAnalysis.setFont(globalFont);
		addListenerForAnalysisButton();

		highlightButton = new JButton("Highligt all");
		highlightButton.setEnabled(false);
		highlightButton.setFont(globalFont);
		GridBagConstraints gbc_btnHighlightButton = new GridBagConstraints();
		gbc_btnHighlightButton.anchor = GridBagConstraints.WEST;
		gbc_btnHighlightButton.gridwidth = 2;
		gbc_btnHighlightButton.insets = new Insets(0, 0, 0, 5);
		gbc_btnHighlightButton.gridx = 0;
		gbc_btnHighlightButton.gridy = 1;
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
		gbc_btnClearGraphicEffects.anchor = GridBagConstraints.WEST;
		gbc_btnClearGraphicEffects.gridwidth = 1;
		gbc_btnClearGraphicEffects.insets = new Insets(0, 0, 0, 5);
		gbc_btnClearGraphicEffects.gridx = 2;
		gbc_btnClearGraphicEffects.gridy = 1;
		jPanel.add(btnClearGraphicEffects, gbc_btnClearGraphicEffects);

		exportTableButton = new JButton("Export table");
		exportTableButton.setFont(globalFont);
		GridBagConstraints gbc_ExportTableButton = new GridBagConstraints();
		gbc_ExportTableButton.anchor = GridBagConstraints.WEST;
		gbc_ExportTableButton.insets = new Insets(0, 0, 0, 5);
		gbc_ExportTableButton.gridx = 3;
		gbc_ExportTableButton.gridy = 1;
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
		gbc_lbl_ambiguousNucl.anchor = GridBagConstraints.EAST;
		gbc_lbl_ambiguousNucl.gridx = 4;
		gbc_lbl_ambiguousNucl.gridy = 1;
		jPanel.add(lbl_ambiguousNucl, gbc_lbl_ambiguousNucl);
		ambiguousNuclComboBox = new JComboBox<>(vector);

//		ambiguousNuclComboBox.setToolTipText(
//				"0 considers that A difference such as N->G, R->A does not count as a mutation. 1 asserts mutation in the strictest way, that is, the examples in 0 are also mutations. 2 That is to say, the elimination of the site containing the ambiguous base is equivalent to the actual effect of considering the site to be in the same state as the reference genome");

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
		gbc_jComboBox.insets = new Insets(0, 0, 0, 15);
		gbc_jComboBox.gridx = 5;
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
		gbc_lblNewLabel.gridx = 6;
		gbc_lblNewLabel.gridy = 1;
		jPanel.add(lblNewLabel, gbc_lblNewLabel);
		lblNewLabel.setFont(globalFont);

		spinner = new JSpinner();
		spinner.setModel(new SpinnerNumberModel(10, 1, 100, 1));
		spinner.setFont(globalFont);
		GridBagConstraints gbc_spinner = new GridBagConstraints();
		gbc_spinner.fill = GridBagConstraints.HORIZONTAL;
		gbc_spinner.insets = new Insets(0, 0, 0, 5);
		gbc_spinner.gridx = 7;
		gbc_spinner.gridy = 1;
		jPanel.add(spinner, gbc_spinner);

		btnAnalysis.setFont(globalFont);
		GridBagConstraints gbc_btnAnalysis = new GridBagConstraints();
		gbc_btnAnalysis.fill = GridBagConstraints.HORIZONTAL;
		gbc_btnAnalysis.anchor = GridBagConstraints.WEST;
		gbc_btnAnalysis.gridx = 8;
		gbc_btnAnalysis.gridy = 1;
		jPanel.add(btnAnalysis, gbc_btnAnalysis);
	}

	/**
	 * 将Tracing结果导出保存为tsv文件
	 * 
	 * @title exportTable
	 * @createdDate 2023-04-12 15:05
	 * @lastModifiedDate 2023-04-12 15:05
	 * @author ydl，yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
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

			List<TracingResultRecord> records = tracingProcedureResuls.getRecords();

			DecimalFormat df = new DecimalFormat("#.######");
			int size = records.size();

			final String comma = "\t";
			StringBuilder sBuilder = new StringBuilder();
			sBuilder.append(COL_NAME_QUERY).append(comma).append(COL_NAME_TARGET).append(comma)
					.append(COL_NAME_SIMILARITY).append(comma).append(COL_NAME_MISMATCH).append(comma)
					.append(COL_NAME_DIFFERENCE);
			sBuilder.append("\n");

			for (int i = 0; i < size; i++) {
				TracingResultRecord iRecord = records.get(i);
				sBuilder.append(iRecord.getQuery()).append(comma);
				sBuilder.append(iRecord.getTarget()).append(comma);
				sBuilder.append(df.format(iRecord.getSimilarity())).append(comma);
				sBuilder.append(iRecord.getMismatch()).append(comma);
				sBuilder.append(iRecord.getMutation());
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

	/**
	 * 清除所有Tracing结果的highlight
	 * 
	 * @title clearGraphicEffects
	 * @createdDate
	 * @lastModifiedDate 2023-04-12 14:18
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected void clearGraphicEffects() {

		TreeOperationUtil.recursiveIterateTreeIF(controller.getTreeLayoutProperties().getRoot(), node -> {
			TreeDrawUnit drawUnit = node.getDrawUnit();
			drawUnit.setbStrokeSize(1.6f);
			drawUnit.setCircleRadius(4);
		});

		HighlightProperties highlightProperties = controller.getTreeLayoutProperties().getHighlightProperties();
		Map<CGBID, Color> nodes2highlight = highlightProperties.getNodes2highlight();
		if (!nodes2highlight.isEmpty()) {
			nodes2highlight.clear();

			TreeOperationUtil.recursiveIterateTreeIF(controller.getTreeLayoutProperties().getRoot(), node -> {
				TreeDrawUnit drawUnit = node.getDrawUnit();
				if (drawUnit.isNodeSelected()) {
					drawUnit.setNodeSelected(false);
				}
			});
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		}

		btnClearGraphicEffects.setEnabled(false);
		isFirstClick = true;
	}

	/**
	 * 
	 * 点击HighLight按钮后触发的事件
	 * 
	 * @title highLightAllRecords
	 * @createdDate
	 * @lastModifiedDate 2023-04-05 22:37
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected void highLightAllRecords() {
		if (isFirstClick) {

			TreeOperationUtil.recursiveIterateTreeIF(controller.getTreeLayoutProperties().getRoot(), node -> {
				TreeDrawUnit drawUnit = node.getDrawUnit();
				drawUnit.setbStrokeSize(1f);
				drawUnit.setCircleRadius(1);
			});

			isFirstClick = false;
		}

		HighlightProperties highlightProperties = controller.getTreeLayoutProperties().getHighlightProperties();
		Map<CGBID, Color> nodes2highlight = highlightProperties.getNodes2highlight();
		nodes2highlight.clear();

		List<TracingResultRecord> records = tracingProcedureResuls.getRecords();

		int size = records.size();
		for (int i = 0; i < size; i++) {
			TracingResultRecord tracingResultRecord = records.get(i);
			CGBID targetNodeID = tracingResultRecord.getTargetNodeID();
			ColorIcon icon = (ColorIcon) mapOfJbutton.get(i).getIcon();

			nodes2highlight.put(targetNodeID, icon.getColor());
		}

		btnClearGraphicEffects.setEnabled(!nodes2highlight.isEmpty());

		controller.reCalculateTreeLayoutAndRefreshViewPort();
	}

	public TracingProcedureFastaEnCapsulator getTracingRunner() {
		if (tracingRunner == null) {
			TracingProcedureRunner tracingProcedureRunner = new TracingProcedureRunner(
					controller.getNodeID2ListOfStateAfterMutations());
			tracingProcedureRunner.setConstrainedLocation(controller.getConstrainedFromLocation(),
					controller.getConstrainedToLocation());
			tracingRunner = new TracingProcedureFastaEnCapsulator(tracingProcedureRunner);
		}
		return tracingRunner;
	}

}
