package egps.module.ncov.model.entity;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Random;

import org.apache.commons.io.FileUtils;

import com.alibaba.fastjson.JSON;

import egps.module.ncov.util.Colors;

public class CountriesByContinent {
	
	public static String SA = "South America";
	public static String AS = "Asia";
	public static String EU = "Europe";
	public static String AF = "Africa";
//	public static String AN = "Antarctica";
	public static String NA = "North America";
	public static String OC = "Oceania";
	
	Map<String, List<Country>> continent2countriesMap = new HashMap<>();
	
	int colorIndex = 1;
	Random random = new Random(1);
	
	public CountriesByContinent() {
		continent2countriesMap.put(SA, new ArrayList<>());
		continent2countriesMap.put(AS, new ArrayList<>());
		continent2countriesMap.put(EU, new ArrayList<>());
		continent2countriesMap.put(AF, new ArrayList<>());
//		continent2countriesMap.put(AN, new ArrayList<>());
		continent2countriesMap.put(NA, new ArrayList<>());
		continent2countriesMap.put(OC, new ArrayList<>());
	}
	
	
	
	public void addEntityWithColor(Country country) {
		Color color = new Color(random.nextInt(16777214));
		String hexFromColor = Colors.toHexFromColor(color);
		country.setDefaultColor(hexFromColor);
		country.setCurrentColor(hexFromColor);
		
		addEntity(country);
		colorIndex ++;
	}
	public void addEntity(Country country) {
		
		String continentName = country.getContinentName();
		List<Country> list = continent2countriesMap.get(continentName);
		if (list != null) {
			list.add(country);
		}
	}
	
	/**
	 * <pre>
	 * List<String> list = new ArrayList<String>(map.keySet());
	 * Collections.sort(list);
	 * 
	 * </pre>
	 * @return
	 */
	public Map<String, List<Country>> getContinent2countriesMap() {
		return continent2countriesMap;
	}
	
	public void saveNewData2Json() {
		List<Country> list = new ArrayList<Country>();
		for (Entry<String, List<Country>> entry : continent2countriesMap.entrySet()) {
			list.addAll(entry.getValue());
		}
		
		String jsonStr = JSON.toJSONString(list);
		try {
			FileUtils.write(CountryJsonOperator.INPUT_OUTPUT_FILE, jsonStr);
		} catch (IOException e) {
			e.printStackTrace();
		}

		
	}
	
}
