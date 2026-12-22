package egps.module.ncov.model.structure;

import static java.time.temporal.ChronoUnit.DAYS;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;

import egps.common.model.datatransfer.TwoTuple;
import egps.common.util.EGPSUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.evoltree.treelightmodel.TreeCoderLessMemory;
import egps.module.evoltree.treelightmodel.TreeDecoderLessMemory;
import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.model.ncov19.VirusStrainsMetaInfoReader;
import egps.valuable.CGBNodeUtil;

/**
 * 
 * cgb的接口文件的读入和输出类
 * 
 * @title IOEncapsulator
 * @createdDate
 * @lastModifiedDate
 * @author
 * @since 1.7
 *
 */
public class IOEncapsulator {

	public static final int indexOfVersionInfor = 0;
	public static final int indexOfDate = 1;
	public static final int indexOfGenomeSize = 2;
	public static final int indexOfMutationRate = 3;
	public static final int indexOfTree = 4;
	public static final int indexOfLocationStartLine = 5;

	static String formatVersion = "1.1";// 1.1 2.0
	public static boolean isAccessionNumberFileExportWithFormatGreaterV2 = false;
	static int totalVirusCount;

	public static final LocalDate referencedTime = LocalDate.of(2019, 12, 1);
	protected static final LocalDate localDatePoolStartTime = LocalDate.of(2019, 10, 1);
	/**
	 * adjIndex是一个localDatePoolStartTime和referencedTime的index的矫正值
	 */
	protected static final int adjIndex = (int) ChronoUnit.DAYS.between(localDatePoolStartTime, referencedTime);
	private static final String CGB_HEADER = "CGB";
	public static final DateTimeFormatter sixCharsDateTimeFormatter = DateTimeFormatter.ofPattern("MMddyy");

	public static boolean assignEmptyMutationsWithConstantValue = false;

	/**
	 * 预留了一个supplement file！
	 * 
	 * @param mainDataFile
	 * @param accFile
	 * @return
	 * @throws IOException
	 */
	public static NCov19Data<Node4BasicNCov19> parseSarscovFromDataFile(File mainDataFile, File accFile)
			throws Exception {
		return parseSarscovFromContent(FileUtils.readLines(mainDataFile), FileUtils.readLines(accFile));
	}

	public static int getAdjindex() {
		return adjIndex;
	}

	public static NCov19Data<Node4BasicNCov19> parseSarscovFromContent(List<String> mainDataFileContentStrings,
			List<String> accessionFileContentStrings) throws Exception {
		return parseSarscovFromContent(mainDataFileContentStrings, accessionFileContentStrings, Node4BasicNCov19.class);
	}

	public static <T extends Node4BasicNCov19> NCov19Data<T> parseSarscovFromContent(
			List<String> mainDataFileContentStrings, List<String> accessionFileContentStrings, Class<T> clz)
			throws Exception {

		List<String> inputStrings = mainDataFileContentStrings;

		NCov19Data<T> sarsCov2Data = new NCov19Data<>();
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
		int updateDateIndex;

		if (sarsCov2Data.isFormatVersion2()) {
			isAccessionNumberFileExportWithFormatGreaterV2 = true;
			updateDateIndex = Integer.parseInt(updateDateString);
			LocalDate dateAccording2daysDiffWithReferencedDate = getDateAccording2daysDiffWithReferencedDate(
					updateDateIndex);
			sarsCov2Data.setDate(dateAccording2daysDiffWithReferencedDate);
			
			WholeGenomeRecover0304.setMutationParseOldWay(true);
		}else if (sarsCov2Data.isFormatVersion3()) {
			isAccessionNumberFileExportWithFormatGreaterV2 = true;
			updateDateIndex = Integer.parseInt(updateDateString);
			LocalDate dateAccording2daysDiffWithReferencedDate = getDateAccording2daysDiffWithReferencedDate(
					updateDateIndex);
			sarsCov2Data.setDate(dateAccording2daysDiffWithReferencedDate);
			WholeGenomeRecover0304.setMutationParseOldWay(false);
		} else {
			LocalDate parse = LocalDate.parse(updateDateString, sixCharsDateTimeFormatter);

			updateDateIndex = (int) DAYS.between(referencedTime, parse);
			sarsCov2Data.setDate(parse);
		}

		Logger global = Logger.getGlobal();
		global.log(Level.FINER, "Check point1 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		// 建一个从2019.10.1到接口文件生成时间的时间库数据，根据index获取的直接就是样本的LocalDate.这里没用2019.12.1是因为会有内节点时间早于此

		LocalDate[] localDatePooL = new LocalDate[updateDateIndex + adjIndex + 1];
		for (int i = 0; i < updateDateIndex + adjIndex + 1; i++) {
			localDatePooL[i] = localDatePoolStartTime.plusDays(i);
		}

		LeafNodeCoderDecoder<T> p1 = new LeafNodeCoderDecoder<>(localDatePooL, clz);
		InternalNodeCodeDecoder<T> p2 = new InternalNodeCodeDecoder<>(localDatePooL, clz);
		p1.setAssignEmptyMutationsWithConstantValue(assignEmptyMutationsWithConstantValue);
		p2.setAssignEmptyMutationsWithConstantValue(assignEmptyMutationsWithConstantValue);
		// 可以读取文件来产生树！
		TreeDecoderLessMemory<T> treeDecoder = new TreeDecoderLessMemory<>(p1, p2);

		global.log(Level.FINER, "Check point2 in parseSarscovFromContent, core decode procedure, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		T newRoot = treeDecoder.decode(inputStrings.get(IOEncapsulator.indexOfTree));

		global.log(Level.FINER, "Check point3 in parseSarscovFromContent, finish core decode procedure, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		
		Map<String, String> provinceMap = getIndex2ProvinceDivisionMap(inputStrings);
		// int leafNumber = TreePropertyCalculator.getLeafNumber(newRoot);

		global.log(Level.FINER, "Check point4 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		Pair<Map<Integer, String>, Map<Integer, String>> nameIndex2NameMapAnd2AccMap = getNameIndex2NameMapAnd2AccMap(
				accessionFileContentStrings);
		global.log(Level.FINER, "Check point5 in parseSarscovFromContent, memory: {0}",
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

		global.log(Level.FINER, "Check point6 in parseSarscovFromContent, memory: {0}",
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

		global.log(Level.FINER, "Check point7 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());

		initializeCGBIDs(newRoot);

		global.log(Level.FINER, "Check point8 in parseSarscovFromContent, memory: {0}",
				EGPSUtil.getAlreadyUsedJVMMemory());
		sarsCov2Data.setRootNode(newRoot);

		setVersion2defaultValues();

		return sarsCov2Data;
	}

	public static Map<String, String> getIndex2ProvinceDivisionMap(List<String> inputStrings) {
		Map<String, String> provinceMap = new HashMap<>();
		int size = inputStrings.size();
		int provinceIndex = 0;
		for (int i = indexOfLocationStartLine; i < size; i++) {
			String string = inputStrings.get(i);
			if (string.isEmpty()) {
				break;
			}
			
			if (string.indexOf('\t') > -1) {
				String[] split = string.split("\t");
				provinceMap.put(split[0], split[1]);
			}else {
				provinceMap.put(String.valueOf(provinceIndex), string);
			}
			provinceIndex++;
		}
		return provinceMap;
	}

	/**
	 * 初始化CGBID
	 * 
	 * @param root
	 */
	public static int initializeCGBIDs(Node4BasicNCov19 node) {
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


	public static Pair<Map<Integer, String>, Map<Integer, String>> getNameIndex2NameMapAnd2AccMap(
			List<String> readedLines) {
//			赋予accessionNumber
		Map<Integer, String> accessionNumberMap = new HashMap<>(4000000);
		// 将名字从index转化为真实name的map
		Map<Integer, String> nameMap = new HashMap<>(4000000);

		if (isAccessionNumberFileExportWithFormatGreaterV2) {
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

	/**
	 * 注意： 如果这个方法运行了很长时间都没有反应，那很可能是树的拓扑结构出了问题。
	 * 
	 * @param sarsCov2Data
	 * @param outMainFile
	 * @param outAccFile
	 * @param totalInforFile
	 * @throws IOException
	 * @throws ParseException
	 */
	private static void exportRootNode2standard(NCov19Data sarsCov2Data, File outMainFile, File outAccFile,
			File totalInforFile) throws IOException, ParseException {

		Node4BasicNCov19 rootNode = sarsCov2Data.getRootNode();

		VirusStrainsMetaInfoReader readVirusStrainsInfo4Builder = new VirusStrainsMetaInfoReader();
		readVirusStrainsInfo4Builder.loadVirusStrainsInfo(totalInforFile);

		EvolNodeUtil.iterateByLevelTraverse(rootNode, node -> {
			if (node.getChildCount() == 0) {
				if (node.getLocalDate() != null) {
					VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(node.getAccessionNumber());
					if (virusStrain != null) {
						node.setProvince(virusStrain.region);
						node.setCountryName(virusStrain.country);
						node.setAge(virusStrain.patientAge);
						node.setLocalDate(virusStrain.getCollectionDate());
						node.setCgbIDFirst(virusStrain.index);
					}
				}
			}
		});

		exportRootNode2standard(sarsCov2Data, outMainFile, outAccFile);
	}

	private static TwoTuple<List<String>,Map<String,String>> dealWithProvincesAndCountries(Node4BasicNCov19 rootNode) {
		
		Map<String, Integer> provinceName2countMap = new HashMap<>(15000);
		List<EvolNode> leaves = CGBNodeUtil.getLeavesByRecursive(rootNode);
		for (EvolNode tNode : leaves) {
			Node4BasicNCov19 node = (Node4BasicNCov19) tNode;
			// 外群没有这个属性
			if (node.getLocalDate() != null) {
				String province = node.getProvince();

				if (provinceName2countMap.containsKey(province)) {
					Integer integer = provinceName2countMap.get(province);
					provinceName2countMap.put(province, ++integer);
				} else {
					provinceName2countMap.put(province, 1);
				}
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
		Map<String, Integer> provinceName2indexes = new HashMap<>(15000);
		Map<String, String> indexString2provinceName = new HashMap<>(15000);
		int index = 0;
		List<Entry<String, Integer>> entries = new ArrayList<>(entrySet);
		entries.sort(new Comparator<Entry<String, Integer>>() {
			@Override
			public int compare(Entry<String, Integer> o1, Entry<String, Integer> o2) {
				return o2.getValue().compareTo(o1.getValue());
			}
		});
		for (Entry<String, Integer> entry : entries) {
			if (entry.getKey().isEmpty()) {
				continue;
			}
			provinceName2indexes.put(entry.getKey(), index);
			indexString2provinceName.put(String.valueOf(index), entry.getKey());
//			ret.add(String.valueOf(index) + "\t" + entry.getKey());
			// yudalang, actually, we don not need the index information
			//TODO wait for the new release of CGB to change this .
			ret.add(String.valueOf(index) + "\t" + entry.getKey());
			index++;

		}

		for (EvolNode tNode : leaves) {
			Node4BasicNCov19 node = (Node4BasicNCov19) tNode;
			String province = node.getProvince();
			Integer integer = provinceName2indexes.get(province);
			if (integer != null) {
				node.setProvince(String.valueOf(integer));
			}
		}

		TwoTuple<List<String>,Map<String,String>> outputAndProvinceMapTuple=new TwoTuple<List<String>, Map<String,String>>(ret, indexString2provinceName);
		
		return outputAndProvinceMapTuple;
	}

	private static void exportRootNode2standard(int virusCount, NCov19Data sarsCov2Data, File outMainFile,
			File outAccFile) throws IOException, ParseException {
		totalVirusCount = virusCount;
		exportRootNode2standard(sarsCov2Data, outMainFile, outAccFile);
	}

	/**
	 * 直接从 NCov19Data 得到所有的信息，然后直接输出为接口文件。
	 * 
	 * @param sarsCov2Data
	 * @param outMainFile
	 * @param outAccFile
	 * @throws IOException
	 * @throws ParseException
	 */
	private static void exportRootNode2standard(NCov19Data sarsCov2Data, File outMainFile, File outAccFile)
			throws IOException, ParseException {
		Node4BasicNCov19 rootNode = prepare2export(sarsCov2Data);
		TwoTuple<List<String>,Map<String,String>> provinceRelated=dealWithProvincesAndCountries(rootNode);
		List<String> provinceStrings4output =provinceRelated.first;
		List<String> outputStrings = new LinkedList<>();

		LocalDate today = LocalDate.now();

		StringBuilder todayDateString = new StringBuilder();
		todayDateString.append("Updated on ");

		if (isAccessionNumberFileExportWithFormatGreaterV2) {
			int daysAccording2referencedDate = getDaysAccording2referencedDate(today);
			todayDateString.append(daysAccording2referencedDate);
		} else {
			todayDateString.append(sixCharsDateTimeFormatter.format(today));
		}
		todayDateString.append(":");
		if (totalVirusCount == 0) {
			totalVirusCount = rootNode.getSize() - 2;
			// throw new InputMismatchException("Don not invoke this method, this is old.");
		}
		todayDateString.append(totalVirusCount);

		final String FORMAT_STATEMENT = "#SARS-CoV-2 format eGPS v".concat(formatVersion);
		outputStrings.add(FORMAT_STATEMENT);
		outputStrings.add(todayDateString.toString());
		outputStrings.add("Genome size 29903 | considered from 100 to 29800");
		String mutationRateString = sarsCov2Data.getMutationRateHeader() + ": " + sarsCov2Data.getMutationRateString();
		outputStrings.add(mutationRateString);

		/**
		 * 一开始是一个前置工作，产生了一个哈希 对country code这个属性进行赋值，因为输出的时候需要
		 */
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		List<Country> allCountryCountries = countryJsonOperator.getAllCountryCountries();
		Map<String, Integer> countryName2codeMap = new HashMap<>(400);
		for (Country country : allCountryCountries) {
			countryName2codeMap.put(country.getCountryName(), country.getDiallingCode());
		}
		EvolNodeUtil.recursiveIterateTreeIF(rootNode, node -> {
			String countryName = node.getCountryName();
			if (countryName != null) {
				Integer integer = countryName2codeMap.get(countryName);
				if (integer != null) {
					node.setCountryCode(integer);
				}
			}
		});

		/**
		 * 配置mainDataFile.txt这个文件 产生 leafNameIndexMap 这个哈希给 LeafNodeCoderDecoder 用
		 * 这个Value从 CGBID 这个字符串里面获取。例如 CGB932，那么就是932
		 */
		Map<String, Integer> leafNameIndexMap = new HashMap<>(1500000);
		HashSet<Integer> cgbID = new HashSet<>();
		final int leafIndexStart = 3;
		EvolNodeUtil.recursiveIterateTreeLF(rootNode, node -> {
			if (node.getChildCount() == 0 && node.getLocalDate() != null) {
				String cgbid = node.getCGBID();
				Integer index = new Integer(cgbid.substring(leafIndexStart));
				leafNameIndexMap.put(node.getAccessionNumber(), index);
				if(!cgbID.contains(index)) {
					cgbID.add(index);
				}else {
					System.err.println("There are duplicates in CGBID.");
				}
				
			}
		});
		LeafNodeCoderDecoder<Node4BasicNCov19> leafNodeCoderDecoderV10 = new LeafNodeCoderDecoder<>(leafNameIndexMap);
		InternalNodeCodeDecoder<Node4BasicNCov19> internalNodeParserV10 = new InternalNodeCodeDecoder<>();

		TreeCoderLessMemory<Node4BasicNCov19> treeCoder = new TreeCoderLessMemory<>(leafNodeCoderDecoderV10,
				internalNodeParserV10);
		String newTree = treeCoder.code(rootNode);

		/**
		 * 输入 mainDataFile.txt
		 */
		outputStrings.add(newTree);
		outputStrings.addAll(provinceStrings4output);

		//这里需要指定换行符为\n，否则的话在windows运行默认换行符为"\r\n"
		FileUtils.writeLines(outMainFile, outputStrings, "\n", false);

		/**
		 * 输出 accessionNumbers.txt
		 */
		outputStrings = new LinkedList<>();
		if (!isAccessionNumberFileExportWithFormatGreaterV2) {
			outputStrings.add(FORMAT_STATEMENT);
			outputStrings.add(todayDateString.toString());
		}
		outputStrings.addAll(leafNodeCoderDecoderV10.getOutputInforStrings(isAccessionNumberFileExportWithFormatGreaterV2));

		//这里需要指定换行符为\n，否则的话在windows运行默认换行符为"\r\n"
		FileUtils.writeLines(outAccFile, outputStrings, "\n", false);

		totalVirusCount = 0;
		
		//yjn：最后一定要记得把province设置回string,不然连续两次export就会显示省份为index
		Map<String,String> indexString2ProvinceName =provinceRelated.second;
		List<EvolNode> leaves = CGBNodeUtil.getLeavesByRecursive(rootNode);
		for (EvolNode tNode : leaves) {
			Node4BasicNCov19 node = (Node4BasicNCov19) tNode;
			String indexString = node.getProvince();
			String provinceName = indexString2ProvinceName.get(indexString);
			if (provinceName != null) {
				node.setProvince(provinceName);
			}
		}

	}

	/**
	 * 直接从 NCov19Data 得到所有的信息，然后直接输出为 format v2.0 格式的接口文件。
	 * 
	 * @param sarsCov2Data
	 * @param outMainFile
	 * @param outAccFile
	 * @throws IOException
	 * @throws ParseException
	 */
	public static void exportRootNode2standardV2(NCov19Data sarsCov2Data, File outMainFile, File outAccFile)
			throws IOException, ParseException {

		Node4BasicNCov19 rootNode = sarsCov2Data.getRootNode();
		int leafCount = EvolNodeUtil.getLeaves(rootNode).size() - 2;
		exportRootNode2standardV2(leafCount, sarsCov2Data, outMainFile, outAccFile);
	}

	/**
	 * yudalang: 20221042,现在应该是导出为V3的版本了，因为现在又更新了一下位点标记系统
	 * 但是先不改名字，先把内容改装好。
	 * @param totalLeafCount
	 * @param sarsCov2Data
	 * @param outMainFile
	 * @param outAccFile
	 * @throws IOException
	 * @throws ParseException
	 */
	public static void exportRootNode2standardV2(int totalLeafCount, NCov19Data sarsCov2Data, File outMainFile,
			File outAccFile) throws IOException, ParseException {
		formatVersion = "3.0";
		isAccessionNumberFileExportWithFormatGreaterV2 = true;
		totalVirusCount = totalLeafCount;

		exportRootNode2standard(sarsCov2Data, outMainFile, outAccFile);

		setVersion2defaultValues();

	}

	public static void exportRootNode2standardV2(NCov19Data sarsCov2Data, File outMainFile, File outAccFile,
			File totalInforFile) throws IOException, ParseException {

		Node4BasicNCov19 rootNode = sarsCov2Data.getRootNode();

		VirusStrainsMetaInfoReader readVirusStrainsInfo4Builder = new VirusStrainsMetaInfoReader();
		readVirusStrainsInfo4Builder.loadVirusStrainsInfo(totalInforFile);

		EvolNodeUtil.iterateByLevelTraverse(rootNode, node -> {
			if (node.getChildCount() == 0) {
				if (node.getLocalDate() != null) {
					VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(node.getAccessionNumber());
					if (virusStrain != null) {
						node.setProvince(virusStrain.region);
						node.setCountryName(virusStrain.country);
						node.setAge(virusStrain.patientAge);
						node.setLocalDate(virusStrain.getCollectionDate());
						node.setCgbIDFirst(virusStrain.index);
					}
				}
			}
		});

		int leafCount = EvolNodeUtil.getLeaves(rootNode).size() - 2;
		exportRootNode2standardV2(leafCount, sarsCov2Data, outMainFile, outAccFile);
	}

	private static void setVersion2defaultValues() {
		formatVersion = "1.1";
		isAccessionNumberFileExportWithFormatGreaterV2 = false;
		totalVirusCount = 0;

	}

	private static Node4BasicNCov19 prepare2export(NCov19Data sarsCov2Data) {
		Node4BasicNCov19 rootNode = sarsCov2Data.getRootNode();
		/**
		 * 在排序之前初始化 length和size属性
		 */
		EvolNodeUtil.iterateByLevelTraverse(rootNode, node -> {
			Optional<Node4BasicNCov19> parent = EvolNodeUtil.getParent(node);
			if (parent.isPresent()) {
				Node4BasicNCov19 parentNode = parent.get();
				LocalDate parentDate = parentNode.getLocalDate();
				LocalDate currentDate = node.getLocalDate();
				if (parentDate != null && currentDate != null) {
					long between = ChronoUnit.DAYS.between(parentDate, currentDate);
					node.setLength(between);
				}
			}
		});
		EvolNodeUtil.initializeSize(rootNode);
		/**
		 * 正式调用ladderize方法
		 */
		EvolNodeUtil.ladderizeNodeAccording2size(rootNode, false);
		return rootNode;
	}

	public static int getDaysAccording2referencedDate(LocalDate inputDate) {
		long between = ChronoUnit.DAYS.between(referencedTime, inputDate);
		return (int) between;
	}

	public static LocalDate getDateAccording2daysDiffWithReferencedDate(int days) {
		return referencedTime.plusDays(days);
	}

	public static void main(String[] args) throws IOException {
//		List<String> readLines = FileUtils.readLines(new File(
//				"/Users/yudalang/hugeDataRepo/sarsCov2fastaData/API_files/22_2Feb.out/a14/out/5/accessionNumbers.txt"));
//		isAccessionNumberFileExportWithFormatV2 = true;
//		long currentTimeMillis = System.currentTimeMillis();
//		Pair<Map<Integer, String>, Map<Integer, String>> nameIndex2NameMapAnd2AccMap = getNameIndex2NameMapAnd2AccMap(
//				readLines);
//		long currentTimeMillis2 = System.currentTimeMillis();
//		System.out.println(currentTimeMillis2 - currentTimeMillis);
	}
	
}
