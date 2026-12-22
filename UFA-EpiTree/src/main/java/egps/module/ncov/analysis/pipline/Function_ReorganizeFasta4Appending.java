package egps.module.ncov.analysis.pipline;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.StringJoiner;

import org.apache.commons.io.FileUtils;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.msaoperator.io.seqFormat.parser.EGPSFastaReader;
import egps.module.ncov.analysis.datastrut.validate.OneLeafWithAllStates;
import egps.module.ncov.analysis.polish.QuickUtil;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.model.ncov19.VirusStrainsMetaInfoReader;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 输入包含fasta文件的目录，根据这个目录直接产生需要添加序列的accession numbers
 * 产生的依据主要根据序列的收集日期进行排序，生成一个追加文件。 需添加功能，根据理论的突变数进行初筛。
 * 
 * @author yudalang
 *
 */
public class Function_ReorganizeFasta4Appending {

	final static List<String> strings = new LinkedList<>();

	final static LocalDate START_DATE = LocalDate.of(2019, 12, 31);
	final static double mutationRatePerDayPerGenome = 12;
	final static int relaxedThreshold = 100;
	final static List<List<IMutation4Rec>> listOfMutations4seqs = new LinkedList<>();

	public static void main(String[] args) throws ParseException, IOException {
		if (args.length < 3) {
			System.err.println(
					"Usage: java -cp needed.jar egps.module.ncov.analysis.pipline.Function_ReorganizeFasta4Appending fastaDir total-infor.txt leafStatesFile.txt");
			return;
		}

		List<String> errStrings = new LinkedList<>();

		File fastaDir = new File(args[0]);
		File inforFile = new File(args[1]);
		File leafStatesFile = new File(args[2]);


		VirusStrainsMetaInfoReader readVirusStrainsInfo4Builder = new VirusStrainsMetaInfoReader();
		readVirusStrainsInfo4Builder.loadVirusStrainsInfo(inforFile);

		Map<String, LocalDate> accession2localDateMap = new HashMap<>(1000000);
		Map<String, String> accession2virusStrainMap = new HashMap<>(1000000);
		List<String> leafNames = new ArrayList<>(1000000);

		int lostSequences = 0;

		for (File aFile : fastaDir.listFiles()) {
			System.out.println(aFile.getName() + "  !");
			if (!aFile.getName().endsWith("fas") && !aFile.getName().endsWith("fasta")) {
				continue;
			}
			LinkedHashMap<String, String> readFastaDNASequence = EGPSFastaReader.readFastaDNASequence(aFile);
			for (Entry<String, String> entry : readFastaDNASequence.entrySet()) {
				if (Objects.equals("NC_045512", entry.getKey())) {
					continue;
				}
				VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(entry.getKey());
				if (virusStrain == null) {
					String errString = entry.getKey() + " not found in the infor file. From " + aFile.getName();
					System.err.println(errString);
					errStrings.add(errString);
					lostSequences++;
					continue;
				}

				leafNames.add(entry.getKey());
				accession2localDateMap.put(entry.getKey(), virusStrain.getCollectionDate());
				accession2virusStrainMap.put(entry.getKey(), virusStrain.toString());
			}
		}

		String totalString = "Total lost sequences is : " + lostSequences;
		System.err.println(totalString);
		errStrings.add(totalString);

		Function_GetSequences2Appending.reExportLeaves(accession2localDateMap, new HashSet<>(leafNames), true);
		//Function_GetSequences2Appending.exportInforFile(accession2virusStrainMap, new HashSet<>(leafNames));
	}

	private static void additionalSequences(List<String> leafNames, Map<String, LocalDate> accession2localDateMap,
			VirusStrainsMetaInfoReader readVirusStrainsInfo4Builder) throws IOException {
		List<String> alllList = new LinkedList<>();
		alllList.addAll(FileUtils.readLines(new File(
				"/Users/yudalang/Documents/projects/sarsCov2/API_files/21_11Nov.out/curatedResults/stage5/app5files_reApp/actual.deleted.txt")));

		for (String string : alllList) {
			leafNames.add(string);
			VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(string);
			accession2localDateMap.put(string, virusStrain.getCollectionDate());
		}

	}

}
