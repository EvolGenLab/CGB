package egps.plugin.unified;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import com.jidesoft.swing.JideTabbedPane;

import egps.common.gui.GuiUtil;
import egps.common.gui.handler.JComboBoxTransferHandler;
import egps.common.model.filefilter.FileFilterZip;
import egps.common.util.EGPSObjectsUtil;
import egps.common.util.EGPSShellIcons;
import egps.preferences.GlobalFont;
import egps.shell.BioMainFrame;

public class ImportDataDialog extends JDialog {

	protected final JPanel contentPanel = new JPanel();
	private JComboBox<String> selectedPathComboBox;
	protected ImportDataConfigBean globalBean;
	private JRadioButton rdbtnImportFromWeb;
	private JRadioButton rdbtnImportZippedFiles;
	private JCheckBox chckbxKeepMyConfiguration;
	protected JCheckBox importSampleTreeCkbox;
	private JScrollPane scrollPane;
	protected JTextArea textArea;
	protected JButton okButton;
	

	/**
	 * Launch the application.
	 */
	public static void main(String[] args) {
		try {
			ImportDataDialog dialog = new ImportDataDialog(null, null, false);
			dialog.setVisible(true);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

//	public ImportDataDialog() {
//		
//	}

	/**
	 * Create the dialog.
	 */
	public ImportDataDialog(ImportDataConfigBean bean, JFrame frame, boolean modal) {

		super(frame, modal);
		this.globalBean = bean;
		Font globalFont = GlobalFont.getGlobalFont();

		setBounds(100, 100, 660, 380);
		getContentPane().setLayout(new BorderLayout());
		contentPanel.setBackground(Color.WHITE);
		contentPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
		getContentPane().add(contentPanel, BorderLayout.CENTER);
		GridBagLayout gbl_contentPanel = new GridBagLayout();
		gbl_contentPanel.columnWidths = new int[] { 0, 0, 0, 0, 0 };
		gbl_contentPanel.rowHeights = new int[] { 0, 0, 0, 0, 0, 0, 0, 0, 0 };
		gbl_contentPanel.columnWeights = new double[] { 0.0, 1.0, 0.0, 0.0, Double.MIN_VALUE };
		gbl_contentPanel.rowWeights = new double[] { 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, Double.MIN_VALUE };
		contentPanel.setLayout(gbl_contentPanel);
		{
			JLabel lblNewLabel = new JLabel(" ");
			lblNewLabel.setFont(globalFont);
			GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
			gbc_lblNewLabel.anchor = GridBagConstraints.CENTER;
			gbc_lblNewLabel.gridwidth = 3;
			gbc_lblNewLabel.insets = new Insets(0, 0, 5, 5);
			gbc_lblNewLabel.gridx = 0;
			gbc_lblNewLabel.gridy = 0;
			contentPanel.add(lblNewLabel, gbc_lblNewLabel);
		}

		ButtonGroup buttonGroup = new ButtonGroup();
		{
			rdbtnImportFromWeb = new JRadioButton("Import data from National Genomics Data Center, China.");
			rdbtnImportFromWeb.setBackground(Color.WHITE);
			rdbtnImportFromWeb.setFont(globalFont);
			GridBagConstraints gbc_rdbtnImportFromWeb = new GridBagConstraints();
			gbc_rdbtnImportFromWeb.anchor = GridBagConstraints.WEST;
			gbc_rdbtnImportFromWeb.insets = new Insets(0, 0, 5, 5);
			gbc_rdbtnImportFromWeb.gridx = 1;
			gbc_rdbtnImportFromWeb.gridy = 1;
			contentPanel.add(rdbtnImportFromWeb, gbc_rdbtnImportFromWeb);
			buttonGroup.add(rdbtnImportFromWeb);

		}
		{
			JLabel lblNewLabel_1 = new JLabel("");
			GridBagConstraints gbc_lblNewLabel_1 = new GridBagConstraints();
			gbc_lblNewLabel_1.anchor = GridBagConstraints.WEST;
			lblNewLabel_1.setIcon(EGPSShellIcons.get("help_blue.png"));
			gbc_lblNewLabel_1.insets = new Insets(0, 0, 5, 5);
			gbc_lblNewLabel_1.gridx = 2;
			gbc_lblNewLabel_1.gridy = 1;
			contentPanel.add(lblNewLabel_1, gbc_lblNewLabel_1);
			List<String> strings = new ArrayList<>();
			strings.add("Download data from ");
			strings.add(NeededResource4SARSCov2.DATASOURCE_STRING + "data-latest/");
			GuiUtil.setTooltipContents(lblNewLabel_1, strings);
			GuiUtil.setTooltipContents(rdbtnImportFromWeb, strings);
		}
//		{
//			
//			JButton downLoadButton = new JButton("");
//
//			downLoadButton.setIcon(SarsCov2Icons.get("ngdc.png"));
//			downLoadButton.addActionListener(new ActionListener() {
//
//				@Override
//				public void actionPerformed(ActionEvent e) {
//					boolean desktopSupported = Desktop.isDesktopSupported();
//					if (desktopSupported) {
//						try {
//							Desktop.getDesktop()
//									.browse(new URI(NeededResource4SARSCov2.DATASOURCE_STRING + "data-latest/"));
//						} catch (IOException | URISyntaxException e1) {
//							e1.printStackTrace();
//						}
//					}
//				}
//
//			});
//			GridBagConstraints gbc_downLoadButton_1 = new GridBagConstraints();
//			gbc_downLoadButton_1.fill = GridBagConstraints.BOTH;
//
//			gbc_downLoadButton_1.insets = new Insets(0, 0, 5, 5);
//			gbc_downLoadButton_1.gridx = 3;
//			gbc_downLoadButton_1.gridy = 1;
//			contentPanel.add(downLoadButton, gbc_downLoadButton_1);
//

//		}

		{
			importSampleTreeCkbox = new JCheckBox("Sub-data only");
			importSampleTreeCkbox.setSelected(bean.importSampleTreeFromWeb);
			importSampleTreeCkbox.setFont(globalFont);
			importSampleTreeCkbox.setBackground(Color.WHITE);
			GridBagConstraints gbc_importSampleTreeCkbox = new GridBagConstraints();
			gbc_importSampleTreeCkbox.anchor = GridBagConstraints.EAST;
			gbc_importSampleTreeCkbox.insets = new Insets(0, 0, 5, 5);
			gbc_importSampleTreeCkbox.gridx = 1;
			gbc_importSampleTreeCkbox.gridy = 2;
			contentPanel.add(importSampleTreeCkbox, gbc_importSampleTreeCkbox);
		}
		{
			rdbtnImportZippedFiles = new JRadioButton("Import zipped bulky data (local).");
			rdbtnImportZippedFiles.setFont(globalFont);
			rdbtnImportZippedFiles.setBackground(Color.WHITE);
			GridBagConstraints gbc_rdbtnImportZippedFiles = new GridBagConstraints();
			gbc_rdbtnImportZippedFiles.insets = new Insets(0, 0, 5, 5);
			gbc_rdbtnImportZippedFiles.anchor = GridBagConstraints.WEST;
			gbc_rdbtnImportZippedFiles.gridx = 1;
			gbc_rdbtnImportZippedFiles.gridy = 3;
			contentPanel.add(rdbtnImportZippedFiles, gbc_rdbtnImportZippedFiles);
			buttonGroup.add(rdbtnImportZippedFiles);
		}
		{
			LinkedList<String> filePaths = bean.getFilePaths();
			int size = filePaths.size();
			String[] array = new String[size];

			Iterator<String> iterator = filePaths.iterator();
			int index = 1;
			while (iterator.hasNext()) {
				String next = iterator.next();
				array[size - index] = next;
				index++;
			}
			{
				JLabel lbl_formatStatement = new JLabel("");
				lbl_formatStatement.setIcon(EGPSShellIcons.get("help_blue.png"));
				GridBagConstraints gbc_lblNewLabel_1 = new GridBagConstraints();
				gbc_lblNewLabel_1.anchor = GridBagConstraints.WEST;
				gbc_lblNewLabel_1.insets = new Insets(0, 0, 5, 5);
				gbc_lblNewLabel_1.gridx = 2;
				gbc_lblNewLabel_1.gridy = 3;
				contentPanel.add(lbl_formatStatement, gbc_lblNewLabel_1);

				List<String> tooltip = getTooltip4LocalDataImportHelpIcon();
				GuiUtil.setTooltipContents(lbl_formatStatement, tooltip);
				GuiUtil.setTooltipContents(rdbtnImportZippedFiles, tooltip);
			}
			selectedPathComboBox = new JComboBox<>(array);
			/**
			 * 注意这个不要删除，因为用WindowBuilder的时候可以直接用
			 */
//			selectedPathComboBox = new JComboBox<>();
			selectedPathComboBox.setEditable(true);
			selectedPathComboBox.setRenderer(new LabelCellRendererWithKeyEvent<String>(selectedPathComboBox));

			selectedPathComboBox.setFont(globalFont);
			GridBagConstraints gbc_textField = new GridBagConstraints();
			gbc_textField.gridwidth = 2;
			gbc_textField.fill = GridBagConstraints.HORIZONTAL;
			gbc_textField.insets = new Insets(0, 5, 5, 5);
			gbc_textField.gridx = 1;
			gbc_textField.gridy = 4;
			contentPanel.add(selectedPathComboBox, gbc_textField);
			selectedPathComboBox.setTransferHandler(new JComboBoxTransferHandler(selectedPathComboBox));
			selectedPathComboBox.addItemListener(e -> {
				rdbtnImportZippedFiles.setSelected(true);
			});
		}
		{
			JButton btnLoadFile = new JButton("Load");
			btnLoadFile.setFont(globalFont);
			GridBagConstraints gbc_btnLoadFile = new GridBagConstraints();
			gbc_btnLoadFile.fill = GridBagConstraints.HORIZONTAL;
			gbc_btnLoadFile.insets = new Insets(0, 0, 5, 5);
			gbc_btnLoadFile.gridx = 3;
			gbc_btnLoadFile.gridy = 4;
			contentPanel.add(btnLoadFile, gbc_btnLoadFile);

			btnLoadFile.addActionListener(e -> {
				JFileChooser jFileChooser = new JFileChooser((String) selectedPathComboBox.getSelectedItem());
				jFileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
				jFileChooser.setAcceptAllFileFilterUsed(false);
				FileFilterZip filterZip = new FileFilterZip();
				FileFilterTXZ filterTXZ = new FileFilterTXZ();
				jFileChooser.addChoosableFileFilter(filterZip);
				jFileChooser.addChoosableFileFilter(filterTXZ);
				int showOpenDialog = jFileChooser.showOpenDialog(this);
				if (showOpenDialog == JFileChooser.APPROVE_OPTION) {
					selectedPathComboBox.addItem(jFileChooser.getSelectedFile().getAbsolutePath());
					selectedPathComboBox.setSelectedIndex(selectedPathComboBox.getItemCount() - 1);
					rdbtnImportZippedFiles.setSelected(true);
				}
			});
		}
		{
			JPanel ButtonPanelContainer = new JPanel();
			ButtonPanelContainer.setBorder(new EmptyBorder(0, 0, 0, 0));
			FlowLayout flowLayout = (FlowLayout) ButtonPanelContainer.getLayout();
			flowLayout.setHgap(10);
			flowLayout.setAlignment(FlowLayout.RIGHT);
			ButtonPanelContainer.setBackground(Color.WHITE);
			GridBagConstraints gbc_ButtonPanelContainer = new GridBagConstraints();
			gbc_ButtonPanelContainer.gridwidth = 2;
			gbc_ButtonPanelContainer.insets = new Insets(0, 5, 5, 5);
			gbc_ButtonPanelContainer.fill = GridBagConstraints.HORIZONTAL;
			gbc_ButtonPanelContainer.gridx = 1;
			gbc_ButtonPanelContainer.gridy = 5;
			contentPanel.add(ButtonPanelContainer, gbc_ButtonPanelContainer);
			{
				JButton btnLightValidate = new JButton("Light validate");

//				ButtonPanelContainer.add(btnLightValidate);
			}
			{
				JButton btnDeletePath = new JButton("Delete path");
				btnDeletePath.setFont(globalFont);
				// 该按钮的作用为删除当前选中的路径，如果没有路径选中则删除第一个。
				btnDeletePath.addActionListener(new ActionListener() {

					@Override
					public void actionPerformed(ActionEvent e) {
						LinkedList<String> filePaths = globalBean.getFilePaths();
						if (!filePaths.isEmpty()) {
							Object selectedItem = selectedPathComboBox.getSelectedItem();
							selectedPathComboBox.removeItem(selectedItem);
							filePaths.remove(selectedItem);
						}

					}
				});
				ButtonPanelContainer.add(btnDeletePath);
			}
		}
		{
			chckbxKeepMyConfiguration = new JCheckBox(
					"Keep my configuration and do not show this dialog on next launch.");
			chckbxKeepMyConfiguration.setFont(globalFont);
			chckbxKeepMyConfiguration.setBackground(Color.WHITE);
			GridBagConstraints gbc_chckbxKeepMyConfiguration = new GridBagConstraints();
			gbc_chckbxKeepMyConfiguration.gridwidth = 2;
			gbc_chckbxKeepMyConfiguration.anchor = GridBagConstraints.WEST;
			gbc_chckbxKeepMyConfiguration.insets = new Insets(0, 0, 5, 5);
			gbc_chckbxKeepMyConfiguration.gridx = 1;
			gbc_chckbxKeepMyConfiguration.gridy = 6;
			contentPanel.add(chckbxKeepMyConfiguration, gbc_chckbxKeepMyConfiguration);
		}
		{
			textArea = new JTextArea();
			textArea.setLineWrap(true);
			textArea.setEditable(false);
			textArea.setFont(globalFont);
			textArea.setTabSize(2);
			textArea.setFont(textArea.getFont().deriveFont(14f));

			GridBagConstraints gbc_scrollPane = new GridBagConstraints();
			gbc_scrollPane.fill = GridBagConstraints.BOTH;
			gbc_scrollPane.gridx = 1;
			gbc_scrollPane.gridy = 7;
			gbc_scrollPane.gridwidth = 3;
			scrollPane = new JScrollPane(textArea);
			contentPanel.add(scrollPane, gbc_scrollPane);

			textArea.setText("\tWelcome to genBrowser .");
			Timer timer = new Timer(2000, e -> {
				if (okButton.isEnabled()) {
					textArea.setText("\tEnter the data path to launch the software.");
				}
			});
			timer.setRepeats(false);
			timer.start();

		}

		WindowAdapter windowAdapter = generateWindowAdapter();

		{
			JPanel buttonPane = new JPanel();
			buttonPane.setLayout(new FlowLayout(FlowLayout.RIGHT));
			getContentPane().add(buttonPane, BorderLayout.SOUTH);
			{
				okButton = new JButton("OK");
				okButton.setFont(globalFont);
				buttonPane.add(okButton);

				okButton.addActionListener(e -> {
					// 开始运行，OK按钮应该不可按，防止用户多次点击
					okButton.setEnabled(false);
					execute4OKbutton();

				});


				JButton cancelButton = new JButton("Cancel");
				cancelButton.setFont(globalFont);
				buttonPane.add(cancelButton);


				cancelButton.addActionListener(e -> {
					windowAdapter.windowClosing(null);
					dispose();
				});
			}
		}


		setTitle("Data selection");

		addWindowListener(windowAdapter);

		if (bean.isImportDataFromWeb()) {
			rdbtnImportFromWeb.setSelected(true);
		} else {
			rdbtnImportZippedFiles.setSelected(true);
		}
	}

	protected List<String> getTooltip4LocalDataImportHelpIcon() {
		List<String> strings = new ArrayList<>();
		strings.add("Please import a zip file containing:");
		strings.add("mainData*.txt and accessionNumbers*.txt or mainData*.zip and accessionNumbers*.zip.");
		strings.add("Additionally, you can provide JSON files:");
		strings.add("aaMutAccelerate.json, firstSubmitter.json, and selectionCof.json.");
		return strings;

	}

	protected void saveConfigurations() throws IOException {

		String filePath = selectedPathComboBox.getEditor().getItem().toString();

		this.globalBean.setImportSampleTreeFromWeb(this.importSampleTreeCkbox.isSelected());
		if (this.rdbtnImportFromWeb.isSelected()) {
			this.globalBean.setImportDataFromWeb(true);
		} else {
			File file = new File(filePath);
			if (file.exists()) {
				this.globalBean.setImportDataFromWeb(false);
				this.globalBean.addOneImportFilePath(filePath);
			} else {

				throw new IOException(
						"Sorry, the file ".concat(file.getName()).concat("is not exists, please choose another path."));

			}
		}

		if (chckbxKeepMyConfiguration.isSelected()) {
			this.globalBean.setShowDataChosenDialog(false);
		} else {
			this.globalBean.setShowDataChosenDialog(true);
		}

		int itemCount = selectedPathComboBox.getItemCount();
		LinkedList<String> list = new LinkedList<>();

		for (int i = itemCount; i > -1; i--) {
			String itemAt = selectedPathComboBox.getItemAt(i);
			if (itemAt == null || itemAt.isEmpty()) {
				continue;
			}
			list.add(itemAt);
		}
		this.globalBean.setFilePaths(list);

		this.globalBean.addOneImportFilePath(filePath);

		File file = new File(SarsCov2MainFrame.JSON_PATH_STRING);
		try {
			EGPSObjectsUtil.persistentSaveJavaBeanByFastaJSON(globalBean, file);
		} catch (IOException e) {
			e.printStackTrace();
		}

		// 配置获取文件内容的代码
		NeededResource4SARSCov2.setIsImportDataFromWebOrLocalFile(globalBean, globalBean.getFilePaths().getLast());
	}

	protected void execute4OKbutton() {
		try {
			saveConfigurations();
			dispose();
		} catch (IOException e1) {
			SwingUtilities.invokeLater(() -> {
				JOptionPane.showMessageDialog(this, e1.getMessage(), "Launch error", JOptionPane.ERROR_MESSAGE,
						EGPSShellIcons.get("stop.png"));
			});
			// 运行失败，OK按钮应该可按
			okButton.setEnabled(true);
			return;
		}

		if (SarsCov2MainFrame.isDev) {
			SarsCov2MainFrame.launchCGB(globalBean);
		} else {
			SarsCov2MainFrame.runCGBinEGPS(globalBean);
		}

	}

	protected WindowAdapter generateWindowAdapter() {
		WindowAdapter windowAdapter = new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent we) {
				try {
					saveConfigurations();
					dispose();
				} catch (Exception e) {
					// nothing to do.
				}

				if (SarsCov2MainFrame.isDev) {
					System.exit(0);
				} else {
					BioMainFrame instance = BioMainFrame.getInstance();
					JideTabbedPane tabbedPane = instance.getTabbedPane();
					// 在eGPS环境里面需要移除背后的 Tab
					tabbedPane.remove(tabbedPane.getSelectedIndex());
				}
			}
		};
		return windowAdapter;

	}


}
