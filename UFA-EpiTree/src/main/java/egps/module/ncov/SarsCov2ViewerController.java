package egps.module.ncov;

import java.awt.Color;
import java.awt.Font;
import java.awt.Point;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JColorChooser;
import javax.swing.SwingUtilities;

import org.apache.commons.lang3.tuple.Pair;

import com.alibaba.fastjson.JSON;

import egps.common.gui.dialog.SwingDialog;
import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.calculator.HighlightNode;
import egps.module.ncov.calculator.submitter.Mutation2SubmitterMap;
import egps.module.ncov.calculator.translation.CDS2ProteinTranslator;
import egps.module.ncov.calculator.tree.FilterV2;
import egps.module.ncov.enums.BranchLengthType;
import egps.module.ncov.enums.ColorScheme;
import egps.module.ncov.gui.colorscheme.LeftColorSchemePanel;
import egps.module.ncov.gui.filter.FilterCountryRecordor;
import egps.module.ncov.gui.filter.FilterState;
import egps.module.ncov.gui.genome.LeftGenomeBrowser;
import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;
import egps.module.ncov.gui.nonneutralevo.nonNeutralEvoPanel;
import egps.module.ncov.gui.tree.LeftControlPanelContainner;
import egps.module.ncov.gui.tree.LeftTreeOparetionPanel;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.gui.tree.annotation.DrawPropInternalNode2LeafAnno;
import egps.module.ncov.gui.tree.annotation.DrawPropInternalNodeInsituAnno;
import egps.module.ncov.gui.tree.annotation.DrawPropLeafNameAnno;
import egps.module.ncov.gui.tree.annotation.DrawPropOutterSidewardAnno;
import egps.module.ncov.gui.tree.control.LayoutSwither;
import egps.module.ncov.gui.tree.control.LeftTreeLayoutPanel;
import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.module.ncov.model.Tuple;
import egps.module.ncov.model.entity.AgesEntity;
import egps.module.ncov.model.entity.CountriesByContinent;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.entity.DatesEntity;
import egps.module.ncov.model.entity.GendersColorEntity;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.module.ncov.model.genome.VirusStrainsInfo;
import egps.module.ncov.model.mutation.StateAfterMutationOperator;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.SaveUtil4CGB1;
import egps.module.ncov.util.date.DateHandler;
import egps.module.ncov.util.render.CollectionDateRender;
import egps.module.ncov.util.render.CountryRender;
import egps.module.ncov.util.render.CustomizedRender;
import egps.module.ncov.util.render.CustomizedSaveBean;
import egps.module.ncov.util.render.GenderRender;
import egps.module.ncov.util.render.PatientAgeRender;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.ncov.util.tree.SearchNode3;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.MainTab;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.preferences.DefaultFont;
import egps.shell.Authors;
import egps.shell.interfaces.module.IModulesCommon;

public class SarsCov2ViewerController implements IModulesCommon {

	// private static final Logger logger =
	// LoggerFactory.getLogger(SarsCov2ViewerController.class);

	final MainTab main;
	private PhylogeneticTreePanel globalPhylogeneticTreePanel;
	private TreeLayoutProperties treeLayoutProperties;
	private Ncov2019GenomeMain ncov2019GenomeMain;

	/**
	 * yudalang: 这个变量是给一些内存小的台式机用的，在进化树面板右击之后起作用。
	 */
	private GraphicsNode wholeDataRoot;

	private CDS2ProteinTranslator cds2proteinTanslator;

	private final static Font globalFont = DefaultFont.getDefaultFontFamily(Font.PLAIN, 14);
	private final static Font titleFont = globalFont.deriveFont(Font.BOLD);

	public static final DecimalFormat HUMAN_DECIMAL_INTEGER_FORMAT = new DecimalFormat(",###,###");
	public static final DateTimeFormatter HUMAN_READABLE_FORMAT = DateTimeFormatter.ofPattern("MMMM dd, yyyy",
			Locale.ENGLISH);

	private VirusStrainsInfo virusInfo = new VirusStrainsInfo();
	private Ncov2019GenomeDrawProperties drawProperties;
	private Ncov2019GenomeDataModel dataModel;
	private LeftGenomeBrowser leftGenomeBrowser;
	private FilterCountryRecordor filterCountryRecordor = new FilterCountryRecordor();
	private DateHandler dateHandler = new DateHandler();

	private ExecutorService newFixedThreadPool;

	private LayoutSwither toplayoutSwither;
	private LeftControlPanelContainner leftControlPanelContainner;
	private int constrainedFromLocation;
	private int constrainedToLocation;

	private ColorScheme colorScheme = ColorScheme.COUNTRIESREGIONS;
	private final CustomizedSaveBean customizedSaveBean = new CustomizedSaveBean();

	private Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = new HashMap<>(2097152);
	private Mutation2SubmitterMap mutation2SubmitterInfMap;
	private nonNeutralEvoPanel nonNeutralEvoComponent;
	private boolean finishReadSubmitterFile = false;

	public GraphicsNode cloneOriginalRootNode;
	// 记录是否进行过对选择节点的过滤
	public static boolean isSelectedFilter = false;
	private boolean isNodeLeft = true;

	private Pair<LocalDate, LocalDate> earliestAndLatestDatesTwoTuple;
//	private SearchNode2 searchNode2;
	private SearchNode3 searchNode3;

	/**
	 * 这里存储的是最最原始读进来的根节点，当前的节点再TreeLayoutProperties类里面。
	 */
	private GraphicsNode originalRoot;
	private HashMap<String, Integer> originalRootCountry2numberMap;

	private List<TwoTuple<String, String>> mutationRateValues;

	private static Logger log = Logger.getLogger(SarsCov2ViewerController.class.getName());

	public static Font getGlobalFont() {
		return globalFont;
	}

	public static Font getTitleFont() {
		return titleFont;
	}

	public SarsCov2ViewerController(MainTab main) {

		this.main = main;
	}

	public PhylogeneticTreePanel getGlobalPhylogeneticTreePanel() {
		return globalPhylogeneticTreePanel;
	}

	public void setGlobalPhylogeneticTreePanel(PhylogeneticTreePanel phylogeneticTreePanel) {
		this.globalPhylogeneticTreePanel = phylogeneticTreePanel;
	}

	public PhylogeneticTreePanel getSelectedPhylogeneticTreePanel() {
		return main.getSelectedPhylogeneticTreePanel();
	}

	public TreeLayoutProperties getTreeLayoutProperties() {
		return treeLayoutProperties;
	}

	public void setTreeLayoutProperties(TreeLayoutProperties treeLayoutProperties) {
		this.treeLayoutProperties = treeLayoutProperties;
	}

	public MainTab getMain() {
		return main;
	}

	public void reCalculateTreeLayoutAndRefreshViewPort() {
		List<PhylogeneticTreePanel> list = main.getExistedPhylogeneticTreePanels();
		for (PhylogeneticTreePanel phylogeneticTreePanel : list) {
			phylogeneticTreePanel.updatePhylogeneticTreePanel();
		}

	}

	/**
	 * This is for mouse wheel move event。 这个是需要连续变化的！
	 *
	 * @param heightChange
	 * @param widthChange
	 * @param point
	 */
	public void continuouslyZoomInOrOut(int heightChange, int widthChange, Point point) {
		PhylogeneticTreePanel selectedPhylogeneticTreePanel = getSelectedPhylogeneticTreePanel();
		selectedPhylogeneticTreePanel.continuouslyZoomInOrOut(heightChange, widthChange, point);
		refreshPhylogeneticTree();

	}

	public void discreteZoomInOrOut(int heightChange, int widthChange) {
		PhylogeneticTreePanel selectedPhylogeneticTreePanel = getSelectedPhylogeneticTreePanel();
		selectedPhylogeneticTreePanel.discreteZoomInOrOut(heightChange, widthChange);
		selectedPhylogeneticTreePanel.refreshViewPort();
	}

	/**
	 * 重新设置 放大缩小面板的属性
	 * 
	 * @param newHeight 新的值，百分比
	 * @param newWidth  新的值，百分比
	 */
	public void resetZoomLayoutPanel(int newHeight, int newWidth) {
		getTreeLayoutPanel().resetZoomLayoutPanel(newHeight, newWidth);
	}

	public void refreshPhylogeneticTree() {
		SwingUtilities.invokeLater(() -> {
			getSelectedPhylogeneticTreePanel().refreshViewPort();
		});
	}

	@Override
	public String[] getTeamAndAuthors() {
		return new String[] { "EvolGene",
				Authors.YUDALANG + ",Xiao Yang," + ",Bixia Tang," + ",Yi-Hsuan Pan," + ",Jianing Yang,"
						+ Authors.MUHAILONG + "," + Authors.HAOZIQIAN + "," + ",Junwei Zhu," + ",Xiao Su,"
						+ ",Guo-Qing Zhang," + ",Wenming Zhao," + Authors.LIHAIPENG,
				"http://www.picb.ac.cn/evolgen/" };
	}

	@Override
	public boolean isPrintable() {
		return false;
	}

	@Override
	public boolean isSaveable() {
		return true;
	}

	@Override
	public void printViewPanel() {

	}

	@Override
	public void saveViewPanelAs() {
		getNewFixedThreadPool().execute(() -> {

			new SaveUtil4CGB1().saveData(getTreeLayoutProperties().getRoot(), getSelectedPhylogeneticTreePanel(),
					ncov2019GenomeMain);
		});
	}

	@Override
	public void changeToThisTab() {

	}

	@Override
	public boolean closeTab() {
		getLeftControlPanelContainner().actionForSaveFile();
		return true;
	}

	public void letPhyloTreeHighlightNodesAndLines(int pos) {
		HighlightNode highlightNode = new HighlightNode(this);
		highlightNode.highlight(pos);
		getSelectedPhylogeneticTreePanel().updatePhylogeneticTreePanel();
	}

	public void letGenomeViewUpdateStaticBarPlot(GraphicsNode node) {
		this.main.calculatorBarPlotStatic(node);
		this.getDrawProperties().setReCalculator(true);
		refreshPhylogeneticTree();
		refreshViewGenomeBrowser();
	}

	public void letGenomeViewUpdateStaticBarPlot(GraphicsNode node, List<Double> scores) {
		this.main.calculatorBarPlotStatic(node, scores);
		this.getDrawProperties().setReCalculator(true);
		refreshPhylogeneticTree();
		refreshViewGenomeBrowser();
	}

	public void refreshViewGenomeBrowser() {
		this.ncov2019GenomeMain.updateUI();
	}

	public void setNcov2019GenomeMain(Ncov2019GenomeMain ncov2019GenomeMain) {

		this.ncov2019GenomeMain = ncov2019GenomeMain;
	}

	public Ncov2019GenomeMain getNcov2019GenomeMain() {
		return ncov2019GenomeMain;
	}

	public VirusStrainsInfo getVirusInfo() {
		return virusInfo;
	}

	/**
	 * 注意，恢复折叠的节点的话，原始的
	 */
	public void clearAllCollapseNodes() {
		treeLayoutProperties.clearCollapseProproties();

		TreeOperationUtil.recursiveIterateTreeIF(getTreeLayoutProperties().getRoot(), node -> {
			node.setCollapse(false);
		});

		TreeOperationUtil.recursiveIterateTreeIF(getOriginalRootNode(), node -> {
			node.setCollapse(false);
		});

		reCalculateTreeLayoutAndRefreshViewPort();
	}

	public void changeColorForSelectedNodesInTreePanel() {

		List<GraphicsNode> selectedNodes = treeLayoutProperties.getSelectedNodes();
		if (selectedNodes.size() > 0) {

			Color lineColor = selectedNodes.get(0).getDrawUnit().getLineColor();
			Color color = JColorChooser.showDialog(SarsCov2MainFrame.getInstance(), "Recolor", lineColor);

			if (color == null) {
				return;
			}
			for (GraphicsNode graphicsNode : selectedNodes) {
				TreeOperationUtil.recursiveIterateTreeIF(graphicsNode, node -> {
					node.getDrawUnit().setLineColor(color);
				});
			}
			getLeftColorSchemePanel().letCustomizedRadioButtonBeSelected();

			refreshPhylogeneticTree();
		} else {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Operation error",
					"You need to select at least one node in phylogenetic tree!");
		}

	}

	/**
	 * 点击tree operation面板中的选中节点的枝加粗后调用此方法
	 */
	public void increaseLineThinknessForSelectedNodesInTreePanel() {
		List<GraphicsNode> selectedNodes = treeLayoutProperties.getSelectedNodes();
		if (selectedNodes.size() > 0) {
			for (GraphicsNode graphicsNode : selectedNodes) {
				final float thinkness = graphicsNode.getDrawUnit().getbStrokeSize() + 1;
				TreeOperationUtil.recursiveIterateTreeIF(graphicsNode, node -> {
					node.getDrawUnit().setbStrokeSize(thinkness);
				});
			}
		} else {
			GraphicsNode root = treeLayoutProperties.getRoot();
			final float thinkness = root.getDrawUnit().getbStrokeSize() + 1;
			TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
				node.getDrawUnit().setbStrokeSize(thinkness);
			});
		}
		refreshPhylogeneticTree();

	}

	/**
	 * 点击tree operation面板中的选中节点的枝变细后调用此方法
	 */
	public void decreaseLineThinknessForSelectedNodesInTreePanel() {
		List<GraphicsNode> selectedNodes = treeLayoutProperties.getSelectedNodes();
		if (selectedNodes.size() > 0) {
			for (GraphicsNode graphicsNode : selectedNodes) {
				final float thinkness = graphicsNode.getDrawUnit().getbStrokeSize() - 1;
				if (thinkness < 0) {
					break;
				}
				TreeOperationUtil.recursiveIterateTreeIF(graphicsNode, node -> {
					node.getDrawUnit().setbStrokeSize(thinkness);
				});
			}
		} else {
			GraphicsNode root = treeLayoutProperties.getRoot();
			final float thinkness = root.getDrawUnit().getbStrokeSize() - 1;
			if (thinkness > 0) {
				TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
					node.getDrawUnit().setbStrokeSize(thinkness);
				});
			}
		}
		refreshPhylogeneticTree();

	}

	/**
	 * 点击tree operation面板中的选中节点的变大后调用此方法
	 */
	public void increaseSizeForSelectedNodesInTreePanel() {
		List<GraphicsNode> selectedNodes = treeLayoutProperties.getSelectedNodes();
		if (selectedNodes.size() > 0) {
			for (GraphicsNode graphicsNode : selectedNodes) {
				final int circleRadius = graphicsNode.getDrawUnit().getCircleRadius() + 1;
				if (circleRadius < 1) {
					break;
				}
				TreeOperationUtil.recursiveIterateTreeIF(graphicsNode, node -> {
					node.getDrawUnit().setCircleRadius(circleRadius);
					;
				});
			}
		} else {
			GraphicsNode root = treeLayoutProperties.getRoot();
			final int circleRadius = root.getDrawUnit().getCircleRadius() + 1;

			TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
				node.getDrawUnit().setCircleRadius(circleRadius);
				;
			});
		}
		refreshPhylogeneticTree();

	}

	/**
	 * 点击tree operation面板中的选中节点的变小后调用此方法
	 */
	public void decreaseSizeForSelectedNodesInTreePanel() {
		List<GraphicsNode> selectedNodes = treeLayoutProperties.getSelectedNodes();
		if (selectedNodes.size() > 0) {
			for (GraphicsNode graphicsNode : selectedNodes) {
				final int circleRadius = graphicsNode.getDrawUnit().getCircleRadius() - 1;
				if (circleRadius < 0) {
					break;
				}
				TreeOperationUtil.recursiveIterateTreeIF(graphicsNode, node -> {
					node.getDrawUnit().setCircleRadius(circleRadius);
					;
				});
			}
		} else {
			GraphicsNode root = treeLayoutProperties.getRoot();
			final int circleRadius = root.getDrawUnit().getCircleRadius() - 1;
			if (circleRadius >= 0) {
				TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
					node.getDrawUnit().setCircleRadius(circleRadius);
					;
				});
			}

		}
		refreshPhylogeneticTree();

	}

	public void searchForSpecificLeavesInTreePanel(String text) {
		List<GraphicsNode> leaves = getTreeLayoutProperties().getLeaves();
		for (GraphicsNode graphicsNode : leaves) {
			if (graphicsNode.getName().equalsIgnoreCase(text)) {
				graphicsNode.getDrawUnit().setBranchSelected(true);
				break;
			}
		}
		refreshPhylogeneticTree();
	}

	public void setNcov2019GenomeDrawProperties(Ncov2019GenomeDrawProperties drawProperties) {
		this.drawProperties = drawProperties;

	}

	public void setNcov2019GenomeDataModel(Ncov2019GenomeDataModel dataModel) {
		this.dataModel = dataModel;
	}

	public Ncov2019GenomeDrawProperties getDrawProperties() {
		return drawProperties;
	}

	public Ncov2019GenomeDataModel getDataModel() {
		return dataModel;
	}

	public void setLeftGenomeBrowser(LeftGenomeBrowser leftGenomeBrowser) {
		this.leftGenomeBrowser = leftGenomeBrowser;
	}

	public LeftGenomeBrowser getLeftGenomeBrowser() {
		return leftGenomeBrowser;
	}

	/**
	 * 在Tree operation面板中点击搜索按钮（btnSearch按钮）后监听跳转到该方法，<br>
	 * 根据text内容进行节点搜索
	 */

	public void searchForNode(String text) {

		final String text4search = text.trim();
		newFixedThreadPool.execute(() -> {
			showGlobalTreePanel();

			long currentTimeMillis = System.currentTimeMillis();

			boolean searchNode = true;

			try {
				searchNode = getSearchNode3().searchNode(text4search, treeLayoutProperties.getRoot());
			} catch (Exception e) {
				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Input error", e.getMessage());
				return;
			}

			refreshPhylogeneticTree();

			if (!searchNode) {

				String ss = "Sorry, can not found any nodes with " + text + ".";
				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Node not found", ss);
			}
		});

	}

//	private SearchNode2 getSearchNode2() {
//		if (searchNode2 == null) {
//			searchNode2 = new SearchNode2(getOriginalRootNode());
//			searchNode2.setController(this);
//		}
//		return searchNode2;
//	}

	private SearchNode3 getSearchNode3() {
		if (searchNode3 == null) {
			searchNode3 = new SearchNode3();
			searchNode3.setController(this);
		}
		return searchNode3;
	}

	public void clearSearchedNode() {
		TreeOperationUtil.recursiveIterateTreeIF(treeLayoutProperties.getRoot(), node -> {
			node.getDrawUnit().setNodeSelected(false);
		});
		refreshPhylogeneticTree();
	}

	/**
	 * 在Tree operation面板中点击show leave label的图标后激发的动作
	 */
	public void showLeaveLabel(boolean selected) {

		getTreeLayoutProperties().setShowLeaveLabel(selected);

		globalPhylogeneticTreePanel.setShowLeafLabel(selected);
		reCalculateTreeLayoutAndRefreshViewPort();
	}

	public void setBranchLengthType(BranchLengthType branchLengthType) {

		List<PhylogeneticTreePanel> list = main.getExistedPhylogeneticTreePanels();

		for (PhylogeneticTreePanel phylogeneticTreePanel : list) {
			GraphicsNode root = phylogeneticTreePanel.getRootNode();

			assignBranchLengthAccording2lengthType(branchLengthType, root);

			phylogeneticTreePanel.getCurrLayout().setBranchLengthType(branchLengthType);
		}

		reCalculateTreeLayoutAndRefreshViewPort();
	}

	/**
	 * 这里传进去的节点应该有可能是 root4visulize或者 sarsCov2MRCA以及子节点，理论上不可能是 rootFromNwkString
	 * 注意，这个方法不能被CGB 2.0直接使用，因为只有BranchLengthType为Time的时候才能被直接使用。
	 * 
	 * @param branchLengthType
	 * @param root4visulize
	 */
	public void assignBranchLengthAccording2lengthType(BranchLengthType branchLengthType, GraphicsNode root4visulize) {
		switch (branchLengthType) {
		case MUTATION_COUNT:
			setBranchLengthMutation(root4visulize);
			break;
		case REAL_TIME:
			setBranchLengthTime(root4visulize);
			break;
		default:
			// Divergence
			setBranchLengthDivergence(root4visulize);
			break;
		}
	}

	/**
	 * 在Branch display面板中Branch length选择Mutation后激发的动作
	 */
	private void setBranchLengthMutation(GraphicsNode root) {
		Tuple<GraphicsNode> tuple = new Tuple<GraphicsNode>(null);
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getMutations() != null) {
				node.setRealBranchLength(node.getMutations().size());
			} else {
				node.setRealBranchLength(0);
			}
			if (node.isOutgroup()) {
				tuple.setElement(node);
			}
		});
		if (getTreeLayoutProperties().isShowOutgroup() && tuple.getElement() != null) {
			TreePropertyCalculator.addBranchLengthForOutgroupNode(tuple.getElement());
		}
	}

	/**
	 * 在Branch display面板中Branch length选择Time后激发的动作
	 */
	private void setBranchLengthTime(GraphicsNode root) {
		GraphicsNode outGroupNode = setBranchLengthTimeWorkCode(root);

		if (getTreeLayoutProperties().isShowOutgroup() && outGroupNode != null) {
			TreePropertyCalculator.addBranchLengthForOutgroupNode(outGroupNode);
		}
	}

	/**
	 * 
	 * 设置branchLegnth为时间
	 * 
	 * @title setBranchLengthTimeWorkCode
	 * @createdDate
	 * @lastModifiedDate
	 * @author
	 * @since 1.7
	 * 
	 * @param root
	 * @return
	 * @return GraphicsNode
	 */
	public GraphicsNode setBranchLengthTimeWorkCode(GraphicsNode root) {
		Tuple<GraphicsNode> tuple = new Tuple<GraphicsNode>(null);

		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.isOutgroup()) {
				tuple.setElement(node);
			}

			LocalDate date = node.getLocalDate();
			if (date != null) {
				Optional<GraphicsNode> parent = EvolNodeUtil.getParent(node);
				if (parent.isPresent()) {
					LocalDate parentDate = parent.get().getLocalDate();
					if (parentDate != null) {
						node.setRealBranchLength(ChronoUnit.DAYS.between(parentDate, date));
						// 不要忘记return
						return;
					}
				}
			}

			node.setRealBranchLength(0);

		});

		return tuple.getElement();
	}

	/**
	 * 在Branch display面板中Branch length选择Divergence后激发的动作
	 */
	private void setBranchLengthDivergence(GraphicsNode root) {
		Tuple<GraphicsNode> tuple = new Tuple<GraphicsNode>(null);

		int realGenomeSizeForAnalysis = getRealGenomeSizeForAnalysis();
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getMutations() != null) {
				node.setRealBranchLength((double) node.getMutations().size() / (double) realGenomeSizeForAnalysis);
			} else {
				node.setRealBranchLength(0);
			}
			if (node.isOutgroup()) {
				tuple.setElement(node);
			}

		});

		if (getTreeLayoutProperties().isShowOutgroup() && tuple.getElement() != null) {
			TreePropertyCalculator.addBranchLengthForOutgroupNode(tuple.getElement());
		}

	}

	/**
	 * 在Branch display面板中勾选Branch label后激发的动作
	 */
	public void showBranchLabel(boolean isSelect, boolean highlightBacMuts, int labelIndex) {
		getTreeLayoutProperties().setShowBranchLabel(isSelect, highlightBacMuts, labelIndex);
		reCalculateTreeLayoutAndRefreshViewPort();
	}

	public GraphicsNode getWholeDataRoot() {
		return wholeDataRoot;
	}

	public void setWholeDataRoot(GraphicsNode wholeDataRoot) {
		this.wholeDataRoot = wholeDataRoot;
	}

	/**
	 * ydl:在set的过程中也初始化了一个id到ListOfStateAfterMutation的Map.
	 * yjn:也初始化了一个突变到SubmitterInfo的Map. ydl: 这个现在取消了，放到了一个专门的函数里面。
	 * 
	 * 20220322: 将节点克隆和初始化这个listOfStateAfterMutationMap 延迟加载，到它真正需要的时候再加载。
	 * 
	 * @param currentRoot
	 * @throws ParseException
	 */
	public void setOriginalRoot(GraphicsNode currentRoot) throws ParseException {
		originalRoot = currentRoot;
	}

	public void independentThreadLoadingProcudure() {
		new Thread() {
			public void run() {
				log.log(Level.CONFIG, "{0} Start the independent process", getName());
				getNodeID2ListOfStateAfterMutations();

				// 20240730-yjn:不再显示提交者信息
//				readSubmitterFile();
				log.log(Level.CONFIG, "{0} Finish the independent process", getName());
			};
		}.start();
	}

	/**
	 * 
	 * 新开一个线程读取Submitter文件，以加快树的加载
	 * 
	 * @title readSubmitterFile
	 * @createdDate 2021-05-07 16:03
	 * @lastModifiedDate 2021-05-07 16:03
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void readSubmitterFile() {

		// 初始化了一个突变到SubmitterInfo的Map,如果没有提供firstSubmitter文件就不加载也不显示这个信息
		if (!NeededResource4SARSCov2.obtainSubmitterInformation().isEmpty()) {

			mutation2SubmitterInfMap = JSON.parseObject(NeededResource4SARSCov2.obtainSubmitterInformation(),
					Mutation2SubmitterMap.class);
			finishReadSubmitterFile = true;
		}
	}

	public boolean getFinishReadSubmitterFile() {
		return finishReadSubmitterFile;
	}

	public Mutation2SubmitterMap getMutation2SubmitterInfMap() {
		return mutation2SubmitterInfMap;

	}

	public GraphicsNode getOriginalRootNode() {
		return originalRoot;
	}

	/**
	 * 
	 * @Title: letGlobalTreePanelChangeRoot @Description:树发生了更新时，传入一个新的根
	 * 
	 * @param: @param newRoot @return: void @throws
	 */
	public void letGlobalTreePanelChangeRoot(GraphicsNode newRoot) {
		getTreeLayoutProperties().resetNewRootNode(newRoot);
		globalPhylogeneticTreePanel.resetNewRoot(newRoot);

		// 注释的克隆过来

		AnnotationsProperties mainAnnotationsProperties = getGlobalPhylogeneticTreePanel()
				.getMainAnnotationsProperties();
		mainAnnotationsProperties.setShouldNotConfigurateIfNoGraphicsNode();
		TreeOperationUtil.recursiveIterateTreeIF(newRoot, node -> {
			List<DrawPropInternalNode2LeafAnno> internalNode2LeafAnnos = mainAnnotationsProperties
					.getInternalNode2LeafAnnos();
			for (DrawPropInternalNode2LeafAnno tt : internalNode2LeafAnnos) {
				tt.substituteNodeIfMeetNodeID(node);
			}
			List<DrawPropOutterSidewardAnno> outterSidewardAnnos = mainAnnotationsProperties.getOutterSidewardAnnos();
			for (DrawPropOutterSidewardAnno tt : outterSidewardAnnos) {
				tt.substituteNodeIfMeetNodeID(node);
			}
			List<DrawPropInternalNodeInsituAnno> internalNode2LeafInsituAnnos = mainAnnotationsProperties
					.getInternalNode2LeafInsituAnnos();
			for (DrawPropInternalNodeInsituAnno tt : internalNode2LeafInsituAnnos) {
				tt.substituteNodeIfMeetNodeID(node);
			}
			List<DrawPropLeafNameAnno> leafNameAnnos = mainAnnotationsProperties.getLeafNameAnnos();
			for (DrawPropLeafNameAnno tt : leafNameAnnos) {
				tt.substituteNodeIfMeetNodeID(node);
			}
		});
		mainAnnotationsProperties.assignNullIfShouldNotConfig4all();

		// 如果有子树，转到global tree
		showGlobalTreePanel();
		// 重新算突变率
		// 20211211，现在我们发现每次打开软件或者其它的一些操作之后更新这个突变频率 软件变得非常卡顿。
		// letGenomeViewUpdateStaticBarPlot(getTreeLayoutProperties().getRoot());
		globalPhylogeneticTreePanel.updatePhylogeneticTreePanel();

	}

	/**
	 * Filter板块对国家进行filter，点击apply后跳出窗口选择国家，然后点击Ok后会调用此法
	 */
	public void countryFilter(List<String> countryName) {

		// **改进后
		int filterCount = 0;// 统计过滤所得的叶子节点的个数
		Tuple<Integer> tuple = new Tuple<Integer>(null);
		tuple.setElement(filterCount);
		FilterV2 newFilter = new FilterV2();
//		GraphicsNode cloneRoot = TreePropertyCalculator.clone((GraphicsNode) getTreeLayoutProperties().getRoot());
		GraphicsNode cloneRoot = (GraphicsNode) getTreeLayoutProperties().getRoot();
		TreeOperationUtil.recursiveIterateTreeIF(cloneRoot, node -> {
			node.setDoubleVariable(-1);
			if (node.getParentCount() == 0) {
				node.setDoubleVariable(1);
			}
			if (node.isOutgroup()) {
				node.setDoubleVariable(1);
			}
			if (node.getChildCount() == 0) {
				if (countryName.contains(node.getCountryName())) {
					node.setDoubleVariable(1);
					tuple.setElement(tuple.getElement() + 1);
					newFilter.setparentfilter(node);
				}
			}
		});
		newFilter.buildfilterTree(cloneRoot);
		if (tuple.getElement() == 0) {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Warning", "No nodes were found.");
			isNodeLeft = false;
			try {
				filterCountryRecordor.allCountryName();
			} catch (IOException e) {
				e.printStackTrace();
			}
		} else {

//			getTreeLayoutProperties().resetNewRootNode(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneRoot));
//			letGlobalTreePanelChangeRoot(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneRoot));
		}
		// ***
	}

	/**
	 * Filter板块对性别进行filter，点击clear后调用该函数
	 *
	 * @param sexSelect
	 */
	public void sexFilter(String sexSelect) {

		// **改进后
		FilterV2 newFilter = new FilterV2();
		int filterCount = 0;// 统计过滤所得的叶子节点的个数
		Tuple<Integer> tuple = new Tuple<Integer>(null);
		tuple.setElement(filterCount);
//		GraphicsNode cloneRoot = TreePropertyCalculator.clone((GraphicsNode) getTreeLayoutProperties().getRoot());
		GraphicsNode cloneRoot = (GraphicsNode) getTreeLayoutProperties().getRoot();
		TreeOperationUtil.recursiveIterateTreeIF(cloneRoot, node -> {

			node.setDoubleVariable(-1);
			if (node.getParentCount() == 0) {
				node.setDoubleVariable(1);
			}
			if (node.isOutgroup()) {
				node.setDoubleVariable(1);
			}
			if (node.getChildCount() == 0) {
				switch (sexSelect) {
				case "MF":
					if (node.getSexual() == 'M' || node.getSexual() == 'F') {
						node.setDoubleVariable(1);
						tuple.setElement(tuple.getElement() + 1);
						newFilter.setparentfilter(node);
					}
					break;
				case "MU":
					if (node.getSexual() == 'M' || node.getSexual() == ' ') {
						node.setDoubleVariable(1);
						tuple.setElement(tuple.getElement() + 1);
						newFilter.setparentfilter(node);
					}
					break;
				case "FU":
					if (node.getSexual() == 'F' || node.getSexual() == ' ') {
						node.setDoubleVariable(1);
						tuple.setElement(tuple.getElement() + 1);
						newFilter.setparentfilter(node);
					}
					break;
				case "M":
					if (node.getSexual() == 'M') {
						node.setDoubleVariable(1);
						tuple.setElement(tuple.getElement() + 1);
						newFilter.setparentfilter(node);
					}
					break;
				case "F":
					if (node.getSexual() == 'F') {
						node.setDoubleVariable(1);
						tuple.setElement(tuple.getElement() + 1);
						newFilter.setparentfilter(node);
					}
					break;
				case "U":
					if (node.getSexual() == ' ') {
						node.setDoubleVariable(1);
						tuple.setElement(tuple.getElement() + 1);
						newFilter.setparentfilter(node);
					}
					break;
				case "MFU":
					node.setDoubleVariable(1);
					tuple.setElement(tuple.getElement() + 1);
					newFilter.setparentfilter(node);
					break;
				}

			}

		});
		newFilter.buildfilterTree(cloneRoot);
		if (tuple.getElement() == 0) {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Warning", "No nodes were found.");
			isNodeLeft = false;

		} else {
//			getTreeLayoutProperties().resetNewRootNode(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneRoot));

//			letGlobalTreePanelChangeRoot(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneRoot));
		}
		// ***
	}

	/**
	 * 点击Filter面板的age的slider后调用此方法，根据样本年龄进行过滤
	 */
	public void ageFilter(int ageStart, int ageEnd) {

		// **改进后
		int filterCount = 0;// 统计过滤所得的叶子节点的个数
		Tuple<Integer> tuple = new Tuple<Integer>(null);
		tuple.setElement(filterCount);
		FilterV2 newFilter = new FilterV2();
//		GraphicsNode cloneRoot = TreePropertyCalculator.clone((GraphicsNode) getTreeLayoutProperties().getRoot());
		GraphicsNode cloneRoot = (GraphicsNode) getTreeLayoutProperties().getRoot();
		TreeOperationUtil.recursiveIterateTreeIF(cloneRoot, node -> {
			node.setDoubleVariable(-1);
			if (node.getParentCount() == 0) {
				node.setDoubleVariable(1);
			}
			if (node.isOutgroup()) {
				node.setDoubleVariable(1);
			}
			if (node.getChildCount() == 0) {
				if (node.getAge() >= ageStart && node.getAge() <= ageEnd) {
					node.setDoubleVariable(1);
					tuple.setElement(tuple.getElement() + 1);
					newFilter.setparentfilter(node);
				}
			}
		});
		newFilter.buildfilterTree(cloneRoot);
		if (tuple.getElement() == 0) {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Warning", "No nodes were found.");
			isNodeLeft = false;
		} else {
//			getTreeLayoutProperties().resetNewRootNode(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneRoot));
//			letGlobalTreePanelChangeRoot(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneRoot));
		}
		// ***
	}

	/**
	 * 拖动Filter面板的date的slider后调用此方法，根据样本日期进行过滤
	 */
	public void dateFilter(String dateStart, String dateEnd, boolean isLeaf) {

		// 过滤所有节点，包括内节点的推断时间
//		GraphicsNode cloneroot = TreePropertyCalculator.clone((GraphicsNode) originalRoot);
		GraphicsNode cloneroot = (GraphicsNode) getTreeLayoutProperties().getRoot();
		// 调用了filer里的buildfilterTree函数根据setBasePositionVar去掉被filter的节点

		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
		LocalDate startDate = LocalDate.parse(dateStart, formatter);
		LocalDate endDate = LocalDate.parse(dateEnd, formatter);

		FilterV2 newFilter = new FilterV2();
		TreeOperationUtil.recursiveIterateTreeIF(cloneroot, node -> {

			node.setDoubleVariable(-1);
			if (node.getParentCount() == 0) {
				node.setDoubleVariable(1);
			}
			if (node.isOutgroup()) {
				node.setDoubleVariable(1);
			}

			if (node.getLocalDate() != null) {
				LocalDate nodeDate = node.getLocalDate();

				if (isLeaf) {
					if (node.getChildCount() == 0 && !nodeDate.isBefore(startDate) && !endDate.isBefore(nodeDate)) {
						node.setDoubleVariable(1);
						newFilter.setparentfilter(node);
					}
				} else {
					if (!nodeDate.isBefore(startDate) && !endDate.isBefore(nodeDate)) {
						node.setDoubleVariable(1);
						newFilter.setparentfilter(node);
					}

				}
			}
		});

		newFilter.buildfilterTree(cloneroot);

		if (cloneroot.getChildCount() == 1) {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Warning", "No nodes were found.");
			isNodeLeft = false;
		} else {
//			getTreeLayoutProperties().resetNewRootNode(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneroot));

//			letGlobalTreePanelChangeRoot(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneroot));
		}
	}

	/**
	 * 过滤选中的节点，在进行search或者自己鼠标选中一些节点后，进行节点过滤，仅保留选中的节点
	 */
	public void filterSelectedNode() {
		FilterV2 newFilter = new FilterV2();
		int filterCount = 0;// 统计过滤所得的叶子节点的个数
		Tuple<Integer> tuple = new Tuple<Integer>(null);
		tuple.setElement(filterCount);
//		GraphicsNode cloneRoot = TreePropertyCalculator.clone((GraphicsNode) getTreeLayoutProperties().getRoot());
		GraphicsNode cloneRoot = (GraphicsNode) getTreeLayoutProperties().getRoot();
		List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
		TreeOperationUtil.recursiveIterateTreeIF(cloneRoot, node -> {
			node.setDoubleVariable(-1);
			if (node.getParentCount() == 0) {
				node.setDoubleVariable(1);
			}
			if (node.isOutgroup()) {
				node.setDoubleVariable(1);
			}
			if (selectedNodes.contains(node)) {
				node.setDoubleVariable(1);
				tuple.setElement(tuple.getElement() + 1);
				newFilter.setparentfilter(node);
			}
			if (node.getDrawUnit().isNodeSelected()) {
				node.setDoubleVariable(1);
				tuple.setElement(tuple.getElement() + 1);
				newFilter.setparentfilter(node);
			}
		});
		newFilter.buildfilterTree(cloneRoot);
		if (tuple.getElement() == 0) {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Warning",
					"No nodes were chosen or found.");
			isNodeLeft = false;

		} else {
//			getTreeLayoutProperties().resetNewRootNode(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneRoot));

//			letGlobalTreePanelChangeRoot(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), cloneRoot));
		}

	}

	/**
	 * 每次过滤操作都会走一遍这个函数，已保证其他先前选的过滤条件的实现
	 */
	public void processAllFilter(FilterState filterState) {
		isNodeLeft = true;
		try {
//			letGlobalTreePanelChangeRoot(
//					TreePropertyCalculator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
//							getTreeLayoutProperties().getOutgroupProperty(), TreePropertyCalculator.clone((GraphicsNode) getOriginalRootNode())));

			cloneOriginalRootNode = TreePropertyCalculator.clone((GraphicsNode) getOriginalRootNode());
			getTreeLayoutProperties()
					.resetNewRootNode(OutgroupOperator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
							getTreeLayoutProperties().getOutgroupProperty(), cloneOriginalRootNode));

			if (filterState.getSexFilterState()) {
				sexFilter(filterState.getSexState());
			}
			if (filterState.getDateFilterState()) {
				dateFilter(filterState.getDateStart(), filterState.getDateEnd(), filterState.isDateLeafFilter());
			}
			if (filterState.getAgeFilterState()) {
				ageFilter(filterState.getAgeStart(), filterState.getAgeEnd());
			}
			if (filterState.getCountryFilterState()) {
				countryFilter(filterState.getFilterCountryRecordor().getFilterCountryName());
			}

			if (isSelectedFilter) {
				filterSelectedNode();
			}

			if (isNodeLeft) {
				letGlobalTreePanelChangeRoot(treeLayoutProperties.getRoot());

				doLastColorSchemeRendering();
				doLastBranchLengthSetting();
			} else {
				showAllSamples();
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
		if (this.getNonNeutralEvoComponent().isInitialize) {
			this.getNonNeutralEvoComponent().getMutationRate().updateJtableContents();
		}
	}

	/**
	 * 点击Filter面板的show all samples后调用此方法，显示没有filter前的所有样本
	 */
	public void showAllSamples() {
		isSelectedFilter = false;
		GraphicsNode orignalRoot = (GraphicsNode) getOriginalRootNode();
		cloneOriginalRootNode = TreePropertyCalculator.clone((GraphicsNode) orignalRoot);

		GraphicsNode dealWithOutgroup = OutgroupOperator.dealWithOutgroup(getTreeLayoutProperties().isShowOutgroup(),
				getTreeLayoutProperties().getOutgroupProperty(), cloneOriginalRootNode);
		letGlobalTreePanelChangeRoot(dealWithOutgroup);
		if (this.getNonNeutralEvoComponent().isInitialize) {
			this.getNonNeutralEvoComponent().getMutationRate().updateJtableContents();
		}

	}

//	/**
//	 * 存放country filter选择的国家名
//	 *
//	 * @param filterCountryName
//	 * @return
//	 */
//	public void setCountryFilter(List<String> filterCountryName) {
//		this.filterCountryName = filterCountryName;
//	}
//
//	/**
//	 * 获取country filter选择的国家名
//	 *
//	 * @return
//	 */
//	public List<String> getCountryFilter() {
//		return filterCountryName;
//	}

	public void changeColorScheme(ColorScheme colorScheme) {

		List<PhylogeneticTreePanel> existedPhylogeneticTreePanels = main.getExistedPhylogeneticTreePanels();
		for (PhylogeneticTreePanel phylogeneticTreePanel : existedPhylogeneticTreePanels) {
			GraphicsNode root = phylogeneticTreePanel.getRootNode();

			assignNodeColor4treePanel(colorScheme, root);
		}
		setColorScheme(colorScheme);

		refreshPhylogeneticTree();

	}

	private CountryRender countryRender;

	public void assignNodeColor4treePanel(ColorScheme colorScheme, GraphicsNode root) {
		switch (colorScheme) {
		case NO_COLOR:
			TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
				if (node.getChildCount() == 0) {
					node.getDrawUnit().setLineColor(Color.black);
				} else {
					node.getDrawUnit().setLineColor(Color.lightGray);
				}
			});
			break;
		case COUNTRIESREGIONS:
			if (countryRender == null) {
				CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
				CountriesByContinent countriesByContinent = countryJsonOperator.getCountriesByContinent();
				countryRender = new CountryRender(countriesByContinent);
			}
			countryRender.renderNodes(root);
			break;
		case GENDER:
			GendersColorEntity gendersColorEntity = new GendersColorEntity();
			gendersColorEntity.obatainGendersColorEntity(this);
			GenderRender genderRender = new GenderRender(gendersColorEntity);
			genderRender.renderNodes(root);
			break;
		case PATIENTAGE:
			AgesEntity agesEntity = new AgesEntity();
			agesEntity.obatainEntities();
			PatientAgeRender patientAgeRender = new PatientAgeRender(agesEntity);
			patientAgeRender.renderNodes(root);
			break;
		case COLLECTIONDATE:
			DatesEntity entities = new DatesEntity();
			entities.obatainEntities(this);
			CollectionDateRender render = new CollectionDateRender(entities);
			render.renderNodes(root);
			break;
		case CUSTOMIZED:
			CustomizedRender customizedRenderrender = new CustomizedRender(this);
			customizedRenderrender.renderNodes(root);
			break;
		default:
			break;
		}
	}

	public void setColorScheme(ColorScheme colorScheme) {
		this.colorScheme = colorScheme;
	}

	public ColorScheme getColorScheme() {
		return colorScheme;
	}

	/**
	 * 在需要与渲染联动时调动此方法
	 */
	public void doLastColorSchemeRendering() {
		changeColorScheme(this.colorScheme);
	}

	/**
	 * “##RENDER_SCHEME”为声明的关键字，表示自定义渲染之前先进行的自动化渲染。“=”后面是渲染模式。依次为：1，No color
	 * rendering ; 2 Countries & regions; 3 Gender; 4 Patient age; 5 Collection
	 * date。
	 * 
	 * @return
	 */
	public int getLastColorSchemeIndex() {
		int ret = 1;

		switch (colorScheme) {
		case NO_COLOR:
			break;
		case COUNTRIESREGIONS:
			ret = 2;
			break;
		case GENDER:
			ret = 3;
			break;
		case PATIENTAGE:
			ret = 4;
			break;
		case COLLECTIONDATE:
			ret = 5;
			break;
		default:
			// CUSTOMIZED
			ret = 0;
			break;
		}
		return ret;
	}

	/**
	 * 在需要与Branch length的设置联动时调用此方法
	 */
	public void doLastBranchLengthSetting() {
		getNewFixedThreadPool().execute(() -> {
			BaseLayout currLayout = getSelectedPhylogeneticTreePanel().getCurrLayout();
			BranchLengthType branchLengthType = currLayout.getBranchLengthType();

			setBranchLengthType(branchLengthType);
		});
	}

	/**
	 * @param currNode: 用户点击时的节点！
	 * @param b         : true for up; false for down
	 */
	public void ladderizeNode(GraphicsNode currNode, boolean b) {
		TreeMap<Integer, List<GraphicsNode>> mapOfNodesInSameDeepth = new TreeMap<Integer, List<GraphicsNode>>(
				new Comparator<Integer>() {
					@Override
					public int compare(Integer obj1, Integer obj2) {
						int factor = b ? 1 : -1;
						return factor * obj1.compareTo(obj2);
					}
				});

		ladderizeNode(currNode, mapOfNodesInSameDeepth);

	}

	private void ladderizeNode(GraphicsNode currentNode, Map<Integer, List<GraphicsNode>> mapOfNodesInSameDeepth) {
		mapOfNodesInSameDeepth.clear();
		int childCount = currentNode.getChildCount();
		// If current node is leaf or all children is leaf,don't need to ladderize!
		if (currentNode.getChildCount() == 0 || isAllNodesAreLeaf(currentNode)) {
			return;
		}
		GraphicsNode tempNode = null;
		// if two or more child have same num of leaves, then add them to one List<Node>
		for (int i = 0; i < childCount; i++) {
			tempNode = (GraphicsNode) currentNode.getChildAt(i);

			int leafNum = TreePropertyCalculator.getLeafNumber(tempNode);

			if (mapOfNodesInSameDeepth.containsKey(leafNum)) {
				List<GraphicsNode> cnodes = mapOfNodesInSameDeepth.get(leafNum);
				cnodes.add(tempNode);
				mapOfNodesInSameDeepth.put(leafNum, cnodes);
			} else {
				List<GraphicsNode> cnodes = new ArrayList<GraphicsNode>(3);
				cnodes.add(tempNode);
				mapOfNodesInSameDeepth.put(leafNum, cnodes);
			}
		}

		currentNode.removeAllChild();

		Iterator<Entry<Integer, List<GraphicsNode>>> mapIterator = mapOfNodesInSameDeepth.entrySet().iterator();
		while (mapIterator.hasNext()) {
			Entry<Integer, List<GraphicsNode>> cnEntry = mapIterator.next();
			List<GraphicsNode> childrenOfCurrentNode = cnEntry.getValue();
			for (int m = 0; m < childrenOfCurrentNode.size(); m++) {
				GraphicsNode cnTempNode = childrenOfCurrentNode.get(m);
				cnTempNode.removeAllParent();
				currentNode.addChild(cnTempNode);
			}
		}
		for (int i = 0; i < childCount; i++) {
			ladderizeNode((GraphicsNode) currentNode.getChildAt(i), mapOfNodesInSameDeepth);
		}
	}

	private boolean isAllNodesAreLeaf(GraphicsNode node) {
		boolean allIsLeaf = true;
		for (int i = 0; i < node.getChildCount(); i++) {
			if (node.getChildAt(i).getChildCount() != 0) {
				allIsLeaf = false;
				break;
			}
		}
		return allIsLeaf;
	}

	public String getMouthNameAbbr(String name) {
		return dateHandler.getMouthNameAbbr(name);
	}

	public void setTreeLayoutSwither(LayoutSwither toplayoutSwither) {
		this.toplayoutSwither = toplayoutSwither;

	}

	public void enableTreeLayoutSwitherButtons(boolean enable) {
		SwingUtilities.invokeLater(() -> {
			toplayoutSwither.enableTreeLayoutSwitherButtons(enable);
		});
	}

	public void setLeftControlPanelContainner(LeftControlPanelContainner leftControlPanelContainner) {
		this.leftControlPanelContainner = leftControlPanelContainner;

	}

	public LeftControlPanelContainner getLeftControlPanelContainner() {
		return leftControlPanelContainner;
	}

	public LeftTreeOparetionPanel getLeftOparetionPanel() {
		return leftControlPanelContainner.getLeftOparetionPanel();
	}

	public LeftColorSchemePanel getLeftColorSchemePanel() {
		return leftControlPanelContainner.getColorSchemePanel();
	}

	public LeftTreeLayoutPanel getTreeLayoutPanel() {
		return leftControlPanelContainner.getTreeLayoutPanel();
	}

	public DateTimeFormatter getHumanReadableDataFormat() {
		return HUMAN_READABLE_FORMAT;
	}

	/**
	 * 用法： 先用 {@link #getHumanReadableDataFormat()} format一下，然后把str导入这个方法！
	 * 
	 * @param str
	 * @return
	 */
	public String getMouthNameAbbrAndYearMouthDay(String str) {
		return dateHandler.getMouthNameAbbrAndYearMouthDay(str);
	}

	/**
	 * 用法： 先用 {@link #getHumanReadableDataFormat()} format一下，然后把str导入这个方法！ 没有Day
	 * 
	 * @param str
	 * @return
	 */
	public String getMouthNameAbbrAndYearMouth(String str) {
		return dateHandler.getMouthNameAbbrAndYearMouth(str);
	}

	public void setConstrainedFromLocation(int constrainedFromLocation) {
		this.constrainedFromLocation = constrainedFromLocation;

	}

	public int getConstrainedFromLocation() {
		return constrainedFromLocation;
	}

	public void setConstrainedToLocation(int constrainedToLocation) {
		this.constrainedToLocation = constrainedToLocation;

	}

	public int getConstrainedToLocation() {
		return constrainedToLocation;
	}

	public int getRealGenomeSizeForAnalysis() {
		return constrainedToLocation - constrainedFromLocation + 1;
	}

	public void showGlobalTreePanel() {
		main.showGlobalTreePanel();
	}

	public CustomizedSaveBean getCustomizedSaveBean() {
		return customizedSaveBean;
	}

	/**
	 * 如果返回了null,那么需要程序自己再从头去计算。
	 * 
	 * @return
	 */
	public synchronized Map<CGBID, List<StateAfterMutation>> getNodeID2ListOfStateAfterMutations() {

		if (nodeID2ListOfStateAfterMutations == null) {
			// yudalang CGB2.0是不需要这个Map的所有这里为了兼容现在的情况就返回null
			return null;
		}
		if (nodeID2ListOfStateAfterMutations.isEmpty()) {
			nodeID2ListOfStateAfterMutations = StateAfterMutationOperator.getCGBID2listOfStateMutation(originalRoot,
					false);
		}
		return nodeID2ListOfStateAfterMutations;
	}

	/**
	 * 这个方法主要是供CGB2.0使用
	 */
	public void setNodeID2ListOfStateAfterMutationsInstance2beNull() {
		nodeID2ListOfStateAfterMutations = null;
	}

	public List<StateAfterMutation> getDeepClonedStatesOfNode(CGBID id) {
		Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = getNodeID2ListOfStateAfterMutations();
		List<StateAfterMutation> parentL = nodeID2ListOfStateAfterMutations.get(id);
		List<StateAfterMutation> parentLiStateAfterMutations = MutationOperator
				.deepCloneListOfStateAfterMutation(parentL);

		return parentLiStateAfterMutations;
	}

	public void setEarliestAndLatestDatesTwoTuple(LocalDate earliestDateStr, LocalDate latestDate) {

		this.earliestAndLatestDatesTwoTuple = Pair.of(earliestDateStr, latestDate);
	}

	public Pair<LocalDate, LocalDate> getEarliestAndLatestDatesTwoTuple() {
		return earliestAndLatestDatesTwoTuple;
	}

	public nonNeutralEvoPanel getNonNeutralEvoComponent() {
		return nonNeutralEvoComponent;
	}

	public void setNonNeutralEvoComponent(nonNeutralEvoPanel nonNeutralEvoComponent) {
		this.nonNeutralEvoComponent = nonNeutralEvoComponent;
	}

	public CDS2ProteinTranslator getCds2proteinTanslator() {
		if (cds2proteinTanslator == null) {
			cds2proteinTanslator = new CDS2ProteinTranslator();
		}
		return cds2proteinTanslator;
	}

	public ExecutorService getNewFixedThreadPool() {
		if (newFixedThreadPool == null) {
			newFixedThreadPool = Executors.newSingleThreadExecutor();
		}
		return newFixedThreadPool;
	}

	public Map<String, Integer> getGloablCountry2numberMap() {

		if (originalRootCountry2numberMap == null) {
			List<GraphicsNode> leaves = TreePropertyCalculator.getLeavesWithoutOutgroup(getOriginalRootNode());
			originalRootCountry2numberMap = new HashMap<String, Integer>();
			for (GraphicsNode node : leaves) {

				String countryName = node.getCountryName();
				boolean containsKey = originalRootCountry2numberMap.containsKey(countryName);
				originalRootCountry2numberMap.put(countryName,
						containsKey ? originalRootCountry2numberMap.get(countryName) + 1 : 1);
			}
		}
		return originalRootCountry2numberMap;
	}

	public void recoverAllGraphicsEffects() {
		TreeOperationUtil.recursiveIterateTreeIF(getTreeLayoutProperties().getRoot(), node -> {
			node.getDrawUnit().recover2PrimaryStates();
		});

		getTreeLayoutProperties().recover2defaultFont();

		doLastColorSchemeRendering();

		refreshPhylogeneticTree();

	}

	public void setMutationRateValues(List<TwoTuple<String, String>> mutationRateValues) {
		this.mutationRateValues = mutationRateValues;
	}

	public List<TwoTuple<String, String>> getMutationRateValues() {
		return mutationRateValues;
	}

}
