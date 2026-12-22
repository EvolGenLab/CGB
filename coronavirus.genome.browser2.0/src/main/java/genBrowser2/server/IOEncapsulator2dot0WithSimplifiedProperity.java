package genBrowser2.server;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipOutputStream;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.io.IOUtils;

import com.alibaba.fastjson.JSONObject;

import egps.common.gui.dialog.SwingDialog;
import egps.common.util.EGPSStringUtil;
import egps.common.util.EGPSUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.treelightmodel.TreeDecoderLessMemory;
import egps.module.ncov.analysis.tracing.SimpleTracingResultRecord;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.plugin.unified.SarsCov2MainFrame;
import genBrowser2.sample.SampleNode;
import genBrowser2.server.coldchain.ColdChainDetectionParameters2dot0;
import genBrowser2.server.coldchain.ColdChainDetectionResults;
import genBrowser2.server.coldchain.ColdChainRecords;
import genBrowser2.server.decoder.InternalNodeCodeDecoder2dot0WithSimplifiedProperity;
import genBrowser2.server.decoder.LeafNodeCoderDecoder2dot0WithSimplifiedProperity;
import genBrowser2.server.getsampletree.ReturnStates;
import genBrowser2.server.getsampletree.SampleParameters;
import genBrowser2.server.getsampletree.SampleResults;
import genBrowser2.server.tracing.TracingParameters2dot0;
import genBrowser2.server.tracing.TracingResults;
import genBrowser2.server.tracing.TracingStatesBean;

/**
 * 
 * 针对简化属性后的接口文件的读取类。简化了节点属性，同时不再需要accessionNumber文件
 * 
 * @title IOEncapsulator2dot0WithSimplifiedProperity
 * @createdDate 2022-10-10 16:12
 * @lastModifiedDate 2022-10-10 16:12
 * @author yjn
 * @since 1.7
 *
 */
public class IOEncapsulator2dot0WithSimplifiedProperity extends IOEncapsulator2dot0 {

	private static boolean branchTypeIsTime = true;

	/**
	 * 
	 * 属性简化后的接口文件的读取，不再需要accessionNumber文件
	 * 
	 * @title readZippedFileFromWebServerWithSimplifiedProperity
	 * @createdDate 2022-10-10 14:30
	 * @lastModifiedDate 2022-12-06 14:30
	 * @author yjn,ydl
	 * @since 1.7
	 * 
	 * @param inputStream
	 * @param sampleParameters
	 * @return
	 * @throws Exception
	 * @return NCov19Data<SampleNode>
	 */
	public static SampleResults parsePostDataFromWebServer(InputStream inputStream, SampleParameters sampleParameters)
			throws Exception {

		final String SUCCESS_STATE_PREFIX = ReturnInformationHeaderEm.SUCCESS.getInforHeader();

		NCov19Data<SampleNode> sarsCov2Data = null;

		int branchLegthType = sampleParameters.getUserOperatorRecoder().getBranchLegthType();
		boolean branchTypeIsTime = branchLegthType == 0;

		SampleResults ret = new SampleResults();

		Logger global = Logger.getGlobal();
		// 这里还是用文件流举例，实际可以是各种InputStream
		try (ZipArchiveInputStream zipInputStream = new ZipArchiveInputStream(inputStream)) {
			ZipArchiveEntry entry = null;
			while ((entry = zipInputStream.getNextZipEntry()) != null) {
				// 这里同样可以获取包括名字在内的许多文件信息
				String fileName = entry.getName();
				long size = entry.getSize();
				if (fileName.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {

					byte[] mainFileArray = IOUtils.toByteArray(zipInputStream);

					global.log(Level.INFO, "Read content from the acc file, size is {0}", mainFileArray.length);

					sarsCov2Data = secondStep2parseMainDataFileContent(mainFileArray, branchTypeIsTime);
					ret.setDataUpdateDate(sarsCov2Data.getDate());
					ret.setRootNode(sarsCov2Data.getRootNode());
				} else {
					// This is the returnStates.json file
					String string = IOUtils.toString(zipInputStream, StandardCharsets.US_ASCII);
					ReturnStates states = JSONObject.parseObject(string, ReturnStates.class);

					String information = states.getInformation();
					if (!information.startsWith(SUCCESS_STATE_PREFIX)) {
						throw new Exception(information);
					}
					ret.setAgeMax(states.getAgeMax());
					ret.setAgeMin(states.getAgeMin());
					ret.setDateMax(states.getDateMax());
					ret.setDateMin(states.getDateMin());

					ret.setSearchedNodes(states.getSearchedNodes());
				}
			}
		}
		Objects.requireNonNull(sarsCov2Data, "Sorry error happend in the parsing stage, please tell the developers.");

		return ret;
	}

	/**
	 * 
	 * 解析tracing结果
	 * 
	 * @title parseTracingResultsFromWebServer
	 * @createdDate 2023-04-05 21:13
	 * @lastModifiedDate 2023-04-05 21:13
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param inputStream
	 * @param sampleParameters
	 * @return
	 * @throws Exception
	 * @return TracingResults
	 */
	public static TracingResults parseTracingResultsFromWebServer(InputStream inputStream,
			TracingParameters2dot0 tracingParameters2dot0) throws Exception {

		final String SUCCESS_STATE_PREFIX = ReturnInformationHeaderEm.SUCCESS.getInforHeader();

		NCov19Data<SampleNode> sarsCov2Data = null;

		int branchLegthType = tracingParameters2dot0.getSampleParameters().getUserOperatorRecoder()
				.getBranchLegthType();
		boolean branchTypeIsTime = branchLegthType == 0;

		TracingResults ret = new TracingResults();

		SampleResults sampleResults = new SampleResults();
		Logger global = Logger.getGlobal();
		// 这里还是用文件流举例，实际可以是各种InputStream
		try (ZipArchiveInputStream zipInputStream = new ZipArchiveInputStream(inputStream)) {
			ZipArchiveEntry entry = null;
			while ((entry = zipInputStream.getNextZipEntry()) != null) {
				// 这里同样可以获取包括名字在内的许多文件信息
				String fileName = entry.getName();
				long size = entry.getSize();
				if (fileName.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {

					byte[] mainFileArray = IOUtils.toByteArray(zipInputStream);

					global.log(Level.INFO, "Read content from the acc file, size is {0}", mainFileArray.length);

					sarsCov2Data = secondStep2parseMainDataFileContent(mainFileArray, branchTypeIsTime);
					sampleResults.setDataUpdateDate(sarsCov2Data.getDate());
					sampleResults.setRootNode(sarsCov2Data.getRootNode());
				} else if (fileName.startsWith(NeededResource4SARSCov2.RETURNEDSTATE)) {
					// This is the returnStates.json file
					String string = IOUtils.toString(zipInputStream, StandardCharsets.US_ASCII);
					ReturnStates states = JSONObject.parseObject(string, ReturnStates.class);

					String information = states.getInformation();
					if (!information.startsWith(SUCCESS_STATE_PREFIX)) {
						throw new Exception(information);
					}
					sampleResults.setAgeMax(states.getAgeMax());
					sampleResults.setAgeMin(states.getAgeMin());
					sampleResults.setDateMax(states.getDateMax());
					sampleResults.setDateMin(states.getDateMin());

					sampleResults.setSearchedNodes(states.getSearchedNodes());
				} else if (fileName.startsWith(NeededResource4SARSCov2.TRACINGSTATE)) {
					String string = IOUtils.toString(zipInputStream, StandardCharsets.US_ASCII);
					TracingStatesBean states = JSONObject.parseObject(string, TracingStatesBean.class);
					String information = states.getInformation();
					if (!information.startsWith(SUCCESS_STATE_PREFIX)) {
//						throw new Exception(information);
						SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(),"Error",information);
					}

				} else {
					String string = IOUtils.toString(zipInputStream, StandardCharsets.US_ASCII);
					List<SimpleTracingResultRecord> tracingResultRecord = JSONObject.parseArray(string,
							SimpleTracingResultRecord.class);
					ret.setSimpleTracingResultRecords(tracingResultRecord);
				}
				ret.setSampleResults(sampleResults);
			}
		}
		Objects.requireNonNull(sarsCov2Data, "Sorry error happend in the parsing stage, please tell the developers.");

		return ret;
	}

	/**
	 * 
	 * 解析冷链检测服务的返回结果
	 * 
	 * @title parseColdChainResultsFromWebServer
	 * @createdDate 2023-05-11 21:30
	 * @lastModifiedDate 2023-05-11 21:30
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param inputStream
	 * @param coldChainDetectionParameters2dot0
	 * @return
	 * @throws Exception
	 * @return ColdChainDetectionResults
	 */
	public static ColdChainDetectionResults parseColdChainResultsFromWebServer(InputStream inputStream,
			ColdChainDetectionParameters2dot0 coldChainDetectionParameters2dot0) throws Exception {

		final String SUCCESS_STATE_PREFIX = ReturnInformationHeaderEm.SUCCESS.getInforHeader();

		NCov19Data<SampleNode> sarsCov2Data = null;

		int branchLegthType = coldChainDetectionParameters2dot0.getSampleParameters().getUserOperatorRecoder()
				.getBranchLegthType();
		boolean branchTypeIsTime = branchLegthType == 0;

		ColdChainDetectionResults ret = new ColdChainDetectionResults();

		SampleResults sampleResults = new SampleResults();
		Logger global = Logger.getGlobal();
		// 这里还是用文件流举例，实际可以是各种InputStream
		try (ZipArchiveInputStream zipInputStream = new ZipArchiveInputStream(inputStream)) {
			ZipArchiveEntry entry = null;
			while ((entry = zipInputStream.getNextZipEntry()) != null) {
				// 这里同样可以获取包括名字在内的许多文件信息
				String fileName = entry.getName();
				long size = entry.getSize();
				if (fileName.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {

					byte[] mainFileArray = IOUtils.toByteArray(zipInputStream);

					global.log(Level.INFO, "Read content from the acc file, size is {0}", mainFileArray.length);

					sarsCov2Data = secondStep2parseMainDataFileContent(mainFileArray, branchTypeIsTime);
					sampleResults.setDataUpdateDate(sarsCov2Data.getDate());
					sampleResults.setRootNode(sarsCov2Data.getRootNode());
				} else if (fileName.startsWith(NeededResource4SARSCov2.RETURNEDSTATE)) {
					// This is the returnStates.json file
					String string = IOUtils.toString(zipInputStream, StandardCharsets.US_ASCII);
					ReturnStates states = JSONObject.parseObject(string, ReturnStates.class);

					String information = states.getInformation();
					if (!information.startsWith(SUCCESS_STATE_PREFIX)) {
						throw new Exception(information);
					}
					sampleResults.setAgeMax(states.getAgeMax());
					sampleResults.setAgeMin(states.getAgeMin());
					sampleResults.setDateMax(states.getDateMax());
					sampleResults.setDateMin(states.getDateMin());

					sampleResults.setSearchedNodes(states.getSearchedNodes());
				} else if (fileName.startsWith(NeededResource4SARSCov2.COLDCHAIN)) {
					String string = IOUtils.toString(zipInputStream, StandardCharsets.US_ASCII);
					List<ColdChainRecords> coldChainRecords = JSONObject.parseArray(string, ColdChainRecords.class);
					ret.setCGBID4ResultsNode(coldChainRecords);

				} else {
					String string = IOUtils.toString(zipInputStream, StandardCharsets.US_ASCII);
					TracingStatesBean states = JSONObject.parseObject(string, TracingStatesBean.class);
					String information = states.getInformation();
					if (!information.startsWith(SUCCESS_STATE_PREFIX)) {
//						throw new Exception(information);
						SwingDialog.showErrorMSGDialog(SarsCov2MainFrame.getInstance(),"Error",information);
					}
				}
				ret.setSampleResults(sampleResults);
			}
		}
		Objects.requireNonNull(sarsCov2Data, "Sorry error happend in the parsing stage, please tell the developers.");

		return ret;
	}

	/**
	 * 
	 * 读取简化属性的接口文件，去除了accessionNumber的相关设置
	 * 
	 * @title secondStep2parseMainDataFileContentWithSimplifiedProperity
	 * @createdDate 2022-10-10 14:34
	 * @lastModifiedDate 2022-10-10 14:34
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param mainFileArray
	 * @param branchTypeIsTime2
	 * @param leafInformation
	 * @param accessNumFileArray
	 * @return
	 * @throws Exception
	 * @return NCov19Data<SampleNode>
	 */
	private static NCov19Data<SampleNode> secondStep2parseMainDataFileContent(byte[] mainFileArray,
			boolean branchTypeIsTime) throws Exception {

		List<String> inputStrings = EGPSStringUtil.getLinesFromByteArray(mainFileArray);

		NCov19Data<SampleNode> sarsCov2Data = new NCov19Data<>();
		sarsCov2Data.setVersionInfo(inputStrings.get(indexOfVersionInfor));

		String genomeSizeString = inputStrings.get(indexOfGenomeSize);
		sarsCov2Data.setGenomeSizeString(genomeSizeString);

		int indexOfFrom = genomeSizeString.indexOf("from");
		int indexOfTo = genomeSizeString.indexOf("to");
		String from = genomeSizeString.substring(indexOfFrom + 4, indexOfTo).trim();
		String to = genomeSizeString.substring(indexOfTo + 2).trim();
		sarsCov2Data.setConstrainedFromLocation(Integer.parseInt(from));
		sarsCov2Data.setConstrainedToLocation(Integer.parseInt(to));

		sarsCov2Data.setMutationRateString(inputStrings.get(indexOfMutationRate));

		String updateDateString = inputStrings.get(indexOfDate).substring("Updated on ".length());
		int indexOf = updateDateString.indexOf(":");
		if (indexOf > -1) {
			updateDateString = updateDateString.substring(0, indexOf);
		}
		int updateDateIndex = Integer.parseInt(updateDateString);
		LocalDate dateAccording2daysDiffWithReferencedDate = getDateAccording2daysDiffWithReferencedDate(
				updateDateIndex);
		sarsCov2Data.setDate(dateAccording2daysDiffWithReferencedDate);

		Logger global = Logger.getGlobal();
		global.log(Level.CONFIG, "Check point1 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		// 建一个从2019.10.1到接口文件生成时间的时间库数据，根据index获取的直接就是样本的LocalDate.这里没用2019.12.1是因为会有内节点时间早于此

		LocalDate[] localDatePooL = new LocalDate[updateDateIndex + adjIndex + 1];
		for (int i = 0; i < updateDateIndex + adjIndex + 1; i++) {
			localDatePooL[i] = localDatePoolStartTime.plusDays(i);
		}

		// 使用简化属性的decoder
		LeafNodeCoderDecoder2dot0WithSimplifiedProperity<SampleNode> p1 = new LeafNodeCoderDecoder2dot0WithSimplifiedProperity<>(
				localDatePooL, SampleNode.class);
		p1.setBranchTypeIsTime(branchTypeIsTime);
		InternalNodeCodeDecoder2dot0WithSimplifiedProperity<SampleNode> p2 = new InternalNodeCodeDecoder2dot0WithSimplifiedProperity<>(
				localDatePooL, SampleNode.class);
		p2.setBranchTypeIsTime(branchTypeIsTime);

		p1.setAssignEmptyMutationsWithConstantValue(true);
		p2.setAssignEmptyMutationsWithConstantValue(true);
		// 可以读取文件来产生树！
		TreeDecoderLessMemory<SampleNode> treeDecoder = new TreeDecoderLessMemory<>(p1, p2);

		global.log(Level.CONFIG, "Check point2 in parseSarscovFromContent, core decode procedure, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		SampleNode newRoot = treeDecoder.decode(inputStrings.get(IOEncapsulator.indexOfTree));

		global.log(Level.CONFIG, "Check point3 in parseSarscovFromContent, finish core decode procedure, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		// 将名字从index转化为真实name的map

		global.log(Level.CONFIG, "Check point6 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		List<SampleNode> listOfLeaves = EvolNodeUtil.getLeaves(newRoot);
		for (SampleNode node : listOfLeaves) {
			String countryString = countrymap.get(node.getCountryCode());
			if (countryString != null) {
				node.setCountryName(countryString);
			}

		}

		global.log(Level.CONFIG, "Check point7 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		global.log(Level.CONFIG, "Check point8 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		sarsCov2Data.setRootNode(newRoot);
		return sarsCov2Data;
	}

	public static void exportRootNode2standardVersionIn(SampleResults sampleResults, String mutationRateString,
			ZipOutputStream outputStream, boolean branchTypeIsTime) throws Exception {

		IOEncapsulator2dot0WithSimplifiedProperity.branchTypeIsTime = branchTypeIsTime;
		exportRootNode2standardVersionIn(sampleResults, mutationRateString, outputStream);
	}

	/**
	 * 
	 * 生成带有简化属性的接口文件（只有mainDataFile）
	 * 
	 * @title exportRootNode2standardWithSimplifiedProperties
	 * @createdDate 2022-10-10 11:28
	 * @lastModifiedDate 2022-10-10 11:28
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param result
	 * @param sarsCov2Data
	 * @param outputStream
	 * @throws Exception
	 * @return void
	 */
	public static void exportRootNode2standardVersionIn(SampleResults sampleResults, String mutationRateString,
			ZipOutputStream outputStream) throws Exception {

		GraphicsNode rootNode = sampleResults.getRootNode();
		final int LF = '\n';

		outputStream.write("#SARS-CoV-2 format eGPS v.in.2.0.0".getBytes(StandardCharsets.US_ASCII));
		outputStream.write(LF);

		outputStream.write("Updated on ".getBytes(StandardCharsets.US_ASCII));
		int daysAccording2referencedDate = getDaysAccording2referencedDate(sampleResults.getDataUpdateDate());
		outputStream.write(String.valueOf(daysAccording2referencedDate).getBytes(StandardCharsets.US_ASCII));
		outputStream.write(COLON);
		outputStream.write(String.valueOf(rootNode.getSize()).getBytes(StandardCharsets.US_ASCII));
		outputStream.write(LF);

		outputStream.write("Genome size 29903 | considered from 100 to 29800\n".getBytes(StandardCharsets.US_ASCII));

		outputStream.write("Mutation rate per site per year: ".getBytes(StandardCharsets.US_ASCII));
		outputStream.write(mutationRateString.getBytes(StandardCharsets.US_ASCII));
		outputStream.write(LF);

		codeForInternalUse((SampleNode) rootNode, outputStream);
		outputStream.write(LF);

	}

	/**
	 * 
	 * 生成cgb特定的nwk字符串，这个方法针对简化属性后的版本
	 * 
	 * @title codeForSimplifiedProperties
	 * @createdDate 2022-10-10 11:50
	 * @lastModifiedDate 2022-10-10 11:50
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param outputStream
	 * @throws IOException
	 * @return void
	 */
	private static void codeForInternalUse(SampleNode node, ZipOutputStream outputStream) throws IOException {
		int childCount = node.getChildCount();

		if (childCount == 0) {
			// yudalang: 这里可能是一个折叠的内节点
			if (node.getCgbIDLast() == CGBID.DEFAULT_CGBID_INDEX) {
				// 写入叶子的信息
				writeTheLeafNodeInformation(node, outputStream);
			} else {
				// 写入内节点信息
				writeTheInternalNodeInformation(node, outputStream);
			}
			return;
		}

		outputStream.write(LEFT_BRACKET);
		for (int i = 0; i < childCount; i++) {
			codeForInternalUse((SampleNode) node.getChildAt(i), outputStream);
			if (i < childCount - 1) {
				outputStream.write(COMMA);
			}
		}
		outputStream.write(RIGHT_BRACKET);

		// 写入内节点信息
		writeTheInternalNodeInformation(node, outputStream);

	}

	/**
	 * 
	 * 生成mainDataFile时，输出叶子节点信息。这是一个只有简化后属性的版本
	 * 
	 * @title writeTheLeafNodeInformationWithSimplifiedProperties
	 * @createdDate 2022-10-10 11:32
	 * @lastModifiedDate 2022-10-10 11:32
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param outputStream
	 * @throws IOException
	 * @return void
	 */
	private static void writeTheLeafNodeInformation(GraphicsNode node, ZipOutputStream outputStream)
			throws IOException {

		{
			int leafIndex = node.getCgbIDFirst();
			byte[] bytes = String.valueOf(leafIndex).getBytes(StandardCharsets.US_ASCII);
			outputStream.write(bytes);
			outputStream.write(COLON);
		}

		LocalDate localDate = node.getLocalDate();
		if (localDate == null) {
			// 节点索引号:枝长:国家代码
			for (int i = 1; i < 2; i++) {
				outputStream.write(COLON);
			}
			// is outgroup
			return;
		}

		{
			int date = 0;

			if (branchTypeIsTime) {
				date = IOEncapsulator.getDaysAccording2referencedDate(localDate);
			} else {
				date = node.getMutations().size();
			}

			byte[] bytes = String.valueOf(date).getBytes(StandardCharsets.US_ASCII);
			outputStream.write(bytes);

			outputStream.write(COLON);
		}
		{
			int contryCode = node.getCountryCode();
			byte[] bytes = String.valueOf(contryCode).getBytes(StandardCharsets.US_ASCII);
			outputStream.write(bytes);

		}
	}

	/**
	 * 
	 * 生成mainDataFile时，输出内节点信息。这是一个只有简化后属性的版本
	 * 
	 * @title writeTheInternalNodeInformationWithSimplifiedProperties
	 * @createdDate 2022-10-10 11:36
	 * @lastModifiedDate 2022-10-10 11:36
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @param outputStream
	 * @throws IOException
	 * @return void
	 */
	private static void writeTheInternalNodeInformation(SampleNode node, ZipOutputStream outputStream)
			throws IOException {

		LocalDate localDate = node.getLocalDate();
		if (localDate == null) {
			// 枝长:size:numOfChildren:CGBID
			for (int i = 0; i < 3; i++) {
				outputStream.write(COLON);
			}
			return;
		}

		{
			int date = 0;

			if (branchTypeIsTime) {
				date = IOEncapsulator.getDaysAccording2referencedDate(localDate);
			} else {
				date = node.getMutations().size();
			}

			byte[] bytes = String.valueOf(date).getBytes(StandardCharsets.US_ASCII);
			outputStream.write(bytes);

			outputStream.write(COLON);
		}

		{
			int size = node.getSize();
			byte[] bytes = String.valueOf(size).getBytes(StandardCharsets.US_ASCII);
			outputStream.write(bytes);
			outputStream.write(COLON);
		}

		{
			int numOfChildren = node.getNumOfChildren();
			byte[] bytes = String.valueOf(numOfChildren).getBytes(StandardCharsets.US_ASCII);
			outputStream.write(bytes);
			outputStream.write(COLON);
		}

		{
			byte[] bytes1 = String.valueOf(node.getCgbIDFirst()).getBytes(StandardCharsets.US_ASCII);
			outputStream.write(bytes1);
			outputStream.write(ByteInformationDecoder.DOT);
			byte[] bytes2 = String.valueOf(node.getCgbIDLast()).getBytes(StandardCharsets.US_ASCII);
			outputStream.write(bytes2);

		}

	}

	public static void main(String[] args) {

		Logger global = Logger.getGlobal();
		Logger parent = global.getParent();
		parent.setLevel(Level.FINER);

		for (Handler handler : parent.getHandlers()) {
			handler.setLevel(Level.ALL);
		}

		global.finest("Hi this is config.");
		try {

			// 将CGB1.0的接口文件转换成CGB2.0简化属性版本的接口文件
//			NCov19Data<SampleNode> data ;
//			
//			List<String> main = Files.readAllLines(Paths.get("E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\设计档和案例数据\\CGB2.0根据传入size进行绘制\\根据size的可视化的example数据\\20221219（添加numOfChildren）\\小样本（CGB3266104.3284040）\\mainDataFile.sampled.txt"));
//			List<String> acc = Files.readAllLines(Paths.get("E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\设计档和案例数据\\CGB2.0根据传入size进行绘制\\根据size的可视化的example数据\\20221219（添加numOfChildren）\\小样本（CGB3266104.3284040）\\accessionNumbers.sampled.txt"));
//			
//			data=IOEncapsulator.parseSarscovFromContent(main,acc,SampleNode.class);
//			EvolNodeUtil.initializeSize(data.getRootNode());
//			
//			OutputStream fileOutputStream = new FileOutputStream(
//					"E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\设计档和案例数据\\CGB2.0根据传入size进行绘制\\根据size的可视化的example数据\\20221219（添加numOfChildren）\\小样本（CGB3266104.3284040）\\简化属性版本.zip");
//			ZipOutputStream zipOutputStream = new ZipOutputStream(fileOutputStream);
//			ZipEntry zipEntry = new ZipEntry("mainDataFile.txt");
//			zipOutputStream.putNextEntry(zipEntry);
//			exportRootNode2standardVersionIn(data.getRootNode(), data.getMutationRateString(),zipOutputStream);
//			zipOutputStream.closeEntry();
//			zipOutputStream.finish();

//			String humanSizeOf = RamUsageEstimator.humanSizeOf(data);
//			System.out.println("Size is " + humanSizeOf);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

}
