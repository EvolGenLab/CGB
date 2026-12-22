package genBrowser2.gui.filter;

import java.util.List;
import java.util.Objects;

import javax.swing.JButton;

import egps.common.gui.dialog.SwingDialog;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.enums.BranchLengthType;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.gui.main.NeededResource4CGB2dot0;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

public class LeftDataOperationAction {

	final String searchCriteriaExample = "A23403G+C3037T;EPI_ISL_596489;CGB1234";

	LeftDataOperationPanel2dot0 leftDataOperationPanel2dot0;

	public LeftDataOperationAction(LeftDataOperationPanel2dot0 leftDataOperationPanel2dot0) {
		super();
		this.leftDataOperationPanel2dot0 = leftDataOperationPanel2dot0;
	}

	/**
	 * 见《用户操作组合枚举》细节栏目。
	 * 
	 * @param text
	 * @param sampleParameters
	 */
	public void doMarkSearchAction(String text, SampleParameters sampleParameters) {
		if (text.isEmpty()) {
			// 1.
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Missing search criteria",
					"Your search criteria are missing, and please input your keywords.");
			return;
		}

		List<String> markRecords = sampleParameters.getUserOperatorRecoder().getSearchCriteria();
		List<Boolean> isSearchCriteriaFiltered = sampleParameters.getUserOperatorRecoder()
				.getIsSearchCriteriaFiltered();

		if (notHasSearchCriteria(markRecords)) {
			// 2.
			markRecords.add(text);
			isSearchCriteriaFiltered.add(Boolean.FALSE);
		} else {
			// 3.
			String lastSearchCriteria = getLastSearchCriteria(markRecords);
			if (Objects.equals(lastSearchCriteria, text)) {
				SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Used keyword",
						"The same search-keyword was just used, \nand please do note repeat the request.");
				return;
			} else {
				markRecords.add(text);
				isSearchCriteriaFiltered.add(Boolean.FALSE);
			}
		}

		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
		leftDataOperationPanel2dot0.updateTheTreeAccording2userOperations();
	}

	private String getLastSearchCriteria(List<String> markRecords) {
		int size = markRecords.size();
		for (int i = size - 1; i > -1; i--) {
			String string = markRecords.get(i);
			if (string.length() > 0 && string.charAt(0) != NeededResource4CGB2dot0.DESCENDENT_SELECTION_CHAR) {
				return string;
			}
		}
		return null;
	}

	private boolean notHasSearchCriteria(List<String> searchCriteria) {
		for (String string : searchCriteria) {
			if (string.length() > 0 && string.charAt(0) != NeededResource4CGB2dot0.DESCENDENT_SELECTION_CHAR) {
				return false;
			}
		}
		return true;
	}

	/**
	 * 
	 * 见《用户操作组合枚举》细节栏目。
	 * 
	 * @param text
	 * @param sampleParameters
	 */
	public void doMarkFilterAction(String text, SampleParameters sampleParameters) {
		if (text.isEmpty()) {
			if (hasMarkedNodes(sampleParameters)) {
				nonSearchMarkFilterOperation(text, sampleParameters);
			} else {
				SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Operation repeated",
						"No marked node is available for filtering.\nPlease mark nodes through entering search criteria, operating collapse nodes or selecting some nodes by mouse click.");
				return;
			}
		} else if (Objects.equals(text, searchCriteriaExample)) {
			if (hasMarkedNodes(sampleParameters)) {
				nonSearchMarkFilterOperation(text, sampleParameters);
			} else {
				Object[] options = new String[] { "Yes, with default criteria", "No, click by mistake" };
				boolean showMSGDialog = SwingDialog.showMSGDialog(SarsCov2MainFrame.getInstance(),
						"Would you like to filter the tree according to the default search criteria?", "Search request",
						options);
				if (showMSGDialog) {
					doNormalWorkFilterAction(text, sampleParameters);
				}
			}
		} else {
			doNormalWorkFilterAction(text, sampleParameters);
		}
	}

	/**
	 * 对应设计文档中的第三种情况
	 * 
	 * @param text
	 * @param sampleParameters
	 */
	private void doNormalWorkFilterAction(String text, SampleParameters sampleParameters) {
		List<String> searchCriteria = sampleParameters.getUserOperatorRecoder().getSearchCriteria();
		List<Boolean> isSearchCriteriaFiltered = sampleParameters.getUserOperatorRecoder()
				.getIsSearchCriteriaFiltered();

		if (searchCriteria.isEmpty()) {
			// 3.1 不存在历史记录，也就是searchCriteria为空
			// 如果没有历史记录则直接追加记录即可
			searchCriteria.add(text);
			isSearchCriteriaFiltered.add(Boolean.TRUE);
		} else {
			// 3.2 存在历史记录，查看最后一条记录的searchCriteria与inpuString的情况
			int lastIndex = searchCriteria.size() - 1;
			String lastSearchString = searchCriteria.get(lastIndex);
			Boolean lastIsFilterBoolean = isSearchCriteriaFiltered.get(lastIndex);
			if (Objects.equals(lastSearchString, text)) {
				// 3.2.1 searchCriteria与inputString相同，那么查看isSearchCriteriaFiltered
				if (lastIsFilterBoolean) {
					Object[] options = new String[] { "Yes, I know what I am doing", "No, click by mistake" };
					boolean showMSGDialog = SwingDialog.showMSGDialog(SarsCov2MainFrame.getInstance(),
							"The search criteria has already been filtered, do you still want to execute the filtering process?",
							"Search request", options);
					if (showMSGDialog) {
						// Do not need to modificate the searchCriteria and isSearchCriteriaFiltered
						// var.
					} else {
						// 取消操作
						return;
					}
				} else {
					isSearchCriteriaFiltered.set(lastIndex, Boolean.TRUE);
				}
			} else {
				// 3.2.2 searchCriteria与inputString不同
				if (lastSearchString.isEmpty()) {
					searchCriteria.set(0, text);
				} else {
					searchCriteria.add(text);
					isSearchCriteriaFiltered.add(Boolean.TRUE);
				}
			}
		}

		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
		leftDataOperationPanel2dot0.updateTheTreeAccording2userOperations();

	}

	private void nonSearchMarkFilterOperation(String text, SampleParameters sampleParameters) {
		List<String> searchCriteria = sampleParameters.getUserOperatorRecoder().getSearchCriteria();
		List<Boolean> isSearchCriteriaFiltered = sampleParameters.getUserOperatorRecoder()
				.getIsSearchCriteriaFiltered();

		if (searchCriteria.isEmpty()) {
			searchCriteria.add("");
			isSearchCriteriaFiltered.add(Boolean.TRUE);
		} else {
			int lastIndex = isSearchCriteriaFiltered.size() - 1;
			if (isSearchCriteriaFiltered.get(lastIndex) == true) {
				searchCriteria.add("");
				isSearchCriteriaFiltered.add(Boolean.TRUE);
			} else {
				isSearchCriteriaFiltered.set(lastIndex, Boolean.TRUE);
			}
		}

		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
		leftDataOperationPanel2dot0.updateTheTreeAccording2userOperations();

	}

	private boolean hasMarkedNodes(SampleParameters sampleParameters) {
		UserOperatorRecoder userOperatorRecoder = sampleParameters.getUserOperatorRecoder();
		if (!userOperatorRecoder.getSearchCriteria().isEmpty()) {
			return true;
		}

		String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();
		if (descendantSelectedNodes != null && descendantSelectedNodes.length > 0) {
			return true;
		}

		String[] selfSelectedNodes = userOperatorRecoder.getSelfSelectedNodes();

		if (selfSelectedNodes != null && selfSelectedNodes.length > 0) {
			return true;
		}

		List<String> collapsedNodes = userOperatorRecoder.getCollapsedNodes();

		if (collapsedNodes != null && !collapsedNodes.isEmpty()) {
			return true;
		}

		return false;
	}

	protected boolean shouldContinueToProcess(SampleParameters sampleParameters, boolean isInputTextValidate) {
		boolean shouldContinueToProcess = false;
		if (isInputTextValidate) {
			return true;
		} else {
			UserOperatorRecoder userOperatorRecoder = sampleParameters.userOperatorRecoder;
			String[] selfSelectedNodes = userOperatorRecoder.getSelfSelectedNodes();
			if (selfSelectedNodes != null && selfSelectedNodes.length > 0) {
				return true;
			}

			String[] descendantSelectedNodes = userOperatorRecoder.getDescendantSelectedNodes();
			if (descendantSelectedNodes != null && descendantSelectedNodes.length > 0) {
				return true;
			}
			List<String> collapsedNodes = userOperatorRecoder.getCollapsedNodes();

			if (collapsedNodes != null && collapsedNodes.size() > 0) {
				return true;
			}
		}

		return shouldContinueToProcess;
	}

	/**
	 * The Unselect button in the GUI
	 * 
	 * @param sampleParameters
	 * @param sampleResults
	 */
	public void doClearMarkersAction(SampleParameters sampleParameters, SampleResults sampleResults) {
		Runnable runnable = () -> {

			UserOperatorRecoder userOperatorRecoder = sampleParameters.getUserOperatorRecoder();
			userOperatorRecoder.setSelfSelectedNodes(null);
			userOperatorRecoder.setDescendantSelectedNodes(null);

			List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();
			int searchCriteriaSize = isSearchCriteriaFiltered.size();
			for (int i = searchCriteriaSize - 1; i >= 0; i--) {
				if (isSearchCriteriaFiltered.get(i)) {
					break;
				} else {
					isSearchCriteriaFiltered.remove(i);
					userOperatorRecoder.getSearchCriteria().remove(i);
				}
			}

			List<String> searchedNodes = sampleResults.getSearchedNodes();
			if (searchedNodes != null) {
				searchedNodes.clear();
			}

			// 把用户选择的节点也清空
			userOperatorRecoder.setSelfSelectedNodes(null);
			userOperatorRecoder.setDescendantSelectedNodes(null);

			EvolNodeUtil.recursiveIterateTreeIF(sampleResults.getRootNode(), node -> {
				TreeDrawUnit drawUnit = node.getDrawUnit();
				if (drawUnit.isNodeSelected()) {
					drawUnit.setNodeSelected(false);
				}
				if (drawUnit.isBranchSelected()) {
					drawUnit.setBranchSelected(false);
				}
			});

			leftDataOperationPanel2dot0.getCurrentPhylogeneticTreePanel().refreshViewPort();
			leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
		};
		NeededResource4CGB2dot0.executeTheAction(runnable);

	}
//	public void doClearMarkersAction(SampleParameters sampleParameters, SampleResults sampleResults) {
//		sampleParameters.getUserOperatorRecoder().setSelfSelectedNodes(null);
//		sampleParameters.getUserOperatorRecoder().setDescendantSelectedNodes(null);
//		List<Boolean> isSearchCriteriaFiltered = sampleParameters.getUserOperatorRecoder()
//				.getIsSearchCriteriaFiltered();
//		int searchCriteriaSize = isSearchCriteriaFiltered.size();
//		for (int i = searchCriteriaSize - 1; i >= 0; i--) {
//			if (!isSearchCriteriaFiltered.get(i)) {
//				isSearchCriteriaFiltered.remove(i);
//				sampleParameters.getUserOperatorRecoder().getSearchCriteria().remove(i);
//			}
//		}
//		
//		List<String> searchedNodes = sampleResults.getSearchedNodes();
//		if (searchedNodes != null) {
//			searchedNodes.clear();
//		}
//		
//		Runnable runnable = () -> {
//			EvolNodeUtil.recursiveIterateTreeIF(sampleResults.getRootNode(), node -> {
//				if (node.getDrawUnit().isNodeSelected()) {
//					node.getDrawUnit().setNodeSelected(false);
//				}
//			});
//			
//			leftDataOperationPanel2dot0.getCurrentPhylogeneticTreePanel().updatePhylogeneticTreePanel();
//		};
//		NeededResource4CGB2dot0.executeTheAction(runnable);
//		
//		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
//	}

	/**
	 * The clear button in the Mark and filter Panel
	 * 
	 * @param sampleParameters
	 */
	public void doClearSearchMarkerFilterAction(SampleParameters sampleParameters, SampleResults sampleResults) {
		UserOperatorRecoder userOperatorRecoder = sampleParameters.getUserOperatorRecoder();
		List<String> searchCriteria = userOperatorRecoder.getSearchCriteria();
		List<Boolean> isSearchCriteriaFiltered = userOperatorRecoder.getIsSearchCriteriaFiltered();

		if (searchCriteria.size() != isSearchCriteriaFiltered.size()) {
			throw new IllegalArgumentException("The arguement size is not fit, please contract the developers.");
		}

		/**
		 * // yudalang: // Clear 应该只删除搜索的记录 Iterator<String> iteratorOfSearchCriteria =
		 * searchCriteria.iterator(); Iterator<Boolean> iteratorOfFiltered =
		 * isSearchCriteriaFiltered.iterator();
		 * 
		 * while (iteratorOfSearchCriteria.hasNext()) { String next =
		 * iteratorOfSearchCriteria.next(); iteratorOfFiltered.next(); // 当搜索字符串为空的时候也去掉
		 * // 这个时候可能只有折叠节点和自我选中节点 if ( next.isEmpty() || next.charAt(0) !=
		 * NeededResource4CGB2dot0.DESCENDENT_SELECTION_CHAR) {
		 * iteratorOfSearchCriteria.remove(); iteratorOfFiltered.remove(); } }
		 */

		// yudalang 20230305: 删除所有的记录
		searchCriteria.clear();
		isSearchCriteriaFiltered.clear();

		// 把用户选择的节点也清空
		userOperatorRecoder.setSelfSelectedNodes(null);
		userOperatorRecoder.setDescendantSelectedNodes(null);

		EvolNodeUtil.recursiveIterateTreeIF(sampleResults.getRootNode(), node -> {
			TreeDrawUnit drawUnit = node.getDrawUnit();
			if (drawUnit.isNodeSelected()) {
				drawUnit.setNodeSelected(false);
			}
			if (drawUnit.isBranchSelected()) {
				drawUnit.setBranchSelected(false);
			}
		});

		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
		leftDataOperationPanel2dot0.updateTheTreeAccording2userOperations();
	}

	public void doGenderRelatedSequenceSelection(String judgeSex, JButton btnSexClear) {
		UserOperatorRecoder userOperatorRecoder = leftDataOperationPanel2dot0.getSampleParameters()
				.getUserOperatorRecoder();

		userOperatorRecoder.setSexSelectlString(judgeSex);
		if (Objects.equals(judgeSex, "MFU")) {
			btnSexClear.setEnabled(false);
			userOperatorRecoder.setHadDoneSexfilter(false);
		} else {
			btnSexClear.setEnabled(true);
			userOperatorRecoder.setHadDoneSexfilter(true);
		}
		leftDataOperationPanel2dot0.updateTheTreeAccording2userOperations();
	}

	public void doBranchLengthChangeAction(BranchLengthType branchLengthType) {
		UserOperatorRecoder userOperatorRecoder = leftDataOperationPanel2dot0.getSampleParameters()
				.getUserOperatorRecoder();

		int intType = 0;
		switch (branchLengthType) {
		case REAL_TIME:
			intType = 0;
			break;
		case MUTATION_COUNT:
			intType = 1;
			break;
		default:
			intType = 2;
			break;
		}
		userOperatorRecoder.setBranchLegthType(intType);
		leftDataOperationPanel2dot0.updateTheTreeAccording2userOperations();
	}

}
