package egps.module.ncov.calculator.tree;

import egps.module.ncov.model.tree.GraphicsNode;

public class FilterV2 {
	public FilterV2() {

	}

	// 迭代设置叶子节点的父节点的filter标志
	public void setparentfilter(GraphicsNode child) {
		if (child.getParentCount() != 0) {
			GraphicsNode parent = (GraphicsNode) child.getParent();
			parent.setDoubleVariable(1);

			setparentfilter(parent);

		}
	}
	

	public GraphicsNode buildfilterTree(GraphicsNode parent) {
		int count = parent.getChildCount();
		// 要倒着移除，因为正着移除会导致index不对
		for (int i = count - 1; i >= 0; i--) {
			if (parent.getChildAt(i) != null) {
				if (((GraphicsNode) parent.getChildAt(i)).getDoubleVariable() == -1) {
					parent.removeChild(i);
				} else {
					buildfilterTree((GraphicsNode) parent.getChildAt(i));
				}
			}
		}
		return parent;
	}

}
