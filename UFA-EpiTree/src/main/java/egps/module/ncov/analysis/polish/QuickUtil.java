package egps.module.ncov.analysis.polish;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableInt;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.datastrut.validate.OneLeafWithAllStates;
import egps.module.ncov.model.mutation.StateAfterMutationOperator;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.FinalNodeStatesConsumer;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.parsimonytree.StateAfterMutation;

public class QuickUtil {

	public static File allLeafStatesFile = new File(
			"/home/yudalang/myDesktop/fastaData/allLeafStates.index.before4yue.txt");

	static WholeGenomeRecover0304 wholeGenomeRecover;

	private static Logger log = Logger.getLogger(QuickUtil.class.getName());

	private QuickUtil() {
	}

	/**
	 * 
	 * 快速计算节点的时间，比较粗糙的方法。 可以给新生成的midNode赋值时间。
	 * 但是注意给新生节点赋值时间前一定要先给新生节点赋值好parent和children。
	 * 
	 * @title assignDate4onlyOneInternalNodeQuickButRough
	 * @createdDate 2023-12-15 10:21
	 * @lastModifiedDate 2023-12-15 10:21
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return LocalDate
	 */
	public static LocalDate assignDate4onlyOneInternalNodeQuickButRough(Node4BasicNCov19 node) {
		Optional<Node4BasicNCov19> parent = EvolNodeUtil.getParent(node);
		if (!parent.isPresent()) {
			throw new IllegalArgumentException("Sorry, your input node is root.");
		}
		Node4BasicNCov19 parentNode = parent.get();
		long epochDayOfEarliest4LateDate = LocalDate.MAX.toEpochDay();
		int maxMutSize = -10;
		// 注意: 这个lateDate应该是最早的
		Node4BasicNCov19 nodeWithLateDate = null;

		List<Node4BasicNCov19> children = EvolNodeUtil.getChildren(node);
		for (Node4BasicNCov19 child : children) {
			long epochDay = child.getLocalDate().toEpochDay();
			if (epochDay < epochDayOfEarliest4LateDate) {
				epochDayOfEarliest4LateDate = epochDay;
				nodeWithLateDate = child;
				maxMutSize = child.getMutations().size();
			} else if (epochDay == epochDayOfEarliest4LateDate) {
				if (child.getMutations().size() > maxMutSize) {
					nodeWithLateDate = child;
					maxMutSize = child.getMutations().size();
				}
			}
		}

		LocalDate start = parentNode.getLocalDate();
		LocalDate end = nodeWithLateDate.getLocalDate();
		long between = ChronoUnit.DAYS.between(start, end);
		if (between < 2) {
			log.log(Level.SEVERE,
					"The date interval of node {0} to assign date is too narrow (< 2), we direct assig the late one {1}",
					new Object[] { node.getCGBID(), end });
			// yjn:也可以考虑把parent往前推推，这样不会产生时间一样的父子节点
//			node.setLocalDate(end.minusDays(1));
//			adjustParentDate(node);
//			return end.minusDays(1);

			return end;
		} else if (between == 2) {
			return start.plusDays(1);
		}
		return assignDateAccording2mutationsBetweenEarlyAndLateDate(start, node.getMutations().size(), end,
				nodeWithLateDate.getMutations().size());
	}

	/**
	 * 如果在给节点重新赋值时间且区间不够时，要将祖先节点不断往前推，直到范围够为止
	 * 
	 * @param node
	 */
	protected static void adjustParentDate(Node4BasicNCov19 node) {

		Optional<Node4BasicNCov19> parentOptional=EvolNodeUtil.getParent(node);
		if(!parentOptional.isPresent()) {
			return;
		}
		Node4BasicNCov19 parentOfTarget = parentOptional.get();
		Boolean shouldCountine = true;

		while (shouldCountine) {
			if (!parentOfTarget.getLocalDate().isBefore(node.getLocalDate())) {
				parentOfTarget.setLocalDate(node.getLocalDate().minusDays(1));
				adjustParentDate(parentOfTarget);
			} else {
				shouldCountine = false;
			}
		}

	}

	/**
	 * 
	 * @title assignDateAccording2mutationsBetweenEarlyAndLateDate
	 * @createdDate 2021-03-31 11:35
	 * @lastModifiedDate 2021-03-31 11:35
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param earlyDate           : 较早期的日期
	 * @param numOfEarlyMutations
	 * @param lateDate            : 较晚期的日期
	 * @param numOfLateMutations
	 * @return Date
	 */
	public static LocalDate assignDateAccording2mutationsBetweenEarlyAndLateDate(LocalDate earlyDate,
			int numOfEarlyMutations, LocalDate lateDate, int numOfLateMutations) {

		LocalDate assignedDate = null;
		boolean shouldCheck = false;
		if (numOfEarlyMutations == 0) {
			if (numOfLateMutations == 0) {
				long totalSeconds = 0L;
				totalSeconds += lateDate.toEpochDay();
				totalSeconds += earlyDate.toEpochDay();

				long averageSeconds = totalSeconds / 2;
				assignedDate = LocalDate.ofEpochDay(averageSeconds);
				shouldCheck = true;
			} else {
				assignedDate = earlyDate.plusDays(1);
			}
		} else {
			if (numOfLateMutations == 0) {
				assignedDate = lateDate.minusDays(1);
			} else {
				long totalSeconds = lateDate.toEpochDay() * numOfEarlyMutations
						+ earlyDate.toEpochDay() * numOfLateMutations;

				long averageSeconds = totalSeconds / (numOfEarlyMutations + numOfLateMutations);
				assignedDate = LocalDate.ofEpochDay(averageSeconds);
				shouldCheck = true;
			}
		}

		if (shouldCheck) {
			if (assignedDate.compareTo(earlyDate) == 0) {
				return earlyDate.plusDays(1);
			} else if (assignedDate.compareTo(lateDate) == 0) {
				return lateDate.minusDays(1);
			}
		}
		return assignedDate;
	}

	public static WholeGenomeRecover0304 getWholeGenomeRecover() {

		if (wholeGenomeRecover == null) {
			wholeGenomeRecover = new WholeGenomeRecover0304();
		}
		return wholeGenomeRecover;
	}

	public static void quickValidateAllLeavesInOneCommand(Node4BasicNCov19 sarsCovMRCA, int numOfExp) throws Exception {

		// Validate the number of leaves

		if (numOfExp != EvolNodeUtil.getLeaves(sarsCovMRCA).size()) {
			throw new Exception("Size is not correct, please check!");
		}

		// Validate leaf states
		boolean ret = QuickUtil.quickValidateAllLeaves(sarsCovMRCA);
		if (!ret) {
			throw new Exception("validate error: some leaves not in accordance with real fasta file!");
		}

	}

	public static boolean quickValidateAllLeaves(Node4BasicNCov19 root) throws Exception {

		List<Node4BasicNCov19> leaves = EvolNodeUtil.getLeaves(root);
		List<String> leafNameStrings = new LinkedList<>();
		for (Node4BasicNCov19 node : leaves) {
			leafNameStrings.add(node.getAccessionNumber());
		}
		Map<String, OneLeafWithAllStates> finalLeafStatesMap2 = getFinalLeafStatesMapOfInterest(allLeafStatesFile,
				leafNameStrings);

		System.out.println("Final leaves states have been obtained from the states file.");
		MutableBoolean ret = new MutableBoolean(true);
		MutableInt totalValidateNumber = new MutableInt();

		WholeGenomeRecover0304 wholeGenomeRecover2 = getWholeGenomeRecover();

		List<StateAfterMutation> listTemp = new ArrayList<>();

		FinalNodeStatesConsumer consumer = new FinalNodeStatesConsumer() {
			@Override
			public void accept(Node4BasicNCov19 node, List<IMutation> cumulatedMutations,
					List<StateAfterMutation> states) {

				if (node.getChildCount() == 0) {

					String accessionNumber = node.getAccessionNumber();

//					if (Objects.equals("EPI_ISL_7579740", accessionNumber) || Objects.equals("EPI_ISL_10639890", accessionNumber)) {
//						System.out.println();
//					}
					OneLeafWithAllStates actlistOfStateAfterMutations = finalLeafStatesMap2.get(accessionNumber);

					Objects.requireNonNull(actlistOfStateAfterMutations,
							"Sorry, can not find " + accessionNumber + "State");
					List<StateAfterMutation> allStates = actlistOfStateAfterMutations.getAllStates();
					int countableFromOneBase = actlistOfStateAfterMutations.getCountableFromOneBase();
					int countableToOneBase = actlistOfStateAfterMutations.getCountableToOneBase();

					listTemp.clear();

					// 去除这些 countable之外的 stateAfterMutation 实例
					Iterator<StateAfterMutation> iterator1 = states.iterator();
					while (iterator1.hasNext()) {
						StateAfterMutation next = iterator1.next();
						if (next.getPosition() < countableFromOneBase || next.getPosition() > countableToOneBase) {

						} else {
							listTemp.add(next);
						}
					}

					boolean equals = StateAfterMutationOperator.compareTwoListOfStateAfterMutations(listTemp, allStates,
							wholeGenomeRecover2.getRefGenomeSequence());

					if (!equals) {
						System.err.println("Sorry, " + accessionNumber + " Not correct!");
						System.err.println("cumulatedMutations:" + MutationOperator.mutationList2FullString(cumulatedMutations));
						System.err.println("Error for two state list: First line is from states file, next is inferred from cumulated mutations.");
						System.err.println(allStates);
						System.err.println(listTemp);
						ret.setFalse();
					}

					totalValidateNumber.increment();
				}
			}

		};
		wholeGenomeRecover2.memorySaveIterateWholeTree2doSomeThing(root, consumer);
		System.out.println("Validate total number of " + totalValidateNumber.toString() + " leaves.");

		return ret.booleanValue();
	}

	static SequeceStateObtainer obtainer = new SequeceStateObtainer();

	public static Map<String, OneLeafWithAllStates> getFinalLeafStatesMapOfInterest(File leafStatesFile,
			List<String> seqsOfInterest) throws IOException {
		return obtainer.getFinalLeafStatesMapOfInterestWithReference(leafStatesFile, seqsOfInterest);
	}

	/**
	 * 作用: 输入叶子的最终状态，包括所有位置的: 原始的VCF文件
	 * 
	 * 再读入nwk格式编码的树文件。 nwk格式的文件，
	 * 
	 * 然后根据拓扑结构推断突变的构成。 输出:
	 */
	public static void runSankoffAlgo() {

	}
}
