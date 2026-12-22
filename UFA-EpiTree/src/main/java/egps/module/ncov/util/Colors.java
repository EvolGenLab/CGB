package egps.module.ncov.util;

import java.awt.Color;
import java.io.IOException;
import java.util.List;

import javax.swing.JColorChooser;

import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.plugin.unified.SarsCov2MainFrame;

/**
 * 一个颜色解析，转换类
 * @author 
 *
 */
public class Colors {

	
	public static String toHexFromColor(Color color){
		String hex = "#"+Integer.toHexString(color.getRGB()).substring(2);
		return hex;
	}
	
	public static Color quickColorChooser(Color iniColor) {
		return JColorChooser.showDialog(SarsCov2MainFrame.getInstance(), "Choose color", iniColor);
	}

	public static String getDefaultBetterColorHexString() {
		return "#C7EDCC";
	}
	
	
	
	public static void main(String[] args) throws IOException {
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		List<Country> allCountryCountries = countryJsonOperator.getAllCountryCountries();
		//下面展示获取多少个颜色 10
		Color[] colors = new Color[10];
		
		for (int i = 0; i < 10; i++) {
			Country country = allCountryCountries.get(0);
			String defaultColor = country.getDefaultColor();
			Color color = Color.decode(defaultColor);
			colors[i] = color;
		}
//		Map<String, Color> 
		
		//然后把颜色存储为全部颜色即可
	}
	
}
