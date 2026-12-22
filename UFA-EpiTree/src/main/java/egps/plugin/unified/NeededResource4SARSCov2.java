
package egps.plugin.unified;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JFrame;

import org.apache.commons.compress.compressors.xz.XZUtils;
import org.apache.commons.lang3.tuple.Pair;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;

import egps.bosscode.MainAnalysis;
import egps.common.gui.dialog.SwingDialog;
import egps.common.io.WebReaderUtil;
import egps.common.util.EGPSUtil;
import egps.module.ncov.gui.genome.MutFreqInfo;
import egps.module.ncov.gui.genome.MutFreqInfoJsonData;
import egps.module.ncov.io.BulkyXZDataReader;
import egps.module.ncov.io.BulkyZipDataReader;
import egps.module.ncov.io.CompressedFileReader;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.readonlydata.BasicNeedDataObtainer;
import egps.shell.BioMainFrame;

public class NeededResource4SARSCov2 {

	public final static String DATASOURCE_STRING = "https://ngdc.cncb.ac.cn/ncov/apis/";
	private final static String PREFIX = DATASOURCE_STRING + "data-latest/";

	public final static String ACCESSIONNUMBERS_ZIPURL = PREFIX + "accessionNumbers.txz";
	public final static String MAIN_DATA_FILE_ZIPURL = PREFIX + "mainDataFile.txz";
	public final static String ACCESSIONNUMBERS_ZIPURL_SAMPLE = PREFIX + "subset/accessionNumbers.sampled.zip";
	public final static String MAIN_DATA_FILE_ZIPURL_SAMPLE = PREFIX + "subset/mainDataFile.sampled.zip";
	public final static String SUPP_File_ZIPURL = PREFIX + "suppFile.txz";
	public final static String S_COF_ZIPURL = PREFIX + "selectionCof.txz";
	public final static String FIRST_SUBMITTER_ZIPURL = PREFIX + "firstSubmitter.txz";
	public final static String ACCUMULATE_EVOL_ZIPURL = PREFIX + "aaMutAccelerate.txz";
	public final static String MUTATION_FREQ_INFO_ZIPURL = PREFIX + "mutationFreq.zip";

	public final static int analysisStartPos = MainAnalysis.startPosOfConsideredRegionInRefGenome;
	public final static int analysisEndPos = MainAnalysis.endPosOfConsideredRegionInRefGenome;

	public static final String MAINDATAFILENAME = "mainDataFile";
	public static final String ACCESSIONNUMBERSFILENAME = "accessionNumbers";
	public static final String RETURNEDSTATE = "returnedState";
	public static final String TRACINGSTATE ="tracingState";
	public static final String COLDCHAIN ="coldChain";
	
	public static final String JSONFILENAME_AAMUTACCE = "aaMutAccelerate";
	public static final String JSONFILENAME_FIRSTSUB = "firstSubmitter";
	public static final String JSONFILENAME_SELEC = "selectionCof";

	public final static int GENOME_SIZE = 29903;
	public final static int TRIMMED_ANALYSIS_GENOME_SIZE = analysisEndPos - analysisStartPos + 1;

	public final static String REFERENCE_GENOME_ID = MainAnalysis.referenceGenomeID;
	public final static String OUTGROUP_PREFIX = "Outgroup";

	public final static boolean debug = false;
	public static boolean calculateRecombinationFlag = false;

	private static BasicNeedDataObtainer basicNeedDataObtainer = new BasicNeedDataObtainer();

	public static boolean isImportDataFromWeb;
	private static boolean importSampleTreeFromWeb;
	protected static CompressedFileReader bulkyZipDataReader;
	
	public static char DESCENDENT_SELECTION_CHAR = '@';
	public static String DESCENDENT_SELECTION_STRING = DESCENDENT_SELECTION_CHAR + "";

	public static void setIsImportDataFromWebOrLocalFile(ImportDataConfigBean bean, String file) {
		if (bean.isImportDataFromWeb()) {
			isImportDataFromWeb = true;
			importSampleTreeFromWeb = bean.isImportSampleTreeFromWeb();
		} else {
			isImportDataFromWeb = false;

			if (XZUtils.isCompressedFilename(file)) {
				bulkyZipDataReader = new BulkyXZDataReader();
			} else if (file.endsWith("zip") || file.endsWith("ZIP")) {
				bulkyZipDataReader = new BulkyZipDataReader();

			} else {
				throw new InputMismatchException("Sorry, the input file is not supported by CGB.");
			}
			bulkyZipDataReader.setZipFile(file);
		}
	}

	public static List<String> obtainLinageInformation() {
		return basicNeedDataObtainer.getLineageTypeContents();
	}

	public static List<String> getReferenceGemoneInfor() {
		return basicNeedDataObtainer.getReferenceGenomeInfor();
	}

	public static String obtainAccumulateEvolNeedInformation() {
		StringBuilder sb = new StringBuilder();
		try {
			if (isImportDataFromWeb) {
				// 从网络读取文件
				// getZippedContentFromUrl
				List<String> zippedContentFromUrl = WebReaderUtil
						.getXZCompressedFirstContentFromUrl(ACCUMULATE_EVOL_ZIPURL);
				for (String string : zippedContentFromUrl) {
					sb.append(string);
				}
			} else {
				List<String> lines = bulkyZipDataReader.getJsonContentAAMutAcce();
				for (String string : lines) {
					sb.append(string);
				}
			}
		} catch (IOException e) {
			e.printStackTrace();

		}
		return sb.toString();
	}

	/**
	 * 
	 * 从网络获取选择系数计算初始化表格信息
	 * 
	 * @title obtainSelectCoffeInformation
	 * @createdDate 2020-11-05 21:17
	 * @lastModifiedDate 2020-11-05 21:17
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return List<String>
	 */
	public static String obtainSelectCoffeInformation() {
		StringBuilder sb = new StringBuilder();
		try {
			if (isImportDataFromWeb) {
				// 从网络读取文件
				List<String> zippedContentFromUrl = WebReaderUtil.getXZCompressedFirstContentFromUrl(S_COF_ZIPURL);
				for (String string : zippedContentFromUrl) {
					sb.append(string);
				}
			} else {
				List<String> lines = bulkyZipDataReader.getJsonContentSelection();
				for (String string : lines) {
					sb.append(string);
				}
			}
		} catch (IOException e) {
			e.printStackTrace();

		}
		return sb.toString();
	}

	public static String obtainSubmitterInformation() {
		StringBuilder sb = new StringBuilder();
		try {
			if (isImportDataFromWeb) {
				// 从网络读取文件
				List<String> zippedContentFromUrl = WebReaderUtil
						.getXZCompressedFirstContentFromUrl(FIRST_SUBMITTER_ZIPURL);
				for (String string : zippedContentFromUrl) {
					sb.append(string);
				}
			} else {
				List<String> lines = bulkyZipDataReader.getJsonContentFirstSub();
				if (lines.isEmpty()) {
					sb.append("");
				} else {
					for (String string : lines) {
						sb.append(string);
					}
				}

			}
		} catch (IOException e) {
			e.printStackTrace();

		}
		return sb.toString();
	}
	


	public static List<String> getDomainInforStrings() {
//		List<String> ret = null;
//		try {
//			if (KEY_DOMAIN_ZIPURL.startsWith("https")) {
//				// 从网络读取文件
//				List<String> zippedContentFromUrl = WebReaderUtil.getZippedContentFromUrl(KEY_DOMAIN_ZIPURL);
//				ret = zippedContentFromUrl;
//			} else {
//				// 网络上还没有，暂时从本地读取测试
//				ret = basicNeedDataObtainer.getKeyDomainsInfor();
//			}
//
//		} catch (IOException e) {
//			e.printStackTrace();
//
//		}
		return basicNeedDataObtainer.getKeyDomainsInfor();
	}

	public static List<String> getSixFastaSequences() {
//		List<String> ret = null;
//		try {
//			if (ALIGNED_6_VIRUS_ZIPURL.startsWith("https")) {
//				// 从网络读取文件
//				List<String> zippedContentFromUrl = WebReaderUtil.getZippedContentFromUrl(ALIGNED_6_VIRUS_ZIPURL);
//				ret = zippedContentFromUrl;
//			} else {
//				// 网络上还没有，暂时从本地读取测试
//				List<String> lines = readZipFile(new File(ALIGNED_6_VIRUS_ZIPURL));
//				ret = lines;
//			}
//
//		} catch (IOException e) {
//			e.printStackTrace();
//
//		}
		return basicNeedDataObtainer.getAlignedtSixFastaSequences();
	}

	public static List<String> getPrimerLines() {
//		List<String> ret = null;
//		try {
//			if (PRIMERS_ZIPURL.startsWith("https")) {
//				// 从网络读取文件
//				List<String> zippedContentFromUrl = WebReaderUtil.getZippedContentFromUrl(PRIMERS_ZIPURL);
//				ret = zippedContentFromUrl;
//			} else {
//				// 网络上还没有，暂时从本地读取测试
//				List<String> lines = readZipFile(new File(PRIMERS_ZIPURL));
//				ret = lines;
//			}
//			
//		} catch (IOException e) {
//			e.printStackTrace();
//			
//		}
		return basicNeedDataObtainer.getPrimersInfor();
	}

	public static List<Double> getMutFreqInfoLines() {
		List<String> ret = new ArrayList<String>();
		// 提取 freq 信息并转换为 Double
		List<Double> freqList = new ArrayList<>();
		Map<Integer, Double> pos2MutFreqMap = new HashMap<Integer, Double>();
		try {
			if (MUTATION_FREQ_INFO_ZIPURL.startsWith("https")) {
				// 从网络读取文件
				List<String> zippedContentFromUrl = WebReaderUtil.getZippedContentFromUrl(MUTATION_FREQ_INFO_ZIPURL);
				// 使用 fastjson 解析 JSON
				MutFreqInfoJsonData jsonData = JSON.parseObject(zippedContentFromUrl.get(0),
						new TypeReference<MutFreqInfoJsonData>() {
				});

				// json文件中不包含没有突变的位点
				for (MutFreqInfo leafState : jsonData.getListOfLeafStates()) {
					double freq = Double.parseDouble(leafState.getFreq());
					pos2MutFreqMap.put(leafState.getPosition(), freq);
				}

			}
			// 网络数据没有，就不显示mutationFreq信息，主动请求计算

		} catch (IOException e) {
			e.printStackTrace();

		}

		for (int i = 1; i <= NeededResource4SARSCov2.GENOME_SIZE; i++) {
			double freq = 0;
			if (pos2MutFreqMap.get(i) != null) {
				freq = pos2MutFreqMap.get(i);
			}
			freqList.add(freq);
		}
		return freqList;
	}

	public static Pair<List<String>, List<String>> getCoreFileContent() throws IOException {
		List<String> mainFileContents = null;
		List<String> accFileContents = null;
		if (isImportDataFromWeb) {
			if (importSampleTreeFromWeb) {
				mainFileContents = WebReaderUtil.getZippedContentFromUrl(MAIN_DATA_FILE_ZIPURL_SAMPLE);
				accFileContents = WebReaderUtil.getZippedContentFromUrl(ACCESSIONNUMBERS_ZIPURL_SAMPLE);
			} else {
				mainFileContents = WebReaderUtil.getXZCompressedFirstContentFromUrl(MAIN_DATA_FILE_ZIPURL);
				accFileContents = WebReaderUtil.getXZCompressedFirstContentFromUrl(ACCESSIONNUMBERS_ZIPURL);
			}

		} else {
			Pair<List<String>, List<String>> phylogeneticTreeDataInformation = bulkyZipDataReader
					.getPhylogeneticTreeDataInformation();
			mainFileContents = phylogeneticTreeDataInformation.getLeft();
			accFileContents = phylogeneticTreeDataInformation.getRight();
		}

		return Pair.of(mainFileContents, accFileContents);
	}

	public static NCov19Data<GraphicsNode> getPhylogeneticTree() throws Exception {

		IOEncapsulator.assignEmptyMutationsWithConstantValue = true;

		NCov19Data<GraphicsNode> data = null;
		Logger global = Logger.getGlobal();
		try {
			global.log(Level.CONFIG, "Start to bulkyZipDataReader.getPhylogeneticTreeDataInformation(), memory: {0}",
					EGPSUtil.getAlreadyUsedJVMMemory());
			Pair<List<String>, List<String>> coreFileContent = getCoreFileContent();
			List<String> mainFileContents = coreFileContent.getLeft();
			List<String> accFileContents = coreFileContent.getRight();

			global.log(Level.CONFIG, "Finish to bulkyZipDataReader.getPhylogeneticTreeDataInformation(), memory: {0}",
					EGPSUtil.getAlreadyUsedJVMMemory());

			global.log(Level.CONFIG, "Start to IOEncapsulator.parseSarscovFromContent(), memory: {0}",
					EGPSUtil.getAlreadyUsedJVMMemory());
			data = IOEncapsulator.parseSarscovFromContent(mainFileContents, accFileContents, GraphicsNode.class);
			global.log(Level.CONFIG, "Finish to IOEncapsulator.parseSarscovFromContent(), memory: {0}",
					EGPSUtil.getAlreadyUsedJVMMemory());
		} catch (Exception e) {

			JFrame jFrame = null;
			if (!SarsCov2MainFrame.isDev) {
				jFrame = BioMainFrame.getInstance();
			}
			SwingDialog.showErrorMSGDialog(jFrame, "Launch error", "Failed to load input data.");
			throw e;
		}

		if (data == null) {
			JFrame jFrame = null;
			if (!SarsCov2MainFrame.isDev) {
				jFrame = BioMainFrame.getInstance();
			}
			SwingDialog.showErrorMSGDialog(jFrame, "Launch error",
					"Please download lastest version of eGPS at\nhttp://www.egps-software.net/egpscloud/eGPS_Desktop.html");
			throw new Exception("Data format not match.");
		}
		return data;
	}

}
