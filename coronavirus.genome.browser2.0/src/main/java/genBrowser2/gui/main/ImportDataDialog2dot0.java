package genBrowser2.gui.main;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JFrame;

import egps.common.gui.dialog.SwingDialog;
import egps.plugin.unified.ImportDataConfigBean;
import egps.plugin.unified.ImportDataDialog;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.model.minimalism.TextLogHandler;
import genBrowser2.server.getsampletree.SampleResults;

@SuppressWarnings("serial")
public class ImportDataDialog2dot0 extends ImportDataDialog {

	// 这里不用 static, 因为就是要让这个logger随着这个Dialog消亡
	protected final Logger logger;
	protected TextLogHandler textLogHandler;

	public ImportDataDialog2dot0(ImportDataConfigBean bean, JFrame frame, boolean modal) {
		super(bean, frame, modal);

		/**
		 * 这里配置一个专用的日志类，这个日志类可以输出到textArea。
		 * 如果其它类有输出到textArea的需求，那么就可以用这个logger，通过Logger.getLogger("yourName");
		 * 来指定这个logger。
		 * 
		 */
		// 获取日志记录器对象
		logger = Logger.getLogger(ImportDataDialog2dot0.class.getName());

		// 设置记录器的日志级别为ALL
		logger.setLevel(Level.ALL);

		textLogHandler = new TextLogHandler(textArea);
		textLogHandler.setLevel(Level.ALL);
		logger.addHandler(textLogHandler);

		// 移除抽样数据选择checkBox
		contentPanel.remove(importSampleTreeCkbox);
	}

	@Override
	protected void execute4OKbutton() {
		Thread thread = new Thread() {
			@Override
			public void run() {
				try {

					saveConfigurations();

				} catch (IOException e1) {
					SwingDialog.showErrorMSGDialog(null, "Launch error", e1.getMessage());

					// 运行失败，OK按钮应该可按
					okButton.setEnabled(true);
					return;
				}

				textLogHandler.initializeTotalCount(globalBean.isImportDataFromWeb());
				SampleResults sample = null;
				try {
					sample = NeededResource4CGB2dot0.initializeTheSoftware(logger);
				} catch (Exception e) {

					e.printStackTrace();
					SwingDialog.showErrorMSGDialog(null, "Launch error", e.getMessage());
					dispose();
					// 运行失败，OK按钮应该可按
					okButton.setEnabled(true);
					return;
				}
				// ========

				logger.info(
						"Finish to generate sample node.\n\tDispatch an independent thread to get leaf state properties. \n\tPlease wait to see GUI. ");

				if (GenBrowser2MainFrame.isDev) {
					try {
						GenBrowser2MainFrame genBrowser2MainFrame = new GenBrowser2MainFrame(GenBrowser2MainFrame.isDev,
								sample);
						SarsCov2MainFrame.setInstance(genBrowser2MainFrame);
					} catch (Exception e1) {
						e1.printStackTrace();

						// 运行失败，OK按钮应该可按
						okButton.setEnabled(true);
						return;
					}
				} else {
					GenBrowser2MainFrame.runCGBinEGPS(globalBean, sample);
				}

				logger.removeHandler(textLogHandler);
				dispose();

			}
		};

		thread.start();

	}

	protected List<String> getTooltip4LocalDataImportHelpIcon() {
		List<String> strings = new ArrayList<>();
		strings.add("Please import a zip file containing:");
		strings.add("mainData*.txt and accessionNumbers*.txt");

		return strings;

	}
}
