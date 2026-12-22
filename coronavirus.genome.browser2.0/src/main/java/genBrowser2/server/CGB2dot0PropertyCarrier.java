package genBrowser2.server;

import java.awt.Dimension;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.tuple.Triple;

import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import genBrowser2.gui.main.ImportDataDialog2dot0;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.model.minimalism.OperationUtil;
import genBrowser2.model.minimalism.WholeGenomeRecover4MinimalismNode;
import genBrowser2.sample.DirectGridBasedTreeGenerater;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithFullOperations;
import genBrowser2.sample.DirectGridBasedTreeGeneraterWithOperation1;
import genBrowser2.sample.TreeNodePropertyInitializer;
import genBrowser2.server.coldchain.ColdChainDetectionParameters2dot0;
import genBrowser2.server.coldchain.ColdChainDetectionResults;
import genBrowser2.server.coldchain.ColdChainDetectionRunner2dot0;
import genBrowser2.server.getbatchinfo.NovelMutationFrequencyCalculator;
import genBrowser2.server.getsampletree.SampleCalculateHelper;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;
import genBrowser2.server.tracing.TracingParameters2dot0;
import genBrowser2.server.tracing.TracingResults;
import genBrowser2.server.tracing.TracingRunner2dot0;
import genBrowser2.server.tracing.TracingRunner2dot0MultipleClade;

/**
 * 
 * 专门负责后端的相关的属性和操作的类。如果是从本地读取的接口文件获得内存树则需要使用该类。
 * 
 * @title CGB2dot0PropertyCarrier
 * @createdDate 2022-09-28 20:15
 * @lastModifiedDate 2022-09-28 20:15
 * @author
 * @since 1.7
 *
 */
public class CGB2dot0PropertyCarrier {

	private CGB2ParsedResult permanentResult;
	private ByteInformationDecoder byteInformationDecoder;

	private NCov19Data<GraphicsNode> sarsCov2Data = new NCov19Data<>();

	private WholeGenomeRecover4MinimalismNode recover = new WholeGenomeRecover4MinimalismNode();

	private Logger logger = Logger.getLogger(ImportDataDialog2dot0.class.getName());

	private SampleCalculateHelper sampleCalculateHelper = new SampleCalculateHelper();
	private Triple<DirectGridBasedTreeGenerater, DirectGridBasedTreeGeneraterWithOperation1, DirectGridBasedTreeGeneraterWithFullOperations> branchAsTimeTreeGenerater;

	private Dimension dimension = new Dimension();

	private DirectGridBasedTreeGenerater currentTreeGenerater = null;

	public static final SampleParameters SAMPLEPARAMETERS_FOR_THE_FIRST_TIME = new SampleParameters();

	private NovelMutationFrequencyCalculator novelMutationFreqCalculator = new NovelMutationFrequencyCalculator();
	private ColdChainDetectionRunner2dot0 coldChainDetectionRunner2dot0 = new ColdChainDetectionRunner2dot0(this);

	private boolean isMutationPreparedForCalculation = false;

	public CGB2dot0PropertyCarrier() {
		SAMPLEPARAMETERS_FOR_THE_FIRST_TIME.height = 400;
		SAMPLEPARAMETERS_FOR_THE_FIRST_TIME.width = 400;
	}

	/**
	 * 
	 * 从字节数组获取包含树的NCov19Data对象，过程中也进行了一个抽样
	 * 
	 * @title firstStepToImportDataFromByteArray
	 * 
	 * @param mainDataFileArray
	 * @param accessionNumberArray
	 * @return
	 * @return NCov19Data<SampleNode>
	 * @throws Exception
	 */
	public SampleResults parseAndImportDataFromByteArray(byte[] mainDataFileArray, byte[] accessionNumberArray)
			throws Exception {
		FastCGBDataParser fastCGBDataParser = new FastCGBDataParser();

		fastCGBDataParser.firstStep2parseAccessionNumberFileBytes(accessionNumberArray);

		CGB2ParsedResult result = fastCGBDataParser.secondStep2parseMainDataFileBytes(mainDataFileArray);
		this.permanentResult = result;
		sarsCov2Data.setMutationRateString(fastCGBDataParser.mutationStringBody);
		sarsCov2Data.setConstrainedFromLocation(fastCGBDataParser.constrainedFromLocation);
		sarsCov2Data.setConstrainedToLocation(fastCGBDataParser.constrainedToLocation);

		LocalDate dateAccording2daysDiffWithReferencedDate = IOEncapsulator
				.getDateAccording2daysDiffWithReferencedDate(fastCGBDataParser.dataUpdateAfterRef);
		sarsCov2Data.setDate(dateAccording2daysDiffWithReferencedDate);

		byteInformationDecoder = new ByteInformationDecoder(result);

		DirectGridBasedTreeGenerater treeGeneraterNoUserOperation = new DirectGridBasedTreeGenerater(
				byteInformationDecoder);
		DirectGridBasedTreeGeneraterWithOperation1 treeGeneraterWithUserOperation1 = new DirectGridBasedTreeGeneraterWithOperation1(
				byteInformationDecoder);
		DirectGridBasedTreeGeneraterWithFullOperations treeGeneraterWithUserOperationFull = new DirectGridBasedTreeGeneraterWithFullOperations(
				byteInformationDecoder);
		branchAsTimeTreeGenerater = Triple.of(treeGeneraterNoUserOperation, treeGeneraterWithUserOperation1,
				treeGeneraterWithUserOperationFull);

		TreeNodePropertyInitializer treeNodePropertyInitializer = new TreeNodePropertyInitializer(
				treeGeneraterNoUserOperation);

		treeNodePropertyInitializer.checkInitialization(result.root);
		logger.info("Start to import data from external interface files.");

		/**
		 * 赋值 name 和 accession number
		 */

		logger.info("Finish assembeling accession numbers. Start to sample tree.");

//		List<GraphicsNode> leaves = EvolNodeUtil.getLeaves(sampleTree);
//		int size = leaves.size();
//		logger.log(Level.WARNING, "Sampled {0} leaves for first seeing", size);
//		if (size < 4) {
//			throw new InputMismatchException("Sorry, your dimension is two small, the sampled leaves less than 4.");
//		}

//		sarsCov2Data.setRootNode(sampleTree);
		SampleResults ret = sampleTree4WebQuery(SAMPLEPARAMETERS_FOR_THE_FIRST_TIME, null);
		ret.setDataUpdateDate(sarsCov2Data.getDate());
		logger.info("Accomplish the internal calculation process. Please wait to see the GUI");

		// yudalang: 开启一条独立的线程去计算每个节点的状态
		// DEBUG
		new Thread() {
			@Override
			public void run() {

				logger.config("Start to calculate node states.");

				iterateTree2getStatesMap();

				treeNodePropertyInitializer.initializeBranchLengthOfMutation(result.root);

				logger.log(Level.INFO,
						"Finish to calculate node states in thread ".concat(Thread.currentThread().toString()));

				isMutationPreparedForCalculation = true;
			};
		}.start();

		return ret;
	}

	public void iterateTree2getStatesMap() {
		MinimalismNode rootNotIncludeOutgroup = permanentResult.root;
		recover.iterateTree2getStatesMap(rootNotIncludeOutgroup);
	}

	/**
	 * 服务1: 包含过滤等操作的进化树抽样服务
	 * 
	 * @param sampleParameters
	 * @param outputStream
	 * @return
	 * @throws Exception
	 */
	public SampleResults sampleTree4WebQuery(SampleParameters sampleParameters, OutputStream outputStream)
			throws Exception {

		// 激活画布调节的因子参数，现在采用最简单的方式来处理
		dimension.width = (int) (sampleParameters.width * 0.01 * sampleParameters.x_axix_one_pix_per_node);
		dimension.height = (int) (sampleParameters.height * 0.01 * sampleParameters.y_axix_one_pix_per_node);

		CGBID queryCgbid = CGBID.build(sampleParameters.CGBID);

		int firstID = queryCgbid.getFirstID();
		int secondID = queryCgbid.getSecondID();

//		System.out.println("Note this sampler is packaged at 20230110.");

		// DEBUG 每次我懒得启动整个程序了
//		DirectGridBasedTreeGenerater treeGeneraterNoUserOperation = new DirectGridBasedTreeGenerater(
//				byteInformationDecoder);
//		DirectGridBasedTreeGeneraterWithOperation1 treeGeneraterWithUserOperation1 = new DirectGridBasedTreeGeneraterWithOperation1(
//				byteInformationDecoder);
//		DirectGridBasedTreeGeneraterWithFullOperations treeGeneraterWithUserOperationFull = new DirectGridBasedTreeGeneraterWithFullOperations(
//				byteInformationDecoder);
//		branchAsTimeTreeGenerater = Triple.of(treeGeneraterNoUserOperation, treeGeneraterWithUserOperation1,
//				treeGeneraterWithUserOperationFull);

		if (sampleParameters.hasFilterOrCollapseOperations()) {
			DirectGridBasedTreeGeneraterWithFullOperations right = branchAsTimeTreeGenerater.getRight();
			sampleCalculateHelper.assembleFullOperations(sampleParameters.userOperatorRecoder,
					right.getUserOperations());
			currentTreeGenerater = right;
		} else if (sampleParameters.hasUserMarkRecords()) {
			DirectGridBasedTreeGeneraterWithOperation1 middle = branchAsTimeTreeGenerater.getMiddle();
			sampleCalculateHelper.assembleFullOperations(sampleParameters.userOperatorRecoder,
					middle.getUserOperations());
			currentTreeGenerater = middle;
		} else {
			DirectGridBasedTreeGenerater left = branchAsTimeTreeGenerater.getLeft();
			currentTreeGenerater = left;
		}
		final int branchLengthTypeIsTime = 0;
		boolean isBranchTypeIsTime = sampleParameters.userOperatorRecoder
				.getBranchLegthType() == branchLengthTypeIsTime;
		currentTreeGenerater.setBranchTypeIsTime(isBranchTypeIsTime);

		// 获取抽样树
		SampleResults ret = currentTreeGenerater.sample(dimension, firstID, secondID);
		ret.setDataUpdateDate(sarsCov2Data.getDate());

		// 现在树的根是CGB1.3，这一步是为了给树加上外群
		// 外群不加了，这个让客户端自己去处理吧
		// 导出为接口文件
		if (outputStream != null) {
			// yudalang: 如果没有输出流的话，那么就不输出，直接返回sample
			// 简化属性的接口文件
			sampleCalculateHelper.exportContent2client(sarsCov2Data, ret, outputStream, isBranchTypeIsTime);
		}

		return ret;
	}

	public TracingResults getTracingResults(TracingParameters2dot0 tracingParameters2dot0, OutputStream outputStream) throws Exception{
		TracingRunner2dot0 tracingRunner2dot0;
		if (tracingParameters2dot0.getTracingMode() == 0) {
			// 启发式搜索模式，用了stop策略和multipleClade的加速策略
			tracingRunner2dot0 = new TracingRunner2dot0MultipleClade(this);
		} else {
			// 全局搜索模式
			tracingRunner2dot0 = new TracingRunner2dot0(this);

		}

		// debug专用
		// TODO
//		tracingRunner2dot0 = new TracingRunner2dot4Debug(this);

		TracingResults result = tracingRunner2dot0.getTracingResults(sarsCov2Data, tracingParameters2dot0,
				outputStream);
		return result;
	}
	
	public ColdChainDetectionResults getColdChainDetectionResults(ColdChainDetectionParameters2dot0 coldChainDetectionParameters2dot0, OutputStream outputStream) throws Exception{
		ColdChainDetectionResults results = coldChainDetectionRunner2dot0.getColdChainDetectionResults(sarsCov2Data, coldChainDetectionParameters2dot0, outputStream);
		return results;
	}

	public CGB2ParsedResult getPermanentResult() {
		return permanentResult;
	}

	/**
	 * 最后一定要调用这个方法，将一些类的属性重置.
	 */
	public void recoverTheTreeGeneraterToBeInitialStates() {
		recoverTheTreeGeneraterToBeInitialStates(permanentResult.root);
		currentTreeGenerater.clear();
	}

	/**
	 * 每次抽样完之后需要调用这个方法
	 * 
	 * @param root
	 */
	private void recoverTheTreeGeneraterToBeInitialStates(MinimalismNode root) {
		// 先把所有节点是否抽样的flag赋值为false
		permanentResult.fastIterateTree(node -> {
			node.sampledFlag = false;
			// 第一种和第二种抽样都不需要用到validateNode属性
			// 第三种抽样需要用到的时候，需要初始化的值为false
			node.setValidateNode(false);
			node.validateNode4next = false;
			if (node.children != null) {
				node.isCollapsed = false;
			}
		});
	}

	public ByteInformationDecoder getByteInformationDecoder() {
		return byteInformationDecoder;
	}

	public List<String> getClusterOfLeafNodeInformation(String cgbID) {
		Optional<MinimalismNode> value = obtainNodeAccording2cgbIDString(cgbID);

		if (!value.isPresent()) {
			return Collections.emptyList();
		}

		List<MinimalismNode> leafNodes = new ArrayList<>();
		OperationUtil.fastIterateTree(value.get(), node -> {
			if (node.children == null) {
				leafNodes.add(node);
			}
		});
		return sampleCalculateHelper.exportLeafInformationsWithZipFormat(leafNodes, getByteInformationDecoder());
	}

	public List<String> getNodeMutationInformation(String cgbID) {
		Optional<MinimalismNode> value = obtainNodeAccording2cgbIDString(cgbID);

		if (!value.isPresent()) {
			return Collections.emptyList();
		}
		return sampleCalculateHelper.exportNodeMutationInformation(value.get());
	}

	public double[] getSubTreeMutationFrequency(String cgbID) {
		Optional<MinimalismNode> value = obtainNodeAccording2cgbIDString(cgbID);

		if (value == null) {
			return new double[0];
		}

		List<MinimalismNode> leafNodes = new ArrayList<>(1 << 21);
		OperationUtil.fastIterateTree(value.get(), node -> {
			if (node.children == null) {
				leafNodes.add(node);
			}
		});
		return novelMutationFreqCalculator.calculateWholeGenomeLocusFrequency(leafNodes);
	}

	protected Optional<MinimalismNode> obtainNodeAccording2cgbIDString(String cgbID) {
		CGBID queryCgbid = CGBID.build(cgbID);

		int firstID = queryCgbid.getFirstID();
		int secondID = queryCgbid.getSecondID();

		Function<MinimalismNode, Boolean> action = m -> {
			CGBID cgbid2 = m.cgbid;
			if (cgbid2.getFirstID() == firstID && cgbid2.getSecondID() == secondID) {
				return true;
			}
			return false;
		};
		Optional<MinimalismNode> value = permanentResult.fastIterateTree2getNode(action);
		return value;
	}

	public boolean isMutationPreparedForCalculation() {
		return isMutationPreparedForCalculation;
	}
	public Triple<DirectGridBasedTreeGenerater, DirectGridBasedTreeGeneraterWithOperation1, DirectGridBasedTreeGeneraterWithFullOperations> getBranchAsTimeTreeGenerater() {
		return branchAsTimeTreeGenerater;
	}
	
	public SampleCalculateHelper getSampleCalculateHelper() {
		return sampleCalculateHelper;
	}

	public static void main(String[] args) throws Exception {
		CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier = new CGB2dot0PropertyCarrier();

		String main = "/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_10Oct.out/4appending2/tiaozheng2/1025_0/mainDataFile_1025_0.txt";
		String acc = "/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_10Oct.out/4appending2/tiaozheng2/1025_0/accessionNumbers_1025_0.txt";
//		String main = "/Users/yudalang/git/Coronavirus-genome-browser/coronavirus.genome.browser2.0/src/genBrowser2/resource/mainDataFile.test.min.txt";
//		String acc = "/Users/yudalang/git/Coronavirus-genome-browser/coronavirus.genome.browser2.0/src/genBrowser2/resource/accessionNumbers.test.min.txt";

		cgb2dot0PropertyCarrier.parseAndImportDataFromByteArray(Files.readAllBytes(Paths.get(main)),
				Files.readAllBytes(Paths.get(acc)));
	}
}
