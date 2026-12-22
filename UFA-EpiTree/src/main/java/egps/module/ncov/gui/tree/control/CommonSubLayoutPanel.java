package egps.module.ncov.gui.tree.control;

import javax.swing.JPanel;

import egps.module.ncov.SarsCov2ViewerController;

public abstract class CommonSubLayoutPanel extends JPanel {
	protected SarsCov2ViewerController controller;


    public CommonSubLayoutPanel(SarsCov2ViewerController controller) {
        this.controller = controller;
    }


    public void setController(SarsCov2ViewerController controller) {
        this.controller = controller;
    }

}
