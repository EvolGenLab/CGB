package genBrowser2.gui.tree.control;

import java.awt.Color;
import java.awt.Font;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.swing.JColorChooser;

import egps.common.gui.dialog.SwingDialog;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;
import egps.module.ncov.util.JFontChooser;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.gui.main.NeededResource4CGB2dot0;
import genBrowser2.gui.tree.PhylogeneticTreePanel2dot0;

public class LeftTreeOparetionAction {

	private SarsCov2ViewerController controller;

	public LeftTreeOparetionAction(SarsCov2ViewerController controller) {
		this.controller = controller;
	}

	public void changeColorForSelectedNodesInTreePanel() {
		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();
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

			controller.refreshPhylogeneticTree();
		} else {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Operation error",
					"You need to select at least one node in phylogenetic tree!");
		}

	}

	public void changeFont() {
		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();

		if (!treeLayoutProperties.isShowBranchLabel() && !treeLayoutProperties.isShowLeaveLabel()) {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Operation error",
					"You need to show branch label or leaf label first!");
			return;
		}

		Font initialFont = treeLayoutProperties.getGlobalFont();
		String[] size = new String[] { "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "14", "16", "18",
				"20" };
		JFontChooser jFontChooser = new JFontChooser(initialFont, size);
		int showDialog = jFontChooser.showDialog(SarsCov2MainFrame.getInstance());

		if (showDialog == JFontChooser.OK_OPTION) {
			Font font = jFontChooser.getSelectedFont();
			treeLayoutProperties.setGlobalFont(font);

			boolean showLeaveLabel = treeLayoutProperties.isShowLeaveLabel();
			if (showLeaveLabel) {
				controller.showLeaveLabel(showLeaveLabel);
			}
			controller.refreshPhylogeneticTree();
		}
	}

	public boolean showLeafLabel(boolean selected) {

		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();
		PhylogeneticTreePanel2dot0 selectedPhylogeneticTreePanel = (PhylogeneticTreePanel2dot0) controller
				.getSelectedPhylogeneticTreePanel();

		GraphicsNode rootNode = selectedPhylogeneticTreePanel.getSampleResults().getRootNode();

		if (selectedPhylogeneticTreePanel
				.getRootNodeSize() > NeededResource4CGB2dot0.MINIMAL_NUMBER_OF_SHOW_NAME_AND_BRANCH) {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Error",
					"There are more than 1,000 leaves in this (sub)tree.\nIt may not be meaningful to require all the leaf labels.");

			return false;
		}

		treeLayoutProperties.setShowLeaveLabel(selected);

		if (NeededResource4CGB2dot0.isImportDataFromWeb && selected) {
			String cgbid = selectedPhylogeneticTreePanel.getSampleParameters().CGBID;
			try {
				List<String> clusterOfNodeInformation = NeededResource4CGB2dot0.getClusterOfNodeInformation(cgbid);

				Iterator<String> iterator = clusterOfNodeInformation.iterator();
				iterator.next();

				Map<Integer, String> cgbidString2nameMap = new HashMap<>();

				final int CGBID_INDEX = 2;
				final int ACCESSION_NAME_INDEX = 1;

				while (iterator.hasNext()) {
					String next = iterator.next();
					String[] splits = next.split("\t", -1);

					CGBID build = CGBID.build(splits[CGBID_INDEX]);
					cgbidString2nameMap.put(build.getFirstID(), splits[ACCESSION_NAME_INDEX]);
				}

				EvolNodeUtil.recursiveIterateTreeIF(rootNode, node -> {
					if (node.getChildCount() == 0) {
						String string = cgbidString2nameMap.get(node.getCgbIDFirst());
						if (string != null) {
							node.setAccessionNumber(string);
						}

					}
				});

			} catch (Exception e) {
				e.printStackTrace();
				SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Error", e.getMessage());
				return false;
			}
		}

		selectedPhylogeneticTreePanel.setShowLeafLabel(selected);
		controller.reCalculateTreeLayoutAndRefreshViewPort();
		return true;

	}

	public void showBranchLabel(boolean isSelect, boolean highlightBacMuts, int labelIndex) {

		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();
		PhylogeneticTreePanel2dot0 selectedPhylogeneticTreePanel = (PhylogeneticTreePanel2dot0) controller
				.getSelectedPhylogeneticTreePanel();

		GraphicsNode rootNode = selectedPhylogeneticTreePanel.getSampleResults().getRootNode();

		if (selectedPhylogeneticTreePanel
				.getRootNodeSize() > NeededResource4CGB2dot0.MINIMAL_NUMBER_OF_SHOW_NAME_AND_BRANCH) {
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Error",
					"There are more than 1,000 leaves in this (sub)tree.\nIt may not be meaningful to require all the branch labels.");
			treeLayoutProperties.setShowBranchLabel(isSelect, highlightBacMuts, labelIndex);
			selectedPhylogeneticTreePanel.updatePhylogeneticTreePanel();

			return;
		}

		List<IMutation4Rec> mutations = rootNode.getMutations();
		if (NeededResource4CGB2dot0.isImportDataFromWeb && isSelect && mutations == null) {
			String cgbid = selectedPhylogeneticTreePanel.getSampleParameters().CGBID;
			try {
				List<String> clusterOfNodeInformation = NeededResource4CGB2dot0.getNodeMutationInformation(cgbid);

				Iterator<String> iterator = clusterOfNodeInformation.iterator();

				Map<CGBID, String> cgbid2mutStringMap = new HashMap<>();

				final int CGBID_INDEX = 0;
				final int MUTATION_STRING_INDEX = 1;

				while (iterator.hasNext()) {
					String next = iterator.next();
					String[] splits = next.split("\t", -1);

					CGBID build = CGBID.build(splits[CGBID_INDEX]);
					cgbid2mutStringMap.put(build, splits[MUTATION_STRING_INDEX]);
				}

				EvolNodeUtil.recursiveIterateTreeIF(rootNode, node -> {
					String string = cgbid2mutStringMap.get(node.getCGBIDInstance());
					if (string != null) {
						List<IMutation4Rec> muts = MutationOperator.parseMutationFromCommaSplitString(string);
						node.setMutations(muts);
					}

				});

			} catch (Exception e) {
				e.printStackTrace();
				SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Error", e.getMessage());
				return;
			}
		}

		treeLayoutProperties.setShowBranchLabel(isSelect, highlightBacMuts, labelIndex);
		selectedPhylogeneticTreePanel.updatePhylogeneticTreePanel();
	}

}
