package egps.module.ncov.calculator.nonneutralevo;

import java.util.Map;

/** 
 * cds名对应氨基酸突变速率的map
 *  
 * @title cdsName2AAmutRateMap
 * @createdDate 2021-01-15 13:39
 * @lastModifiedDate 2021-01-15 13:39
 * @author yjn
 * @since 1.7
 *   
 */
public class cdsName2AAmutRateMap {
	Map<String,Double> CDS2aaMutRateMap;

	public Map<String, Double> getCDS2aaMutRateMap() {
		return CDS2aaMutRateMap;
	}

	public void setCDS2aaMutRateMap(Map<String, Double> cDS2aaMutRateMap) {
		CDS2aaMutRateMap = cDS2aaMutRateMap;
	}
	
}
