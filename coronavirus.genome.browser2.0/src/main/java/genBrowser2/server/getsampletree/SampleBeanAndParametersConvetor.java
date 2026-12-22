package genBrowser2.server.getsampletree;

public class SampleBeanAndParametersConvetor {

	public SampleParamBean sampleParameters2sampleBean(SampleParameters sampleParameters, SampleParamBean paramBean) {
		paramBean.xDensity = sampleParameters.x_axix_one_pix_per_node;
		paramBean.yDensity = sampleParameters.y_axix_one_pix_per_node;
		paramBean.zip = sampleParameters.isZipCompress_elseIsXz;
		paramBean.cgbid = sampleParameters.CGBID;

		paramBean.width = sampleParameters.width;
		paramBean.height = sampleParameters.height;

		UserOperatorRecoder userOperatorRecoder = sampleParameters.userOperatorRecoder;

		paramBean.searchCriteria = userOperatorRecoder.searchCriteria;
		paramBean.isSearchCriteriaFiltered = userOperatorRecoder.isSearchCriteriaFiltered;

		if (userOperatorRecoder.hasDoneSexFilter) {
			paramBean.hasDoneSexFilter = true;
			paramBean.sexSelect = userOperatorRecoder.sexSelectString;
		} else {
			paramBean.hasDoneSexFilter = false;
		}

		if (userOperatorRecoder.hasDoneDateFilter) {
			paramBean.hasDoneDateFilter = true;
			paramBean.dateStart = userOperatorRecoder.dateStart;
			paramBean.dateEnd = userOperatorRecoder.dateEnd;
		} else {
			paramBean.hasDoneDateFilter = false;
		}

		if (userOperatorRecoder.hasDondAgeFilter) {
			paramBean.hasDoneAgeFilter = true;
			paramBean.ageStart = userOperatorRecoder.ageStart;
			paramBean.ageEnd = userOperatorRecoder.ageEnd;
		} else {
			paramBean.hasDoneAgeFilter = false;
		}

		if (userOperatorRecoder.hasDoneCountryFilter) {
			paramBean.hasDoneCountryFilter = true;
			paramBean.countryCodes = userOperatorRecoder.countryCodeList;
		} else {
			paramBean.hasDoneCountryFilter = false;
		}

		paramBean.selfSelectedNodes = userOperatorRecoder.selfSelectedNodes;
		// yudalang:
		// 这个转换可以不用了，因为后端不需要这个属性了
		// 这个属性前端可以自己记录
		//paramBean.descendantSelectedNode = userOperatorRecoder.descendantSelectedNodes;

		paramBean.collapsedNodes = userOperatorRecoder.collapsedNodes;

		paramBean.branchLengthType = userOperatorRecoder.branchLegthType;

		return paramBean;
	}

	public SampleParamBean sampleParameters2sampleBean(SampleParameters sampleParameters) {
		return sampleParameters2sampleBean(sampleParameters, new SampleParamBean());
	}
}
