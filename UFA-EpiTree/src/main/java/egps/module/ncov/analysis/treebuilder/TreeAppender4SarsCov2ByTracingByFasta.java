package egps.module.ncov.analysis.treebuilder;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.tuple.Triple;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.msaoperator.io.seqFormat.parser.EGPSFastaReader;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 
 * 在树上添加序列的主要流程类。 现在一个节点加了完事之后要赋予这些属性：
 * 
 * Date, Country, region, mutation , cumulative mutations, list
 * stateAfterMutations
 * 
 * 这里的主要逻辑代码用的是父类 TreeAppenderDefaultImp 中的代码。这里主要是一些配置工作。
 * 
 * 一些历史: 这条Pipline从 2021年4月10日开始进行一场大的重构；10月9日又进行了一次大的重构。
 * 
 * @title TreeAppender4SarsCov2ByTracing
 * @createdDate 2020-12-26 15:45
 * @lastModifiedDate 2020-12-26 15:45
 * @author yudalang
 * @since 1.7
 *
 */
public class TreeAppender4SarsCov2ByTracingByFasta extends TreeAppenderDefaultImp {

	private static Logger log = Logger.getLogger(TreeAppender4SarsCov2ByTracingByFasta.class.getName());

	@Override
	protected List<SequenceAppendingEntery> configSequences4Appending() {

		List<SequenceAppendingEntery> listSequence2appending = new LinkedList<>();

		if (inputFile.isDirectory()) {
			File[] listFiles = inputFile.listFiles();
			for (File file : listFiles) {
				if (file.getName().startsWith(".")) {
					continue;
				}
				listSequence2appending.addAll(getOneFileSequences2appending(file));
			}
		} else {
			listSequence2appending.addAll(getOneFileSequences2appending(inputFile));
		}

		removePutativeErrorSeqsAndSort(listSequence2appending);

		return listSequence2appending;
	}

	private List<SequenceAppendingEntery> getOneFileSequences2appending(File file) {
		List<Triple<String, String, LocalDate>> theSeqList = new LinkedList<>();

		LinkedHashMap<String, String> readFastaDNASequence = null;
		try {
			readFastaDNASequence = EGPSFastaReader.readFastaDNASequence(file);
		} catch (IOException e) {
			log.log(Level.SEVERE, "Please check file: " + file.getAbsolutePath(), e);
			return Collections.emptyList();
		}

		String alignedRefGenomeString = null;

		for (Entry<String, String> ele : readFastaDNASequence.entrySet()) {

			VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(ele.getKey());

			String seqName = ele.getKey();
			if (seqName.startsWith(NeededResource4SARSCov2.REFERENCE_GENOME_ID)) {
				alignedRefGenomeString = ele.getValue().toUpperCase();
			} else {
				if (virusStrain == null) {
					log.log(Level.SEVERE, "Not found the meta information of strain {0} .", seqName);
					StringJoiner sJoiner = new StringJoiner("\t");
					sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_metaInformationNotFound);
					sJoiner.add(seqName);
					sJoiner.add(" ");
					strings4output.add(sJoiner.toString());
					continue;
				}

				Triple<String, String, LocalDate> of = Triple.of(seqName, ele.getValue().toUpperCase(),
						virusStrain.getCollectionDate());
				theSeqList.add(of);
			}
		}

		Objects.requireNonNull(alignedRefGenomeString, "Error! The input alignment should contain refernece genome!");

		int size = theSeqList.size();
		List<SequenceAppendingEntery> ret = new ArrayList<>(size);

		log.log(Level.INFO, "Total sequence in file {0} to appending is {1} ", new Object[] { file.getName(), size });
		for (Triple<String, String, LocalDate> triple : theSeqList) {
			List<IMutation4Rec> refGenome2queryListOfMutations = MutationOperator.getPairwiseSeqMutationsGui(
					refGenomeSequence, alignedRefGenomeString, triple.getMiddle(),
					NeededResource4SARSCov2.analysisStartPos, NeededResource4SARSCov2.analysisEndPos);

			log.fine("-------------------------------------------------------------------------");
			int mutationCount = refGenome2queryListOfMutations.size();
			Collections.sort(refGenome2queryListOfMutations);

			// 预先删除有问题的点
			VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(triple.getLeft());
			boolean shouldRemove = removeIfMeetConditation(triple.getLeft(), mutationCount,
					virusStrain.getCollectionDate(), virusStrain.getSubmissionDate());
			if (shouldRemove) {
				strings4output.add(virusStrain.oriLine);
				continue;
			}

			List<IMutation> intermediate = new LinkedList<>();
			for (IMutation4Rec ele : refGenome2queryListOfMutations) {
				intermediate.add(ele);
			}
			try {
				List<StateAfterMutation> processAllMutation = wholeGenomeRecover.processAllMutation(intermediate);

				SequenceAppendingEntery entery1 = new SequenceAppendingEntery();
				entery1.accessionNumber = triple.getLeft();
				entery1.mutationsAccording2RefGenome = refGenome2queryListOfMutations;
				entery1.stateAfterMutations = processAllMutation;
				entery1.date = triple.getRight();
				ret.add(entery1);
			} catch (ParseException e) {
				log.log(Level.SEVERE, "One sequence parse has error {} , ignored.", e);
				continue;
			}

		}

		return ret;
	}

	private boolean removeIfMeetConditation(String seqName, int mutationCount, LocalDate collectionDate,
			LocalDate submissionDate) {
		// 提交时间早于采样时间，现在基本上没有
		if (submissionDate.isBefore(collectionDate)) {
			StringJoiner sJoiner = new StringJoiner("\t");
			sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_submissionDateIsBeforeCollectionDate);
			sJoiner.add(seqName);
			sJoiner.add(collectionDate.toString());
			strings4output.add(sJoiner.toString());
			return true;
		}
		return false;
	}

}
