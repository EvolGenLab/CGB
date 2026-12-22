package egps.module.ncov.util.render;

import java.awt.Color;

import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.entity.GenderColorEntity;
import egps.module.ncov.model.entity.GendersColorEntity;
import egps.module.ncov.model.tree.GraphicsNode;

public class GenderRender implements ColorRander{
	
	GendersColorEntity gendersColorEntity;
	
	public GenderRender(GendersColorEntity gendersColorEntity) {
		this.gendersColorEntity = gendersColorEntity;
	}

	@Override
	public void renderNodes(GraphicsNode rootNode) {
		GenderColorEntity femaleEntity = gendersColorEntity.getFemaleEntity();
		GenderColorEntity maleEntity = gendersColorEntity.getMaleEntity();
		GenderColorEntity unknowEntity = gendersColorEntity.getUnknowEntity();
		
		Color femaleColor = gendersColorEntity.getCurrentColor(femaleEntity);
		Color maleColor = gendersColorEntity.getCurrentColor(maleEntity);
		Color unknowColor = gendersColorEntity.getCurrentColor(unknowEntity);
		
		TreeOperationUtil.recursiveIterateTreeIF(rootNode, node ->{
			char sexual = node.getSexual();
			
			if (sexual == 'F') {
				node.getDrawUnit().setLineColor(femaleColor);
			}else if (sexual == 'M') {
				node.getDrawUnit().setLineColor(maleColor);
			}else {
				node.getDrawUnit().setLineColor(unknowColor);
			}
		});
		
		
	}

}
