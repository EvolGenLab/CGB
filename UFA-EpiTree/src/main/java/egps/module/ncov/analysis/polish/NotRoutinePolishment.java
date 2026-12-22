package egps.module.ncov.analysis.polish;

import java.io.File;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableObject;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.analysis.dataoptimize.datavalidate.TreeValidator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeBuilderParameter;
import egps.module.ncov.calculator.likelihood.InternalNodeTimeEstimator;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.valuable.CGBNodeUtil;

/**
 * 
* @author zjw
* @date 2024年3月18日
*类说明 用来将RoutinePolish_PartSplitSameEngraft_MinHash加入到整体的polish中，但是由于这个polish速度太慢，
*所以不能没事就跑一遍，只能是定期跑一次。如果要跑该polish的话，需要单独一个脚本，但是在添加序列过程中也会有
*方法可以直接调用。
 */
public class NotRoutinePolishment {

	public static void main(String[] args) throws Exception {

		File mainDataFile = new File(args[0]);
		File accFile = new File(args[1]);
		File outMainDataFile = new File(args[2]);
		File outAccFile = new File(args[3]);

		NCov19Data<Node4BasicNCov19> data = IOEncapsulator.parseSarscovFromDataFile(mainDataFile, accFile);
		Node4BasicNCov19 root = data.getRootNode();
		Node4BasicNCov19 mrca = OutgroupOperator.getSARSCov2MRCA(root);

		// ============读取突变速率并初始化TreeBuilder参数中的相关的属性=================
		double genomoWideMutationRatePerSitePerYear = Double.parseDouble(data.getMutationRateValues().get(0).second);
		double mutationRatePerGenomePerDay = genomoWideMutationRatePerSitePerYear * (29800 - 100 + 1) / 365;
		double reciprocalMutationRatePerGenomePerDay = 1 / mutationRatePerGenomePerDay;

		int[] theDaysNeeded4theNumberOfMuts = new int[TreeBuilderParameter.MAX_NUMBER_MUTATIONS_IN_ONE_BRANCH];
		/**
		 * 如果突变是0的话，我们定义他是需要7天的，不要在这里更改，要用的地方自然会更改的。
		 */
		// theDaysNeeded4theNumberOfMuts[0] = NEIGHBOR_CRITERION_DAYS;
		for (int i = 0; i < theDaysNeeded4theNumberOfMuts.length; i++) {
			theDaysNeeded4theNumberOfMuts[i] = (int) (i * reciprocalMutationRatePerGenomePerDay);
		}

		TreeBuilderParameter.setMutationRatePerGenomePerDay(mutationRatePerGenomePerDay);
		TreeBuilderParameter.setTheDaysNeeded4theNumberOfMuts(theDaysNeeded4theNumberOfMuts);

		MutableObject<LocalDate> latestDate = new MutableObject<LocalDate>(LocalDate.MIN);
		EvolNodeUtil.recursiveIterateTreeIF(mrca, node -> {
			if (node.getChildCount() == 0 && node.getLocalDate() != null) {
				if (node.getLocalDate().isAfter(latestDate.getValue())) {
					latestDate.setValue(node.getLocalDate());
				}
			}
		});
		InternalNodeTimeEstimator internalNodeTimeEstimator = InternalNodeTimeEstimator.getEstimatorInstance(
				LocalDate.of(2019, 7, 1), mutationRatePerGenomePerDay, latestDate.getValue(), null);

		TreeBuilderParameter.setInternalNodeTimeEstimator(internalNodeTimeEstimator);

		Node4AppendTree root4Polishment = CGBNodeUtil.convertBasicNode2appendNode(root);
		root4Polishment.setCumulatedMutations(new LinkedList<>());
		Logger log = Logger.getLogger(NotRoutinePolishment.class.getName());
		CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(root4Polishment, false, log);
		int i = 1;
		while (i <= 3) {
			log.log(Level.INFO, "This is polish round {0}", i);
			new NotRoutinePolishment().runAnalysis(root4Polishment);
			File afterPolishMainFile = new File("mainDataFile_afterRound" + i + ".txt");
			File afterPolishAccFile = new File("accessionNumbers_afterRound" + i + ".txt");
			data.setRootNode(root4Polishment);
			IOEncapsulator.exportRootNode2standardV2(data, afterPolishMainFile, afterPolishAccFile);
			i++;
		}
		data.setRootNode(root4Polishment);
		CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(root4Polishment, true, log);
		IOEncapsulator.exportRootNode2standardV2(data, outMainDataFile, outAccFile);
	}

	public void runAnalysis(Node4AppendTree root) {
		List<ITreePolishment> polishments = new ArrayList<>();
		polishments.add(new RoutinePolish_MergeScatteredMut());
		polishments.add(new RoutinePolish_ProcessLineageMergeableMuts());
		polishments.add(new RoutinePolish_ProcessLateralBranchMergeableMuts());
		polishments.add(new RoutinePolish_EngraftSameStateNodes());
		polishments.add(new RoutinePolish_FindSameStateNodesWithSplit());
		polishments.add(new RoutinePolish_SPR_multipleThreads());
		polishments.add(new RoutinePolish_ProcessLineageMergeableMuts());
		polishments.add(new RoutinePolish_ProcessLateralBranchMergeableMuts());
		// ======嫁接、mergeScattered等等其他polish是会产生平行无突变路径的,运行后必须调用RoutainPolish_MergeParallelNoMutPathAndRearrangeTopology========
		polishments.add(new RoutinePolish_MergeParallelNoMutPathAndRearrangeTopology());		
		for (ITreePolishment iTreePolishment : polishments) {
			try {
				long startTime = System.currentTimeMillis();
				iTreePolishment.polish(root);
				long endTime = System.currentTimeMillis();
				long durationMs = endTime - startTime;
				long minutes = durationMs / 60000;
				System.out.println(iTreePolishment.getClass().getName() + ": " + minutes + "minutes");
			} catch (ParseException e1) {
				e1.printStackTrace();
			}

			try {
				TreeValidator.validate(root);
			} catch (Exception e) {
				throw e;
			}
		}
	}
}
