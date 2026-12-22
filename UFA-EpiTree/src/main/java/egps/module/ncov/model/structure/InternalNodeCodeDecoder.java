package egps.module.ncov.model.structure;

import java.time.LocalDate;
import java.util.List;
import java.util.StringJoiner;

import egps.common.util.EGPSStringUtil;
import egps.module.evoltree.mutation.IMutation4Rec;

public class InternalNodeCodeDecoder<T extends Node4BasicNCov19> extends BaseNCov19NodeCoderDecoder<T> {

	protected static final int INDEX_MUTATION = 0;
	protected static final int INDEX_DATE = 1;
	private static final int INDEX_CONFIDENCE_INTERVAL_DOWNWARD_OFFSET = 3;
	private static final int INDEX_CONFIDENCE_INTERVAL_UPWARD_OFFSET = 2;

	public InternalNodeCodeDecoder(LocalDate[] localDatePool, Class<T> clzToCreateNode) {
		super(clzToCreateNode);
		this.localDatePool = localDatePool;
	}

	/**
	 * 这个构造方式是给导出的时候用的，这个时候不需要创建节点
	 */
	public InternalNodeCodeDecoder() {
		super(null);
	}

	@Override
	public void parseNode(T node, String str) {

		// =====================================这是分割字符串的方法===End
		String[] split = EGPSStringUtil.split(str, COLON, 4);

		// 第一个是突变
		List<IMutation4Rec> mutations = assignMutation(split[INDEX_MUTATION]);
		node.setMutations(mutations);
		// 第二个是日期
		LocalDate parse = null;
		String dateString = split[INDEX_DATE];
		if (!dateString.isEmpty()) {
			parse = parseString2date(dateString);
		}
		node.setLocalDate(parse);

		node.setConfidenceIntervalUpwardOffset(getInteger(split[INDEX_CONFIDENCE_INTERVAL_UPWARD_OFFSET]));
		node.setConfidenceIntervalDownwardOffset(getInteger(split[INDEX_CONFIDENCE_INTERVAL_DOWNWARD_OFFSET]));

	}

	@Override
	public String codeNode(Node4BasicNCov19 inputNode) {
		Node4BasicNCov19 node = (Node4BasicNCov19) inputNode;

		StringJoiner sb = new StringJoiner(":");
		// 第一个突变
		String mutations = codeStringForMutationInfor(node.getMutations());
		sb.add(mutations);

		// 第二个日期
		boolean whetherOutgroup = node.getLocalDate() == null;
		if (whetherOutgroup) {
			sb.add("");
		} else {
			String date = codeString4date(node.getLocalDate());
			sb.add(date);
		}

		// 第三个置信上限
		if (whetherOutgroup) {
			sb.add("");
		} else {
			int confidenceIntervalUpwardOffset = node.getConfidenceIntervalUpwardOffset();
			if(confidenceIntervalUpwardOffset >= 0) {
				sb.add(String.valueOf(confidenceIntervalUpwardOffset));
			}else {
				sb.add("");
			}		
		}

		// 第四个置信下限
		if (whetherOutgroup) {
			sb.add("");
		} else {
			int confidenceIntervalDownwardOffset = node.getConfidenceIntervalDownwardOffset();
			if(confidenceIntervalDownwardOffset >= 0) {
				sb.add(String.valueOf(confidenceIntervalDownwardOffset));
			}else {
				sb.add("");
			}			
		}

		return sb.toString();
	}
}
