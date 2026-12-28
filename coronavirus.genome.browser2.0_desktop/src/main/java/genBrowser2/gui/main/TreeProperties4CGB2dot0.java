package genBrowser2.gui.main;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.logging.Level;

import org.apache.commons.lang3.tuple.Pair;

import egps.common.util.EGPSUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.tree.CollapseProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.tree.OutgroupOperator;

public class TreeProperties4CGB2dot0 extends TreeLayoutProperties {

	public TreeProperties4CGB2dot0(SarsCov2ViewerController controller, GraphicsNode roots) throws Exception {
		super(controller);

		this.leavesNodes = new ArrayList<GraphicsNode>();
		this.collapseProportyMaps = new HashMap<Integer, CollapseProperty>(8);

		global.log(Level.CONFIG, "Start to initializeOutgroupInformation(), memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		Pair<GraphicsNode, String> initializeOutgroupInformation = OutgroupOperator
				.initializeOutgroupInformation(roots);
		currentRoot = initializeOutgroupInformation.getLeft();
		String str = initializeOutgroupInformation.getRight();
		this.outgroupProperty = str;
		this.earliestDateString = currentRoot.getLocalDate();

		controller.setBranchLengthTimeWorkCode(currentRoot);
		currentRoot = OutgroupOperator.dealWithOutgroup(true, outgroupProperty, currentRoot);

		leavesNodes.clear();
		recursive2initializeParameters(currentRoot);

		// 这里不需要计算每个节点对应的序列状态。

		global.log(Level.CONFIG, "Start to setOriginalRoot(), memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());
		controller.setOriginalRoot(currentRoot);
		global.log(Level.CONFIG, "Finish to setOriginalRoot(), memory: {0}", EGPSUtil.getAlreadyUsedJVMMemory());

		controller.setEarliestAndLatestDatesTwoTuple(earliestDateString, getLeavesMarginDate().getLatestDate());

	}

	/**
	 * 
	 * <p>
	 * Title: initializeRoot
	 * </p>
	 * <p>
	 * Description: CGB2.0重写了这个方法，因为网络获取的数据，在读入时赋值了size,
	 * 不需要再使用EvolNodeUtil.initializeSize(currentRoot);
	 * </p>
	 * 
	 * @see egps.module.ncov.model.tree.TreeLayoutProperties#initializeRoot()
	 *
	 */
	@Override
	public void initializeRoot() {
		leavesNodes.clear();

		if (node2numOfLeavesMap != null) {
			node2numOfLeavesMap.clear();
		}
		if (!NeededResource4CGB2dot0.isImportDataFromWeb) {
			EvolNodeUtil.initializeSize(currentRoot);
		}

		recursive2initializeParameters(currentRoot);

	}

}
