package genBrowser2.gui.filter;

import java.awt.Color;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.JPanel;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.filter.CountryElementForFilter;
import egps.module.ncov.gui.filter.FilterCountryPanel2;
import egps.module.ncov.gui.filter.FilterCountryRecordor;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import genBrowser2.server.getsampletree.UserOperatorRecoder;

/**
 * 
 * 国家过滤的国家选择Dialog里的面板，2.0版本的点击OK后需要向服务器请求数据，故写了这个类
 * 
 * @title FilterPanelCountry2dot0
 * @createdDate 2022-10-31 14:04
 * @lastModifiedDate 2022-10-31 14:04
 * @author yjn
 * @since 1.7
 *
 */
public class FilterCountryPanel2dot0 extends FilterCountryPanel2 {

	UserOperatorRecoder userOperatorRecoder;
	Map<Integer, Country> countryCode2CountryMap;

	public FilterCountryPanel2dot0(Map<String, Integer> totalCountry2numMap, SarsCov2ViewerController controller,
			UserOperatorRecoder userOperatorRecoder) {
		// 初始化大洲对应国家列表
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		countriesByContinent = countryJsonOperator.getCountriesByContinent();
		this.userOperatorRecoder = userOperatorRecoder;
		filterCountryRecordor = new FilterCountryRecordor();
		initializePanel(totalCountry2numMap, controller);

	}

	public void setUserOperatorRecoder(UserOperatorRecoder userOperatorRecoder) {
		this.userOperatorRecoder = userOperatorRecoder;
	}

	/**
	 * 
	 * 切换tab时，需要调用此方法，更新FilterCountryPanel
	 * 
	 * @title refreshPanel
	 * @createdDate 2022-11-11 14:51
	 * @lastModifiedDate 2022-11-11 14:51
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public void refreshPanel() {
		List<Country> filterCountries = filterCountryRecordor.getFilterCountry();

		// 根据filterCountryRecordor里的filterCountry更新面板上每个国家的勾选状态
		for (Map.Entry<String, List<CountryElementForFilter>> entry : continent2CountryElementsMap.entrySet()) {

			for (CountryElementForFilter c : entry.getValue()) {
				if (filterCountries.contains(c.getCountry())) {
					c.getCountrySelectCheckBox().setSelected(true);
				} else {
					c.getCountrySelectCheckBox().setSelected(false);
				}

			}
		}

		// 更新每个大洲的selectAll的勾选框
		boolean isAllContinentSelected = true;
		Map<String, List<Country>> continent2CountriesMap = countriesByContinent.getContinent2countriesMap();
		Set<String> continentSet = continent2CountriesMap.keySet();
		for (String continent : continentSet) {
			if (filterCountryRecordor.isContinentAllSelected(continent)) {
				continentSelectAllCheckBox.get(continent).setSelected(true);
			} else {
				continentSelectAllCheckBox.get(continent).setSelected(false);
				isAllContinentSelected = false;
			}
		}

		// 更新总的AllSelectAll的勾选框
		if (isAllContinentSelected) {
			checkbxAllSelectAll.setSelected(true);
		} else {
			checkbxAllSelectAll.setSelected(false);
		}

	}

	/**
	 * 
	 * <p>
	 * Title: getContinentPanel
	 * </p>
	 * <p>
	 * Description: 重写了这个方法，因为CGB2.0使用了和CGB1.0不一样的CountryElementForFilter2dot0
	 * </p>
	 * 
	 * @param countryList
	 * @param i
	 * @return
	 * @see egps.module.ncov.gui.filter.FilterPanelCountry2#getContinentPanel(java.util.List,
	 *      int)
	 *
	 */
	protected JPanel getContinentPanel(List<Country> countryList, String continent) {
		List<CountryElementForFilter> countryElementForFilter = new LinkedList<>();

		JPanel jPanel = new JPanel();
		jPanel.setLayout(new GridLayout(0, 3, 5, 5));
		for (Country country : countryList) {
			CountryElementForFilter2dot0 element = new CountryElementForFilter2dot0(filterCountryRecordor,
					continentSelectAllCheckBox.get(continent));
			countryElementForFilter.add(element);
			element.iniElement(country, Color.black);
			jPanel.add(element);

		}
		jPanel.setBackground(Color.white);
		continent2CountryElementsMap.put(continent, countryElementForFilter);

		return jPanel;
	}

	/**
	 * 
	 * <p>
	 * Title: getContinentSampleCount
	 * </p>
	 * <p>
	 * Description: CGB1.0国家名称后面还会显示 当前树该国家的样本量/全样本树该国家的样本量，在CGB2.0中将这个显示去除了。
	 * </p>
	 * 
	 * @return
	 * @see egps.module.ncov.gui.filter.FilterPanelCountry2#getContinentSampleCount()
	 *
	 */
	protected String getContinentSampleCount() {

		return "";
	}

	/**
	 * 点击ok按钮后会调用此方法
	 */
	@Override
	public void executeRenderProcess() {

		if (checkbxAllSelectAll.isSelected()) {// 选中了全部国家不需要过滤
			userOperatorRecoder.setHasDoneCountryfilter(false);
			userOperatorRecoder.getCountryCodeList().clear();
		} else {
			userOperatorRecoder.setHasDoneCountryfilter(true);
			List<Country> filtCountryList = filterCountryRecordor.getFilterCountry();
			List<Integer> filtCountryCodeList = new ArrayList<Integer>();
			for (Country country : filtCountryList) {
				filtCountryCodeList.add(country.getDiallingCode());
			}
			userOperatorRecoder.setCountryCodeList(filtCountryCodeList);
		}

		LeftDataOperationPanel2dot0 leftDataOperationPanel = (LeftDataOperationPanel2dot0) controller
				.getLeftControlPanelContainner().getLeftDataOperationPanel();
		leftDataOperationPanel.updateTheTreeAccording2userOperations();

	}
}
