package genBrowser2.sample;

import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.server.ByteInformationDecoder;

/**
 * 
 * Tracing使用的专有TreeGenerater，会保证SelfSelectedNodes都被抽出
 * 
 * @title DirectGridBasedTreeGeneraterWithOperationForTracing
 * @createdDate 2023-04-14 11:42
 * @lastModifiedDate 2023-04-14 11:42
 * @author yjn
 * @since 1.7
 *
 */
public class DirectGridBasedTreeGeneraterWithOperationForTracing extends DirectGridBasedTreeGeneraterWithOperation1 {

	public DirectGridBasedTreeGeneraterWithOperationForTracing(ByteInformationDecoder byteInformationParser) {
		super(byteInformationParser);

	}

	@Override
	protected void iteration2markSampleFlagAHeadOfTime(MinimalismNode node) {
		super.iteration2markSampleFlagAHeadOfTime(node);

		// 所有子选中的节点全部抽出
		if (opts.userSelfSelectedNodes.contains(node.cgbid)) {
			node.sampledFlag = true;
		}

	}

}
