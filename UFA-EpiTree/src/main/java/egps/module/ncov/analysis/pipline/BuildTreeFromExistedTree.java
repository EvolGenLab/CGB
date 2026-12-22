package egps.module.ncov.analysis.pipline;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.HelpFormatter;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;

import egps.common.util.EGPSUtil;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeAppender4SarsCov2ByMainClade;
import egps.module.ncov.analysis.treebuilder.TreeAppender4SarsCov2ByMultipleClade;
import egps.module.ncov.analysis.treebuilder.TreeAppender4SarsCov2ByTracingByFasta;
import egps.module.ncov.analysis.treebuilder.TreeAppender4SarsCov2ByTracingInputAcc;
import egps.module.ncov.analysis.treebuilder.TreeAppender4SarsCov2ByTracingMultiThreads;
import egps.module.ncov.analysis.treebuilder.TreeAppenderDefaultImp;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.valuable.CGBNodeUtil;

/**
 * 
 * 在已有树上添加序列的入口方法
 * 
 * @title BuildTreeFromExistedTree_InferMutation_MainAnalysisCLI
 * @createdDate 2020-11-21 18:13
 * @lastModifiedDate 2020-11-21 18:13
 * @author yudalang
 * @since 1.7
 *
 */
public class BuildTreeFromExistedTree {

	private File existedMainDataFile;
	private File existedAccesionNumberFile;
	private Options options;

	private String searchMethodString;
	private File mainCladesFile;
	private String mainCladesString;
	private boolean mainCladeAccelerate = false;
	private boolean multipleCladeAccelerate = false;
	//

	private String newInputFastaFileOptionString;
	private String existedMainDataFileOptionString;
	private String existedAccesionNumberFileOptionString;
	private String newInforFileOptionString;
	private String debugOptionString;
	private String helpOptionString;

	private File newInputFastaFile;
	private File finalStatesIndexFile;
	private File inputAccNum2Appending;
	private boolean isInputFastaFile = true;
	private File inputNewTotalInforFile;

	private boolean whetherSearchAccelerate = false;
	private String whetherSearchAccelerateOptionString;

	private boolean whetherNotInferTime = false;
	private String whetherNotInferTimeOptionString;

	private int whetherUseMultiThreads4appending = 1;
	private String whetherUseMultiThreads4appendingOptionString = "multiT4appending";
	
	private int whetherUseMultiThreads4multiTClades = 1;
	private String whetherUseMultiThreads4multiTCladesOptionString = "multiT4multiClades";

	private boolean whetherUseMultiThreads4inferTime = false;
	private String whetherUseMultiThreads4inferTimeOptionString = "multi-threads-for-inferTime";

	private boolean whetherCalculateConfidenceInterval = false;
	private String whetherCalculateConfidenceIntervalOptionString = "calculate-confidence-interval";

	private boolean whetherRunMinHashPolishment = false;
	private String whetherRunMinHashPolishmentOptionString = "run-minHash-polishment";
	
	private boolean whetherRunPolishment = false;
	private String whetherRunPolishmentOptionString = "run-polishment";
	
	private boolean whetherSearchLateralBranch = false;
	private String whetherSearchLateralBranchOptionString = "search-lateral-branch";

	public BuildTreeFromExistedTree() {


		helpOptionString = "help";
		newInputFastaFileOptionString = "inputData";
		existedMainDataFileOptionString = "existedMainDataFile";
		existedAccesionNumberFileOptionString = "existedAccesionNumberFile";
		newInforFileOptionString = "newInforFile";
		debugOptionString = "debug";
//		analysisRefiningOptionString = "runPartitionMultiSplit";
		whetherSearchAccelerateOptionString = "whetherSearchAccelerate";
		whetherNotInferTimeOptionString = "whetherNotInferTime";
		searchMethodString = "searchMethod";
		mainCladesString = "mainCladeFile";
		List<Option> listOfOptions = new ArrayList<Option>();

		listOfOptions.add(new Option("h", helpOptionString, false, "print this message"));
		listOfOptions.add(new Option("noti", whetherNotInferTimeOptionString, false,
				"Optional, not infer time is set this parameter."));
		listOfOptions.add(new Option("d", debugOptionString, false, "print debug messages"));
		listOfOptions.add(new Option("accelerate", whetherSearchAccelerateOptionString, false, "Search Accelerate"));

		listOfOptions.add(new Option("multiT4inferTime", whetherUseMultiThreads4inferTimeOptionString, false,
				"Concurrent computation with multi-threads for inferring time of each internal node."));

		listOfOptions.add(new Option("calculateConfidenceInterval", whetherCalculateConfidenceIntervalOptionString,
				false, "Infer time of each internal node without calculating confidence interval."));

		listOfOptions.add(new Option("runMinHashPolishment", whetherRunMinHashPolishmentOptionString, false,
				"Run PartSplitSameEngraft_MinHash polishment."));

		listOfOptions.add(new Option("polish", whetherRunPolishmentOptionString, false, "Run polishment."));
		
		listOfOptions.add(new Option("searchLateralBranch", whetherSearchLateralBranchOptionString, false,
				"Search Lateral Branch when appending through multiple clades."));

		listOfOptions.add(Option.builder(newInputFastaFileOptionString).hasArg().argName("file").desc(
				"Set new input data. Now we support two types: 1) fasta:/path/to/fasta/fileOrDir 2) acc:accFile;indexFile")
				.build());

		listOfOptions.add(Option.builder(existedMainDataFileOptionString).hasArg().argName("file")
				.desc("Set existed main data file.").build());

		listOfOptions.add(Option.builder(existedAccesionNumberFileOptionString).hasArg().argName("file")
				.desc("Set existed accession number file.").build());
		listOfOptions.add(Option.builder(newInforFileOptionString).hasArg().argName("file")
				.desc("Set new total virus strain information file.").build());

		listOfOptions.add(Option.builder(whetherUseMultiThreads4appendingOptionString).hasArg().argName("2")
				.desc("Concurrent computation with multi-threads for appending sequences.").build());
		
		listOfOptions.add(
				Option.builder(whetherUseMultiThreads4multiTCladesOptionString).hasArg().argName("number of threads")
						.desc("Concurrent computation with multi-threads for multiple clades.").build());

		listOfOptions.add(Option.builder(mainCladesString).hasArg().argName("file")
				.desc("Set existed main clades file.").build());


		listOfOptions.add(Option.builder(searchMethodString).hasArg().argName("method").desc(
				"Set the accelerate method for appending. Now we support two methods: 1) mainClade 2) multipleClade")
				.build());

		options = new Options();
		for (Option option : listOfOptions) {
			options.addOption(option);
		}

	}

	protected void printUsageAndStop() {
		HelpFormatter formatter = new HelpFormatter();
		formatter.printHelp("java -cp needed.jar  ", options, true);
		System.exit(0);

	}

	protected GraphicsNode getOriginalRoot() throws Exception {
		NCov19Data data = IOEncapsulator.parseSarscovFromDataFile(existedMainDataFile, existedAccesionNumberFile);

		return data.getGraphicsRootNode();
	}

	public static void main(String[] args) throws Exception {

		System.out.println("This is version 2023.05.08.01.21");
		// 一次性创建PrintStream输出流
//		try {
//			PrintStream ps = new PrintStream(new FileOutputStream(
//					"/Users/yudalang/Desktop/out.txt"));
//			System.setOut(ps);
//		} catch (FileNotFoundException e) {
//			e.printStackTrace();
//		}
		// 将标准输出重定向到PS输出流

		long currentTimeMillis = System.currentTimeMillis();
		BuildTreeFromExistedTree builder = new BuildTreeFromExistedTree();

		builder.parseParameters(args);

		EGPSUtil.printTimeSinceStart(currentTimeMillis);
	}

	private void parseParameters(String[] args) throws Exception {
		// create the parser
		CommandLineParser parser = new DefaultParser();

		CommandLine line = null;
		try {
			// parse the command line arguments
			line = parser.parse(options, args);
		} catch (ParseException exp) {
			// oops, something went wrong
			System.err.println("Parsing failed.  Reason: " + exp.getMessage());
			return;
		}

		if (line.hasOption(helpOptionString)) {
			printUsageAndStop();
		}

		final String fastaFilePrefix = "fasta";
		final String accFilePrefix = "acc";
		if (line.hasOption(newInputFastaFileOptionString)) {
			String optionValue = line.getOptionValue(newInputFastaFileOptionString);

			int indexOf = optionValue.indexOf(":");
			String prefix = optionValue.substring(0, indexOf);
			if (fastaFilePrefix.equalsIgnoreCase(prefix)) {
				String substring = optionValue.substring(indexOf + 1);
				this.newInputFastaFile = new File(substring);
				this.isInputFastaFile = true;
			} else if (accFilePrefix.equalsIgnoreCase(prefix)) {
				String substring = optionValue.substring(indexOf + 1);

				String[] split = substring.split(";");
				this.inputAccNum2Appending = new File(split[0]);
				this.finalStatesIndexFile = new File(split[1]);
				this.isInputFastaFile = false;
			} else {
				System.err.println("Error! Plese correctly set : " + newInputFastaFileOptionString);
				printUsageAndStop();
			}

		} else {
			System.err.println("Error! Plese set : " + newInputFastaFileOptionString);
			printUsageAndStop();
		}

		if (line.hasOption(existedMainDataFileOptionString)) {
			String optionValue = line.getOptionValue(existedMainDataFileOptionString);
			this.existedMainDataFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + existedMainDataFileOptionString);
			printUsageAndStop();
		}

		if (line.hasOption(existedAccesionNumberFileOptionString)) {
			String optionValue = line.getOptionValue(existedAccesionNumberFileOptionString);
			this.existedAccesionNumberFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + existedAccesionNumberFileOptionString);
			printUsageAndStop();
		}

		if (line.hasOption(newInforFileOptionString)) {
			String optionValue = line.getOptionValue(newInforFileOptionString);
			this.inputNewTotalInforFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + newInforFileOptionString);
			printUsageAndStop();
		}

		if (line.hasOption(debugOptionString)) {
			// this.debug = true;
		}
		if (line.hasOption(whetherSearchAccelerateOptionString)) {
			this.whetherSearchAccelerate = true;
		}
		if (line.hasOption(whetherUseMultiThreads4appendingOptionString)) {
			String optionValue = line.getOptionValue(whetherUseMultiThreads4appendingOptionString);
			this.whetherUseMultiThreads4appending = Integer.parseInt(optionValue);
			if (whetherUseMultiThreads4appending < 2) {
				System.err
						.println("Error! The thread number should better than 2. " + whetherUseMultiThreads4appending);
				printUsageAndStop();
			}
		}
		if (line.hasOption(whetherUseMultiThreads4inferTimeOptionString)) {
			this.whetherUseMultiThreads4inferTime = true;
		}
		if (line.hasOption(whetherCalculateConfidenceIntervalOptionString)) {
			this.whetherCalculateConfidenceInterval = true;
		}
		if (line.hasOption(whetherRunMinHashPolishmentOptionString)) {
			this.whetherRunMinHashPolishment = true;
		}
		if (line.hasOption(whetherRunPolishmentOptionString)) {
			this.whetherRunPolishment = true;
		}
		if (line.hasOption(whetherNotInferTimeOptionString)) {
			this.whetherNotInferTime = true;
		}

		if(line.hasOption(whetherSearchLateralBranchOptionString)) {
			this.whetherSearchLateralBranch = true;
		}
		
		// 添加时搜索方法的设置。目前有两种"mainClade","multipleClade"
		final String mainCladePrefix = "mainClade";
		final String multipleCladePrefix = "multipleClade";
		if (line.hasOption(searchMethodString)) {
			String optionValue = line.getOptionValue(searchMethodString);
			if (optionValue.equalsIgnoreCase(mainCladePrefix)) {
				if (line.hasOption(mainCladesString)) {
					mainCladeAccelerate = true;
					String mainCladeFile = line.getOptionValue(mainCladesString);
					this.mainCladesFile = new File(mainCladeFile);
				} else {
					System.err.println("Error! Please set: " + mainCladesString);
				}

			} else if (optionValue.equalsIgnoreCase(multipleCladePrefix)) {
				this.multipleCladeAccelerate = true;
				if(line.hasOption(whetherUseMultiThreads4multiTCladesOptionString)) {
					String numOfthreads = line.getOptionValue(whetherUseMultiThreads4multiTCladesOptionString);
					this.whetherUseMultiThreads4multiTClades = Integer.parseInt(numOfthreads);
					if (whetherUseMultiThreads4multiTClades < 2) {
						System.err
								.println("Error! The thread number should better than 2. " + whetherUseMultiThreads4multiTClades);
						printUsageAndStop();
					}
				}				
			}

		}
		//
		configurateAndRunPrograme();

	}

	private void configurateAndRunPrograme() throws Exception {

		System.out.println("Start to run " + getClass() + "\ton " + LocalDateTime.now().toString());

		TreeAppender4SarsCov2ByMainClade.mainCladesFile = this.mainCladesFile;
		//
		TreeAppenderDefaultImp.mainDataFile = this.existedMainDataFile;
		TreeAppenderDefaultImp.accessionNumFile = this.existedAccesionNumberFile;
		TreeAppenderDefaultImp.inforFile = this.inputNewTotalInforFile;

		TreeAppenderDefaultImp.whetherSearchAccelerate = this.whetherSearchAccelerate;
		TreeAppenderDefaultImp.whetherRunMinHashPolishment = this.whetherRunMinHashPolishment;
		TreeAppenderDefaultImp.whetherRunPolishment = this.whetherRunPolishment;

		TreeAppenderDefaultImp treeAppender4SarsCov2ByTracing = null;

		String fileName = null;
		if (isInputFastaFile) {
			// 使用fasta模式进行添加
			TreeAppenderDefaultImp.inputFile = newInputFastaFile;
			fileName = newInputFastaFile.getName();
			treeAppender4SarsCov2ByTracing = new TreeAppender4SarsCov2ByTracingByFasta();
		} else {
			// 使用acc模式进行添加
			TreeAppenderDefaultImp.inputFile = inputAccNum2Appending;
			TreeAppender4SarsCov2ByTracingInputAcc.indexFile = this.finalStatesIndexFile;
			fileName = inputAccNum2Appending.getName();

			if (whetherUseMultiThreads4appending > 1) {
				treeAppender4SarsCov2ByTracing = new TreeAppender4SarsCov2ByTracingMultiThreads(
						whetherUseMultiThreads4appending);
			} else {

				if (mainCladeAccelerate) {// 是否使用mainClade加速
					treeAppender4SarsCov2ByTracing = new TreeAppender4SarsCov2ByMainClade();
				} else if (multipleCladeAccelerate) {
					if (whetherUseMultiThreads4multiTClades >= 2) {
						TreeAppenderDefaultImp.whetherMultiT4multiClades = true;
						TreeAppenderDefaultImp.SIZE_OF_THREADS = whetherUseMultiThreads4multiTClades;
					}
					
					if(whetherSearchLateralBranch) {
						TreeAppenderDefaultImp.whetherSearchLateralBranch = true;
					}
					treeAppender4SarsCov2ByTracing = new TreeAppender4SarsCov2ByMultipleClade();
				} else {//
					treeAppender4SarsCov2ByTracing = new TreeAppender4SarsCov2ByTracingInputAcc();
				}
			}
		}

		Logger.getGlobal().log(Level.INFO, "---------------------------\nStart to run {0}", fileName);

		Node4AppendTree root = treeAppender4SarsCov2ByTracing.runAnalysis();

		System.out.println("Finsh adding sequences!");

		// oldway
//		BackMutRemover backMutRemover = new BackMutRemover();
//		backMutRemover.analysis(Temp_NodeUtil.convertGraphicsNode2analysisNode(root), inputNewTotalInforFile,
//				new File("."));

		// Quick export
		NCov19Data data = treeAppender4SarsCov2ByTracing.getData();
		data.setRootNode(root);

		if (whetherNotInferTime) {
			// 不进行全局时间推断
			IOEncapsulator.exportRootNode2standardV2(data, new File("mainDataFile_newNotInfer.txt"),
					new File("accessionNumbers_newNotInfer.txt"));
		} else {
			// 进行全局时间推断
			long stime3 = System.currentTimeMillis();			
			CGBNodeUtil.inferMutationRateAndExport(data, null,
					new File("mainDataFile_newInfer.txt"), new File("accessionNumbers_newInfer.txt"),
					whetherUseMultiThreads4inferTime, whetherCalculateConfidenceInterval);
			long etime3 = System.currentTimeMillis();
			System.out.println("Time taken to infer time:" + (etime3 - stime3) + "ms");
		}

		/**
		 * 得到一个用来给用户展示的接口文件，这个接口文件中所有具备带有包含关系的模糊碱基的突变都已经被去除
		 */
//		Node4BasicNCov19 newRoot = data.getRootNode();
//		EvolNodeUtil.recursiveIterateTreeIF(newRoot, node -> {
//			MutationOperator.removeMutationsCountWithoutAmbiguousBase(node.getMutations());
//		});
//		File outMainFile4Update = new File("mainDataFile4Update.txt");
//		File outAccFile4Update = new File("accessionNumbers4Update.txt");
//		IOEncapsulator.exportRootNode2standardV2(data, outMainFile4Update, outAccFile4Update);

	}

}
