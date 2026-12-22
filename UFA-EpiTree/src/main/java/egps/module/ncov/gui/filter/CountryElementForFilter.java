package egps.module.ncov.gui.filter;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import egps.module.ncov.model.entity.Country;
import egps.module.ncov.util.Colors;
import egps.preferences.DefaultFont;

/**
 * country filter点击choose后，弹出的对话框中的每个国家名及对应样本数的小的元素类
 * 
 * @author yjn
 *
 */
public class CountryElementForFilter extends JPanel {
	// private JButton btnCountryname;
	protected JLabel btnCountryname;
	protected JLabel labelNumOfPatient;
	protected Country country;
	protected JCheckBox countrySelectCheckBox;
	private String name;
	protected FilterCountryRecordor filterCountryRecordor;
	Font globalFont = DefaultFont.getDefaultFontFamily(Font.PLAIN, 14);;

	protected boolean isSelected = false;

	/**
	 * Create the panel.
	 */
	public CountryElementForFilter(FilterCountryRecordor filterCountryRecordor, JCheckBox allSelectBox) {
		setBackground(Color.white);
		this.filterCountryRecordor = filterCountryRecordor;

		setPreferredSize(new Dimension(180, 27));
		GridBagLayout gridBagLayout = new GridBagLayout();
		gridBagLayout.columnWidths = new int[] { 42, 0, 72, 0 };
		gridBagLayout.rowHeights = new int[] { 23, 0 };
		gridBagLayout.columnWeights = new double[] { 0.0, 0.0, 0.0, Double.MIN_VALUE };
		gridBagLayout.rowWeights = new double[] { 0.0, Double.MIN_VALUE };
		setLayout(gridBagLayout);

		countrySelectCheckBox = new JCheckBox("");

		countrySelectCheckBox.setBackground(null);
		GridBagConstraints gbc_countrySelectCheckBox = new GridBagConstraints();
		gbc_countrySelectCheckBox.insets = new Insets(0, 0, 0, 5);
		gbc_countrySelectCheckBox.anchor = GridBagConstraints.WEST;
		gbc_countrySelectCheckBox.gridx = 0;
		gbc_countrySelectCheckBox.gridy = 0;
		add(countrySelectCheckBox, gbc_countrySelectCheckBox);

		countrySelectCheckBox.addItemListener(new ItemListener() {

			@Override
			public void itemStateChanged(ItemEvent e) {
				if (e.getStateChange() == e.SELECTED) {
					if (!filterCountryRecordor.getFilterCountryName().contains(country.getCountryName())) {
						filterCountryRecordor.addCountry(country);
					}
				} else {
					if (filterCountryRecordor.getFilterCountryName().contains(country.getCountryName())) {
						filterCountryRecordor.deleteCountry(country);
					}
					allSelectBox.setSelected(false);

				}
			}
		});

		btnCountryname = new JLabel("countryName");
		btnCountryname.setBackground(Color.WHITE);
		btnCountryname.setFont(globalFont);
		GridBagConstraints gbc_btnCountryname = new GridBagConstraints();
		gbc_btnCountryname.anchor = GridBagConstraints.WEST;
		gbc_btnCountryname.insets = new Insets(0, 0, 0, 5);
		gbc_btnCountryname.gridx = 1;
		gbc_btnCountryname.gridy = 0;
		add(btnCountryname, gbc_btnCountryname);

		labelNumOfPatient = new JLabel("");
		labelNumOfPatient.setFont(globalFont);
		GridBagConstraints gbc_labelNumOfPatient = new GridBagConstraints();
		gbc_labelNumOfPatient.anchor = GridBagConstraints.WEST;
		gbc_labelNumOfPatient.gridx = 2;
		gbc_labelNumOfPatient.gridy = 0;
		add(labelNumOfPatient, gbc_labelNumOfPatient);

	}

	public void setName(String countryName) {
		name = countryName;
	}

	public String getName() {
		return name;
	}

	public void setSelected(boolean setSelected) {
		countrySelectCheckBox.setSelected(setSelected);
		if (setSelected) {
			if (!filterCountryRecordor.getFilterCountryName().contains(btnCountryname.getName())) {
				filterCountryRecordor.addCountry(country);
			}
		} else {
			if (filterCountryRecordor.getFilterCountryName().contains(btnCountryname.getName())) {
				filterCountryRecordor.deleteCountry(country);
			}
		}
	}

	public boolean getSelected() {
		return countrySelectCheckBox.isSelected();
	}

	public void iniElement(int number, int totalNumber, Country country, Color color) {
		this.country = country;
		// btnCountryname.setBackground(color);
		btnCountryname.setForeground(color);
		btnCountryname.setText(country.getCountryName());
		labelNumOfPatient.setText(number + "/" + totalNumber);
		labelNumOfPatient.setForeground(color);
		country.setCurrentColor(Colors.toHexFromColor(color));

		setName(country.getCountryName());
		if (filterCountryRecordor.getFilterCountry().contains(country)) {
			isSelected = true;
		}
		countrySelectCheckBox.setSelected(isSelected);
	}

	public void reSet2defaultColors() {
		String defaultColor = country.getDefaultColor();
		// btnCountryname.setBackground(color);
		btnCountryname.setForeground(Color.decode(defaultColor));

	}

	
	public JCheckBox getCountrySelectCheckBox() {
		return countrySelectCheckBox;
	}

	public Country getCountry() {
		return country;
	}
	
	

}
