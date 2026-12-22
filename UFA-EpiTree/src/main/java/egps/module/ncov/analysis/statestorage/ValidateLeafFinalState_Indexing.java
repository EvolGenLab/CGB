package egps.module.ncov.analysis.statestorage;

import static egps.common.model.EvolutionaryProperties.GAP_CHAR;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.InputMismatchException;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.StringJoiner;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.time.DateFormatUtils;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.msaoperator.io.seqFormat.parser.EGPSFastaReader;
import egps.module.ncov.analysis.datastrut.validate.OneLeafWithAllStates;
import egps.module.ncov.analysis.datastrut.validate.OneLeafWithAllStatesJsonBean;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.readonlydata.BasicNeedDataObtainer;

public class ValidateLeafFinalState_Indexing {

	public static File[] fastaFiles;

	public static void main(String[] args) throws Exception {

		System.out.println("This is version 2021.06.24.15.13");

//		try {
//		PrintStream ps = new PrintStream(new FileOutputStream("totalDoc/currentDATA/data0124/10turn/error.txt"));
//		System.setOut(ps);
//	} catch (FileNotFoundException e) {
//		e.printStackTrace();
//	}

		if (args.length < 1) {
			System.out.println(
					"Usage: java -cp needed.jar ValidateLeafFinalState_Indexing alignedFasta.dir/alignedFastaConfigFile.txt");
			return;
		}

		File file = new File(args[0]);

		if (file.isDirectory()) {
			System.out.println("Running mode1: validate leaf final states according to given fasta directory.");
			fastaFiles = file.listFiles();
		} else {
			System.out.println("Running mode2: validate leaf final states according to given fasta files.");
			List<String> readLines = FileUtils.readLines(file);
			List<File> filePaths = new LinkedList<>();
			for (String string : readLines) {
				if (!string.trim().startsWith("#")) {
					filePaths.add(new File(string));
				}
			}
			fastaFiles = filePaths.toArray(new File[0]);
		}

		System.out.println("Num. of fasta files to validate is " + fastaFiles.length);

		runAnalysis();
		
	}

	public static void runAnalysis() throws Exception {

		OneLeafWithAllStatesJsonBean bean = new OneLeafWithAllStatesJsonBean();
		Calendar instance = Calendar.getInstance();
		String format = DateFormatUtils.ISO_8601_EXTENDED_DATE_FORMAT.format(instance);
		bean.setInformation("Produce on " + format);
		List<OneLeafWithAllStates> beanList = new ArrayList<>();

		String refGenome = new BasicNeedDataObtainer().getRefGenomeSequence();

		WholeGenomeRecover0304 wholeTreeRecover = new WholeGenomeRecover0304();

		int fileIndex = 1;

		List<String> outputStrings = new LinkedList<>();

		for (File inputFile : fastaFiles) {

			if (inputFile.getName().startsWith(".")) {
				System.err.println("warings: ignore file " + inputFile.getAbsolutePath());
				continue;
			}

			System.err.println("This is file: " + (fileIndex++) + "\t" + inputFile.getName());

			LinkedHashMap<String, String> readFastaDNASequence = EGPSFastaReader.readFastaDNASequence(inputFile, true , true);
			String alignedRefGenomeString = null;

			List<TwoTuple<String, String>> alignedSequenceWithoutRefSeq = new ArrayList<>();

			for (Entry<String, String> ele : readFastaDNASequence.entrySet()) {

				String seqName = ele.getKey();
				if (seqName.startsWith(NeededResource4SARSCov2.REFERENCE_GENOME_ID)) {
					alignedRefGenomeString = ele.getValue().toUpperCase();
				} else {
					TwoTuple<String, String> twoTuple = new TwoTuple<String, String>(ele.getKey(), ele.getValue());
					alignedSequenceWithoutRefSeq.add(twoTuple);
				}
			}

			Objects.requireNonNull(alignedRefGenomeString,
					"Error! The input alignment should contain refernece genome!");

			int size = alignedRefGenomeString.length();
			for (TwoTuple<String, String> twoTuple : alignedSequenceWithoutRefSeq) {
				
				List<IMutation4Rec> refGenome2queryListOfMutations = null;
				
				try {
					refGenome2queryListOfMutations = MutationOperator.getPairwiseSeqMutationsGui(
							refGenome, alignedRefGenomeString, twoTuple.second, NeededResource4SARSCov2.analysisStartPos,
							NeededResource4SARSCov2.analysisEndPos);
				} catch (InputMismatchException e) {
					System.err.println("Error in process: " + twoTuple.first);
					throw e;
				}
				

				// 首尾两端缺失的要忽略，不比较
				int countableFromOneBase = 0, countableToOneBase = 0;
				String newString = twoTuple.second;
				int index = 0;
				for (int i = 0; i < size; i++) {
					char refChar = alignedRefGenomeString.charAt(i);
					char stringChar = newString.charAt(i);

					if (refChar != GAP_CHAR) {
						index++;
					}

					if (stringChar != GAP_CHAR) {
						countableFromOneBase = index;
						break;
					}
				}
				index = refGenome.length();
				for (int i = size - 1; i > 0; i--) {
					char refChar = alignedRefGenomeString.charAt(i);
					char stringChar = newString.charAt(i);

					if (stringChar != GAP_CHAR) {
						countableToOneBase = index;
						break;
					}
					if (refChar != GAP_CHAR) {
						index--;
					}
				}

				List<IMutation> imutation4Rect2Imutation = MutationOperator
						.imutation4Rect2Imutation(refGenome2queryListOfMutations);
				List<StateAfterMutation> realStates = wholeTreeRecover.processAllMutation(imutation4Rect2Imutation);

				OneLeafWithAllStates oneLeafWithAllStates = new OneLeafWithAllStates();
				oneLeafWithAllStates.setAccessionNumber(twoTuple.first);
				oneLeafWithAllStates.setAllStates(realStates);
				oneLeafWithAllStates.setCountableFromOneBase(countableFromOneBase);
				oneLeafWithAllStates.setCountableToOneBase(countableToOneBase);

				beanList.add(oneLeafWithAllStates);
			}
		}

		bean.setAllLeafStatesList(beanList);

		outputStrings.add("## ".concat( bean.getInformation() ));
		for (OneLeafWithAllStates one : beanList) {
			List<StateAfterMutation> allStates = one.getAllStates();

			StringJoiner stringJoiner = new StringJoiner(",");
			for (StateAfterMutation string : allStates) {
				stringJoiner
						.add(string.getStringOfOneStateAfterMutation().concat(String.valueOf(string.getPosition())));
			}

			StringJoiner stringJoiner2 = new StringJoiner("\t");
			stringJoiner2.add(one.getAccessionNumber()).add(stringJoiner.toString())
					.add(String.valueOf(one.getCountableFromOneBase()))
					.add(String.valueOf(one.getCountableToOneBase()));
			outputStrings.add(stringJoiner2.toString());
		}

		FileUtils.writeLines(new File("allLeafStates.index.txt"), outputStrings);
		System.err.println("Total number of sequences : ".concat(String.valueOf(beanList.size())));

	}

}
