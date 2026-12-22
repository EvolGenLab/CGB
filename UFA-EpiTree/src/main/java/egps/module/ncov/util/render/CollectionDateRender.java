package egps.module.ncov.util.render;

import java.awt.Color;
import java.time.LocalDate;

import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.entity.DatesEntity;
import egps.module.ncov.model.tree.GraphicsNode;

public class CollectionDateRender implements ColorRander {

	DatesEntity datesEntity;

	public CollectionDateRender(DatesEntity datesEntity) {
		this.datesEntity = datesEntity;
	}

	@Override
	public void renderNodes(GraphicsNode rootNode) {
		
		datesEntity.prepare4assignColors();
		TreeOperationUtil.recursiveIterateTreeIF(rootNode, node -> {
			
			Color cc = getColorFromDateString(node.getLocalDate());
			node.getDrawUnit().setLineColor(cc);
		});

	}

	private Color getColorFromDateString(LocalDate date) {
		if (date == null ) {
			return Color.lightGray;
		}

		
		return datesEntity.invokeTheColorProperty(date);
	}

}
