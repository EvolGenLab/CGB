package egps.bosscode;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;

public class CountryCode {

	private Map<String, Integer> country2codemap;
	private Map<Integer, String> code2countryMap;

	public CountryCode() {
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		List<Country> allCountryCountries = null;
		try {
			allCountryCountries = countryJsonOperator.getAllCountryCountries();
		} catch (IOException e) {
			e.printStackTrace();
		}
		country2codemap = new HashMap<String, Integer>();
		code2countryMap = new HashMap<Integer, String>();
		for (Country country : allCountryCountries) {
			country2codemap.put(country.getCountryName(), country.getDiallingCode());
			code2countryMap.put(country.getDiallingCode(), country.getCountryName());
		}
	}

	
	/**
	 * @param country
	 * @return -1 if not get country code!
	 */
	public int getCountryCode(String country) {
		int ret = -1;
		Integer intObj = country2codemap.get(country);
		if (intObj != null) {
			ret = intObj;
		} 
//		else {
//			throw new IllegalArgumentException(
//					"Cannot find the country code for " + country + ". Please check jsonData/countries****.json");
//		}
		return ret;
	}

	public String getCountry(int code) {

		String country = "";

		String countryObj = code2countryMap.get(new Integer(code));

		if (countryObj != null) {
			country = countryObj;
		}

		return country;
	}
}
