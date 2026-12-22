
package egps.module.ncov.analysis.treebuilder;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.analysis.polish.RoutinePolish_DeleteNodeWithMutationsGreater150;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.valuable.CGBNodeUtil;

public class DetachNodeAndAppendingSequences extends TreeAppenderDefaultImp {

	private static final Logger logger = Logger.getGlobal();

	public Node4AppendTree runAnalysis(List<String> listOfNodes2remove) throws Exception {
		Logger.getGlobal().severe("Start to run the programe: " + getClass());
		
		importSarsCov2Data();

		List<SequenceAppendingEntery> enteries = new ArrayList<>();

//		/**
//		 * 临时删除序列
//		 */
//		Optional<Node4BasicNCov19> ppp = Temp_NodeUtil.pickOneNodeAccording2AccOrCGB(sarsCov2MRCA, "EPI_ISL_3194909");
//		if (ppp.isPresent()) {
//			Node4BasicNCov19 tempNode = ppp.get();
//			Temp_NodeUtil.deleteOneNode(tempNode);
//			logger.info("Delete node: " + tempNode.getAccessionNumber());
//		} else {
//			logger.warn("Sorry, your input sequence to delete {} is nor correct.");
//		}
//		ppp = Temp_NodeUtil.pickOneNodeAccording2AccOrCGB(sarsCov2MRCA, "EPI_ISL_3197110");
//		if (ppp.isPresent()) {
//			Node4BasicNCov19 tempNode = ppp.get();
//			Temp_NodeUtil.deleteOneNode(tempNode);
//			logger.info("Delete node: " + tempNode.getAccessionNumber());
//		} else {
//			logger.warn("Sorry, your input sequence to delete {} is nor correct.");
//		}

		
		List<String> outputStrings = new ArrayList<>();
		
		for (String string : listOfNodes2remove) {
			Optional<Node4BasicNCov19> pickOneNode = CGBNodeUtil
					.pickOneNodeAccording2AccOrCGB((Node4BasicNCov19) currentAppendingRoot, string);
			if (pickOneNode.isPresent()) {

				Node4BasicNCov19 pickedNode = pickOneNode.get();
				List<EvolNode> leaves = CGBNodeUtil.getLeavesByRecursive(pickedNode);
				int size = leaves.size();

				CGBNodeUtil.deleteOneNode(pickedNode);

				for (EvolNode temp : leaves) {
					Node4AppendTree node = (Node4AppendTree) temp;

					SequenceAppendingEntery entery1 = new SequenceAppendingEntery();
					entery1.accessionNumber = node.getAccessionNumber();

					entery1.date = node.getLocalDate();

					entery1.stateAfterMutations = node.getListOfStateAfterMutations();

					List<IMutation4Rec> mutations = globalStatesDissector
							.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(new LinkedList<>(),
									entery1.stateAfterMutations, wholeGenomeRecover.getRefGenomeSequence());
					entery1.mutationsAccording2RefGenome = mutations;

					enteries.add(entery1);
					
					outputStrings.add(node.getAccessionNumber() + "\t" + node.getLocalDate());
				}

				logger.info("Internal node {} has been removed from the tree. size is {}\t" + string + "\t"+ size);

//				}else {
//					logger.info("Internal node {} has more than 50000 leaves, so we do not remove it");
//				}
			} else {
				logger.warning("Your input " + string + " can not find in the tree! please check the CGBID.");
			}
		}
		
		FileUtils.writeLines(new File("deleted.seqs.txt"), outputStrings);

		// 临时导出这个树以供调试
//		data.setRootNode(appendingRoot);
//		IOEncapsulator.exportRootNode2standard(data,
//				new File("mainDataFile_newInfer_back.txt"),
//				new File("accessionNumbers_newInfer_back.txt"));

		// ============== 特异性的调整添加顺序
//		SequenceAppendingEntery ff1 = null,ff2 = null;
//		Iterator<SequenceAppendingEntery> iterator = enteries.iterator();
//		while (iterator.hasNext()) {
//			SequenceAppendingEntery next = iterator.next();
//			if ("EPI_ISL_955138".equals(next.accessionNumber) ) {
//				ff1 = next;
//				iterator.remove();
//			}else if ("EPI_ISL_1211432".equals(next.accessionNumber)) {
//				ff2 = next;
//				iterator.remove();
//			}
//		}
//		
//		enteries.add(ff1);
//		enteries.add(ff2);
		// ============== 特异性的调整添加顺序

		removePutativeErrorSeqsAndSort(enteries);

		appendingSequences(enteries);
		logger.info("Finish appending sequences.");

		new RoutinePolish_DeleteNodeWithMutationsGreater150().polish(imutableWholeRoot);

		if (!strings4output.isEmpty()) {
			strings4output.add(0, "#### Running results: " + LocalDate.now());

			FileUtils.writeLines(new File("removed_putative_error_sequences.txt"), strings4output, true);
		}

		return imutableWholeRoot;

	}

}
