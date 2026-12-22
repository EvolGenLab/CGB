package egps.module.ncov.analysis.pipline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.HelpFormatter;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;

import egps.bosscode.MainAnalysis;
import egps.module.ncov.analysis.treebuilder.TreeBuilder4SarsCov2;
import egps.module.ncov.analysis.treebuilder.treeunit.NJ4SarsCov2MultiThread;

/**
 * 
 * Builder NJ tree from scratch!
 * 
 * @title BuildTreeFromScratchCLI
 * @createdDate 2020-10-21 16:33
 * @lastModifiedDate 2020-10-21 16:33
 * @author "yudalang"
 * @since 1.7
 *
 */
public class BuildTreeFromScratchCLI {

	protected File inputFastaDir;
	protected File inputTotalInforFile;
	protected File inputRefGenomeFile;
	// 下面的两个是的不一定需要
	protected File inputAncestorFile;
	protected File fastaFileContainsOutgroup;
	protected String refGenomeID = MainAnalysis.referenceGenomeID;

	protected int startPosition, endPosition;
	protected boolean ignoreGapStart = false;

	protected File outputNWKFile;
	protected File outputTotalInforFile;

	protected boolean debug = false;

	protected int numOfThread = 2;

	protected Consumer<List<Option>> addOptionAction;
	protected Consumer<CommandLine> dealOptionAction;
	protected Options options;

	public BuildTreeFromScratchCLI() {

		addOptionAction = lists -> {
			
		};
		dealOptionAction = cli -> {
			
		};
	}

	public void parseParameters(String[] args) throws Exception {
		final String debugOptionString = "debug";
		final String debugNJBuilder = "debugNJ";
		final String printNJBuilder = "printNJ";
		final String helpOptionString = "help";

		final String fastaDirOptionString = "fastaDir";
		final String totalInforFileOptionString = "totalInforFile";
		final String refGenomeFileOptionString = "refGenomeFile";
		final String ancestorFileOptionString = "ancestorFile";
		final String fastaFileContainsOutgroupString = "fastaFileContainsOutgroup";

		final String targetRegionOptionString = "targetRegion";
		final String outNwkFileOptionString = "outNwkFile";
		final String outTotalInforFileOptionString = "outTotalInforFile";
		final String refGenomeID = "refGenomeID";
		final String ignoreGapInStartOptionStingString = "ignoreGapStart";
		
		final String numOfThreadOptionString = "numOfThread";

		List<Option> listOfOptions = new ArrayList<Option>();

		listOfOptions.add(new Option("h", helpOptionString, false, "print this message"));
		listOfOptions.add(new Option(debugNJBuilder, false, "print this message for the NJ stage."));
		listOfOptions.add(new Option(printNJBuilder, false, "print this message for the NJ time usage."));
		listOfOptions.add(new Option("d", debugOptionString, false, "print debugging information"));

		listOfOptions.add(Option.builder(fastaDirOptionString).hasArg().argName("dir")
				.desc("set input fasta directory!").build());

		listOfOptions.add(Option.builder(totalInforFileOptionString).hasArg().argName("file")
				.desc("set total virus strain information file.").build());
		listOfOptions.add(Option.builder(refGenomeFileOptionString).hasArg().argName("file")
				.desc("set reference genome file.").build());
		listOfOptions.add(Option.builder(ancestorFileOptionString).hasArg().argName("file")
				.desc("Optional! Set ancestor file.").build());
		listOfOptions.add(Option.builder(fastaFileContainsOutgroupString).hasArg().argName("file")
				.desc("Optional! Set fasta file that only contains reference and outgroup. Please note: please keep the same for building tree from scratch and existed!").build());
		listOfOptions.add(Option.builder(targetRegionOptionString).hasArg().argName("100_29800")
				.desc("set target genomic region option.").build());
		listOfOptions.add(new Option("igGapS", ignoreGapInStartOptionStingString, false,
				"Ignore the gap at start, and not count initial gaps as a deletion."));

		listOfOptions.add(
				Option.builder(outNwkFileOptionString).hasArg().argName("file").desc("set out nwk tree file.").build());
		listOfOptions.add(Option.builder(outTotalInforFileOptionString).hasArg().argName("file")
				.desc("set out total virus strain information file.").build());

		listOfOptions.add(Option.builder(refGenomeID).hasArg().argName("String<NC_045512>")
				.desc("Optional! Set refernece genome id, defalut NC_045512.").build());
		
		listOfOptions.add(Option.builder(numOfThreadOptionString).hasArg().argName("Number(2)")
				.desc("Optional! Set out total virus strain information file. Default 2.").build());

		addOptionAction.accept(listOfOptions);

		options = new Options();
		for (Option option : listOfOptions) {
			options.addOption(option);
		}

		// create the parser
		CommandLineParser parser = new DefaultParser();

		CommandLine line = null;
		try {
			// parse the command line arguments
			line = parser.parse(options, args);
		} catch (ParseException exp) {
			// oops, something went wrong
			System.err.println("Parsing failed.  Reason: " + exp.getMessage());
		}

		if (line.hasOption(helpOptionString)) {
			printUsageAndStop();
		}

		if (line.hasOption(debugOptionString)) {
			TreeBuilder4SarsCov2.debug = true;
		}

		if (line.hasOption(debugNJBuilder)) {
			NJ4SarsCov2MultiThread.debug = true;
		}
		if (line.hasOption(printNJBuilder)) {
			NJ4SarsCov2MultiThread.timeTest = true;
		}

		if (line.hasOption(fastaDirOptionString)) {
			String optionValue = line.getOptionValue(fastaDirOptionString);
			this.inputFastaDir = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + fastaDirOptionString);
			printUsageAndStop();
		}
		if (line.hasOption(totalInforFileOptionString)) {
			String optionValue = line.getOptionValue(totalInforFileOptionString);
			this.inputTotalInforFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + totalInforFileOptionString);
			printUsageAndStop();
		}
		if (line.hasOption(refGenomeFileOptionString)) {
			String optionValue = line.getOptionValue(refGenomeFileOptionString);
			this.inputRefGenomeFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + refGenomeFileOptionString);
			printUsageAndStop();
		}
		if (line.hasOption(ancestorFileOptionString)) {
			String optionValue = line.getOptionValue(ancestorFileOptionString);
			this.inputAncestorFile = new File(optionValue);
		}
		if (line.hasOption(fastaFileContainsOutgroupString)) {
			String optionValue = line.getOptionValue(fastaFileContainsOutgroupString);
			this.fastaFileContainsOutgroup = new File(optionValue);
		}
		if (line.hasOption(refGenomeID)) {
			String optionValue = line.getOptionValue(refGenomeID);
			this.refGenomeID = optionValue;
		}

		if (line.hasOption(outNwkFileOptionString)) {
			String optionValue = line.getOptionValue(outNwkFileOptionString);
			this.outputNWKFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + outNwkFileOptionString);
			printUsageAndStop();
		}
		if (line.hasOption(outTotalInforFileOptionString)) {
			String optionValue = line.getOptionValue(outTotalInforFileOptionString);
			this.outputTotalInforFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + outTotalInforFileOptionString);
			printUsageAndStop();
		}

		if (line.hasOption(numOfThreadOptionString)) {
			String optionValue = line.getOptionValue(numOfThreadOptionString);
			this.numOfThread = Integer.parseInt(optionValue);
		}
		dealOptionAction.accept(line);

		if (line.hasOption(targetRegionOptionString)) {
			String optionValue = line.getOptionValue(targetRegionOptionString);
			String[] split = optionValue.split("_");
			if (split.length != 2) {
				System.err
						.println("Error! Plese set : " + targetRegionOptionString + ". Example -targetRegion 100_2800");
				printUsageAndStop();
			} else {
				int startPos = Integer.parseInt(split[0]);
				int endPos = Integer.parseInt(split[1]);

				this.startPosition = startPos;
				this.endPosition = endPos;
			}
		} else {
			System.err.println("Error! Plese set : " + targetRegionOptionString);
			printUsageAndStop();
		}

		if (line.hasOption(ignoreGapInStartOptionStingString)) {
			this.ignoreGapStart = true;
		}

		configAndRunTheAnalysis();
	}

	public static void main(String[] args) throws Exception {

		// 一次性创建PrintStream输出流
//		try {
//			PrintStream ps = new PrintStream(new FileOutputStream("/Users/yudalang/Desktop/out.txt"));
//			System.setOut(ps);
//		} catch (FileNotFoundException e) {
//			e.printStackTrace();
//		}
		System.out.println("This is version 2020.11.11.12.05");
		BuildTreeFromScratchCLI buildTreeFromScratchCLI = new BuildTreeFromScratchCLI();
		buildTreeFromScratchCLI.parseParameters(args);
	}

	protected void configAndRunTheAnalysis() throws Exception {
		TreeBuilder4SarsCov2 treeBuilder4SarsCov2 = new TreeBuilder4SarsCov2();
		treeBuilder4SarsCov2.setAncesterStateFile(this.inputAncestorFile);
		treeBuilder4SarsCov2.setFastaDir(this.inputFastaDir);
		treeBuilder4SarsCov2.setNumOfThreads(this.numOfThread);
		treeBuilder4SarsCov2.setOutputNwkFile(this.outputNWKFile);
		treeBuilder4SarsCov2.setRealCalculatePostion(this.startPosition, this.endPosition);
		treeBuilder4SarsCov2.setReferenceGenomeFile(this.inputRefGenomeFile);
		treeBuilder4SarsCov2.setRefGenomeID(this.refGenomeID);
		treeBuilder4SarsCov2.setTotalInforFile(this.inputTotalInforFile);
		treeBuilder4SarsCov2.setNewTotalInforFile(this.outputTotalInforFile);
		treeBuilder4SarsCov2.setFastaFileContainsOutgroup(this.fastaFileContainsOutgroup);
		treeBuilder4SarsCov2.setIgnoreGapStart(this.ignoreGapStart);

		if (this.debug) {
			TreeBuilder4SarsCov2.debug = true;
		}

		treeBuilder4SarsCov2.runAnalysis();
	}

	protected void printUsageAndStop() {
		HelpFormatter formatter = new HelpFormatter();
		formatter.printHelp("java -cp needed.jar  ", options, true);
		System.exit(0);

	}
}
