package genBrowser2.gui.filter;

import java.io.IOException;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.util.gui.AbstractContentPanelCustomized;
import genBrowser2.server.getsampletree.SampleParameters;

public class UserOperatorSetPanel extends AbstractContentPanelCustomized {

	SampleParameters sampleParameters;
	UserOperatorInputDataModel userOperatorInputDataModel = new UserOperatorInputDataModel();

	public UserOperatorSetPanel(SarsCov2ViewerController controller, String context,
			SampleParameters sampleParameters) {
		super(controller, context);
		this.sampleParameters = sampleParameters;
	}

	@Override
	public void executeRenderProcess() {
		String text = textArea.getText();
		String[] array = text.split("\n");

		try {
			userOperatorInputDataModel.configInputDataFromStringArray(sampleParameters, array);

			LeftDataOperationPanel2dot0 leftDataOperationPanel = (LeftDataOperationPanel2dot0) controller
					.getLeftControlPanelContainner().getLeftDataOperationPanel();

			leftDataOperationPanel.refreshAllPanels();
			leftDataOperationPanel.updateTheTreeAccording2userOperations();
		} catch (IOException e) {
			e.printStackTrace();
		}

	}
}
