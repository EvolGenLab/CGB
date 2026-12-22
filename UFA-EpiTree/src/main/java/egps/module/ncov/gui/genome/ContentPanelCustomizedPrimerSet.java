package egps.module.ncov.gui.genome;

import java.util.Arrays;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.CalculatorPrimers;
import egps.module.ncov.io.ReaderPrimer;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimerSet;
import egps.module.ncov.util.gui.AbstractContentPanelCustomized;

/**
 * 自定义引物 可以输入一个文件或者编辑文本框进行更换绘制引物的数据
 *
 * @Author: mhl
 * @Date Created on: 2020-07-24 14:45
 */
public class ContentPanelCustomizedPrimerSet extends AbstractContentPanelCustomized {

	public ContentPanelCustomizedPrimerSet(SarsCov2ViewerController controller, String context) {
		super(controller, context);
	}

	@Override
	public void executeRenderProcess() {
		String text = textArea.getText();
		Ncov2019GenomePrimers genomePrimers = controller.getNcov2019GenomeMain().getGenomePrimers();
		CalculatorPrimers calculatorPrimers = genomePrimers.getCalculatorPrimers();
		
		
		String[] split = text.split("\n");

		ReaderPrimer readerPrimer = new ReaderPrimer();
		Ncov2019GenomePaintPrimerSet primerSet = readerPrimer
				.generateNcov2019GenomePaintPrimerSet(controller.getDataModel(), Arrays.asList(split));
		calculatorPrimers.setGenomePrimerSet(primerSet);
		controller.getDrawProperties().setReCalculator(true);
		controller.refreshViewGenomeBrowser();
		// callBack.run();
	}
}
