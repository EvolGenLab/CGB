package egps.plugin.unified;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;

import com.jidesoft.swing.JideSplitPane;
import com.jidesoft.swing.JideTabbedPane;

import egps.SarsCov2Icons;
import egps.bosscode.GetSequence;
import egps.common.gui.dialog.SwingDialog;
import egps.common.io.WebReaderUtil;
import egps.common.model.datatransfer.ThreeTuple;
import egps.common.model.datatransfer.TwoTuple;
import egps.common.util.EGPSUtil;
import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.mutationfreq.MutaionFrequency;
import egps.module.ncov.calculator.mutationfreq.MutationFrequencyTooltip;
import egps.module.ncov.dialog.TreePopupMenu;
import egps.module.ncov.gui.ITabChanged;
import egps.module.ncov.gui.acknowledgement.AcknowledgementPanel;
import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;
import egps.module.ncov.gui.nonneutralevo.nonNeutralEvoPanel;
import egps.module.ncov.gui.tracing.SequenceTraceabilityGUI;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.AnnotationsProperties4LinageType;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.readonlydata.SpecificClassLoaderForCGB2dot0;
import egps.shell.interfaces.module.ViewOfEGPSPlugin;

/**
 * <pre>
 * |---------------------------------------------------------------|
 * |mainSplitPanel              |                                  |
 * |                            |                                  |
 * |LeftControlPanelContainner  |  rightSplitPane                  |
 * |                            |                                  |
 * |                            |  tabbedPhylogeneticTreePane      | 
 * |                            |                                  |
 * |                            | ---------------------------------|
 * |                            |                                  |
 * |                            |  tabbedAnalysisPanel             | 
 * |---------------------------------------------------------------|
 * 
 * </pre>
 * 
 * @author yudalang
 *
 */
public class MainTab extends JPanel implements ViewOfEGPSPlugin {

	private static final long serialVersionUID = -5245752663399395101L;

	protected SarsCov2ViewerController controller;

	protected JideTabbedPane tabbedPhylogeneticTreePane;
	private JideTabbedPane tabbedAnalysisPanel;

	private Ncov2019GenomeDataModel dataModel;
	private Font defaultFont;
	private MutaionFrequency mutaionFrequency;

	protected Logger global = Logger.getLogger(getClass().getName());

	protected MainTab() throws Exception {
		setLayout(new BorderLayout());
	}

	public MainTab(NCov19Data<GraphicsNode> phylogeneticTree) throws Exception {
		this();

		global.log(Level.CONFIG, "Start to initializeITreeViewMain(), memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		List<TwoTuple<String, String>> mutationRateValues = phylogeneticTree.getMutationRateValues();
		String dateString = phylogeneticTree.getDateString();
		GraphicsNode graphicsRootNode = phylogeneticTree.getGraphicsRootNode();

		initializeITreeViewMain(mutationRateValues, dateString, graphicsRootNode);
		global.log(Level.CONFIG, "Finish to initializeITreeViewMain(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
	}

	protected void initializeITreeViewMain(List<TwoTuple<String, String>> mutationRateValues, String dateString,
			GraphicsNode root) throws Exception {

		controller = new SarsCov2ViewerController(this);

		controller.setMutationRateValues(mutationRateValues);
		defaultFont = SarsCov2ViewerController.getGlobalFont();

		SpecificClassLoaderForCGB2dot0 specificClassLoaderForCGB2dot0 = new SpecificClassLoaderForCGB2dot0();
		TreePopupMenu treePopupMenu = specificClassLoaderForCGB2dot0.getRightClickPopupMenuClassInstance(controller);

		global.log(Level.CONFIG, "Start to new TreeLayoutProperties(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		TreeLayoutProperties treeLayoutProperties = specificClassLoaderForCGB2dot0
				.getTreeLayoutPropertiesClassInstance(controller, root);

		global.log(Level.CONFIG, "Finish to new TreeLayoutProperties(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		treeLayoutProperties.setUpdateDateString(dateString);

		controller.setTreeLayoutProperties(treeLayoutProperties);
		treeLayoutProperties.setTreePopupMenu(treePopupMenu);

		global.log(Level.CONFIG, "Start to new PhylogeneticTreePanel(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		// yyudalang产生这个global phylogenetic tree panel的方法
		// 要在LeftControlPanelContainner初始化之前调用
		PhylogeneticTreePanel phylogeneticTreePanel = generateGlobalPhylogeneticTreePanel(
				treeLayoutProperties.getRoot());
		global.log(Level.CONFIG, "Finish to new PhylogeneticTreePanel(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		controller.setGlobalPhylogeneticTreePanel(phylogeneticTreePanel);

		global.log(Level.CONFIG, "Start to new Ncov2019GenomeDrawProperties(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		Ncov2019GenomeDrawProperties drawProperties = new Ncov2019GenomeDrawProperties();
		dataModel = new Ncov2019GenomeDataModel();
		global.log(Level.CONFIG, "Finish to new Ncov2019GenomeDrawProperties(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		global.log(Level.CONFIG, "Start to new GetSequence(), memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());
		GetSequence getSequence = new GetSequence();
		try {
			getSequence.setGetSequence();
		} catch (Exception e) {
			e.printStackTrace();
		}
		global.log(Level.CONFIG, "Finish to new GetSequence(), memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		dataModel.setSequence(getSequence);

		global.log(Level.CONFIG, "Finish to dataModel.setSequence(getSequence), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		controller.setNcov2019GenomeDrawProperties(drawProperties);
		controller.setNcov2019GenomeDataModel(dataModel);

		global.log(Level.CONFIG, "After two setting process, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		// 初始化突变频率的track
		initailizeMutFreqTrackData(drawProperties);

		global.log(Level.CONFIG, "Start to initialize others, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		int constrainedFromLocation = NeededResource4SARSCov2.analysisStartPos;
		controller.setConstrainedFromLocation(constrainedFromLocation);
		int constrainedToLocation = NeededResource4SARSCov2.analysisEndPos;
		controller.setConstrainedToLocation(constrainedToLocation);

		dataModel.setSimPlotData(TreePropertyCalculator.getSimplotData(getSequence, 50, 200));

		global.log(Level.CONFIG, "Check point1 to initialize others, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		JSplitPane mainSplitPane = getMainSplitPane();
		global.log(Level.CONFIG, "Check point1.1.1 after getting getMainSplitPane(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		// 这个方法要在generateGlobalTree方法中调用
//		mainSplitPane.setLeftComponent(new LeftControlPanelContainner(controller));
		mainSplitPane.setLeftComponent(new SpecificClassLoaderForCGB2dot0().getLeftControlPanel(controller));

		global.log(Level.CONFIG, "Check point1.1.2 after new LeftControlPanelContainner(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		JSplitPane rightSplitPane = getRightSplitPane();
		global.log(Level.CONFIG, "Check point1.1 after getting getRightSplitPane(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		tabbedPhylogeneticTreePane = new JideTabbedPane();
		tabbedPhylogeneticTreePane.setTabShape(JideTabbedPane.SHAPE_OFFICE2003);
		tabbedPhylogeneticTreePane.setTabPlacement(JideTabbedPane.TOP);
		tabbedPhylogeneticTreePane.setTabColorProvider(JideTabbedPane.ONENOTE_COLOR_PROVIDER);
		tabbedPhylogeneticTreePane.setTabEditingAllowed(true);

		tabbedPhylogeneticTreePane.setSelectedTabFont(SarsCov2ViewerController.getGlobalFont());
		tabbedPhylogeneticTreePane.addTab("Phylogeny", SarsCov2Icons.get("global.png"), phylogeneticTreePanel,
				"The global phylegenetic tree of total 2019nCov genomes");
		tabbedPhylogeneticTreePane.setTabClosableAt(0, false);
		tabbedPhylogeneticTreePane.setShowCloseButtonOnTab(true);
		tabbedPhylogeneticTreePane.setBoldActiveTab(true);

		// tabbedPhylogeneticTreePane.setTabAlignment(JideTabbedPane.CENTER);

		JButton downLoadButton = new JButton("Download data");
		downLoadButton.setFont(defaultFont);
		downLoadButton.setIcon(SarsCov2Icons.get("download.png"));
		downLoadButton.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				boolean desktopSupported = Desktop.isDesktopSupported();
				if (desktopSupported) {
					try {
						Desktop.getDesktop().browse(new URI(NeededResource4SARSCov2.DATASOURCE_STRING));
					} catch (IOException | URISyntaxException e1) {
						e1.printStackTrace();
					}
				}
			}

		});
		JPanel tabTrailingJPanel = new JPanel();
		tabTrailingJPanel.add(downLoadButton);

		JButton acknowledgementButton = getAcknowledgeMentButton();
		global.log(Level.CONFIG, "Check point1.2 after getAcknowledgeMentButton(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		tabTrailingJPanel.add(acknowledgementButton);
		tabbedPhylogeneticTreePane.setTabTrailingComponent(tabTrailingJPanel);

		rightSplitPane.setLeftComponent(tabbedPhylogeneticTreePane);

		global.log(Level.CONFIG, "Check point2 to initialize others, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		tabbedAnalysisPanel = new JideTabbedPane();
		tabbedAnalysisPanel.setTabShape(JideTabbedPane.SHAPE_OFFICE2003);
		tabbedAnalysisPanel.setTabPlacement(JideTabbedPane.TOP);
		tabbedAnalysisPanel.setTabColorProvider(JideTabbedPane.ONENOTE_COLOR_PROVIDER);
		
		tabbedAnalysisPanel.setSelectedTabFont(SarsCov2ViewerController.getGlobalFont());
		tabbedAnalysisPanel.setBoldActiveTab(true);

		// Deal with tabs
		tabbedAnalysisPanel.addTab("Genome browser", SarsCov2Icons.get("dna.png"), getGemomePaintPane(),
				"Track-view of SARS-CoV-2 genome structure, allele frequency, et al.");
//		jideTabbedPane.addTab("Non-neutral evolution", SarsCov2Icons.get("mutatiionRate.png"),
//				new MutationRateOld(sarsCov2Data.getMutationRateValues(), sarsCov2Data.getMutationRateHeader()),
//				"Display and explore the mutation rate of 2019nCov genomes!");

		addNonNeutralEvoPanel();

//		tabbedAnalysisPanel.addTab("Lineage tracing", SarsCov2Icons.get("tracing.png"),
//				new SequenceTraceabilityGUI(controller), "To reveals dynamics of local and global transmission.");
		
		SequenceTraceabilityGUI tracingPanel=new SpecificClassLoaderForCGB2dot0().getTracingPanel(controller);
		tabbedAnalysisPanel.addTab("Lineage tracing", SarsCov2Icons.get("tracing.png"),
				tracingPanel, "To reveals dynamics of local and global transmission.");

		tabbedAnalysisPanel.addChangeListener(e -> {
			Object source = e.getSource();
			JideTabbedPane tabbedPane = (JideTabbedPane) source;
			Component selectedComponent = tabbedPane.getSelectedComponent();
			if (selectedComponent instanceof ITabChanged) {
				((ITabChanged) selectedComponent).action4tabChanged();

			}
		});

		global.log(Level.CONFIG, "Check point3 to initialize others, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());
		rightSplitPane.setRightComponent(tabbedAnalysisPanel);

		mainSplitPane.setRightComponent(rightSplitPane);

		// 添加属性变化监听器
		rightSplitPane.addPropertyChangeListener(new PropertyChangeListener() {
			@Override
			public void propertyChange(PropertyChangeEvent evt) {
				if (JSplitPane.DIVIDER_LOCATION_PROPERTY.equals(evt.getPropertyName())) {
					SarsCov2MainFrame.getInstance().glassPaneStart();
					setRightSplitPaneListener();
					// glassPaneStop在内部，在计算和重绘之后。如果写在这会立刻结束，因为计算用的另一个线程。

				}
			}

		});


		add(mainSplitPane, BorderLayout.CENTER);

		global.log(Level.CONFIG, "Finish to initialize others, memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

	}

	protected void setRightSplitPaneListener() {
		controller.getSelectedPhylogeneticTreePanel().updatePhylogeneticTreePanel4fitFrame();
	}

	/**
	 * 加载非中性进化分析面板
	 * 
	 * @title addNonNeutralEvoPanel
	 * @createdDate 2023-03-28 11:40
	 * @lastModifiedDate 2023-03-28 11:40
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected void addNonNeutralEvoPanel() {
		nonNeutralEvoPanel nonNeutralEvoComponent = new nonNeutralEvoPanel(controller);
		controller.setNonNeutralEvoComponent(nonNeutralEvoComponent);
		tabbedAnalysisPanel.addTab("Non-neutral evolution", SarsCov2Icons.get("mutatiionRate.png"),
				nonNeutralEvoComponent, "To detect the positive and the negative selection of SARS-CoV-2.");

	}

	private JButton getAcknowledgeMentButton() {
		JButton acknowledgementButton = new JButton("Acknowledgement");
		acknowledgementButton.setIcon(SarsCov2Icons.get("thanks.png"));
		acknowledgementButton.setFont(defaultFont);
		acknowledgementButton.addActionListener(e -> {
			SarsCov2MainFrame instance = SarsCov2MainFrame.getInstance();
			JDialog jDialog = new JDialog(instance, "Acknowledgement", true);
			jDialog.setSize(800, 800);

			jDialog.add(new AcknowledgementPanel());
			JPanel buttonJPanel = new JPanel();
			JButton oKButton = new JButton("OK");
			buttonJPanel.add(oKButton);

			jDialog.getContentPane().add(buttonJPanel, BorderLayout.SOUTH);
			jDialog.setLocationRelativeTo(instance);
			oKButton.addActionListener(new ActionListener() {

				@Override
				public void actionPerformed(ActionEvent e) {
					jDialog.setVisible(false);

				}
			});
			jDialog.setVisible(true);
		});

		return acknowledgementButton;
	}

	public JideTabbedPane getTabbedPhylogeneticTreePane() {
		return tabbedPhylogeneticTreePane;
	}

	public JideTabbedPane getTabbedAnalysisPanel() {
		return tabbedAnalysisPanel;
	}

	public void addPhylogeneticTreeTab(GraphicsNode graphicsNode) {

		if (graphicsNode.getChildCount() == 0) {
			SwingDialog.showErrorMSGDialog("Data error", "Current node is the leaf, can not view in another tab!");
			return;
		}

		GraphicsNode clone = TreePropertyCalculator.clone((GraphicsNode) graphicsNode);
		// yudalng: 当这个节点是collapse的时候，赋值为 false。
		clone.setCollapse(false);
		PhylogeneticTreePanel globalPhylogeneticTreePanel = getGlobalPhylogeneticTreePanel();

		AnnotationsProperties mainAnnotationsProperties = globalPhylogeneticTreePanel.getMainAnnotationsProperties();
		AnnotationsProperties4LinageType linageTypeAnnotationsProperties = globalPhylogeneticTreePanel
				.getLinageTypeAnnotationsProperties();

		PhylogeneticTreePanel treePanel = new PhylogeneticTreePanel(controller, clone,
				linageTypeAnnotationsProperties.clone(), mainAnnotationsProperties.clone());
		String tab = getTabName4subTree(graphicsNode);

		tabbedPhylogeneticTreePane.addTab(tab, treePanel);
		treePanel.setWidthAndHeight(globalPhylogeneticTreePanel.getWidth(), globalPhylogeneticTreePanel.getHeight());

		SwingUtilities.invokeLater(() -> {
			treePanel.updateViewAccording2TreeLayout(controller.getTreeLayoutProperties().getMyLayout());

			tabbedPhylogeneticTreePane.setSelectedComponent(treePanel);
			treePanel.requestFocus();

			controller.doLastColorSchemeRendering();
			controller.doLastBranchLengthSetting();
		});
	}

	protected String getTabName4subTree(GraphicsNode graphicsNode) {
		String ret = null;

		LocalDate date = graphicsNode.getLocalDate();
		if (date == null) {
			ret = "Mirror of global tree";
		} else {
			String dateString = controller.getHumanReadableDataFormat().format(date);
			controller.getMouthNameAbbrAndYearMouthDay(dateString);
			ret = "Sub-tree snapshot (" + dateString + ")";
		}

		return ret;
	}

	/**
	 * 
	 * 这是最早的界面开启主动计算的版本使用的方法。目前没有被使用。
	 * 
	 * @title initailizeData
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param drawProperties
	 * @return void
	 */
	private void initailizeMutFreqDataByCalculate(Ncov2019GenomeDrawProperties drawProperties) {
		GraphicsNode node = controller.getTreeLayoutProperties().getRoot();
		List<Double> calculatorBarPlotStatic = calculatorBarPlotStatic(node);
		drawProperties.setDrawStart(1);
		drawProperties.setDrawEnd(calculatorBarPlotStatic.size() + 1);
		drawProperties.setMinValue(1);
		drawProperties.setMaxValue(calculatorBarPlotStatic.size() + 1);
	}

	/**
	 * 
	 * 在网络获取数据时，直接读取网上挂在的突变频率文件。在本地读取数据时，不主动计算突变频率，点击update mut freq后才计算。
	 * 
	 * @title initailizeMutFreqTrackData
	 * @createdDate 2025-03-07 15:13
	 * @lastModifiedDate 2025-03-07 15:13
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param drawProperties
	 * @return void
	 */
	private void initailizeMutFreqTrackData(Ncov2019GenomeDrawProperties drawProperties) {
		if (NeededResource4SARSCov2.isImportDataFromWeb) {
			initailizeMutFreqDataFromOnlineFile(drawProperties);
		} else {
			initailizeFakeData(drawProperties);
		}
	}

	/**
	 * 在程序启动的时候不要计算每个位点的等位基因频率。
	 * 
	 * @param drawProperties
	 */
	private void initailizeFakeData(Ncov2019GenomeDrawProperties drawProperties) {
		List<Double> calculatorBarPlotStatic = new ArrayList<>(NeededResource4SARSCov2.GENOME_SIZE);
		for (int i = 0; i < NeededResource4SARSCov2.GENOME_SIZE; i++) {
			calculatorBarPlotStatic.add(0.0);
		}
		dataModel.setCharScore(calculatorBarPlotStatic);
		drawProperties.setDrawStart(1);
		drawProperties.setDrawEnd(calculatorBarPlotStatic.size() + 1);
		drawProperties.setMinValue(1);
		drawProperties.setMaxValue(calculatorBarPlotStatic.size() + 1);
	}

	/**
	 * 在程序启动,获取网络数据的时候，可以调用这个方法获取网上挂的mutFreq数据。
	 * 
	 * @param drawProperties
	 */
	private void initailizeMutFreqDataFromOnlineFile(Ncov2019GenomeDrawProperties drawProperties) {
		List<Double> calculatorBarPlotStatic = new ArrayList<>(NeededResource4SARSCov2.GENOME_SIZE);
		calculatorBarPlotStatic.addAll(NeededResource4SARSCov2.getMutFreqInfoLines());

		dataModel.setCharScore(calculatorBarPlotStatic);
		drawProperties.setDrawStart(1);
		drawProperties.setDrawEnd(calculatorBarPlotStatic.size() + 1);
		drawProperties.setMinValue(1);
		drawProperties.setMaxValue(calculatorBarPlotStatic.size() + 1);
	}


	/**
	 * 
	 * 这里的bar plot指的就是突变频率的track.
	 * 
	 * @title calculatorBarPlotStatic
	 * @createdDate 2020-10-27 16:27
	 * @lastModifiedDate 2020-10-27 16:27
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param node
	 * @return List<Double>
	 */
	public List<Double> calculatorBarPlotStatic(GraphicsNode node) {

		MutaionFrequency mutaionFrequencyCaculator = getMutaionFrequency();

		double[] scoreArray = mutaionFrequencyCaculator.caluculateFinallyMutationFrequency(node);

		List<Double> list = Arrays.stream(scoreArray).boxed().collect(Collectors.toList());

		dataModel.setCharScore(list);

		MutationFrequencyTooltip mutationFrequencyTooltip = mutaionFrequencyCaculator.getMutationFrequencyTooltip();
		mutationFrequencyTooltip.setRootNode(node);
		mutationFrequencyTooltip.setController(controller);
		dataModel.setMutationFrequencyTooltip(mutationFrequencyTooltip);

		return list;

	}

	public void calculatorBarPlotStatic(GraphicsNode node, List<Double> scores) {
//		MutaionFrequency mutaionFrequencyCaculator = getMutaionFrequency();
		// 这个就不用算了
		// mutaionFrequencyCaculator.caluculateFinallyMutationFrequency(node);

		dataModel.setCharScore(scores);

//		MutationFrequencyTooltip mutationFrequencyTooltip = mutaionFrequencyCaculator.getMutationFrequencyTooltip();
//		mutationFrequencyTooltip.setRootNode(node);
//		mutationFrequencyTooltip.setController(controller);
//		dataModel.setMutationFrequencyTooltip(mutationFrequencyTooltip);
	}

	protected MutaionFrequency getMutaionFrequency() {
		// 这里不能判断是否存在，每次刷新后得生成新的，因为内部的MutationFrequencyTooltip得是新的，频率统计都得重新计算。
//		if (mutaionFrequency == null) {
		mutaionFrequency = new MutaionFrequency(controller.getNodeID2ListOfStateAfterMutations());
		return mutaionFrequency;
	}

	private JPanel getGemomePaintPane() {

		Ncov2019GenomeMain ncov2019GenomeMain = new Ncov2019GenomeMain(controller);
		controller.setNcov2019GenomeMain(ncov2019GenomeMain);
		return ncov2019GenomeMain;
	}

	private JSplitPane getRightSplitPane() {
		JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
		splitPane.setDividerSize(10);
		splitPane.setDividerLocation(550);
		splitPane.setOneTouchExpandable(true);
		return splitPane;
	}

	private JSplitPane getMainSplitPane() {
		JSplitPane mainSplitPane = new JSplitPane(JideSplitPane.HORIZONTAL_SPLIT);
		mainSplitPane.setDividerSize(7);
		mainSplitPane.setDividerLocation(450);
		mainSplitPane.setOneTouchExpandable(true);
		return mainSplitPane;
	}

	@Override
	public SarsCov2ViewerController getController() {
		return controller;
	}

	public PhylogeneticTreePanel getSelectedPhylogeneticTreePanel() {
		Component selectedComponent = tabbedPhylogeneticTreePane.getSelectedComponent();
		PhylogeneticTreePanel phylogeneticTreePanel = (PhylogeneticTreePanel) selectedComponent;
		return phylogeneticTreePanel;
	}

	public List<PhylogeneticTreePanel> getExistedPhylogeneticTreePanels() {
		List<PhylogeneticTreePanel> ret = new ArrayList<>();
		Component[] components = tabbedPhylogeneticTreePane.getComponents();

		for (Component component : components) {
			if (component instanceof PhylogeneticTreePanel) {
				PhylogeneticTreePanel phylogeneticTreePanel = (PhylogeneticTreePanel) component;
				ret.add(phylogeneticTreePanel);
			}
		}
		return ret;

	}

	public PhylogeneticTreePanel getGlobalPhylogeneticTreePanel() {
		// JIDE TAB第一个不是你所要的
		Component[] components = tabbedPhylogeneticTreePane.getComponents();

		for (Component component : components) {
			if (component instanceof PhylogeneticTreePanel) {
				PhylogeneticTreePanel phylogeneticTreePanel = (PhylogeneticTreePanel) component;
				return phylogeneticTreePanel;
			}
		}

		return null;
	}

	/**
	 * 
	 * 初始化面板时生成全样本树的tab。因为CGB2.0这个部分不一样，所以单拎出来了。
	 * 
	 * @title generateGlobalPhylogeneticTreePanel
	 * @createdDate 2022-11-04 19:00
	 * @lastModifiedDate 2022-11-04 19:00
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param root
	 * @return
	 * @return PhylogeneticTreePanel
	 */
	public PhylogeneticTreePanel generateGlobalPhylogeneticTreePanel(GraphicsNode root) {

		PhylogeneticTreePanel phylogeneticTreePanel = new PhylogeneticTreePanel(controller, root, null, null);
		return phylogeneticTreePanel;
	}

	public void showGlobalTreePanel() {
		if (tabbedPhylogeneticTreePane.getSelectedIndex() != 0) {
			tabbedPhylogeneticTreePane.setSelectedIndex(0);
		}
	}

	@Override
	public String getTabName() {
		return "Coronavirus GenBrowser";
	}

	/**
	 * 这个初始化步骤仅仅是
	 */
	@Override
	public Runnable getInitializeAction() {
		Runnable runnable = new Runnable() {
			@Override
			public void run() {

				//System.out.println("CGB packaged in 2021.12.14.20.15");
				SwingUtilities.invokeLater(() -> {
					Ncov2019GenomeMain ncov2019GenomeMain = controller.getNcov2019GenomeMain();
					ncov2019GenomeMain.initialGenomeBrowser(true);
					ncov2019GenomeMain.getController().getDrawProperties().setReCalculator(true);
					ncov2019GenomeMain.updateUI();
				});
				SwingUtilities.invokeLater(() -> {
					controller.getGlobalPhylogeneticTreePanel().initializeLeftPanel();
				});

			}
		};
		return runnable;
	}

	/**
	 * 1) 是否要更新； 2)下载的链接； 3)msg内容；
	 */
	@Override
	public ThreeTuple<Boolean, String, String> shouldUpdate() {

		final String currentVersion = "1.1";
		boolean ret = true;
		List<String> contentFromUrl = null;
		try {
			contentFromUrl = WebReaderUtil
					.getContentFromUrl(NeededResource4SARSCov2.DATASOURCE_STRING + "app-version/desktop/version.txt");
		} catch (IOException e) {
			e.printStackTrace();
		}
		String versionStr = contentFromUrl.get(0);
		String substring = versionStr.substring(versionStr.indexOf(":") + 1, versionStr.length());
		if (substring.equals(currentVersion)) {
			ret = false;
		}

		String msg = contentFromUrl.get(1);
		String downloadUrl = contentFromUrl.get(2);
		return new ThreeTuple<Boolean, String, String>(ret,
				downloadUrl.substring(downloadUrl.indexOf(":") + 1, downloadUrl.length()),
				msg.substring(msg.indexOf(":") + 1, msg.length()));
	}

}
