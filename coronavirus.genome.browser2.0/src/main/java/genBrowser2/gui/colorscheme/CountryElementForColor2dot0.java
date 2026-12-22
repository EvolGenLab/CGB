package genBrowser2.gui.colorscheme;

import java.awt.Color;

import javax.swing.SwingUtilities;

import egps.module.ncov.gui.colorscheme.CountryElementForColor;
import egps.module.ncov.gui.tree.ColorIcon;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.util.Colors;

public class CountryElementForColor2dot0 extends CountryElementForColor {


	public CountryElementForColor2dot0() {
		super();

	}

	public void iniElement(Country country, Color color) {
		this.country = country;
		String countryName = country.getCountryName();
		btnCountryname.setText(countryName);
		if (countryName.length() > 15) {
			btnCountryname.setToolTipText(countryName);
		}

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

	public void iniElement(Country country2) {
		iniElement(country2, Color.decode(country2.getCurrentColor()));
	}

}
