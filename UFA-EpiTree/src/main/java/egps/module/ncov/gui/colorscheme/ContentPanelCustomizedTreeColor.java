package egps.module.ncov.gui.colorscheme;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.util.gui.AbstractContentPanelCustomized;
import egps.module.ncov.util.render.CustomizedRender;

public class ContentPanelCustomizedTreeColor extends AbstractContentPanelCustomized {

    public ContentPanelCustomizedTreeColor(SarsCov2ViewerController controller, String context, Runnable callBack) {
        super(controller, context, callBack);
    }

    @Override
    public void executeRenderProcess() {
        String text = textArea.getText();
        CustomizedRender render = new CustomizedRender(text, controller);
        render.renderNodes(controller.getTreeLayoutProperties().getRoot());
        controller.refreshPhylogeneticTree();
        callBack.run();
    }
}

