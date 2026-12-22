package egps.readonlydata;

import java.lang.reflect.Constructor;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import javax.swing.JPanel;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.dialog.TreePopupMenu;
import egps.module.ncov.gui.filter.LeftDataOperationPanel;
import egps.module.ncov.gui.genome.Ncov2019GenomeBarPlot;
import egps.module.ncov.gui.tracing.SequenceTraceabilityGUI;
import egps.module.ncov.gui.tree.LeftControlPanelContainner;
import egps.module.ncov.gui.tree.LeftDebugPanel;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.layout.rectangular.RectPhyloLayout;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;

public class SpecificClassLoaderForCGB2dot0 {

	private ResourceBundle bundle;

	public SpecificClassLoaderForCGB2dot0() {

		try {
			bundle = ResourceBundle.getBundle("genBrowser2.resource.specificClassesForCGB2dot0");
		} catch (MissingResourceException e) {
			// nothing to do
		}
	}

	private String getLeftDebugPanelClassString() {
		if (bundle == null) {
			return null;
		}
		final String key = "egps.cgb.debug.panel.class";
		if (!bundle.containsKey(key)) {
			return null;
		}

		String string = bundle.getString(key);
		return string;
	}

	private String getDataOperationPanelClassString() {
		if (bundle == null) {
			return null;
		}
		final String key = "egps.cgb.data.operation.panel.class";
		if (!bundle.containsKey(key)) {
			return null;
		}

		String string = bundle.getString(key);
		return string;
	}

	private String getLeftControlPanelClassString() {
		if (bundle == null) {
			return null;
		}
		final String key = "egps.cgb.leftcontrol.panel.class";
		if (!bundle.containsKey(key)) {
			return null;
		}

		String string = bundle.getString(key);
		return string;
	}

	private String getTreePropertiesClassString() {
		if (bundle == null) {
			return null;
		}
		final String key = "egps.cgb.tree.properties.class";
		if (!bundle.containsKey(key)) {
			return null;
		}

		String string = bundle.getString(key);
		return string;
	}

	private String getRightClickPopupMenuClassString() {
		if (bundle == null) {
			return null;
		}
		final String key = "egps.cgb.popmenu.class";
		if (!bundle.containsKey(key)) {
			return null;
		}

		String string = bundle.getString(key);
		return string;
	}

	private String getRectPhyloLayoutClassString() {
		if (bundle == null) {
			return null;
		}
		final String key = "egps.cgb.rectphylolayout.class";
		if (!bundle.containsKey(key)) {
			return null;
		}

		String string = bundle.getString(key);
		return string;
	}

	private String getTracingPanelClassString() {
		if (bundle == null) {
			return null;
		}
		final String key = "egps.cgb.tracing.panel.class";
		if (!bundle.containsKey(key)) {
			return null;
		}

		String string = bundle.getString(key);
		return string;
	}
	
	private String getBarPlotClassString() {
		if (bundle == null) {
			return null;
		}
		final String key = "egps.cgb.genome.barplot.class";
		if (!bundle.containsKey(key)) {
			return null;
		}

		String string = bundle.getString(key);
		return string;
	}
	

	public JPanel getLeftDebugPanel(SarsCov2ViewerController controller) {
		String property = getLeftDebugPanelClassString();

		JPanel ret = null;

		if (property == null) {
			LeftDebugPanel leftDebugPanel = new LeftDebugPanel(controller);
			ret = leftDebugPanel;

		} else {
			JPanel debugPanel = null;
			try {
				@SuppressWarnings("unchecked")
				Class<JPanel> panel = (Class<JPanel>) Class.forName(property);
				Constructor<JPanel> constructor = panel.getConstructor(SarsCov2ViewerController.class);
				debugPanel = constructor.newInstance(controller);
			} catch (Exception e) {
				throw new java.lang.InternalError(e);
			}

			ret = debugPanel;
		}

		return ret;
	}

	public JPanel getDataOperationPanel(SarsCov2ViewerController controller) {
		String property = getDataOperationPanelClassString();

		JPanel ret = null;

		if (property == null) {
			LeftDataOperationPanel leftDataOperationPanel = new LeftDataOperationPanel(controller);
			ret = leftDataOperationPanel;

		} else {
			JPanel leftDataOperationPanel = null;
			try {
				@SuppressWarnings("unchecked")
				Class<JPanel> panel = (Class<JPanel>) Class.forName(property);
				Constructor<JPanel> constructor = panel.getConstructor(SarsCov2ViewerController.class);
				leftDataOperationPanel = constructor.newInstance(controller);
			} catch (Exception e) {
				throw new java.lang.InternalError(e);
			}

			ret = leftDataOperationPanel;
		}

		return ret;
	}

	public SequenceTraceabilityGUI getTracingPanel(SarsCov2ViewerController controller) {
		String property = getTracingPanelClassString();

		SequenceTraceabilityGUI ret = null;

		if (property == null) {
			SequenceTraceabilityGUI tracingPanel = new SequenceTraceabilityGUI(controller);
			ret = tracingPanel;

		} else {
			SequenceTraceabilityGUI tracingPanel = null;
			try {
				@SuppressWarnings("unchecked")
				Class<SequenceTraceabilityGUI> panel = (Class<SequenceTraceabilityGUI>) Class.forName(property);
				Constructor<SequenceTraceabilityGUI> constructor = panel.getConstructor(SarsCov2ViewerController.class);
				tracingPanel = constructor.newInstance(controller);
			} catch (Exception e) {
				throw new java.lang.InternalError(e);
			}

			ret = tracingPanel;
		}

		return ret;
	}
	
	public Ncov2019GenomeBarPlot getBarPlot(Ncov2019GenomeMain genomeMain) {
		String property = getBarPlotClassString();

		Ncov2019GenomeBarPlot ret = null;

		if (property == null) {
			Ncov2019GenomeBarPlot tracingPanel = new Ncov2019GenomeBarPlot(genomeMain);
			ret = tracingPanel;

		} else {
			Ncov2019GenomeBarPlot tracingPanel = null;
			try {
				@SuppressWarnings("unchecked")
				Class<Ncov2019GenomeBarPlot> barPlot = (Class<Ncov2019GenomeBarPlot>) Class.forName(property);
				Constructor<Ncov2019GenomeBarPlot> constructor = barPlot.getConstructor(Ncov2019GenomeMain.class);
				tracingPanel = constructor.newInstance(genomeMain);
			} catch (Exception e) {
				throw new java.lang.InternalError(e);
			}

			ret = tracingPanel;
		}

		return ret;
	}

	public JPanel getLeftControlPanel(SarsCov2ViewerController controller) {
		String property = getLeftControlPanelClassString();

		JPanel ret = null;

		if (property == null) {
			LeftControlPanelContainner leftControlPanelContainner = new LeftControlPanelContainner(controller);
			ret = leftControlPanelContainner;

		} else {
			JPanel leftControlPanelContainner = null;
			try {
				@SuppressWarnings("unchecked")
				Class<JPanel> panel = (Class<JPanel>) Class.forName(property);
				Constructor<JPanel> constructor = panel.getConstructor(SarsCov2ViewerController.class);
				leftControlPanelContainner = constructor.newInstance(controller);
			} catch (Exception e) {
				throw new java.lang.InternalError(e);
			}

			ret = leftControlPanelContainner;
		}

		return ret;
	}

	public TreePopupMenu getRightClickPopupMenuClassInstance(SarsCov2ViewerController controller) {
		TreePopupMenu treePopupMenu;
		String property = getRightClickPopupMenuClassString();
		if (property == null) {
			treePopupMenu = new TreePopupMenu(controller);
		} else {
			try {
				@SuppressWarnings("unchecked")
				Class<TreePopupMenu> popMenu = (Class<TreePopupMenu>) Class.forName(property);
				Constructor<TreePopupMenu> constructor = popMenu.getConstructor(SarsCov2ViewerController.class);
				treePopupMenu = constructor.newInstance(controller);
			} catch (Exception e) {
				throw new java.lang.InternalError(e);
			}

		}

		return treePopupMenu;
	}

	@SuppressWarnings("unchecked")
	public TreeLayoutProperties getTreeLayoutPropertiesClassInstance(SarsCov2ViewerController controller,
			GraphicsNode root) throws Exception {
		TreeLayoutProperties treeLayoutProperties;
		String property = getTreePropertiesClassString();
		if (property == null) {
			treeLayoutProperties = new TreeLayoutProperties(controller, root);

		} else {
			Class<TreeLayoutProperties> popMenu = (Class<TreeLayoutProperties>) Class.forName(property);
			Constructor<TreeLayoutProperties> constructor = popMenu.getConstructor(SarsCov2ViewerController.class,
					GraphicsNode.class);
			treeLayoutProperties = constructor.newInstance(controller, root);

		}

		return treeLayoutProperties;
	}

}
