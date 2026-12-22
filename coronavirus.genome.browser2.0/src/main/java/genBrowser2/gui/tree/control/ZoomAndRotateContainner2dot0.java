package genBrowser2.gui.tree.control;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.control.ZoomAndRotateContainner;

public class ZoomAndRotateContainner2dot0 extends ZoomAndRotateContainner {
	private static final long serialVersionUID = -1490126794356403435L;

	public ZoomAndRotateContainner2dot0(SarsCov2ViewerController controller) {
		super(controller);
	}
	
	
	@Override
	protected void action4checkBoxShowOutgroup(SarsCov2ViewerController controller, boolean checkBoxSelected) {
		throw new UnsupportedOperationException();
	}
	
	@Override
	protected boolean shouldAddShowOutgroupCheckBox() {
		return false;
	}

}
