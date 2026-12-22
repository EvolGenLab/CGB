package egps.module.ncov.dialog;

import java.awt.Component;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.apache.commons.io.FileUtils;

import egps.SarsCov2Icons;
import egps.common.gui.dialog.EGPSFileChooser;
import egps.common.gui.dialog.SwingDialog;
import egps.common.io.WebReaderUtil;
import egps.common.model.datatransfer.Tuple;
import egps.common.util.EGPSFileUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.translation.EvolTreeBasedNode2NodeAAChangeCalculator;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.enums.BranchLengthType;
import egps.module.ncov.enums.ColorScheme;
import egps.module.ncov.gui.tree.CollapseDialog;
import egps.module.ncov.gui.tree.DialogMoreInformation;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.ParseLocalTree;
import egps.module.ncov.model.structure.ParserAssistant;
import egps.module.ncov.model.tree.CollapseProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.render.CustomizedRenderUtil;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.ImportDataConfigBean;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.valuable.FormatPrintUtil;

public class TreePopupMenu {

	final protected SarsCov2ViewerController controller;
	protected boolean isShowInVersion = true;
	private TreeLayoutProperties treeLayoutProperties;

	protected GraphicsNode currNode = null;
	protected static DecimalFormat deciFor = new DecimalFormat("#.######");

	protected JPopupMenu popInternalNodeRightClick;
	private JMenuItem clearAnnotatonJmenu4internalNode;
	private EvolTreeBasedNode2NodeAAChangeCalculator evolTreeBasedNode2NodeAAChangeCalculator;
	private boolean debug = false;

	private Tuple<GraphicsNode> tempDebugTuple = new Tuple<GraphicsNode>(null);
	private ParserAssistant parserAssistant = new ParserAssistant();
	protected StringBuilder sBuilder = new StringBuilder();

	Function<IMutation4Rec, String> printSimpleMutationInfo = mutation -> {
		String origin = mutation.getAncestralState();
		int position = mutation.getPosition();
		String destination = mutation.getDerivedState();
		String newOrigin = origin;
		if (origin.length() > 3) {
			newOrigin = origin.substring(0, 1) + "..." + origin.substring(origin.length() - 1);
		}
		String newDestination = destination;
		if (destination.length() > 3) {
			newDestination = destination.substring(0, 1) + "..." + destination.substring(destination.length() - 1);
		}
		return newOrigin + "" + position + "" + newDestination;

	};
	Function<IMutation4Rec, String> printAllMutationInfo = mutation -> {
		return mutation.toString();
	};
	protected JMenuItem showInRightByCurrentRoot;
	protected JMenuItem showInRightByOriginalRoot;

	protected final String BUTTOM_HTML_STRING = "<br><i>Right click or left click with alt to see more information<br>"
			+ "Right click and open new tab to see clade</i>";

	protected JMenuItem clearCollapseNode;
	private JMenuItem pasteNodeAsSiblingJMenuItem;
	private JMenuItem detachNodeMenuItem;
	private JMenuItem clearAnnotaton4blinkArea;
	private JMenuItem clearCollapseNode4blinkArea;
	private JMenuItem refreshPhylogeneticTreePanel;
	private JMenuItem recover2defaultGraphicEffects;
	private JMenuItem removeAllSelections;
	private JMenuItem removeCustomizedColors;
	protected JMenuItem selectDescendants;
	private JMenuItem exportItem;
	private JMenuItem refreshMutationFreq;
	protected JPopupMenu popLeafRigtClick;

	public TreePopupMenu(SarsCov2ViewerController controller) {
		this.controller = controller;

	}

	public TreeLayoutProperties getTreeLayoutProperties() {
		if (treeLayoutProperties == null) {
			treeLayoutProperties = controller.getTreeLayoutProperties();
		}
		return treeLayoutProperties;
	}

	protected JMenuItem detachNodeJMenuItem() {

		detachNodeMenuItem = new JMenuItem("Detach node");
		detachNodeMenuItem.setToolTipText("Detach this node or cut this node.");
		detachNodeMenuItem.addActionListener(e -> {
			SwingUtilities.invokeLater(() -> {
				currNode.getParent().removeChild(currNode);
				tempDebugTuple.setElement(currNode);
				controller.refreshPhylogeneticTree();
			});
		});

		return detachNodeMenuItem;
	}

// 这个功能暂时都去掉了
//	private JMenuItem pasteNodeAsSiblingJMenuItem() {
//
//		pasteNodeAsSiblingJMenuItem = new JMenuItem("Paste node as sibling");
//		pasteNodeAsSiblingJMenuItem.setToolTipText("Detach this node or cut this node.");
//		pasteNodeAsSiblingJMenuItem.addActionListener(e -> {
//			SwingUtilities.invokeLater(() -> {
//				GraphicsNode element = tempDebugTuple.getElement();
//				currNode.getParent().addChild(element);
//				tempDebugTuple.setElement(null);
//				controller.reCalculateTreeLayoutAndRefreshViewPort();
//			});
//		});
//
//		return pasteNodeAsSiblingJMenuItem;
//	}

	public void displayMoreInformation4leaf(GraphicsNode selectedNode) {
		List<String> internalNodeTooltipInformation = getLeafTooltipInformation(selectedNode, true);
		List<IMutation> allMutationsFromRoot = NodeMutationOperator.getAllMutationsFromRoot(selectedNode);
		SarsCov2MainFrame.getInstance().glassPaneStop();
		showMoreInformationDialog(internalNodeTooltipInformation, allMutationsFromRoot);
	}

	private JMenuItem getBackMutationPresenterItem() {

		JMenuItem displayPresentBackMutationsItem = new JMenuItem("Present back mutations");
		// displayGenomicMutationPresenterItem.setIcon(SarsCov2Icons.get("color.png"));
		displayPresentBackMutationsItem.setToolTipText("Display all mutations in the Back Mutation Presenter module.");
		ActionListener recolorActionListener = e -> {
			controller.getNewFixedThreadPool().execute(() -> {
				displayBackMutationPresenter();
			});
		};
		displayPresentBackMutationsItem.addActionListener(recolorActionListener);
		return displayPresentBackMutationsItem;
	}

	protected void displayBackMutationPresenter() {
		List<IMutation> allMutationsFromRoot = NodeMutationOperator.getAllMutationsFromRoot(currNode);
		StringBuilder sBuilder = new StringBuilder();
		for (IMutation iMutation : allMutationsFromRoot) {
			sBuilder.append(iMutation.getFullInformation()).append(",");
		}
		sBuilder.deleteCharAt(sBuilder.length() - 1);

		egps.module.backmutpresenter.Method4DirectOpen method4DirectOpen = new egps.module.backmutpresenter.Method4DirectOpen();
		method4DirectOpen.openModuleWithInputStrings(Arrays.asList(sBuilder.toString()));
	}

	private JMenuItem getDisplayGenomicMutationPresenterItem() {

		JMenuItem displayGenomicMutationPresenterItem = new JMenuItem("Display all mutations");
		// displayGenomicMutationPresenterItem.setIcon(SarsCov2Icons.get("color.png"));
		displayGenomicMutationPresenterItem
				.setToolTipText("Display all mutations in the Genomic Mutation Presenter module.");
		ActionListener recolorActionListener = e -> {
			displayAllNucletideMutationsInGenomutationPresenter();
		};
		displayGenomicMutationPresenterItem.addActionListener(recolorActionListener);
		return displayGenomicMutationPresenterItem;
	}

	protected void displayAllNucletideMutationsInGenomutationPresenter() {
		controller.getNewFixedThreadPool().execute(() -> {
			egps.module.genomicmutpre.Method4DirectOpen turn2actionGMP = new egps.module.genomicmutpre.Method4DirectOpen();
			Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
					.getNodeID2ListOfStateAfterMutations();
			List<StateAfterMutation> list = nodeID2ListOfStateAfterMutations.get(currNode.getCGBIDInstance());

			EvolTreeBasedNode2NodeAAChangeCalculator node2NodeAAChangeCalculator = getNode2NodeAAChangeCalculator();
			WholeGenomeRecover0304 wholeTreeRecover = node2NodeAAChangeCalculator.getWholeTreeRecover();
			StatesDissector statesDissector = new StatesDissector();
			List<IMutation4Rec> allMutationsFromRoot = statesDissector.inferMutationsOfTwoListsOfStateAfterMutations(
					new ArrayList<>(), list, wholeTreeRecover.getRefGenomeSequence());

			List<String> inputList = new ArrayList<>();
			try {
				List<String> contentList = EGPSFileUtil.getContentFromInputStreamAsLines(
						egps.module.genomicmutpre.Method4DirectOpen.class.getResourceAsStream("example3.txt"));
				inputList.addAll(contentList.subList(0, 49));
			} catch (IOException e1) {
				e1.printStackTrace();
			}
			inputList.add("variant= ");
			// inputList.add("69 254,0,0,255 HV69-");
			for (IMutation mutation : allMutationsFromRoot) {
				inputList.add(
						String.valueOf(mutation.getPosition()) + "\t254,0,0,255\t" + mutation.getFullInformation());
			}
			String title = getTitle(currNode);
			inputList.set(0, title);

			turn2actionGMP.openModuleWithInputStrings(inputList);
		});
	}

	protected String getTitle(GraphicsNode currNode2) {

		String str = null;
		if (currNode2.getChildCount() == 0) {
			str = currNode2.getName();
		} else {
			str = currNode2.getCGBID();
		}
		return "$axis:title=".concat(str);
	}

	private JMenuItem getDisplayAAMutationPresenterItem() {

		JMenuItem displayAAMutationPresenterItem = new JMenuItem("Display amino-acid mutations");
		// displayGenomicMutationPresenterItem.setIcon(SarsCov2Icons.get("color.png"));
		displayAAMutationPresenterItem
				.setToolTipText("Display amino-acid mutations in the Genomic Mutation Presenter module.");
		ActionListener recolorActionListener = e -> {
			dispalyAllAAMutationInGenomutationpresenter();
		};
		displayAAMutationPresenterItem.addActionListener(recolorActionListener);
		return displayAAMutationPresenterItem;
	}

	protected void dispalyAllAAMutationInGenomutationpresenter() {
		controller.getNewFixedThreadPool().execute(() -> {
			egps.module.genomicmutpre.Method4DirectOpen turn2actionGMP = new egps.module.genomicmutpre.Method4DirectOpen();
			Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
					.getNodeID2ListOfStateAfterMutations();
			List<StateAfterMutation> list = nodeID2ListOfStateAfterMutations.get(currNode.getCGBIDInstance());
			EvolTreeBasedNode2NodeAAChangeCalculator node2NodeAAChangeCalculator = getNode2NodeAAChangeCalculator();
			WholeGenomeRecover0304 wholeTreeRecover = node2NodeAAChangeCalculator.getWholeTreeRecover();
			StatesDissector statesDissector = new StatesDissector();
			List<IMutation4Rec> allMutationsFromRoot = statesDissector.inferMutationsOfTwoListsOfStateAfterMutations(
					new ArrayList<>(), list, wholeTreeRecover.getRefGenomeSequence());

			List<String> inputList = new ArrayList<>();
			try {
				List<String> contentList = EGPSFileUtil.getContentFromInputStreamAsLines(
						egps.module.genomicmutpre.Method4DirectOpen.class.getResourceAsStream("example3.txt"));
				inputList.addAll(contentList.subList(0, 49));
			} catch (IOException e1) {
				e1.printStackTrace();
			}
			inputList.add("variant= ");
			// inputList.add("69 254,0,0,255 HV69-");

			// 获取从root开始的氨基酸突变
			List<IMutation> mutList = MutationOperator.imutation4Rect2Imutation(allMutationsFromRoot);
			List<NtAndAAMutation> aaMutations = null;
			List<StateAfterMutation> rootStateAfterMutationList = new ArrayList<StateAfterMutation>();
			try {
				aaMutations = getNode2NodeAAChangeCalculator()
						.node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList(rootStateAfterMutationList,
								mutList);
			} catch (ParseException e1) {

				e1.printStackTrace();
			}

			// 同一个codon的不同碱基的突变，属于同一个氨基酸突变,对于同一位点的氨基酸突变进行合并
			List<NtAndAAMutation> mergeAAMutations = getNode2NodeAAChangeCalculator().getMergeAAmut(aaMutations);

			for (NtAndAAMutation mutation : mergeAAMutations) {

				StringBuilder aaMutString = new StringBuilder();
				aaMutString.append(mutation.getcDSName()).append(": ").append(mutation.getAAmut());
				inputList.add(String.valueOf(mutation.getNtPosition()) + "\t254,0,0,255\t" + aaMutString.toString());

			}
			String title = getTitle(currNode);
			inputList.set(0, title);
			turn2actionGMP.openModuleWithInputStrings(inputList);
		});
	}

	private JMenuItem getRecolorJMenuItem4all() {
		JMenuItem recolor = new JMenuItem("Recolor...");
		recolor.setIcon(SarsCov2Icons.get("color.png"));
		recolor.setToolTipText("Recolor this node and its descendents, including internal nodes and leafs.");
		ActionListener recolorActionListener = e -> {
			CustomizedRenderUtil.actions4Recolor2all(controller, currNode);
		};
		recolor.addActionListener(recolorActionListener);
		return recolor;
	}

	private JMenuItem getZoomInThisNodeJMenuItem() {
		JMenuItem zoomInThisNode = new JMenuItem("Zoom in this node");
		zoomInThisNode.setIcon(SarsCov2Icons.get("zoomIn2.png"));
		zoomInThisNode.setToolTipText("Zoom in the area of this node.");
		zoomInThisNode.addActionListener(e -> {
			List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
			if (selectedNodes.size() > 0) {
				controller.discreteZoomInOrOut(2500, 2500);
				controller.resetZoomLayoutPanel(2500, 2500);
			}
		});
		return zoomInThisNode;
	}

	/**
	 * 内节点右击时显示的菜单栏
	 * 
	 * @return
	 */
	protected JPopupMenu getPopInternalNodeRightClick() {

		popInternalNodeRightClick = new JPopupMenu();

		JMenuItem showInRightByCurrentRoot = getShowInRightByCurrentRootJMenuItem();
		JMenuItem showInRightByOriginalRoot = getShowInRightByOriginalRootjMenuItem();

		JMenuItem annotation = new JMenuItem("Annotation...");
		annotation.setToolTipText("Annotate this clade.");
		annotation.setIcon(SarsCov2Icons.get("Annotation.png"));
		annotation.addActionListener(e -> {
			NodeAnnotationDialogContainer nodeAnnotationDialog = new NodeAnnotationDialogContainer(controller,
					currNode);
			controller.getSelectedPhylogeneticTreePanel().setIsShowAnnotation(false);
			nodeAnnotationDialog.setVisible(true);
		});

		JMenuItem ladderizeUp = new JMenuItem("Ladderize up");
		ladderizeUp.setIcon(SarsCov2Icons.get("ladderizeUp.png"));
		ladderizeUp.setToolTipText("Ladderize up this clade.");
		ladderizeUp.addActionListener(e -> {
			SwingUtilities.invokeLater(() -> {
				controller.ladderizeNode(currNode, true);
				controller.reCalculateTreeLayoutAndRefreshViewPort();
			});
		});

		JMenuItem ladderizeDown = new JMenuItem("Ladderize down");
		ladderizeDown.setIcon(SarsCov2Icons.get("ladderizeDown.png"));
		ladderizeDown.setToolTipText("Ladderize down this clade.");
		ladderizeDown.addActionListener(e -> {
			SwingUtilities.invokeLater(() -> {
				controller.ladderizeNode(currNode, false);
				controller.reCalculateTreeLayoutAndRefreshViewPort();
			});
		});

		JMenuItem collapseNode = new JMenuItem("Collapse");
		collapseNode.setIcon(SarsCov2Icons.get("collapse.png"));
		collapseNode.setToolTipText("Collapse current selected node.");
		collapseNode.addActionListener(e -> {
			collapseThisNode(currNode);
		});

		clearCollapseNode = new JMenuItem("Uncollapse");
		clearCollapseNode.setIcon(SarsCov2Icons.get("recoverCollapse.png"));
		clearCollapseNode.setToolTipText("Recover this collapsed node.");
		clearCollapseNode.addActionListener(e -> {
			unCollapseThisNode(currNode);
		});

		JMenuItem swapNodeJMenuItem = new JMenuItem("Swap nodes");
		swapNodeJMenuItem.setIcon(SarsCov2Icons.get("swapNode.png"));
		swapNodeJMenuItem.setToolTipText("Swap this node with its sibling.");
		swapNodeJMenuItem.addActionListener(e -> {
			SwingUtilities.invokeLater(() -> {
				swapNode(currNode);
				controller.reCalculateTreeLayoutAndRefreshViewPort();
			});
		});

		clearAnnotatonJmenu4internalNode = new JMenuItem("Clear annotions");
		clearAnnotatonJmenu4internalNode.setIcon(SarsCov2Icons.get("remove.png"));
		clearAnnotatonJmenu4internalNode.setToolTipText("Clear annotations located in this node or descents.");
		clearAnnotatonJmenu4internalNode.addActionListener(e -> {
			Set<GraphicsNode> nodeSet = new HashSet<>();
			TreeOperationUtil.recursiveIterateTreeIF(currNode, node -> {
				nodeSet.add(node);
			});
			controller.getSelectedPhylogeneticTreePanel().getMainAnnotationsProperties()
					.clearSelectedAnnotation(nodeSet);

			controller.reCalculateTreeLayoutAndRefreshViewPort();
		});

		JMenuItem displayNodeInformation = new JMenuItem("Display more information");
		displayNodeInformation.setIcon(SarsCov2Icons.get("information.png"));
//			displayNodeInformation.setToolTipText("Display more information on node to closer see the details!");
		displayNodeInformation.addActionListener(e -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			// 这里的glassPane的关闭，在displayMoreInformation4leaf()方法的内部，在运算完毕dialog跳出之前
			SwingUtilities.invokeLater(() -> {
			displayMoreInformation4internalNode(currNode);

			});

		});

//			updateMutationFrequency = new JMenuItem("Update mutation frequency");
//			updateMutationFrequency.setIcon(SarsCov2Icons.get("updateMutation.png"));
//			updateMutationFrequency.setToolTipText("Re-caluculate mutation frequency by using this node!");
//			updateMutationFrequency.addActionListener(e -> {
//				controller.letGenomeViewUpdateStaticBarPlot(currNode);
//			});

		JMenuItem outputLeavesInforJMenu = new JMenuItem("Export leaf information");
		outputLeavesInforJMenu.setIcon(SarsCov2Icons.get("Export.png"));
		outputLeavesInforJMenu.setToolTipText("Export leaf information as tsv format.");
		outputLeavesInforJMenu.addActionListener(e -> {

			EGPSFileChooser egpsFileChooser = new EGPSFileChooser(this.getClass());
			FileNameExtensionFilter filter = new FileNameExtensionFilter("text(.txt)", "txt");
			egpsFileChooser.setFileFilter(filter);
			int showOpenDialog = egpsFileChooser.showSaveDialog(SarsCov2MainFrame.getInstance());
			if (showOpenDialog == EGPSFileChooser.APPROVE_OPTION) {
				exportLeavesInformation(egpsFileChooser.getSelectedFile());
			}

		});

		JMenuItem selectAllDescendant = new JMenuItem("Select all descendant nodes");
		selectAllDescendant.setIcon(SarsCov2Icons.get("selectall.png"));
//			selectAllDescendant.setToolTipText("Set all descendant nodes selected!");
		selectAllDescendant.addActionListener(e -> {
			selectedAllDescendants4SingleInternalNode(currNode);
		});

		JMenuItem clearSelect = new JMenuItem("Set all descendant nodes unselected");
		clearSelect.setIcon(SarsCov2Icons.get("clearselect.png"));
//			clearSelect.setToolTipText("Set all descendant nodes unselected!");
		clearSelect.addActionListener(e -> {
			clearSelcetionAllDescendants4SingleInternalNode(currNode);
		});

		popInternalNodeRightClick.add(showInRightByCurrentRoot);
		popInternalNodeRightClick.add(showInRightByOriginalRoot);

		addShowWholeDataMenu();
		popInternalNodeRightClick.addSeparator();

		popInternalNodeRightClick.add(getZoomInThisNodeJMenuItem());
		popInternalNodeRightClick.add(selectAllDescendant);
		popInternalNodeRightClick.add(clearSelect);
		popInternalNodeRightClick.addSeparator();

		popInternalNodeRightClick.add(displayNodeInformation);
		popInternalNodeRightClick.add(outputLeavesInforJMenu);
		popInternalNodeRightClick.addSeparator();

		popInternalNodeRightClick.add(swapNodeJMenuItem);
		popInternalNodeRightClick.add(ladderizeUp);
		popInternalNodeRightClick.add(ladderizeDown);
		popInternalNodeRightClick.addSeparator();

		popInternalNodeRightClick.add(collapseNode);
		

		popInternalNodeRightClick.add(clearCollapseNode);
		popInternalNodeRightClick.addSeparator();

		popInternalNodeRightClick.add(annotation);
		popInternalNodeRightClick.add(clearAnnotatonJmenu4internalNode);
		popInternalNodeRightClick.addSeparator();

		JMenuItem branchColor = getRecolorJMenuItem4all();
		popInternalNodeRightClick.add(branchColor);

		if (isShowInVersion) {
			popInternalNodeRightClick.addSeparator();
			popInternalNodeRightClick.add(detachNodeJMenuItem());
		}

		popInternalNodeRightClick.addSeparator();
		popInternalNodeRightClick.add(getBackMutationPresenterItem());
		popInternalNodeRightClick.addSeparator();
		popInternalNodeRightClick.add(getDisplayGenomicMutationPresenterItem());
		popInternalNodeRightClick.add(getDisplayAAMutationPresenterItem());

		return popInternalNodeRightClick;
	}

	protected void addShowWholeDataMenu() {

		// 当为从网络获取的sample数据时才显示该按钮
		ImportDataConfigBean importDataConfigBean = SarsCov2MainFrame.getImportDataConfigBean();
		if (importDataConfigBean.isImportDataFromWeb() && importDataConfigBean.isImportSampleTreeFromWeb()) {

			// ==================================

			JMenuItem showWholeData = new JMenuItem("View this clade (Unsampled tree) in new tab");
			showWholeData.setIcon(SarsCov2Icons.get("tab.png"));
			showWholeData.setToolTipText("Showing this clade of unsampled tree in a new tab");
			showWholeData.addActionListener(e -> {
				controller.getNewFixedThreadPool().execute(() -> {

//						// 如果是第一次点击，需要载入全数据和重置nodeID2ListOfStateAfterMutations
//						if (showWholeTreeFirstClick) {
//							SarsCov2MainFrame.getInstance().glassPaneStart();
//
//							// 从网络获取全样本数据
//							try {
//								List<String> mainFileContents = null;
//								List<String> accFileContents = null;
//
//								mainFileContents = WebReaderUtil.getXZCompressedFirstContentFromUrl(
//										NeededResource4SARSCov2.MAIN_DATA_FILE_ZIPURL);
//								accFileContents = WebReaderUtil.getXZCompressedFirstContentFromUrl(
//										NeededResource4SARSCov2.ACCESSIONNUMBERS_ZIPURL);
//
//								NCov19Data<GraphicsNode> data = IOEncapsulator.parseSarscovFromContent(mainFileContents,
//										accFileContents, GraphicsNode.class);
//
//								// 这个convert的步骤也需要一点时间
//								controller.setWholeDataRoot(data.getGraphicsRootNode());
//								Node4BasicNCov19 wholeTreeDataNode = data.getRootNode();
//
//								// 重置nodeID2ListOfStateAfterMutations
//								Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
//										.getNodeID2ListOfStateAfterMutations();
//								nodeID2ListOfStateAfterMutations.clear();
//								WholeGenomeRecover0304 wholeGenomeRecover0304 = new WholeGenomeRecover0304();
//								FinalNodeStatesConsumer con = new FinalNodeStatesConsumer() {
//									@Override
//									public void accept(Node4BasicNCov19 wholeTreeDataNode,
//											List<IMutation> cumulatedMutations, List<StateAfterMutation> states) {
//										if (currNode.getLocalDate() != null) {
//											nodeID2ListOfStateAfterMutations.put(wholeTreeDataNode.getCGBIDInstance(), states);
//										}
//
//									}
//								};
//
//								wholeGenomeRecover0304.memorySaveIterateWholeTree2doSomeThing(wholeTreeDataNode, con);
//
//							} catch (Exception e1) {
//								e1.printStackTrace();
//							}
//
//						}
//
//						List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
//						if (selectedNodes.size() > 0) {
//							GraphicsNode graphicsNode = selectedNodes.get(0);
//							String targetID = graphicsNode.getCGBID();
//
//							GraphicsNode wholeTreeNode = controller.getWholeDataRoot();
//							Tuple<GraphicsNode> node2view = new Tuple<GraphicsNode>(null);
//
//							TreeOperationUtil.recursiveIterateLevelTraverse(wholeTreeNode, node -> {
//								if (node.getCGBID().equals(targetID)) {
//									node2view.setElement(node);
//								}
//							});
//
//							if (node2view.getElement() == null) {
//								System.err.println("Internal error: " + getClass());
//							} else {
//								controller.getMain().addPhylogeneticTreeTab(node2view.getElement());
//							}
//						}
//
//						showWholeTreeFirstClick = false;
//						SarsCov2MainFrame.getInstance().glassPaneStop();

//						=====新的局部解析的方式====

					Logger global = Logger.getGlobal();
					global.log(Level.INFO, "开始按钮动作");
					List<String> mainFileContents = null;
					List<String> accFileContents = null;
					try {

//							========网络读取=========
						mainFileContents = WebReaderUtil
								.getXZCompressedFirstContentFromUrl(NeededResource4SARSCov2.MAIN_DATA_FILE_ZIPURL);
						accFileContents = WebReaderUtil
								.getXZCompressedFirstContentFromUrl(NeededResource4SARSCov2.ACCESSIONNUMBERS_ZIPURL);

//							==本地读取===
//							CompressedFileReader bulkyZipDataReader = new BulkyXZDataReader();
//							bulkyZipDataReader.setZipFile("C:\\Users\\yjn\\Desktop\\ParseLocalTreeTest\\data.2022-02-15.tar.xz");
//							Pair<List<String>, List<String>> phylogeneticTreeDataInformation = bulkyZipDataReader
//									.getPhylogeneticTreeDataInformation();
//							
//							mainFileContents = phylogeneticTreeDataInformation.getLeft();
//							accFileContents = phylogeneticTreeDataInformation.getRight();
//							==================

						NCov19Data<GraphicsNode> data;

						global.log(Level.INFO, "完成文件读取");
						ParseLocalTree parseLocalTree = new ParseLocalTree();
						mainFileContents.set(4, parseLocalTree.parse(String.valueOf(currNode.getCgbIDFirst()),
								String.valueOf(currNode.getCgbIDLast()), mainFileContents.get(4)));
						data = IOEncapsulator.parseSarscovFromContent(mainFileContents, accFileContents,
								GraphicsNode.class);
						GraphicsNode localTreeRoot = data.getRootNode();
						controller.getMain().addPhylogeneticTreeTab(localTreeRoot);
						global.log(Level.INFO, "加载完成");
						// 要更新 controller里的NodeID2ListOfStateAfterMutations，否则getAAMutString会报异常
						Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
								.getNodeID2ListOfStateAfterMutations();

						EvolNodeUtil.iterateByLevelTraverse(localTreeRoot, n -> {
							List<IMutation> allMutations = NodeMutationOperator.getAllMutationsFromRoot(currNode);
							allMutations.addAll(NodeMutationOperator.getAllMutationsFromRoot(n));
							WholeGenomeRecover0304 wholeGenomeRecover0304 = new WholeGenomeRecover0304();
							try {
								List<StateAfterMutation> stateAfterMutations = wholeGenomeRecover0304
										.processAllMutation(allMutations);
								if (!nodeID2ListOfStateAfterMutations.containsKey(n.getCGBIDInstance())) {
									nodeID2ListOfStateAfterMutations.put(n.getCGBIDInstance(), stateAfterMutations);
								}
							} catch (ParseException e1) {

								e1.printStackTrace();
							}
						});
						global.log(Level.INFO, "NodeID2ListOfStateAfterMutations更新完成");
//								

					} catch (Exception e1) {

						e1.printStackTrace();
					}

				});

//				========================================
			});
			popInternalNodeRightClick.add(showWholeData);

		}
	}

	protected void exportLeavesInformation(File localFinalFile) {
		final File file = localFinalFile;
		controller.getNewFixedThreadPool().execute(() -> {

			String fname = file.getName(); // 从文件名输入框中获取文件名
			File selectedFile = file;
			// 假如用户填写的文件名不带我们制定的后缀名，那么我们给它添上后缀
			if (fname.indexOf(".txt") == -1) {
				selectedFile = new File(selectedFile.getParentFile(), fname + ".txt");
			}

			final String comma = "\t";
			StringBuilder sBuilder = new StringBuilder();

			for (String ele : NCov19Data.LEAF_ELEMENT_NAMES) {
				sBuilder.append(ele).append(comma);
			}
			List<GraphicsNode> leavesWithoutOutgroup = new ArrayList<>();

			Set<String> targetLeaves = new HashSet<>();
			List<GraphicsNode> leaves = EvolNodeUtil.getLeaves(currNode);
			for (GraphicsNode leaf : leaves) {
				targetLeaves.add(leaf.getAccessionNumber());
			}
			EvolNodeUtil.recursiveIterateTreeIF(controller.getOriginalRootNode(), node -> {
				if (node.getChildCount() == 0) {
					if (targetLeaves.contains(node.getAccessionNumber())) {
						leavesWithoutOutgroup.add(node);
					}
				}
			});

			for (GraphicsNode node : leavesWithoutOutgroup) {
				sBuilder.append("\n");
				sBuilder.append(node.getName()).append(comma);
				sBuilder.append(node.getAccessionNumber()).append(comma);
				sBuilder.append(node.getCGBID()).append(comma);
				sBuilder.append(node.getRealBranchLength()).append(comma);

				if (node.getMutations() != null) {
					sBuilder.append(node.getMutations());
				}
				sBuilder.append(comma);

				DateTimeFormatter humanReadableDataFormat = controller.getHumanReadableDataFormat();
				LocalDate date = getTreeLayoutProperties().getLeafID2DateMap().get(node.getID());
				if (date == null) {
					continue;
				}
				String format2 = humanReadableDataFormat.format(date);
				sBuilder.append(format2).append(comma);
				sBuilder.append(node.getAge() == -1 ? "" : node.getAge()).append(comma);
				sBuilder.append(node.getSexual()).append(comma);
				sBuilder.append(node.getCountryName()).append(comma);
				sBuilder.append(node.getProvince()).append(comma);

				List<IMutation> allMutationsFromRoot = NodeMutationOperator.getAllMutationsFromRoot(node);

				sBuilder.append(MutationOperator.mutationList2FullString(allMutationsFromRoot)).append(comma);

			}

			try {
				FileUtils.writeStringToFile(selectedFile, sBuilder.toString(), StandardCharsets.UTF_8);
			} catch (IOException e1) {
				e1.printStackTrace();
			}

			SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Export successfully",
					"The tsv format file of leaf information successfully exported in\n"
							+ selectedFile.getAbsolutePath());

		});
	}

	/**
	 * 
	 * 右击节点，选择collapse时会调用此方法
	 * 
	 * @title collapseSingleInternalNode
	 * @lastModifiedDate 2022-11-30 13:47
	 * @author
	 * @since 1.7
	 * 
	 * @param node
	 * @return void
	 */
	public void collapseThisNode(GraphicsNode node) {
		new Thread(() -> {
			CollapseDialog collapseDialog = new CollapseDialog(node.getDrawUnit().getLineColor());
			collapseDialog.setCallBackConsumer((color, integer) -> {
				node.setCollapse(true);
				getTreeLayoutProperties().initializeRoot();
				Map<Integer, CollapseProperty> collapseProportyMaps = getTreeLayoutProperties()
						.getCollapseProportyMaps();
				CollapseProperty collapseProperty = new CollapseProperty();
				collapseProperty.setColor(color.getRed(), color.getGreen(), color.getBlue());
				collapseProperty.setTriangleSize(integer);
				collapseProportyMaps.put(node.getID(), collapseProperty);
				// 现在我们不更新这个突变的Bar了
				// controller.letGenomeViewUpdateStaticBarPlot(controller.getTreeLayoutProperties().getRoot());
				controller.reCalculateTreeLayoutAndRefreshViewPort();
			});
			collapseDialog.setVisible(true);
		}).start();

	}


	/**
	 * 
	 * 右击节点，选择uncollapse时会调用此方法
	 * 
	 * @title unCollapseSingleInternalNode
	 * @createdDate 2022-11-30 13:48
	 * @lastModifiedDate 2022-11-30 13:48
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return void
	 */
	protected void unCollapseThisNode(GraphicsNode node) {
		controller.getNewFixedThreadPool().execute(() -> {
			node.setCollapse(false);
			getTreeLayoutProperties().initializeRoot();
			Map<Integer, CollapseProperty> collapseProportyMaps = getTreeLayoutProperties().getCollapseProportyMaps();
			collapseProportyMaps.remove(node.getID());
			controller.reCalculateTreeLayoutAndRefreshViewPort();
		});
	}

	/**
	 * 
	 * 此方法为右击内节点调用的选中所有子节点
	 * 
	 * @title selectedAllDescendants4InternalNode
	 * @createdDate 2022-11-29 14:13
	 * @lastModifiedDate 2022-11-29 14:13
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param currentNode
	 * @return void
	 */
	protected void selectedAllDescendants4SingleInternalNode(GraphicsNode currentNode) {
		TreeOperationUtil.recursiveIterateTreeIF(currentNode, node -> {
			node.getDrawUnit().setNodeSelected(true);
		});
		controller.refreshPhylogeneticTree();
	}

	/**
	 * 此方法为右击内节点调用的取消选中所有子节点
	 * 
	 * @title clearSelcetionAllDescendants4SingleInternalNode
	 * @createdDate 2022-11-30 14:12
	 * @lastModifiedDate 2022-11-30 14:12
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param currentNode
	 * @return void
	 */
	protected void clearSelcetionAllDescendants4SingleInternalNode(GraphicsNode currentNode) {
		TreeOperationUtil.recursiveIterateTreeIF(currentNode, node -> {
			node.getDrawUnit().setNodeSelected(false);
		});
		controller.refreshPhylogeneticTree();
	}

	/**
	 * display all information for internal node.
	 * 
	 * @title extracted
	 * @createdDate 2021-01-14 21:07
	 * @lastModifiedDate 2021-01-14 21:07
	 * @author yudalang
	 * @param selectedNode
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void displayMoreInformation4internalNode(GraphicsNode selectedNode) {
		List<String> internalNodeTooltipInformation = getInternalNodeTooltipInformation(selectedNode, true);
		List<IMutation> allMutationsFromRoot = NodeMutationOperator.getAllMutationsFromRoot(selectedNode);
		SarsCov2MainFrame.getInstance().glassPaneStop();
		showMoreInformationDialog(internalNodeTooltipInformation, allMutationsFromRoot);
	}

	protected void showMoreInformationDialog(List<String> inforList, List<IMutation> mutations) {
		int size = inforList.size();
		// yudalang: 除去最后一行是因为最后一行是一个 footer 也就是注脚
		inforList.remove(size - 1);

		inforList.add("All mutations from the root shown in this panel:");

		inforList.add(MutationOperator.mutationList2AbbrString(mutations));

		DialogMoreInformation dialog = new DialogMoreInformation(inforList, mutations);
		dialog.setTitle("More information");
		dialog.setVisible(true);

	}

	/**
	 * 
	 * 在新的tab中显示当前clade（过滤操作后的状态）的JMenuItem
	 * 
	 * @title getShowInRightByCurrentRootJMenuItem
	 * @createdDate 2020-11-25 15:26
	 * @lastModifiedDate 2020-11-25 15:26
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @return
	 * @return JMenuItem
	 */
	protected JMenuItem getShowInRightByCurrentRootJMenuItem() {

		if (showInRightByCurrentRoot == null) {
			showInRightByCurrentRoot = new JMenuItem("View this clade in new tab");
			showInRightByCurrentRoot.setIcon(SarsCov2Icons.get("tab.png"));
			showInRightByCurrentRoot.setToolTipText("Show this clade in a new tab");
			showInRightByCurrentRoot.addActionListener(e -> {
				List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
				if (selectedNodes.size() > 0) {
					GraphicsNode graphicsNode = selectedNodes.get(0);
					controller.getMain().addPhylogeneticTreeTab(graphicsNode);
				}
			});
		}

		return showInRightByCurrentRoot;
	}

	/**
	 * 
	 * 在新的tab中显示当前clade对应的原始树的JMenuItem
	 * 
	 * @title getShowInRightByOriginalRootjMenuItem
	 * @createdDate 2022-08-09 09:55
	 * @lastModifiedDate 2022-08-09 09:55
	 * @author
	 * @since 1.7
	 * 
	 * @return
	 * @return JMenuItem
	 */
	protected JMenuItem getShowInRightByOriginalRootjMenuItem() {
		if (showInRightByOriginalRoot == null) {
			showInRightByOriginalRoot = new JMenuItem("View this clade (incl. hidden strains) in new tab");
			showInRightByOriginalRoot.setIcon(SarsCov2Icons.get("tab.png"));
			showInRightByOriginalRoot.setToolTipText("Showing this clade of original root in a new tab");
			showInRightByOriginalRoot.addActionListener(e -> {
				List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
				if (selectedNodes.size() > 0) {
					GraphicsNode graphicsNode = selectedNodes.get(0);
					int targetID = graphicsNode.getID();

					GraphicsNode originalRootNode = controller.getOriginalRootNode();

					Tuple<GraphicsNode> node2view = new Tuple<GraphicsNode>(null);
					TreeOperationUtil.recursiveIterateLevelTraverse(originalRootNode, node -> {
						if (node.getID() == targetID) {
							node2view.setElement(node);
						}
					});

					if (node2view.getElement() == null) {
						System.err.println("Internal error: " + getClass());
					} else {
						controller.getMain().addPhylogeneticTreeTab(node2view.getElement());
					}
				}
			});
		}

		return showInRightByOriginalRoot;
	}

	protected void swapNode(GraphicsNode find) {
		GraphicsNode par = (GraphicsNode) find.getParent();
		int currChildIndex = par.indexOfChild(find);
		int cc = par.getChildCount();
		if (cc > 2) {
			// nodes is the copy of par
			List<GraphicsNode> allChildren = new ArrayList<GraphicsNode>(cc);
			for (int x = 0; x < cc; x++) {
				allChildren.add((GraphicsNode) par.getChildAt(x));
			}
			GraphicsNode child1 = (GraphicsNode) par.getChildAt(currChildIndex);
			GraphicsNode child2 = null;
			if ((currChildIndex + 1) < cc) {
				child2 = (GraphicsNode) par.getChildAt(currChildIndex + 1);
				par.removeAllChild();
				for (int n = 0; n < cc; n++) {
					if (n == currChildIndex) {
						par.addChild(child2);
						par.addChild(child1);
						n = n + 1;
					} else {
						par.addChild(allChildren.get(n));
					}
				}
			} else {
				// this means swap the last node and the first node
				child2 = (GraphicsNode) par.getChildAt(0);
				par.removeAllChild();
				par.addChild(child1);
				for (int n = 1; n < cc - 1; n++) {
					par.addChild(allChildren.get(n));
				}
				par.addChild(child2);
			}
		} else if (cc == 2) {
			GraphicsNode child1 = (GraphicsNode) par.getChildAt(0);
			GraphicsNode child2 = (GraphicsNode) par.getChildAt(1);
			par.removeAllChild();
			par.addChild(child2);
			par.addChild(child1);
		} else {
			// 时间filter后，会有节点下只有一个child的情况，所以增加一个保护
		}

	}

//	public JPopupMenu getLeafInfoPop(GraphicsNode node) {
//
//		JPopupMenu leafNodeInfo = new JPopupMenu();
//		JMenuItem leafNodeInfo_nodeName = new JMenuItem();
//		JMenuItem leafNodeInfo_branchLength = new JMenuItem();
//		JMenuItem leaftNodeInfo_mutation = new JMenuItem();
//		JMenuItem leaftNodeInfo_date = new JMenuItem();
//		JMenuItem leaftNodeInfo_age = new JMenuItem();
//		JMenuItem leaftNodeInfo_sexul = new JMenuItem();
//		JMenuItem leaftNodeInfo_country = new JMenuItem();
//		JMenuItem leaftNodeInfo_province = new JMenuItem();
//		leafNodeInfo.add(leafNodeInfo_nodeName);
//		leafNodeInfo.add(leafNodeInfo_branchLength);
//		leafNodeInfo.add(leaftNodeInfo_mutation);
//		leafNodeInfo.add(leaftNodeInfo_date);
//		leafNodeInfo.add(leaftNodeInfo_age);
//		leafNodeInfo.add(leaftNodeInfo_sexul);
//		leafNodeInfo.add(leaftNodeInfo_country);
//		leafNodeInfo.add(leaftNodeInfo_province);
//		leafNodeInfo.setFocusable(false);
//
//		String[] leafTooltipInformation = getLeafTooltipInformation(node);
//		leafNodeInfo_nodeName.setText(leafTooltipInformation[0]);
//		leafNodeInfo_branchLength.setText(leafTooltipInformation[1]);
//		leaftNodeInfo_mutation.setText(leafTooltipInformation[2]);
//		leaftNodeInfo_date.setText(leafTooltipInformation[3]);
//		leaftNodeInfo_age.setText(leafTooltipInformation[4]);
//		leaftNodeInfo_sexul.setText(leafTooltipInformation[5]);
//		leaftNodeInfo_country.setText(leafTooltipInformation[6]);
//		leaftNodeInfo_province.setText(leafTooltipInformation[7]);
//
//		return leafNodeInfo;
//	}

	/**
	 * 注意顺序！
	 *
	 * @param node
	 * @return
	 * @throws ParseException
	 */
	public List<String> getLeafTooltipInformation(GraphicsNode node, boolean showAllOrigin) {
		List<String> informations = new ArrayList<>();

		if (node.isOutgroup()) {
			informations.add(node.getName());
			return informations;
		}

		informations.add("Leaf name: ".concat(String.valueOf(node.getName())));
		informations.add("Accession number: ".concat(String.valueOf(node.getAccessionNumber())));
		informations.add("CGB ID: ".concat(String.valueOf(node.getCGBID())));
		informations.add("Branch length:  ".concat(String.valueOf(getBranchLength(node))));

		informations.add("");
		getNucleotideMutationString(informations, node.getMutations(), showAllOrigin);

//		======
		getAAMutationString(informations, node);
//		======
		getPangoLineage(informations, node);
		informations.add("");

		DateTimeFormatter humanReadableDataFormat = controller.getHumanReadableDataFormat();
		LocalDate date = node.getLocalDate();
		String format2 = humanReadableDataFormat.format(date);
		informations
				.add("Collection date: ".concat(String.valueOf(controller.getMouthNameAbbrAndYearMouthDay(format2))));

		informations
				.add("Patient age: " + (node.getAge() < 0 ? "-" : parserAssistant.doubleTransInteger(node.getAge())));
		informations.add("Patient sex: ".concat(FormatPrintUtil.getGenderFormally(node.getSexual())));

		informations.add("Country/Region: ".concat(node.getCountryName() == null ? "" : node.getCountryName()));
		informations.add("Province: ".concat(String.valueOf(node.getProvince() == null ? "" : node.getProvince())));

		informations.add(BUTTOM_HTML_STRING);

		if (debug) {
			informations.add("");
			informations.add("Debug information:");
			informations.add("Node ID: " + node.getID());
		}
		return informations;
	}

	protected void getPangoLineage(List<String> informations, GraphicsNode node) {
		// CGB1.0暂时不加pango信息显示
	}

	protected int getNumOfChildren(GraphicsNode node) {
		return node.getChildCount();
	}

	protected String getBranchLength(GraphicsNode node) {

		double displayedBranchLength = node.getDisplayedBranchLength();
		String ret = deciFor.format(displayedBranchLength);

		BaseLayout currLayout = controller.getSelectedPhylogeneticTreePanel().getCurrLayout();
		BranchLengthType branchLengthType = currLayout.getBranchLengthType();

		switch (branchLengthType) {
		case DIVERGENCE:

			break;
		case MUTATION_COUNT:
			if (displayedBranchLength > 1) {
				ret += " counts";
			} else {
				ret += " count";
			}
			break;
		case REAL_TIME:

			if (displayedBranchLength > 1) {
				ret += " days";
			} else {
				ret += " day";
			}
			break;

		default:
			break;
		}

		return ret;
	}

	protected EvolTreeBasedNode2NodeAAChangeCalculator getNode2NodeAAChangeCalculator() {
		if (evolTreeBasedNode2NodeAAChangeCalculator == null) {
			evolTreeBasedNode2NodeAAChangeCalculator = new EvolTreeBasedNode2NodeAAChangeCalculator();
		}
		return evolTreeBasedNode2NodeAAChangeCalculator;
	}

	/**
	 * 
	 * 新的获取氨基酸突变信息的方法，每个氨基酸突变都基于父节点的状态而非参考基因组
	 * 
	 * @title getAAMutationString
	 * @createdDate 2020-12-25 14:25
	 * @lastModifiedDate 2020-12-25 14:25
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param informations
	 * @param node
	 * @return void
	 * @throws ParseException
	 */
	protected void getAAMutationString(List<String> informations, GraphicsNode node) {

		informations.add("Amino acid mutations:");

		// yudalang: 当view sub tree的时候，有可能传进来一个root。所以这边应该再确定一下。
		if (node.getParentCount() == 0) {
			return;
		}

		GraphicsNode parent = (GraphicsNode) node.getParent();
		Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
				.getNodeID2ListOfStateAfterMutations();

		List<StateAfterMutation> parentL = nodeID2ListOfStateAfterMutations.get(parent.getCGBIDInstance());
		if (parent.getLocalDate() == null) {
			return;
		}

		if (parentL == null) {
			System.err.println("Sorry, error happend in getAAMutationString.");
			return;
		}
		List<StateAfterMutation> parentLiStateAfterMutations = MutationOperator
				.deepCloneListOfStateAfterMutation(parentL);

		List<IMutation> branMutations = new ArrayList<>();

		Map<String, List<NtAndAAMutation>> cDS2AAmutaitonMap = new LinkedHashMap<String, List<NtAndAAMutation>>();
		List<IMutation4Rec> mm = node.getMutations();
		if (mm != null) {
			for (IMutation m : mm) {
				branMutations.add(m);
			}
		}
//		List<NtAndAAMutation> aaMutations = getNode2NodeAAChangeCalculator()
//				.node2NodeAAChangeCalculatorUseTwoMutationList(allMutationsFromRoot, branMutations);

		List<NtAndAAMutation> aaMutations = null;
		try {
			aaMutations = getNode2NodeAAChangeCalculator()
					.node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList(parentLiStateAfterMutations,
							branMutations);
		} catch (ParseException e) {
			aaMutations = Collections.emptyList();
			System.err.println("Has parseException: " + getClass());
		}

		// System.out.println(aaMutations.size() + "\t" + aaMutations2.size());
		for (NtAndAAMutation aaMut : aaMutations) {
			if (cDS2AAmutaitonMap.containsKey(aaMut.getcDSName())) {
				cDS2AAmutaitonMap.get(aaMut.getcDSName()).add(aaMut);
			} else {
				List<NtAndAAMutation> aaMutationList = new ArrayList<NtAndAAMutation>();
				aaMutationList.add(aaMut);
				cDS2AAmutaitonMap.put(aaMut.getcDSName(), aaMutationList);
			}
		}

		int size = 4;
		for (Map.Entry<String, List<NtAndAAMutation>> entry : cDS2AAmutaitonMap.entrySet()) {

			sBuilder.setLength(0);
			sBuilder.append(entry.getKey()).append(": ");
			int index = 1;
			List<NtAndAAMutation> muts = entry.getValue();

			for (NtAndAAMutation m : muts) {

				sBuilder.append(m.getAAOrigin()).append(m.getCDSPosition()).append(m.getAADestination()).append(", ");
				// 每几个元素换行一下，防止过长
				if (index % size == 0) {
					if (index == muts.size()) {
						// 最后一行，需要去除逗号
						informations.add(sBuilder.substring(0, sBuilder.length() - 2));
					} else {
						informations.add(sBuilder.toString());

					}
					sBuilder.setLength(0);
				}
				index++;
			}

			if (sBuilder.length() > 1) {
				// 注意：sBuilder.substring是返回截取后的字符串，不会直接修改sBuilder内容
				informations.add(sBuilder.substring(0, sBuilder.length() - 2));
			}

		}
	}

	protected void getNucleotideMutationString(List<String> informations, List<IMutation4Rec> mutation,
			boolean showAllOrigin) {
		informations.add("Nucleotide mutations:");
		if (mutation != null) {
			List<String> formattedList = null;
			if (showAllOrigin) {
				formattedList = FormatPrintUtil.formatListOfStrings(mutation, 4, printAllMutationInfo);
			} else {

				formattedList = FormatPrintUtil.formatListOfStrings(mutation, 4, printSimpleMutationInfo);
			}

			informations.addAll(formattedList);
		}

	}

	/**
	 * 第一个输入参数是想要查看的节点，第二个参数书是否显示突变的全部信息
	 *
	 * @param node
	 * @return
	 */
	public List<String> getInternalNodeTooltipInformation(GraphicsNode node, boolean showAllOrigin) {

		LocalDate dateStr = node.getLocalDate();
		if (dateStr == null) {
			return Collections.emptyList();
		}

		List<String> informations = new ArrayList<String>();
		informations.add("CGB ID: ".concat(String.valueOf(node.getCGBID())));
		// Don't need anymore
		// informations.add("Node ID: "+node.getID());
		informations.add("Number of children: ".concat(String.valueOf(getNumOfChildren(node))));
		// informations.add("Number of Leaves: " +
		// TreePropertyCalculator.getLeafNumber(node));
		// yudalang: 更改这个 size属性 显示的结果，直接用 getSize() 方法。
		informations.add("Number of leaves: ".concat(String.valueOf(node.getSize())));
		informations.add("Branch length: ".concat(String.valueOf(getBranchLength(node))));

		informations.add("");
		getNucleotideMutationString(informations, node.getMutations(), showAllOrigin);

		getAAMutationString(informations, node);

		informations.add("");

		DateTimeFormatter df = controller.getHumanReadableDataFormat();
		LocalDate date = dateStr;

		String format2 = df.format(date);

		informations.add("Inferred date: ".concat(String.valueOf(controller.getMouthNameAbbrAndYearMouthDay(format2))));
		informations.add("Confidence interval:");
		if (node.getConfidenceIntervalDownwardOffset() >= 0 && node.getConfidenceIntervalUpwardOffset() >= 0) {
			String beforeDay = getBeforeDay(date, node.getConfidenceIntervalDownwardOffset(), df);
			String afterDay = getAfterDay(date, node.getConfidenceIntervalUpwardOffset(), df);

			informations.add(controller.getMouthNameAbbrAndYearMouthDay(beforeDay) + " - "
					+ controller.getMouthNameAbbrAndYearMouthDay(afterDay));
		} else {
			informations.add("Have not been inferred.");
		}
		
		informations.add(BUTTOM_HTML_STRING);

		if (debug) {
			informations.add("");
			informations.add("Debug information:");
			informations.add("Node ID: " + node.getID());
		}

		return informations;
	}

	private JMenuItem getClearAnnotaton() {
		if (clearAnnotaton4blinkArea == null) {
			clearAnnotaton4blinkArea = new JMenuItem("Clear all annotions");
			clearAnnotaton4blinkArea.setIcon(SarsCov2Icons.get("remove.png"));
			clearAnnotaton4blinkArea.setToolTipText("Clear all annotations.");
			clearAnnotaton4blinkArea.addActionListener(e -> {
				controller.getSelectedPhylogeneticTreePanel().getMainAnnotationsProperties().clearAllAnnotation();
				controller.reCalculateTreeLayoutAndRefreshViewPort();
			});
		}
		return clearAnnotaton4blinkArea;
	}

	private JMenuItem getClearCollapseNode() {
		if (clearCollapseNode4blinkArea == null) {
			clearCollapseNode4blinkArea = new JMenuItem("Un-collapse all nodes");
			clearCollapseNode4blinkArea.setIcon(SarsCov2Icons.get("recoverCollapse.png"));
			clearCollapseNode4blinkArea.setToolTipText("Recover all collapsed nodes.");
			clearCollapseNode4blinkArea.addActionListener(e -> {
				clearAllCollapsedNodes();
			});
		}
		return clearCollapseNode4blinkArea;
	}

	/**
	 * 
	 * 右击空白处可以选择清空所有collapse的节点
	 * 
	 * @title clearAllCollapsedNodes
	 * @createdDate
	 * @lastModifiedDate 2022-11-30 15:14
	 * @author
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected void clearAllCollapsedNodes() {
		SwingUtilities.invokeLater(() -> {
			controller.clearAllCollapseNodes();
		});
	}

	private JMenuItem getRefreshPhylogeneticTreePanel() {
		if (refreshPhylogeneticTreePanel == null) {
			refreshPhylogeneticTreePanel = new JMenuItem("Refresh ( Fit frame )");
			refreshPhylogeneticTreePanel.setIcon(SarsCov2Icons.get("refresh.png"));
			refreshPhylogeneticTreePanel.setToolTipText("Refresh phylogenetic tree panel.");
			refreshPhylogeneticTreePanel.addActionListener(e -> {
				refreshPhylogeneticTreePanel();
			});
		}
		return refreshPhylogeneticTreePanel;
	}

	protected void refreshPhylogeneticTreePanel() {
		controller.getSelectedPhylogeneticTreePanel().updatePhylogeneticTreePanel4fitFrame();
	}

	private JMenuItem getRecover2defaultGraphicEffects() {
		if (recover2defaultGraphicEffects == null) {
			recover2defaultGraphicEffects = new JMenuItem("Recover all graphics effects");
			recover2defaultGraphicEffects.setIcon(SarsCov2Icons.get("default.png"));
			recover2defaultGraphicEffects.setToolTipText("Recover to default graphic effects.");
			recover2defaultGraphicEffects.addActionListener(e -> {
				recoverAllGraphicsEffects();
			});
		}
		return recover2defaultGraphicEffects;
	}

	protected void recoverAllGraphicsEffects() {
		controller.recoverAllGraphicsEffects();
	}

	private JMenuItem getRemoveAllSelectionsJMenuItem() {
		if (removeAllSelections == null) {
			removeAllSelections = new JMenuItem("Cancel all selections");
			removeAllSelections.setIcon(SarsCov2Icons.get("no_select.png"));
			removeAllSelections.setToolTipText("Remove all selections( Added by search and left click.)");
			removeAllSelections.addActionListener(e -> {
				SwingUtilities.invokeLater(() -> {
					removeAllSelections();
				});
			});
		}
		return removeAllSelections;
	}

	/**
	 * 
	 * 清除树上的所有选中
	 * 
	 * @title removeAllSelections
	 * @createdDate
	 * @lastModifiedDate 2022-11-30 15:19
	 * @author
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected void removeAllSelections() {
		List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
		for (GraphicsNode node : selectedNodes) {
			node.getDrawUnit().setBranchSelected(false);
		}
		selectedNodes.clear();
		TreeOperationUtil.recursiveIterateTreeIF(getTreeLayoutProperties().getRoot(), node -> {
			TreeDrawUnit drawUnit = node.getDrawUnit();
			if (drawUnit.isNodeSelected()) {
				drawUnit.setNodeSelected(false);
			}
		});

		controller.refreshPhylogeneticTree();
	}

	private JMenuItem getRemoveCustomizedColors() {
		if (removeCustomizedColors == null) {
			removeCustomizedColors = new JMenuItem("Remove customized colors");
			removeCustomizedColors.setIcon(SarsCov2Icons.get("cancel_recolor.png"));
			removeCustomizedColors
					.setToolTipText("Remove customized colors( Added by right click or allele freq. bar.)");
			removeCustomizedColors.addActionListener(e -> {
				SwingUtilities.invokeLater(() -> {
					int beforeRenderingIndex = controller.getCustomizedSaveBean().getBeforeRenderingIndex();
					// controller.changeColorScheme(ColorScheme.getColorSchemeAccording2index(beforeRenderingIndex));
					// color scheme的面板的选择状态也要修改，所以就直接修改选择状态好了。选择状态修改了，会自动调用changeColorScheme()的
					controller.getLeftControlPanelContainner().setCustomizedButtonSelected(beforeRenderingIndex);
				});
			});
		}
		return removeCustomizedColors;
	}

	/**
	 * 
	 * 此方法为右击空白处调用
	 * 
	 * @title getSelectDescendants
	 * @createdDate 2022-11-29 14:11
	 * @lastModifiedDate 2022-11-29 14:11
	 * @author
	 * @since 1.7
	 * 
	 * @return
	 * @return JMenuItem
	 */
	protected JMenuItem getSelectDescendantsJMenuItem() {
		if (selectDescendants == null) {
			selectDescendants = new JMenuItem("Select descendants of marked nodes");
			selectDescendants.setIcon(SarsCov2Icons.get("selectall.png"));
			selectDescendants.setToolTipText("Select all descendants of selected nodes.");
			selectDescendants.addActionListener(e -> {
				selectAllDescendants();
			});
		}
		return selectDescendants;
	}

	/**
	 * 
	 * 选中所有当前选中节点的子节点
	 * 
	 * @title selectAllDescendants
	 * @createdDate
	 * @lastModifiedDate 2022-11-30 19:47
	 * @author
	 * @since 1.7
	 * 
	 * @return void
	 */
	protected void selectAllDescendants() {

		TreeOperationUtil.recursiveIterateTreeIF(getTreeLayoutProperties().getRoot(), node -> {
			if (node.getDrawUnit().isNodeSelected()) {
				TreeOperationUtil.recursiveIterateTreeIF(node, inner -> {
					// System.out.println(node.getID() + "true");
					inner.getDrawUnit().setNodeSelected(true);
				});
				return true;
			} else {
				return false;
			}
		});

		controller.refreshPhylogeneticTree();
	}

	private JMenuItem getExportItem() {
		if (exportItem == null) {
			exportItem = new JMenuItem("Export");
			exportItem.setIcon(SarsCov2Icons.get("Export.png"));
			exportItem.setToolTipText("Export pictures or data.");
			exportItem.addActionListener(e -> {
				exportPicturesOrData();
			});
		}
		return exportItem;
	}

	protected void exportPicturesOrData() {

		controller.saveViewPanelAs();
	}

	private JMenuItem getRefreshMutationFreq() {
		if (refreshMutationFreq == null) {
			refreshMutationFreq = new JMenuItem("Refresh mutation freq.");
			// refreshMutationFreq.setIcon(SarsCov2Icons.get("Export.png"));
			refreshMutationFreq.setToolTipText("Refresh the mutation freq tarck in the genome browser.");
			refreshMutationFreq.addActionListener(e -> {
				refreshMutationFrequency();
			});
		}
		return refreshMutationFreq;
	}

	public void refreshMutationFrequency() {
		controller.getNewFixedThreadPool().execute(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			controller.letGenomeViewUpdateStaticBarPlot(treeLayoutProperties.getRoot());
			SarsCov2MainFrame.getInstance().glassPaneStop();
		});
	}

	public JPopupMenu getLeafRightClickPop(GraphicsNode currNodes, Component pan) {
		currNode = currNodes;
		if (popLeafRigtClick == null) {
			assembleLeafRightClickPopMenu();
		}
		return popLeafRigtClick;
	}

	protected void assembleLeafRightClickPopMenu() {

		popLeafRigtClick = new JPopupMenu();
		JMenuItem recolor = getRecolorJMenuItem4all();

		JMenuItem displayNodeInformation = new JMenuItem("Display more information");
		displayNodeInformation.setIcon(SarsCov2Icons.get("information.png"));
		displayNodeInformation.addActionListener(e -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			// 这里的glassPane的关闭，在displayMoreInformation4leaf()方法的内部，在运算完毕dialog跳出之前
			SwingUtilities.invokeLater(() -> {
			displayMoreInformation4leaf(currNode);
			});
		});

		JMenuItem swapNodeJMenuItem = new JMenuItem("Swap nodes");
		swapNodeJMenuItem.setIcon(SarsCov2Icons.get("swapNode.png"));
		swapNodeJMenuItem.setToolTipText("Swap this node with its sibling.");
		swapNodeJMenuItem.addActionListener(e -> {
			SwingUtilities.invokeLater(() -> {
				swapNode(currNode);
				controller.reCalculateTreeLayoutAndRefreshViewPort();
			});
		});
		if (!currNode.isOutgroup()) {
			popLeafRigtClick.add(displayNodeInformation);
		}

		popLeafRigtClick.add(getZoomInThisNodeJMenuItem());
		popLeafRigtClick.add(recolor);
		popLeafRigtClick.addSeparator();
		popLeafRigtClick.add(swapNodeJMenuItem);

		if (currNode.getCollapse()) {
			JMenuItem modifyCollapseProperty = new JMenuItem("modify collapse property");
			modifyCollapseProperty.addActionListener(e -> {

				Map<Integer, CollapseProperty> collapseProportyMaps = getTreeLayoutProperties()
						.getCollapseProportyMaps();

				final CollapseProperty collapseProperty = collapseProportyMaps.get(currNode.getID());

				CollapseDialog collapseDialog = new CollapseDialog(collapseProperty.getColor());

				collapseDialog.setCallBackConsumer((color, integer) -> {
					if (collapseProperty != null) {
						collapseProperty.setColor(color.getRed(), color.getGreen(), color.getBlue());
						collapseProperty.setTriangleSize(integer);
						collapseProportyMaps.put(currNode.getID(), collapseProperty);
						controller.reCalculateTreeLayoutAndRefreshViewPort();
					}
				});
				collapseDialog.setVisible(true);
			});

			popLeafRigtClick.add(modifyCollapseProperty);
		}

		if (isShowInVersion) {
			popLeafRigtClick.add(detachNodeJMenuItem());
			popLeafRigtClick.addSeparator();
		}

		popLeafRigtClick.add(getBackMutationPresenterItem());
		popLeafRigtClick.addSeparator();
		popLeafRigtClick.add(getDisplayGenomicMutationPresenterItem());
		popLeafRigtClick.add(getDisplayAAMutationPresenterItem());
//		JMenuItem pasteNodeAsSiblingJMenuItem = pasteNodeAsSiblingJMenuItem();
//		pasteNodeAsSiblingJMenuItem.setEnabled(tempDebugTuple.getElement() != null);
//		popLeafRigtClick.add(pasteNodeAsSiblingJMenuItem);

	}

	public JPopupMenu getInternalNodeRightClickPop(GraphicsNode currNodes) {
		currNode = currNodes;

		if (popInternalNodeRightClick == null) {
			getPopInternalNodeRightClick();
		}
		PhylogeneticTreePanel selectedPhylogeneticTreePanel = controller.getSelectedPhylogeneticTreePanel();
		boolean hasAnnotation = selectedPhylogeneticTreePanel.getMainAnnotationsProperties().hasAnnotation();
		clearAnnotatonJmenu4internalNode.setEnabled(hasAnnotation);


		boolean collapse = currNodes.getCollapse();
		// 设置unCollapse是否可按
		clearCollapseNode.setEnabled(collapse);
		getShowInRightByCurrentRootJMenuItem().setEnabled(!collapse);

		// 下面这个功能现在用不到
//		JMenuItem pasteNodeAsSiblingJMenuItem = pasteNodeAsSiblingJMenuItem();
//		pasteNodeAsSiblingJMenuItem.setEnabled(tempDebugTuple.getElement() != null);


		return popInternalNodeRightClick;
	}

	public JPopupMenu getBlinkAreaPop(Component component) {
		JPopupMenu popLeafRigtClick = new JPopupMenu();

		boolean hasAnnotation = controller.getSelectedPhylogeneticTreePanel().getMainAnnotationsProperties()
				.hasAnnotation();
		getClearAnnotaton();
		clearAnnotaton4blinkArea.setEnabled(hasAnnotation);

		boolean hasCollapseNode = hasCollapsedNode();
		getClearCollapseNode();
		clearCollapseNode4blinkArea.setEnabled(hasCollapseNode);

		popLeafRigtClick.add(getRefreshPhylogeneticTreePanel());
		popLeafRigtClick.add(getRecover2defaultGraphicEffects());
		popLeafRigtClick.addSeparator();
		popLeafRigtClick.add(clearAnnotaton4blinkArea);
		popLeafRigtClick.add(clearCollapseNode4blinkArea);

		popLeafRigtClick.add(getRemoveAllSelectionsJMenuItem());

		getRemoveCustomizedColors();
		removeCustomizedColors.setEnabled(controller.getLastColorSchemeIndex() == ColorScheme.CUSTOMIZED.getIndex());

		popLeafRigtClick.add(getSelectDescendantsJMenuItem());
		popLeafRigtClick.add(removeCustomizedColors);

		popLeafRigtClick.addSeparator();

		popLeafRigtClick.add(getExportItem());

		popLeafRigtClick.addSeparator();

		popLeafRigtClick.add(getRefreshMutationFreq());

		return popLeafRigtClick;
	}

	/**
	 * 
	 * 判定当前树上是否有collapse的节点
	 * 
	 * @title hasCollapsedNode
	 * @createdDate
	 * @lastModifiedDate 2022-11-30 14:58
	 * @author
	 * @since 1.7
	 * 
	 * @return
	 * @return boolean
	 */
	protected boolean hasCollapsedNode() {
		return !getTreeLayoutProperties().getCollapseProportyMaps().isEmpty();
	}

	/**
	 * 指定日期后几天
	 *
	 * @param date  指定日期
	 * @param count 天数
	 * @return
	 */
	protected String getAfterDay(LocalDate date, int count, DateTimeFormatter df) {
		LocalDate minusDays = date.plusDays(count);
		return df.format(minusDays);
	}

	/**
	 * 指定日期前几天
	 *
	 * @param date  指定日期
	 * @param count 天数
	 * @return
	 */
	protected String getBeforeDay(LocalDate date, int count, DateTimeFormatter df) {
		LocalDate minusDays = date.minusDays(count);
		return df.format(minusDays);
	}

}
