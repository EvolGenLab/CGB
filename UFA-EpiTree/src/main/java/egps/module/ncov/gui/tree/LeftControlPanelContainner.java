package egps.module.ncov.gui.tree;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.Logger;

import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import org.jdesktop.swingx.JXTaskPane;
import org.jdesktop.swingx.JXTaskPaneContainer;

import egps.SarsCov2Icons;
import egps.common.util.EGPSObjectsUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.ColorScheme;
import egps.module.ncov.gui.colorscheme.LeftColorSchemePanel;
import egps.module.ncov.gui.genome.LeftCustomizedBrowserTracks;
import egps.module.ncov.gui.genome.LeftGenomeBrowser;
import egps.module.ncov.gui.tree.control.LeftTreeLayoutPanel;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.readonlydata.SpecificClassLoaderForCGB2dot0;
import egps.shell.Properties;

public class LeftControlPanelContainner extends JPanel {

	/**
	 *
	 */
	private static final long serialVersionUID = 4322871835799943228L;
	protected SarsCov2ViewerController controller;

	protected String PERSISTENT_STORE_PATH = Properties.JSON_DIR.concat("/cgb_control_panel.json");
	private JXTaskPaneContainer taskPaneContainer;

	protected LeftTreeOparetionPanel leftOparetionPanel;
	private LeftColorSchemePanel colorSchemePanel;
	protected LeftTreeLayoutPanel treeLayoutPanel;
	private JPanel leftDataOperationPanel;

	/**
	 * Create the panel.
	 *
	 * @param controller
	 */
	public LeftControlPanelContainner(SarsCov2ViewerController controller) {
		setLayout(new BorderLayout());

		this.controller = controller;
		controller.setLeftControlPanelContainner(this);

		taskPaneContainer = new JXTaskPaneContainer();

		taskPaneContainer.setBackground(Color.WHITE);
		taskPaneContainer.setBackgroundPainter(null);

		addJXTaskPanels(taskPaneContainer);

		add(new JScrollPane(taskPaneContainer), BorderLayout.CENTER);

		JLabel jLabel = new JLabel(getLogo());
		jLabel.setBackground(Color.white);
		// Border createRaisedSoftBevelBorder =
		// BorderFactory.createRaisedSoftBevelBorder();
		jLabel.setOpaque(true);
		// jLabel.setBorder(createRaisedSoftBevelBorder);
		add(jLabel, BorderLayout.NORTH);
	}

	protected ImageIcon getLogo() {
		return SarsCov2Icons.get("logo.png");
	}
	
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

		listOfJxTaskPanes.add(getIdentificationNonMutPathTaskPanel());
		global.config("After getSelectionTaskPanel");
		listOfJxTaskPanes.add(getColorSchemeTaskPanel());
		global.config("After getColorSchemeTaskPanel");
		listOfJxTaskPanes.add(getGenomeBrowserTaskPanel());
		global.config("After getGenomeBrowserTaskPanel");
		listOfJxTaskPanes.add(getCustomizedBrowserTracksTaskPanel());
		global.config("After getCustomizedBrowserTracksTaskPanel");
		listOfJxTaskPanes.add(getTreeOperation());
		global.config("After getTreeOperation");
		listOfJxTaskPanes.add(getBranchDisplayTaskPanel());
		global.config("After getBranchDisplayTaskPanel");

		listOfJxTaskPanes.add(getTreeLayoutTaskPanel());

		global.config("After getTreeLayoutTaskPanel");

		listOfJxTaskPanes.add(getVisualEffectsTaskPanel());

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

	public void actionForSaveFile() {
		Component[] components = taskPaneContainer.getComponents();

		List<Boolean> temp = new LinkedList<>();
		for (Component component : components) {
			if (component instanceof JXTaskPane) {
				JXTaskPane cc = (JXTaskPane) component;
				boolean collapsed = cc.isCollapsed();
				temp.add(collapsed);
			}
		}

		LefControlPanelCollapseProperties bean = new LefControlPanelCollapseProperties();
		boolean[] arrary = new boolean[temp.size()];
		for (int i = 0; i < arrary.length; i++) {
			arrary[i] = temp.get(i);
		}
		bean.setIsCollapseArray(arrary);
		try {
			EGPSObjectsUtil.persistentSaveJavaBeanByFastaJSON(bean, new File(PERSISTENT_STORE_PATH));
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	protected JXTaskPane getGenomeBrowserTaskPanel() {
		JXTaskPane taskPane = new JXTaskPane();
		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Genome browser");
		LeftGenomeBrowser panel = new LeftGenomeBrowser(controller);

		controller.setLeftGenomeBrowser(panel);
		taskPane.add(new JScrollPane(panel));
		return taskPane;
	}

	protected JXTaskPane getCustomizedBrowserTracksTaskPanel() {
		JXTaskPane taskPane = new JXTaskPane();
		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Customized browser tracks");
		LeftCustomizedBrowserTracks panel = new LeftCustomizedBrowserTracks(controller);

		taskPane.add(new JScrollPane(panel));
		return taskPane;
	}

	protected JXTaskPane getDebugLayoutPanel() {
		JXTaskPane taskPane = new JXTaskPane();
		taskPane.setCollapsed(false);
		taskPane.setFont(getTitleFont());
		taskPane.setTitle("New debug panel");

		JPanel debugPanel = new SpecificClassLoaderForCGB2dot0().getLeftDebugPanel(controller);
		taskPane.add(new JScrollPane(debugPanel));

		return taskPane;
	}

	protected JXTaskPane getTreeOperation() {
		JXTaskPane taskPane = new JXTaskPane();
		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Tree operation");
		JPanel jPanel = new JPanel(new BorderLayout());
		leftOparetionPanel = new LeftTreeOparetionPanel(controller);
		jPanel.add(leftOparetionPanel, BorderLayout.WEST);

		taskPane.add(new JScrollPane(jPanel));
		return taskPane;
	}

	protected JXTaskPane getDataInfoTaskPanel() {

		JXTaskPane taskPane = new JXTaskPane();
		taskPane.setFont(getTitleFont().deriveFont(Font.BOLD));
		taskPane.setTitle("Data source");

		LeftDataManagerPanel leftDataManagerPanel = new LeftDataManagerPanel(controller);

		taskPane.add(new JScrollPane(leftDataManagerPanel));
		return taskPane;
	}

	private JXTaskPane getColorSchemeTaskPanel() {

		JXTaskPane taskPane = new JXTaskPane();

		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Color scheme");
		JPanel jPanel = new JPanel(new BorderLayout());

		colorSchemePanel = new LeftColorSchemePanel(controller);
		jPanel.add(colorSchemePanel, BorderLayout.WEST);
		taskPane.add(new JScrollPane(jPanel));
		return taskPane;

	}

	protected JXTaskPane getIdentificationNonMutPathTaskPanel() {

		JXTaskPane taskPane = new JXTaskPane();
		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Identification of non-mutated path");
		LeftSelectionPanel leftDebugPanel = new LeftSelectionPanel(controller);
		taskPane.add(new JScrollPane(leftDebugPanel));

		return taskPane;

	}

	protected JXTaskPane getDataOperationTaskPanel() {
		JXTaskPane taskPane = new JXTaskPane();

		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Data operation");
		JPanel jPanel = new JPanel(new BorderLayout());

//		LeftDataOperationPanel filterPanel = new LeftDataOperationPanel(controller);
		leftDataOperationPanel = new SpecificClassLoaderForCGB2dot0().getDataOperationPanel(controller);
		leftDataOperationPanel.setBorder(null);

		// jPanel.add(leftDataOperationPanel, BorderLayout.WEST);

		JScrollPane comp = new JScrollPane(leftDataOperationPanel);
		comp.setBorder(null);
		taskPane.add(comp);
		return taskPane;
	}

	protected JXTaskPane getTreeLayoutTaskPanel() {
		JXTaskPane taskPane = new JXTaskPane();

		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Tree layout");
		JPanel jPanel = new JPanel(new BorderLayout());
		treeLayoutPanel = new LeftTreeLayoutPanel(controller);
		jPanel.add(treeLayoutPanel, BorderLayout.WEST);
		taskPane.add(new JScrollPane(jPanel));

		return taskPane;
	}

	private JXTaskPane getBranchDisplayTaskPanel() {
		JXTaskPane taskPane = new JXTaskPane();

		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Branch display");

		LeftBranchDisplayPanel view = new LeftBranchDisplayPanel(controller);
		taskPane.add(new JScrollPane(view));
		return taskPane;
	}

	private JXTaskPane getVisualEffectsTaskPanel() {
		JXTaskPane taskPane = new JXTaskPane();

		taskPane.setFont(getTitleFont());
		taskPane.setTitle("Visual effects");

		LeftVisualEffectsPanel view = new LeftVisualEffectsPanel(controller);
		taskPane.add(new JScrollPane(view));
		return taskPane;
	}

	public SarsCov2ViewerController getController() {
		return controller;
	}

	public Font getGlobalFont() {
		return controller.getGlobalFont();
	}

	public Font getTitleFont() {
		return controller.getTitleFont();
	}

	public LeftTreeOparetionPanel getLeftOparetionPanel() {
		return leftOparetionPanel;
	}

	public LeftColorSchemePanel getColorSchemePanel() {
		return colorSchemePanel;
	}

	public LeftTreeLayoutPanel getTreeLayoutPanel() {
		return treeLayoutPanel;
	}

	public JPanel getLeftDataOperationPanel() {
		return leftDataOperationPanel;
	}

	public void setLeftDataOperationPanel(JPanel leftDataOperationPanel) {
		this.leftDataOperationPanel = leftDataOperationPanel;
	}

	public void setCustomizedRadioButton() {
		colorSchemePanel.letCustomizedRadioButtonBeSelected();
	}
	
	public void setCustomizedButtonSelected(int beforeRenderingIndex) {
		colorSchemePanel.setButtonSelected(ColorScheme.getColorSchemeAccording2index(beforeRenderingIndex));
	}
}
