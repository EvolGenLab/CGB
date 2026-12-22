package egps.module.ncov.calculator.submitter;

import java.util.Map;

/** 
 * 写这么一个class主要是因为json文件读入时需要一个class
 *  
 * @title Mutation2SubmitterMap
 * @createdDate 2020-11-06 09:25
 * @lastModifiedDate 2020-11-06 09:25
 * @author yjn
 * @since 1.7
 *   
 */
public class Mutation2SubmitterMap {
	Map<String, SubmitterInfo> mutation2SubmitterInfMap;

	public Map<String, SubmitterInfo> getMutation2SubmitterInfMap() {
		return mutation2SubmitterInfMap;
	}

	public void setMutation2SubmitterInfMap(Map<String, SubmitterInfo> mutation2SubmitterInfMap) {
		this.mutation2SubmitterInfMap = mutation2SubmitterInfMap;
	}
	
}
