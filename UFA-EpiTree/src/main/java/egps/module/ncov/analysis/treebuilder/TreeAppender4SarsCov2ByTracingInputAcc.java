package egps.module.ncov.analysis.treebuilder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.analysis.datastrut.validate.OneLeafWithAllStates;
import egps.module.ncov.analysis.polish.QuickUtil;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 这个类用于输入 一个包含accession numbers 的文件，和一个叶子最终状态的文件，重新添加序列。
 * 
 * @author yudalang
 */
public class TreeAppender4SarsCov2ByTracingInputAcc extends TreeAppenderDefaultImp {

	public static File indexFile;
	protected Map<String, OneLeafWithAllStates> accNumber2leafStatesMap;

	private static Logger log = Logger.getLogger(TreeAppender4SarsCov2ByTracingInputAcc.class.getName());

	@Override
	protected List<SequenceAppendingEntery> configSequences4Appending() {

		List<SequenceAppendingEntery> listSequence2appending = new LinkedList<>();

		List<String> accs2appending = loadingAccsAndVariationStates4appending();

		log.log(Level.INFO, "Total of {0} sequences to appending.", accs2appending.size());
		for (String string : accs2appending) {
			VirusStrain virusStrain = readVirusStrainsInfo4Builder.getVirusStrain(string);
			OneLeafWithAllStates oneLeafWithAllStates = accNumber2leafStatesMap.get(string);

			if (virusStrain == null) {
				log.log(Level.SEVERE, "Not found the meta information of strain {0} .", string);
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_metaInformationNotFound);
				sJoiner.add(string);
				sJoiner.add(" ");
				strings4output.add(sJoiner.toString());
				continue;				
			}
			
			LocalDate collectionDate = virusStrain.getCollectionDate();
			if (oneLeafWithAllStates == null) {
				log.log(Level.SEVERE, "Not found the final leaf states information of strain {0}.", string);
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_statesInformationNotFound);
				sJoiner.add(string);
				sJoiner.add(collectionDate.toString());
				strings4output.add(sJoiner.toString());
				continue;
			}

			List<StateAfterMutation> allStates = oneLeafWithAllStates.getAllStates();
			List<IMutation4Rec> mutations = globalStatesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
					Collections.emptyList(), allStates, wholeGenomeRecover.getRefGenomeSequence());
			// 预先删除有问题的点
			
			// 添加之前的预处理步骤中的第一条 处理重复
			if (virusStrain.getSubmissionDate().isBefore(collectionDate)) {
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add(TreeAppender4SarsCov2ByTracingSummary.type_special_submissionDateIsBeforeCollectionDate);
				sJoiner.add(virusStrain.accessionNumber);
				sJoiner.add(collectionDate.toString());
				strings4output.add(sJoiner.toString());
				continue;
			}

			SequenceAppendingEntery entery1 = new SequenceAppendingEntery();
			entery1.accessionNumber = string;
			entery1.mutationsAccording2RefGenome = mutations;
			entery1.stateAfterMutations = allStates;
			entery1.date = collectionDate;
			listSequence2appending.add(entery1);
		}
		
		
		removePutativeErrorSeqsAndSort(listSequence2appending);

		return listSequence2appending;
	}

	protected List<String> loadingAccsAndVariationStates4appending() {
		List<String> accs2appending = new LinkedList<>();
		try {
			log.log(Level.INFO, "Loading squences for appending from file: {0}", inputFile.getName());
			List<String> readLines = FileUtils.readLines(inputFile, Charset.defaultCharset());
			for (String string : readLines) {
				String[] split = string.split("\t");
				accs2appending.add(split[0]);
			}

			log.config("Start to run getFinalLeafStatesMapOfInterest...");
			accNumber2leafStatesMap = QuickUtil.getFinalLeafStatesMapOfInterest(indexFile, accs2appending);

			log.config("finish load the final leaf states.");
		} catch (IOException e) {
			e.printStackTrace();
			log.log(Level.SEVERE, "The input index file is not correct.", e);
			return Collections.emptyList();
		}
		return accs2appending;
	}

	@Override
	protected void appendingSequences(List<SequenceAppendingEntery> enteries) throws Exception {
		super.appendingSequences(enteries);

		// 要注意回收
		accNumber2leafStatesMap = null;
	}

}
