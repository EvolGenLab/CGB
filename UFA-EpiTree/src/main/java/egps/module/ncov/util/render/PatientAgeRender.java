package egps.module.ncov.util.render;

import java.awt.Color;

import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.entity.AgesEntity;
import egps.module.ncov.model.tree.GraphicsNode;

public class PatientAgeRender implements ColorRander{
	
	AgesEntity agesEntity ;
	
	public PatientAgeRender(AgesEntity agesEntity) {
		this.agesEntity = agesEntity;
	}


	@Override
	public void renderNodes(GraphicsNode rootNode) {
		TreeOperationUtil.recursiveIterateTreeIF(rootNode, node ->{
			//Only render the leaf
			if (node.getChildCount() == 0) {
				double age = node.getAge();
				node.getDrawUnit().setLineColor(agesEntity.invokeTheColorProperty(age));
			}else {
				node.getDrawUnit().setLineColor(Color.lightGray);
			}
		});
		
	}

}
