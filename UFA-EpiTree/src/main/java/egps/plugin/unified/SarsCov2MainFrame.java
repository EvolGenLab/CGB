package egps.plugin.unified;

import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;

import com.jidesoft.swing.JideTabbedPane;

import egps.common.gui.dialog.SwingDialog;
import egps.common.util.EGPSObjectsUtil;
import egps.common.util.EGPSUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.filter.InfiniteProgressPanel;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.shell.BioMainFrame;

@SuppressWarnings("serial")
public class SarsCov2MainFrame extends JFrame {

	private static SarsCov2MainFrame instance;
	// 软件退出后执行的动作
	private WindowListener windowListener = null;
	// 程序保存的属性
	private Properties properties = null;
	private File propertiesFile = null;

	// glass panel, 用来显示一个等待的圈圈
	protected InfiniteProgressPanel glasspane;
	protected SarsCov2ViewerController controller;

	// 如果在eGPS里面启动，那么这个变量会被赋值，否则就是null
	protected BioMainFrame bioMainFrame;
	/**
	 *  指示是否是开发的情况，有了这个变量之后, 就可以自动打包。
	 *  因为这个插件在eGPS里面和直接命令行单独启动是不一样的启动类。
	 */
	public static boolean isDev = false;

	public final static String JSON_PATH_STRING = egps.shell.Properties.JSON_DIR.concat("/importData.json");

	/**
	 * 为了CGB2.0所使用的方法。
	 * 为什么2.0版本会创建一个 SarsCov2MainFrame的子类，但是所有1.0有很多地方会调用 getInstance() 这个方法。
	 * 所以我们要有一个手动注入一个实例的方法。
	 * @param <T>
	 * @param instance
	 */
	public static<T extends SarsCov2MainFrame> void setInstance(T instance) {
		SarsCov2MainFrame.instance = instance;
	}
	
	public static SarsCov2MainFrame getInstance() {

		if (instance == null) {

			ToolTipManager sharedInstance = ToolTipManager.sharedInstance();
			sharedInstance.setDismissDelay(10000000);
			sharedInstance.setInitialDelay(100);

			try {
				instance = new SarsCov2MainFrame(isDev);
			} catch (Exception e) {
				e.printStackTrace();
			}

		}
		return instance;
	}
	
	/**
	 * 给子类提供的构造函数
	 * @throws Exception
	 */
	protected SarsCov2MainFrame() throws Exception {
		
	}
	
	private SarsCov2MainFrame(boolean isDev) throws Exception {

		if (isDev) {

			Logger global = Logger.getGlobal();
			glasspane = new InfiniteProgressPanel();

			loadProperties();

			global.log(Level.CONFIG, "Start to new the MainTab, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());
			
			NCov19Data<GraphicsNode> phylogeneticTree = NeededResource4SARSCov2.getPhylogeneticTree();
			MainTab loadMainFrame = new MainTab(phylogeneticTree);

			controller = loadMainFrame.getController();
			global.log(Level.CONFIG, "Finish to new the MainTab, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

			add(loadMainFrame);
			setVisible(true);
			setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

			Runnable initializeAction = loadMainFrame.getInitializeAction();
			global.log(Level.CONFIG, "Start to run the getInitializeAction, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());
			initializeAction.run();
			global.log(Level.CONFIG, "Finish to run the getInitializeAction, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());
			
			addWindowListener(getWindowLis());

			Dimension dimension = Toolkit.getDefaultToolkit().getScreenSize();
			glasspane.setBounds(100, 100, (dimension.width) / 2, (dimension.height) / 2);
			setGlassPane(glasspane);

		} else {
			bioMainFrame = BioMainFrame.getInstance();
		}

	}

	public static ImportDataConfigBean getImportDataConfigBean() {
		File file = new File(JSON_PATH_STRING);
		ImportDataConfigBean obtainJavaBeanByFastaJSON = null;
		if (file.exists()) {
			try {
				obtainJavaBeanByFastaJSON = EGPSObjectsUtil.obtainJavaBeanByFastaJSON(ImportDataConfigBean.class, file);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		if (obtainJavaBeanByFastaJSON == null) {
			obtainJavaBeanByFastaJSON = new ImportDataConfigBean();
		}
		return obtainJavaBeanByFastaJSON;
	}

	public void glassPaneStart() {
		if (bioMainFrame == null) {
			if (glasspane != null) {
				glasspane.start();
			}
		} else {
			bioMainFrame.glassPaneStart();
		}

	}

	public void glassPaneStop() {
		if (bioMainFrame == null) {
			if (glasspane != null) {
				glasspane.stop();
			}
		} else {
			bioMainFrame.glassPaneStop();
		}
	}

	protected void loadProperties() throws Exception {
		final String PROPERTY_WIDTH = "eGPS_WIDTH";
		final String PROPERTY_HEIGHT = "eGPS_HEIGHT";
		final String PROPERTY_X = "eGPS_X";
		final String PROPERTY_Y = "eGPS_Y";
		final String PROPERTIES_FILE = "egps.config.properties";
		properties = new Properties();
		propertiesFile = new File("config" + File.separator + PROPERTIES_FILE);
		if (!propertiesFile.exists()) {
			propertiesFile.createNewFile();
		}
		properties.load(new FileInputStream(propertiesFile));
		if (properties == null) {
			return;
		}
		setLookandFeel();
		String width = properties.getProperty(PROPERTY_WIDTH);
		String height = properties.getProperty(PROPERTY_HEIGHT);
		if (width != null && height != null) {
			setSize(Integer.parseInt(width), Integer.parseInt(height));
		}
		String lx = properties.getProperty(PROPERTY_X);
		String ly = properties.getProperty(PROPERTY_Y);
		if (lx != null && ly != null) {
			setLocation(Integer.parseInt(lx), Integer.parseInt(ly));
		}
	}

	private void setLookandFeel() throws Exception {
		final String PROPERTY_LOOK_AND_FEEL = "eGPS_LOOK_AND_FEEL";
		String lnf = properties.getProperty(PROPERTY_LOOK_AND_FEEL);
		String osName = System.getProperty("os.name");
		if (osName.startsWith("Mac OS")) {
			UIManager.setLookAndFeel("com.apple.laf.AquaLookAndFeel");
		} else {
			if (lnf == null) {
				UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
			} else {
				UIManager.setLookAndFeel("com.sun.java.swing.plaf.windows.WindowsLookAndFeel");
			}
		}
		SwingUtilities.updateComponentTreeUI(this);
	}

	/**
	 * 
	 * 软件图形界面关闭前执行的操作
	 */
	protected WindowListener getWindowLis() {
		if (windowListener == null) {
			windowListener = new WindowAdapter() {
				@Override
				public void windowClosing(WindowEvent e) {
					
					
					saveProperties();
					controller.closeTab();
					System.exit(0);
				}
			};
		}
		return windowListener;
	}

	private void saveProperties() {
		if (properties == null || propertiesFile == null) {
			return;
		}
		final String PROPERTY_LOOK_AND_FEEL = "eGPS_LOOK_AND_FEEL";
		final String PROPERTY_WIDTH = "eGPS_WIDTH";
		final String PROPERTY_HEIGHT = "eGPS_HEIGHT";
		final String PROPERTY_X = "eGPS_X";
		final String PROPERTY_Y = "eGPS_Y";

		properties.setProperty(PROPERTY_WIDTH, Integer.toString(getWidth()));
		properties.setProperty(PROPERTY_HEIGHT, Integer.toString(getHeight()));
		properties.setProperty(PROPERTY_X, Integer.toString(getX()));
		properties.setProperty(PROPERTY_Y, Integer.toString(getY()));
		properties.setProperty(PROPERTY_LOOK_AND_FEEL, UIManager.getLookAndFeel().getClass().getName());
		try {
			properties.store(new FileOutputStream(propertiesFile), null);
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public static void launchCGB(ImportDataConfigBean bean) {
		if (bean == null) {
			return;
		}

		new Thread(() -> {
			SarsCov2MainFrame.getInstance();
		}).start();
	}

	public static void runCGBinEGPS(ImportDataConfigBean bean) {
		BioMainFrame instance = BioMainFrame.getInstance();
		SwingUtilities.invokeLater(() -> {
			// 在eGPS环境里面需要移除背后的 Tab
			JideTabbedPane tabbedPane = instance.getTabbedPane();
			tabbedPane.remove(tabbedPane.getSelectedIndex());
		});
		new Thread(() -> {
			

			boolean importDataFromWeb = bean.importDataFromWeb;
			String lastPath = bean.getFilePaths().getLast();
			
			//选择不弹出对话框，事先选择了本地文件，同时又删除了这个本地文件，那么就没法进入系统了。
			if (!importDataFromWeb) {
				File file = new File(lastPath);
				if (!file.exists()) {
					bean.setShowDataChosenDialog(true);
					bean.getFilePaths().remove(lastPath);
					try {
						EGPSObjectsUtil.persistentSaveJavaBeanByFastaJSON(bean, new File(SarsCov2MainFrame.JSON_PATH_STRING));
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

			MainTab mainTab = null;
			try {
				NCov19Data<GraphicsNode> phylogeneticTree = NeededResource4SARSCov2.getPhylogeneticTree();
				mainTab = new MainTab(phylogeneticTree);
			} catch (Exception e) {
				instance.glassPaneStop();
				e.printStackTrace();
				return;
			}

			final MainTab pluginOfView = mainTab;
			String currentName = pluginOfView.getTabName();
			SwingUtilities.invokeLater(() -> {
				JideTabbedPane tabbedPane = instance.getTabbedPane();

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
		//一次性创建PrintStream输出流
//		try {
//			PrintStream ps = new PrintStream(new FileOutputStream("C:\\Users\\yjn\\Desktop\\旧代码\\test.txt"));
//			System.setOut(ps);
//		} catch (FileNotFoundException e) {
//			e.printStackTrace();
//		}
		
		ImportDataConfigBean importBean = getImportDataConfigBean();
		SarsCov2MainFrame.isDev = true;

		if (importBean.isShowDataChosenDialog()) {
			try {

				ImportDataDialog dialog = null;
				dialog = new ImportDataDialog(importBean, null, false);
				dialog.setLocationRelativeTo(null);
				dialog.setVisible(true);
			} catch (Exception e) {
				e.printStackTrace();
			}
		} else {
			// 配置获取文件内容的代码
			NeededResource4SARSCov2.setIsImportDataFromWebOrLocalFile(importBean,
					importBean.getFilePaths().getLast());
			launchCGB(importBean);
			
		}


		
		
		// Directly launch CGB
//		launchCGB(importBean);
	}
}
