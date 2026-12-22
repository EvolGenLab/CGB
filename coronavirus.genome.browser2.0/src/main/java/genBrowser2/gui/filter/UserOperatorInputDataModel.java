package genBrowser2.gui.filter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import egps.common.model.parser.EgpsParameterParser;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

/**
 * 
 * 将文本设置信息转化成UserOperatorRecoder的处理类，现在也能设置SampleParameters中的density参数
 * 
 * @title UserOperatorInputDataModel
 * @createdDate 2023-03-29 14:03
 * @lastModifiedDate 2023-03-29 14:03
 * @author yjn
 * @since 1.7
 *
 */
public class UserOperatorInputDataModel {

	UserOperatorRecoder userOperatorRecoder = new UserOperatorRecoder();
	EgpsParameterParser parser = new EgpsParameterParser();
	Map<String, Integer> countryCode2CountryMap;
	Map<String, List<Integer>> continent2countriesCodeMap;

	public UserOperatorInputDataModel configInputDataFromStringArray(SampleParameters sampleParameters,
			String[] inputStrings) throws IOException {

		List<String> ret = new ArrayList<>(inputStrings.length);
		for (String string : inputStrings) {
			if (string.startsWith("#")) {
				continue;
			}

			if (string.isEmpty()) {
				continue;
			}
			ret.add(string);
		}

		Map<String, LinkedList<String>> parseInputString4orignization = parser.parseInputString4orignization(ret);
		return parseInputString4orignization(sampleParameters, parseInputString4orignization);
	}

	public UserOperatorInputDataModel parseInputString4orignization(SampleParameters sampleParameters,
			Map<String, LinkedList<String>> map) throws IOException {

		UserOperatorRecoder userOperatorRecoder = getUserOperatorRecoder();
		{
			LinkedList<String> linkedList = map.get("$searchCriteria");
			Iterator<String> iterator = linkedList.iterator();
			List<String> searchCriteria = new ArrayList<>();
			List<Boolean> isSearchCriteriaFiltered = new ArrayList<>();

			iterator.next();
			while (iterator.hasNext()) {
				String next = iterator.next();
				String[] split = next.split("\t");
				searchCriteria.add(split[0]);
				isSearchCriteriaFiltered.add(Boolean.parseBoolean(split[1]));
			}
			userOperatorRecoder.setSearchCriteria(searchCriteria);
			userOperatorRecoder.setIsSearchCriteriaFiltered(isSearchCriteriaFiltered);
		}

		{
			LinkedList<String> linkedList = map.get("$hasDoneSexFilter");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				userOperatorRecoder.setHadDoneSexfilter(Boolean.parseBoolean(stringAfterEqualStr.trim()));
			}

			if (userOperatorRecoder.hasDoneSexFilter()) {
				linkedList = map.get("$sexSelectString");
				if (linkedList != null) {
					String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
					userOperatorRecoder.setSexSelectlString(stringAfterEqualStr.trim());
				}
			}
		}

		{
			LinkedList<String> linkedList = map.get("$hasDoneDateFilter");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				userOperatorRecoder.setHasDoneDatefilter(Boolean.parseBoolean(stringAfterEqualStr.trim()));
			}

			if (userOperatorRecoder.hasDoneDatefilter()) {

				linkedList = map.get("$dateStart");
				if (linkedList != null) {
					String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
					userOperatorRecoder.setDateStart(stringAfterEqualStr.trim());
				}

				linkedList = map.get("$dateEnd");
				if (linkedList != null) {
					String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
					userOperatorRecoder.setDateEnd(stringAfterEqualStr.trim());
				}
			}
		}

		{
			LinkedList<String> linkedList = map.get("$hasDondAgeFilter");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				userOperatorRecoder.setHasDoneAgefilter(Boolean.parseBoolean(stringAfterEqualStr.trim()));
			}

			if (userOperatorRecoder.hasDoneAgefilter()) {
				linkedList = map.get("$ageStart");
				if (linkedList != null) {
					String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
					userOperatorRecoder.setAgeStart(Integer.parseInt(stringAfterEqualStr.trim()));
				}

				linkedList = map.get("$ageEnd");
				if (linkedList != null) {
					String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
					userOperatorRecoder.setAgeEnd(Integer.parseInt(stringAfterEqualStr.trim()));
				}
			}
		}

		{
			LinkedList<String> linkedList = map.get("$hasDoneCountryFilter");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				userOperatorRecoder.setHasDoneCountryfilter(Boolean.parseBoolean(stringAfterEqualStr.trim()));
			}

			if (userOperatorRecoder.hasDoneCountryfilter()) {

				List<Integer> countryCode = new ArrayList<Integer>();
				linkedList = map.get("$continent");

				if (linkedList != null) {
					linkedList.remove(0);
					for (String continent : linkedList) {
						countryCode.addAll(getContinent2countriesCodeMap().get(continent));
					}
				}

				linkedList = map.get("$country");

				if (linkedList != null) {
					linkedList.remove(0);
					for (String countryName : linkedList) {
						countryCode.add(getCountryName2CountryCodeMap().get(countryName));
					}

				}
				// 国家代码属性需要由"$continent"和"$country"两部分共同设定
				userOperatorRecoder.setCountryCodeList(countryCode);
			}
		}

		{
			LinkedList<String> linkedList = map.get("$selfSelectedNodes");
			if (linkedList != null) {
				linkedList.remove(0);
				String[] selfSelectedNodes = new String[linkedList.size()];
				for (int i = 0; i < linkedList.size(); i++) {
					String CGBIDString = linkedList.get(i);
					selfSelectedNodes[i] = CGBIDString.substring(3, CGBIDString.length());
				}
				userOperatorRecoder.setSelfSelectedNodes(selfSelectedNodes);
			}

			linkedList = map.get("$descendantSelectedNodes");
			if (linkedList != null) {
				linkedList.remove(0);
				String[] descendantSelectedNodes = new String[linkedList.size()];
				for (int i = 0; i < linkedList.size(); i++) {
					String CGBIDString = linkedList.get(i);
					descendantSelectedNodes[i] = CGBIDString.substring(3, CGBIDString.length());
				}
				userOperatorRecoder.setDescendantSelectedNodes(descendantSelectedNodes);
			}

		}

		{
			LinkedList<String> linkedList = map.get("$collapsedNodes");

			if (linkedList != null) {
				linkedList.remove(0);
				for (int i = 0; i < linkedList.size(); i++) {
					String s = linkedList.get(i);
					if (s.startsWith("CGB")) {
						linkedList.set(i, s.substring(3, s.length()));
					} else {
						linkedList.set(i, s);
					}
				}
				userOperatorRecoder.setCollapsedNodes(linkedList);
			}

		}

		{
			LinkedList<String> linkedList = map.get("$branchLegthType");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				userOperatorRecoder.setBranchLegthType(Integer.parseInt(stringAfterEqualStr.trim()));
			}

		}

		{
			LinkedList<String> linkedList = map.get("$height");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				sampleParameters.height = Integer.parseInt(stringAfterEqualStr.trim());
			}
			linkedList = map.get("$width");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				sampleParameters.width = Integer.parseInt(stringAfterEqualStr.trim());
			}

			linkedList = map.get("$xDensity");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				sampleParameters.x_axix_one_pix_per_node = Integer.parseInt(stringAfterEqualStr.trim());
			}
			linkedList = map.get("$yDensity");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				sampleParameters.y_axix_one_pix_per_node = Integer.parseInt(stringAfterEqualStr.trim());
			}

			linkedList = map.get("$CGBID");
			if (linkedList != null) {
				String stringAfterEqualStr = parser.getStringAfterEqualStr(linkedList.getFirst());
				sampleParameters.CGBID = stringAfterEqualStr;
			}

		}

		sampleParameters.setUserOperatorRecoder(userOperatorRecoder);
		return this;

	}

	private Map<String, Integer> getCountryName2CountryCodeMap() {
		if (countryCode2CountryMap == null) {
			countryCode2CountryMap = new HashMap<String, Integer>();
			CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
			try {
				countryJsonOperator.getCountriesByContinent().getContinent2countriesMap();
				List<Country> countryList = countryJsonOperator.getAllCountryCountries();
				for (Country c : countryList) {
					countryCode2CountryMap.put(c.getCountryName(), c.getDiallingCode());
				}

			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		return countryCode2CountryMap;

	}

	private Map<String, List<Integer>> getContinent2countriesCodeMap() {
		if (continent2countriesCodeMap == null) {
			continent2countriesCodeMap = new HashMap<String, List<Integer>>();
			CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
			Map<String, List<Country>> continent2countriesMap = countryJsonOperator.getCountriesByContinent()
					.getContinent2countriesMap();
			for (Map.Entry<String, List<Country>> entry : continent2countriesMap.entrySet()) {
				List<Integer> countryCode = new ArrayList<Integer>();
				for (Country c : entry.getValue()) {
					countryCode.add(c.getDiallingCode());
				}
				continent2countriesCodeMap.put(entry.getKey(), countryCode);
			}
		}

		return continent2countriesCodeMap;
	}

	public UserOperatorRecoder getUserOperatorRecoder() {
		return userOperatorRecoder;
	}

}
