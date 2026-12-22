package genBrowser2.server.decoder;

import java.time.LocalDate;

import egps.common.util.EGPSStringUtil;
import egps.module.ncov.model.structure.BaseNCov19NodeCoderDecoder;
import egps.module.ncov.model.structure.IOEncapsulator;
import genBrowser2.sample.SampleNode;

/**
 * 
 * 简化属性后的内节点的解码编码器
 * 
 * @title InternalNodeCodeDecoder2dotWithSimplifiedProperity
 * @createdDate 2022-10-10 14:14
 * @lastModifiedDate 2022-10-10 14:14
 * @author yjn
 * @since 1.7
 * 
 * @param <T>
 */
public class InternalNodeCodeDecoder2dot0WithSimplifiedProperity<T extends SampleNode>
		extends BaseNCov19NodeCoderDecoder<T> {

	protected static final int INDEX_BRANCH_LENGTH = 0;
	private static final int INDEX_SIZE = 1;
	private static final int INDEX_NUMOFCHILDREN = 2;
	private static final int INDEX_CGBID = 3;

	private boolean isBranchTypeIsTime = true;

	/**
	 * 这个构造方式是给导出的时候用的，这个时候不需要创建节点
	 */
	public InternalNodeCodeDecoder2dot0WithSimplifiedProperity() {
		super(null);
	}

	public InternalNodeCodeDecoder2dot0WithSimplifiedProperity(LocalDate[] localDatePool, Class<T> clzToCreateNode) {
		super(clzToCreateNode);
		this.localDatePool = localDatePool;
	}

	public void setBranchTypeIsTime(boolean isBranchTypeIsTime) {
		this.isBranchTypeIsTime = isBranchTypeIsTime;
	}

	/**
	 * <pre>
	 * 
	 * 枝长:size:numOfChildren:CGBID
	 * 0    1      2       3
	 * 3个 冒号, 4个元素
	 * 
	 * </pre>
	 */
	@Override
	public void parseNode(T node, String str) {

		// =====================================这是分割字符串的方法===End
		String[] split = EGPSStringUtil.split(str, COLON, 4);

		//没有日期信息就跳出
		String dateString = split[INDEX_BRANCH_LENGTH];
		if (dateString.isEmpty()) {
			return;
		}

		if (isBranchTypeIsTime) {
			LocalDate parse = IOEncapsulator.getDateAccording2daysDiffWithReferencedDate(Integer.parseInt(dateString));
			node.setLocalDate(parse);
		} else {
			node.setRealBranchLength(Integer.parseInt(dateString));
		}

		node.setSize(Integer.parseInt(split[INDEX_SIZE]));

		node.setNumOfChildren(Integer.parseInt(split[INDEX_NUMOFCHILDREN]));

		String string = split[INDEX_CGBID];
		int indexOfDot = 1;
		while (indexOfDot < string.length()) {
			if (string.charAt(indexOfDot) == '.') {
				break;
			}
			indexOfDot++;
		}
		node.setCgbIDFirst(Integer.parseInt(string.substring(0, indexOfDot)));
		node.setCgbIDLast(Integer.parseInt(string.substring(indexOfDot + 1)));
	}

	@Override
	public String codeNode(T inputNode) {
		throw new UnsupportedOperationException();
	}

}
