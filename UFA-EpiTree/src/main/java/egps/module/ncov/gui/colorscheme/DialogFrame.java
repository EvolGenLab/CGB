package egps.module.ncov.gui.colorscheme;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;

import egps.common.gui.dialog.SwingDialog;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.CalculatorElementStructure;
import egps.module.ncov.calculator.CalculatorPrimers;
import egps.module.ncov.gui.filter.FilterCountryPanel2;
import egps.module.ncov.gui.filter.FilterState;
import egps.module.ncov.gui.genome.ContentPanelCustomizedKeyDomains;
import egps.module.ncov.gui.genome.ContentPanelCustomizedPrimerSet;
import egps.module.ncov.gui.genome.ElementStructure;
import egps.module.ncov.gui.genome.Ncov2019GenomePrimers;
import egps.module.ncov.model.entity.AgesEntity;
import egps.module.ncov.model.entity.CountriesByContinent;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.entity.DatesEntity;
import egps.module.ncov.model.entity.GendersColorEntity;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElement;
import egps.module.ncov.model.genome.Ncov2019GenomePaintElementModelItem;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimerSet;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimers;
import egps.module.ncov.util.JColorChooser4Node;
import egps.module.ncov.util.render.CustomizedRenderUtil;
import egps.plugin.unified.SarsCov2MainFrame;
/**
 * 一个自定义dialog的类，汇集了各个地方用到的自定义的dialog
 */
public class DialogFrame extends JDialog {

    public DialogFrame(BaseContentPanel contentPanel) {

        super(SarsCov2MainFrame.getInstance(), true);

        getContentPane().setLayout(new BorderLayout());

        getContentPane().add(contentPanel, BorderLayout.CENTER);

        Font globalFont = SarsCov2ViewerController.getGlobalFont();

        JPanel buttonPane = new JPanel();

        buttonPane.setLayout(new FlowLayout(FlowLayout.RIGHT));
        getContentPane().add(buttonPane, BorderLayout.SOUTH);


        JButton okButton = new JButton("OK");
        okButton.addActionListener(e -> {
        	try {
        		contentPanel.executeRenderProcess();
        		this.dispose();
			} catch (Exception e2) {
				e2.printStackTrace();
				SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(),"Running error","Some thing wrong with your input!");
			}
            
        });


        okButton.setFont(globalFont);
        buttonPane.add(okButton);
        getRootPane().setDefaultButton(okButton);

        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> {
            this.dispose();
        });
        cancelButton.setFont(globalFont);
        buttonPane.add(cancelButton);

    }

    public static DialogFrame obetainGenderDialog(SarsCov2ViewerController controller) {
        GendersColorEntity gendersColorEntity = new GendersColorEntity();
        gendersColorEntity.obatainGendersColorEntity(controller);

        ContentPanelGender genderContentPanel = new ContentPanelGender(gendersColorEntity, controller);
        DialogFrame dialogFrame = new DialogFrame(genderContentPanel);
        dialogFrame.setTitle("Gender renderer");
        dialogFrame.setSize(300, 300);

        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());

        return dialogFrame;
    }

    public static DialogFrame obetainCountryDialog(SarsCov2ViewerController controller, Map<String, Integer> totalCountry2numMap) {
        CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
        CountriesByContinent countriesByContinent = countryJsonOperator.getCountriesByContinent();

        ContentPanelCountry contentPanel = new ContentPanelCountry(totalCountry2numMap,countriesByContinent, controller);
        DialogFrame dialogFrame = new DialogFrame(contentPanel);
        dialogFrame.setTitle("Countries&regions renderer");
        dialogFrame.setSize(800, 700);

        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());

        return dialogFrame;
    }

    public static DialogFrame obetainAgeDialog(SarsCov2ViewerController controller) {
        AgesEntity agesEntity = new AgesEntity();
        ContentPanelAge contentPanel = new ContentPanelAge(agesEntity, controller);
        DialogFrame dialogFrame = new DialogFrame(contentPanel);
        dialogFrame.setTitle("Age renderer");
        dialogFrame.setSize(500, 400);

        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());

        return dialogFrame;
    }

    public static DialogFrame obetainDateDialog(SarsCov2ViewerController controller) {
        DatesEntity datesEntity = new DatesEntity();
        datesEntity.obatainEntities(controller);

        ContentPanelDate contentPanel = new ContentPanelDate(datesEntity, controller);
        DialogFrame dialogFrame = new DialogFrame(contentPanel);
        dialogFrame.setTitle("Date renderer");
        dialogFrame.setSize(500, 400);

        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());

        return dialogFrame;
    }

    public static DialogFrame obetainCustomizedTreeDialog(SarsCov2ViewerController controller, Runnable callBack) {
        ContentPanelCustomizedTreeColor contentPanel = new ContentPanelCustomizedTreeColor(controller, CustomizedRenderUtil.getDefaultCustomizedString(controller), callBack);
        DialogFrame dialogFrame = new DialogFrame(contentPanel);
        dialogFrame.setTitle("Customized renderer");
        dialogFrame.setSize(600, 500);
        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());
        return dialogFrame;
    }

    public static DialogFrame obetainCustomizedKeyDoMainsDialog(SarsCov2ViewerController controller) {
        StringBuilder stringBuilder = new StringBuilder();
        ElementStructure elementStructure = controller.getNcov2019GenomeMain().getElementStructure();
        CalculatorElementStructure calculatorElementStructure = elementStructure
                .getCalculatorElementStructure();
        List<Ncov2019GenomePaintElementModelItem> genomeElementModelItems = calculatorElementStructure.getGenomeElementModelItems();
        if (!genomeElementModelItems.isEmpty()) {
            Ncov2019GenomePaintElementModelItem ncov2019GenomePaintElementModelItem = genomeElementModelItems.get(0);
            String header = ncov2019GenomePaintElementModelItem.getHeader();
            stringBuilder.append(header).append("\n");
            List<Ncov2019GenomePaintElement> genomeElementModels = ncov2019GenomePaintElementModelItem.getGenomeElementModels();
            for (Ncov2019GenomePaintElement genomeElementModel : genomeElementModels) {
                stringBuilder.append(genomeElementModel.getName()).append("\t");
                stringBuilder.append(genomeElementModel.getGene()).append("\t");
                stringBuilder.append(genomeElementModel.getAa_start()).append("\t");
                stringBuilder.append(genomeElementModel.getAa_end()).append("\t");
                stringBuilder.append(genomeElementModel.getNt_start()).append("\t");
                stringBuilder.append(genomeElementModel.getNt_end()).append("\t");
                stringBuilder.append(genomeElementModel.getPfam_IdOrCDD_Id()).append("\t");
                stringBuilder.append(genomeElementModel.getNote()).append("\t");
                stringBuilder.append(genomeElementModel.getWebsite()).append("\t").append("\n");
            }
        }

        ContentPanelCustomizedKeyDomains contentPanel = new ContentPanelCustomizedKeyDomains(controller, stringBuilder.toString());
        DialogFrame dialogFrame = new DialogFrame(contentPanel);
        dialogFrame.setTitle("Customized key domain track");
        dialogFrame.setSize(600, 500);
        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());
        return dialogFrame;
    }

    public static DialogFrame obetainCustomizedPrimerDialog(SarsCov2ViewerController controller) {
        StringBuilder stringBuilder = new StringBuilder();
        Ncov2019GenomePrimers genomePrimers = controller.getNcov2019GenomeMain().getGenomePrimers();
        CalculatorPrimers calculatorPrimers = genomePrimers.getCalculatorPrimers();
        Ncov2019GenomePaintPrimerSet paintPrimerSet = calculatorPrimers.getPaintPrimerSet();
        List<Ncov2019GenomePaintPrimers> primers = paintPrimerSet.getPrimers();
        if (!primers.isEmpty()) {
            String header = paintPrimerSet.getHeader();
            stringBuilder.append(header).append("\n");
            for (Ncov2019GenomePaintPrimers primer : primers) {
                stringBuilder.append(primer.getInstitution()).append("\t");
                stringBuilder.append(primer.getGene()).append("\t");
                stringBuilder.append(primer.getIndex()).append("\t");
                stringBuilder.append(primer.getFStart()).append("\t");
                stringBuilder.append(primer.getFEnd()).append("\t");
                stringBuilder.append(primer.getRStart()).append("\t");
                stringBuilder.append(primer.getREnd()).append("\t").append("\n");
            }
        }
        ContentPanelCustomizedPrimerSet contentPanel = new ContentPanelCustomizedPrimerSet(controller, stringBuilder.toString());
        DialogFrame dialogFrame = new DialogFrame(contentPanel);
        dialogFrame.setTitle("Customized primer track");
        dialogFrame.setSize(600, 500);
        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());
        return dialogFrame;
    }

//    /**
//     * country filter点击choose后调用的dialog
//     *因为CGB2.0和CGB1.0的这个dialog所需传入参数不同以及LeftDataOperationPanel不同，所以dialog移至了各自的方法，不再放在此处。
//     *
//     * @param controller
//     * @param filterState
//     * @return
//     */
//    public static DialogFrame obetainCountryDialogForFilter(SarsCov2ViewerController controller, FilterState filterState) {
//        CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
//        CountriesByContinent countriesByContinent = countryJsonOperator.getCountriesByContinent();
//        FilterPanelCountry2 contentPanel = new FilterPanelCountry2(controller.getGloablCountry2numberMap(),countriesByContinent, controller, filterState);
//        DialogFrame dialogFrame = new DialogFrame(contentPanel);
//        dialogFrame.setTitle("Country & region chooser");
//        dialogFrame.setSize(1500, 800);
//        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());
//
//        
//        return dialogFrame;
//    }
    
    /**
     * 在树上选中了节点后，点击recolor后跳出的颜色选择对话框
     * @param controller
     * @return
     */
    public static DialogFrame nodeRecolorDialogFrame(SarsCov2ViewerController controller) {
    	JColorChooser4Node jColorChoo=new JColorChooser4Node(controller);
       
        DialogFrame dialogFrame = new DialogFrame(jColorChoo);
        dialogFrame.setTitle("Recolor");
        dialogFrame.setSize(730, 550);
        dialogFrame.setLocationRelativeTo(SarsCov2MainFrame.getInstance());

        return dialogFrame;
    }


}
