package egps.module.ncov.gui.nonneutralevo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;

import org.apache.commons.io.FileUtils;

import egps.common.gui.dialog.EGPSFileChooser;
import egps.common.gui.dialog.SwingDialog;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.nonneutralevo.AccelerateSampleCalculator;
import egps.module.ncov.calculator.nonneutralevo.AccelerateSampleRecord;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.SarsCov2MainFrame;

/**
 * 统计累计突变来看加速进化的面板
 * 
 * @title AccumulatedMutationPanel
 * @createdDate 2021-01-04 19:32
 * @lastModifiedDate 2021-01-04 19:32
 * @author yjn
 * @since 1.7
 * 
 */
public class AccumulatedMutationPanel extends JPanel {
	private JTable table;
	private DefaultTableModel dataModel;
	private List<AccelerateSampleRecord> recordList;
	private Font globalFont;
	private AccelerateSampleCalculator aAmutAccelerateSampleCalculator;
	private SarsCov2ViewerController controller;
	private static final DateTimeFormatter sdf = DateTimeFormatter.ofPattern("yy/MM/dd");
	DecimalFormat df1 = new DecimalFormat("0.####E0");
	DecimalFormat df2 = new DecimalFormat("0.####");

	int addRegionStart = 100;
	int addRegionEnd = 29800;

	/**
	 * 构造函数
	 * 
	 * @title AccumulatedMutationPanel
	 * @createdDate 2021-01-04 19:35
	 * @lastModifiedDate 2021-01-04 19:35
	 * @author yjn
	 * @throws IOException
	 * @since 1.7
	 * 
	 */
	public AccumulatedMutationPanel(SarsCov2ViewerController controller) throws IOException {
		globalFont = SarsCov2ViewerController.getGlobalFont();
		this.controller = controller;
		aAmutAccelerateSampleCalculator = new AccelerateSampleCalculator(controller);
		setLayout(new BorderLayout());
		Border border = BorderFactory.createBevelBorder(1); // 新建Border实例
		Border border1 = BorderFactory.createTitledBorder(border, "To detect the acceleratd evolutionary rate",
				TitledBorder.LEFT, TitledBorder.TOP, globalFont.deriveFont(15), Color.black);
		setBorder(border1);

		recordList = new ArrayList<AccelerateSampleRecord>();

		// 获取表格
		JTable jtable = getAccumulatedMutationTable();
		JScrollPane accumulatedMutationTablescrollPane = new JScrollPane(jtable);

		// 表格外的border设置
		TitledBorder titledBorder = BorderFactory.createTitledBorder("");
		titledBorder.setTitleFont(globalFont.deriveFont(Font.BOLD));
		accumulatedMutationTablescrollPane.setBorder(titledBorder);
		add(accumulatedMutationTablescrollPane, BorderLayout.CENTER);

		// 按钮面板
		JPanel buttonPanel = new JPanel();
		buttonPanel.setBorder(new CompoundBorder());
		add(buttonPanel, BorderLayout.NORTH);
		GridBagLayout gbl_buttonPanel = new GridBagLayout();
		gbl_buttonPanel.columnWidths = new int[] { 420, 77, 80, 142, 80, 0 };
		gbl_buttonPanel.rowHeights = new int[] { 0, 0, 0 };
		gbl_buttonPanel.columnWeights = new double[] { 1.0, 0.0, 0.0, 0.0, 1.0, 0.0 };
		gbl_buttonPanel.rowWeights = new double[] { 0.0, 0.0, Double.MIN_VALUE };
		buttonPanel.setLayout(gbl_buttonPanel);

		add(buttonPanel, BorderLayout.NORTH);

		JLabel regionLabel = new JLabel("Region");
		regionLabel.setFont(globalFont);
		GridBagConstraints gbc_regionLabel = new GridBagConstraints();
		gbc_regionLabel.fill = GridBagConstraints.HORIZONTAL;
		gbc_regionLabel.insets = new Insets(0, 0, 5, 5);
		gbc_regionLabel.gridx = 1;
		gbc_regionLabel.gridy = 0;
		buttonPanel.add(regionLabel, gbc_regionLabel);

		JComboBox RegioncomboBox = new JComboBox();
		RegioncomboBox.setModel(new DefaultComboBoxModel(new String[] { "ORF1ab", "S", "ORF3a", "E", "M", "ORF6",
				"ORF7a", "ORF7b", "ORF8", "N", "ORF10", "Global" }));
		RegioncomboBox.setFont(globalFont);
		GridBagConstraints gbc_RegioncomboBox = new GridBagConstraints();
		gbc_RegioncomboBox.insets = new Insets(0, 0, 5, 5);
		gbc_RegioncomboBox.fill = GridBagConstraints.HORIZONTAL;
		gbc_RegioncomboBox.gridx = 2;
		gbc_RegioncomboBox.gridy = 0;
		buttonPanel.add(RegioncomboBox, gbc_RegioncomboBox);

		JLabel lastingTimeLabel = new JLabel("p-value threshold");
		lastingTimeLabel.setFont(globalFont);
		GridBagConstraints gbc_lastingTimeLabel = new GridBagConstraints();
		gbc_lastingTimeLabel.anchor = GridBagConstraints.EAST;
		gbc_lastingTimeLabel.insets = new Insets(0, 0, 5, 5);
		gbc_lastingTimeLabel.gridx = 3;
		gbc_lastingTimeLabel.gridy = 0;
		buttonPanel.add(lastingTimeLabel, gbc_lastingTimeLabel);

		JComboBox pThresholdComboBox = new JComboBox();
		pThresholdComboBox.setModel(new DefaultComboBoxModel(new String[] {"0.05", "0.01", "0.1", "0.5", "0.8"}));
		pThresholdComboBox.setFont(globalFont);
		GridBagConstraints gbc_pThresholdComboBox = new GridBagConstraints();
		gbc_pThresholdComboBox.insets = new Insets(0, 0, 5, 5);
		gbc_pThresholdComboBox.fill = GridBagConstraints.HORIZONTAL;
		gbc_pThresholdComboBox.gridx = 4;
		gbc_pThresholdComboBox.gridy = 0;
		buttonPanel.add(pThresholdComboBox, gbc_pThresholdComboBox);

		JButton calculateButton = new JButton("Calculate");
		calculateButton.setFont(globalFont);
		GridBagConstraints gbc_calculateButton = new GridBagConstraints();
		gbc_calculateButton.insets = new Insets(0, 0, 5, 0);
		gbc_calculateButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_calculateButton.gridx = 5;
		gbc_calculateButton.gridy = 0;
		buttonPanel.add(calculateButton, gbc_calculateButton);
		calculateButton.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				new Thread(new Runnable() {

					@Override
					public void run() {

						SarsCov2MainFrame.getInstance().glassPaneStart();
						for (int i = dataModel.getRowCount() - 1; i >= 0; i--) {
							dataModel.removeRow(i);
						}

//						recordList = aAmutAccelerateSampleCalculator.countAAmutAccelerateSample((int)timeLengthspinner.getValue(),
//								controller.getTreeLayoutProperties().getRoot(),
//								RegioncomboBox.getSelectedItem().toString());

						// 基于枝的检测方法
						recordList = aAmutAccelerateSampleCalculator.detectAccelerateBranch(10,
								controller.getTreeLayoutProperties().getRoot(),
								RegioncomboBox.getSelectedItem().toString());

//						recordList = aAmutAccelerateSampleCalculator.detectAccelerateBranchWithAAmut(
//								10, controller.getTreeLayoutProperties().getRoot(),
//								RegioncomboBox.getSelectedItem().toString());

//						recordList = aAmutAccelerateSampleCalculator.countAAmutAccelerate4EachNode((int)timeLengthspinner.getValue(),
//								controller.getTreeLayoutProperties().getRoot(),
//								RegioncomboBox.getSelectedItem().toString());

						// 获取p的阈值
						try {
							double pThreshold = (double) df2.parse(pThresholdComboBox.getSelectedItem().toString());
							for (int i = 0; i < recordList.size(); i++) {

								AccelerateSampleRecord r = recordList.get(i);
								if (r.getAdjustP() < pThreshold) {
//									if (r.getpValue() < pThreshold) {
									if (r.getAdjustP() < 0.0001) {
										String[] rowData = new String[] { r.getNodeID() + "", r.getDaylength() + "",
												df1.format(r.getAdjustP()), r.getAccessionNum(),r.getNtMutNum()+"", r.getNtMutString(),
												sdf.format(r.getStartDate()),
												r.getDescendantNum() + "" };
										dataModel.addRow(rowData);
									} else {
										String[] rowData = new String[] { r.getNodeID() + "", r.getDaylength() + "",
												df2.format(r.getAdjustP()), r.getAccessionNum(), r.getNtMutNum()+"",r.getNtMutString(),
												sdf.format(r.getStartDate()),
												r.getDescendantNum() + "" };
										dataModel.addRow(rowData);
									}
								}
							}
						} catch (ParseException e) {
							SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Warning",
									"P-value threshold should be a number.");
							e.printStackTrace();
						}

						SarsCov2MainFrame.getInstance().glassPaneStop();
					}

				}).start();
			}

		});

		JButton markButton = new JButton("Mark all selected record in the tree");
		markButton.setFont(globalFont);
		GridBagConstraints gbc_markButton = new GridBagConstraints();
		gbc_markButton.insets = new Insets(0, 0, 0, 5);
		gbc_markButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_markButton.gridwidth = 2;
		gbc_markButton.gridx = 1;
		gbc_markButton.gridy = 1;
		buttonPanel.add(markButton, gbc_markButton);
//		markButton.addActionListener(new ActionListener() {
//
//			@Override
//			public void actionPerformed(ActionEvent e) {
//				int[] row = table.getSelectedRows();
//				for(int i=0;i<row.length;i++) {
//					row[i]=table.convertRowIndexToModel(row[i]);
//				}
//				List<String> accessionNum = new ArrayList<String>();
//				for (int i = 0; i < row.length; i++) {
//					accessionNum.add((String) dataModel.getValueAt(row[i], 1));
//				}
//				GraphicsNode root = controller.getOriginalRootNode();
//				TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
//					if (accessionNum.contains(node.getAccessionNumber())) {
//						node.getDrawUnit().setNodeSelected(true);
//					}
//				});
//				controller.reCalculateTreeLayoutAndRefreshViewPort();
//
//			}
//		});
//		
		markButton.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				int[] row = table.getSelectedRows();
				for (int i = 0; i < row.length; i++) {
					row[i] = table.convertRowIndexToModel(row[i]);
				}
				List<String> nodeID = new ArrayList<String>();
				for (int i = 0; i < row.length; i++) {
					nodeID.add((String) dataModel.getValueAt(row[i], 0));
				}
				GraphicsNode root = controller.getOriginalRootNode();
				TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
					if (!node.isOutgroup()) {
						if (nodeID.contains(node.getCGBID())) {
							TreeOperationUtil.recursiveIterateTreeIF(node, n -> {
								n.getDrawUnit().setNodeSelected(true);
							});
//						node.getDrawUnit().setNodeSelected(true);
						}
					}
				});
				controller.reCalculateTreeLayoutAndRefreshViewPort();

			}
		});

		JButton btnClearAllMarkers = new JButton("Clear all markers");
		btnClearAllMarkers.setFont(globalFont);
		GridBagConstraints gbc_btnClearAllMarkers = new GridBagConstraints();
		gbc_btnClearAllMarkers.gridwidth = 2;
		gbc_btnClearAllMarkers.fill = GridBagConstraints.BOTH;
		gbc_btnClearAllMarkers.insets = new Insets(0, 0, 0, 5);
		gbc_btnClearAllMarkers.gridx = 3;
		gbc_btnClearAllMarkers.gridy = 1;
		buttonPanel.add(btnClearAllMarkers, gbc_btnClearAllMarkers);
		btnClearAllMarkers.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				controller.clearSearchedNode();
			}
		});

		JButton exportTableButton = new JButton("Export table");
		exportTableButton.setFont(globalFont);
		GridBagConstraints gbc_exportTableButton = new GridBagConstraints();
		gbc_exportTableButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_exportTableButton.gridx = 5;
		gbc_exportTableButton.gridy = 1;
		buttonPanel.add(exportTableButton, gbc_exportTableButton);
		exportTableButton.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				EGPSFileChooser egpsFileChooser = new EGPSFileChooser(this.getClass());
				FileNameExtensionFilter filter = new FileNameExtensionFilter("Tab-separated values(.tsv)", "tsv");
				egpsFileChooser.setFileFilter(filter);
				int showOpenDialog = egpsFileChooser.showSaveDialog(SarsCov2MainFrame.getInstance());
				if (showOpenDialog == EGPSFileChooser.APPROVE_OPTION) {
					File selectedFile = egpsFileChooser.getSelectedFile();

					String fname = egpsFileChooser.getName(selectedFile); // 从文件名输入框中获取文件名
					// 假如用户填写的文件名不带我们制定的后缀名，那么我们给它添上后缀
					if (fname.indexOf(".tsv") == -1) {
						selectedFile = new File(egpsFileChooser.getCurrentDirectory(), fname + ".tsv");
					}

//					"Accelerated branch ID",  "Timelength" ,"FDR corrected P","Accession number", "Nt mutations",
//					"AA mutations","Start time","Descendant num"

					final String comma = "\t";
					StringBuilder sBuilder = new StringBuilder();
					sBuilder.append("CGB ID").append(comma);
					sBuilder.append("Timelength").append(comma);
					sBuilder.append("FDR corrected P").append(comma);
					sBuilder.append("Accession number").append(comma);
					sBuilder.append("Number of mutations").append(comma);
					sBuilder.append("Nt mutations").append(comma);
					
					sBuilder.append("Start time").append(comma);
					sBuilder.append("Descendant num");
					sBuilder.append("\n");
					try {
						double pThreshold = (double) df2.parse(pThresholdComboBox.getSelectedItem().toString());
						for (int i = 0; i < recordList.size(); i++) {
							AccelerateSampleRecord record = recordList.get(i);
							if (record.getAdjustP() < pThreshold) {
								sBuilder.append(record.getNodeID()).append(comma);
								sBuilder.append(record.getDaylength()).append(comma);
								if (record.getAdjustP() < 0.0001) {
									sBuilder.append(df1.format(record.getAdjustP())).append(comma);
								} else {
									sBuilder.append(df2.format(record.getAdjustP())).append(comma);
								}
								sBuilder.append(record.getAccessionNum()).append(comma);
								sBuilder.append(record.getNtMutNum()).append(comma);
								sBuilder.append(record.getNtMutString()).append(comma);
								
								sBuilder.append(sdf.format(record.getStartDate())).append(comma);
								sBuilder.append(record.getDescendantNum());
								sBuilder.append("\n");
							}
						}
					} catch (ParseException e2) {
						SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Warning",
								"P-value threshold should be a number.");
						e2.printStackTrace();
					}

					try {
						FileUtils.writeStringToFile(selectedFile, sBuilder.toString());
						SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Information",
								"Output successfully");
					} catch (IOException e1) {
						e1.printStackTrace();
					}

				}

			}
		});

	}

	private JTable getAccumulatedMutationTable() throws IOException {
		if (table == null) {
			table = new JTable();
			// 设置表格字体
			table.setFont(globalFont);
			// 设置数据模型
			dataModel = new DefaultTableModel(null, new Object[] { "CGB ID", "Time length", "FDR corr P",
					"Accession number", "Num of muts","Nt mutations",  "Start time", "Descendant num" });
			table.setModel(dataModel);
			dataModel.setRowCount(0);

			String[] toolTips = { "CGB ID", "Time length", "FDR corrected P", "Accession number","Number of mutations","Nt mutations",
					 "Start time", "Number of descendants" };

			// 设置表头格式
//			JTableHeader tableHeader = table.getTableHeader();
//			tableHeader.setFont(globalFont.deriveFont(Font.BOLD));
//			tableHeader.setOpaque(false);
//			tableHeader.setBackground(new Color(32, 136, 203));
//			tableHeader.setForeground(new Color(255, 255, 255));

			ToolTipHeader tooltipHeader = new ToolTipHeader(table.getColumnModel());
			tooltipHeader.setToolTipStrings(toolTips);
			tooltipHeader.setFont(globalFont.deriveFont(Font.BOLD));
			tooltipHeader.setOpaque(false);
			tooltipHeader.setBackground(new Color(32, 136, 203));
			tooltipHeader.setForeground(new Color(255, 255, 255));
			table.setTableHeader(tooltipHeader);

			// 设置按表头
			table.setAutoCreateRowSorter(true);
			TableRowSorter<DefaultTableModel> rowSorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
			rowSorter.setComparator(1, new Comparator<String>() {// 给数值列重设comparator

				@Override
				public int compare(String o1, String o2) {
					return Integer.parseInt(o1) - Integer.parseInt(o2);
				}

			});
			
			rowSorter.setComparator(4, new Comparator<String>() {// 给数值列重设comparator

				@Override
				public int compare(String o1, String o2) {
					return Integer.parseInt(o1) - Integer.parseInt(o2);
				}

			});

			rowSorter.setComparator(7, new Comparator<String>() {// 给数值列重设comparator

				@Override
				public int compare(String o1, String o2) {
					return Integer.parseInt(o1) - Integer.parseInt(o2);
				}

			});

			rowSorter.setComparator(2, new Comparator<String>() {// 给数值列重设comparator

				@Override
				public int compare(String o1, String o2) {
					int result = 0;
					try {
						double temp = df1.parse(o1).doubleValue() - df1.parse(o2).doubleValue();
						if (temp > 0) {
							result = 1;
						} else if (temp == 0) {
							result = 0;
						} else {
							result = -1;
						}

					} catch (ParseException e) {

						e.printStackTrace();
					}
					return result;
				}
			});

			// 设置表格行高
			table.setRowHeight(20);

//			"Accelerated branch ID",  "Timelength" ,"FDR corrected P","Accession number", "Nt mutations",
//			"AA mutations","Start time","Descendant num"

			TableColumn column = null;
			for (int i = 0; i < 8; i++) {
				column = table.getColumnModel().getColumn(i);
				if (i == 0)
					column.setPreferredWidth(70);
				if (i == 1)
					column.setPreferredWidth(10);
				if (i == 2)
					column.setPreferredWidth(30);
				if (i == 3)
					column.setPreferredWidth(30);
				if (i == 4)
					column.setPreferredWidth(10);
				if (i == 5)
					column.setPreferredWidth(100);
				if (i == 6)
					column.setPreferredWidth(30);
				if (i == 7)
					column.setPreferredWidth(10);
				

			}

		}

//		table.addMouseListener(new MouseAdapter() {
//			public void mouseClicked(MouseEvent e) {
//				int row = table.getSelectedRow();
//		row=table.convertRowIndexToModel(row);
//				String accessionNum = (String) dataModel.getValueAt(row, 1);
//				GraphicsNode root = controller.getOriginalRootNode();
//				TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
//					if (node.getAccessionNumber().equals(accessionNum)) {
//						node.getDrawUnit().setNodeSelected(true);
//					}
//				});
//				controller.reCalculateTreeLayoutAndRefreshViewPort();
//
//			}
//
//		});
//		

		table.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent e) {
				int row = table.getSelectedRow();
				row = table.convertRowIndexToModel(row);

				String nodeID = dataModel.getValueAt(row, 0).toString();
				GraphicsNode root = controller.getTreeLayoutProperties().getRoot();

				TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
					if (!node.isOutgroup()&node.getParentCount()!=0) {
						if (node.getCGBID().equals(nodeID)) {
							node.getDrawUnit().setNodeSelected(true);
//						node.getDrawUnit().setNodeSelected(true);
						}
					}
				});
				controller.reCalculateTreeLayoutAndRefreshViewPort();

			}

		});

		return table;

	}

}

/**
 * 
 * 为了让table的header可以显示tooltip重写的类
 * 
 * @title ToolTipHeader
 * @createdDate 2021-01-05 19:50
 * @lastModifiedDate 2021-01-05 19:50
 * @author yjn
 * @since 1.7
 *
 */
class ToolTipHeader extends JTableHeader {
	String[] toolTips;

	public ToolTipHeader(TableColumnModel model) {
		super(model);
	}

	public String getToolTipText(MouseEvent e) {
		int col = columnAtPoint(e.getPoint());
		int modelCol = getTable().convertColumnIndexToModel(col);
		String retStr;
		try {
			retStr = toolTips[modelCol];
		} catch (NullPointerException ex) {
			retStr = "";
		} catch (ArrayIndexOutOfBoundsException ex) {
			retStr = "";
		}
		if (retStr.length() < 1) {
			retStr = super.getToolTipText(e);
		}
		return retStr;
	}

	public void setToolTipStrings(String[] toolTips) {
		this.toolTips = toolTips;
	}
}
