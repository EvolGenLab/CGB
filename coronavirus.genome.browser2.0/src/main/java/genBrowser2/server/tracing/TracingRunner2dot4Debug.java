package genBrowser2.server.tracing;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import egps.common.util.obtain.TopElementFinder;
import egps.module.ncov.analysis.tracing.SimpleTracingResultRecord;
import egps.module.parsimonytree.StateAfterMutation;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.sample.DirectGridBasedTreeGenerater;
import genBrowser2.server.CGB2dot0PropertyCarrier;

/**
 * <pre>
 * 用于debug添加情况的一个tracing方法，是全搜索的。
 * 可以获取树上某个节点的statelist，进行tracing。
 * 还可以指定不搜索哪些clade。
 * 
 * 要用这个的话，去CGB2dot0PropertyCarrier的getTracingResults()方法中把注释的调用打开。
 * </pre>
 * 
 * @title TracingRunner2dot0
 * @createdDate 2023-03-29 20:25
 * @lastModifiedDate 2023-03-29 20:25
 * @author yjn
 * @since 1.7
 * 
 */
public class TracingRunner2dot4Debug extends TracingRunner2dot0 {

	public TracingRunner2dot4Debug(CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier) {
		super(cgb2dot0PropertyCarrier);
	}

	/**
	 * 
	 * 读取fasta,获取query的信息并初始化query的stateList
	 * 
	 * @title initializeQueryStateAndAlignedRef
	 * @createdDate 2024-09-18 20:57
	 * @lastModifiedDate 2024-09-18 20:57
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param tracingParameters2dot0
	 * @return
	 * @throws Exception
	 * @return Map<String,List<StateAfterMutation>>
	 */
	protected Map<String, List<StateAfterMutation>> initializeQueryStateAndAlignedRef(
			TracingParameters2dot0 tracingParameters2dot0) throws Exception {

		Map<String, List<StateAfterMutation>> queryName2StateMap = new HashMap<>();

		// =======一个分析时临时跑和树上某个节点最近的tracing========
		MinimalismNode interestedNode = carrier.getByteInformationDecoder().getInterestedNode(5078958, -100);
		queryName2StateMap.put("CGB5078958", interestedNode.getStates());
		
		return queryName2StateMap;
	}




	protected void iterate2Trace(MinimalismNode node, int ambiguousNucletideStrategy, int numOfRecords2Keep,
			List<StateAfterMutation> queryStates, String queryName, DirectGridBasedTreeGenerater currentTreeGenerater,
			boolean checkFiltered, TopElementFinder<SimpleTracingResultRecord> topElementFinder) {
		calculateMismatch(node, ambiguousNucletideStrategy, queryStates, queryName, checkFiltered, topElementFinder);

		MinimalismNode[] children = node.children;
		if (children != null) {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {
				if (!children[i].cgbid.getSimpleIDString().equals("2437061.3053091")) {
					iterate2Trace(children[i], ambiguousNucletideStrategy, numOfRecords2Keep, queryStates, queryName,
							currentTreeGenerater, checkFiltered, topElementFinder);
				}

			}
		}
	}




}
