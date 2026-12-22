package egps.module.ncov.calculator.nonneutralevo;

import java.util.List;
import java.util.Map;

import egps.module.ncov.calculator.translation.NtAndAAMutation;

/** 
 * 叶子的accession num对应累计的氨基酸突变的Map的数据类型，为了输出json文件定义
 *  
 * @title AccessionNum2LeafAAmutMap
 * @createdDate 2021-01-01 13:45
 * @lastModifiedDate 2021-01-01 13:45
 * @author yjn
 * @since 1.7
 *   
 */
public class AccessionNum2LeafAAmutMap {
	Map<String,List<NtAndAAMutation>> leafAccessionNum2AAmutMap;

	public Map<String, List<NtAndAAMutation>> getLeafAccessionNum2AAmutMap() {
		return leafAccessionNum2AAmutMap;
	}

	public void setLeafAccessionNum2AAmutMap(Map<String, List<NtAndAAMutation>> leafAccessionNum2AAmutMap) {
		this.leafAccessionNum2AAmutMap = leafAccessionNum2AAmutMap;
	}
	
}
