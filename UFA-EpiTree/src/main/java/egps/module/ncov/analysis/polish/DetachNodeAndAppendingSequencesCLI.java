package egps.module.ncov.analysis.polish;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.Option;
import org.apache.commons.io.FileUtils;

import egps.common.util.CommandLineTemplate;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.analysis.treebuilder.DetachNodeAndAppendingSequences;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.model.ncov19.VirusStrainsMetaInfoReader;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.valuable.CGBNodeUtil;

public class DetachNodeAndAppendingSequencesCLI extends CommandLineTemplate {

	protected File existedMainDataFile;
	private final String mainDataFileOptionString = "existedMainDataFile";

	protected File existedAccesionNumberFile;
	private final String accesionNumberFileOptionString = "existedAccesionNumberFile";

	protected File inforFile;
	private final String inforFileOptionString = "inforFile";

	protected File inputFilesWithCGBIDs;
	private final String inputFilesWithCGBIDsOptionString = "cgbidFile";

	protected boolean shouldInferTime = false;
	private final String shouldInferTimeOptionString = "inferTime";
	
	protected boolean shouldPolish = false;
	private final String shouldPolishOptionString = "polishTree";
	
	protected boolean isCgbidFile4Extract = false;
	private final String isCgbidFile4ExtractString = "shouldExtract";

	protected boolean shouldMultiThreads = false;
	private final String shouldMultiThreadsOptionString = "multi-threads";
	
	protected boolean shouldCalculateConfidenceInterval = false;
	private final String shouldCalculateConfidenceIntervalOptionString = "calculate-confidence-interval";
	

	@Override
	protected void completeTheOptions(List<Option> listOfOptions) {

		listOfOptions.add(new Option("infer", shouldInferTimeOptionString, false, "Infer the time of whole tree."));
		listOfOptions.add(new Option("multiT", shouldMultiThreadsOptionString, false,
				"Concurrent computation with multi-threads."));
		listOfOptions.add(new Option("calculateConfidenceInterval", shouldCalculateConfidenceIntervalOptionString, false,
				"Inferr time of each internal node without calculating confidence interval."));
		
		listOfOptions.add(new Option("polish", shouldPolishOptionString, false, "Polish the whole tree."));
		
		listOfOptions.add(new Option("extractSamples", isCgbidFile4ExtractString, false, "Extract samples from the whole tree."));
		
		listOfOptions.add(Option.builder(mainDataFileOptionString).hasArg().argName("file")
				.desc("Set existed main data file.").build());

		listOfOptions.add(Option.builder(accesionNumberFileOptionString).hasArg().argName("file")
				.desc("Set existed accession number file.").build());
		
		listOfOptions.add(Option.builder(inforFileOptionString).hasArg().argName("file")
				.desc("Set new total virus strain information file.").build());
		listOfOptions.add(Option.builder(inputFilesWithCGBIDsOptionString).hasArg().argName("file")
				.desc("Set the file that contains the CGB ids to operate.").build());

	}

	@Override
	protected void completeTheParsers(CommandLine line) {
		if (line.hasOption(mainDataFileOptionString)) {
			String optionValue = line.getOptionValue(mainDataFileOptionString);
			this.existedMainDataFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + mainDataFileOptionString);
			printUsageAndStop();
		}

		if (line.hasOption(accesionNumberFileOptionString)) {
			String optionValue = line.getOptionValue(accesionNumberFileOptionString);
			this.existedAccesionNumberFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + accesionNumberFileOptionString);
			printUsageAndStop();
		}
		if (line.hasOption(inputFilesWithCGBIDsOptionString)) {
			String optionValue = line.getOptionValue(inputFilesWithCGBIDsOptionString);
			this.inputFilesWithCGBIDs = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + accesionNumberFileOptionString);
			printUsageAndStop();
		}
		if (line.hasOption(inforFileOptionString)) {
			String optionValue = line.getOptionValue(inforFileOptionString);
			this.inforFile = new File(optionValue);
		} else {
			System.err.println("Error! Plese set : " + accesionNumberFileOptionString);
			printUsageAndStop();
		}

		if (line.hasOption(shouldMultiThreadsOptionString)) {
			this.shouldMultiThreads = true;
		}
		if (line.hasOption(shouldInferTimeOptionString)) {
			this.shouldInferTime = true;
		}
		
		if (line.hasOption(shouldCalculateConfidenceIntervalOptionString)) {
			this.shouldCalculateConfidenceInterval = true;
		}
		
		if (line.hasOption(shouldPolishOptionString)) {
			this.shouldPolish = true;
		}
		
		if (line.hasOption(isCgbidFile4ExtractString)) {
			this.isCgbidFile4Extract = true;
		}

	}

	public static void main(String[] args) throws Exception {
		
	
		
		DetachNodeAndAppendingSequencesCLI program = new DetachNodeAndAppendingSequencesCLI();
		program.parseParameters(args);

		DetachNodeAndAppendingSequences.mainDataFile = program.existedMainDataFile;
		DetachNodeAndAppendingSequences.accessionNumFile = program.existedAccesionNumberFile;
		DetachNodeAndAppendingSequences.inforFile = program.inforFile;
		File toDetachAndApp = program.inputFilesWithCGBIDs;

		DetachNodeAndAppendingSequences detachNodeAndAppendingSequences = new DetachNodeAndAppendingSequences();
		DetachNodeAndAppendingSequences.whetherSearchAccelerate = true;

		List<String> readLines = FileUtils.readLines(toDetachAndApp);
		List<String> listOfNodes2remove = new ArrayList<>();
		for (String string : readLines) {
			listOfNodes2remove.add(string.trim().split("\t")[0]);
		}

		Node4AppendTree root = detachNodeAndAppendingSequences.runAnalysis(new LinkedList<>(listOfNodes2remove));


		NCov19Data data = detachNodeAndAppendingSequences.getData();
		// Quick export
		data.setRootNode(root);

//		IOEncapsulator.exportRootNode2standard(data, new File("mainDataFile.reApp.txt"), new File("accessionNumbers.reApp.txt"), DetachNodeAndAppendingSequences.inforFile);
		// 完整的输出方法

		File outMainFile = new File("mainDataFile.detachAndReApp.txt");
		File outAccFile = new File("accessionNumbers.detachAndReApp.txt");

		if (program.shouldInferTime) {
			System.out.println("Export with infer mutation rate:");

			// 重新赋值叶子时间
			VirusStrainsMetaInfoReader readVirusStrainsInfo4Builder = new VirusStrainsMetaInfoReader();
			readVirusStrainsInfo4Builder.loadVirusStrainsInfo(DetachNodeAndAppendingSequences.inforFile);

			EvolNodeUtil.iterateByLevelTraverse(root, node -> {
				if (node.getChildCount() == 0) {
					if (node.getLocalDate() != null) {
						VirusStrain virusStrain = readVirusStrainsInfo4Builder
								.getVirusStrain(node.getAccessionNumber());
						if (virusStrain != null) {

							node.setProvince(virusStrain.region);
							node.setCountryName(virusStrain.country);
							node.setAge(virusStrain.patientAge);
							node.setLocalDate(virusStrain.getCollectionDate());
						}
					}
				}
			});

			CGBNodeUtil.inferMutationRateAndExport(data, DetachNodeAndAppendingSequences.inforFile, outMainFile,
					outAccFile, program.shouldMultiThreads, program.shouldCalculateConfidenceInterval);
		} else {
			System.out.println("Export directly:");
			IOEncapsulator.exportRootNode2standardV2(data, outMainFile, outAccFile,
					DetachNodeAndAppendingSequences.inforFile);
		}
	}

}
