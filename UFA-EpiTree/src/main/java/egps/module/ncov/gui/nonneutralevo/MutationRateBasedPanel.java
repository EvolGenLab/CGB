package egps.module.ncov.gui.nonneutralevo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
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

import org.apache.commons.io.FileUtils;

import egps.common.gui.dialog.EGPSFileChooser;
import egps.common.gui.dialog.SwingDialog;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.nonneutralevo.MutationRateCalculator;
import egps.module.ncov.calculator.nonneutralevo.MutationRateRecord;
import egps.module.ncov.model.genome.VirusStrainsInfo;
import egps.plugin.unified.SarsCov2MainFrame;

/**
 * 突变率分析面板图形界面以及mutation rate计算(目前没有使用)
 * 
 * @author yjn
 *
 */
public class MutationRateBasedPanel extends JPanel {

	private JTable table;
	private DefaultTableModel dataModel;
	private final List<MutationRateRecord> recordSet;
	private Font globalFont;
	JSpinner regionStartspinner = new JSpinner();
	JSpinner regionEndspinner = new JSpinner();
	int addRegionStart = 100;
	int addRegionEnd = 29800;

	private SarsCov2ViewerController controller;
	private MutationRateCalculator mutationRateCalculator;
	DecimalFormat df = new DecimalFormat("0.####E0");
	/**
	 * 计算p值时是低尾还是高尾
	 */
	private boolean hypIsLess = false;

	public MutationRateBasedPanel(SarsCov2ViewerController controller) {
		globalFont = SarsCov2ViewerController.getGlobalFont();
		this.controller = controller;
//		setBorder(new EmptyBorder(15, 15, 15, 5));
		setLayout(new BorderLayout());
		Border border = BorderFactory.createBevelBorder(1); // 新建Border实例
		Border border1 = BorderFactory.createTitledBorder(border, "To detect the acceleratd evolutionary rate",
				TitledBorder.LEFT, TitledBorder.TOP, globalFont.deriveFont(15), Color.black);
		setBorder(border1);
		mutationRateCalculator = new MutationRateCalculator(controller);
		// initialize jtable,增加几个基因的起始位置信息
		recordSet = new ArrayList<MutationRateRecord>();
		VirusStrainsInfo virusStrainsInfo = controller.getVirusInfo();
		int length = virusStrainsInfo.geneNames.length;
		for (int i = 0; i < length; i++) {
//			String ss = virusStrainsInfo.geneNames[i] + "\t" + virusStrainsInfo.startPoses[i] + "\t"
//					+ virusStrainsInfo.endPoses[i];
//			System.out.println(ss);
			MutationRateRecord a = new MutationRateRecord();
			a.setRegion(virusStrainsInfo.geneNames[i], virusStrainsInfo.startPoses[i], virusStrainsInfo.endPoses[i]);
			recordSet.add(a);
		}

		// 增加记录的按钮面板
		JPanel addPanel = new JPanel();
		addPanel.setBorder(new CompoundBorder());

		GridBagLayout gbl_addPanel = new GridBagLayout();
		gbl_addPanel.columnWidths = new int[] { 0, 40, 30, -42, 40, 80, 30, 80, 0, 0 };
		gbl_addPanel.rowHeights = new int[] { 25, 0 };
		gbl_addPanel.columnWeights = new double[] { 1.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, Double.MIN_VALUE };
		gbl_addPanel.rowWeights = new double[] { 0.0, Double.MIN_VALUE };
		addPanel.setLayout(gbl_addPanel);

		// 获取表格
		JTable jtable = getJtableAndInitializeGlobalProperties();
		JScrollPane selectTablescrollPane = new JScrollPane(jtable);
		// 表格外的border设置
		TitledBorder titledBorder = BorderFactory.createTitledBorder("");
		titledBorder.setTitleFont(globalFont.deriveFont(Font.BOLD));
		selectTablescrollPane.setBorder(titledBorder);
		add(selectTablescrollPane, BorderLayout.CENTER);

		add(addPanel, BorderLayout.NORTH);

		ButtonGroup group = new ButtonGroup();

		GridBagConstraints gbc_regionStartspinner = new GridBagConstraints();
		gbc_regionStartspinner.fill = GridBagConstraints.BOTH;
		gbc_regionStartspinner.insets = new Insets(0, 0, 0, 5);
		gbc_regionStartspinner.gridx = 1;
		gbc_regionStartspinner.gridy = 0;
		regionStartspinner.setModel(new SpinnerNumberModel(100, 100, addRegionEnd, 1));
		regionStartspinner.setFont(globalFont);
		addPanel.add(regionStartspinner, gbc_regionStartspinner);

		regionStartspinner.addChangeListener(e -> {
			if ((Integer) regionStartspinner.getValue() > (Integer) regionEndspinner.getValue()) {
				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Input error",
						"The start location should less than end location !");
				return;
			}
			addRegionStart = (Integer) regionStartspinner.getValue();
			addRegionEnd = (Integer) regionEndspinner.getValue();
			regionStartspinner.setModel(new SpinnerNumberModel(addRegionStart, 100, addRegionEnd, 1));
		});

		JLabel region2 = new JLabel("to");
		region2.setFont(globalFont);
		GridBagConstraints gbc_region2 = new GridBagConstraints();
		gbc_region2.fill = GridBagConstraints.BOTH;
		gbc_region2.insets = new Insets(0, 0, 0, 5);
		gbc_region2.gridx = 2;
		gbc_region2.gridy = 0;
		addPanel.add(region2, gbc_region2);

		GridBagConstraints gbc_regionEndspinner = new GridBagConstraints();
		gbc_regionEndspinner.fill = GridBagConstraints.BOTH;
		gbc_regionEndspinner.insets = new Insets(0, 0, 0, 5);
		gbc_regionEndspinner.gridx = 3;
		gbc_regionEndspinner.gridy = 0;
		addPanel.add(regionEndspinner, gbc_regionEndspinner);
		regionEndspinner.setModel(new SpinnerNumberModel(29800, 100, 29800, 1));
		regionEndspinner.setFont(globalFont);
		regionEndspinner.addChangeListener(e -> {
			if ((Integer) regionStartspinner.getValue() > (Integer) regionEndspinner.getValue()) {
				SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Input error",
						"The start location should less than end location !");
				return;
			}
			addRegionStart = (Integer) regionStartspinner.getValue();
			addRegionEnd = (Integer) regionEndspinner.getValue();
			regionEndspinner.setModel(new SpinnerNumberModel(addRegionEnd, addRegionStart, 29800, 1));
		});

		JButton btnAddRegion = new JButton("Add region");
		btnAddRegion.setFont(globalFont);
		GridBagConstraints gbc_btnAddRegion = new GridBagConstraints();
		gbc_btnAddRegion.fill = GridBagConstraints.BOTH;
		gbc_btnAddRegion.insets = new Insets(0, 0, 0, 5);
		gbc_btnAddRegion.gridx = 4;
		gbc_btnAddRegion.gridy = 0;
		addPanel.add(btnAddRegion, gbc_btnAddRegion);

		btnAddRegion.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				MutationRateRecord newRecord = new MutationRateRecord();
				newRecord.setRegion("region", addRegionStart, addRegionEnd);

				// 计算新添加的记录的mutation rate
				mutationRateCalculator.calculateMutationRat4allRecords(Arrays.asList(newRecord), hypIsLess);
				recordSet.add(newRecord);
				if(newRecord.getMutationRate4CurrentTree()<0) {
					String[] rowData = new String[] { newRecord.getRegion(), df.format(newRecord.getMutationRate4GlobalTree()) + "",
							"N/A","N/A","N/A" };
					dataModel.addRow(rowData);
				}else {
				String[] rowData = new String[] { newRecord.getRegion(),
						df.format(newRecord.getMutationRate4GlobalTree()) + "",
						df.format(newRecord.getMutationRate4CurrentTree()) + "", newRecord.getStringP() + "",newRecord.getSignificance() };
				dataModel.addRow(rowData);
				}
			}
		});

		JButton btnClear = new JButton("Clear selected record");
		btnClear.setFont(globalFont);
		GridBagConstraints gbc_btnClear = new GridBagConstraints();
		gbc_btnClear.fill = GridBagConstraints.BOTH;
		gbc_btnClear.gridwidth = 3;
		gbc_btnClear.insets = new Insets(0, 0, 0, 5);
		gbc_btnClear.gridx = 5;
		gbc_btnClear.gridy = 0;
		addPanel.add(btnClear, gbc_btnClear);
		btnClear.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {

				int[] selectedRows = table.getSelectedRows();

				for (int i = selectedRows.length - 1; i > -1; i--) {
					if (recordSet.size() > i) {
						recordSet.remove(selectedRows[i]);
						dataModel.removeRow(selectedRows[i]);
					}
				}

				table.clearSelection();

			}
		});

		JButton btnExport = new JButton("Export table");
		GridBagConstraints gbc_btnExport = new GridBagConstraints();
		btnExport.setFont(globalFont);
		gbc_btnExport.fill = GridBagConstraints.BOTH;
		gbc_btnExport.gridx = 8;
		gbc_btnExport.gridy = 0;
		addPanel.add(btnExport, gbc_btnExport);

		btnExport.addActionListener(new ActionListener() {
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
					sBuilder.append("Region").append(comma);
					sBuilder.append("Mutation rate for the global tree").append(comma);
					sBuilder.append("Mutation rate for the current tree").append(comma);
					sBuilder.append("P-value").append(comma);
					sBuilder.append("Significance");
					sBuilder.append("\n");
					for (int i = 0; i < recordSet.size(); i++) {

						MutationRateRecord iRecord = recordSet.get(i);
						if(iRecord.getMutationRate4CurrentTree()<0) {
							sBuilder.append(iRecord.getRegion()).append(comma);
							sBuilder.append(df.format(iRecord.getMutationRate4GlobalTree())).append(comma);
							sBuilder.append("N/A").append(comma);
							sBuilder.append("N/A").append(comma);
							sBuilder.append("N/A");
							sBuilder.append("\n");
						}else {
						sBuilder.append(iRecord.getRegion()).append(comma);
						sBuilder.append(df.format(iRecord.getMutationRate4GlobalTree())).append(comma);
						sBuilder.append(df.format(iRecord.getMutationRate4CurrentTree())).append(comma);
						sBuilder.append(iRecord.getStringP()).append(comma);
						sBuilder.append(iRecord.getSignificance());
						sBuilder.append("\n");
						}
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

	private JTable getJtableAndInitializeGlobalProperties() {
		if (table == null) {
			table = new JTable();
			// 设置表格字体
			table.setFont(globalFont);
			// 设置数据模型
			dataModel = new DefaultTableModel(null, new Object[] { "Region", "Mutation rate for the global tree",
					"Mutation rate for the current tree", "P-value","Significance"});
			table.setModel(dataModel);
			dataModel.setRowCount(0);

			// 设置表头格式
			JTableHeader tableHeader = table.getTableHeader();
			tableHeader.setFont(globalFont.deriveFont(Font.BOLD));
			tableHeader.setOpaque(false);
			tableHeader.setBackground(new Color(32, 136, 203));
			tableHeader.setForeground(new Color(255, 255, 255));

			// 设置表格行高
			table.setRowHeight(20);

			mutationRateCalculator.set4GlobalTree();

		}

		return table;

	}

	/**
	 * 计算current tree的mutation rate,当树发生变化时更新 面板初始化的时候也调用该函数
	 */
	public void updateJtableContents() {
		mutationRateCalculator.calculateMutationRat4allRecords(recordSet, hypIsLess);

		// 将原有的datamodel清除
		dataModel.setRowCount(0);
		// 从recordSet中读取信息，并重新设置表格
		for (int i = 0; i < recordSet.size(); i++) {
			MutationRateRecord iRecord = recordSet.get(i);

			if(iRecord.getMutationRate4CurrentTree()<0) {
				String[] rowData = new String[] { iRecord.getRegion(), df.format(iRecord.getMutationRate4GlobalTree()) + "",
						"N/A","N/A","N/A" };
				dataModel.addRow(rowData);
			}else {
			String[] rowData = new String[] { iRecord.getRegion(), df.format(iRecord.getMutationRate4GlobalTree()) + "",
					df.format(iRecord.getMutationRate4CurrentTree()) + "", iRecord.getStringP() + "",iRecord.getSignificance() };
			dataModel.addRow(rowData);
			}
			
		}
	}

	public static void main(String[] args) {
		JFrame jFrame = new JFrame();
		MutationRateBasedPanel aBasedPanel = new MutationRateBasedPanel(null);
		jFrame.getContentPane().add(aBasedPanel);
		jFrame.setSize(500, 500);
		jFrame.setVisible(true);
		jFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
	}

}
