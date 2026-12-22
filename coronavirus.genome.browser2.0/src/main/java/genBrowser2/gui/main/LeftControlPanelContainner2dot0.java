package genBrowser2.gui.main;

import java.awt.BorderLayout;
import java.io.File;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.Logger;

import javax.swing.ImageIcon;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import org.jdesktop.swingx.JXTaskPane;
import org.jdesktop.swingx.JXTaskPaneContainer;

import egps.SarsCov2Icons;
import egps.common.util.EGPSObjectsUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.ColorScheme;
import egps.module.ncov.gui.tree.LefControlPanelCollapseProperties;
import egps.module.ncov.gui.tree.LeftControlPanelContainner;
import egps.module.ncov.gui.tree.LeftSelectionPanel;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.shell.Properties;
import genBrowser2.gui.coldchain.LeftColdChainDetectionPanel2dot0;
import genBrowser2.gui.tree.control.LeftTreeLayoutPanel2dot0;
import genBrowser2.gui.tree.control.LeftTreeOparetionPanel2dot0;

public class LeftControlPanelContainner2dot0 extends LeftControlPanelContainner {
	

	public LeftControlPanelContainner2dot0(SarsCov2ViewerController controller) {
		super(controller);

		PERSISTENT_STORE_PATH = Properties.JSON_DIR.concat("/cgb_control_panel2.0.json");
	}

	@Override
	protected ImageIcon getLogo() {
		return SarsCov2Icons.get("cgb-logo-v2.png");
	}
	@Override
	protected void addJXTaskPanels(JXTaskPaneContainer taskPaneContainer) {
		List<JXTaskPane> listOfJxTaskPanes = new LinkedList<>();

		if (SarsCov2MainFrame.isDev) {
			listOfJxTaskPanes.add(getDebugLayoutPanel());
		}

		Logger global = Logger.getGlobal();

		global.config("Before addJXTaskPanels");

		listOfJxTaskPanes.add(getDataInfoTaskPanel());
		global.config("After getDataInfoTaskPanel");

		listOfJxTaskPanes.add(getDataOperationTaskPanel());
		global.config("After getDataOperationTaskPanel");

		listOfJxTaskPanes.add(getTreeOperation());
		global.config("After getTreeOperation");

		listOfJxTaskPanes.add(getTreeLayoutTaskPanel());
		global.config("After getTreeLayoutTaskPanel");

		listOfJxTaskPanes.add(getIdentificationNonMutPathTaskPanel());
		global.config("After getIdentificationNonMutPathTaskPanel");

		listOfJxTaskPanes.add(getGenomeBrowserTaskPanel());
		global.config("After getGenomeBrowserTaskPanel");

		listOfJxTaskPanes.add(getCustomizedBrowserTracksTaskPanel());
		global.config("After getCustomizedBrowserTracksTaskPanel");

		global.config("After initialize panels");

		File jsonFile = new File(PERSISTENT_STORE_PATH);
		LefControlPanelCollapseProperties bean = null;
		if (jsonFile.exists()) {
			try {
				bean = EGPSObjectsUtil.obtainJavaBeanByFastaJSON(LefControlPanelCollapseProperties.class, jsonFile);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		if (bean == null) {
			bean = new LefControlPanelCollapseProperties();
		}
		global.config("After getting the bean properties");

		boolean[] isCollapseArray = bean.getIsCollapseArray();
		int size = listOfJxTaskPanes.size();
		for (int i = 0; i < size; i++) {
			boolean b = isCollapseArray[i];
			JXTaskPane jxTaskPane = listOfJxTaskPanes.get(i);
			jxTaskPane.setCollapsed(b);

			taskPaneContainer.add(jxTaskPane);
		}

		global.config("Finish addJXTaskPanels");

	}

	@Override
	protected JXTaskPane getTreeOperation() {
		JXTaskPane taskPane = new JXTaskPane();
		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Tree operation");
		JPanel jPanel = new JPanel(new BorderLayout());
		leftOparetionPanel = new LeftTreeOparetionPanel2dot0(controller);
		jPanel.add(leftOparetionPanel, BorderLayout.WEST);

		taskPane.add(new JScrollPane(jPanel));
		return taskPane;
	}

	@Override
	protected JXTaskPane getTreeLayoutTaskPanel() {
		JXTaskPane taskPane = new JXTaskPane();

		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Tree layout");
		JPanel jPanel = new JPanel(new BorderLayout());
		treeLayoutPanel = new LeftTreeLayoutPanel2dot0(controller);
		jPanel.add(treeLayoutPanel, BorderLayout.WEST);
		taskPane.add(new JScrollPane(jPanel));

		return taskPane;
	}
	
	@Override
	protected JXTaskPane getIdentificationNonMutPathTaskPanel() {

		JXTaskPane taskPane = new JXTaskPane();
		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Identification of non-mutated path");
		LeftColdChainDetectionPanel2dot0 leftColdChainDetectionPanel = new LeftColdChainDetectionPanel2dot0(controller);
		taskPane.add(new JScrollPane(leftColdChainDetectionPanel));

		return taskPane;

	}
	
	public void setCustomizedRadioButton() {
		((LeftTreeOparetionPanel2dot0)leftOparetionPanel).letCustomizedRadioButtonBeSelected();

	}
	
	public void setCustomizedButtonSelected(int beforeRenderingIndex) {
		((LeftTreeOparetionPanel2dot0)leftOparetionPanel).setButtonSelected(ColorScheme.getColorSchemeAccording2index(beforeRenderingIndex));
	}

}
