//package genBrowser2.server.decoder;
//
//import java.time.LocalDate;
//import java.util.Map;
//
//import egps.common.util.EGPSStringUtil;
//import egps.module.ncov.model.structure.BaseNCov19NodeCoderDecoder;
//import egps.module.ncov.model.structure.IOEncapsulator;
//import genBrowser2.sample.SampleNode;
//
///**
// * 
// * 叶子节点的解码编码器
// * 
// * @title LeafNodeCoderDecoder
// * @createdDate
// * @lastModifiedDate 2022-02-22 09:28
// * @author
// * @since 1.7
// *
// */
//public class LeafNodeCoderDecoder2dot0<T extends SampleNode> extends BaseNCov19NodeCoderDecoder<T> {
//
//	protected static final int INDEX_MUTATION = 1;
//	protected static final int INDEX_DATE = 2;
//	private static final int INDEX_SEXUAL = 3;
//	private static final int INDEX_AGE = 4;
//	private static final int INDEX_COUNTRY_CODE = 5;
//	private static final int INDEX_PROVINCE = 6;
//	private static final int INDEX_AA_MUTATION = 7;
//
//	/**
//	 * 这个构造方式是给导出的时候用的，这个时候不需要创建节点
//	 * 
//	 * @param leafNameIndexMap
//	 */
//	public LeafNodeCoderDecoder2dot0(Map<String, Integer> leafNameIndexMap) {
//		super(null);
//	}
//
//	public LeafNodeCoderDecoder2dot0(LocalDate[] localDatePool, Class<T> clzToCreateNode) {
//		super(clzToCreateNode);
//		this.localDatePool = localDatePool;
//	}
//
//	@Override
//	public String codeNode(T inputNode) {
//		throw new UnsupportedOperationException();
//	}
//
//	@Override
//	public void parseNode(T node, String str) {
//		// 节点索引号:突变:采样日期:病人性别:病人年龄:国家代码:省份代 码或省份:氨基酸突变
//		// 0 : 1 2 3 4 5 6 7
//		String[] split = EGPSStringUtil.split(str, COLON, 8);
//
//		// 第一个是name的索引
//		node.setName(split[INDEX_NAME]);
//
//		// 第三个是日期
//		String dateString = split[INDEX_DATE];
//		if (dateString.isEmpty()) {
//			// 这说明是外群，所以直接return即可
//			return;
//		}
//		LocalDate parse = IOEncapsulator.getDateAccording2daysDiffWithReferencedDate(Integer.parseInt(dateString));
//		node.setLocalDate(parse);
//
//		// 第二个是突变
//		node.setMutationString(split[INDEX_MUTATION]);
//
//		// 第四个是性别
//		String sexualString = split[INDEX_SEXUAL];
//		if (sexualString.isEmpty()) {
//			node.setSexual(' ');
//		} else {
//			node.setSexual(sexualString.charAt(0));
//		}
//
//		// 第五个是年龄
//		node.setAge(getDouble(split[INDEX_AGE]));
//
//		// 第六个是国家代码
//		node.setCountryCode(Integer.parseInt(split[INDEX_COUNTRY_CODE]));
//
//		// 第七个是省份代码
//		node.setProvince(split[INDEX_PROVINCE]);
//
//		// 第八个是氨基酸突变
//		node.setAaMutationString(split[INDEX_AA_MUTATION]);
//	}
//}
