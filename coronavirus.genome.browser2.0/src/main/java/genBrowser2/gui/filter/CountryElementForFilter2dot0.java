package genBrowser2.gui.filter;

import java.awt.Color;

import javax.swing.JCheckBox;

import egps.module.ncov.gui.filter.CountryElementForFilter;
import egps.module.ncov.gui.filter.FilterCountryRecordor;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.util.Colors;

/**
 * country filter点击choose后，弹出的对话框中的每个国家名及对应样本数的小的元素类
 * 
 * @author yjn
 *
 */
public class CountryElementForFilter2dot0 extends CountryElementForFilter {

	public CountryElementForFilter2dot0(FilterCountryRecordor filterCountryRecordor, JCheckBox allSelectBox) {
		super(filterCountryRecordor, allSelectBox);

	}

	/**
	 * 
	 * 重写了这个方法，因为CGB2.0去除了显示在国家名称后面的样本量统计数值
	 * 
	 * @title iniElement
	 * @createdDate 2022-10-31 16:27
	 * @lastModifiedDate 2022-10-31 16:27
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param country
	 * @param color
	 * @return void
	 */
	public void iniElement(Country country, Color color) {
		this.country = country;
		// btnCountryname.setBackground(color);
		btnCountryname.setForeground(color);
		btnCountryname.setText(country.getCountryName());

		country.setCurrentColor(Colors.toHexFromColor(color));
		setName(country.getCountryName());
		if (filterCountryRecordor.getFilterCountry().contains(country)) {
			isSelected = true;
		}
		countrySelectCheckBox.setSelected(isSelected);
	}

}
