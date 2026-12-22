package egps.module.ncov.gui.colorscheme;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.util.Colors;

public class CountryElementForColor extends JPanel {
	protected JButton btnCountryname;
	protected JLabel labelNumOfPatient;
	protected Country country;

    /**
     * Create the panel.
     */
    public CountryElementForColor() {
        setBackground(Color.white);

        setPreferredSize(new Dimension(180, 27));
        GridBagLayout gridBagLayout = new GridBagLayout();
        gridBagLayout.columnWidths = new int[]{99, 72, 0};
        gridBagLayout.rowHeights = new int[]{23, 0};
        gridBagLayout.columnWeights = new double[]{0.0, 0.0, Double.MIN_VALUE};
        gridBagLayout.rowWeights = new double[]{0.0, Double.MIN_VALUE};
        setLayout(gridBagLayout);

        btnCountryname = new JButton("countryName");

        GridBagConstraints gbc_btnCountryname = new GridBagConstraints();
        gbc_btnCountryname.anchor = GridBagConstraints.NORTHWEST;
        gbc_btnCountryname.insets = new Insets(0, 0, 0, 5);
        gbc_btnCountryname.gridx = 0;
        gbc_btnCountryname.gridy = 0;
        add(btnCountryname, gbc_btnCountryname);

		labelNumOfPatient = new JLabel("");
        GridBagConstraints gbc_labelNumOfPatient = new GridBagConstraints();
        gbc_labelNumOfPatient.anchor = GridBagConstraints.WEST;
        gbc_labelNumOfPatient.gridx = 1;
        gbc_labelNumOfPatient.gridy = 0;
        add(labelNumOfPatient, gbc_labelNumOfPatient);


    }

    public void setcolor(Color color) {
    	ColorIcon icon = (ColorIcon) btnCountryname.getIcon();
    	icon.setColor(color);
    	country.setCurrentColor(Colors.toHexFromColor(color));
    	
    }
    
    public void iniElement(int currNumber, int totalNumber,Country country, Color color) {
        this.country = country;
        String countryName = country.getCountryName();
		btnCountryname.setText(countryName);
        if (countryName.length() > 15) {
        	btnCountryname.setToolTipText(countryName);
		}
        labelNumOfPatient.setText(String.valueOf(currNumber).concat("/").concat( String.valueOf(totalNumber) ));
        btnCountryname.setIcon(new ColorIcon(color));
        country.setCurrentColor(Colors.toHexFromColor(color));
        btnCountryname.addActionListener(e -> {
            SwingUtilities.invokeLater(() -> {
            	
            	ColorIcon icon = (ColorIcon) btnCountryname.getIcon();
                Color cc = Colors.quickColorChooser(icon.getColor());
                if (cc != null) {
                	this.country.setCurrentColor(Colors.toHexFromColor(cc));
                    icon.setColor(cc);
                }
                
            });
        });
    }

    public void reSet2defaultColors() {
        String defaultColor = country.getDefaultColor();
        btnCountryname.setIcon(new ColorIcon(Color.decode(defaultColor)));
        country.setCurrentColor(defaultColor);
    }

	public void iniElement(int currNumber, int totalNumber, Country country2) {
		iniElement( currNumber, totalNumber,country2, Color.decode(country2.getCurrentColor()) );
	}

}
