package genBrowser2.sample;

import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.server.ByteInformationDecoder;

/**
 * 
 * Tracing使用的专有TreeGenerater，会保证SelfSelectedNodes都被抽出
 * 
 * @title DirectGridBasedTreeGeneraterWithFullOperationsForTracing
 * @createdDate 2023-04-14 11:52
 * @lastModifiedDate 2023-04-14 11:52
 * @author yjn
 * @since 1.7
 *
 */
public class DirectGridBasedTreeGeneraterWithFullOperationsForTracing
		extends DirectGridBasedTreeGeneraterWithFullOperations {

	public DirectGridBasedTreeGeneraterWithFullOperationsForTracing(ByteInformationDecoder byteInformationParser) {
		super(byteInformationParser);
	}

	/**
	 * 提前对一些一定要抽出来的节点进行标记
	 * 
	 * @param node
	 */
	protected void iteration2markSampleFlagAHeadOfTime4Validae(MinimalismNode node) {
		super.iteration2markSampleFlagAHeadOfTime4Validae(node);
		if (opts.userSelfSelectedNodes.contains(node.cgbid)) {
			node.sampledFlag = true;
		}

	}
}
