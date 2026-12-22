package genBrowser2.server.coldchain;

import java.awt.Dimension;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;

import egps.common.gui.dialog.SwingDialog;
import egps.module.ncov.model.Tuple;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.gui.filter.LeftDataOperationPanel2dot0;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.model.minimalism.OperationUtil;
import genBrowser2.sample.DirectGridBasedTreeGenerater;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithFullOperations;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithFullOperationsForTracing;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithOperation1;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithOperationForTracing;
import genBrowser2.server.ByteInformationDecoder;
import genBrowser2.server.CGB2dot0PropertyCarrier;
import genBrowser2.server.ReturnInformationHeaderEm;
import genBrowser2.server.getsampletree.SampleCalculateHelper;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;

/**
 * 
 * CGB2.0后端运行的检测冷链的计算类
 * 
 * @title ColdChainDetectionRunner2dot0
 * @createdDate 2023-05-09 18:56
 * @lastModifiedDate 2023-05-09 18:56
 * @author yjn
 * @since 1.7
 *
 */
public class ColdChainDetectionRunner2dot0 {

	private final CGB2dot0PropertyCarrier carrier;
	SampleCalculateHelper sampleCalculateHelper;
	
	

	public ColdChainDetectionRunner2dot0(CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier) {
		this.carrier = cgb2dot0PropertyCarrier;
		sampleCalculateHelper = cgb2dot0PropertyCarrier.getSampleCalculateHelper();
	}

	private ColdChainDetectionResults coldChainDetection(NCov19Data<GraphicsNode> sarsCov2Data,
			ColdChainDetectionParameters2dot0 coldChainDetectionParameters) throws Exception {
		SampleParameters sampleParameters = coldChainDetectionParameters.getSampleParameters();

		ColdChainDetectionResults results = new ColdChainDetectionResults();
		MinimalismNode root = carrier.getPermanentResult().root;

		// ======== 1. 根据SampleParameters获取总体树（总体树可能经历过过滤）================

		// 根据sampleParameters获取新的根
		Dimension dimension = new Dimension();
		dimension.width = (int) (sampleParameters.width * 0.01 * sampleParameters.x_axix_one_pix_per_node);
		dimension.height = (int) (sampleParameters.height * 0.01 * sampleParameters.y_axix_one_pix_per_node);
		CGBID queryCgbid = CGBID.build(sampleParameters.CGBID);
		int firstID = queryCgbid.getFirstID();
		int secondID = queryCgbid.getSecondID();

		// 获取感兴趣的子树的根
		ByteInformationDecoder byteInformationDecoder = carrier.getByteInformationDecoder();
		MinimalismNode novelRoot = byteInformationDecoder.getInterestedNode(firstID, secondID);

		// *注意这里也使用了针对tracing的treeGenerator,因为一样要保证自选中节点都抽出
		DirectGridBasedTreeGenerater treeGeneraterNoUserOperation = new DirectGridBasedTreeGenerater(
				byteInformationDecoder);
		DirectGridBasedTreeGeneraterWithOperationForTracing treeGeneraterWithUserOperation1 = new DirectGridBasedTreeGeneraterWithOperationForTracing(
				byteInformationDecoder);
		DirectGridBasedTreeGeneraterWithFullOperationsForTracing treeGeneraterWithUserOperationFull = new DirectGridBasedTreeGeneraterWithFullOperationsForTracing(
				byteInformationDecoder);
		Triple<DirectGridBasedTreeGenerater, DirectGridBasedTreeGeneraterWithOperationForTracing, DirectGridBasedTreeGeneraterWithFullOperationsForTracing> branchAsTimeTreeGenerater = Triple
				.of(treeGeneraterNoUserOperation, treeGeneraterWithUserOperation1, treeGeneraterWithUserOperationFull);
		/**
		 * 这里可以分成两类抽样器，有过滤操作和没有过滤操作的,没有过滤操作就直接搜索传入的novelRoot即可。
		 * 在下面的判定语句中需要根据两类情况完成如下几件事情： 1. 选择树生成器。 2.如果是进行过滤的需要打上valide标签
		 */
		DirectGridBasedTreeGenerater currentTreeGenerater = null;

		if (sampleParameters.hasFilterOrCollapseOperations()) {
			// 选择树生成器
			DirectGridBasedTreeGeneraterWithFullOperationsForTracing right = branchAsTimeTreeGenerater.getRight();
			sampleCalculateHelper.assembleFullOperations(sampleParameters.userOperatorRecoder,
					right.getUserOperations());
			currentTreeGenerater = right;

			// 进行过滤操作，给节点打上validate标签。
			currentTreeGenerater.filterDataWithoutSampling(novelRoot);

		} else {
			currentTreeGenerater = new DirectGridBasedTreeGenerater(byteInformationDecoder);

		}

		// =============2. 针对总体树进行coldChainDetection===============================

		String searchedCGBID = coldChainDetectionParameters.getCGBIDString();
		StringBuilder information = new StringBuilder();
		List<ColdChainRecords> coldChainDetectionResultRecords = new ArrayList<ColdChainRecords>();
		String[] split = searchedCGBID.split(";");
		for (String string : split) {
			boolean findNoMutatePath;
			List<String> noMutatePath = new ArrayList<String>();
			if (sampleParameters.hasFilterOrCollapseOperations()) {
				findNoMutatePath = findNoMutatePathWithOperation(root, string, noMutatePath);
			}else {
				findNoMutatePath = findNoMutatePath(root, string, noMutatePath);
			}
			

			if (!findNoMutatePath) {
				information.append("Message: Sorry, cannot found any nodes with " + searchedCGBID + ".");
			}
			if (noMutatePath.size() == 0) {
				information.append("Message: Sorry, cannot found any nodes same with " + searchedCGBID + ".");
			}

			ColdChainRecords r = new ColdChainRecords();
			r.setCGBID(string);
			r.setNoMutatePathList(noMutatePath);
			coldChainDetectionResultRecords.add(r);
		}

		// =============3.生成要返回的树=============================================
		// 叶子数量少于NO_NEEDTO_SAMPLE_CRITERION时，直接返回总体树。当数量多时，将冷链记录追加到SelfSelectedNodes参数中，在进行抽样。
		if (root.nodeSize >= currentTreeGenerater.NO_NEEDTO_SAMPLE_CRITERION) {

			// 大于NO_NEEDTO_SAMPLE_CRITERION时，将Tracing后记录追加到SelfSelectedNodes参数中，再进行抽样。这样保证这些targets一定被抽出。
			String[] orignalSelfSelectedNode = sampleParameters.getUserOperatorRecoder().getSelfSelectedNodes();

			List<String> allNoMutatePathList = new ArrayList<String>();
			for (ColdChainRecords r : coldChainDetectionResultRecords) {
				allNoMutatePathList.add(r.getCGBID());
				allNoMutatePathList.addAll(r.getNoMutatePathList());
			}

			String[] selfSelectedNodesPlusColdChainDetectionTarget;
			int orignalSelfSelectedNodeArrayLength = 0;
			if (orignalSelfSelectedNode != null) {
				orignalSelfSelectedNodeArrayLength = orignalSelfSelectedNode.length;
				selfSelectedNodesPlusColdChainDetectionTarget = new String[orignalSelfSelectedNodeArrayLength
						+ allNoMutatePathList.size()];
			} else {
				selfSelectedNodesPlusColdChainDetectionTarget = new String[allNoMutatePathList.size()];
			}
			for (int i = 0; i < orignalSelfSelectedNodeArrayLength; i++) {
				selfSelectedNodesPlusColdChainDetectionTarget[i] = orignalSelfSelectedNode[i];
			}
			for (int i = 0; i < allNoMutatePathList.size(); i++) {
				selfSelectedNodesPlusColdChainDetectionTarget[orignalSelfSelectedNodeArrayLength
						+ i] = allNoMutatePathList.get(i);
			}
			// 要记得重新设置一下，因为重新new了数组，不是引用
			sampleParameters.getUserOperatorRecoder()
					.setSelfSelectedNodes(selfSelectedNodesPlusColdChainDetectionTarget);

		}

		// 根据新的SampleParameters重新赋值树生成器
		if (sampleParameters.hasFilterOrCollapseOperations()) {
			DirectGridBasedTreeGeneraterWithFullOperationsForTracing right = branchAsTimeTreeGenerater.getRight();
			sampleCalculateHelper.assembleFullOperations(sampleParameters.userOperatorRecoder,
					right.getUserOperations());
			currentTreeGenerater = right;
		} else if (sampleParameters.hasUserMarkRecords()) {
			DirectGridBasedTreeGeneraterWithOperationForTracing middle = branchAsTimeTreeGenerater.getMiddle();
			sampleCalculateHelper.assembleFullOperations(sampleParameters.userOperatorRecoder,
					middle.getUserOperations());
			currentTreeGenerater = middle;
		} else {
			currentTreeGenerater = new DirectGridBasedTreeGenerater(byteInformationDecoder);
		}

		SampleResults sampleResults = currentTreeGenerater.sample(dimension, firstID, secondID);

		results.setSampleResults(sampleResults);
		results.setCGBID4ResultsNode(coldChainDetectionResultRecords);

		if (information.length() == 0) {
			results.setInformation(ReturnInformationHeaderEm.SUCCESS.getInforHeader());
		} else {
			results.setInformation(information.toString());
		}
		return results;

	}

	/**
	 * 
	 * 返回ColdChainDetectionResults。同时如果outputStream不为空，则会将结果文件写入outputStream
	 * 
	 * @title getColdChainDetectionResults
	 * @createdDate 2023-05-12 10:05
	 * @lastModifiedDate 2023-05-12 10:05
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param sarsCov2Data
	 * @param coldChainDetectionParameters
	 * @param outputStream
	 * @return
	 * @throws Exception
	 * @return ColdChainDetectionResults
	 */
	public ColdChainDetectionResults getColdChainDetectionResults(NCov19Data<GraphicsNode> sarsCov2Data,
			ColdChainDetectionParameters2dot0 coldChainDetectionParameters, OutputStream outputStream)
			throws Exception {

		ColdChainDetectionResults results = coldChainDetection(sarsCov2Data, coldChainDetectionParameters);

		SampleResults sampleResults = results.getSampleResults();
		SampleParameters sampleParameters = coldChainDetectionParameters.getSampleParameters();

		final int branchLengthTypeIsTime = 0;
		boolean isBranchTypeIsTime = sampleParameters.userOperatorRecoder
				.getBranchLegthType() == branchLengthTypeIsTime;
		sampleResults.setDataUpdateDate(sarsCov2Data.getDate());

		// 现在树的根是CGB1.3
		// 外群不加了，这个让客户端自己去处理吧
		// 导出为接口文件
		if (outputStream != null) {
			// 如果没有输出流的话，那么就不输出
			try {
				sampleCalculateHelper.exportColdChainDetectionResults2client(sarsCov2Data, isBranchTypeIsTime,
						outputStream, results);
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

		return results;
	}

	private boolean findNoMutatePath(MinimalismNode root, String CGBID, List<String> nodeInNoMutatePath) {

		Function<MinimalismNode, Boolean> action = node -> {
			if (CGBID.equals(node.cgbid.toString())) {
				return true;
			}
			return false;
		};

		Optional<MinimalismNode> pickNodeByCGBID = carrier.getPermanentResult().fastIterateTree2getNode(action);

		if (pickNodeByCGBID.isPresent()) {
			MinimalismNode[] children = pickNodeByCGBID.get().children;
			if (children != null) {
				for (MinimalismNode child : children) {
					recursiveToFindNoMutatePath(child, nodeInNoMutatePath);
				}
			}

			return true;
		} else {
			return false;
		}

	}

	private void recursiveToFindNoMutatePath(MinimalismNode node, List<String> nodeInNoMutatePath) {
		boolean empty = node.getMutations().isEmpty();
		if (empty) {
			nodeInNoMutatePath.add(node.cgbid.toString());
		}

		MinimalismNode[] children = node.children;

		if (empty && children != null) {
			for (MinimalismNode child : children) {
				recursiveToFindNoMutatePath(child, nodeInNoMutatePath);
			}
		}

	}
	
	/**
	 * 
	 * 该方法用于有用户操作时，调用前需要先给节点打validate标签，然后通过validate标签进行判定。
	 *  
	 * @title findNoMutatePathWithOperation
	 * @createdDate 2023-05-12 20:14
	 * @lastModifiedDate 2023-05-12 20:14
	 * @author yjn
	 * @since 1.7
	 *   
	 * @param root
	 * @param CGBID
	 * @param nodeInNoMutatePath
	 * @return
	 * @return boolean
	 */
	private boolean findNoMutatePathWithOperation(MinimalismNode root, String CGBID, List<String> nodeInNoMutatePath) {

		Function<MinimalismNode, Boolean> action = node -> {
			if (CGBID.equals(node.cgbid.toString())&&node.isValidateNode()) {
				return true;
			}
			return false;
		};

		Optional<MinimalismNode> pickNodeByCGBID = carrier.getPermanentResult().fastIterateTree2getNode(action);

		if (pickNodeByCGBID.isPresent()) {
			MinimalismNode[] children = pickNodeByCGBID.get().children;
			if (children != null) {
				for (MinimalismNode child : children) {
					recursiveToFindNoMutatePathWithOperation(child, nodeInNoMutatePath);
				}
			}

			return true;
		} else {
			return false;
		}

	}

	private void recursiveToFindNoMutatePathWithOperation(MinimalismNode node, List<String> nodeInNoMutatePath) {
		boolean empty = node.getMutations().isEmpty();
		if (empty&&node.isValidateNode()) {
			nodeInNoMutatePath.add(node.cgbid.toString());
		}

		MinimalismNode[] children = node.children;

		if (empty && children != null) {
			for (MinimalismNode child : children) {
				recursiveToFindNoMutatePath(child, nodeInNoMutatePath);
			}
		}

	}

}
