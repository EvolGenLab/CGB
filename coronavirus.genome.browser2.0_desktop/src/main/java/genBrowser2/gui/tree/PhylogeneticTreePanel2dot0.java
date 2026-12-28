package genBrowser2.gui.tree;

import java.util.HashMap;
import java.util.Map;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.enums.TreeLayout;
import egps.module.ncov.gui.tree.PhylogeneticTreePanel;
import egps.module.ncov.gui.tree.layout.BaseLayout;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.AnnotationsProperties;
import egps.module.ncov.model.tree.AnnotationsProperties4LinageType;
import egps.module.ncov.model.tree.CollapseProperty;
import egps.module.ncov.model.tree.GraphicsNode;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;

/**
 * This class is the "Phylogenetic Tree" tab.
 */
@SuppressWarnings("serial")
public class PhylogeneticTreePanel2dot0 extends PhylogeneticTreePanel {

	/**
	 * 用户操作记录
	 */
	SampleParameters sampleParameters;
	/**
	 * 服务端返回的抽样结果，包括了年龄范围和时间范围信息。
	 */
	SampleResults sampleResults;

	Map<CGBID, CollapseProperty> collapsePropertyMaps;

	/**
	 * branchLabel的相关参数
	 */
	boolean showBrachLabel = false;
	int branchLabelIndex = 0;
	boolean showHighlightBackMuts = false;

	public PhylogeneticTreePanel2dot0(SarsCov2ViewerController controller, GraphicsNode node,
			AnnotationsProperties4LinageType linageTypeAnnotationsProperties,
			AnnotationsProperties mainAnnotationsProperties, SampleParameters sampleParameters,
			SampleResults sampleResults) {

		super(controller, node, linageTypeAnnotationsProperties, mainAnnotationsProperties);
		this.sampleParameters = sampleParameters;
		this.sampleResults = sampleResults;

	}

	@Override
	protected void initializeTreeListener() {
		treeListener = new TreeListener4CGB2dot0(controller, rootNode, this);
		leftPaintingPanel.addMouseMotionListener(treeListener);
		leftPaintingPanel.addMouseListener(treeListener);
		leftPaintingPanel.addMouseWheelListener(treeListener);
		leftPaintingPanel.addKeyListener(treeListener);
	}

	public boolean isShowBrachLabel() {
		return showBrachLabel;
	}

	public void setShowBrachLabel(boolean showBrachLabel) {
		this.showBrachLabel = showBrachLabel;
	}

	public int getBranchLabelIndex() {
		return branchLabelIndex;
	}

	public void setBranchLabelIndex(int branchLabelIndex) {
		this.branchLabelIndex = branchLabelIndex;
	}

	public boolean isShowHighlightBackMuts() {
		return showHighlightBackMuts;
	}

	public void setShowHighlightBackMuts(boolean showHighlightBackMuts) {
		this.showHighlightBackMuts = showHighlightBackMuts;
	}

	public SampleParameters getSampleParameters() {
		return sampleParameters;
	}

	public SampleResults getSampleResults() {
		return sampleResults;
	}

	public void setSampleResults(SampleResults sampleResults) {
		this.sampleResults = sampleResults;
	}

	public Map<CGBID, CollapseProperty> getCollapseProperty() {
		if (collapsePropertyMaps == null) {
			collapsePropertyMaps = new HashMap<>();
		}
		return collapsePropertyMaps;
	}

	private void initializeCurrentLayout() {
		if (currLayout == null) {

			RectPhyloLayout4CGB2dot0 rectPhyloLayout4CGB2dot0 = new RectPhyloLayout4CGB2dot0(controller, rootNode,
					this);

			rectPhyloLayout4CGB2dot0.setBranchLengthType(sampleParameters.getBranchLengthType());
			rectPhyloLayout4CGB2dot0.setDateInterval(sampleResults.getDateMin(), sampleResults.getDateMax());

			currLayout = rectPhyloLayout4CGB2dot0;

		}
	}

	@Override
	protected BaseLayout obtainRightLayout(TreeLayout layout) {
		boolean ifScaleBarenable = true;
		initializeCurrentLayout();
		controller.getLeftOparetionPanel().enableScaleBarStates(ifScaleBarenable);
		return currLayout;
	}

	public int getRootNodeSize() {
		// 这里的根节点有可能是添加了外群的
		GraphicsNode rootNode2 = sampleResults.getRootNode();
		GraphicsNode[] childrenArray = EvolNodeUtil.getChildrenArray(rootNode2);
		int numOfLeavesWithoutOutgroup = 0;
		for (GraphicsNode graphicsNode : childrenArray) {
			numOfLeavesWithoutOutgroup += graphicsNode.getSize();
		}
		return numOfLeavesWithoutOutgroup;
	}

}
