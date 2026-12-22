package egps.module.ncov.gui.colorscheme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.model.entity.AgeEntity;
import egps.module.ncov.util.Colors;

public class AgeElement extends JPanel {
    private JSpinner spinnerFrom;
    private JSpinner spinnerTo;
    private JButton btnCol;
    private AgeEntity ageEntity;

    /**
     * Create the panel.
     */
    public AgeElement() {
        setMaximumSize(new Dimension(450, 30));
        setPreferredSize(new Dimension(450, 30));
        setLayout(new GridLayout(0, 5, 0, 0));

        Font globalFont = SarsCov2ViewerController.getGlobalFont();

        spinnerFrom = new JSpinner();
        spinnerFrom.setModel(new SpinnerNumberModel(0, 0, 100, 1));
        add(spinnerFrom);

        JLabel lblTo = new JLabel("to");
        lblTo.setHorizontalAlignment(SwingConstants.CENTER);
        add(lblTo);

        spinnerTo = new JSpinner();
        spinnerTo.setModel(new SpinnerNumberModel(0, 0, 100, 1));
        add(spinnerTo);

        JLabel lblColor = new JLabel("Color");
        lblColor.setHorizontalAlignment(SwingConstants.CENTER);
        add(lblColor);

        btnCol = new JButton("Col");
        btnCol.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                SwingUtilities.invokeLater(() -> {
                	ColorIcon icon = (ColorIcon) btnCol.getIcon();
                    Color cc = Colors.quickColorChooser(icon.getColor());
                    if (cc != null) {
                    	icon.setColor(cc);
                        ageEntity.setCurrentColorHexString(Colors.toHexFromColor(cc));
					}
                    
                });

            }
        });
        add(btnCol);


        Component[] components = getComponents();
        for (Component component : components) {
            component.setFont(globalFont);
        }
    }

    public void initialize(AgeEntity ageEntity, boolean firstEnable, boolean secondEnable) {

//		private JSpinner spinnerFrom;
//		private JSpinner spinnerTo;
//		private JButton btnCol;

        spinnerFrom.setValue((int) ageEntity.getFrom());
        if (!firstEnable) {
			
        	spinnerFrom.setEnabled(firstEnable);
        	spinnerFrom.setToolTipText("Minimun age, can not be edited!");
		}
        spinnerFrom.addChangeListener(e ->{
        	int value = (int) spinnerFrom.getValue();
        	this.ageEntity.setFrom(value);
        });
        
        
        spinnerTo.setValue((int) ageEntity.getTo());
        if (!secondEnable) {
        	spinnerTo.setToolTipText("Maximun age,infinty, can not be edited!");
        	spinnerTo.setEnabled(secondEnable);
		}
        spinnerTo.addChangeListener(e ->{
        	int value = (int) spinnerTo.getValue();
        	this.ageEntity.setTo(value);
        });
        String currentColorHexString = ageEntity.getCurrentColorHexString();
        Color cc = Color.decode(currentColorHexString);
        btnCol.setIcon(new ColorIcon(cc));

        this.ageEntity = ageEntity;

    }

    public void set2DefaultColor() {
        String defaultColorHexString = ageEntity.getDefaultColorHexString();
        Color cc = Color.decode(defaultColorHexString);
        btnCol.setIcon(new ColorIcon(cc));
        ageEntity.setCurrentColorHexString(Colors.toHexFromColor(cc));
    }

}
