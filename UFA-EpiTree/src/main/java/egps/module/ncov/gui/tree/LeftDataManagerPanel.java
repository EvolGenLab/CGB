package egps.module.ncov.gui.tree;

import java.awt.BorderLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

import egps.common.util.EGPSObjectsUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.plugin.unified.ImportDataConfigBean;
import egps.plugin.unified.SarsCov2MainFrame;

@SuppressWarnings("serial")
public class LeftDataManagerPanel extends JPanel {

	public LeftDataManagerPanel(SarsCov2ViewerController controller) {
		setBorder(new EmptyBorder(15, 15, 15, 15));

		Font globalFont = SarsCov2ViewerController.getGlobalFont();
		setLayout(new BorderLayout(0, 10));

		JLabel lblNewLabel = new JLabel("Current data status");
		add(lblNewLabel, BorderLayout.NORTH);
		lblNewLabel.setFont(globalFont.deriveFont(Font.BOLD));

		ImportDataConfigBean importDataConfigBean = SarsCov2MainFrame.getImportDataConfigBean();
		JTextArea textArea = new JTextArea();
		textArea.setRows(5);
		textArea.setTabSize(4);
		textArea.setEditable(false);
		textArea.setLineWrap(true);
		add(textArea, BorderLayout.CENTER);
		textArea.setFont(globalFont);

		/**
		 * 设置内容
		 */
		if (importDataConfigBean.isImportDataFromWeb()) {
			textArea.append("Online data version:\n");
			textArea.append("\t");
			textArea.append(controller.getTreeLayoutProperties().getUpdateDateString());
		} else {
			textArea.append("Local data file:\n");
			textArea.append("\t");
			textArea.append(importDataConfigBean.getFilePaths().getLast());
		}

		JCheckBox btnShowSelectionDialog = new JCheckBox("Show source dialog on next launch");
		btnShowSelectionDialog.setFont(globalFont);
		add(btnShowSelectionDialog, BorderLayout.SOUTH);
		btnShowSelectionDialog.setSelected(importDataConfigBean.isShowDataChosenDialog());
		importDataConfigBean = null;

		btnShowSelectionDialog.addChangeListener(para -> {

			ImportDataConfigBean bean = SarsCov2MainFrame.getImportDataConfigBean();
			if (btnShowSelectionDialog.isSelected()) {
				bean.setShowDataChosenDialog(true);
			} else {
				bean.setShowDataChosenDialog(false);
			}
			try {
				File file = new File(SarsCov2MainFrame.JSON_PATH_STRING);
				EGPSObjectsUtil.persistentSaveJavaBeanByFastaJSON(bean, file);
			} catch (IOException e) {
			}
		});

	}

	public void saveProperties() {
	}

}
