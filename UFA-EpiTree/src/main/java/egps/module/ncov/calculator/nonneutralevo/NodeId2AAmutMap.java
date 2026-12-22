package egps.module.ncov.calculator.nonneutralevo;

import java.util.List;
import java.util.Map;

import egps.module.ncov.calculator.translation.NtAndAAMutation;

/** 
 * 节点ID对应节点的氨基酸突变的Map的数据类型，为了输出json文件定义
 *  
 * @title NodeId2AAmutMap
 * @createdDate 2020-12-30 16:58
 * @lastModifiedDate 2020-12-30 16:58
 * @author yjn
 * @since 1.7
 *   
 */
public class NodeId2AAmutMap {
	Map<Integer,List<NtAndAAMutation>> nodeID2AAmutMap;

	public Map<Integer, List<NtAndAAMutation>> getNodeID2AAmutMap() {
		return nodeID2AAmutMap;
	}

	public void setNodeID2AAmutMap(Map<Integer, List<NtAndAAMutation>> nodeID2AAmutMap) {
		this.nodeID2AAmutMap = nodeID2AAmutMap;
	}
	
}
