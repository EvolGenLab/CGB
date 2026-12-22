package egps.module.ncov.gui.tree.annotation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import egps.common.gui.dialog.SwingDialog;
import egps.module.evoltree.mutation.IMutation;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.lineagetype.LineageClassify;
import egps.module.ncov.calculator.lineagetype.LineageClassifyLayer;
import egps.module.ncov.calculator.lineagetype.LineageTypeOperation;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.AnnotationsProperties4LinageType;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.SarsCov2MainFrame;

public enum LineageMarkTypeAnnotater {

	NONE(""), LS("L/S"), ABC("A/B/C"), SD614G("S-D614G");

	private String lineageName;


	/**
	 * 说明：这里预置了一些颜色！现在是四个，因为现在的需求就是四个，后面可以扩充！
	 */
	protected Color[] preDefColors = { new Color(255, 0, 0, 50), new Color(0, 0, 255, 50), new Color(0, 255, 0, 50),
			new Color(246, 205, 97, 50) };

	private LineageMarkTypeAnnotater(String lineageName) {
		this.lineageName = lineageName;
	}

	/**
	 * 
	 * @param root
	 * @param annotationsProperties ：这个参数如果是null那就是外部测试！
	 * @param markStyle
	 * @param lineageTypeOperator
	 */
	public void configurateAnnotation(SarsCov2ViewerController controller,
			AnnotationsProperties4LinageType annotationsProperties, MarkStyle markStyle,
			LineageTypeOperation lineageTypeOperator) {

		if (lineageName.isEmpty()) {
			// 就是None
			annotationsProperties.clearAllAnnotation();
		} else {
			actionsOfRealConfiguration(annotationsProperties, lineageName, controller, lineageTypeOperator, markStyle);
		}
	}

	protected void addLeafNameAnno(AnnotationsProperties4LinageType annotationsProperties, String subTypeName,
			Color col) {
		DrawPropLeafNameAnno4LinageType draPropAno = new DrawPropLeafNameAnno4LinageType(col, subTypeName);
		annotationsProperties.getLeafNameAnnos().add(draPropAno);
	}

	protected SidewardNodeAnnotation getOneSidewardNodeAnnotation(
			AnnotationsProperties4LinageType annotationsProperties, String name, Color color) {
		SidewardNodeAnnotation nodeAnno = new SidewardNodeAnnotation();
		nodeAnno.setLineStroke(new BasicStroke(8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL));
		nodeAnno.setLineColor(color);
		nodeAnno.setTextString(name);
		nodeAnno.setTextColor(Color.black);
		nodeAnno.setDrawTextHorizontal(false);
		nodeAnno.setTextFont(SarsCov2ViewerController.getGlobalFont());
		return nodeAnno;
	}

	protected SidewardNodeAnnotation getOneSidewardNodeAnnotationUseAsNode2leaf(
			AnnotationsProperties4LinageType annotationsProperties, String name, Color color) {
		SidewardNodeAnnotation nodeAnno = new SidewardNodeAnnotation();
		nodeAnno.setLineStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL));
		nodeAnno.setLineColor(color);
		nodeAnno.setTextString(name);
		nodeAnno.setTextColor(Color.black);
		nodeAnno.setDrawTextHorizontal(false);
		nodeAnno.setTextFont(SarsCov2ViewerController.getGlobalFont());
		return nodeAnno;
	}

	protected Map<Integer, String> actionsOfRealConfiguration(AnnotationsProperties4LinageType annotationsProperties,
			String lineageTypeName, SarsCov2ViewerController controller, LineageTypeOperation lineageTypeOperator,
			MarkStyle markStyle) {
		annotationsProperties.clearAllAnnotation();

		LineageClassify targetLineageClassification = getTargetLineageClassification(lineageTypeName,
				lineageTypeOperator);
		List<LineageClassifyLayer> lineageLayers = targetLineageClassification.getLineageLayers();
		int sizeOfLineageLayer = lineageLayers.size();

		Map<Integer, String> nodeID2categlory = getNodeID2categloryMap(lineageTypeName, lineageTypeOperator, controller,
				sizeOfLineageLayer);
		annotationsProperties.setNodeID2categlory(nodeID2categlory);

		HashMap<String, List<IMutation>> type2NeedMutation = targetLineageClassification
				.getType2NeedMutation(sizeOfLineageLayer);
		Set<String> lineageNames = type2NeedMutation.keySet();

		/////////////////////////////////////////////////////////////////////////////////////////////
		/**
		 * 
		 * GraphicsNode root = controller.getOriginalRootNode();
		 * 
		 * // deal with recombination if (lineageNames.size() < 2) { for (String
		 * lineageName : lineageNames) { List<Mutation> list =
		 * type2NeedMutation.get(lineageName); if (list.size() == 0) { continue; }
		 * 
		 * List<GraphicsNode> nodes =
		 * mutationOperator.findTargetInternalNode4mutations(root, list.toArray(new
		 * Mutation[1]));
		 * 
		 * int maxNumOfLeaves = 0; List<GraphicsNode> maxNumOfleavesWithoutOutgroup =
		 * null; for (GraphicsNode node : nodes) { List<GraphicsNode>
		 * leavesWithoutOutgroup =
		 * TreePropertyCalculator.getLeavesWithoutOutgroup(node); int size =
		 * leavesWithoutOutgroup.size(); if (size > maxNumOfLeaves) { maxNumOfLeaves =
		 * size; maxNumOfleavesWithoutOutgroup = leavesWithoutOutgroup; } }
		 * 
		 * nodeID2categlory.clear(); for (GraphicsNode node :
		 * maxNumOfleavesWithoutOutgroup) { nodeID2categlory.put(node.getID(),
		 * lineageTypeName); } } } else { List<GraphicsNode> leavesWithoutOutgroup =
		 * TreePropertyCalculator.getLeavesWithoutOutgroup(root);
		 * 
		 * String currentType = ""; List<GraphicsNode> nodes2complete = new
		 * ArrayList<>(); for (GraphicsNode node : leavesWithoutOutgroup) { String
		 * string = nodeID2categlory.get(node.getID()); if (string == null) {
		 * nodes2complete.add(node); } else { if (nodes2complete.size() > 0) { if
		 * (string.equals(currentType)) { nodes2complete.forEach(e -> {
		 * nodeID2categlory.put(e.getID(), string); }); }
		 * 
		 * nodes2complete.clear(); } currentType = string; } } }
		 */
		////////////////////////////////////////////////////////////////////////

		// Deal with marker
		switch (markStyle) {
		case INternalNodeInsitu:
			annotationsProperties.setShowInsituAnno(true);
			break;
		case LeafNameAnno:
			int index = 0;

			for (String string : lineageNames) {
				addLeafNameAnno(annotationsProperties, string, preDefColors[index]);

				index++;
			}

			break;
		case SidewardCladeAnno:
			annotationsProperties.setShowSidewardAnno(true);
			Map<String, SidewardNodeAnnotation> categlory2SidewardNodeAnnotation = new HashMap<>();
			index = 0;
			for (String string : lineageNames) {
				SidewardNodeAnnotation singleAnnotation = getOneSidewardNodeAnnotation(annotationsProperties, string,
						preDefColors[index]);
				categlory2SidewardNodeAnnotation.put(string, singleAnnotation);
				index++;
			}
			annotationsProperties.setCateglory2SidewardNodeAnnotation(categlory2SidewardNodeAnnotation);
			break;
		case InternalNode2leaf:
			annotationsProperties.setShowInternalNode2leafAnno(true);
			categlory2SidewardNodeAnnotation = new HashMap<>();
			index = 0;
			for (String string : lineageNames) {
				SidewardNodeAnnotation singleAnnotation = getOneSidewardNodeAnnotationUseAsNode2leaf(
						annotationsProperties, string, preDefColors[index]);
				categlory2SidewardNodeAnnotation.put(string, singleAnnotation);
				index++;
			}
			annotationsProperties.setCateglory2SidewardNodeAnnotation(categlory2SidewardNodeAnnotation);
			break;
		default:
			break;
		}

		return nodeID2categlory;
	}

	/**
	 * 该方法可以获得叶子节点ID对应的谱系分类类型的Map
	 * 
	 * @param lineageTypeName
	 * @param lineageTypeOperator
	 * @param controller
	 * @param sizeOfLineageLayer
	 * @return
	 */
	private Map<Integer, String> getNodeID2categloryMap(String lineageTypeName,
			LineageTypeOperation lineageTypeOperator, SarsCov2ViewerController controller, int sizeOfLineageLayer) {

		Map<Integer, String> nodeID2categlory = new HashMap<Integer, String>(16384);
		GraphicsNode root = controller.getOriginalRootNode();
		Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
				.getNodeID2ListOfStateAfterMutations();

		List<GraphicsNode> totalLeavesWithoutOutgroup = TreePropertyCalculator.getLeavesWithoutOutgroup(root);
		
		//System.out.println("Total leaves is : "+totalLeavesWithoutOutgroup.size());
		for (GraphicsNode graphicsNode : totalLeavesWithoutOutgroup) {

			List<StateAfterMutation> list = nodeID2ListOfStateAfterMutations.get(graphicsNode.getCGBIDInstance());
			
			//System.out.println(graphicsNode.getSerialNumber() + "\t"+ list);
			Optional<String> type = lineageTypeOperator.judgeLeaveLineage(list, lineageTypeName, sizeOfLineageLayer);
			if (type.isPresent()) {
				nodeID2categlory.put(graphicsNode.getID(), type.get());
			}
		}
		if (nodeID2categlory.size() == 0) {
			String message = "Error not found " + lineageTypeName + " leaf nodes!";
			SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(), "Selection Error", message);
			throw new IllegalArgumentException(message);
		}
		return nodeID2categlory;
	}

	/**
	 * 该方法可以获得目前选中的谱系分类方案，返回对应的LineageClassify对象
	 * 
	 * @param lineageTypeName
	 * @param lineageTypeOperator
	 * @return
	 */
	private LineageClassify getTargetLineageClassification(String lineageTypeName,
			LineageTypeOperation lineageTypeOperator) {
		LineageClassify targetLineageClassification = null;
		for (LineageClassify ele : lineageTypeOperator.getLineages()) {
			if (lineageTypeName.equals(ele.getLineageName())) {
				targetLineageClassification = ele;
				break;
			}
		}
		if (targetLineageClassification == null) {
			throw new InternalError("Not find lineage type categlory!");
		}
		return targetLineageClassification;
	}

}
