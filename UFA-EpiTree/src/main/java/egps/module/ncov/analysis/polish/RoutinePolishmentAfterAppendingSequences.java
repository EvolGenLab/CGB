package egps.module.ncov.analysis.polish;

import java.io.File;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import egps.module.ncov.analysis.dataoptimize.datavalidate.TreeValidator;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;

/**
 * 
 * 序列添加后的polish承载类，内涵各项polish步骤
 * 
 * @title RoutinePolishmentAfterAppendingSequences
 * @since 1.7
 *
 */
public class RoutinePolishmentAfterAppendingSequences implements ITreePolishment {

	List<ITreePolishment> polishments;

	public RoutinePolishmentAfterAppendingSequences() {
		polishments = new ArrayList<>();

		// polishments.add(new RoutinePolish_DeleteNodeWithRepeatNames());
		// FastEngraftTree与EngraftSameStateNodes功能一样，但是FastEngraftTree找到的不全，所以改用EngraftSameStateNodes
		// polishments.add(new RoutinePolish_FastEngraftTree());
		polishments.add(new RoutinePolish_MergeScatteredMut());
		polishments.add(new RoutinePolish_ProcessLineageMergeableMuts());
		polishments.add(new RoutinePolish_ProcessLateralBranchMergeableMuts());
		polishments.add(new RoutinePolish_EngraftSameStateNodes());
		polishments.add(new RoutinePolish_SPR_multipleThreads());
		polishments.add(new RoutinePolish_ProcessLineageMergeableMuts());
		polishments.add(new RoutinePolish_ProcessLateralBranchMergeableMuts());
		// ======嫁接、mergeScattered等等其他polish是会产生平行无突变路径的,运行后必须调用RoutainPolish_MergeParallelNoMutPathAndRearrangeTopology========
		polishments.add(new RoutinePolish_MergeParallelNoMutPathAndRearrangeTopology());

		// polishments.add(new RoutinePolish_ResolveAmbiguousNeclotide());
	}

	@Override
	public void polish(Node4BasicNCov19 root) throws ParseException {

		for (ITreePolishment iTreePolishment : polishments) {
			iTreePolishment.polish(root);

			try {
				TreeValidator.validate(root);
			} catch (Exception e) {
				Logger.getGlobal()
						.severe("Sorry, there is an excetion, the tree not correct. " + iTreePolishment.getClass());
				throw e;
			}
		}
		TreeValidator.validateParallelNoMutPath(root);
	}

	public void setPolishments(List<ITreePolishment> polishments) {
		this.polishments = polishments;
	}

	public static void main(String[] args) throws Exception {

//		//一次性创建PrintStream输出流
//		try {
//			PrintStream ps = new PrintStream(new FileOutputStream("/Users/yudalang/Documents/projects/sarsCov2/API_files/21_6Jue.out/0607_adj5_根据out文件来调整/adj2.out.txt"));
//			System.setOut(ps);
//		} catch (FileNotFoundException e) {
//			e.printStackTrace();
//		}

		// 现在的polish调用前有很多准备工作，这个main基本就是弃用了。
		NCov19Data phylogeneticTree = IOEncapsulator.parseSarscovFromDataFile(new File(
				"/Users/yudalang/Documents/projects/sarsCov2/API_files/21_6Jue.out/0607_adj5_根据out文件来调整/adj2_mainDataFile.txt"),
				new File(
						"/Users/yudalang/Documents/projects/sarsCov2/API_files/21_6Jue.out/0607_adj5_根据out文件来调整/adj2_accessionNumbers.txt"));
		Node4BasicNCov19 rootNode = phylogeneticTree.getRootNode();

		Node4BasicNCov19 mrca = OutgroupOperator.removeOutgroupBranchIfNeeded(rootNode);
		new RoutinePolishmentAfterAppendingSequences().polish(mrca);

		File dataInfoFile = new File(
				"/Users/yudalang/git/Coronavirus-genome-browser/coronavirus.genome.browser/totalDoc/currentDATA/lastInforFile/20210622/total-infor-sort.removeDuplicated.replaceHK.txt");
		IOEncapsulator.exportRootNode2standardV2(phylogeneticTree, new File(
				"/Users/yudalang/Documents/projects/sarsCov2/API_files/21_6Jue.out/0607_adj5_根据out文件来调整/adj3_mainDataFile.txt"),
				new File(
						"/Users/yudalang/Documents/projects/sarsCov2/API_files/21_6Jue.out/0607_adj5_根据out文件来调整/adj3_accessionNumbers.txt"),
				dataInfoFile);
	}
}
