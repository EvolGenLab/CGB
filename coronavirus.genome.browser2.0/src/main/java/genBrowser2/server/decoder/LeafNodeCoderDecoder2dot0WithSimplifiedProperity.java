package genBrowser2.server.decoder;

import java.time.LocalDate;
import java.util.Map;

import egps.common.util.EGPSStringUtil;
import egps.module.ncov.model.structure.BaseNCov19NodeCoderDecoder;
import egps.module.ncov.model.structure.IOEncapsulator;
import genBrowser2.sample.SampleNode;

/**
 * 
 * 简化属性后的叶子节点的解码编码器
 * 
 * @title LeafNodeCoderDecoder2dotWithSimplifiedProperties
 * @createdDate
 * @lastModifiedDate 2022-10-10 09:28
 * @author
 * @since 1.7
 *
 */
public class LeafNodeCoderDecoder2dot0WithSimplifiedProperity<T extends SampleNode>
		extends BaseNCov19NodeCoderDecoder<T> {

	protected static final int INDEX_BRANCH_LENGTH = 1;
	private static final int INDEX_COUNTRY_CODE = 2;

	private InternalNodeCodeDecoder2dot0WithSimplifiedProperity<T> internalNodeCodeDecoder2dot0WithSimplifiedProperity = new InternalNodeCodeDecoder2dot0WithSimplifiedProperity<>();

	private boolean isBranchTypeIsTime = true;

	/**
	 * 这个构造方式是给导出的时候用的，这个时候不需要创建节点
	 * 
	 * @param leafNameIndexMap
	 */
	public LeafNodeCoderDecoder2dot0WithSimplifiedProperity(Map<String, Integer> leafNameIndexMap) {
		super(null);
	}

	public LeafNodeCoderDecoder2dot0WithSimplifiedProperity(LocalDate[] localDatePool, Class<T> clzToCreateNode) {
		super(clzToCreateNode);
		this.localDatePool = localDatePool;
	}

	public void setBranchTypeIsTime(boolean isBranchTypeIsTime) {
		this.isBranchTypeIsTime = isBranchTypeIsTime;
	}

	@Override
	public String codeNode(T inputNode) {
		throw new UnsupportedOperationException();
	}

	@Override
	public void parseNode(T node, String str) {
		// 节点索引号:枝长:国家代码
		// 0 : 1 2
		String[] split = EGPSStringUtil.split(str, COLON, 4);

		final int INDEX_CGBID = 3;
		if (split[INDEX_CGBID] == null) {
			// This leaf.
			// 第一个是CGBID，也就是索引
			node.setName(split[INDEX_NAME]);

			node.setCgbIDFirst(Integer.parseInt(node.getName()));

			// 第二个是枝长
			String dateString = split[INDEX_BRANCH_LENGTH];
			if (dateString.isEmpty()) {
				// 这说明是外群，所以直接return即可
				return;
			}
			if (isBranchTypeIsTime) {
				LocalDate parse = IOEncapsulator
						.getDateAccording2daysDiffWithReferencedDate(Integer.parseInt(dateString));
				node.setLocalDate(parse);
			} else {
				node.setRealBranchLength(Integer.parseInt(dateString));
			}

			// 第三个是国家代码
			node.setCountryCode(Integer.parseInt(split[INDEX_COUNTRY_CODE]));

			// 注意设置size属性
			node.setSize(1);
		} else {
			// This is collapsed internal node.

			internalNodeCodeDecoder2dot0WithSimplifiedProperity.parseNode(node, str);
			// 现在还不能判定它是否是折叠的节点
			// node.setCollapse(true);
			// 因为内节点也会被网格化抽出来
			// 这个属性将会在 GenBrowser2ContentPanel类的 initializeSampleResultProperties方法中设置
			// 该过程同套上外群，染色，标注红色等操作一起进行。
		}

	}
}
