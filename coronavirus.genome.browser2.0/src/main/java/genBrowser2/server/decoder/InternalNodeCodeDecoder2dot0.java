//package genBrowser2.server.decoder;
//
//import java.time.LocalDate;
//
//import egps.common.util.EGPSStringUtil;
//import egps.module.ncov.model.structure.BaseNCov19NodeCoderDecoder;
//import egps.module.ncov.model.structure.IOEncapsulator;
//import genBrowser2.sample.SampleNode;
//
//public class InternalNodeCodeDecoder2dot0<T extends SampleNode> extends BaseNCov19NodeCoderDecoder<T> {
//
//	protected static final int INDEX_MUTATION = 0;
//	protected static final int INDEX_DATE = 1;
//	private static final int INDEX_CONFIDENCE_INTERVAL_UPWARD_OFFSET = 2;
//	private static final int INDEX_CONFIDENCE_INTERVAL_DOWNWARD_OFFSET = 3;
//	private static final int INDEX_SIZE = 4;
//	private static final int INDEX_NUM_OF_CHILDREN = 5;
//	private static final int INDEX_CGBID = 6;
//	private static final int INDEX_AA_MUTATION = 7;
//
//	
//	/**
//	 * 这个构造方式是给导出的时候用的，这个时候不需要创建节点
//	 */
//	public InternalNodeCodeDecoder2dot0() {
//		super(null);
//	}
//	
//	public InternalNodeCodeDecoder2dot0(LocalDate[] localDatePool, Class<T> clzToCreateNode) {
//		super(clzToCreateNode);
//		this.localDatePool = localDatePool;
//	}
//
//	/**
//	 * <pre>
//	 * 
//	 * 突变:推测日期:置信区间下限偏移量:置信区间上移偏移:size:numOfChildren:CGBID:氨基酸突变
//	 * 0    1      2               3             4     5            6      7
//	 * 7 个 冒号, 8个元素
//	 * 
//	 * </pre>
//	 */
//	@Override
//	public void parseNode(T node, String str) {
//
//		// =====================================这是分割字符串的方法===End
//		String[] split = EGPSStringUtil.split(str, COLON, 8);
//
//		// 第一个是突变
//		node.setMutationString(split[INDEX_MUTATION]);
//		// 第二个是日期
//		String dateString = split[INDEX_DATE];
//		if (dateString.isEmpty()) {
//			return;
//		}
//		
//		LocalDate date = IOEncapsulator.getDateAccording2daysDiffWithReferencedDate(Integer.parseInt(dateString));
//		node.setLocalDate(date);
//
//		node.setConfidenceIntervalUpwardOffset(Integer.parseInt(split[INDEX_CONFIDENCE_INTERVAL_UPWARD_OFFSET]));
//		node.setConfidenceIntervalDownwardOffset(Integer.parseInt(split[INDEX_CONFIDENCE_INTERVAL_DOWNWARD_OFFSET]));
//		
//		node.setSize(Integer.parseInt(split[INDEX_SIZE]));
//		node.setNumOfChildren(Integer.parseInt(split[INDEX_NUM_OF_CHILDREN]));
//		
//		String string = split[INDEX_CGBID];
//		int indexOfDot = 1;
//		while (indexOfDot < string.length()) {
//			if (string.charAt(indexOfDot) == '.') {
//				break;
//			}
//			indexOfDot ++;
//		}
//		node.setCgbIDFirst( Integer.parseInt(string.substring(0, indexOfDot)) );
//		node.setCgbIDLast( Integer.parseInt(string.substring(indexOfDot + 1)) );
//
//		node.setAaMutationString(split[INDEX_AA_MUTATION]);
//	}
//
//	@Override
//	public String codeNode(T inputNode) {
//		throw new UnsupportedOperationException();
//	}
//	
//
//}
