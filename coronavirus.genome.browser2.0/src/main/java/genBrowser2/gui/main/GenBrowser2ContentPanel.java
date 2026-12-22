package genBrowser2.gui.main;

import java.awt.Component;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;

import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.mutable.MutableObject;
import org.apache.commons.lang3.tuple.Pair;

import egps.common.gui.dialog.SwingDialog;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.calculator.mutationfreq.MutaionFrequency;
import egps.module.ncov.enums.BranchLengthType;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.model.mutation.StateAfterMutationOperator;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.AnnotationsProperties4LinageType;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.MainTab;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.gui.filter.LeftDataOperationPanel2dot0;
import genBrowser2.gui.tree.PhylogeneticTreePanel2dot0;
import genBrowser2.gui.tree.control.LeftTreeOparetionPanel2dot0;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

@SuppressWarnings("serial")
public class GenBrowser2ContentPanel extends MainTab {

	/**
	 * 切换tab时，需要根据tab的userOperatorRecorder设置leftDataOperationPanel
	 */
	private LeftDataOperationPanel2dot0 leftDataOperationPanel;
	/**
	 * 这个变量作为初始化的一个中介变量
	 */
	private Pair<SampleParameters, SampleResults> firstInitializeTemporaryPair = null;
	/**
	 * 这也是一个临时变量
	 */
	private PhylogeneticTreePanel2dot0 currentPhylogeneticTreePanelTemporary;

	private SampleParameters sampleParameters;
	private SampleResults sampleResults;

	private Logger log = Logger.getGlobal();

	public GenBrowser2ContentPanel(SampleParameters sampleParameters, SampleResults sarsCov2Data) throws Exception {
		super();

		firstInitializeTemporaryPair = Pair.of(sampleParameters, sarsCov2Data);

		initializeITreeViewMain(null, sarsCov2Data.getDateString(), sarsCov2Data.getRootNode());
		controller.setNodeID2ListOfStateAfterMutationsInstance2beNull();
		// 获取leftDataOperationPanel
		leftDataOperationPanel = (LeftDataOperationPanel2dot0) controller.getLeftControlPanelContainner()
				.getLeftDataOperationPanel();
		// 添加tab切换时的监听
		tabbedPhylogeneticTreePane.addChangeListener(new ChangeListener() {
			@Override
			public void stateChanged(ChangeEvent e) {
				Component selectedComponent = tabbedPhylogeneticTreePane.getSelectedComponent();
				PhylogeneticTreePanel2dot0 phylogeneticTreePanel = (PhylogeneticTreePanel2dot0) selectedComponent;
				leftDataOperationPanel.setCurrentPhylogeneticTreePanel(phylogeneticTreePanel);
				leftDataOperationPanel.refreshAllPanels();

				// treeOperation面板的一些联动刷新
				LeftTreeOparetionPanel2dot0 leftTreeOparetionPanel2dot0 = (LeftTreeOparetionPanel2dot0) controller
						.getLeftControlPanelContainner().getLeftOparetionPanel();
				leftTreeOparetionPanel2dot0.refreshBrachLabelSet();
			}
		});

		leftDataOperationPanel.setCurrentPhylogeneticTreePanel(currentPhylogeneticTreePanelTemporary);
		// 这个变量赋空已经不需要了
		currentPhylogeneticTreePanelTemporary = null;
		leftDataOperationPanel.refreshAllPanels();

	}

	protected void setRightSplitPaneListener() {

		NeededResource4CGB2dot0.executeTheAction(() -> {
			leftDataOperationPanel.updateTheTreeAccording2userOperations();
			leftDataOperationPanel.refreshMarkFilterPanelAndCurrentStatePanel();
		});

	}

	public void setSampleParametersAndResults(SampleParameters sampleParameters, SampleResults sampleResults) {
		this.sampleParameters = sampleParameters;
		this.sampleResults = sampleResults;
	}

	/**
	 * 加载非中性进化分析面板，2.0目前不加此面板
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

	}

	/**
	 * 这个方法会在 {@link #initializeITreeViewMain(List, String, GraphicsNode)} 中被调用
	 * 所以是在构造方法中被调用.
	 */
	@Override
	public PhylogeneticTreePanel2dot0 generateGlobalPhylogeneticTreePanel(GraphicsNode root) {

		currentPhylogeneticTreePanelTemporary = new PhylogeneticTreePanel2dot0(controller, root, null, null,
				firstInitializeTemporaryPair.getLeft(), firstInitializeTemporaryPair.getRight());

		// 不要忘记释放掉
//		firstInitializeTemporaryPair = null;

		return currentPhylogeneticTreePanelTemporary;
	}

	/**
	 * 想要使用这个方法的时候需要注意，最好先读一下OutgroupOperator的简介 只能传入 rootFromVisulize
	 * 或者sarsCov2MRCA， 不能传入rootFromNwkString
	 */
	@Override
	public void addPhylogeneticTreeTab(GraphicsNode graphicsNode) {

		Objects.requireNonNull(sampleParameters, "Please set sampleParameters first.");
		Objects.requireNonNull(sampleResults, "Please set sampleResults first.");

		if (graphicsNode.getChildCount() == 0) {
			SwingDialog.showErrorMSGDialog("Data error", "Current node is the leaf, can not view in another tab!");
			return;
		}

		PhylogeneticTreePanel globalPhylogeneticTreePanel = getGlobalPhylogeneticTreePanel();

		AnnotationsProperties mainAnnotationsProperties = globalPhylogeneticTreePanel.getMainAnnotationsProperties();
		AnnotationsProperties4LinageType linageTypeAnnotationsProperties = globalPhylogeneticTreePanel
				.getLinageTypeAnnotationsProperties();

		initializeSampleResultProperties(sampleResults, sampleParameters);
		if (sampleResults.getRootNode() != graphicsNode) {
			// 如果最早传入的根是CGB1.3，那么就要重新赋值
			graphicsNode = sampleResults.getRootNode();
		}
		PhylogeneticTreePanel2dot0 treePanel = new PhylogeneticTreePanel2dot0(controller, graphicsNode,
				linageTypeAnnotationsProperties.clone(), mainAnnotationsProperties.clone(), sampleParameters,
				sampleResults);
		/**
		 * 注意：这里有获取节点之后的初始化过程，改了这个方法，不要忘记改 LeftDataOperationPanel2dot0 这个类的run()方法
		 */

		String tab = getTabName4subTree(graphicsNode);

		tabbedPhylogeneticTreePane.addTab(tab, treePanel);
		treePanel.setWidthAndHeight(globalPhylogeneticTreePanel.getWidth(), globalPhylogeneticTreePanel.getHeight());
		// Layout要直接改为 RectPhyloLayout4CGB2dot0
		// yudalang: 现在对于CGB2.0的进化树面板只支持定制化的矩形布局，所以这里索性直接传入一个null
		treePanel.updateViewAccording2TreeLayout(null);

		// 下次再看到可以删除
//		RectPhyloLayout4CGB2dot0 currLayout = (RectPhyloLayout4CGB2dot0) treePanel.getCurrLayout();
//		currLayout.setDateInterval(sampleResults.getDateMin(), sampleResults.getDateMax());

		tabbedPhylogeneticTreePane.setSelectedComponent(treePanel);

		sampleParameters = null;
		sampleResults = null;
	}

	/**
	 * 在初始化的过程中要注意：如果sampleResult的结果中的root是CGB1.3那么要注意这里的初始化
	 * 程序会加上外群，所以如果要用到根节点的话就需要重新获取这个SampleResults里面的根。
	 * 
	 * @param sampleResult
	 */
	public void initializeSampleResultProperties(SampleResults sampleResult) {
		initializeSampleResultProperties(sampleResult, null);
	}

	/**
	 * 这里也就是从服务端获取进化树之后的各种属性初始化操作。
	 * 
	 * @param sampleResult
	 * @param parameters
	 */
	public void initializeSampleResultProperties(SampleResults sampleResult, SampleParameters parameters) {
		// 初始化外群，如果需要
		CGBID cgbidInstance = sampleResult.getRootNode().getCGBIDInstance();
		if (cgbidInstance.getFirstID() == 1 && cgbidInstance.getSecondID() == 3) {
			GraphicsNode root4visulize = OutgroupOperator
					.addOutGroupBranch4sarsCovMRCA2getRoot4visulize(sampleResult.getRootNode());
			// Do not forget this set process
			sampleResult.setRootNode(root4visulize);
		}

		// 初始化枝长
		BranchLengthType branchLengthType = null;
		if (parameters == null) {
			branchLengthType = BranchLengthType.REAL_TIME;
		} else {
			int branchLegthType = parameters.getUserOperatorRecoder().getBranchLegthType();
			if (branchLegthType == 0) {
				// Type is time
				branchLengthType = BranchLengthType.REAL_TIME;
			} else if (branchLegthType == 1) {
				branchLengthType = BranchLengthType.MUTATION_COUNT;
			} else {
				branchLengthType = BranchLengthType.DIVERGENCE;

			}

		}

		/**
		 * 如果branch type 不是time，那么需要在这里初始化一下这个RealBranchLength属性。 如果是从服务端或许的文件
		 */
		if (NeededResource4CGB2dot0.isImportDataFromWeb) {
			switch (branchLengthType) {
			case REAL_TIME:
				controller.assignBranchLengthAccording2lengthType(branchLengthType, sampleResult.getRootNode());
				break;
			case DIVERGENCE:
				EvolNodeUtil.recursiveIterateTreeIF(sampleResult.getRootNode(), node -> {
					// System.out.println(node.getCGBIDInstance() + "\t" +
					// node.getRealBranchLength());
					double branchLen = node.getRealBranchLength()
							/ NeededResource4CGB2dot0.TRIMMED_ANALYSIS_GENOME_SIZE;
					node.setRealBranchLength(branchLen);
				});
				break;

			default:
				// This is mutation count
				// 如果是突变的话，这里就不需要重新赋值了
				break;
			}
		} else {
			switch (branchLengthType) {
			case REAL_TIME:
				controller.assignBranchLengthAccording2lengthType(branchLengthType, sampleResult.getRootNode());
				break;
			case DIVERGENCE:
				EvolNodeUtil.recursiveIterateTreeIF(sampleResult.getRootNode(), node -> {
					List<IMutation4Rec> mutations = node.getMutations();
					if (mutations != null) {
						double branchLen = mutations.size()
								/ (double) NeededResource4CGB2dot0.TRIMMED_ANALYSIS_GENOME_SIZE;
						node.setRealBranchLength(branchLen);
					}
				});
				break;

			default:
				// This is mutation count
				/**
				 * 如果branch type 不是time，那么需要在这里初始化一下这个RealBranchLength属性。 如果是从服务端或许的文件
				 */
				EvolNodeUtil.recursiveIterateTreeIF(sampleResult.getRootNode(), node -> {
					List<IMutation4Rec> mutations = node.getMutations();
					if (mutations != null) {
						node.setRealBranchLength(mutations.size());
					}
				});
				break;
			}
		}

		switch (branchLengthType) {
		case REAL_TIME:
			break;
		default:
			// 这里理论上是不需要再有任何动作的，只有抽出来的节点是 CGB1.3的时候特殊处理就好了
			MutableObject<GraphicsNode> outGroup = new MutableObject<>();
			EvolNodeUtil.recursiveIterateTreeIFWithStop(sampleResult.getRootNode(), node -> {
				if (node.isOutgroup()) {
					outGroup.setValue(node);
					return true;
				} else {
					return false;
				}
			});
			if (outGroup.getValue() != null) {
				TreePropertyCalculator.addBranchLengthForOutgroupNode(outGroup.getValue());
			}
			break;
		}

		// 初始化颜色
		controller.assignNodeColor4treePanel(controller.getColorScheme(), sampleResult.getRootNode());

		UserOperatorRecoder userOperatorRecoder = parameters.getUserOperatorRecoder();

		// 设置搜索到的节点

		List<String> searchedNodes = sampleResult.getSearchedNodes();
		if (searchedNodes != null && !searchedNodes.isEmpty()) {
			Set<CGBID> searchedCgbids = new HashSet<>();
			for (String cgbString : searchedNodes) {
				CGBID build = CGBID.build(cgbString);
				searchedCgbids.add(build);
			}
			EvolNodeUtil.recursiveIterateTreeIF(sampleResult.getRootNode(), node -> {
				if (searchedCgbids.contains(node.getCGBIDInstance())) {
					node.getDrawUnit().setNodeSelected(true);
				}
			});

		} else {
			// 没有搜索到节点
			List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();
			if (!isSearchCriteriaFiltered.isEmpty()) {
				boolean theLastOneIsSearch = false;

				int index = isSearchCriteriaFiltered.size() - 1;
				for (int i = index; i > -1; i--) {
					if (!isSearchCriteriaFiltered.get(index)) {
						if (userOperatorRecoder.getSearchCriteria().get(i)
								.charAt(0) != NeededResource4CGB2dot0.DESCENDENT_SELECTION_CHAR) {
							theLastOneIsSearch = true;
							break;
						}
					}
				}
				if (theLastOneIsSearch) {
					// 客户端有搜索的指令 但是实际没有返回节点
					SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Search results note",
							"Do not obtain any nodes that meet the search criteria.");

				}
			}
		}

		// 设置选中的节点

		if (userOperatorRecoder == null) {
			return;
		}
		Map<CGBID, Boolean> node2selectedMap = new HashMap<>();
		{
			String[] selfSelectedNodes = userOperatorRecoder.getSelfSelectedNodes();
			if (selfSelectedNodes != null && selfSelectedNodes.length > 0) {
				for (String cgbString : selfSelectedNodes) {
					CGBID build = CGBID.build(cgbString);
					node2selectedMap.put(build, false);
				}
			}
		}

		{
			String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();

			if (descendantSelectedNodes != null && descendantSelectedNodes.length > 0) {
				for (String cgbString : descendantSelectedNodes) {
					CGBID build = CGBID.build(cgbString);
					node2selectedMap.put(build, true);
				}
			}
		}

		List<GraphicsNode> selectedNodes = controller.getTreeLayoutProperties().getSelectedNodes();
		EvolNodeUtil.recursiveIterateTreeIFWithStop(sampleResult.getRootNode(), node -> {

			Boolean boolean1 = node2selectedMap.get(node.getCGBIDInstance());
			if (boolean1 != null) {
				if (boolean1) {
					EvolNodeUtil.recursiveIterateTreeIF(node, tt -> {
						tt.getDrawUnit().setNodeSelected(true);
					});
					return true;
				} else {
					node.getDrawUnit().setNodeSelected(true);
					selectedNodes.add(node);
				}
			}

			return false;
		});

		// 设置collapse属性

		List<String> collapsedNodes = parameters.getUserOperatorRecoder().getCollapsedNodes();
		if (collapsedNodes != null && !collapsedNodes.isEmpty()) {
			node2selectedMap.clear();
			for (String cgbString : collapsedNodes) {
				CGBID build = CGBID.build(cgbString);
				node2selectedMap.put(build, true);
			}

			MutableInt numOfcollapsedNode = new MutableInt();
			EvolNodeUtil.recursiveIterateTreeLF(sampleResult.getRootNode(), node -> {
				if (node.getChildCount() == 0) {
					if (node2selectedMap.containsKey(node.getCGBIDInstance())) {
						node.setCollapse(true);
						numOfcollapsedNode.increment();
					}
				}
			});

			if (collapsedNodes.size() != numOfcollapsedNode.intValue()) {
				log.info(
						"The size of collapsed Nodes in the front-end and back-end is not equal.\nMake sure the node has extension relationship.");
			}
		}
	}

	@Override
	protected MutaionFrequency getMutaionFrequency() {
		GraphicsNode rootNode = leftDataOperationPanel.getCurrentPhylogeneticTreePanel().getRootNode();
		Map<CGBID, List<StateAfterMutation>> cgbid2listOfStateMutation = StateAfterMutationOperator
				.getCGBID2listOfStateMutation(rootNode, true);
		return new MutaionFrequency(cgbid2listOfStateMutation);
	}

	@Override
	public String getTabName() {
		return "Coronavirus GenBrowser 2";
	}
}
