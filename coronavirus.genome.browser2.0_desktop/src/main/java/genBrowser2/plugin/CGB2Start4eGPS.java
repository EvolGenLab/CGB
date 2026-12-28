package genBrowser2.plugin;

import java.awt.Color;
import java.util.logging.Logger;

import javax.swing.JLabel;
import javax.swing.JPanel;

import egps.SarsCov2Icons;
import egps.common.model.datatransfer.ThreeTuple;
import egps.plugin.unified.ImportDataConfigBean;
import egps.shell.BioMainFrame;
import egps.shell.interfaces.module.IModulesCommon;
import egps.shell.interfaces.module.ViewOfEGPSPlugin;
import genBrowser2.gui.main.GenBrowser2MainFrame;
import genBrowser2.gui.main.ImportDataDialog2dot0;
import genBrowser2.gui.main.NeededResource4CGB2dot0;
import genBrowser2.server.getsampletree.SampleResults;

public class CGB2Start4eGPS extends JPanel implements ViewOfEGPSPlugin {

	private IModulesCommon controller = new IModulesCommon() {

		@Override
		public void saveViewPanelAs() {

		}

		@Override
		public void printViewPanel() {

		}

		@Override
		public boolean isSaveable() {
			return false;
		}

		@Override
		public boolean isPrintable() {
			return false;
		}

		@Override
		public String[] getTeamAndAuthors() {
			return null;
		}

		@Override
		public void changeToThisTab() {

		}
	};

	public CGB2Start4eGPS() {
		JLabel jLabel = new JLabel(SarsCov2Icons.get("logo.png"));
		jLabel.setBackground(Color.white);
		// Border createRaisedSoftBevelBorder =
		// BorderFactory.createRaisedSoftBevelBorder();
		jLabel.setOpaque(true);
		add(jLabel);

		setBackground(Color.white);

		add(new JLabel("eGPS"));
	}

	@Override
	public IModulesCommon getController() {
		return controller;
	}

	@Override
	public String getTabName() {
		return "Coronavirus GenBrowser 2";
	}

	@Override
	public Runnable getInitializeAction() {
		Runnable runnable = new Runnable() {

			@Override
			public void run() {
				ImportDataConfigBean importBean = GenBrowser2MainFrame.getImportDataConfigBean();

				if (importBean.isShowDataChosenDialog()) {

					ImportDataDialog2dot0 dialog = new ImportDataDialog2dot0(importBean, BioMainFrame.getInstance(),
							true);
					dialog.setLocationRelativeTo(BioMainFrame.getInstance());
					dialog.setVisible(true);

				} else {
					// 在eGPS启动且不显示DataChosenDialog时会进入此处
					NeededResource4CGB2dot0.setIsImportDataFromWebOrLocalFile(importBean,
							importBean.getFilePaths().getLast());

					SampleResults sample = null;
					try {
						sample = NeededResource4CGB2dot0.initializeTheSoftware(Logger.getGlobal());
					} catch (Exception e) {
						e.printStackTrace();
					}
					GenBrowser2MainFrame.runCGBinEGPS(importBean, sample);
				}

			}
		};

		return runnable;
	}

	@Override
	public ThreeTuple<Boolean, String, String> shouldUpdate() {
		return new ThreeTuple<Boolean, String, String>(false, null, null);
	}

}
