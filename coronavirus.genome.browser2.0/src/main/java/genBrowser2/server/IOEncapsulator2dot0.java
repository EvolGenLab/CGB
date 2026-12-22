package genBrowser2.server;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.commons.io.IOUtils;

import egps.common.util.EGPSStringUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.plugin.unified.NeededResource4SARSCov2;
import genBrowser2.sample.SampleNode;
//import genBrowser2.server.decoder.InternalNodeCodeDecoder2dot0;
//import genBrowser2.server.decoder.LeafNodeCoderDecoder2dot0;

public class IOEncapsulator2dot0 extends IOEncapsulator {

	final static int LEFT_BRACKET = '(';
	final static int RIGHT_BRACKET = ')';
	final static int COMMA = ',';
	final static int COLON = ':';

	final static byte LF = '\n';
	final static byte TAB = '\t';

	final static Map<Integer, String> countrymap;

	static {
		// 将国家从index转化为真实name的map
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		List<Country> allCountryCountries = null;
		try {
			allCountryCountries = countryJsonOperator.getAllCountryCountries();
		} catch (IOException e) {
			e.printStackTrace();
		}
		countrymap = new HashMap<Integer, String>();
		for (Country country : allCountryCountries) {
			countrymap.put(country.getDiallingCode(), country.getCountryName());
		}
	}

	/**
	 * ZipArchiveInputStream顺序访问：
	 * 除了随机解压，Compress还支持顺序解压。可能大家会有疑问，有随机解压就够了，为什么还需要顺序解压呢？这是因为Zip文件的头信息，实际上是在Zip文件的最后的，需要先读取Zip的最后一部分信息，然后再往前跳转着读取，如果Zip文件本身就在硬盘或者内存中的话，随机访问的效率还是很高的。
	 * 对于一些IO场景，比如网络IO之类，我们倒是可以把整个Zip文件读到内存中，然后再随机访问进行解压。不过如果遇到对一些比较大的zip，或者内存敏感（比如手机），这样的成本可能就太高了。
	 * ZipArchiveInputStream就是为这种场景所设计的：它可以一个文件一个文件的读取，你在使用时可以决定解压或是不解压遍历到的文件，Demo代码如下：
	 * 
	 * @return
	 * @throws Exception
	 */
	public static NCov19Data<SampleNode> readZippedFileFromWebServer(InputStream inputStream) throws Exception {

		NCov19Data<SampleNode> sarsCov2Data = null;

		LeafRequiredElement[] leafInformation = null;
		byte[] accessNumFileArray = null;

		Logger global = Logger.getGlobal();
		// 这里还是用文件流举例，实际可以是各种InputStream
		try (ZipArchiveInputStream zipInputStream = new ZipArchiveInputStream(inputStream)) {
			ZipArchiveEntry entry = null;
			while ((entry = zipInputStream.getNextZipEntry()) != null) {
				// 这里同样可以获取包括名字在内的许多文件信息
				String fileName = entry.getName();
				long size = entry.getSize();
				if (fileName.startsWith(NeededResource4SARSCov2.MAINDATAFILENAME)) {
					Objects.requireNonNull(leafInformation,
							"The accessionNumbers files content should in the first please.");
					byte[] mainFileArray = IOUtils.toByteArray(zipInputStream);

					global.log(Level.INFO, "Read content from the acc file, size is {0}", mainFileArray.length);

					sarsCov2Data = secondStep2parseMainDataFileContent(mainFileArray, leafInformation,
							accessNumFileArray);
				} else if (fileName.startsWith(NeededResource4SARSCov2.ACCESSIONNUMBERSFILENAME)) {
					accessNumFileArray = IOUtils.toByteArray(zipInputStream);
					global.log(Level.INFO, "Read content from the acc file, size is {0}", accessNumFileArray.length);

					leafInformation = firstStep2parseAccessionNumberFileContent(accessNumFileArray);
				}
			}
		}
		Objects.requireNonNull(sarsCov2Data, "Sorry error happend in the parsing stage, please tell the developers.");

		return sarsCov2Data;
	}

	private static NCov19Data<SampleNode> secondStep2parseMainDataFileContent(byte[] mainFileArray,
			LeafRequiredElement[] leafInformation, byte[] accessNumFileArray) throws Exception {

		List<String> inputStrings = EGPSStringUtil.getLinesFromByteArray(mainFileArray);

		NCov19Data<SampleNode> sarsCov2Data = new NCov19Data<>();
//		sarsCov2Data.setVersionInfo(inputStrings.get(indexOfVersionInfor));
//
//		String genomeSizeString = inputStrings.get(indexOfGenomeSize);
//		sarsCov2Data.setGenomeSizeString(genomeSizeString);
//
//		int indexOfFrom = genomeSizeString.indexOf("from");
//		int indexOfTo = genomeSizeString.indexOf("to");
//		String from = genomeSizeString.substring(indexOfFrom + 4, indexOfTo).trim();
//		String to = genomeSizeString.substring(indexOfTo + 2).trim();
//		sarsCov2Data.setConstrainedFromLocation(Integer.parseInt(from));
//		sarsCov2Data.setConstrainedToLocation(Integer.parseInt(to));
//
//		sarsCov2Data.setMutationRateString(inputStrings.get(indexOfMutationRate));
//
//		String updateDateString = inputStrings.get(indexOfDate).substring("Updated on ".length());
//		int indexOf = updateDateString.indexOf(":");
//		if (indexOf > -1) {
//			updateDateString = updateDateString.substring(0, indexOf);
//		}
//		int updateDateIndex = Integer.parseInt(updateDateString);
//		LocalDate dateAccording2daysDiffWithReferencedDate = getDateAccording2daysDiffWithReferencedDate(
//				updateDateIndex);
//		sarsCov2Data.setDate(dateAccording2daysDiffWithReferencedDate);
//
//		Logger global = Logger.getGlobal();
//		global.log(Level.CONFIG, "Check point1 in parseSarscovFromContent, memory: {0}",
//				EGPSUtil.getAlreadyUsedJVMMemory());
//		// 建一个从2019.10.1到接口文件生成时间的时间库数据，根据index获取的直接就是样本的LocalDate.这里没用2019.12.1是因为会有内节点时间早于此
//
//		LocalDate[] localDatePooL = new LocalDate[updateDateIndex + adjIndex + 1];
//		for (int i = 0; i < updateDateIndex + adjIndex + 1; i++) {
//			localDatePooL[i] = localDatePoolStartTime.plusDays(i);
//		}
//
//		LeafNodeCoderDecoder2dot0<SampleNode> p1 = new LeafNodeCoderDecoder2dot0<>(localDatePooL, SampleNode.class);
//		InternalNodeCodeDecoder2dot0<SampleNode> p2 = new InternalNodeCodeDecoder2dot0<>(localDatePooL,
//				SampleNode.class);
//		p1.setAssignEmptyMutationsWithConstantValue(true);
//		p2.setAssignEmptyMutationsWithConstantValue(true);
//		// 可以读取文件来产生树！
//		TreeDecoderLessMemory<SampleNode> treeDecoder = new TreeDecoderLessMemory<>(p1, p2);
//
//		global.log(Level.CONFIG, "Check point2 in parseSarscovFromContent, core decode procedure, memory: {0}",
//				EGPSUtil.getAlreadyUsedJVMMemory());
//		SampleNode newRoot = treeDecoder.decode(inputStrings.get(IOEncapsulator.indexOfTree));
//
//		global.log(Level.CONFIG, "Check point3 in parseSarscovFromContent, finish core decode procedure, memory: {0}",
//				EGPSUtil.getAlreadyUsedJVMMemory());
//
//		Map<String, String> provinceMap = getIndex2ProvinceDivisionMap(inputStrings);
//
//		global.log(Level.CONFIG, "Check point4 in parseSarscovFromContent, memory: {0}",
//				EGPSUtil.getAlreadyUsedJVMMemory());
//
//		// 将名字从index转化为真实name的map
//
//		global.log(Level.CONFIG, "Check point6 in parseSarscovFromContent, memory: {0}",
//				EGPSUtil.getAlreadyUsedJVMMemory());
//
//		List<EvolNode> listOfLeaves = EvolNodeUtil.getLeaves(newRoot);
//		for (EvolNode tNode : listOfLeaves) {
//			Node4BasicNCov19 node = (Node4BasicNCov19) tNode;
//			// 这时候node的name还是mainData文件中的index，后面会替换成名字
//			Integer index = new Integer(node.getName());
//			// index属性赋值,只有叶子在接口文件中有index
//			// 现在不需要这个了//node.setDoubleVariable(index);
//			// 需要设计第一个CGBID
//			node.setCgbIDFirst(index);
//			
//			if (index == -2) {
//				final String name = "Outgroup_GX-P1E";
//				node.setAccessionNumber(name);
//				node.setName(name);
//				continue;
//			}else if (index == -1) {
//				final String name = "Outgroup_RaTG13";
//				node.setAccessionNumber(name);
//				node.setName(name);
//				continue;
//			}
//
//			LeafRequiredElement leafRequiredElement = leafInformation[index];
//			String accessionNumber = new String(accessNumFileArray, leafRequiredElement.accessionNumberStart,
//					leafRequiredElement.accessionNumberLength, StandardCharsets.US_ASCII);
//			if (accessionNumber != null) {
//				node.setAccessionNumber(accessionNumber);
//			}
//			String nameString = new String(accessNumFileArray, leafRequiredElement.isolateNameStart,
//					leafRequiredElement.isolateNameLength, StandardCharsets.US_ASCII);
//			if (nameString != null) {
//				node.setName(nameString);
//			}
//			String countryString = countrymap.get(node.getCountryCode());
//			if (countryString != null) {
//				node.setCountryName(countryString);
//			}
//			String provinceString = provinceMap.get(node.getProvince());
//			if (provinceString != null) {
//				node.setProvince(provinceString);
//			}
//		}
//
//		global.log(Level.CONFIG, "Check point7 in parseSarscovFromContent, memory: {0}",
//				EGPSUtil.getAlreadyUsedJVMMemory());
//
//		global.log(Level.CONFIG, "Check point8 in parseSarscovFromContent, memory: {0}",
//				EGPSUtil.getAlreadyUsedJVMMemory());
//		sarsCov2Data.setRootNode(newRoot);
		return sarsCov2Data;
	}

	private static LeafRequiredElement[] firstStep2parseAccessionNumberFileContent(byte[] accessionFileByte) {

		ArrayList<LeafRequiredElement> arrayList = new ArrayList<>(8388608);
		int length = accessionFileByte.length;

		LeafRequiredElement currAccessionNumberIndex = new LeafRequiredElement();

		final String headerString = "Outgroup_GX-P1E	Outgroup_GX-P1E\nOutgroup_RaTG13	Outgroup_RaTG13\n\n";
		arrayList.add(null);
		int accStart = headerString.length();
		int accEnd = 0;

		int isolateStart = 0;
		int isolateEnd = 0;

		for (int i = accStart; i < length; i++) {
			byte curr = accessionFileByte[i];

			if (curr == LF) {

				if (i == isolateEnd + 1) {
					// this line is empty
					accStart = i + 1;
					isolateEnd = i;
					arrayList.add(null);
					continue;
				}
				isolateEnd = i;
				currAccessionNumberIndex.accessionNumberStart = accStart;
				currAccessionNumberIndex.accessionNumberLength = accEnd - accStart;
				currAccessionNumberIndex.isolateNameStart = isolateStart;
				currAccessionNumberIndex.isolateNameLength = isolateEnd - isolateStart;

				arrayList.add(currAccessionNumberIndex);
				currAccessionNumberIndex = new LeafRequiredElement();
				accStart = i + 1;
			} else if (curr == TAB) {
				accEnd = i;
				isolateStart = i + 1;
			}
		}

		LeafRequiredElement[] index2AccessionNumberInstance = arrayList.toArray(new LeafRequiredElement[0]);
		return index2AccessionNumberInstance;
	}

	public static void exportRootNode2standardV2(CGB2ParsedResult result, NCov19Data<SampleNode> sarsCov2Data,
			OutputStream outputStream) throws Exception {

		final int TAB = '\t';
		final int LF = '\n';

		LeafRequiredElement[] leafIndex2leafRequiredElementMaps = result.leafIndex2leafRequiredElementMaps;

		SampleNode rootNode = sarsCov2Data.getRootNode();
		List<SampleNode> leaves = EvolNodeUtil.getLeaves(rootNode);
		Iterator<SampleNode> iterator = leaves.iterator();
		while (iterator.hasNext()) {
			SampleNode next = iterator.next();
			// 注意，如果是一个外群则不考虑，外群因为是固定的，所有这里就写死了。
			if (next.getLocalDate() == null) {
				iterator.remove();
			}
		}
		// 初始长度，也许需要改
		int outputArraySize = leafIndex2leafRequiredElementMaps.length;

		ZipArchiveOutputStream zipArchiveOutputStream = new ZipArchiveOutputStream(
				new BufferedOutputStream(outputStream, 1 << 27));

		// 可以设置压缩等级
		zipArchiveOutputStream.setLevel(5);
		// 表示进行压缩，不归档
		zipArchiveOutputStream.setMethod(ZipArchiveEntry.DEFLATED);

		{
			// ====================首先写入accessionNumbers.txt文件的内容
			ZipArchiveEntry entry = new ZipArchiveEntry(
					NeededResource4SARSCov2.ACCESSIONNUMBERSFILENAME.concat("_sample.txt"));
			entry.setSize(99999);
			// 在zip中创建一个文件
			zipArchiveOutputStream.putArchiveEntry(entry);
			// 并写入内容

			byte[][] outputByteArray = new byte[outputArraySize][];

			int maxOutputArray = 0;
			for (SampleNode node : leaves) {
				int leafIndex = node.getCgbIDFirst();
				if (leafIndex > maxOutputArray) {
					maxOutputArray = leafIndex;
				}

				LeafRequiredElement leafRequiredElement = leafIndex2leafRequiredElementMaps[leafIndex];

				int arrayLen = leafRequiredElement.isolateNameLength + leafRequiredElement.accessionNumberLength + 1;

				byte[] array = new byte[arrayLen];
				System.arraycopy(result.leafRequiredElementInformationArray, leafRequiredElement.isolateNameStart,
						array, 0, leafRequiredElement.isolateNameLength);
				array[leafRequiredElement.isolateNameLength] = TAB;

				System.arraycopy(result.leafRequiredElementInformationArray, leafRequiredElement.accessionNumberStart,
						array, leafRequiredElement.isolateNameLength + 1, leafRequiredElement.accessionNumberLength);

				outputByteArray[leafIndex] = array;
			}

			byte[] bytes = FastCGBDataParser.headerStringOfAccFile.getBytes(StandardCharsets.US_ASCII);
			zipArchiveOutputStream.write(bytes);
			int totalSize = bytes.length;
			// Don not need the output LF
			for (int i = 1; i <= maxOutputArray; i++) {
				byte[] bs = outputByteArray[i];
				if (bs != null) {
					zipArchiveOutputStream.write(bs);
					totalSize += bs.length;
				}
				zipArchiveOutputStream.write(LF);
				totalSize++;
			}

			// 设置size，读取的时候需要
			entry.setSize(totalSize);
			// 完成一个文件的写入
			zipArchiveOutputStream.closeArchiveEntry();

			// ====================完成accessionNumbers.txt文件的内容
		}

		{
			ZipArchiveEntry entry = new ZipArchiveEntry(NeededResource4SARSCov2.MAINDATAFILENAME.concat("_sample.txt"));
			entry.setSize(9999);
			// 在zip中创建一个文件
			zipArchiveOutputStream.putArchiveEntry(entry);

			zipArchiveOutputStream.write("#SARS-CoV-2 format eGPS v3.0".getBytes(StandardCharsets.US_ASCII));
			zipArchiveOutputStream.write(LF);

			zipArchiveOutputStream.write("Updated on ".getBytes(StandardCharsets.US_ASCII));
			int daysAccording2referencedDate = getDaysAccording2referencedDate(LocalDate.now());
			zipArchiveOutputStream
					.write(String.valueOf(daysAccording2referencedDate).getBytes(StandardCharsets.US_ASCII));
			zipArchiveOutputStream.write(COLON);
			zipArchiveOutputStream.write(String.valueOf(rootNode.getSize()).getBytes(StandardCharsets.US_ASCII));
			zipArchiveOutputStream.write(LF);

			zipArchiveOutputStream
					.write("Genome size 29903 | considered from 100 to 29800\n".getBytes(StandardCharsets.US_ASCII));

			zipArchiveOutputStream.write("Mutation rate per site per year: ".getBytes(StandardCharsets.US_ASCII));
			zipArchiveOutputStream.write(sarsCov2Data.getMutationRateString().getBytes(StandardCharsets.US_ASCII));
			zipArchiveOutputStream.write(LF);

			List<String> dealWithProvinces = dealWithProvinces(leaves);
			codeForInternalUse(rootNode, zipArchiveOutputStream);
			zipArchiveOutputStream.write(LF);

			for (String string : dealWithProvinces) {
				zipArchiveOutputStream.write(string.getBytes(StandardCharsets.US_ASCII));
				zipArchiveOutputStream.write(LF);
			}

			zipArchiveOutputStream.closeArchiveEntry();

		}

		// 再次写如
		zipArchiveOutputStream.close();

	}

	private static void codeForInternalUse(SampleNode node, ZipArchiveOutputStream outputStream) throws IOException {
		int childCount = node.getChildCount();

		if (childCount == 0) {
			// sBuilder.append( leafCoder.codeNode(node));
			// 写入叶子的信息
			writeTheLeafNodeInformation(node, outputStream);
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

	private static void writeTheLeafNodeInformation(SampleNode node, ZipArchiveOutputStream outputStream)
			throws IOException {

//		{
//			int leafIndex = node.getCgbIDFirst();
//			byte[] bytes = String.valueOf(leafIndex).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		
//		LocalDate localDate = node.getLocalDate();
//		if (localDate == null) {
//			//节点索引号:突变:采样日期:病人性别:病人年龄:国家代码:省份代 码或省份:氨基酸突变
//			for (int i = 1; i < 7; i++) {
//				outputStream.write(COLON);
//			}
//			// is outgroup
//			return;
//		}
//
//		{
//			byte[] nuclMutString = node.getMutationString().getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(nuclMutString);
//			outputStream.write(COLON);
//		}
//		{
//			int date = IOEncapsulator.getDaysAccording2referencedDate(localDate);
//			byte[] bytes = String.valueOf(date).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		{
//			char sexual = node.getSexual();
//			if (sexual == ByteInformationDecoder.BLANK_CHAR) {
//
//			} else {
//				outputStream.write(sexual);
//			}
//			outputStream.write(COLON);
//
//		}
//
//		{
//			double age = node.getAge();
//			if (age == ByteInformationDecoder.NO_AGE_INFORMATION_INDEX) {
//
//			} else {
//
//				byte[] bytes = String.valueOf(age).getBytes(StandardCharsets.US_ASCII);
//				outputStream.write(bytes);
//			}
//			outputStream.write(COLON);
//		}
//
//		{
//			int contryCode = node.getCountryCode();
//			byte[] bytes = String.valueOf(contryCode).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		{
//			String province = node.getProvince();
//			byte[] bytes = String.valueOf(province).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		{
//			byte[] aaMutString = node.getAaMutationString().getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(aaMutString);
//
//		}
	}

	private static void writeTheInternalNodeInformation(SampleNode node, ZipArchiveOutputStream outputStream)
			throws IOException {

//		LocalDate localDate = node.getLocalDate();
//		if (localDate == null) {
//			//突变:推测日期:置信区间下限偏移量:置信区间上移偏移:size:numOfChildren:CGBID:氨基酸突变
//			for (int i = 0; i < 7; i++) {
//				outputStream.write(COLON);
//			}
//			return;
//		}
//		
//		{
//			byte[] nuclMutString = node.getMutationString().getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(nuclMutString);
//			outputStream.write(COLON);
//		}
//
//		{
//			
//			int date = IOEncapsulator.getDaysAccording2referencedDate(localDate);
//			byte[] bytes = String.valueOf(date).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		{
//			int confidenceIntervalUpwardOffset = node.getConfidenceIntervalUpwardOffset();
//			byte[] bytes = String.valueOf(confidenceIntervalUpwardOffset).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		{
//			int confidenceIntervalDownwardOffset = node.getConfidenceIntervalDownwardOffset();
//			byte[] bytes = String.valueOf(confidenceIntervalDownwardOffset).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		{
//			int size = node.getSize();
//			byte[] bytes = String.valueOf(size).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		{
//			int size = node.getNumOfChildren();
//			byte[] bytes = String.valueOf(size).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes);
//			outputStream.write(COLON);
//		}
//		{
//			byte[] bytes1 = String.valueOf(node.getCgbIDFirst()).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes1);
//			outputStream.write(ByteInformationDecoder.DOT);
//			byte[] bytes2 = String.valueOf(node.getCgbIDLast()).getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(bytes2);
//			outputStream.write(COLON);
//		}
//
//		{
//			byte[] aaMutString = node.getAaMutationString().getBytes(StandardCharsets.US_ASCII);
//			outputStream.write(aaMutString);
//
//		}
	}

	private static List<String> dealWithProvinces(List<SampleNode> leaves) {

		Map<String, Integer> provinceName2countMap = new HashMap<>(15000);
		for (SampleNode tNode : leaves) {
			Node4BasicNCov19 node = (Node4BasicNCov19) tNode;
			// 外群没有这个属性
			String province = node.getProvince();

			if (provinceName2countMap.containsKey(province)) {
				Integer integer = provinceName2countMap.get(province);
				provinceName2countMap.put(province, ++integer);
			} else {
				provinceName2countMap.put(province, 1);
			}
		}

		Set<Entry<String, Integer>> entrySet = provinceName2countMap.entrySet();
		Iterator<Entry<String, Integer>> iterator = entrySet.iterator();
		while (iterator.hasNext()) {
			Entry<String, Integer> next = iterator.next();
			if (next.getValue() < 2) {
				iterator.remove();
			}
		}

		List<String> ret = new LinkedList<>();
		int index = 0;
		List<Entry<String, Integer>> entries = new ArrayList<>(entrySet);
		entries.sort(new Comparator<Entry<String, Integer>>() {
			@Override
			public int compare(Entry<String, Integer> o1, Entry<String, Integer> o2) {
				return o2.getValue().compareTo(o1.getValue());
			}
		});
		Map<String, String> provinceName2indexes = new HashMap<>(15000);
		for (Entry<String, Integer> entry : entries) {
			if (entry.getKey().isEmpty()) {
				continue;
			}
			provinceName2indexes.put(entry.getKey(), String.valueOf(index));
			ret.add(entry.getKey());
			index++;

		}

		for (EvolNode tNode : leaves) {
			Node4BasicNCov19 node = (Node4BasicNCov19) tNode;
			String province = node.getProvince();
			String integer = provinceName2indexes.get(province);
			if (integer != null) {
				node.setProvince(integer);
			}
		}

		return ret;
	}

//	public static void main(String[] args) {
//
//		Logger global = Logger.getGlobal();
//		Logger parent = global.getParent();
//		parent.setLevel(Level.FINER);
//
//		for (Handler handler : parent.getHandlers()) {
//			handler.setLevel(Level.ALL);
//		}
//
//		global.finest("Hi this is config.");
//		try {
//			FileInputStream fileReader = new FileInputStream(
//					"/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_7July.out/a4/adj1/sampled.zip");
//			NCov19Data<GraphicsNode> data = readZippedFileFromWebServer(fileReader);
//			String humanSizeOf = RamUsageEstimator.humanSizeOf(data);
//			System.out.println("Size is " + humanSizeOf);
//		} catch (Exception e) {
//			e.printStackTrace();
//		}
//	}

}
