package egps.module.ncov.gui.colorscheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.model.entity.GenderColorEntity;
import egps.module.ncov.model.entity.GendersColorEntity;
import egps.module.ncov.util.Colors;
import egps.module.ncov.util.render.GenderRender;

public class ContentPanelGender extends BaseContentPanel {

    private JLabel labelFemaleNum;
    private JButton btnFemaleCol;
    private JButton btnUnknowCol;
    private JButton btnMaleCol;
    private JLabel labelMaleNum;
    private JLabel labelUnknowNum;

    private GendersColorEntity gendersColorEntity;
    private SarsCov2ViewerController controller;

    /**
     * Create the panel.
     *
     * @param gendersColorEntity
     */
    public ContentPanelGender(GendersColorEntity gendersColorEntity, SarsCov2ViewerController controller) {

        Font globalFont = SarsCov2ViewerController.getGlobalFont();
        setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel centerPanel = new JPanel(new GridLayout(0, 3, 15, 15));
        JLabel lblItem = new JLabel("Gender");
        lblItem.setFont(globalFont);
        centerPanel.add(lblItem);

        JLabel lblNumber = new JLabel("Number");
        lblNumber.setFont(globalFont);
        centerPanel.add(lblNumber);

        JLabel lblColor = new JLabel("Color");
        lblColor.setFont(globalFont);
        centerPanel.add(lblColor);

        JLabel lblFemal = new JLabel("Female");
        lblFemal.setFont(globalFont);
        centerPanel.add(lblFemal);

        labelFemaleNum = new JLabel("12");
        labelFemaleNum.setFont(globalFont);
        centerPanel.add(labelFemaleNum);

        btnFemaleCol = new JButton("Col");
        btnFemaleCol.addActionListener(e -> {
            SwingUtilities.invokeLater(() -> {
            	ColorIcon icon = (ColorIcon) btnFemaleCol.getIcon();
                Color cc = Colors.quickColorChooser(icon.getColor());
                if (cc != null) {
                	icon.setColor(cc);
                	gendersColorEntity.getFemaleEntity().setCurrentColorHexString(Colors.toHexFromColor(cc));
                }
            });
        });
        btnFemaleCol.setFont(globalFont);

        centerPanel.add(btnFemaleCol);

        JLabel lblNewLabel = new JLabel("Male");
        lblNewLabel.setFont(globalFont);
        centerPanel.add(lblNewLabel);

        labelMaleNum = new JLabel("14");
        labelMaleNum.setFont(globalFont);
        centerPanel.add(labelMaleNum);

        btnMaleCol = new JButton("Col");
        btnMaleCol.setFont(globalFont);
        btnMaleCol.addActionListener(e -> {
            SwingUtilities.invokeLater(() -> {
            	ColorIcon icon = (ColorIcon) btnMaleCol.getIcon();
                Color cc = Colors.quickColorChooser(icon.getColor());
                if (cc != null) {
                	icon.setColor(cc);
                	gendersColorEntity.getMaleEntity().setCurrentColorHexString(Colors.toHexFromColor(cc));
				}
            });
        });
        centerPanel.add(btnMaleCol);

        JLabel lblNewLabel_2 = new JLabel("Unknown");
        lblNewLabel_2.setFont(globalFont);
        centerPanel.add(lblNewLabel_2);

        labelUnknowNum = new JLabel("235");
        labelUnknowNum.setFont(globalFont);
        centerPanel.add(labelUnknowNum);

        btnUnknowCol = new JButton("Col");
        btnUnknowCol.setFont(globalFont);
        btnUnknowCol.addActionListener(e -> {
            SwingUtilities.invokeLater(() -> {
            	ColorIcon icon = (ColorIcon) btnUnknowCol.getIcon();
                Color cc = Colors.quickColorChooser(icon.getColor());
                if (cc != null) {
                	icon.setColor(cc);
                	gendersColorEntity.getUnknowEntity().setCurrentColorHexString(Colors.toHexFromColor(cc));
                }
            });
        });
        centerPanel.add(btnUnknowCol);

        setLayout(new BorderLayout(0, 5));
        add(centerPanel, BorderLayout.CENTER);
        JButton jButtonSet2Default = new JButton("Set to default");
        jButtonSet2Default.addActionListener(e -> {
            GenderColorEntity femaleEntity = gendersColorEntity.getFemaleEntity();
            Color currentColor = gendersColorEntity.getDefaultColor(femaleEntity);
            btnFemaleCol.setIcon(new ColorIcon(currentColor));
            femaleEntity.setCurrentColorHexString(Colors.toHexFromColor(currentColor));
            
            GenderColorEntity maleEntity = gendersColorEntity.getMaleEntity();
            currentColor = gendersColorEntity.getDefaultColor(maleEntity);
            btnMaleCol.setIcon(new ColorIcon(currentColor));
            maleEntity.setCurrentColorHexString(Colors.toHexFromColor(currentColor));

            GenderColorEntity unknowEntity = gendersColorEntity.getUnknowEntity();
            currentColor = gendersColorEntity.getDefaultColor(unknowEntity);
            btnUnknowCol.setIcon(new ColorIcon(currentColor));
            unknowEntity.setCurrentColorHexString(Colors.toHexFromColor(currentColor));

        });
        jButtonSet2Default.setFont(globalFont);
        add(jButtonSet2Default, BorderLayout.SOUTH);

        GenderColorEntity femaleEntity = gendersColorEntity.getFemaleEntity();
        labelFemaleNum.setText(femaleEntity.getNumber() + "");
        
        
        Color currentColor = gendersColorEntity.getCurrentColor(femaleEntity);
        btnFemaleCol.setIcon(new ColorIcon(currentColor));

        GenderColorEntity maleEntity = gendersColorEntity.getMaleEntity();
        labelMaleNum.setText(maleEntity.getNumber() + "");
        currentColor = gendersColorEntity.getCurrentColor(maleEntity);
        btnMaleCol.setIcon(new ColorIcon(currentColor));

        GenderColorEntity unknowEntity = gendersColorEntity.getUnknowEntity();
        labelUnknowNum.setText(unknowEntity.getNumber() + "");
        currentColor = gendersColorEntity.getCurrentColor(unknowEntity);
        btnUnknowCol.setIcon(new ColorIcon(currentColor));

        this.gendersColorEntity = gendersColorEntity;
        this.controller = controller;

    }

    @Override
    public void executeRenderProcess() {
        GenderRender genderRender = new GenderRender(gendersColorEntity);
        genderRender.renderNodes(controller.getTreeLayoutProperties().getRoot());
        controller.refreshPhylogeneticTree();

        new Thread(() -> {
            gendersColorEntity.saveEntities2Json();
        }).start();
    }

}
