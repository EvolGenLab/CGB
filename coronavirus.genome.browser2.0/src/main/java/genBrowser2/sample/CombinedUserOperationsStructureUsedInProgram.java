package genBrowser2.sample;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.lang3.tuple.Pair;

import egps.module.ncov.model.structure.CGBID;
import genBrowser2.server.ByteInformationDecoder;

public class CombinedUserOperationsStructureUsedInProgram {

	/**
	 * 用户折叠操作得到的记录
	 */
	public boolean hasCollapsedOperations = false;
	public Set<CGBID> userCollapsedInternalNodes = new HashSet<>();
	/**
	 * 用户选中操作得到的记录
	 */
	public boolean hasUserSelfSelectedOperations = false;
	public Set<CGBID> userSelfSelectedNodes = new HashSet<>();
//	public boolean hasUserDescendentsSelectedOperations = false;
//	public Set<CGBID> userDescendentsSelectedNodes = new HashSet<>();

	/**
	 * 用户搜索
	 */

	public List<Pair<String, Boolean>> searchCriterionList = new ArrayList<>();

	/**
	 * 用户筛选
	 */
	public boolean hasUserLeafSpecificFilterOperations = false;
	public FilterConditionLeafSpecificKeeper leafSpecificKeepCondition;

	CombinedUserOperationsStructureUsedInProgram(ByteInformationDecoder byteInformationParser) {
		leafSpecificKeepCondition = new FilterConditionLeafSpecificKeeper(byteInformationParser);
	}

	public void clear() {
		hasCollapsedOperations = false;
		userCollapsedInternalNodes.clear();
		hasUserSelfSelectedOperations = false;
		userSelfSelectedNodes.clear();
//		hasUserDescendentsSelectedOperations = false;
//		userDescendentsSelectedNodes.clear();

		searchCriterionList.clear();

		hasUserLeafSpecificFilterOperations = false;
		leafSpecificKeepCondition.clear();
	}
}
