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
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

import org.apache.commons.io.FileUtils;

import egps.common.gui.dialog.EGPSFileChooser;
import egps.common.gui.dialog.SwingDialog;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.nonneutralevo.CountLongTimeNoMutationSample;
import egps.module.ncov.calculator.nonneutralevo.LongTimeNoMutationRecord;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.SarsCov2MainFrame;

/**
 * 和冷冻相关的，突变速率减缓的面板
 * 
 * @title IceRelatedPanel
 * @createdDate 2020-12-14 10:06
 * @lastModifiedDate 2020-12-14 10:06
 * @author yjn
 * @since 1.7
 * 
 */
public class IceRelatedPanel extends JPanel {

	private JTable table;
	private DefaultTableModel dataModel;
	private List<LongTimeNoMutationRecord> recordList;
	private Font globalFont;
	private CountLongTimeNoMutationSample countLongTimeNoMutationSample;
	private SarsCov2ViewerController controller;
	private static final DateTimeFormatter sdf = DateTimeFormatter.ofPattern("yy/MM/dd");
	DecimalFormat df1 = new DecimalFormat("0.####E0");
	DecimalFormat df2 = new DecimalFormat("0.####");

	public IceRelatedPanel(SarsCov2ViewerController controller) throws IOException {
		globalFont = SarsCov2ViewerController.getGlobalFont();
		this.controller = controller;
		setLayout(new BorderLayout());
		Border border = BorderFactory.createBevelBorder(1); // 新建Border实例
		Border border1 = BorderFactory.createTitledBorder(border, "To detect the reduced evolutionary rate",
				TitledBorder.LEFT, TitledBorder.TOP, globalFont.deriveFont(15), Color.black);
		setBorder(border1);

		try {
			// 获取全局的突变速率，用于算p-value
			double mutationRate = (double) df1
					.parse(controller.getMutationRateValues().get(0).second);
			countLongTimeNoMutationSample = new CountLongTimeNoMutationSample(mutationRate);
		} catch (ParseException e2) {

			e2.printStackTrace();
		}

		recordList = new ArrayList<LongTimeNoMutationRecord>();

		// 获取表格
		JTable jtable = getIceRelatedSampleTable();
		JScrollPane noMutationTablescrollPane = new JScrollPane(jtable);

		// 表格外的border设置
		TitledBorder titledBorder = BorderFactory.createTitledBorder("");
		titledBorder.setTitleFont(globalFont.deriveFont(Font.BOLD));
		noMutationTablescrollPane.setBorder(titledBorder);
		add(noMutationTablescrollPane, BorderLayout.CENTER);

		// 按钮面板
		JPanel buttonPanel = new JPanel();
		buttonPanel.setBorder(new CompoundBorder());
		add(buttonPanel, BorderLayout.NORTH);
		GridBagLayout gbl_buttonPanel = new GridBagLayout();
		gbl_buttonPanel.columnWidths = new int[] { 420, 80, 30, 80, 80, 148, 0 };
		gbl_buttonPanel.rowHeights = new int[] { 0, 0, 0 };
		gbl_buttonPanel.columnWeights = new double[] { 1.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0 };
		gbl_buttonPanel.rowWeights = new double[] { 0.0, 0.0, Double.MIN_VALUE };
		buttonPanel.setLayout(gbl_buttonPanel);

		add(buttonPanel, BorderLayout.NORTH);

		JLabel lastingTimeLabel = new JLabel("Time length (days)");
		lastingTimeLabel.setFont(globalFont);
		GridBagConstraints gbc_lastingTimeLabel = new GridBagConstraints();
		gbc_lastingTimeLabel.insets = new Insets(0, 0, 5, 5);
		gbc_lastingTimeLabel.gridx = 3;
		gbc_lastingTimeLabel.gridy = 0;
		buttonPanel.add(lastingTimeLabel, gbc_lastingTimeLabel);

		JSpinner lastingTimespinner = new JSpinner();
		GridBagConstraints gbc_lastingTimespinner = new GridBagConstraints();
		gbc_lastingTimespinner.fill = GridBagConstraints.HORIZONTAL;
		gbc_lastingTimespinner.insets = new Insets(0, 0, 5, 5);
		gbc_lastingTimespinner.gridx = 4;
		gbc_lastingTimespinner.gridy = 0;
		buttonPanel.add(lastingTimespinner, gbc_lastingTimespinner);
		lastingTimespinner.setModel(new SpinnerNumberModel(100, 30, Integer.MAX_VALUE, 1));

		JButton calculateButton = new JButton("Calculate");
		calculateButton.setFont(globalFont);
		GridBagConstraints gbc_calculateButton = new GridBagConstraints();
		gbc_calculateButton.insets = new Insets(0, 0, 5, 5);
		gbc_calculateButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_calculateButton.gridx = 5;
		gbc_calculateButton.gridy = 0;
		buttonPanel.add(calculateButton, gbc_calculateButton);

		calculateButton.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				for (int i = dataModel.getRowCount() - 1; i >= 0; i--) {
					dataModel.removeRow(i);
				}
				recordList = countLongTimeNoMutationSample.countNoMutationSample(
						(Integer) lastingTimespinner.getValue(), controller.getTreeLayoutProperties().getRoot());
				for (LongTimeNoMutationRecord r : recordList) {
					if (r.getpValue() < 0.0001) {
						String[] rowData = new String[] { r.getIsolate(), r.getAccessionNum(), r.getCountryName(),
								r.getProvince(),
								"[ " + sdf.format(r.getStartDate()) + ", " + sdf.format(r.getSampleDate()) + " ]",
								r.getTime() + "", df1.format(r.getAdjustP()) };
						dataModel.addRow(rowData);
					} else {
						String[] rowData = new String[] { r.getIsolate(), r.getAccessionNum(), r.getCountryName(),
								r.getProvince(),
								"[ " + sdf.format(r.getStartDate()) + ", " + sdf.format(r.getSampleDate()) + " ]",
								r.getTime() + "", df2.format(r.getAdjustP()) };
						dataModel.addRow(rowData);
					}

				}
			}
		});

		JButton exportTableButton = new JButton("Export table");
		exportTableButton.setFont(globalFont);
		GridBagConstraints gbc_exportTableButton = new GridBagConstraints();
		gbc_exportTableButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_exportTableButton.insets = new Insets(0, 0, 5, 0);
		gbc_exportTableButton.gridx = 6;
		gbc_exportTableButton.gridy = 0;
		buttonPanel.add(exportTableButton, gbc_exportTableButton);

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

		JButton markButton = new JButton("Mark all selected record in the tree");
		markButton.setFont(globalFont);
		GridBagConstraints gbc_markButton = new GridBagConstraints();
		gbc_markButton.fill = GridBagConstraints.HORIZONTAL;
		gbc_markButton.gridwidth = 2;
		gbc_markButton.gridx = 5;
		gbc_markButton.gridy = 1;
		buttonPanel.add(markButton, gbc_markButton);
		markButton.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				int[] row = table.getSelectedRows();
				List<String> accessionNum = new ArrayList<String>();
				for (int i = 0; i < row.length; i++) {
					accessionNum.add((String) dataModel.getValueAt(row[i], 1));
				}
				GraphicsNode root = controller.getOriginalRootNode();
				TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
					if (accessionNum.contains(node.getAccessionNumber())) {
						node.getDrawUnit().setNodeSelected(true);
					}
				});
				controller.reCalculateTreeLayoutAndRefreshViewPort();

			}
		});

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

					final String comma = "\t";
					StringBuilder sBuilder = new StringBuilder();
					sBuilder.append("Isolate").append(comma);
					sBuilder.append("Accession number").append(comma);
					sBuilder.append("Country/region").append(comma);
					sBuilder.append("Province").append(comma);
					sBuilder.append("No mutation[Start, Collection date]").append(comma);
					sBuilder.append("Time length").append(comma);
					sBuilder.append("FDR corr P").append(comma);
					sBuilder.append("\n");
					for (int i = 0; i < recordList.size(); i++) {

						LongTimeNoMutationRecord iRecord = recordList.get(i);
						sBuilder.append(iRecord.getIsolate()).append(comma);
						sBuilder.append(iRecord.getAccessionNum()).append(comma);
						sBuilder.append(iRecord.getCountryName()).append(comma);
						sBuilder.append(iRecord.getProvince()).append(comma);
						sBuilder.append("[").append(sdf.format(iRecord.getStartDate())).append(", ")
								.append(sdf.format(iRecord.getSampleDate())).append("]").append(comma);
						sBuilder.append(iRecord.getTime() + "").append(comma);
						if (iRecord.getpValue() < 0.0001) {
							sBuilder.append(df1.format(iRecord.getAdjustP())).append(comma);
						} else {
							sBuilder.append(df2.format(iRecord.getAdjustP())).append(comma);
						}

						sBuilder.append("\n");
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

	private JTable getIceRelatedSampleTable() throws IOException {
		if (table == null) {
			table = new JTable();
			// 设置表格字体
			table.setFont(globalFont);
			// 设置数据模型
			dataModel = new DefaultTableModel(null, new Object[] { "Isolate", "Accession number", "Country/region",
					"Province", "No mutation [Start, Collection date]", "Time length", "FDR corr P" });
			table.setModel(dataModel);
			dataModel.setRowCount(0);

			// 设置表头格式
			JTableHeader tableHeader = table.getTableHeader();
			tableHeader.setFont(globalFont.deriveFont(Font.BOLD));
			tableHeader.setOpaque(false);
			tableHeader.setBackground(new Color(32, 136, 203));
			tableHeader.setForeground(new Color(255, 255, 255));

			// 设置按表头
			table.setAutoCreateRowSorter(true);
			TableRowSorter<DefaultTableModel> rowSorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
			rowSorter.setComparator(5, new Comparator<String>() {// 给数值列重设comparator

				@Override
				public int compare(String o1, String o2) {
					return Integer.parseInt(o1) - Integer.parseInt(o2);
				}

			});

			rowSorter.setComparator(6, new Comparator<String>() {// 给数值列重设comparator

				@Override
				public int compare(String o1, String o2) {
					int result = 0;
					try {
						double temp = (double) df1.parse(o1) - (double) df1.parse(o2);
						if (temp > 0) {
							result = 1;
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

		}

		table.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent e) {
				int row = table.getSelectedRow();
				String accessionNum = (String) dataModel.getValueAt(row, 1);
				GraphicsNode root = controller.getOriginalRootNode();
				TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
					if (node.getAccessionNumber().equals(accessionNum)) {
						node.getDrawUnit().setNodeSelected(true);
					}
				});
				controller.reCalculateTreeLayoutAndRefreshViewPort();

			}
		});

		return table;

	}

}
