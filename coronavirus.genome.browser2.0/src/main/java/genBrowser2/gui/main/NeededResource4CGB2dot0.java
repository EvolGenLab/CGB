package genBrowser2.gui.main;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.http.HttpEntity;
import org.apache.http.StatusLine;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.entity.mime.content.StringBody;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;

import com.alibaba.fastjson.JSON;
import com.sun.org.apache.xalan.internal.xsltc.compiler.util.InternalError;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.model.Tuple;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.NeededResource4SARSCov2;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.sample.SampleNode;
import genBrowser2.server.ByteInformationDecoder;
import genBrowser2.server.CGB2dot0PropertyCarrier;
import genBrowser2.server.HttpConnectionUtils;
import genBrowser2.server.IOEncapsulator2dot0WithSimplifiedProperity;
import genBrowser2.server.coldchain.ColdChainDetectionParameters2dot0;
import genBrowser2.server.coldchain.ColdChainDetectionResults;
import genBrowser2.server.coldchain.ColdChainParamBean;
import genBrowser2.server.getbatchinfo.BatchInforObtainer;
import genBrowser2.server.getmeta.NodeMetaData;
import genBrowser2.server.getsampletree.SampleBeanAndParametersConvetor;
import genBrowser2.server.getsampletree.SampleParamBean;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;
import genBrowser2.server.tracing.TracingParamBean;
import genBrowser2.server.tracing.TracingParameters2dot0;
import genBrowser2.server.tracing.TracingResults;

/**
 * CGB2 用来获取数据的类
 * 
 * @title NeededResource4CGB2
 * @createdDate 2022-08-10 10:26
 * @lastModifiedDate 2022-08-10 10:26
 * @author yjn
 * @since 1.7
 * 
 */
public class NeededResource4CGB2dot0 extends NeededResource4SARSCov2 {

	public static final String GLOBAL_ROOT_CGBID_STRING = "CGB1.3";

	private static CGB2dot0PropertyCarrier carrier;

	public static final SampleParameters SAMPLEPARAMETERS_FOR_THE_FIRST_TIME = CGB2dot0PropertyCarrier.SAMPLEPARAMETERS_FOR_THE_FIRST_TIME;

	private static final ExecutorService excExecutorService = Executors.newSingleThreadExecutor();
	/**
	 * 将单机版客户端用的SampleParameters实例转换成SampleParamBean
	 */
	private static SampleBeanAndParametersConvetor sampleBeanAndParametersConvetor;
	/**
	 * 为了加快速度，就常驻一个Bean
	 */
	private static SampleParamBean sampleParamBean;

//	static final String POST_URL = "http://127.0.0.1:9999/cgbrest/tree/";
	static final String POST_URL = "https://ngdc.cncb.ac.cn/cgbrest/tree/";
	static final String CHARSET_UTF_8 = "utf-8";

	private final static BatchInforObtainer batchInforObtainer = new BatchInforObtainer();

//	static CloseableHttpClient httpClient = HttpClients.createDefault();
//	static HttpPost httpPost = new HttpPost(url);

	public static int MINIMAL_NUMBER_OF_SHOW_NAME_AND_BRANCH = 999;

	static {
		SAMPLEPARAMETERS_FOR_THE_FIRST_TIME.height = 400;
		SAMPLEPARAMETERS_FOR_THE_FIRST_TIME.width = 400;
	}

	public static void executeTheAction(Runnable runnable) {
		excExecutorService.execute(runnable);
	}

	public static ExecutorService getExecutorService() {
		return excExecutorService;
	}

	/**
	 * 只有本地文件启动才会有这个Carrier
	 * 
	 * @return
	 */
	public static Optional<CGB2dot0PropertyCarrier> getCarrier() {

		return Optional.ofNullable(carrier);
	}

	/**
	 * 当软件启动的时候，进行初始化操作，产生图形界面所需要的数据结构。 注意，从本地获取和从网络获取的行为是不一样的。
	 * 
	 * Logger参数就是JDK自带的日志系统，直接赋予一个就行。
	 * 
	 * @param logger
	 * @author yudalang
	 * @return
	 */
	public static SampleResults initializeTheSoftware(Logger logger) throws Exception {

		SampleResults ret = null;
		logger.info("Start loading data, please waiting ...");

		if (isImportDataFromWeb) {
			ret = getZippedContentFromUrl(SAMPLEPARAMETERS_FOR_THE_FIRST_TIME);
		} else {
			logger.info("Run first step to generate global root in memory.");

			carrier = new CGB2dot0PropertyCarrier();
			Pair<byte[], byte[]> phylogeneticTreeDataInformationArray = bulkyZipDataReader
					.getPhylogeneticTreeDataInformationArray();
			// 这一步过程中除了转换成byte,也进行了抽样
			ret = carrier.parseAndImportDataFromByteArray(phylogeneticTreeDataInformationArray.getLeft(),
					phylogeneticTreeDataInformationArray.getRight());
			// Do not forget this recover
			carrier.recoverTheTreeGeneraterToBeInitialStates();

			// ++++++++++++++
//			CGB2dot0PropertyCarrier carrier2 = new CGB2dot0PropertyCarrier();
//			Pair<byte[], byte[]> phylogeneticTreeDataInformationArray2 = bulkyZipDataReader
//					.getPhylogeneticTreeDataInformationArray();
//			// 这一步过程中除了转换成byte,也进行了抽样
//			ret = carrier2.parseAndImportDataFromByteArray(phylogeneticTreeDataInformationArray2.getLeft(),
//					phylogeneticTreeDataInformationArray2.getRight());
//			// Do not forget this recover
//			carrier2.recoverTheTreeGeneraterToBeInitialStates();
		}

		Objects.requireNonNull(ret, "Can not obtain data from the Inte");
		return ret;
	}

	public static SampleResults sample(SampleParameters parameters) throws Exception {
		if (isImportDataFromWeb) {
			return getZippedContentFromUrl(parameters);
		} else {
			return obtainTreeFromLocalServer(parameters);
		}
	}

	private static SampleResults obtainTreeFromLocalServer(SampleParameters parameters) throws Exception {

		SampleResults ret = null;
		CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier = getCarrier().get();

		/**
		 * Can not input the original parameters to the sampleTree4WebQuery() method.
		 * Because the sampleTree4WebQuery() method will merge the search items.
		 */
		SampleParameters clone = parameters.clone();
		try {
			ret = cgb2dot0PropertyCarrier.sampleTree4WebQuery(clone, null);
		} finally {
			// 最后一定要调用这个方法，将一些类的属性重置.
			cgb2dot0PropertyCarrier.recoverTheTreeGeneraterToBeInitialStates();
		}

		return ret;
	}

	/**
	 * 
	 * 请求或本地调用Tracing服务
	 * 
	 * @title tracing
	 * @createdDate 2023-04-01 13:30
	 * @lastModifiedDate 2023-04-01 13:30
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param sampleParameters
	 * @param numberOfRecord2keep
	 * @param ambiguousNucletideStrategy
	 * @param fastaFile
	 * @return
	 * @throws Exception
	 * @return TracingResults
	 */
	public static TracingResults tracing(SampleParameters sampleParameters, int numberOfRecord2keep,
			int ambiguousNucletideStrategy, int tracingMode, File fastaFile) throws Exception {
		TracingParameters2dot0 tracingParameters2dot0 = new TracingParameters2dot0();
		tracingParameters2dot0.setNumberOfRecord2keep(numberOfRecord2keep);
		tracingParameters2dot0.setAmbiguousNucletideStrategy(ambiguousNucletideStrategy);
		tracingParameters2dot0.setFastaFile(fastaFile);
		tracingParameters2dot0.setTracingMode(tracingMode);

		if (isImportDataFromWeb) {
			tracingParameters2dot0.setSampleParameters(sampleParameters);
			return getZippedTracingContentFromUrl(tracingParameters2dot0);
		} else {

			/**
			 * Can not input the original parameters to the sampleTree4WebQuery() method.
			 * Because the sampleTree4WebQuery() method will merge the search items.
			 */
			SampleParameters clone = sampleParameters.clone();
			tracingParameters2dot0.setSampleParameters(clone);
			return obtainTracingResultsFromLocalServer(tracingParameters2dot0);
		}
	}

//	public static TracingResults getZippedTracingContentFromUrl(TracingParameters2dot0 tracingParameters2dot0)
//			throws Exception {
//
//		String json = tracingParameters2jsonString(tracingParameters2dot0.getSampleParameters(),
//				tracingParameters2dot0.getNumberOfRecord2keep(), tracingParameters2dot0.getAmbiguousNucletideStrategy(),
//				tracingParameters2dot0.getTracingMode());
//
//		File file = tracingParameters2dot0.getFastaFile();
//		CloseableHttpResponse res = HttpConnectionUtils.postToUrlWithMultipart(POST_URL.concat("tracing"), json, file);
//		InputStream in = res.getEntity().getContent();
//		TracingResults ret = IOEncapsulator2dot0WithSimplifiedProperity.parseTracingResultsFromWebServer(in,
//				tracingParameters2dot0);
//
//		res.close();
//		return ret;
//	}

	/**
	 * 
	 * 唐老师那修改服务后，新一版本的tracing服务请求。最开始会先返回任务号，根据任务号通过tracingResult服务再反复请求看结果是否运算完成。
	 * 
	 * @title getZippedTracingContentFromUrl
	 * @createdDate 2024-08-16 14:10
	 * @lastModifiedDate 2024-08-16 14:10
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param tracingParameters2dot0
	 * @return
	 * @throws Exception
	 * @return TracingResults
	 */
	public static TracingResults getZippedTracingContentFromUrl(TracingParameters2dot0 tracingParameters2dot0)
			throws Exception {
		Logger logger = Logger.getGlobal();
		String json = tracingParameters2jsonString(tracingParameters2dot0.getSampleParameters(),
				tracingParameters2dot0.getNumberOfRecord2keep(), tracingParameters2dot0.getAmbiguousNucletideStrategy(),
				tracingParameters2dot0.getTracingMode());

		File file = tracingParameters2dot0.getFastaFile();
		CloseableHttpResponse res = HttpConnectionUtils.postToUrlWithMultipart(POST_URL.concat("tracing"), json, file);
		InputStream in = res.getEntity().getContent();

		// 获取任务号
		String taskId = IOUtils.toString(in, StandardCharsets.US_ASCII);
		logger.log(Level.INFO, "Tracing taskID: {0}", taskId);
		res.close();
		// 反复定时请求结果

		Tuple<TracingResults> tracingResults = new Tuple<>(null);

		long delay = 10000; // 间隔时间，单位毫秒

		boolean keepRequest = true;

		// 设置请求头
		CloseableHttpClient httpclient = HttpClients.createDefault();
		HttpPost httpPost = new HttpPost(POST_URL.concat("tracingResult"));
		MultipartEntityBuilder create = MultipartEntityBuilder.create();

		// tracingResult唐老师那边设置的是表单的提交方式
		HttpEntity httpEntity = create.addPart("taskId", new StringBody(taskId, ContentType.DEFAULT_TEXT)).build();
		ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream((int) httpEntity.getContentLength());
		httpEntity.writeTo(byteArrayOutputStream);
		httpPost.setHeader("Content-Type", httpEntity.getContentType().getValue());
		httpPost.setEntity(httpEntity);

		while (keepRequest) {// 定时请求

			// 发送请求
			CloseableHttpResponse response2 = httpclient.execute(httpPost);

			// 判定响应状态
			StatusLine statusLine = response2.getStatusLine();
			int statusCode = statusLine.getStatusCode();
			if (statusCode != HttpURLConnection.HTTP_OK) {
				throw new IOException("Please check your Internet or check your parameters.");
			}

			// 查看响应内容
			long contentLength = response2.getEntity().getContentLength();

			// 响应内容长度不为0，任务号对应的tracing已经计算完毕


			if (contentLength > 0) { // 满足条件后跳出定时

				InputStream tracingResultIn = response2.getEntity().getContent();
//				System.out.println("返回数据流大小为：" + ServerPerformanceTest.getInputStreamSize(tracingResultIn) + "KB");
//				System.out.println(ServerPerformanceTest.getInputStreamSize(tracingResultIn));

				tracingResults.setElement(IOEncapsulator2dot0WithSimplifiedProperity
						.parseTracingResultsFromWebServer(tracingResultIn, tracingParameters2dot0));

				tracingResultIn.close();

				keepRequest = false;
				break;
			}

			try {
				// 休眠，减少CPU使用率
				Thread.sleep(delay);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt(); // 重置中断状态
				System.out.println("任务被中断");
				break;
			}
		}

		return tracingResults.getElement();
	}

	public static TracingResults obtainTracingResultsFromLocalServer(TracingParameters2dot0 tracingParameters2dot0)
			throws Exception {
		TracingResults ret = null;
		CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier = getCarrier().get();

		try {
			ret = cgb2dot0PropertyCarrier.getTracingResults(tracingParameters2dot0, null);
		} finally {
			// 最后一定要调用这个方法，将一些类的属性重置.
			cgb2dot0PropertyCarrier.recoverTheTreeGeneraterToBeInitialStates();
		}

		return ret;
	}

	/**
	 * 
	 * 请求或本地调用冷链检测服务
	 * 
	 * @title coldChainDetection
	 * @createdDate 2023-05-10 13:25
	 * @lastModifiedDate 2023-05-10 13:25
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param sampleParameters
	 * @param CGBID
	 * @return
	 * @throws Exception
	 * @return ColdChainDetectionResults
	 */
	public static ColdChainDetectionResults coldChainDetection(SampleParameters sampleParameters, String CGBID)
			throws Exception {
		ColdChainDetectionParameters2dot0 coldChainDetectionParameters2dot0 = new ColdChainDetectionParameters2dot0();
		coldChainDetectionParameters2dot0.setCGBIDString(CGBID);

		if (isImportDataFromWeb) {
			coldChainDetectionParameters2dot0.setSampleParameters(sampleParameters);
			return getZippedColdChainDetectionContentFromUrl(coldChainDetectionParameters2dot0);
		} else {

			/**
			 * Can not input the original parameters to the sampleTree4WebQuery() method.
			 * Because the sampleTree4WebQuery() method will merge the search items.
			 */
			SampleParameters clone = sampleParameters.clone();
			coldChainDetectionParameters2dot0.setSampleParameters(clone);
			return obtainColdChainDetectionResultsFromLocalServer(coldChainDetectionParameters2dot0);
		}
	}

	public static ColdChainDetectionResults getZippedColdChainDetectionContentFromUrl(
			ColdChainDetectionParameters2dot0 coldChainDetectionParameters2dot0) throws Exception {

		String json = coldChainDetectionParameters2jsonString(coldChainDetectionParameters2dot0.getSampleParameters(),
				coldChainDetectionParameters2dot0.getCGBIDString());

		InputStream in = HttpConnectionUtils.post(POST_URL.concat("coldchain"), json);

		ColdChainDetectionResults ret = IOEncapsulator2dot0WithSimplifiedProperity
				.parseColdChainResultsFromWebServer(in, coldChainDetectionParameters2dot0);

		Objects.requireNonNull(ret, "error while obtain data from Internet.");

		in.close();

		return ret;
	}

	public static ColdChainDetectionResults obtainColdChainDetectionResultsFromLocalServer(
			ColdChainDetectionParameters2dot0 coldChainDetectionParameters2dot0) throws Exception {
		ColdChainDetectionResults ret = null;
		CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier = getCarrier().get();

		try {
			ret = cgb2dot0PropertyCarrier.getColdChainDetectionResults(coldChainDetectionParameters2dot0, null);
		} finally {
			// 最后一定要调用这个方法，将一些类的属性重置.
			cgb2dot0PropertyCarrier.recoverTheTreeGeneraterToBeInitialStates();
		}

		return ret;
	}

	/**
	 * 这里有一个赋值的技巧： 我直接传入node实例，然后把属性直接赋值上去即可
	 * 
	 * @param node
	 * @throws IOException
	 */
	public static void getNodeMetaInformation(SampleNode node, boolean isGetAllInformation) throws IOException {

		CGBID cgbidInstance = node.getCGBIDInstance();
		if (isImportDataFromWeb) {
			String urlHeader = POST_URL.concat("nodeinfo?CGBID=");
			if (isGetAllInformation) {
				if (node.getNecleotideCumulatedMuts() != null) {
					return;
				}

				{
					String simpleIDString = cgbidInstance.getSimpleIDString();
					NodeMetaData nodeMetaData = NodeMetaData.getNodeMetaData(urlHeader, simpleIDString);
					assginNodeInformationRemotely(nodeMetaData, node);
				}

				// 需要得到所有的累积突变
				{
					List<IMutation> nuclCumulatedMuts = new ArrayList<>();
					List<SampleNode> allParentsInTheLineage = EvolNodeUtil.getAllParentsInTheLineage(node);
					Collections.reverse(allParentsInTheLineage);

					for (GraphicsNode sampleNode : allParentsInTheLineage) {
						// 去掉外群
						if (sampleNode.getLocalDate() == null) {
							continue;
						}
						String simpleIDString = sampleNode.getCGBIDInstance().getSimpleIDString();
						NodeMetaData nodeMetaData = NodeMetaData.getNodeMetaData(urlHeader, simpleIDString);
						for (String mutString : nodeMetaData.getNtMut()) {
							IMutation4Rec mut = MutationOperator.parseMutation(mutString, true);
							nuclCumulatedMuts.add(mut);
						}
					}
					nuclCumulatedMuts.addAll(node.getMutations());
					node.setNecleotideCumulatedMuts(nuclCumulatedMuts);
				}
			} else {
				// 如果这个值被赋值过那么不需要再次请求数据。
				if (node.getAaMutations() != null) {
					return;
				}

				String simpleIDString = cgbidInstance.getSimpleIDString();
				NodeMetaData nodeMetaData = NodeMetaData.getNodeMetaData(urlHeader, simpleIDString);
				assginNodeInformationRemotely(nodeMetaData, node);
			}
		} else {
			if (node.getNecleotideCumulatedMuts() == null) {
				if (carrier.isMutationPreparedForCalculation()) {
					assginNodeInformationLocally(node);
				} else {
					throw new IllegalArgumentException("Sorry, the mutation information has not initialized.");
				}
			} else {
				return;
			}
		}
	}

	private static void assginNodeInformationRemotely(NodeMetaData nodeMetaData, SampleNode node) {
		node.setName(nodeMetaData.getStrainName());
		node.setAccessionNumber(nodeMetaData.getAccessionNumber());
		node.setSexual(nodeMetaData.getGender());
		node.setAge(nodeMetaData.getAge());
		node.setProvince(nodeMetaData.getProvince());
		node.setConfidenceIntervalUpwardOffset(nodeMetaData.getDateUpwardOffset());
		node.setConfidenceIntervalDownwardOffset(nodeMetaData.getDateDownwardOffset());
		// yjn:这个地方需要设置时间，因为可能请求的树是divergence/mutation类型时枝长不是时间
		int branchLegthType = sampleParamBean.getBranchLengthType();
		boolean branchTypeIsTime = branchLegthType == 0;
		if (!branchTypeIsTime) {
			LocalDate parse = IOEncapsulator.getDateAccording2daysDiffWithReferencedDate(nodeMetaData.getDate());
			node.setLocalDate(parse);
		}

		List<IMutation4Rec> nuclMuts = new ArrayList<>();
		for (String mutString : nodeMetaData.getNtMut()) {
			IMutation4Rec mut = MutationOperator.parseMutation(mutString, true);
			nuclMuts.add(mut);
		}
		node.setMutations(nuclMuts);

		node.setAaMutations(nodeMetaData.getAaMut());

//		node.setNumOfChildren(correspondingNode.children.length);
	}

	private static void assginNodeInformationLocally(SampleNode node) {
		// 本地启动
		CGB2dot0PropertyCarrier cgb2dot0PropertyCarrier = getCarrier().get();

		Function<MinimalismNode, Boolean> action = iterNode -> {
			if (Objects.equals(node.getCGBIDInstance(), iterNode.cgbid)) {
				return true;
			}
			return false;
		};

		Optional<MinimalismNode> searchedNode = cgb2dot0PropertyCarrier.getPermanentResult()
				.fastIterateTree2getNode(action);

		if (!searchedNode.isPresent()) {
			throw new InternalError("The value can not got from the global tree.");
		}
		MinimalismNode correspondingNode = searchedNode.get();

		if (correspondingNode.children == null) {
			ByteInformationDecoder byteInformationDecoder = cgb2dot0PropertyCarrier.getByteInformationDecoder();
			String leafAccessionNumberString = byteInformationDecoder.getLeafAccessionNumberString(correspondingNode);
			node.setAccessionNumber(leafAccessionNumberString);
			String leafIsolateName = byteInformationDecoder.getLeafIsolateName(correspondingNode);
			node.setName(leafIsolateName);
			node.setAge(byteInformationDecoder.getLeafAge(correspondingNode));
			node.setSexual(byteInformationDecoder.getLeafSexual(correspondingNode));
			node.setProvince(byteInformationDecoder.getLeafProvinceString(correspondingNode));
			// 国家信息在接口文件中会直接导入
		} else {
			/*
			 * <pre> yjn:这里不用setNumberOfChildren。抽样返回的节点是有numbOfChildren属性的。
			 * 且不能用correspondingNode设置，因为correspondingNode来自global
			 * tree，对于过滤树拿到的children数目就是错的。 </pre>
			 */

//			node.setNumOfChildren(correspondingNode.children.length);
		}

		node.setMutations(correspondingNode.getMutations());

		Map<String, List<String>> aaMutations = new HashMap<>();
		StringBuilder sBuilder = new StringBuilder();
		for (NtAndAAMutation element : correspondingNode.getAaMutations()) {
			List<String> list = aaMutations.get(element.getcDSName());

			sBuilder.setLength(0);
			sBuilder.append(element.getAAOrigin()).append(element.getCDSPosition()).append(element.getAADestination());
			if (list == null) {
				List<String> list2 = new ArrayList<>();
				list2.add(sBuilder.toString());
				aaMutations.put(element.getcDSName(), list2);
			} else {
				list.add(sBuilder.toString());
			}
		}
		node.setAaMutations(aaMutations);

		node.setNecleotideCumulatedMuts(correspondingNode.getNecleotideCumulatedMuts());

	}

	protected static SampleResults getZippedContentFromUrl(SampleParameters sampleParameters) throws Exception {
		SampleResults ret = null;

		// 设置请求参数
		String json = sampleParameters2jsonString(sampleParameters);

		// 从HttpResponse实例中获取状态码,错误信息,以及响应内容
		InputStream in = HttpConnectionUtils.post(POST_URL.concat("sample"), json);
		ret = IOEncapsulator2dot0WithSimplifiedProperity.parsePostDataFromWebServer(in, sampleParameters);

		Objects.requireNonNull(ret, "error while obtain data from Internet.");

		return ret;
	}

	protected static String sampleParameters2jsonString(SampleParameters sampleParameters) {
		if (sampleBeanAndParametersConvetor == null) {
			sampleBeanAndParametersConvetor = new SampleBeanAndParametersConvetor();
			sampleParamBean = new SampleParamBean();
		}

		sampleBeanAndParametersConvetor.sampleParameters2sampleBean(sampleParameters, sampleParamBean);
		String json = JSON.toJSONString(sampleParamBean);
		return json;
	}

	protected static String tracingParameters2jsonString(SampleParameters sampleParameters, int numberOfRecord2keep,
			int ambiguousNucletideStrategy, int tracingMode) {
		if (sampleBeanAndParametersConvetor == null) {
			sampleBeanAndParametersConvetor = new SampleBeanAndParametersConvetor();
			sampleParamBean = new SampleParamBean();
		}

		TracingParamBean tracingParamBean = new TracingParamBean();
		sampleBeanAndParametersConvetor.sampleParameters2sampleBean(sampleParameters, tracingParamBean);
		tracingParamBean.setNumberOfRecord2keep(numberOfRecord2keep);
		tracingParamBean.setAmbiguousNucletideStrategy(ambiguousNucletideStrategy);
		tracingParamBean.setTracingMode(tracingMode);
		String json = JSON.toJSONString(tracingParamBean);
		return json;
	}



	protected static String coldChainDetectionParameters2jsonString(SampleParameters sampleParameters, String CGBID) {
		if (sampleBeanAndParametersConvetor == null) {
			sampleBeanAndParametersConvetor = new SampleBeanAndParametersConvetor();
			sampleParamBean = new SampleParamBean();
		}

		ColdChainParamBean coldChainParamBean = new ColdChainParamBean();
		sampleBeanAndParametersConvetor.sampleParameters2sampleBean(sampleParameters, coldChainParamBean);
		coldChainParamBean.setColdChainStartNode(CGBID);
		String json = JSON.toJSONString(coldChainParamBean);
		return json;
	}

	public static List<String> getClusterOfNodeInformation(String cgbID) throws Exception {

		if (isImportDataFromWeb) {
			return batchInforObtainer.getZipFileContentFromWeb(POST_URL.concat("leafExportInfo?CGBID="), cgbID);
		} else {
			CGB2dot0PropertyCarrier carrier = getCarrier().get();
			return carrier.getClusterOfLeafNodeInformation(cgbID);
		}

	}

	public static List<String> getNodeMutationInformation(String cgbid) throws Exception {
		if (isImportDataFromWeb) {
			return batchInforObtainer.getZipFileContentFromWeb(POST_URL.concat("nodeMutationInfo?CGBID="), cgbid);
		} else {
			CGB2dot0PropertyCarrier carrier = getCarrier().get();
			return carrier.getNodeMutationInformation(cgbid);
		}
	}

	public static double[] getNodeWholeGenomeMutationFreq(String cgbid) throws Exception {
		if (isImportDataFromWeb) {
			List<String> content = batchInforObtainer.getZipFileContentFromWeb(POST_URL.concat("genomeMutFreq?CGBID="),
					cgbid);
			if (content.size() != 1) {
				throw new InternalError(
						"Something error with the server to calculate the whole genome mutation frequency: The content is not a string.");
			}

			String string = content.get(0);
			String[] splits = string.split("\t");

			int length = splits.length;
			if (length < 1) {
				throw new InternalError(
						"Something error with the server to calculate the whole genome mutation frequency: The element length is 0.");
			}

			double[] array = new double[length];
			for (int i = 0; i < length; i++) {
				array[i] = Double.parseDouble(splits[i]);
			}

			return array;
		} else {
			CGB2dot0PropertyCarrier carrier = getCarrier().get();
			return carrier.getSubTreeMutationFrequency(cgbid);
		}
	}

	public static void main(String[] args) throws Exception {
//		String json = sampleParameters2jsonString(SAMPLEPARAMETERS_FOR_THE_FIRST_TIME);
//		System.out.println(json);

		// 设置请求参数
		String json = tracingParameters2jsonString(SAMPLEPARAMETERS_FOR_THE_FIRST_TIME, 10, 0, 0);
//		InputStream in = HttpConnectionUtils.post(POST_URL.concat("sample"), json);

		File file = new File("/Users/yudalang/EveryDayWork/20230327/testFasta/fasExample.fas");
		CloseableHttpResponse res = HttpConnectionUtils.postToUrlWithMultipart(POST_URL.concat("tracing"), json, file);
		InputStream in = res.getEntity().getContent();

		// 从HttpResponse实例中获取状态码,错误信息,以及响应内容
		try (ZipArchiveInputStream zipInputStream = new ZipArchiveInputStream(in)) {
			ZipArchiveEntry entry = null;
			while ((entry = zipInputStream.getNextZipEntry()) != null) {
				// 这里同样可以获取包括名字在内的许多文件信息
				String fileName = entry.getName();
				System.out.println(fileName);

				String string = IOUtils.toString(zipInputStream, StandardCharsets.US_ASCII);
				if (string.length() > 1000) {
					System.out.println(string.substring(0, 1000));
				} else {
					System.out.println(string);
				}
			}
		}

		res.close();

	}

	private static String getTestJson() {

		return "{ \"width\": 100, \"height\": 100, \"cgbid\": \"3092442.4416467\", \"zip\": true, \"xDensity\": 1, \"yDensity\": 1, \"searchCriteria\": [], \"isSearchCriteriaFiltered\": [], \"hasDoneSexFilter\": true, \"sexSelect\": \"MF\", \"hasDoneDateFilter\": false, \"dateStart\": \"2021-12-09\", \"dateEnd\": \"2023-01-31\", \"hasDoneAgeFilter\": false, \"ageStart\": -1, \"ageEnd\": -2147483648, \"hasDoneCountryFilter\": false, \"countryCodes\": [], \"selfSelectedNodes\": [], \"descendantSelectedNode\": [], \"collapsedNodes\": [], \"branchLengthType\": 0 }";
	}
}
