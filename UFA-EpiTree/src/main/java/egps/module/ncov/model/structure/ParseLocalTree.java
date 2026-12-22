package egps.module.ncov.model.structure;

import static java.time.temporal.ChronoUnit.DAYS;

import java.io.File;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import org.apache.commons.lang3.tuple.Pair;

import egps.common.util.EGPSUtil;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.evoltree.treelightmodel.TreeParseAssistantByBytes;
import egps.module.ncov.io.BulkyZipDataReader;
import egps.module.ncov.io.CompressedFileReader;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.valuable.CGBNodeUtil;

/**
 * 局部树解析
 * 
 * @title ParseLocalTree
 * @createdDate 2022-03-28 16:46
 * @lastModifiedDate 2022-03-28 16:46
 * @author yjn
 * @param <T>
 * @since 1.7
 * 
 */
public class ParseLocalTree<T extends Node4BasicNCov19> {

	private static final LocalDate referencedTime = LocalDate.of(2019, 12, 1);
	private static final LocalDate localDatePoolStartTime = LocalDate.of(2019, 10, 1);
	private static final int adjIndex = (int) ChronoUnit.DAYS.between(localDatePoolStartTime, referencedTime);
	static Logger globalLogger= Logger.getGlobal();


	private TreeParseAssistantByBytes treeParseAssistant = new TreeParseAssistantByBytes();
  

	// 常用字符
	final static char LEFT_BRACKET = '(';
	final static char RIGHT_BRACKET = ')';
	final static char COMMA = ',';
	final static char COLON = ':';


	/**
	 * 
	 * 给定两个节点的index和树的字符串，找到包含两个节点最小子树的字符串
	 * 
	 * @title parse
	 * @createdDate 2022-03-28 16:47
	 * @lastModifiedDate 2022-03-28 16:47
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param index4Node1
	 * @param index4Node2
	 * @param treeLine
	 * @return void
	 * @throws Exception
	 */
	public String parse(String index4Node1, String index4Node2, String treeLine) throws Exception {

		globalLogger.setLevel(Level.INFO);
		globalLogger.info("开始局部树解析");
		// 记录两个节点的NodeIndex在treeLine里对应的charIndex
		int node1IndexStart = 0;
		int node1IndexEnd = 0;
		int node2IndexStart = 0;
		int node2IndexEnd = 0;

		int lineLength = treeLine.length();
		int lineIndex = 0;
		// 遍历树的字符串,找到两个nodeIndex在treeLine中的位置
		while (lineIndex < lineLength) {
			char c = treeLine.charAt(lineIndex);
			// 如果为逗号或者前括号则提取后面的叶子的index信息
			if (c == ',' || c == '(') {
				if (treeLine.charAt(lineIndex + 1) != '(') {
					int nodeIndexStart = lineIndex + 1;
					int nodeIndexEnd = lineIndex + 1;
					while (treeLine.charAt(nodeIndexEnd) != ':') {
						nodeIndexEnd++;
					}
					String nodeIndex = treeLine.substring(nodeIndexStart, nodeIndexEnd);

					if (nodeIndex.equals(index4Node1)) {
						node1IndexStart = nodeIndexStart;
						node1IndexEnd = nodeIndexEnd;
					}
					if (nodeIndex.equals(index4Node2)) {
						node2IndexStart = nodeIndexStart;
						node2IndexEnd = nodeIndexEnd;
					}
				}

			}
			lineIndex++;
		}

		globalLogger.config("找到两个index");
		// 找两个节点的前后关系
		int smallStart = node1IndexStart;
		int bigEnd = node1IndexEnd;
		if (node1IndexStart < node2IndexStart) { // node1在前
			bigEnd = node2IndexEnd;
		} else { // node2在前
			smallStart = node2IndexStart;
		}

		// 寻找最小共有括号
		// 建一个从2019.10.1到接口文件生成时间的时间库数据，根据index获取的直接就是样本的LocalDate.这里没用2019.12.1是因为会有内节点时间早于此
		int updateDateIndex = 011421;

		LocalDate[] localDatePooL = new LocalDate[updateDateIndex + adjIndex + 1];
		for (int i = 0; i < updateDateIndex + adjIndex + 1; i++) {
			localDatePooL[i] = localDatePoolStartTime.plusDays(i);
		}

		int commonLeftBracket = smallStart - 1;
		int commonRightBracket = bigEnd + 1;
		for (int i = smallStart - 1; i >= 0; i--) {
			char c = treeLine.charAt(i);
			if (c == '(') {
				int rightBracket = treeParseAssistant.nextRelatedBracketIndex(treeLine, i);
				if (rightBracket > bigEnd) {
					commonLeftBracket = i;
					commonRightBracket = rightBracket;
					break;
				}
			}
		}

		globalLogger.config("找到最小括号对");
		// 提取字符串还要包括后括号后面的内节点信息,extractEndIndex记录提取信息结束的index
		int extractEndIndex = commonRightBracket + 1;
		for (int i = extractEndIndex; i < lineLength; i++) {
			char c = treeLine.charAt(i);
			if (c == ',' || c == ')') {
				break;
			}
			extractEndIndex++;
		}

		// 提取最小共有括号的字符串
		String string4LocalTree = treeLine.substring(commonLeftBracket, extractEndIndex);

		System.out.println(string4LocalTree);
//		GraphicsNode localTreeRoot = localTreeRootDecoder.decode(string4LocalTree);

		globalLogger.info("提取字符串完成");
		return string4LocalTree;
	}

	




	

	/**
	 * 
	 * 根据接口文件字符串直接生成抽样的树
	 * 
	 * @title sampleSarscovFromContent
	 * @createdDate 2022-04-07 19:13
	 * @lastModifiedDate 2022-04-07 19:13
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param <T>
	 * @param mainDataFileContentStrings
	 * @param accessionFileContentStrings
	 * @param clz
	 * @return
	 * @throws Exception
	 * @return NCov19Data<T>
	 */
	public <T extends Node4BasicNCov19> NCov19Data<T> sampleSarscovFromContent(List<String> mainDataFileContentStrings,
			List<String> accessionFileContentStrings, Class<T> clz,int sampleSize) throws Exception {

		List<String> inputStrings = mainDataFileContentStrings;

		NCov19Data<T> sarsCov2Data = new NCov19Data<>();
		sarsCov2Data.setVersionInfo(inputStrings.get(IOEncapsulator.indexOfVersionInfor));

		String genomeSizeString = inputStrings.get(IOEncapsulator.indexOfGenomeSize);
		sarsCov2Data.setGenomeSizeString(genomeSizeString);

		int indexOfFrom = genomeSizeString.indexOf("from");
		int indexOfTo = genomeSizeString.indexOf("to");
		String from = genomeSizeString.substring(indexOfFrom + 4, indexOfTo).trim();
		String to = genomeSizeString.substring(indexOfTo + 2).trim();
		sarsCov2Data.setConstrainedFromLocation(Integer.parseInt(from));
		sarsCov2Data.setConstrainedToLocation(Integer.parseInt(to));

		sarsCov2Data.setMutationRateString(inputStrings.get(IOEncapsulator.indexOfMutationRate));

		String updateDateString = inputStrings.get(IOEncapsulator.indexOfDate).substring("Updated on ".length());
		int indexOf = updateDateString.indexOf(":");
		if (indexOf > -1) {
			updateDateString = updateDateString.substring(0, indexOf);
		}
		int updateDateIndex;

		if (sarsCov2Data.isFormatVersion2()) {// 接口文件格式是v2的
			IOEncapsulator.isAccessionNumberFileExportWithFormatGreaterV2 = true;
			updateDateIndex = Integer.parseInt(updateDateString);
			LocalDate dateAccording2daysDiffWithReferencedDate = IOEncapsulator
					.getDateAccording2daysDiffWithReferencedDate(updateDateIndex);
			sarsCov2Data.setDate(dateAccording2daysDiffWithReferencedDate);
		} else {// 接口文件格式v1
			LocalDate parse = LocalDate.parse(updateDateString, IOEncapsulator.sixCharsDateTimeFormatter);

			updateDateIndex = (int) DAYS.between(referencedTime, parse);
			sarsCov2Data.setDate(parse);
		}

		Logger global = Logger.getGlobal();
		global.log(Level.CONFIG, "Check point1 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		// 建一个从2019.10.1到接口文件生成时间的时间库数据，根据index获取的直接就是样本的LocalDate.这里没用2019.12.1是因为会有内节点时间早于此
		LocalDate[] localDatePooL = new LocalDate[updateDateIndex + adjIndex + 1];
		for (int i = 0; i < updateDateIndex + adjIndex + 1; i++) {
			localDatePooL[i] = localDatePoolStartTime.plusDays(i);
		}

		LeafNodeCoderDecoder<T> p1 = new LeafNodeCoderDecoder<>(localDatePooL, clz);
		InternalNodeCodeDecoder<T> p2 = new InternalNodeCodeDecoder<>(localDatePooL, clz);
		p1.setAssignEmptyMutationsWithConstantValue(IOEncapsulator.assignEmptyMutationsWithConstantValue);
		p2.setAssignEmptyMutationsWithConstantValue(IOEncapsulator.assignEmptyMutationsWithConstantValue);

		global.log(Level.CONFIG, "Check point2 in parseSarscovFromContent, core decode procedure, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		// 开始字符串解析了，这部分修改成只解析sample样本，用sampleDecode()这个新方法替换了原来的treeDecoder.decode()
		List<String> mustSampleCladeList = new ArrayList<String>();
		
		SampleTreeDecoder<T> treeDecoder = new SampleTreeDecoder<>(p1, p2);
		T newRoot = treeDecoder.sampleDecode(inputStrings.get(IOEncapsulator.indexOfTree), mustSampleCladeList, sampleSize);
//		T newRoot = sampleDecode(inputStrings.get(IOEncapsulator.indexOfTree), mustSampleCladeList, 1000, p1, p2);

		global.log(Level.CONFIG, "Check point3 in parseSarscovFromContent, finish core decode procedure, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		// 设置省份map
		Map<String, String> provinceMap = IOEncapsulator.getIndex2ProvinceDivisionMap(inputStrings);

		// int leafNumber = TreePropertyCalculator.getLeafNumber(newRoot);

		global.log(Level.CONFIG, "Check point4 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		// 获取index和名字以及index和acc num的map
		Pair<Map<Integer, String>, Map<Integer, String>> nameIndex2NameMapAnd2AccMap = getNameIndex2NameMapAnd2AccMap(
				accessionFileContentStrings);
		global.log(Level.CONFIG, "Check point5 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		// 赋予accessionNumber
		Map<Integer, String> accessionNumberMap = nameIndex2NameMapAnd2AccMap.getRight();
		// 将名字从index转化为真实name的map
		List<EvolNode> listOfLeaves = CGBNodeUtil.getLeavesByStackIteration(newRoot);

		if (listOfLeaves.size() != accessionNumberMap.size()) {

			System.out.println("TreePropertyCalculator.getLeaves(newRoot).size() = " + listOfLeaves.size());
			System.out.println("accessionNumberMap.size() = " + accessionNumberMap.size());

			if (listOfLeaves.size() < accessionNumberMap.size()) {
				System.err.println("Warings: records in accessionNumber file greater than mainData file!");
			} else {
				throw new IllegalArgumentException("The two main files are not Consistent! Please check by yourself!");
			}
		}

		global.log(Level.CONFIG, "Check point6 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		Map<Integer, String> nameMap = nameIndex2NameMapAnd2AccMap.getLeft();

		// 将国家从index转化为真实name的map
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		List<Country> allCountryCountries = countryJsonOperator.getAllCountryCountries();
		Map<Integer, String> countrymap = new HashMap<Integer, String>();
		for (Country country : allCountryCountries) {
			countrymap.put(country.getDiallingCode(), country.getCountryName());
		}

		for (EvolNode tNode : listOfLeaves) {
			Node4BasicNCov19 node = (Node4BasicNCov19) tNode;
			// 这时候node的name还是mainData文件中的index，后面会替换成名字
			Integer index = new Integer(node.getName());
			// index属性赋值,只有叶子在接口文件中有index
			// 现在不需要这个了//node.setDoubleVariable(index);
			// 需要设计第一个CGBID
			node.setCgbIDFirst(index);
			String accessionNumber = accessionNumberMap.get(index);
			if (accessionNumber != null) {
				node.setAccessionNumber(accessionNumber);
			}
			String nameString = nameMap.get(index);
			if (nameString != null) {
				node.setName(nameString);
			}
			String countryString = countrymap.get(node.getCountryCode());
			if (countryString != null) {
				node.setCountryName(countryString);
			}
			String provinceString = provinceMap.get(node.getProvince());
			if (provinceString != null) {
				node.setProvince(provinceString);
			}
		}

		global.log(Level.CONFIG, "Check point7 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		// 初始化CGB ID
		initializeCGBIDs(newRoot);

		global.log(Level.CONFIG, "Check point8 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		sarsCov2Data.setRootNode(newRoot);

		/**
		 * Map<Character, Integer> map = new HashMap<Character, Integer>();
		 * TreeOperationUtil.recursiveIterateTreeIF(newRoot, node -> {
		 * 
		 * int childCount = node.getChildCount(); String tt = childCount + ""; char ch =
		 * tt.charAt(0); if (map.containsKey(ch)) { int count = map.get(ch); count =
		 * count + 1; map.put(ch, count); } else { map.put(ch, 1); } });
		 * 
		 * // 遍历map集合 Set<Character> keySet = map.keySet(); for (Character chars :
		 * keySet) { System.out.println("字符:" + chars + "，出现的次数为：" + map.get(chars)); }
		 */

		IOEncapsulator.isAccessionNumberFileExportWithFormatGreaterV2 = false;

		return sarsCov2Data;
	}



	/**
	 * 
	 * TODO 这个方法 IOEncapsulator里也有，但是是private的，现在暂时贴过来
	 * 
	 * @title initializeCGBIDs
	 * @createdDate 2022-04-07 16:13
	 * @lastModifiedDate 2022-04-07 16:13
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return int
	 */
	private static int initializeCGBIDs(Node4BasicNCov19 node) {
		int childCount = node.getChildCount();
		if (childCount == 0) {
			return node.getCgbIDFirst();
		} else {
			int firstMinChildID = Integer.MAX_VALUE;
			int secondMinChildID = Integer.MAX_VALUE;
			for (int i = 0; i < childCount; i++) {
				Node4BasicNCov19 child = (Node4BasicNCov19) node.getChildAt(i);
				int childID = initializeCGBIDs(child);

				if (childID < firstMinChildID) {
					secondMinChildID = firstMinChildID;
					firstMinChildID = childID;
				} else if (childID < secondMinChildID) {
					secondMinChildID = childID;
				}
			}
			node.setCgbIDFirst(firstMinChildID);
			node.setCgbIDLast(secondMinChildID);

			return firstMinChildID;
		}
	}

	/**
	 * 
	 * TODO 这个方法 IOEncapsulator里也有，但是是private的，现在暂时贴过来
	 * 
	 * @title getNameIndex2NameMapAnd2AccMap
	 * @createdDate 2022-04-07 16:11
	 * @lastModifiedDate 2022-04-07 16:11
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param readedLines
	 * @return
	 * @return Pair<Map<Integer,String>,Map<Integer,String>>
	 */
	private static Pair<Map<Integer, String>, Map<Integer, String>> getNameIndex2NameMapAnd2AccMap(
			List<String> readedLines) {
//			赋予accessionNumber
		Map<Integer, String> accessionNumberMap = new HashMap<>(4000000);
		// 将名字从index转化为真实name的map
		Map<Integer, String> nameMap = new HashMap<>(4000000);

		if (IOEncapsulator.isAccessionNumberFileExportWithFormatGreaterV2) {
			final int startIndex = -2; // 两个外群
			int iterator = startIndex;

			final char sep = '\t';
			for (String string : readedLines) {
				if (string.length() > 0) {
					int indexOf = string.indexOf(sep);
					Integer nameIndex = iterator;
					String name = string.substring(0, indexOf);
					String acc = string.substring(indexOf + 1);

					// 为了加快速度把这种check的东西去掉，先不删除，可能有用
//					if (nameMap.containsKey(nameIndex) || accessionNumberMap.containsKey(nameIndex)) {
//						System.err.println("Error happened\t" + string + IOEncapsulator.class);
//					}
					nameMap.put(nameIndex, name);
					accessionNumberMap.put(nameIndex, acc);
				}

				iterator++;
			}
		} else {
			int size = readedLines.size();
			for (int i = 2; i < size; i++) {
				String temp = readedLines.get(i).trim();
				if (temp.length() == 0) {
					continue;
				}

				String[] split = temp.split("\t");
				Integer nameIndex = new Integer(split[0]);
				String name = split[1];
				String acc = split[2];

				if (nameMap.containsKey(nameIndex) || accessionNumberMap.containsKey(nameIndex)) {
					System.err.println("Error happened\t" + temp + IOEncapsulator.class);
				}
				nameMap.put(nameIndex, name);
				accessionNumberMap.put(nameIndex, acc);
			}
		}
		return Pair.of(nameMap, accessionNumberMap);

	}

	public static void main(String[] args) throws Exception {
//		 一次性创建PrintStream输出流
//		try {
//			PrintStream ps = new PrintStream(
//					new FileOutputStream("C:\\Users\\yjn\\Desktop\\ParseLocalTreeTest\\log.txt"));
//			System.setOut(ps);
//		} catch (FileNotFoundException e) {
//			e.printStackTrace();
//		}
//===============================
//		String s;
//		BufferedReader bf = new BufferedReader(
//				new FileReader(new File("C:\\Users\\yjn\\Desktop\\ParseLocalTreeTest\\2020-12-28\\mainDataFile.txt")));
//		int lineNumber = 1;
//		while ((s = bf.readLine()) != null) {
//
//			if (lineNumber == 5) {
//				String treeLine = s;
//				ParseLocalTree.parse("44", "45", treeLine);
//
//			}
//
//			lineNumber++;
//		}
//		=======

//		===生成一个NCov19Data的方法==
		NCov19Data<GraphicsNode> data = null;
		List<String> mainFileContents = null;
		List<String> accFileContents = null;
		CompressedFileReader bulkyZipDataReader = new BulkyZipDataReader();
		bulkyZipDataReader
				.setZipFile("C:\\Users\\yjn\\Desktop\\ParseLocalTreeTest\\data.2022-02-15\\data.2022-02-15.zip");

//		bulkyZipDataReader.setZipFile("C:\\Users\\yjn\\Desktop\\treeSample\\1210\\sample.zip");
		globalLogger.setLevel(Level.INFO);
		FileHandler  fileHandler = new FileHandler("C:\\Users\\yjn\\Desktop\\ParseLocalTreeTest\\log.txt");
		fileHandler.setFormatter(new SimpleFormatter());//新建一个格式类，让它指定
		globalLogger.addHandler(fileHandler);
		
		//在控制台中不显示
		globalLogger.setUseParentHandlers(false);
		globalLogger.log(Level.INFO, "开始读入文件", EGPSUtil.getAlreadyUsedJVMMemory());
	
		Pair<List<String>, List<String>> phylogeneticTreeDataInformation = bulkyZipDataReader
				.getPhylogeneticTreeDataInformation();
		mainFileContents = phylogeneticTreeDataInformation.getLeft();
		accFileContents = phylogeneticTreeDataInformation.getRight();

//		ParseLocalTree parseLocalTree = new ParseLocalTree();
//		mainFileContents.set(4, parseLocalTree.parse("108368", "116988", mainFileContents.get(4)));

//		System.out.println("样本量为" + parseLocalTree.countCladeSize(mainFileContents.get(4)));
//		log1.info("nwk解析成树");
//		data = IOEncapsulator.parseSarscovFromContent(mainFileContents, accFileContents, GraphicsNode.class);
//
//		GraphicsNode localRoot = data.getRootNode();
//		log1.info("finish");

//		====新的sample测试==
		
		ParseLocalTree parseLocalTree = new ParseLocalTree();
		NCov19Data sampleData=parseLocalTree.sampleSarscovFromContent(mainFileContents, accFileContents, GraphicsNode.class,10000);
		IOEncapsulator.exportRootNode2standardV2(sampleData, new File("C:\\Users\\yjn\\Desktop\\ParseLocalTreeTest\\mainDataFile.txt"), new File("C:\\Users\\yjn\\Desktop\\ParseLocalTreeTest\\accessionNumbers.txt"));
	}
}
