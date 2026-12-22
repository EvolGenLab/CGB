package egps.module.ncov.analysis.pipline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.HelpFormatter;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;

import egps.bosscode.MainAnalysis;

public class MainAnalysisCLI {

	protected File inputFastaDir;
	protected File inputTotalInforFile;
	protected File inputRefGenomeFile;
	protected File inputRerootedTreeFile;

	protected File outputDir;
	private Options options;

	public static void main(String[] args) {
		
		System.out.println("This is version 2020.12.04.17.24");
		
		new MainAnalysisCLI().runCommandLine(args);
	}

	private void runCommandLine(String[] args) {
		final String fastaDirOptionString = "fastaDir";
		final String totalInforFileOptionString = "totalInforFile";
		final String refGenomeFileOptionString = "refGenomeFile";
		final String inputRerootedTreeFileOptionString = "inputRerootedTreeFile";
		//final String outputDirOptionString = "outputDir";

		final String helpOptionString = "help";

		List<Option> listOfOptions = new ArrayList<Option>();

		listOfOptions.add(new Option("h", helpOptionString, false, "print this message"));

		listOfOptions.add(Option.builder(fastaDirOptionString).hasArg().argName("dir")
				.desc("set input fasta directory!").build());
		listOfOptions.add(Option.builder(totalInforFileOptionString).hasArg().argName("file")
				.desc("set total virus strain information file.").build());
		listOfOptions.add(Option.builder(refGenomeFileOptionString).hasArg().argName("file")
				.desc("set reference genome file.").build());
		listOfOptions.add(Option.builder(inputRerootedTreeFileOptionString).hasArg().argName("file")
				.desc("set rerooted tree nwk file.").build());
//		listOfOptions.add(Option.builder(outputDirOptionString).hasArg().argName("file")
//				.desc("Optional! Output dir. Default current!").build());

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
		if (line.hasOption(inputRerootedTreeFileOptionString)) {
			String optionValue = line.getOptionValue(inputRerootedTreeFileOptionString);
			this.inputRerootedTreeFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + refGenomeFileOptionString);
			printUsageAndStop();
		}
		if (line.hasOption(inputRerootedTreeFileOptionString)) {
			String optionValue = line.getOptionValue(inputRerootedTreeFileOptionString);
			this.inputRerootedTreeFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + refGenomeFileOptionString);
			printUsageAndStop();
		}
//		if (line.hasOption(outputDirOptionString)) {
//			String optionValue = line.getOptionValue(outputDirOptionString);
//			this.outputDir = new File(optionValue);
//		}else {
//			this.outputDir = new File("./");
//		}
		this.outputDir = new File("./");

		
		MainAnalysis mainAnalysis = new MainAnalysis();
		
		if (!inputFastaDir.isDirectory()) {
			throw new IllegalArgumentException("inputFastaDir is not a dir!");
		}
		
		MainAnalysis.alignmentFiles = inputFastaDir.listFiles();
		MainAnalysis.refGenomeFile = inputRefGenomeFile;
		MainAnalysis.dataInfoFile = inputTotalInforFile;
		MainAnalysis.rerootedTreeFile = inputRerootedTreeFile;
		MainAnalysis.outputDir = outputDir;
		

		mainAnalysis.analysis();
		
	}
	
	protected  void printUsageAndStop() {
		HelpFormatter formatter = new HelpFormatter();
		formatter.printHelp("java -cp needed.jar  ", options, true);
		System.exit(0);

	}
}
