package genBrowser2.gui.main;

import java.awt.Dimension;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.text.ParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import egps.SarsCov2Icons;
import egps.common.gui.dialog.SwingDialog;
import egps.common.model.datatransfer.TwoTuple;
import egps.common.util.EGPSFileUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.translation.EvolTreeBasedNode2NodeAAChangeCalculator;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.dialog.TreePopupMenu;
import egps.module.ncov.enums.BranchLengthType;
import egps.module.ncov.gui.tree.CollapseDialog;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.CollapseProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.util.SaveUtil4CGB1;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.gui.filter.LeftDataOperationPanel2dot0;
import genBrowser2.gui.tree.PhylogeneticTreePanel2dot0;
import genBrowser2.sample.SampleNode;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

/**
 * CGB2.0的右击菜单栏
 * 
 * @title TreePopMenu4CGB2
 * @createdDate 2022-08-09 10:04
 * @lastModifiedDate 2022-08-09 10:04
 * @author yjn
 * @since 1.7
 * 
 */
public class TreePopMenu4CGB2 extends TreePopupMenu {

	private Logger logger = Logger.getLogger(getClass().getName());

	Runnable dispalyTreeCurrentTreeInAnotherPanel = () -> {
		PhylogeneticTreePanel2dot0 selectedTreePanel2dot0 = getPhylogeneticTreePanel();
		try {
			SampleParameters clone = selectedTreePanel2dot0.getSampleParameters().clone();
			displayTreeInAnotherPanel(clone);
		} catch (CloneNotSupportedException e) {
			throw new InternalError(e);
		}
	};

	Runnable dispalyTreeOrianlTreeInAnotherPanel = () -> {
		SampleParameters sampleParameters = new SampleParameters();
		displayTreeInAnotherPanel(sampleParameters);
	};

	private final JMenuItem markThisNode4LeafNode;
	private final JMenuItem markThisNode4InternalNode;

	public TreePopMenu4CGB2(SarsCov2ViewerController controller) {

		super(controller);
		isShowInVersion = false;
		ActionListener markNodeAction = e -> {

			currNode.getDrawUnit().setNodeSelected(true);
			// 设置userOperator
			LeftDataOperationPanel2dot0 leftDataOperationPanel2dot0 = (LeftDataOperationPanel2dot0) controller
					.getLeftControlPanelContainner().getLeftDataOperationPanel();
			UserOperatorRecoder userOperatorRecoder = leftDataOperationPanel2dot0.getSampleParameters()
					.getUserOperatorRecoder();
			String[] selfSelectedNodes = userOperatorRecoder.getSelfSelectedNodes();

			String simpleIDString = currNode.getCGBIDInstance().getSimpleIDString();
			if (selfSelectedNodes == null || selfSelectedNodes.length == 0) {
				selfSelectedNodes = new String[1];
				selfSelectedNodes[0] = simpleIDString;
			} else {
				int length = selfSelectedNodes.length;
				String[] tmpSelfSelectedNodes = new String[length + 1];

				System.arraycopy(selfSelectedNodes, 0, tmpSelfSelectedNodes, 0, length);

				tmpSelfSelectedNodes[length] = simpleIDString;

				selfSelectedNodes = tmpSelfSelectedNodes;
			}

			userOperatorRecoder.setSelfSelectedNodes(selfSelectedNodes);

			// 刷新左侧控制面板
			leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
			controller.refreshPhylogeneticTree();
		};

		markThisNode4LeafNode = new JMenuItem("Mark this node");
		markThisNode4LeafNode.setToolTipText("Mark this node as self selected node");
		markThisNode4LeafNode.addActionListener(markNodeAction);

		markThisNode4InternalNode = new JMenuItem("Mark this node");
		markThisNode4InternalNode.setToolTipText("Mark this node as self selected node");
		markThisNode4InternalNode.addActionListener(markNodeAction);
	}

	protected PhylogeneticTreePanel2dot0 getPhylogeneticTreePanel() {
		PhylogeneticTreePanel selectedPhylogeneticTreePanel = controller.getSelectedPhylogeneticTreePanel();
		PhylogeneticTreePanel2dot0 selectedTreePanel2dot0 = (PhylogeneticTreePanel2dot0) selectedPhylogeneticTreePanel;
		return selectedTreePanel2dot0;
	}

	private LeftDataOperationPanel2dot0 getDataOperationPanel2dot0() {
		LeftDataOperationPanel2dot0 leftDataOperationPanel2dot0 = (LeftDataOperationPanel2dot0) controller
				.getLeftControlPanelContainner().getLeftDataOperationPanel();
		return leftDataOperationPanel2dot0;
	}

	private UserOperatorRecoder getUserOperatorRecoder() {
		return getPhylogeneticTreePanel().getSampleParameters().getUserOperatorRecoder();
	}

	// XXX tooltip
	// Mark:======== start of the move tooltip
	@Override
	protected void getAAMutationString(List<String> informations, GraphicsNode node) {
		SampleNode currNode = (SampleNode) node;
		informations.add("Amino acid mutations:");

		Map<String, List<String>> aaMutations = currNode.getAaMutations();

		int lineElementSize = 4;
		for (Entry<String, List<String>> entry : aaMutations.entrySet()) {

			sBuilder.setLength(0);
			sBuilder.append(entry.getKey()).append(": ");
			int index = 1;
			List<String> muts = entry.getValue();
			for (String m : muts) {
				sBuilder.append(m).append(", ");

				// 每几个元素换行一下，防止过长
				if (index % lineElementSize == 0) {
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

	@Override
	public List<String> getInternalNodeTooltipInformation(GraphicsNode node, boolean showAllOrigin) {
		if (node instanceof SampleNode) {

		} else {
			return Collections.emptyList();
		}
		try {
			NeededResource4CGB2dot0.getNodeMetaInformation((SampleNode) node, showAllOrigin);
		} catch (Exception e) {
			logger.log(Level.SEVERE, "Error while get node meta infor.", e);
			return Collections.emptyList();
		}
		return super.getInternalNodeTooltipInformation(node, showAllOrigin);
	}

	@Override
	public List<String> getLeafTooltipInformation(GraphicsNode node, boolean showAllOrigin) {
		if (node.isOutgroup()) {
			return Collections.emptyList();
		}
		try {
			NeededResource4CGB2dot0.getNodeMetaInformation((SampleNode) node, showAllOrigin);
		} catch (Exception e) {
			logger.log(Level.SEVERE, "Error while get node meta infor.", e);
			return Collections.emptyList();
		}

		return super.getLeafTooltipInformation(node, showAllOrigin);
	}
	// Mark:======== end of the move tooltip

	// XXX information
	// Mark:======== start of the Display more information
	@Override
	public void displayMoreInformation4internalNode(GraphicsNode selectedNode) {
//		NeededResource4CGB2dot0.executeTheAction(() -> {
//			List<String> internalNodeTooltipInformation = getInternalNodeTooltipInformation(selectedNode, true);
//			List<IMutation> necleotideCumulatedMuts = ((SampleNode) selectedNode).getNecleotideCumulatedMuts();
//			showMoreInformationDialog(internalNodeTooltipInformation, necleotideCumulatedMuts);
//		});

		ExecutorService threadPool = NeededResource4CGB2dot0.getExecutorService();
		Callable<TwoTuple<List<String>, List<IMutation>>> task = () -> {
			List<String> internalNodeTooltipInformation = getInternalNodeTooltipInformation(selectedNode, true);
			List<IMutation> necleotideCumulatedMuts = ((SampleNode) selectedNode).getNecleotideCumulatedMuts();
			SarsCov2MainFrame.getInstance().glassPaneStop();
			return new TwoTuple<>(internalNodeTooltipInformation, necleotideCumulatedMuts);

		};

		Future<TwoTuple<List<String>, List<IMutation>>> future = threadPool.submit(task);

		// dialog为可视化部分，和前面的数据运算获取分开
		try {
			showMoreInformationDialog(future.get().first, future.get().second);
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

//	protected void refreshPhylogeneticTreePanel() {
//      //yjn:讨论后考虑到refresh的主要应用场景还是zoom in之后的界面回复，所以为了降低服务端负荷就不重新请求抽样了
//		NeededResource4CGB2dot0.executeTheAction(() -> {
//			LeftDataOperationPanel2dot0 leftDataOperationPanel = (LeftDataOperationPanel2dot0) controller
//					.getLeftControlPanelContainner()
//					.getLeftDataOperationPanel();
//			leftDataOperationPanel.updateTheTreeAccording2userOperations();
//			leftDataOperationPanel.refreshMarkFilterPanelAndCurrentStatePanel();
//		});
//	}

	protected void getPangoLineage(List<String> informations, GraphicsNode node) {
		if (NeededResource4CGB2dot0.isImportDataFromWeb) {
			String urlHeader = "https://ngdc.cncb.ac.cn/ncov/api/es/genome/query?q=";
			String string = urlHeader.concat(node.getAccessionNumber());
			String lineage = "";
			URL url;
			try {
				url = new URL(string);

				URLConnection urlconn = url.openConnection(); // 试图连接并取得返回状态码
				urlconn.connect();
				HttpURLConnection httpconn = (HttpURLConnection) urlconn;
				int httpStatus = httpconn.getResponseCode();// 服务器返回的状态
				if (httpStatus != HttpURLConnection.HTTP_OK) {
					throw new IOException("Please check your Internet.");
				} else {
					String content = IOUtils.toString(urlconn.getInputStream());
					if (content == null || content.isEmpty()) {
						throw new IOException(
								"Sorry, can not get pango information with query: ".concat(node.getAccessionNumber()));
					}

					// 将JSON字符串解析为JSONObject
					JSONObject jsonObject = JSON.parseObject(content);

					// 获取result对象
					JSONObject result = jsonObject.getJSONObject("result");

					// 获取data数组
					JSONArray data = result.getJSONArray("data");

					// 获取指定的属性词条
					for (int i = 0; i < data.size(); i++) {
						// 获取每个对象
						JSONObject item = data.getJSONObject(i);

						// 直接获取lineage属性
						lineage = item.getString("lineage");
					}
				}
			} catch (Exception e) {

				e.printStackTrace();
			}
			informations.add("Pango lineage: ".concat(lineage));
		}
	}

	@Override
	public void displayMoreInformation4leaf(GraphicsNode selectedNode) {
//		NeededResource4CGB2dot0.executeTheAction(() -> {
//			List<String> internalNodeTooltipInformation = getLeafTooltipInformation(selectedNode, true);
//			List<IMutation> necleotideCumulatedMuts = ((SampleNode) selectedNode).getNecleotideCumulatedMuts();
//			showMoreInformationDialog(internalNodeTooltipInformation, necleotideCumulatedMuts);
//		});

		ExecutorService threadPool = NeededResource4CGB2dot0.getExecutorService();

		Callable<TwoTuple<List<String>, List<IMutation>>> task = () -> {
			List<String> leafNodeTooltipInformation = getLeafTooltipInformation(selectedNode, true);

			List<IMutation> necleotideCumulatedMuts = ((SampleNode) selectedNode).getNecleotideCumulatedMuts();
			SarsCov2MainFrame.getInstance().glassPaneStop();
			return new TwoTuple<>(leafNodeTooltipInformation, necleotideCumulatedMuts);
		};
		Future<TwoTuple<List<String>, List<IMutation>>> future = threadPool.submit(task);

		// dialog为可视化部分，和前面的数据运算获取分开
		try {
			showMoreInformationDialog(future.get().first, future.get().second);
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	@Override
	protected String getBranchLength(GraphicsNode node) {

		double displayedBranchLength = node.getDisplayedBranchLength();
		String ret = null;

		BaseLayout currLayout = controller.getSelectedPhylogeneticTreePanel().getCurrLayout();
		BranchLengthType branchLengthType = currLayout.getBranchLengthType();

		switch (branchLengthType) {
		case DIVERGENCE:
			ret = deciFor.format(displayedBranchLength);
			break;
		case MUTATION_COUNT:
			ret = deciFor.format(displayedBranchLength);
			if (displayedBranchLength > 1) {
				ret += " counts";
			} else {
				ret += " count";
			}
			break;
		case REAL_TIME:

			if (node.getCgbIDFirst() == 1 && node.getCgbIDLast() == 3) {
				displayedBranchLength = 0;
			} else {
				GraphicsNode parent = (GraphicsNode) node.getParent();
				if (parent == null) {
					displayedBranchLength = 0;
				} else {
					long between = ChronoUnit.DAYS.between(parent.getLocalDate(), node.getLocalDate());
					displayedBranchLength = between;
				}
			}

			ret = deciFor.format(displayedBranchLength);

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

	@Override
	protected int getNumOfChildren(GraphicsNode node) {
		SampleNode ret = (SampleNode) node;
		return ret.getNumOfChildren();
	}
	// Mark:======== end of the Display more information

	// XXX show in anther tab
	// Mark:======== start of Show tree in another tab

	private void displayTreeInAnotherPanel(SampleParameters parameters) {
		List<GraphicsNode> selectedNodes = controller.getTreeLayoutProperties().getSelectedNodes();
		if (selectedNodes.isEmpty()) {
			return;
		}
		GenBrowser2ContentPanel main = (GenBrowser2ContentPanel) controller.getMain();
		PhylogeneticTreePanel selectedPhylogeneticTreePanel = main.getGlobalPhylogeneticTreePanel();
		Dimension size = selectedPhylogeneticTreePanel.getSize();

		GraphicsNode selectedNode = selectedNodes.get(0);
		String CGBID = selectedNode.getCGBIDInstance().getSimpleIDString();

		// yudalang: 添加特殊的一步，在selfSeletedNodes 那里
		// 如果选中的节点只有一个，且这一个就是选中节点，也就是根节点。那么，将其移除
		String[] selfSelectedNodes = parameters.getUserOperatorRecoder().getSelfSelectedNodes();
		if (selfSelectedNodes != null && selfSelectedNodes.length == 1) {
			if (Objects.equals(selfSelectedNodes[0], CGBID)) {
				parameters.getUserOperatorRecoder().setSelfSelectedNodes(null);
			}
		}

		GenBrowser2MainFrame.getInstance().glassPaneStart();

		// 在这里面把 这些参数传进去
		parameters.width = size.width;
		parameters.height = size.height;
		// debug: for debug
//		parameters.width = 10;
//		parameters.height = 10;
		parameters.CGBID = CGBID;

		SampleResults ret = null;
		try {
			ret = NeededResource4CGB2dot0.sample(parameters);
		} catch (Exception e1) {
			GenBrowser2MainFrame.getInstance().glassPaneStop();
			String message = "Ooh, error happend when loading data, please try again or contact the developers.\n";
			if (e1.getMessage() != null) {
				message = message.concat(e1.getMessage());
			}
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Loading Error", message);
			logger.log(Level.SEVERE, message, e1);
			return;
		}
		GraphicsNode sample = ret.getRootNode();

		main.setSampleParametersAndResults(parameters, ret);
		main.addPhylogeneticTreeTab(sample);

		GenBrowser2MainFrame.getInstance().glassPaneStop();
	}

	@Override
	protected JMenuItem getShowInRightByCurrentRootJMenuItem() {
		if (showInRightByCurrentRoot == null) {
			showInRightByCurrentRoot = new JMenuItem("View this clade in new tab");
			showInRightByCurrentRoot.setIcon(SarsCov2Icons.get("tab.png"));
			showInRightByCurrentRoot.setToolTipText("Show this clade in a new tab");
			showInRightByCurrentRoot.addActionListener(e -> {
				NeededResource4CGB2dot0.executeTheAction(dispalyTreeCurrentTreeInAnotherPanel);
			});
		}

		return showInRightByCurrentRoot;
	}

	@Override
	protected JMenuItem getShowInRightByOriginalRootjMenuItem() {

		if (showInRightByOriginalRoot == null) {
			showInRightByOriginalRoot = new JMenuItem("View this clade (incl. hidden strains) in new tab");
			showInRightByOriginalRoot.setIcon(SarsCov2Icons.get("tab.png"));
			showInRightByOriginalRoot.setToolTipText("Showing this clade of original root in a new tab");

			showInRightByOriginalRoot.addActionListener(e -> {
				NeededResource4CGB2dot0.executeTheAction(dispalyTreeOrianlTreeInAnotherPanel);
			});
		}

		return showInRightByOriginalRoot;
	}

	// Mark:======== end of Show tree in another tab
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
	@Override
	protected void selectedAllDescendants4SingleInternalNode(GraphicsNode currentNode) {
		// 设置userOperator
		UserOperatorRecoder userOperatorRecoder = getUserOperatorRecoder();
		String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();
		String simpleIDString = currentNode.getCGBIDInstance().getSimpleIDString();
		if (descendantSelectedNodes == null) {
			descendantSelectedNodes = new String[] { simpleIDString };
		} else {
			String[] tmp = descendantSelectedNodes;
			descendantSelectedNodes = new String[descendantSelectedNodes.length + 1];
			System.arraycopy(tmp, 0, descendantSelectedNodes, 0, tmp.length);
			descendantSelectedNodes[tmp.length] = simpleIDString;

		}
		// 增加一个子代选中节点的标记
		userOperatorRecoder.getSearchCriteria()
				.add(NeededResource4CGB2dot0.DESCENDENT_SELECTION_STRING.concat(simpleIDString));
		userOperatorRecoder.getIsSearchCriteriaFiltered().add(Boolean.FALSE);

		userOperatorRecoder.setDescendantSelectedNodes(descendantSelectedNodes);
		// 刷新左侧控制面板
		getDataOperationPanel2dot0().refreshMarkFilterPanelAndCurrentStatePanel();

		// 可视化标记同CGB1.0
		super.selectedAllDescendants4SingleInternalNode(currentNode);

	}

	@Override
	protected void clearSelcetionAllDescendants4SingleInternalNode(GraphicsNode currentNode) {
		// 设置userOperator
		String[] descendantSelectedNodes = getUserOperatorRecoder().getDescendantSelectedNodes();
		if (descendantSelectedNodes != null) {
			String[] tmp = descendantSelectedNodes;
			descendantSelectedNodes = new String[descendantSelectedNodes.length - 1];
			int k = 0;
			for (int i = 0; i < tmp.length; i++) {
				if (!tmp[i].equals(currentNode.getCGBIDInstance().getSimpleIDString())) {
					descendantSelectedNodes[k] = tmp[i];
					k++;
				}
			}
		}

		// 去掉 searchCriterion中的列表
		List<String> searchCriteria = getUserOperatorRecoder().getSearchCriteria();
		List<Boolean> isSearchCriteriaFiltered = getUserOperatorRecoder().getIsSearchCriteriaFiltered();

		int size = searchCriteria.size();
		for (int i = size - 1; i > 0; i--) {
			if (isSearchCriteriaFiltered.get(i)) {
				break;
			} else {
				if (searchCriteria.get(i).charAt(0) == NeededResource4CGB2dot0.DESCENDENT_SELECTION_CHAR) {
					searchCriteria.remove(i);
					isSearchCriteriaFiltered.remove(i);
				}
			}
		}

		getUserOperatorRecoder().setDescendantSelectedNodes(descendantSelectedNodes);
		// 刷新左侧控制面板
		getDataOperationPanel2dot0().refreshMarkFilterPanelAndCurrentStatePanel();

		// 可视化标记同CGB1.0
		super.clearSelcetionAllDescendants4SingleInternalNode(currentNode);

	}

	@Override
	public void collapseThisNode(GraphicsNode node) {

		// 设置UserOperator
		String CGBID = node.getCGBIDInstance().getSimpleIDString();
		List<String> collapsedList = getUserOperatorRecoder().getCollapsedNodes();
		// 如果已经collapse，不要重复添加
		if (collapsedList.contains(CGBID)) {
			return;
		}

		// 在客户端记录collpase的绘制参数
		Map<CGBID, CollapseProperty> collapseProportyMaps = getDataOperationPanel2dot0()
				.getCurrentPhylogeneticTreePanel().getCollapseProperty();
		CollapseDialog collapseDialog = new CollapseDialog(node.getDrawUnit().getLineColor());
		collapseDialog.setCallBackConsumer((color, integer) -> {

			collapsedList.add(CGBID);
			node.setCollapse(true);
			CollapseProperty collapseProperty = new CollapseProperty();
			collapseProperty.setColor(color.getRed(), color.getGreen(), color.getBlue());
			collapseProperty.setTriangleSize(integer);
			collapseProportyMaps.put(node.getCGBIDInstance(), collapseProperty);
			// 发送抽样请求
			getDataOperationPanel2dot0().updateTheTreeAccording2userOperations();
		});

		collapseDialog.setVisible(true);

		// 更新左侧控制面板的current state板块
		getDataOperationPanel2dot0().refreshMarkFilterPanelAndCurrentStatePanel();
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
	@Override
	protected void unCollapseThisNode(GraphicsNode node) {
		NeededResource4CGB2dot0.executeTheAction(() -> {
			LeftDataOperationPanel2dot0 dataOperationPanel2dot0 = getDataOperationPanel2dot0();
			// Clear the user operator recodes in the corresponding tab
			UserOperatorRecoder userOperatorRecoder = dataOperationPanel2dot0.getSampleParameters()
					.getUserOperatorRecoder();

			boolean hasSearchResultsFilterOperations = userOperatorRecoder.hasSearchResultsFilterOperations();

			List<String> collapsedNodes = userOperatorRecoder.getCollapsedNodes();
			String simpleIDString = node.getCGBIDInstance().getSimpleIDString();
			collapsedNodes.remove(simpleIDString);

			if (hasSearchResultsFilterOperations) {
				String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();
				// add the collapsedNodes information to descendant selected nodes
				List<String> novelDescendantSelectedNodesList = new ArrayList<>();
				if (descendantSelectedNodes != null) {
					for (String string : descendantSelectedNodes) {
						novelDescendantSelectedNodesList.add(string);
					}
				}
				novelDescendantSelectedNodesList.addAll(collapsedNodes);


				userOperatorRecoder.setDescendantSelectedNodes(novelDescendantSelectedNodesList.toArray(new String[0]));

				// 根据最新的策略，我们还需要把折叠节点放到搜索字符串中
				List<String> searchCriteria = userOperatorRecoder.getSearchCriteria();
				List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();

				//
				int insertIndex = searchCriteria.size() - 1;
				searchCriteria.add(insertIndex,
						NeededResource4CGB2dot0.DESCENDENT_SELECTION_STRING.concat(simpleIDString));
				isSearchCriteriaFiltered.add(insertIndex, Boolean.FALSE);
			}

			// collapse the propertyMaps in the tab
			Map<CGBID, CollapseProperty> collapseProportyMaps = dataOperationPanel2dot0
					.getCurrentPhylogeneticTreePanel().getCollapseProperty();
			collapseProportyMaps.remove(node.getCGBIDInstance());

			dataOperationPanel2dot0.updateTheTreeAccording2userOperations();
			dataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
		});
	}

	/**
	 * 
	 * 判定当前树上是否有collapse的节点
	 * 
	 * @title hasCollapsedNode
	 * @createdDate 2022-11-30 14:58
	 * @lastModifiedDate 2022-11-30 14:58
	 * @author
	 * @since 1.7
	 * 
	 * @return
	 * @return boolean
	 */
	@Override
	protected boolean hasCollapsedNode() {
		List<String> collapsedNodesList = getUserOperatorRecoder().getCollapsedNodes();
		if (collapsedNodesList.size() == 0) {
			return false;
		} else {
			return true;
		}
	}

	/**
	 * 
	 * 右击空白处可以选择清空所有collapse的节点
	 * 
	 * @title clearAllCollapsedNodes
	 * @createdDate 2022-11-30 15:14
	 * @lastModifiedDate 2022-11-30 15:14
	 * @author
	 * @since 1.7
	 * 
	 * @return void
	 */
	@Override
	protected void clearAllCollapsedNodes() {
		NeededResource4CGB2dot0.executeTheAction(() -> {

			LeftDataOperationPanel2dot0 dataOperationPanel2dot0 = getDataOperationPanel2dot0();
			// Clear the user operator recodes in the corresponding tab
			UserOperatorRecoder userOperatorRecoder = dataOperationPanel2dot0.getSampleParameters()
					.getUserOperatorRecoder();

			boolean hasSearchResultsFilterOperations = userOperatorRecoder.hasSearchResultsFilterOperations();

			List<String> collapsedNodes = userOperatorRecoder.getCollapsedNodes();
			if (hasSearchResultsFilterOperations) {
				String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();
				// add the collapsedNodes information to descendant selected nodes
				List<String> novelDescendantSelectedNodesList = new ArrayList<>();
				if (descendantSelectedNodes != null) {
					for (String string : descendantSelectedNodes) {
						novelDescendantSelectedNodesList.add(string);
					}
				}
				novelDescendantSelectedNodesList.addAll(collapsedNodes);

				collapsedNodes.clear();

				userOperatorRecoder.setDescendantSelectedNodes(novelDescendantSelectedNodesList.toArray(new String[0]));
				// 根据最新的策略，我们还需要把折叠节点放到搜索字符串中
				List<String> searchCriteria = userOperatorRecoder.getSearchCriteria();
				List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();

				StringBuilder sBuilder = new StringBuilder();
				sBuilder.append(NeededResource4CGB2dot0.DESCENDENT_SELECTION_CHAR);
				for (String string : novelDescendantSelectedNodesList) {
					sBuilder.append(string).append(";");
				}
				sBuilder.deleteCharAt(sBuilder.length() - 1);

				int insertIndex = searchCriteria.size() - 1;
				searchCriteria.add(insertIndex, sBuilder.toString());
				isSearchCriteriaFiltered.add(insertIndex, Boolean.FALSE);

			} else {
				collapsedNodes.clear();
			}

			// collapse the propertyMaps in the tab
			Map<CGBID, CollapseProperty> collapseProportyMaps = dataOperationPanel2dot0
					.getCurrentPhylogeneticTreePanel().getCollapseProperty();
			collapseProportyMaps.clear();

			dataOperationPanel2dot0.updateTheTreeAccording2userOperations();
			dataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
		});
	}

	/**
	 * 
	 * 清除树上的所有选中节点的标记
	 * 
	 * yudalang: 空白处右键点击 Cancel all selections
	 * 
	 * @title removeAllSelections
	 * @createdDate 2022-11-30 15:19
	 * @lastModifiedDate 2022-11-30 15:19
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	@Override
	protected void removeAllSelections() {
		UserOperatorRecoder userOperatorRecoder = getUserOperatorRecoder();
		userOperatorRecoder.setSelfSelectedNodes(null);
		userOperatorRecoder.setDescendantSelectedNodes(null);
		List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();
		List<String> searchCriteria = userOperatorRecoder.getSearchCriteria();

		// 将搜索的记录删除，过滤的不要删除
		int searchCriteriaSize = isSearchCriteriaFiltered.size();
		for (int i = searchCriteriaSize - 1; i >= 0; i--) {
			if (isSearchCriteriaFiltered.get(i)) {
				break;
			} else {
				isSearchCriteriaFiltered.remove(i);
				searchCriteria.remove(i);
			}
		}

		LeftDataOperationPanel2dot0 dataOperationPanel2dot0 = getDataOperationPanel2dot0();
		dataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();

		SampleResults sampleResults = dataOperationPanel2dot0.getSampleResults();
		List<String> searchedNodes = sampleResults.getSearchedNodes();
		if (searchedNodes != null) {
			searchedNodes.clear();
		}

		List<GraphicsNode> selectedNodes = getTreeLayoutProperties().getSelectedNodes();
		for (GraphicsNode node : selectedNodes) {
			node.getDrawUnit().setBranchSelected(false);
		}
		selectedNodes.clear();
		TreeOperationUtil.recursiveIterateTreeIF(sampleResults.getRootNode(), node -> {
			TreeDrawUnit drawUnit = node.getDrawUnit();
			if (drawUnit.isNodeSelected()) {
				drawUnit.setNodeSelected(false);
			}

			if (drawUnit.isBranchSelected()) {
				drawUnit.setBranchSelected(false);
			}
		});

		controller.refreshPhylogeneticTree();
	}

	/**
	 * 
	 * 选中所有当前选中节点的子节点 yudalang: 右击空白处后点击 "Select descendants"执行。
	 * 
	 * @title selectAllDescendants
	 * @createdDate
	 * @lastModifiedDate 2022-11-30 19:47
	 * @author
	 * @since 1.7
	 * 
	 * @return void
	 */
	@Override
	protected void selectAllDescendants() {

		NeededResource4CGB2dot0.executeTheAction(() -> {

			List<String> descendantSelectedNodes2AppendList = new ArrayList<>();

			UserOperatorRecoder userOperatorRecoder = getUserOperatorRecoder();
			String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();

			HashSet<String> alreadyExistedDescendantSelectedNodes = new HashSet<>();
			if (descendantSelectedNodes != null && descendantSelectedNodes.length > 0) {
				for (String string : descendantSelectedNodes) {
					alreadyExistedDescendantSelectedNodes.add(string);
				}
			}

			LeftDataOperationPanel2dot0 dataOperationPanel2dot0 = getDataOperationPanel2dot0();
			SampleResults sampleResults = dataOperationPanel2dot0.getSampleResults();

			TreeOperationUtil.recursiveIterateTreeIF(sampleResults.getRootNode(), node -> {
				if (node.getDrawUnit().isNodeSelected()) {
					if (!alreadyExistedDescendantSelectedNodes.contains(node.getCGBIDInstance().getSimpleIDString())) {
						TreeOperationUtil.recursiveIterateTreeIF(node, inner -> {
							inner.getDrawUnit().setNodeSelected(true);
						});
						descendantSelectedNodes2AppendList.add(node.getCGBIDInstance().getSimpleIDString());
					}
					return true;
				} else {
					return false;
				}
			});

			// 更新列表
			if (descendantSelectedNodes == null) {
				descendantSelectedNodes = new String[descendantSelectedNodes2AppendList.size()];
				for (int i = 0; i < descendantSelectedNodes.length; i++) {
					descendantSelectedNodes[i] = descendantSelectedNodes2AppendList.get(i);
				}
			} else {
				String[] tmp = descendantSelectedNodes;
				descendantSelectedNodes = new String[descendantSelectedNodes.length
						+ descendantSelectedNodes2AppendList.size()];
				for (int i = tmp.length; i < descendantSelectedNodes.length; i++) {
					descendantSelectedNodes[i] = descendantSelectedNodes2AppendList.get(i - tmp.length);
				}
			}
			userOperatorRecoder.setDescendantSelectedNodes(descendantSelectedNodes);

			// 增加searchCriterion
			for (String string : descendantSelectedNodes2AppendList) {
				userOperatorRecoder.getSearchCriteria()
						.add(NeededResource4CGB2dot0.DESCENDENT_SELECTION_STRING.concat(string));
				userOperatorRecoder.getIsSearchCriteriaFiltered().add(Boolean.FALSE);
			}

			getDataOperationPanel2dot0().refreshMarkFilterPanelAndCurrentStatePanel();
			controller.refreshPhylogeneticTree();

		});
	}

	@Override
	protected void exportLeavesInformation(File localFinalFile) {
		NeededResource4CGB2dot0.executeTheAction(() -> {
			try {
				String simpleIDString = currNode.getCGBIDInstance().getSimpleIDString();
				List<String> clusterOfNodeInformation = NeededResource4CGB2dot0
						.getClusterOfNodeInformation(simpleIDString);
				FileUtils.writeLines(localFinalFile, clusterOfNodeInformation);

				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Export successfully",
						"The tsv format file of leaf information successfully exported in\n"
								+ localFinalFile.getAbsolutePath());
			} catch (Exception e) {
				e.printStackTrace();
				SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Export error", e.getMessage());
			}

		});
	}

	@Override
	protected void exportPicturesOrData() {
		NeededResource4CGB2dot0.executeTheAction(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();

			LeftDataOperationPanel2dot0 dataOperationPanel2dot0 = getDataOperationPanel2dot0();
			new SaveUtil4CGB1().saveData(dataOperationPanel2dot0.getSampleResults().getRootNode(),
					getPhylogeneticTreePanel(), controller.getNcov2019GenomeMain());

			SarsCov2MainFrame.getInstance().glassPaneStop();
		});
	}

	@Override
	public void refreshMutationFrequency() {
		NeededResource4CGB2dot0.executeTheAction(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();

			GraphicsNode rootNode = getPhylogeneticTreePanel().getRootNode();
			String cgbid = getPhylogeneticTreePanel().getSampleParameters().CGBID;
			try {
				double[] freq = NeededResource4CGB2dot0.getNodeWholeGenomeMutationFreq(cgbid);
				List<Double> list = Arrays.stream(freq).boxed().collect(Collectors.toList());
				controller.letGenomeViewUpdateStaticBarPlot(rootNode, list);
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				SarsCov2MainFrame.getInstance().glassPaneStop();
			}
		});
	}

	@Override
	protected void displayBackMutationPresenter() {
		NeededResource4CGB2dot0.executeTheAction(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			try {
				NeededResource4CGB2dot0.getNodeMetaInformation((SampleNode) currNode, true);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

			List<IMutation> allMutationsFromRoot = ((SampleNode) currNode).getNecleotideCumulatedMuts();
			StringBuilder sBuilder = new StringBuilder();
			for (IMutation iMutation : allMutationsFromRoot) {
				sBuilder.append(iMutation.getFullInformation()).append(",");
			}
			sBuilder.deleteCharAt(sBuilder.length() - 1);
			SarsCov2MainFrame.getInstance().glassPaneStop();
			egps.module.backmutpresenter.Method4DirectOpen method4DirectOpen = new egps.module.backmutpresenter.Method4DirectOpen();
			method4DirectOpen.openModuleWithInputStrings(Arrays.asList(sBuilder.toString()));

		});
	}

	@Override
	protected void displayAllNucletideMutationsInGenomutationPresenter() {
		NeededResource4CGB2dot0.executeTheAction(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			try {
				NeededResource4CGB2dot0.getNodeMetaInformation((SampleNode) currNode, true);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			List<IMutation> necleotideCumulatedMuts = ((SampleNode) currNode).getNecleotideCumulatedMuts();
			SarsCov2MainFrame.getInstance().glassPaneStop();

			egps.module.genomicmutpre.Method4DirectOpen turn2actionGMP = new egps.module.genomicmutpre.Method4DirectOpen();

			EvolTreeBasedNode2NodeAAChangeCalculator node2NodeAAChangeCalculator = getNode2NodeAAChangeCalculator();
			WholeGenomeRecover0304 wholeTreeRecover = node2NodeAAChangeCalculator.getWholeTreeRecover();
			StatesDissector statesDissector = new StatesDissector();

			List<StateAfterMutation> processedMutations = null;
			try {
				processedMutations = wholeTreeRecover.processAllMutation(necleotideCumulatedMuts);
			} catch (ParseException e) {
				throw new InternalError(
						"Sorry, the mutation has parse error, please feel free to tell the developers.");
			}

			List<IMutation4Rec> allMutationsFromRoot = statesDissector.inferMutationsOfTwoListsOfStateAfterMutations(
					new ArrayList<>(), processedMutations, wholeTreeRecover.getRefGenomeSequence());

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

	@Override
	protected void dispalyAllAAMutationInGenomutationpresenter() {
		NeededResource4CGB2dot0.executeTheAction(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			try {
				NeededResource4CGB2dot0.getNodeMetaInformation((SampleNode) currNode, true);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			List<IMutation> necleotideCumulatedMuts = ((SampleNode) currNode).getNecleotideCumulatedMuts();
			SarsCov2MainFrame.getInstance().glassPaneStop();
			egps.module.genomicmutpre.Method4DirectOpen turn2actionGMP = new egps.module.genomicmutpre.Method4DirectOpen();

			EvolTreeBasedNode2NodeAAChangeCalculator node2NodeAAChangeCalculator = getNode2NodeAAChangeCalculator();
			WholeGenomeRecover0304 wholeTreeRecover = node2NodeAAChangeCalculator.getWholeTreeRecover();
			StatesDissector statesDissector = new StatesDissector();

			List<StateAfterMutation> processedMutations = null;
			try {
				processedMutations = wholeTreeRecover.processAllMutation(necleotideCumulatedMuts);
			} catch (ParseException e) {
				throw new InternalError(
						"Sorry, the mutation has parse error, please feel free to tell the developers.");
			}
			List<IMutation4Rec> allMutationsFromRoot = statesDissector.inferMutationsOfTwoListsOfStateAfterMutations(
					new ArrayList<>(), processedMutations, wholeTreeRecover.getRefGenomeSequence());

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

	@Override
	protected void recoverAllGraphicsEffects() {

		PhylogeneticTreePanel2dot0 phylogeneticTreePanel = getPhylogeneticTreePanel();
		GraphicsNode rootNode = phylogeneticTreePanel.getRootNode();
		TreeOperationUtil.recursiveIterateTreeIF(rootNode, node -> {
			node.getDrawUnit().recover2PrimaryStates();
		});

		getTreeLayoutProperties().recover2defaultFont();

		controller.assignNodeColor4treePanel(controller.getColorScheme(), rootNode);

		controller.refreshPhylogeneticTree();
	}

	protected void addShowWholeDataMenu() {
		// 2.0不需要这个menu
	}

	@Override
	protected void assembleLeafRightClickPopMenu() {
		super.assembleLeafRightClickPopMenu();

		popLeafRigtClick.add(markThisNode4LeafNode, 0);
	}

	@Override
	protected JPopupMenu getPopInternalNodeRightClick() {
		super.getPopInternalNodeRightClick();
		popInternalNodeRightClick.add(markThisNode4InternalNode, 3);
		return popInternalNodeRightClick;
	}

}
