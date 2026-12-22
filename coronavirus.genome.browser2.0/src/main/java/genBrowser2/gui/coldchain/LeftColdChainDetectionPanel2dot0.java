package genBrowser2.gui.coldchain;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import egps.common.gui.dialog.SwingDialog;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.LeftSelectionPanel;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.valuable.CGBNodeUtil;
import genBrowser2.gui.filter.LeftDataOperationPanel2dot0;
import genBrowser2.gui.main.GenBrowser2ContentPanel;
import genBrowser2.gui.main.NeededResource4CGB2dot0;
import genBrowser2.gui.tree.PhylogeneticTreePanel2dot0;
import genBrowser2.gui.tree.RectPhyloLayout4CGB2dot0;
import genBrowser2.server.coldchain.ColdChainDetectionResults;
import genBrowser2.server.coldchain.ColdChainRecords;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;

public class LeftColdChainDetectionPanel2dot0 extends LeftSelectionPanel {
	SampleParameters sampleParameters;
	LeftDataOperationPanel2dot0 leftDataOperationPanel2dot0;

	/**
	 * Create the panel.
	 * 
	 * @param controller
	 */
	public LeftColdChainDetectionPanel2dot0(SarsCov2ViewerController controller) {
		super(controller);
		leftDataOperationPanel2dot0 = (LeftDataOperationPanel2dot0) controller.getLeftControlPanelContainner()
				.getLeftDataOperationPanel();
		sampleParameters = leftDataOperationPanel2dot0.getSampleParameters();

	}

	@Override
	protected void actions4ClearNonMutatedPathButton(SarsCov2ViewerController controller) {
		delegateTheAction2threadPool(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			controller.recoverAllGraphicsEffects();
			leftDataOperationPanel2dot0.getLeftDataOperationAction().doClearMarkersAction(
					leftDataOperationPanel2dot0.getSampleParameters(), leftDataOperationPanel2dot0.getSampleResults());
			SarsCov2MainFrame.getInstance().glassPaneStop();
		});

	}

	@Override
	protected void actions4highlightNonMutatedNodesButton(SarsCov2ViewerController controller) {
		delegateTheAction2threadPool(() -> {
			SarsCov2MainFrame.getInstance().glassPaneStart();
			String trim = textField4highlight.getText().trim();

			try {
				ColdChainDetectionResults coldChainDetectionResults = NeededResource4CGB2dot0
						.coldChainDetection(sampleParameters, trim);

				// 更新树
				SampleResults sampleResults = coldChainDetectionResults.getSampleResults();
				GenBrowser2ContentPanel main = (GenBrowser2ContentPanel) controller.getMain();
				main.initializeSampleResultProperties(sampleResults, sampleParameters);

				PhylogeneticTreePanel2dot0 currentPhylogeneticTreePanel = leftDataOperationPanel2dot0
						.getCurrentPhylogeneticTreePanel();
				currentPhylogeneticTreePanel.resetNewRoot(sampleResults.getRootNode());
				RectPhyloLayout4CGB2dot0 currLayout = (RectPhyloLayout4CGB2dot0) currentPhylogeneticTreePanel
						.getCurrLayout();
				currLayout.setDateInterval(sampleResults.getDateMin(), sampleResults.getDateMax());
				// yudalang: 这个属性需要及时地输入进去。
				currLayout.setBranchLengthType(sampleParameters.getBranchLengthType());
				currentPhylogeneticTreePanel.updatePhylogeneticTreePanel();
				currentPhylogeneticTreePanel.setSampleResults(sampleResults);

				List<ColdChainRecords> chainRecords = coldChainDetectionResults.getCGBID4ResultsNode();
				GraphicsNode root = leftDataOperationPanel2dot0.getCurrentPhylogeneticTreePanel().getRootNode();
				for (ColdChainRecords r : chainRecords) {
					highLightNoMutatedPath(r, root);

				}
				controller.refreshPhylogeneticTree();
				SarsCov2MainFrame.getInstance().glassPaneStop();
			} catch (Exception e) {

				e.printStackTrace();
			}
		});

	}

	private void highLightNoMutatedPath(ColdChainRecords record, Node4BasicNCov19 root) {
		List<String> notFoundTarget = new ArrayList<String>();
		String startNode = record.getCGBID();
		Optional<Node4BasicNCov19> pickOneNode = CGBNodeUtil.pickOneNode(root, startNode);
		GraphicsNode target;
		if (pickOneNode.isPresent()) {
			target = (GraphicsNode) pickOneNode.get();
			target.getDrawUnit().setNodeSelected(true);
			target.getDrawUnit().setLineColor(Color.blue);
		} else {
			notFoundTarget.add(startNode);
		}

		List<String> noMutatedPath = record.getNoMutatePathList();

		for (String node : noMutatedPath) {
			pickOneNode = CGBNodeUtil.pickOneNode(root, node);
			if (pickOneNode.isPresent()) {
				target = (GraphicsNode) pickOneNode.get();
				target.getDrawUnit().setNodeSelected(true);
				target.getDrawUnit().setLineColor(Color.blue);
			} else {
				notFoundTarget.add(node);
			}
		}

		// coldChainDetection内部设置的setSelfSelectedNodes是在后端进行的，需要将前端的参数也设置上
		String[] orignalSelfSelectedNode = sampleParameters.getUserOperatorRecoder().getSelfSelectedNodes();

		String[] selfSelectedNodesPlusTracingTarget;
		int orignalSelfSelectedNodeArrayLength = 0;
		if (orignalSelfSelectedNode != null) {
			orignalSelfSelectedNodeArrayLength = orignalSelfSelectedNode.length;
			selfSelectedNodesPlusTracingTarget = new String[orignalSelfSelectedNodeArrayLength + noMutatedPath.size()
					+ 1];
		} else {
			selfSelectedNodesPlusTracingTarget = new String[noMutatedPath.size() + 1];
		}
		for (int i = 0; i < orignalSelfSelectedNodeArrayLength; i++) {
			selfSelectedNodesPlusTracingTarget[i] = orignalSelfSelectedNode[i];
		}
		for (int i = 0; i < noMutatedPath.size(); i++) {
			selfSelectedNodesPlusTracingTarget[orignalSelfSelectedNodeArrayLength + i] = noMutatedPath.get(i);
		}

		selfSelectedNodesPlusTracingTarget[orignalSelfSelectedNodeArrayLength + noMutatedPath.size()] = startNode;
		if (!notFoundTarget.isEmpty()) {
			showNotFoundTargetDialog(notFoundTarget);
		}

		// 要记得重新设置一下，因为重新new了数组，不是引用
		sampleParameters.getUserOperatorRecoder().setSelfSelectedNodes(selfSelectedNodesPlusTracingTarget);

		// 刷新控制面板
		leftDataOperationPanel2dot0.refreshMarkFilterPanelAndCurrentStatePanel();
	}

	private void showNotFoundTargetDialog(List<String> notFoundTarget) {
		StringBuilder s = new StringBuilder();
		s.append("<html><body>").append("Somethine error happen.");
		s.append("Node");

		for (String id : notFoundTarget) {
			s.append(id.toString()).append(",");
		}
		s.deleteCharAt(s.length() - 1);
		s.append(" not in this tree.").append(" <br> ").append("Please tell the developers.");
		SwingDialog.showInforMSGDialog(SarsCov2MainFrame.getInstance(), "Warning", s.toString());
	}

}
