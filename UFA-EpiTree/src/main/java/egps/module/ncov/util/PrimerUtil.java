package egps.module.ncov.util;

import java.awt.Color;
import java.io.IOException;
import java.util.List;

import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;

/**
 * 引物转换工具类
 *
 * @Author: mhl
 * @Date Created on: 2020-07-02 18:13
 */
public class PrimerUtil {
    private static Color[] colors = new Color[40];

    public static void createColors() throws IOException {
        CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
        List<Country> allCountryCountries = countryJsonOperator.getAllCountryCountries();
        //下面展示获取多少个颜色 10
        for (int i = 0; i < 40; i++) {
            Country country = allCountryCountries.get(i);
            String defaultColor = country.getDefaultColor();
            Color color = Color.decode(defaultColor);
            colors[i] = color;
        }
    }

    public static Color getColor(int index) {
        if (index >= colors.length) {
            return Color.BLACK;
        }
        return colors[index];

    }


    public static String forwardPrimersToreversePrimers(String base) {
        String result = "";
        switch (base) {
            case "A":
                result = "T";
                break;
            case "T":
                result = "A";
                break;
            case "C":
                result = "G";
                break;
            case "G":
                result = "C";
                break;
            default:
                result = "-";
                break;
        }
        return result;

    }
}
