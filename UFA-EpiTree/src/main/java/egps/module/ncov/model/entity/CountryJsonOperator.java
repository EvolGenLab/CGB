package egps.module.ncov.model.entity;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.io.FileUtils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import egps.readonlydata.BasicNeedDataObtainer;


public class CountryJsonOperator {

	private final String COUNTRY_CODE = "dial_code";
	private final String COUNTRY_NAME = "name";
	private final String CONTINENT_NAME = "continent";
	private final String CURRENT_COLOR_NAME = "currentColor";
	private final String DEFAULT_COLOR_NAME = "defaultColor";

	private final String CONTINENT_ASIA_NAME = "Asia";

	public final static File INPUT_OUTPUT_FILE = new File("config/jsonData/countries.json");
	private final static File ORIGINAL_FILE = new File("config/jsonData/countries_all_information.json");

	private List<Country> parseJson(String jsonData) {
//		List<Country> countrys = JsonUtil.jsonToBeanList(jsonData, Country.class);
		List<Country> countrys = JSON.parseArray(jsonData, Country.class);
		return countrys;

	}


	/**
	 * 
	 * 读取每个国家对应的代号与颜色所需的Json文件。
	 * 
	 * 现在是如果config文件在，那么就从那里读取，否则就直接打包进jar的文件中读取。
	 * 
	 * 如果config文件不在，那么每次都是默认的颜色。
	 *  
	 * @title readJsonData
	 * @createdDate 2021-03-03 09:18
	 * @lastModifiedDate 2021-03-03 09:18
	 * @author yudalang
	 * @since 1.7
	 *   
	 * @return
	 * @throws IOException
	 * @return String
	 */
	private String readJsonData() throws IOException {
		if (INPUT_OUTPUT_FILE.exists()) {
			return FileUtils.readFileToString(INPUT_OUTPUT_FILE);
		}else {
			return new BasicNeedDataObtainer().getCountriesJSONString();
		}
	}

	public List<Country> getAllCountryCountries() throws IOException {
		String data = readJsonData();
		List<Country> ret = parseJson(data);
		return ret;
	}

	
	public CountriesByContinent getCountriesByContinent()  {

		CountriesByContinent countriesByContinent = new CountriesByContinent();
		List<Country> allCountryCountries = null;
		try {
			allCountryCountries = getAllCountryCountries();
		} catch (IOException e) {
			e.printStackTrace();
		}
		for (Country cc : allCountryCountries) {
			countriesByContinent.addEntity(cc);
		}
		return countriesByContinent;
	}

	/**
	 * 注意：这是我们内部使用!
	 * 
	 * @return
	 * @throws IOException
	 */
	public CountriesByContinent getCountriesByContinentFirst2ProduceData() throws IOException {

		CountriesByContinent countriesByContinent = new CountriesByContinent();
		
		String jsonData = FileUtils.readFileToString(ORIGINAL_FILE);
		List<Country> allCountryCountries = new ArrayList<Country>();
		JSONArray parseArray = JSONArray.parseArray(jsonData);

		int size = parseArray.size();
		for (int i = 0; i < size; i++) {
			JSONObject data = parseArray.getJSONObject(i);
			Country country = new Country();
			country.setContinentName(data.getString(CONTINENT_NAME));
			country.setCountryName(data.getString(COUNTRY_NAME));
			country.setDiallingCode(data.getIntValue(COUNTRY_CODE));
			allCountryCountries.add(country);
		}

		for (Country cc : allCountryCountries) {
			countriesByContinent.addEntityWithColor(cc);
		}

		
		String jsonStr = JSON.toJSONString(allCountryCountries);
		try {
			FileUtils.write(INPUT_OUTPUT_FILE, jsonStr);
		} catch (IOException e) {
			e.printStackTrace();
		}

		return countriesByContinent;
	}

	public static void main(String[] args) throws IOException {
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		CountriesByContinent byContinent = countryJsonOperator.getCountriesByContinentFirst2ProduceData();
		
		//检验country.json文件中有没有重复的dialing num
//		List<Country> country=countryJsonOperator.getAllCountryCountries();
//		for(Country c:country) {
//			int dial=c.getDiallingCode();
//			for(Country c2:country) {
//				if(c2.getDiallingCode()==dial&&c2.getCountryName()!=c.getCountryName()) {
//					System.out.println(c2.getCountryName()+"和"+c.getCountryName()+"相同");
//				}
//			}
//		}
	}

}
