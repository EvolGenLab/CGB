package genBrowser2.gui.main;

import java.awt.Dimension;
import java.awt.Toolkit;
import java.io.File;
import java.io.IOException;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import com.jidesoft.swing.JideTabbedPane;

import egps.common.gui.dialog.SwingDialog;
import egps.common.util.EGPSObjectsUtil;
import egps.module.ncov.gui.filter.InfiniteProgressPanel;
import egps.plugin.unified.ImportDataConfigBean;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.shell.BioMainFrame;
import genBrowser2.server.getsampletree.SampleResults;

@SuppressWarnings("serial")
public class GenBrowser2MainFrame extends SarsCov2MainFrame {

	public static boolean isDebug = false;

	protected GenBrowser2MainFrame(boolean isDev) throws Exception {
		throw new UnsupportedOperationException("Sorry, for the CGB2.0, you need to start with another constructor.");

	}

	protected GenBrowser2MainFrame(boolean isDev, SampleResults sample) throws Exception {

		if (isDev) {
			Logger global = Logger.getGlobal();
			glasspane = new InfiniteProgressPanel();

			loadProperties();

			global.log(Level.CONFIG, "Start to new the MainTab.");

			GenBrowser2ContentPanel loadMainFrame = new GenBrowser2ContentPanel(
					NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME, sample);

			controller = loadMainFrame.getController();
			global.log(Level.CONFIG, "Finish to new the MainTab");

			add(loadMainFrame);
			setVisible(true);

			// initializeAction.run();
			// 先不考虑下面的基因组，将树先做好
			SwingUtilities.invokeLater(() -> {
				controller.getGlobalPhylogeneticTreePanel().initializeLeftPanel();
			});

			addWindowListener(getWindowLis());

			Dimension dimension = Toolkit.getDefaultToolkit().getScreenSize();
			glasspane.setBounds(100, 100, (dimension.width) / 2, (dimension.height) / 2);
			setGlassPane(glasspane);

		} else {
			bioMainFrame = BioMainFrame.getInstance();

		}

		// 对一些属性类，清楚缓存，释放资源
		ResourceBundle.clearCache();
	}

	public static void runCGBinEGPS(ImportDataConfigBean bean, SampleResults sample) {

		BioMainFrame instance = BioMainFrame.getInstance();
		SwingUtilities.invokeLater(() -> {
			// 在eGPS环境里面需要移除背后的 Tab
			JideTabbedPane tabbedPane = instance.getTabbedPane();
			tabbedPane.remove(tabbedPane.getSelectedIndex());
		});
		new Thread(() -> {

			boolean importDataFromWeb = bean.importDataFromWeb;
			String lastPath = bean.getFilePaths().getLast();

			// 选择不弹出对话框，事先选择了本地文件，同时又删除了这个本地文件，那么就没法进入系统了。
			if (!importDataFromWeb) {
				File file = new File(lastPath);
				if (!file.exists()) {
					bean.setShowDataChosenDialog(true);
					bean.getFilePaths().remove(lastPath);
					try {
						EGPSObjectsUtil.persistentSaveJavaBeanByFastaJSON(bean,
								new File(SarsCov2MainFrame.JSON_PATH_STRING));
					} catch (IOException e) {
						e.printStackTrace();
					}

					JFrame jFrame = null;
					if (!SarsCov2MainFrame.isDev) {
						jFrame = BioMainFrame.getInstance();
					}
					SwingDialog.showErrorMSGDialog(jFrame, "Launch error",
							"Failed to load input data, file ".concat(file.getName()).concat(" not exists."));
					return;
				}
			}

			instance.glassPaneStart();

			GenBrowser2ContentPanel mainTab = null;
			try {
				mainTab = new GenBrowser2ContentPanel(NeededResource4CGB2dot0.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME,
						sample);
			} catch (Exception e) {
				instance.glassPaneStop();
				e.printStackTrace();
				return;
			}

			final GenBrowser2ContentPanel pluginOfView = mainTab;
			String currentName = pluginOfView.getTabName();
			SwingUtilities.invokeLater(() -> {

				JideTabbedPane tabbedPane = instance.getTabbedPane();
				instance.getTabbedPane();
				tabbedPane.add(currentName, pluginOfView);
				tabbedPane.setSelectedComponent(pluginOfView);
				tabbedPane.getSelectedComponent().requestFocus();
				Runnable initializeAction = pluginOfView.getInitializeAction();
				if (initializeAction != null) {
					initializeAction.run();
					instance.glassPaneStop();
				}

			});

		}).start();
	}

	public static void main(String[] args) {
		
		// 控制台日志输出到System.out
		
		ImportDataConfigBean importBean = getImportDataConfigBean();

		GenBrowser2MainFrame.isDev = true;

		try {
			ImportDataDialog2dot0 dialog = new ImportDataDialog2dot0(importBean, null, false);
			dialog.setLocationRelativeTo(null);
			dialog.setVisible(true);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
