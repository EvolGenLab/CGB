package egps.module.ncov.gui.genome;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.CalculatorElementStructure;
import egps.module.ncov.io.ReaderDoMain;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElementModelItem;
import egps.module.ncov.util.gui.AbstractContentPanelCustomized;

public class ContentPanelCustomizedKeyDomains extends AbstractContentPanelCustomized {

	public ContentPanelCustomizedKeyDomains(SarsCov2ViewerController controller, String context) {
		super(controller, context);
	}

	@Override
	public void executeRenderProcess() throws Exception {
		String text = textArea.getText();
		ElementStructure elementStructure = controller.getNcov2019GenomeMain().getElementStructure();
		CalculatorElementStructure calculatorElementStructure = elementStructure.getCalculatorElementStructure();
		ReaderDoMain readerDoMain = new ReaderDoMain();
		Ncov2019GenomePaintElementModelItem ncov2019GenomePaintElementModelItem = readerDoMain
				.generateNcov2019GenomeElementModels(text);
		calculatorElementStructure.setGenomeElementModelItems(ncov2019GenomePaintElementModelItem);
		controller.refreshViewGenomeBrowser();
		controller.getDrawProperties().setReCalculator(true);
		// callBack.run();
	}
}
