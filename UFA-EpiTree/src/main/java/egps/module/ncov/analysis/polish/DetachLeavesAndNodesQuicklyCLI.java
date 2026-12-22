package egps.module.ncov.analysis.polish;

import static java.util.logging.Level.SEVERE;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.mutable.MutableObject;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.analysis.dataoptimize.datavalidate.TreeValidator;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.analysis.treebuilder.TreeBuilderParameter;
import egps.module.ncov.calculator.likelihood.InternalNodeTimeEstimator;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.model.ncov19.VirusStrainsMetaInfoReader;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.valuable.CGBNodeUtil;

public class DetachLeavesAndNodesQuicklyCLI extends DetachNodeAndAppendingSequencesCLI implements ITreePolishment {

	protected static Logger log = Logger.getLogger(DetachLeavesAndNodesQuicklyCLI.class.getName());
	private final RoutinePolishmentAfterAppendingSequences polishment = new RoutinePolishmentAfterAppendingSequences();
	protected WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
	private Set<String> nodesList2remove;
	private static Set<String> list2remove = new HashSet<>();
	private final static double maxAge = 120;

	public void setNodesList2remove(Set<String> nodesList2remove) {
		this.nodesList2remove = nodesList2remove;
	}

	@Override
	public void polish(Node4BasicNCov19 root) {

		if (nodesList2remove == null) {
			return;
		}

		List<String> deletedLeaveStrings = new ArrayList<>();
		List<Node4BasicNCov19> node2remove = new LinkedList<>();

		EvolNodeUtil.recursiveIterateTreeIFWithStop(root, node -> {

			Node4BasicNCov19 temp = (Node4BasicNCov19) node;
			if (nodesList2remove.contains(temp.getCGBID()) || nodesList2remove.contains(temp.getAccessionNumber())) {

				nodesList2remove.remove(temp.getCGBID());
				nodesList2remove.remove(temp.getAccessionNumber());
				node2remove.add(node);
				return true;
			}
			return false;
		});

		if (!nodesList2remove.isEmpty()) {

			log.log(Level.WARNING, "Sorry, {0} elements does not found in the tree.", nodesList2remove.size());
			for (String string : nodesList2remove) {
				log.warning(string);
			}
		}

		log.info("Start to remove nodes ...");

		for (Node4BasicNCov19 node : node2remove) {
			CGBNodeUtil.deleteOneNode(node);
			log.log(Level.INFO, "Delete node: {0}", node.getCGBID());
			
			StringBuilder sBuilder = new StringBuilder();
			if (node.getChildCount() == 0) {
				sBuilder.setLength(0);
				sBuilder.append(node.getAccessionNumber());
				sBuilder.append("\t");
				sBuilder.append(node.getLocalDate());
				deletedLeaveStrings.add(sBuilder.toString());
			} else {
				List<Node4BasicNCov19> leaves = EvolNodeUtil.getLeaves(node);
				
				for (Node4BasicNCov19 node4BasicNCov19 : leaves) {
					sBuilder.setLength(0);
					sBuilder.append(node4BasicNCov19.getAccessionNumber());
					sBuilder.append("\t");
					sBuilder.append(node4BasicNCov19.getLocalDate());
					deletedLeaveStrings.add(sBuilder.toString());
				}
			}
		}
		if (deletedLeaveStrings.isEmpty()) {
			log.info("Do not has sequences to deleted.");
		} else {
			log.info("The deleted sequences has been stored in the file : actual.deleted.txt .");
			try {
				FileUtils.writeLines(new File("actual.deleted.txt"), deletedLeaveStrings);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

	}

	protected void runOptimalProcedure(Node4BasicNCov19 node) throws Exception {
		log.finest("Running Optimal=====================================");
		polishment.polish(node);

		IOEncapsulator.initializeCGBIDs(node);
		Node4AppendTree temp = (Node4AppendTree) node;

		try {
			CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(temp, true, log);
		} catch (Exception e) {
			log.log(SEVERE, "Parse list of mutations error!", e);
			throw e;
		}

	}



	public static void main(String[] args) throws Exception {

		DetachLeavesAndNodesQuicklyCLI program = new DetachLeavesAndNodesQuicklyCLI();
		program.parseParameters(args);

		Set<String> list = new HashSet<>();
		List<String> readLines = FileUtils.readLines(program.inputFilesWithCGBIDs);
		for (String string : readLines) {
			list.add(string.trim().split("\t")[0]);
		}

		NCov19Data<Node4BasicNCov19> data = IOEncapsulator.parseSarscovFromDataFile(program.existedMainDataFile,
				program.existedAccesionNumberFile);
		Node4BasicNCov19 rootNode = data.getRootNode();
		Node4BasicNCov19 mrca = OutgroupOperator.getSARSCov2MRCA(rootNode);

		if (program.isCgbidFile4Extract) {
			EvolNodeUtil.recursiveIterateTreeIFWithStop(mrca, node -> {
				Node4BasicNCov19 temp = (Node4BasicNCov19) node;
				if (temp.getChildCount() == 0) {
					if (list.contains(temp.getCGBID()) || list.contains(temp.getAccessionNumber())) {
						list.remove(temp.getCGBID());
						list.remove(temp.getAccessionNumber());
					} else {
						list2remove.add(temp.getCGBID());
					}
				} else if (temp.getChildCount() > 0) {
					if (list.contains(temp.getCGBID())) {
						list.remove(temp.getCGBID());
						return true;
					}
				}
				return false;
			});
		} else {
			list2remove = list;
		}

		int totalNumberOfMutations = NodeMutationOperator.getTotalNumberOfMutations(rootNode);
		int totalNumberOfLeaves = EvolNodeUtil.getLeaves(rootNode).size();

		DetachLeavesAndNodesQuicklyCLI detachLeavesAndNodes = new DetachLeavesAndNodesQuicklyCLI();
		detachLeavesAndNodes.setNodesList2remove(list2remove);
		detachLeavesAndNodes.polish(rootNode);

		log.log(Level.INFO, "Total leaves After: {0}", EvolNodeUtil.getLeaves(rootNode).size());
		log.log(Level.INFO, "Total leaves Before is : {0}", totalNumberOfLeaves);

		File totalInforFile = program.inforFile;

		File outMainFile;
		File outAccFile;
		if (program.isCgbidFile4Extract) {
			outMainFile = new File("mainDataFile.extracted.txt");
			outAccFile = new File("accessionNumbers.extracted.txt");
		} else {
			outMainFile = new File("mainDataFile.removed.txt");
			outAccFile = new File("accessionNumbers.removed.txt");
		}

		data.setRootNode(rootNode);

		final boolean SHOULD_RE_ASSIGN_DATE = true;
		if (SHOULD_RE_ASSIGN_DATE) {

			LinkedList<String> linkedList = new LinkedList<>();
			// 重新赋值叶子时间
			VirusStrainsMetaInfoReader readVirusStrainsInfo4Builder = new VirusStrainsMetaInfoReader();
			readVirusStrainsInfo4Builder.loadVirusStrainsInfo(totalInforFile);

			EvolNodeUtil.iterateByLevelTraverse(rootNode, node -> {
				if (node.getChildCount() == 0) {
					if (node.getLocalDate() != null) {
						VirusStrain virusStrain = readVirusStrainsInfo4Builder
								.getVirusStrain(node.getAccessionNumber());
						if (virusStrain != null) {

							if (!virusStrain.getCollectionDate().equals(node.getLocalDate())) {
								String x = node.getAccessionNumber() + "\t" + node.getLocalDate() + "\t"
										+ virusStrain.getCollectionDate();
								System.err.println(x);
								linkedList.add(x);
							}

							node.setProvince(virusStrain.region);
							node.setCountryName(virusStrain.country);
							node.setName(virusStrain.isolate);

							if (virusStrain.patientAge > maxAge) {
								node.setAge(-1);
							} else {
								node.setAge(virusStrain.patientAge);
							}
							if (virusStrain.patientSex == VirusStrainsMetaInfoReader.MALE) {
								node.setSexual('M');
							} else if (virusStrain.patientSex == VirusStrainsMetaInfoReader.FEMALE) {
								node.setSexual('F');
							}
							node.setLocalDate(virusStrain.getCollectionDate());
							node.setCgbIDFirst(virusStrain.index);

						}
					}
				}
			});

			if (!linkedList.isEmpty()) {
				FileUtils.writeLines(new File("leaf.date.replaced.text.txt"), linkedList);
			}
		}

		if (program.shouldPolish) {

			System.out.println("Run the routine polishment");
			File beforePolishMainFile = new File("mainDataFile_beforePolish.txt");
			File beforePolishAccFile = new File("accessionNumbers_beforePolish.txt");
			IOEncapsulator.exportRootNode2standardV2(data, beforePolishMainFile, beforePolishAccFile);

			// ============读取突变速率并初始化TreeBuilder参数中的相关的属性=================
			double genomoWideMutationRatePerSitePerYear = Double
					.parseDouble(data.getMutationRateValues().get(0).second);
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

			// ===========将节点从Node4BasicNCov19的数据类型转换成添加程序需要的Node4AppendTree类型============
			Node4AppendTree imutableWholeRoot = CGBNodeUtil.convertBasicNode2appendNode(rootNode);
			EvolNodeUtil.initializeSize(imutableWholeRoot);
			imutableWholeRoot.setCumulatedMutations(new LinkedList<>());
			CGBNodeUtil.initializeStateListAndCumMutWithMemorySaveState(imutableWholeRoot, true, log);
			detachLeavesAndNodes.runOptimalProcedure(imutableWholeRoot);
			data.setRootNode(imutableWholeRoot);
		} else {
			data.setRootNode(rootNode);
			TreeValidator.validate(rootNode);
			TreeValidator.validateParallelNoMutPath(rootNode);
		}

		if (program.shouldInferTime) {
			System.out.println("Export with infer mutation rate:");
			outMainFile = new File("mainDataFile.afterInferTime.txt");
			outAccFile = new File("accessionNumbers.afterInferTime.txt");
			CGBNodeUtil.inferMutationRateAndExport(data, totalInforFile, outMainFile, outAccFile,
					program.shouldMultiThreads, program.shouldCalculateConfidenceInterval);
		} else {
			IOEncapsulator.exportRootNode2standardV2(data, outMainFile, outAccFile);
		}

	}

}
