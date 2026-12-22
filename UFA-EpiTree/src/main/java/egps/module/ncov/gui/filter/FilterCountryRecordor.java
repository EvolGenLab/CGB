package egps.module.ncov.gui.filter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import egps.module.ncov.model.entity.CountriesByContinent;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;

/**
 * 记录FilterCountryPanel的选中国家以及对勾选国家相关的添加、删除操作
 * @author yjn
 *
 */
public class FilterCountryRecordor {
	List<Country> filterCountry=new ArrayList<Country>();
	static Map<String, List<Country>> map;
//	static List<String> filterCountryName=new ArrayList<String>();// 存放目前应该勾选的国家的名字
	
	//没有别的地方引用，似乎没用上，先注释了   //TODO
//	List<Boolean> isContinentSelected=new ArrayList<Boolean>();//存放某大洲有没有被勾选的判断值
	boolean isAllSelected=true;
	public FilterCountryRecordor() {
	    try {
	    	if(filterCountry.isEmpty()) {
			allCountryName();
	    	}
		} catch (IOException e) {
		
			e.printStackTrace();
		}
	    
	    //初始化isContinentSelected
	    //TODO 没有别的地方引用，似乎没用上，先注释了 
//	    for(int i=0;i<7;i++) {
//	    	isContinentSelected.add(true);
//	    }
	}
	
	/**
	 * 将所有国家的名字加入filterCountryName这个List。清除国家过滤和select all samples时需要调用此方法。
	 * @throws IOException 
	 */
	public void allCountryName() throws IOException {
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		filterCountry=countryJsonOperator.getAllCountryCountries();

		isAllSelected=true;
		
		CountriesByContinent countriesByContinent = countryJsonOperator.getCountriesByContinent();
		map= countriesByContinent.getContinent2countriesMap();// 存放大洲名，和其对应的国家的list;
	}
	
	/**
	 *清空所有选中的国家
	 */
	public void clearAllCountry() {
		filterCountry.clear();
	}
	
	/**
	 * 加入一个国家
	 * @param country
	 */
	public void addCountry(Country country) {
		filterCountry.add(country);
	}
	
	/**
	 * 删除一个国家
	 * @param country
	 */
	public void deleteCountry(Country country) {
		for(int i=0;i<filterCountry.size();i++) {
			if(country.equals(filterCountry.get(i))) {
				filterCountry.remove(i);
			}
		}
		
	}
	
//	public void addContinent(String continent) {
//		List<Country> theList = map.get(continent);
//		for (int i = 0; i < theList.size(); i++) {
//			addCountry(theList.get(i).getCountryName());
//		}
//	}
//	
//	public void deleteContinent(String continent) {
//		List<Country> theList = map.get(continent);
//		for (int i = 0; i < theList.size(); i++) {
//			deleteContinent(theList.get(i).getCountryName());
//		}
//	}
	
	/**
	 * 传入一个洲名，然后看这个洲内的国家是否都选中了
	 * @param continentName
	 * @return
	 */
	public boolean isContinentAllSelected(String continentName) {
		int continentCount=0;
		boolean isContinentAllSelected=false;
		List<Country> theList = map.get(continentName);
        for(int j=0;j<theList.size();j++) {
        	if(filterCountry.contains(theList.get(j))){
        		continentCount++;
        	}
        }
        if(continentCount==theList.size()) {
        	isContinentAllSelected=true;
        }
        return isContinentAllSelected;
	}
	
	public void setAllSelect(boolean isAllSelect)
	{
		isAllSelected=isAllSelect;
	}
	
	public boolean getAllSelect() {
		return isAllSelected;
	}
	/**
	 * 获取勾选了的国家名，filterCountryName
	 * @return
	 */
	public List<Country> getFilterCountry(){
		return filterCountry;
	}
	
	public List<String> getFilterCountryName() {
		List<String> filterCountryName=new ArrayList<String>();
		for(Country c:filterCountry) {
			filterCountryName.add(c.getCountryName());
		}
		return filterCountryName;
		
	}
}
