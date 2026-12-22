package egps.module.ncov.calculator.likelihood;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashMap;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.tuple.Pair;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.analysis.treebuilder.Node4AppendTree;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.model.ncov19.VirusStrainsMetaInfoReader;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 这个类主要进行的是时间的推断。就是给定一棵树，叶子节点的时间是已知的。推断内节点的时间。
 * 
 * 注意:
 * 
 * 20220315: 这里一开始写的是带有置信区间的时间估计，后来有个需求是只要点估计就行。所以后面直接拆分成了两份代码。
 * 所以日后如果要重构的话就一定要先把两份代码合并。
 * 
 * 
 * 
 * 
 */
public class InternalNodeTimeEstimator {

	public static boolean DEBUG = false;

	protected final Function<Node4BasicNCov19, Node4Likelihood> generateNewRoot = root -> {
		Node4Likelihood newroot = new Node4Likelihood();
		newroot.setID(root.getID());
		newroot.setAge(root.getAge());

		newroot.setConfidenceIntervalDownwardOffset(root.getConfidenceIntervalDownwardOffset());
		newroot.setConfidenceIntervalUpwardOffset(root.getConfidenceIntervalUpwardOffset());
		newroot.setCountryCode(root.getCountryCode());
		newroot.setCountryName(root.getCountryName());

		newroot.setLocalDate(root.getLocalDate());
		newroot.setMutations(root.getMutations());
		newroot.setName(root.getName());

		newroot.setProvince(root.getProvince());
		newroot.setLength(root.getLength());
		newroot.setAccessionNumber(root.getAccessionNumber());
		newroot.setSexual(root.getSexual());

		newroot.setCgbIDFirst(root.getCgbIDFirst());
		newroot.setCgbIDLast(root.getCgbIDLast());

		newroot.setSize(root.getSize());
		return newroot;
	};

	protected Function<Node4BasicNCov19, Boolean> shouldOneNodeNotInitializeTabulatedMaxLogLikelihood = node -> {
		return node.getChildCount() == 0;
	};
	protected Function<Node4BasicNCov19, Boolean> shouldOneNodeTrackBack = node -> {
		return node.getChildCount() > 0;
	};

	protected LocalDate earlistConsideredDate;
	protected LocalDate mostRecentCollectionDate;
	protected int maxNumOfConsideredDays = -1;
	protected int MIN_BRANCH_LENGTH_INDAYS = 1;

	protected VirusStrainsMetaInfoReader virusStrainsMetaInfoReader;

	protected TabulatedLogLikelihood tabulatedLogL_GivenBranchLength = null;

	protected ProbabilityCalculator probabilityCalculator = new ProbabilityCalculator();

	protected Node4Likelihood sarsCov2MRCA;

	final protected double SIG_LEVEL = 0.95;
	final double LIKELIHOOD_OF_FIXED_LEAF_NODE = 1;

	protected double mutRatePerDayPerGenome;

	private double[] rootHPrimeValues;
	protected static Logger log = Logger.getLogger(InternalNodeTimeEstimator.class.getName());

	/**
	 * 
	 * @param earliestDate               向前追溯的最早日期，也就是TMRCA的可能的最早的值。
	 * @param mutRatePerDayPerGenome     平局整个基因组一条产生多少个突变。
	 * @param mostRecentCollectionDate   最晚的叶子节点的日期，如果设置得很大那么会消耗内存；只要得到叶子节点最晚的日期就行。
	 * @param virusStrainsMetaInfoReader 当叶子节点没有日期的时候，会从这里获取收集日期，如果调用者传入的叶子都有日期，可以传入null
	 * @return
	 */
	public static InternalNodeTimeEstimator getEstimatorInstance(LocalDate earliestDate, double mutRatePerDayPerGenome,
			LocalDate mostRecentCollectionDate, VirusStrainsMetaInfoReader virusStrainsMetaInfoReader) {

		InternalNodeTimeEstimator ret = new InternalNodeTimeEstimator(earliestDate);
		ret.initializeLogLikelihoodValues(mutRatePerDayPerGenome, mostRecentCollectionDate);
		ret.setVirusStrainsMetaInfoReader(virusStrainsMetaInfoReader);

		ret.mutRatePerDayPerGenome = mutRatePerDayPerGenome;
		return ret;

	}

	public static InternalNodeTimeEstimatorMultiThreads getMultiThreadsEstimatorInstance(LocalDate earliestDate,
			double mutRatePerDayPerGenome, LocalDate mostRecentCollectionDate,
			VirusStrainsMetaInfoReader virusStrainsMetaInfoReader) {

		InternalNodeTimeEstimatorMultiThreads ret = new InternalNodeTimeEstimatorMultiThreads(earliestDate);
		ret.initializeLogLikelihoodValues(mutRatePerDayPerGenome, mostRecentCollectionDate);
		ret.setVirusStrainsMetaInfoReader(virusStrainsMetaInfoReader);

		ret.mutRatePerDayPerGenome = mutRatePerDayPerGenome;
		return ret;
	}

	public static InternalNodeTimeEstimatorMultiThreads2 getMultiThreadsEstimatorInstance2(LocalDate earliestDate,
			double mutRatePerDayPerGenome, LocalDate mostRecentCollectionDate,
			VirusStrainsMetaInfoReader virusStrainsMetaInfoReader) {

		InternalNodeTimeEstimatorMultiThreads2 ret = new InternalNodeTimeEstimatorMultiThreads2(earliestDate);
		ret.initializeLogLikelihoodValues(mutRatePerDayPerGenome, mostRecentCollectionDate);
		ret.setVirusStrainsMetaInfoReader(virusStrainsMetaInfoReader);

		ret.mutRatePerDayPerGenome = mutRatePerDayPerGenome;
		return ret;
	}

	public static FastestRoughInternalNodeTimeEstimator getFakeEstimatorInstance(LocalDate earliestDate,
			LocalDate mostRecentCollectionDate, VirusStrainsMetaInfoReader virusStrainsMetaInfoReader) {
		FastestRoughInternalNodeTimeEstimator instance = new FastestRoughInternalNodeTimeEstimator(earliestDate);

		final int size = 100;

		final int daysOfOneMutationCount = 7;
		instance.bestBranchLengthByDaysAccordingToTheMutationCount = new int[size];

		instance.bestBranchLengthByDaysAccordingToTheMutationCount[0] = 1;
		for (int i = 1; i < size; i++) {
			instance.bestBranchLengthByDaysAccordingToTheMutationCount[i] = daysOfOneMutationCount * i;
		}

		instance.setVirusStrainsMetaInfoReader(virusStrainsMetaInfoReader);
		instance.setMostRecentCollectionDate(mostRecentCollectionDate);

		return instance;
	}

	protected InternalNodeTimeEstimator(LocalDate earliestDate) {
		earlistConsideredDate = earliestDate;

	}

	protected void initializeLogLikelihoodValues(double mutRatePerDayPerGenome, LocalDate mostRecentCollectionDate) {
		maxNumOfConsideredDays = (int) ChronoUnit.DAYS.between(earlistConsideredDate, mostRecentCollectionDate);
		// 生成给定突变时，不同枝长（时间）的似然值表格 (取了log)
		tabulatedLogL_GivenBranchLength = new TabulatedLogLikelihood(maxNumOfConsideredDays, mutRatePerDayPerGenome);
		this.mostRecentCollectionDate = mostRecentCollectionDate;
	}

	protected void setMostRecentCollectionDate(LocalDate mostRecentCollectionDate) {
		this.mostRecentCollectionDate = mostRecentCollectionDate;
	}

	protected void setVirusStrainsMetaInfoReader(VirusStrainsMetaInfoReader virusStrainsMetaInfoReader) {
		this.virusStrainsMetaInfoReader = virusStrainsMetaInfoReader;
	}

	public synchronized Node4Likelihood inferTime4LocalClade(Node4BasicNCov19 root, int neddedDepth) {
		Node4Likelihood newRoot = iterateInitializeTree(root, neddedDepth);

		if (DEBUG) {

			EvolNodeUtil.displayNodesWithoutGuiByTable(root, neddedDepth + 1, node -> {
				LocalDate date = node.getLocalDate();
				if (date == null) {
					return " ... No Date ... ";
				} else {
					return date.toString();
				}
			});
		}

		onlyCalculateLikelihoodOfRootAndResolveDate(newRoot, Optional.of(root.getLocalDate()));

		if (DEBUG) {
			EvolNodeUtil.displayNodesWithoutGuiByTable(newRoot, neddedDepth + 1, node -> {
				LocalDate date = node.getLocalDate();
				if (date == null) {
					return " ... No Date ... ";
				} else {
					return date.toString();
				}
			});
		}

		return newRoot;
	}

	/**
	 * 
	 * 从TreeAppenderDefaultImp类移过来了，用于局部时间推断的方法。
	 * 
	 * @title inferLocalDate4node
	 * @createdDate 2023-10-31 13:35
	 * @lastModifiedDate 2023-10-31 13:35
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return void
	 */
	public void inferLocalDate4node(Node4AppendTree node) {
		int neededDepth = 1;
		Node4BasicNCov19 topNode2InferTime = node;
		while (topNode2InferTime.getParent() != null) {
			topNode2InferTime = (Node4BasicNCov19) topNode2InferTime.getParent();
			neededDepth++;

			boolean ifConditionMeet = true;
			List<Node4BasicNCov19> leaves = EvolNodeUtil.getLeavesAccording2depth(topNode2InferTime, neededDepth);
			for (Node4BasicNCov19 leaf : leaves) {
				int extensionRelationship = EvolNodeUtil.isExtensionRelationship(topNode2InferTime, leaf);
				int diff = (int) ChronoUnit.DAYS.between(topNode2InferTime.getLocalDate(), leaf.getLocalDate());
				if (diff < extensionRelationship) {
					ifConditionMeet = false;
					break;
				}
			}
			if (ifConditionMeet) {
				break;
			}
		}
		// Assign values 那边要去掉。
		// 时间推断
		// yjn注：这个inferedDate节点是推断时间时new的Node4Likelihood，所以后面要把他推断处理的时间赋值给最初的topNode2InferTime
		Node4BasicNCov19 inferedDate = inferTime4LocalClade(topNode2InferTime, neededDepth);
		// 这里不能用下面这个New way，因为它会造成内节点的时间比子节点晚
		Map<Integer, LocalDate> dateMap = new HashMap<>();
		EvolNodeUtil.iterateByLevelTraverse(inferedDate, tnode -> {
			dateMap.put(tnode.getID(), tnode.getLocalDate());
		});
		EvolNodeUtil.recursiveIterateTreeIF(topNode2InferTime, tnode -> {
			int id = tnode.getID();
			LocalDate date = dateMap.get(id);
			if (date != null) {
				tnode.setLocalDate(date);
			}
		});

		// new Way to set date, only set the date for needed node.
//		EvolNodeUtil.iterateByLevelTraverse(inferedDate, tnode -> {
//			if (tnode.getID() == node.getID()) {
//				node.setLocalDate(tnode.getLocalDate());
//			}
//		});
		// ========================================
	}

	private Node4Likelihood iterateInitializeTree(Node4BasicNCov19 node, int depth) {
		int childCount = node.getChildCount();

		if (childCount == 0 || depth == 0) {
			return generateNewRoot.apply(node);
		}

		Node4Likelihood apply = generateNewRoot.apply(node);
		for (int i = 0; i < childCount; i++) {
			Node4BasicNCov19 child = EvolNodeUtil.getChildrenAt(node, i);
			int newDepth = depth - 1;
			Node4Likelihood newChild = iterateInitializeTree(child, newDepth);
			apply.addChild(newChild);
		}
		return apply;
	}

	public Node4Likelihood calculateLikelihood(Node4Likelihood root) {
		return calculateLikelihood(root, Optional.empty());
	}

	public Node4Likelihood onlyCalculateLikelihoodOfRootAndResolveDate(Node4Likelihood root) {
		return onlyCalculateLikelihoodOfRootAndResolveDate(root, Optional.empty());
	}

	/**
	 * 
	 * 时间推断的方法，需要传入一个root和突变速率
	 * 
	 * @title calculateLikelihood
	 * @createdDate
	 * @lastModifiedDate 2021-05-31 19:13
	 * @author ydl
	 * @annotate yjn
	 * @since 1.7
	 * 
	 * @param root
	 * @param mutRatePerDayPerGenome
	 * @return
	 * @return Node4Likelihood
	 */
	public Node4Likelihood calculateLikelihood(Node4Likelihood root, Optional<LocalDate> fixedRootDateC) {
//		log.trace("Start to check infor file ...");

		// 时间推断前的准备工作，一些变量的初始化
		prepareData4computation(root, fixedRootDateC);

//		log.debug(
//				"The earliest considered date is {}; while the most recent collection date is {}; the max number of considered days is {} .",
//				earlistConsideredDate.toString(), mostRecentCollectionDate.toString(), maxNumOfConsideredDays);

		// int maxNumberOfMutsPerBranch =
		// MutationOperator.getMaxNumberOfMutsPerBranch(sarsCov2MRCA);
//		log.trace(
//				"Initialize b_{n} maxNumberOfMutsPerBranch is {} mutRatePerDayPerGenome is {} ... it may take few minutes ...",
//				maxNumOfConsideredDays, mutRatePerDayPerGenome);

//		log.trace("Start to infer the node time ...");
		// ================= core function here===========================
		// 后续遍历，初始化似然值
		initialTabulatedMaxLogLikelihood(sarsCov2MRCA);
		// 前序遍历，推断时间
		setEstimatedDate(sarsCov2MRCA, fixedRootDateC);
		// =================core function here===========================
//		log.trace("Finished infering the node time.");

		if (!fixedRootDateC.isPresent()) {
//			double mutRatePerSitePerYear = convertMutRatePerSitePerYear(mutRatePerDayPerGenome);
//			log.info("Recorded: mutRatePerSitePerYear = {} mutRatePerDayPerGenome = {}", mutRatePerSitePerYear,
//					mutRatePerDayPerGenome);
		}
//		log.debug("Root dayIndex = {} date = {}", sarsCov2MRCA.getDayIndex(), sarsCov2MRCA.getLocalDate());

		return root;
	}

	public static double convertMutRatePerSitePerYear(double mutRatePerDayPerGenome) {
		double consideredLength = NeededResource4SARSCov2.analysisEndPos - NeededResource4SARSCov2.analysisStartPos + 1;
		double mutRatePerSitePerYear = mutRatePerDayPerGenome / consideredLength * 365.0;

		return mutRatePerSitePerYear;
	}

	public static double convertMutRatePerDayPerGenome(double mutRatePerSitePerYear) {
		double consideredLength = NeededResource4SARSCov2.analysisEndPos - NeededResource4SARSCov2.analysisStartPos + 1;
		double ret = mutRatePerSitePerYear * consideredLength / 365.0;

		return ret;
	}

	/**
	 * 
	 * 获取不带外群的真正的根，即MRCA
	 * 
	 * @title acquireSarsCov2MRCA
	 * @createdDate
	 * @lastModifiedDate 2021-05-31 18:54
	 * @author
	 * @since 1.7
	 * 
	 * @param oriRoot
	 * @return void
	 */
	protected void acquireSarsCov2MRCA(Node4Likelihood oriRoot) {
		// 如果已经传入一个内节点，那么就应该直接返回
		if (oriRoot.getLocalDate() != null) {
			throw new InputMismatchException("This is already not the root, because the date is not null!");
		}

		Node4Likelihood firstChild = (Node4Likelihood) oriRoot.getFirstChild();
		Node4Likelihood lastChild = (Node4Likelihood) oriRoot.getLastChild();

		boolean whetherFirstChildHasOutgroup = false;
		// Judge if first child of root has two children, and two children is outgroup.
		EvolNode candidateOutgroup = firstChild.getFirstChild();
		if (candidateOutgroup != null && ifMeetOutgroupPrefix(candidateOutgroup.getName())) {
			if (firstChild.getLastChild() != null && ifMeetOutgroupPrefix(firstChild.getLastChild().getName())) {
				whetherFirstChildHasOutgroup = true;
			} else {
				String s = "The root node should only have two children, and one of them has two outgroups!";
				throw new IllegalArgumentException(s);
			}
		}

		if (whetherFirstChildHasOutgroup) {
			sarsCov2MRCA = (Node4Likelihood) lastChild;
		} else {
			sarsCov2MRCA = (Node4Likelihood) firstChild;
		}

	}

	protected boolean ifMeetOutgroupPrefix(String name) {
		return OutgroupOperator.ifMeetOutgroupPrefix(name);
	}

	/**
	 * Also assign the day index property. 初始化每个叶子的dayIndex属性同时也会检查info文件中该节点的信息
	 * 
	 * @param root
	 * @param b
	 */
	protected void checkTheCompletenessOfInforFile(Node4Likelihood root, boolean localInferTime) {
		List<Node4Likelihood> leaves = EvolNodeUtil.getLeaves(root);

//		log.debug("Now checkTheCompletenessOfInforFile(), there are {} leaves .", leaves.size());

		for (Node4Likelihood node : leaves) {
			LocalDate collectionDate = null;
			if (localInferTime) {
				collectionDate = node.getLocalDate();
			} else {
				if (node.getLocalDate() == null) {
					/**
					 * 如果没有这个日期，那么就从 infor文件里面去查找一下。
					 */
					String accessionNumber = node.getAccessionNumber();
					VirusStrain virusStrain = virusStrainsMetaInfoReader.getVirusStrain(accessionNumber);
					if (virusStrain == null) {
						if (!ifMeetOutgroupPrefix(accessionNumber)) {
							throw new IllegalAccessError(
									"The sequence: " + accessionNumber + " Not exised in the infor file.");
							// 早期的一些数据，我们在info文件里面删除了，如果硬要启动，那么就直接删除这个点。进行真实数据运行时需要去掉或添加输出提示
//						log.warn("Caution: this is force to launch the programe ...");
//						Temp_NodeUtil.deleteOneNode(node);
//						continue;
						}
					}
					collectionDate = virusStrain.getCollectionDate();
				} else {
					collectionDate = node.getLocalDate();
				}

			}
			LocalDate localDate = collectionDate;
			long dayIndex = ChronoUnit.DAYS.between(localDate, mostRecentCollectionDate);
			node.setDayIndex((int) dayIndex);
		}
	}

	public Node4Likelihood calculateLikelihood(Node4BasicNCov19 root) {
		Node4Likelihood newRoot = convertBasicNode2likelihoodNode(root);
		return calculateLikelihood(newRoot);
	}

	public Node4Likelihood calculateLikelihood(Node4BasicNCov19 root, Optional<LocalDate> fixedRootDateC) {
		Node4Likelihood newRoot = convertBasicNode2likelihoodNode(root);
		return calculateLikelihood(newRoot, fixedRootDateC);
	}

	public Node4Likelihood onlyCalculateLikelihoodOfRootAndResolveDate(Node4BasicNCov19 root,
			Optional<LocalDate> fixedRootDateC) {
		Node4Likelihood newRoot = convertBasicNode2likelihoodNode(root);
		return onlyCalculateLikelihoodOfRootAndResolveDate(newRoot, fixedRootDateC);
	}

	public Node4Likelihood onlyCalculateLikelihoodOfRootAndResolveDate(Node4BasicNCov19 root) {
		Node4Likelihood newRoot = convertBasicNode2likelihoodNode(root);
		return onlyCalculateLikelihoodOfRootAndResolveDate(newRoot);
	}

	protected Node4Likelihood convertBasicNode2likelihoodNode(Node4BasicNCov19 node) {

		Node4Likelihood convertNode = EvolNodeUtil.convertNode(node, generateNewRoot);

		return convertNode;
	}

	protected void prepareData4computation(Node4Likelihood root, Optional<LocalDate> fixedRootDateC) {
		if (fixedRootDateC.isPresent()) {
			sarsCov2MRCA = root;
			// initializeDateProperties(true);
			checkTheCompletenessOfInforFile(sarsCov2MRCA, true);
		} else {
			/**
			 * 下面为一些进行时间推断前需要的准备工作，包括一些变量的初始化，这些顺序不能颠倒
			 */
			acquireSarsCov2MRCA(root);
			// initializeDateProperties(false);
			checkTheCompletenessOfInforFile(sarsCov2MRCA, false);
			// IOEncapsulator.initializeCGBIDs(root);
		}
		EvolNodeUtil.initializeSize(root);

//		List<IMutation4Rec> mutations = sarsCov2MRCA.getMutations();
//		if (!mutations.isEmpty()) {
//			log.warn("The MRCA of Sars-Cov-2 is not empty, please check your data, now we remove all mutations.");
//		}

		// 同时还利用DoubleVariable这个临时变量存储节点初始化的dayIndex
		EvolNodeUtil.recursiveIterateTreeLF(sarsCov2MRCA, node -> {
			int childCount = node.getChildCount();
			if (childCount > 0) {
				int eariestDayIndex = 0;
				for (int i = 0; i < childCount; i++) {
					Node4Likelihood child = EvolNodeUtil.getChildrenAt(node, i);

					int currentDayIndex = 0;
					if (child.getChildCount() == 0) {
						currentDayIndex = child.getDayIndex();
					} else {
						currentDayIndex = (int) child.getDoubleVariable();
					}
					if (currentDayIndex > eariestDayIndex) {
						eariestDayIndex = currentDayIndex;
					}
				}
				node.setDoubleVariable(eariestDayIndex + MIN_BRANCH_LENGTH_INDAYS);
			} else {
				// This is leaf
				node.setDoubleVariable(node.getDayIndex());
			}
		});
	}

//	/**
//	 * <pre>
//	 * 初始化一些二和时间相关的变量
//	 * 获取距离现在时间最近的叶子的日期：mostRecentCollectionDate
//	 * 获取时间估计时要考虑的时间分段的长度：maxNumOfConsideredDays
//	 * EARLIEST_CONSIDERED_DATE是人工设定的一个较早的时间，要确保早于MRCA
//	 * </pre>
//	 * 
//	 * @title initializeDateProperties
//	 * @createdDate
//	 * @lastModifiedDate 2021-05-31 18:56
//	 * @author
//	 * @param b
//	 * @since 1.7
//	 * 
//	 * @return void
//	 */
//	private void initializeDateProperties(boolean shouldInitializeEarlistConsideredDate) {
//		// 不能用下面注释的这个方法。。。。，
//		// 因为info文件里的样本数可能多于现在实际在估计的树中的样本树，这样会拉长时间分段
//		// mostRecentCollectionDate =
//		// virusStrainsMetaInfoReader.getMostRecentCollectionLocalDate();
//		List<Node4Likelihood> leaves = EvolNodeUtil.getLeaves(sarsCov2MRCA);
//		Iterator<Node4Likelihood> iterator = leaves.iterator();
//		LocalDate latestDate = iterator.next().getLocalDate();
//		while (iterator.hasNext()) {
//			Node4Likelihood node = iterator.next();
//			if (node.getLocalDate().isAfter(latestDate)) {
//				latestDate = node.getLocalDate();
//			}
//
//		}
//		mostRecentCollectionDate = latestDate;
//
//		if (shouldInitializeEarlistConsideredDate) {
//			earlistConsideredDate = sarsCov2MRCA.getLocalDate();
//			earlistConsideredDate = earlistConsideredDate.minusDays(100);
//		}
//
//	}

	int getMaxNumOfConsideredDays() {
		return maxNumOfConsideredDays;
	}

	protected void setEstimatedDate(Node4Likelihood root, Optional<LocalDate> fixedRootDateC) {

		double[] logHValues = root.logHValue4computaiton;

		// 获取使似然值最大的差值index
		int maxIndex = 0;
		int bestDayIndex = 0;

		int rootPossibleStartIndex = (int) root.getDoubleVariable();
		// 实际的dayIndex
		if (fixedRootDateC.isPresent()) {
			LocalDate localDate = fixedRootDateC.get();
			long dayIndex = ChronoUnit.DAYS.between(localDate, mostRecentCollectionDate);
			bestDayIndex = (int) dayIndex;
			maxIndex = bestDayIndex - rootPossibleStartIndex;
			if (maxIndex < 0) {
				maxIndex = 0;
//				log.debug(
//						"The fiexd date to mostRecentCollectionDate is {}, rootPossibleStartIndex is {}. We need to assign bestDayIndex to rootPossibleStartIndex",
//						bestDayIndex, rootPossibleStartIndex);
			}
//			log.debug(
//					"======================================Tracing back With fixed root date=============== \n bestDayIndex {} , maxIndex {} .",
//					bestDayIndex, maxIndex);
		} else {
			maxIndex = getMaxIndex(logHValues);
			bestDayIndex = rootPossibleStartIndex + maxIndex;
//			log.debug(
//					"================================================Tracing back ========================= \n This max log likelihood is {} .",
//					logHValues[maxIndex]);
		}

		root.setDayIndex(bestDayIndex);
		root.setLocalDate(getDateAccording2dayIndex(bestDayIndex));

		// 计算Pr(t),equation4，这里返回的不是log的了
		double[] probalities = probabilityCalculator.calculatNormalizedProbalities4logValues(rootHPrimeValues);

		// 计算root的置信区间
		Pair<Integer, Integer> confidentInterval = probabilityCalculator.getConfidentInterval(probalities, maxIndex);
		if (confidentInterval.getLeft() < 0) {
//			log.debug(" The confident interval not perfect ");
			confidentInterval = Pair.of(0, confidentInterval.getRight());
		}
//		log.debug("The example logH values {}", getExampleArrayString(logHValues, maxIndex));
//		log.debug("The example logHPrime values {}", getChosenElementString(rootHPrimeValues, confidentInterval));

		if (logHValues.length != probalities.length) {
			throw new InternalError("Please tell developers.");
		}

		root.setConfidenceIntervalUpwardOffset(confidentInterval.getRight() - maxIndex);
		root.setConfidenceIntervalDownwardOffset(maxIndex - confidentInterval.getLeft());

//		if (!fixedRootDateC.isPresent()) {
//			log.info(
//					"The max index of logHValues is {} , while max index of logHPrimeValues is {}, leftConfBound {} rightConfBound {} .",
//					maxIndex, getMaxIndex(probalities), confidentInterval.getLeft() + rootPossibleStartIndex,
//					confidentInterval.getRight() + rootPossibleStartIndex);
//			log.info("The max log likelihood is {} . root date is {}.", logHValues[maxIndex], root.getLocalDate());
//			log.info("!!!!!!!!!!!!!!!!!!!!! The range is {}, up length: {} ; down length {}",
//					confidentInterval.getRight() - confidentInterval.getLeft(),
//					root.getConfidenceIntervalUpwardOffset(), root.getConfidenceIntervalDownwardOffset());
//		} else {
//			log.debug("Root date is {}", root.getLocalDate());
//		}

		int length = probalities.length;
		double[] logProbabilities = new double[length];
		for (int i = 0; i < length; i++) {
			logProbabilities[i] = Math.log(probalities[i]);
		}
		root.logCValueAndPp4computation = logProbabilities;

		// 下面的赋值为null，第一个先不删除
		// root.logHValue4computaiton = null;
		root.logCPrimeValue4computation = null;
		root.maxCValueCorrespondingTau = null;

		/**
		 * 这里要注意：每次回溯的时候，对于currentNode来说， 除了root, 设置的是它的child的dayIndex。 只有root是获取最大
		 * logHValue4computaiton 的下标而得到的。
		 * 
		 * 所以在下面 trackBack函数中，对于每个currentNode来说这个这个 dayIndex可以说是已经得到了。
		 */

		/*
		 * int earlyDateIndex = bestDayIndex + root.getConfidenceIntervalUpwardOffset();
		 * int laterDayIndex = bestDayIndex -
		 * root.getConfidenceIntervalDownwardOffset();
		 * log.info("The range of dayIndex = {} - {}", earlyDateIndex, laterDayIndex);
		 * log.info("The range of estimated date = {} - {}",
		 * HUMAN_DATA_FORMAT.format(getDateAccording2dayIndex(earlyDateIndex)),
		 * HUMAN_DATA_FORMAT.format(getDateAccording2dayIndex(laterDayIndex)));
		 */
		// 前序遍历的回溯，推断每个内节点的时间
		trackBack(root);
	}

	LocalDate getDateAccording2dayIndex(int dayIndex) {
		LocalDate minusDays = mostRecentCollectionDate.minusDays(dayIndex);
		return minusDays;
	}

	/**
	 * 
	 * @param startIndex: inclusive
	 * @param endIndex:   exclusive
	 * @param values
	 * @return the max value index.
	 */
	protected int getMaxIndex(double[] values) {
		double max = -Double.MAX_VALUE;
		int maxIndex = -1;

		int size = values.length;
		for (int i = 0; i < size; i++) {
			double value = values[i];
			if (max < value) {
				max = value;
				maxIndex = i;
			}
		}

		return maxIndex;
	}

	protected void trackBack(Node4Likelihood node) {
		if (!shouldOneNodeTrackBack.apply(node)) {
			// 当不需要回溯的时候不用再递归了。
			// 因为不一定叶子才不再需要递归
			// 在多线程推断时，internalNodes2concurrence列表中的节点在第一遍时不推断，第二遍时多线程推断
			return;
		}
		int childCount = node.getChildCount();
		/**
		 * YDL: 这里就是对前序遍历的处理方式了： 我们没有像老板那样，node == root_mrca这种
		 * 而是当前节点就去处理它的child，这样当前的node就变成了parent。 这样做有个好处，代码比较简洁
		 */

//		log.trace("This is node {} , start to infer confident interval.", node.getID());
		int parentDayIndex = node.getDayIndex();
		double[] parentProbabilities = node.logCValueAndPp4computation;
		int parentPossibleDayStartIndex = (int) node.getDoubleVariable();
		for (int i = 0; i < childCount; i++) {// 开始根据已知时间的parent，推断子节点的时间
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			if (childrenAt.getChildCount() > 0) {
				// 如果是叶子就不用管，内节点才需要推断时间
				int possibleDayStartIndex = (int) childrenAt.getDoubleVariable();
				// 获取bn
				double[] logLikelihoodAccording2ObsMuts = tabulatedLogL_GivenBranchLength
						.getLogLikelihood(childrenAt.getMutations().size());

				// 存储的是在给定tp的情况下，能对应最大的CValue的tau值(时间枝长)，index为tp(但这里做了内存缩减，所以index其实是减了一个possibleDayStartIndex)
				int[] maxCValueCorrespondingTau = childrenAt.maxCValueCorrespondingTau;

				int indexOfMaxCValueCorrespondingTau = parentDayIndex - possibleDayStartIndex;

				int branchLength = maxCValueCorrespondingTau[indexOfMaxCValueCorrespondingTau];
				// 确定了当前节点的点估计时间
				childrenAt.setDayIndex(parentDayIndex - branchLength);

				// 下面开始置信区间的计算，Euqation5
				int length = maxCValueCorrespondingTau.length;
				double[] logProbabilities = new double[length];
				double[] logHValue4computaiton = childrenAt.logHValue4computaiton;
				double[] logCPrimeValue4computation = childrenAt.logCPrimeValue4computation;

				// 这个循环获得了没有normalize前的每个t对应的P
				for (int candidateDayIndex = maxNumOfConsideredDays; candidateDayIndex >= possibleDayStartIndex; candidateDayIndex--) {
					// t的index,candidateDayIndex是实际的t
					int index = candidateDayIndex - possibleDayStartIndex;

					// log.trace("This is candidateDayIndex {} . ", candidateDayIndex);
					// 先加入Hn
					double logOnePositionProb = logHValue4computaiton[index];

					// 这里和之前的后续遍历不一样
					int tempLength = maxNumOfConsideredDays - candidateDayIndex;

					if (tempLength == 0) {
						logProbabilities[index] = Double.NEGATIVE_INFINITY;
						continue;
					}
					double[] onePositionCPrimeValueTemp = new double[tempLength];
					int tau = 1;
					// tau + candidateDayIndex=tp
					while (tau + candidateDayIndex <= maxNumOfConsideredDays) {
						int indexOfParentPp = candidateDayIndex + tau - parentPossibleDayStartIndex;

						if (indexOfParentPp < 0) {
							// 这属于 t + tau 到达叾parent的初始位置，那么添加项的初始值应该为0
							onePositionCPrimeValueTemp[tau - MIN_BRANCH_LENGTH_INDAYS] = Double.NEGATIVE_INFINITY;
						} else {
							double logParentTempPp = parentProbabilities[indexOfParentPp];
							double cPrimeDivider = logCPrimeValue4computation[index + tau];
							// ele就是Equation5后面求和的东西，当然取了Log
							double ele = logLikelihoodAccording2ObsMuts[tau] + logParentTempPp - cPrimeDivider;
							onePositionCPrimeValueTemp[tau - MIN_BRANCH_LENGTH_INDAYS] = ele;

						}

						tau++;
					}

					logOnePositionProb += probabilityCalculator.getLogSumOfLogLikelihood(onePositionCPrimeValueTemp);

					logProbabilities[index] = logOnePositionProb;

				}

				// normalize Pn(t)
				double[] normalizedProb = probabilityCalculator
						.calculatNormalizedProbalities4logValues(logProbabilities);
				// 根据Pn(t)算置信区间
				Pair<Integer, Integer> confidentInterval = probabilityCalculator.getConfidentInterval(normalizedProb,
						branchLength);
				if (confidentInterval.getLeft() < 0) {
					confidentInterval = Pair.of(0, confidentInterval.getValue());
//					log.debug("The confident interval is wired.");
//					log.debug("normalized pro.");
//					log.debug(Arrays.toString(normalizedProb));
//					log.debug("logProbabilities");
//					log.debug(Arrays.toString(logProbabilities));
//					log.debug("log C prime");
//					log.debug(Arrays.toString(logCPrimeValue4computation));
				}

//					EmpiricalDistribution empiricalDistribution = new EmpiricalDistribution(10);
//					empiricalDistribution.load(normalizedProb);
//					
//					List<SummaryStatistics> binStats = empiricalDistribution.getBinStats();
//					
//					StringJoiner stringJoiner = new StringJoiner("\t");
//					double sum = 0;
//					for (SummaryStatistics summaryStatistics : binStats) {
//						stringJoiner.add(String.valueOf(summaryStatistics.getSum()));
//						sum += summaryStatistics.getSum();
//					}
//					System.out.println(stringJoiner);
//					System.out.println("Sum = " + sum);

				int childSuitableDayIndex = childrenAt.getDayIndex();
//				log.debug(
//						"This is {} , assign date for {}. The best tau(branch length) is {}, node dayIndex is {} , child dayIndex is {}",
//						node.getID(), childrenAt.getID(), branchLength, parentDayIndex, childSuitableDayIndex);
				childrenAt.setLocalDate(getDateAccording2dayIndex(childSuitableDayIndex));

//				log.debug("The max day index of defined previous is  {} , while the maximun probalities index is {}",
//						branchLength, getMaxIndex(normalizedProb));

				childrenAt.setConfidenceIntervalUpwardOffset(confidentInterval.getRight() - branchLength);
				childrenAt.setConfidenceIntervalDownwardOffset(branchLength - confidentInterval.getLeft());
//				log.debug("!!!!!!!!!!!!!!!!!!!!! The range is {} ; and up {} , down {}",
//						confidentInterval.getRight() - confidentInterval.getLeft(),
//						childrenAt.getConfidenceIntervalUpwardOffset(),
//						childrenAt.getConfidenceIntervalDownwardOffset());

//				log.debug("The example logH values {}", getExampleArrayString(logHValue4computaiton, branchLength));
//				log.debug("The example logCPrime values {}", getChosenElementString(logCPrimeValue4computation, confidentInterval));

//				当然你也可以节省内存，但是有时候我们要测试，就不方便。而且这个降低内存效果不好。
				childrenAt.maxCValueCorrespondingTau = null;
				childrenAt.logHValue4computaiton = null;
				childrenAt.logCPrimeValue4computation = null;
				// 赋值当前节点的Pp,后面推断其子节点的置信区间时要用
				childrenAt.logCValueAndPp4computation = logProbabilities;
			}

		}

//			for (int i = 0; i < childCount; i++) {
//				Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
//				// 算完之后可以赋值为null
//				childrenAt.maxCValueCorrespondingTau = null;
//				childrenAt.logHValue4computaiton = null;
//				childrenAt.logCPrimeValue4computation = null;
//			}

		for (int i = 0; i < childCount; i++) {
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			trackBack(childrenAt);
		}
	}

	public double[] getLogLiklihoodAccordingToObsNumberOfMuts(int obsNumOfMuts) {
		return tabulatedLogL_GivenBranchLength.getLogLikelihood(obsNumOfMuts);
	}

	/**
	 * 
	 * 后序遍历，计算Hn,Cn,Cn',tau
	 * 
	 * @title initialTabulatedMaxLogLikelihood
	 * @createdDate
	 * @lastModifiedDate 2021-05-31 19:21
	 * @author
	 * @since 1.7
	 * 
	 * @param node
	 * @return void
	 */
	protected void initialTabulatedMaxLogLikelihood(Node4Likelihood node) {

		// 跳过不需要初始化的（叶子，collapsed node）和已经初始化过的，多线程时internalNodes2concurrence列表里的。
		if (shouldOneNodeNotInitializeTabulatedMaxLogLikelihood.apply(node)) {
			// This is the terminal node: 1) indeed, it is a leaf. 2) the node is collapse.
			// 3) the node is decide for concurrence.
//			log.trace("This is nodeID {}, date index is {} ", node.getID(), node.getDayIndex());
			return;
		}

		// log.trace("This is node {}" , node.getID());
		int childCount = node.getChildCount();

		for (int i = 0; i < childCount; i++) {
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			initialTabulatedMaxLogLikelihood(childrenAt);
		}

		// including indels
		int obsNumOfMuts = MutationOperator.getMutationsCountWithoutAmbiguousBase(node.getMutations());

		// This is the Bn value
		// 传入实际观察到的这枝上的突变数，获得已经转换后的枝长（时间）的分布的似然值（取了Log），就是Bn
		double[] logLikelihoodAccording2ObsMuts = tabulatedLogL_GivenBranchLength.getLogLikelihood(obsNumOfMuts);

		// internal node
		// 开始内节点的Hn,Cn,Cn',tau的计算

		int possibleDayStartIndex = (int) node.getDoubleVariable();
//		log.trace("This is nodeID {}, possibleDayStartIndex is {} ", node.getID(), possibleDayStartIndex);
		int arrayLength = maxNumOfConsideredDays - possibleDayStartIndex + 1;
		int[] maxCValueCorrespondingTau = new int[arrayLength];
		double[] logHValue = new double[arrayLength];
		double[] logHPrimeValue = new double[arrayLength];
		// ============ 计算 H_{n}(t|C_{n})==================
		// 从接近root的地方开始。计算位于每一个可能的t时的Hn,Cn
		// candidateDayIndex就是t
		for (int candidateDayIndex = maxNumOfConsideredDays; candidateDayIndex >= possibleDayStartIndex; candidateDayIndex--) {

			double onePositionHValue = 0;
			double onePositionHPrimeValue = 0;
			// index是比预设的最小的可能开始的index多的天数, index是t对应的index
			int index = candidateDayIndex - possibleDayStartIndex;

			// 遍历每个子节点，计算Hn和Hn'
			for (int j = 0; j < childCount; j++) {
				Node4Likelihood child = EvolNodeUtil.getChildrenAt(node, j);
				int indexOfChild = 0;
				// 得到子节点的C_n ,也就是c value
				double[] childCValue = null;
				double[] childCPrimeValue = null;
				if (child.getChildCount() == 0) {
					// 如果子节点是叶子，CValue可以直接算
					childCValue = getLeaveCValue(child);
					childCPrimeValue = childCValue;
					// 要转换成子节点的index
					indexOfChild = candidateDayIndex - child.getDayIndex();
				} else {// 子节点是内节点
					childCValue = child.logCValueAndPp4computation;
					childCPrimeValue = child.logCPrimeValue4computation;
					indexOfChild = candidateDayIndex - (int) child.getDoubleVariable();
				}

				// Hn=Cn的累乘，取了Log后这里就是累加
				onePositionHValue += childCValue[indexOfChild];
				// Hn’一样，只是把Cn换成Cn'
				onePositionHPrimeValue += childCPrimeValue[indexOfChild];

			}

			logHPrimeValue[index] = onePositionHPrimeValue;
			logHValue[index] = onePositionHValue;
		}

//			========================计算Hn结束=========================

		for (int j = 0; j < childCount; j++) {
			Node4Likelihood child = EvolNodeUtil.getChildrenAt(node, j);
			if (child.getChildCount() > 0) {
				// 一旦这个C Value计算完之后，就不需要了。需要将其赋空，因为后面存贮Pp用的也是这个变量。这样可以节省内存占用。
				child.logCValueAndPp4computation = null;
			}
		}

		// 这个要给root用
		if (node == sarsCov2MRCA) {
			rootHPrimeValues = logHPrimeValue;
		}

		// ===============================开始算Cn,Cn'=====================================
		double[] logCValue = new double[arrayLength];
		double[] logCPrimeValue = new double[arrayLength];
		// 下面还是的需要计算最大值
		/**
		 * 这里要特别地注意，见草稿纸，这里计算的值是为将来的parent服务的。 candidateDayIndex 的话parent会用
		 */
		// 对于index为0的情况，这个log值应该是负无穷才对(似然值极小)
		logCPrimeValue[0] = Double.NEGATIVE_INFINITY;
		logCValue[0] = Double.NEGATIVE_INFINITY;

		// 对于每一个给定的tp去算Cn,tp的取值范围(possibleDayStartIndex,maxNumOfConsideredDays]
		for (int candidateDayIndex = maxNumOfConsideredDays; candidateDayIndex > possibleDayStartIndex; candidateDayIndex--) {

			int index = candidateDayIndex - possibleDayStartIndex;
			// 存储目前获得的CValue的最大值
			double onePositionCValue = -Double.MAX_VALUE;
			int onePositionTauValue = 0;
			// 注意这个算置信区间的要注意：
			// 这个求和不是直接全部加起来。
			// 注意数组长度是 index - 1，因为tau的起始位置是1 ，终止位置是 index
			double[] onePositionCPrimeValueTemp = new double[index];

			// 一定要注意现在算的值是给Parent用的
			// tau就是枝长（时间）
			for (int tau = index; tau >= MIN_BRANCH_LENGTH_INDAYS; tau--) {
				double bn = logLikelihoodAccording2ObsMuts[tau];
				// 获得CValue
				double cValueOfCurrentDayIndex = bn + logHValue[index - tau];

				// 计算获取最大值，即为Cn，同时可以获得取最大值时的tau
				if (cValueOfCurrentDayIndex > onePositionCValue) {
					onePositionCValue = cValueOfCurrentDayIndex;
					onePositionTauValue = tau;
				}

				onePositionCPrimeValueTemp[tau - MIN_BRANCH_LENGTH_INDAYS] = bn + logHPrimeValue[index - tau];
			}

			// log.trace("one position c value is {} and tau is {} .",onePositionCValue,
			// onePositionTauValue);

			logCValue[index] = onePositionCValue;
			double logSumOfLogLikelihood = probabilityCalculator.getLogSumOfLogLikelihood(onePositionCPrimeValueTemp);
			if (Double.isInfinite(logSumOfLogLikelihood) || Double.isInfinite(onePositionCValue)) {
				throw new InternalError("Please contact author to deal this problem.");
			}

			logCPrimeValue[index] = logSumOfLogLikelihood;

			// 存储在给定tp的情况下，能对应最大的CValue的tau值(时间枝长)
			maxCValueCorrespondingTau[index] = onePositionTauValue;
		}

		node.logCValueAndPp4computation = logCValue;
		node.logHValue4computaiton = logHValue;
		node.logCPrimeValue4computation = logCPrimeValue;
		node.maxCValueCorrespondingTau = maxCValueCorrespondingTau;
	}

	/**
	 * onlyInitialTabulatedMaxLogLikelihood与initialTabulatedMaxLogLikelihood相同。但是因调用为此方法
	 * 后续不用计算置信区间，所以此方法并没有计算Cn'和Hn'
	 * 
	 */
	protected void onlyInitialTabulatedMaxLogLikelihood(Node4Likelihood node) {

		// 跳过不需要初始化的（叶子，collapsed node）和已经初始化过的，多线程时internalNodes2concurrence列表里的。
		if (shouldOneNodeNotInitializeTabulatedMaxLogLikelihood.apply(node)) {
			// This is the terminal node: 1) indeed, it is a leaf. 2) the node is collapse.
			// 3) the node is decide for concurrence.
//			log.trace("This is nodeID {}, date index is {} ", node.getID(), node.getDayIndex());
			return;
		}

		int childCount = node.getChildCount();

		for (int i = 0; i < childCount; i++) {
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			onlyInitialTabulatedMaxLogLikelihood(childrenAt);
		}

		// including indels
		int obsNumOfMuts = MutationOperator.getMutationsCountWithoutAmbiguousBase(node.getMutations());;

		// This is the Bn value
		// 传入实际观察到的这枝上的突变数，获得已经转换后的枝长（时间）的分布的似然值（取了Log），就是Bn
		double[] logLikelihoodAccording2ObsMuts = tabulatedLogL_GivenBranchLength.getLogLikelihood(obsNumOfMuts);

		// internal node
		// 开始内节点的Hn,Cn,tau的计算

		int possibleDayStartIndex = (int) node.getDoubleVariable();
		int arrayLength = maxNumOfConsideredDays - possibleDayStartIndex + 1;
		int[] maxCValueCorrespondingTau = new int[arrayLength];
		double[] logHValue = new double[arrayLength];
		double maxLogHValue = -Double.MAX_VALUE;
		int maxLogHValueIndex = -1;
		// ============ 计算 H_{n}(t|C_{n})==================
		// 从接近root的地方开始。计算位于每一个可能的t时的Hn,Cn
		// candidateDayIndex就是t
//		for (int candidateDayIndex = maxNumOfConsideredDays; candidateDayIndex >= possibleDayStartIndex; candidateDayIndex--) {
		for (int candidateDayIndex = possibleDayStartIndex; candidateDayIndex <= maxNumOfConsideredDays; candidateDayIndex++) {

			double onePositionHValue = 0;
			// index是比预设的最小的可能开始的index多的天数, index是t对应的index
			int index = candidateDayIndex - possibleDayStartIndex;

			// 遍历每个子节点，计算Hn和Hn'
			for (int j = 0; j < childCount; j++) {
				Node4Likelihood child = EvolNodeUtil.getChildrenAt(node, j);
				int indexOfChild = 0;
				// 得到子节点的C_n ,也就是c value
				double[] childCValue = null;
				if (child.getChildCount() == 0) {
					// 如果子节点是叶子，CValue可以直接算
					childCValue = getLeaveCValue(child);
					// 要转换成子节点的index
					indexOfChild = candidateDayIndex - child.getDayIndex();
				} else {// 子节点是内节点
					childCValue = child.logCValueAndPp4computation;
					indexOfChild = candidateDayIndex - (int) child.getDoubleVariable();
				}

				// Hn=Cn的累乘，取了Log后这里就是累加
				onePositionHValue += childCValue[indexOfChild];

			}

			// 将似然值低于最大似然值100万倍的位置赋予一个指定的值
			if (onePositionHValue > (-(1.0E99))) {
				if (onePositionHValue > maxLogHValue) {
					maxLogHValue = onePositionHValue;
					maxLogHValueIndex = index;
				}
				if (onePositionHValue < (maxLogHValue - Math.log(1000000))) {
					if (index > 1) {
						logHValue = assignValue4logHValue(logHValue, index, onePositionHValue);
						break;
					}
				}
			}

			logHValue[index] = onePositionHValue;
		}

//			========================计算Hn结束=========================

		for (int j = 0; j < childCount; j++) {
			Node4Likelihood child = EvolNodeUtil.getChildrenAt(node, j);
			if (child.getChildCount() > 0) {
				// 一旦这个C Value计算完之后，就不需要了。需要将其赋空，因为后面存贮Pp用的也是这个变量。这样可以节省内存占用。
				child.logCValueAndPp4computation = null;
			}
		}

//		// 这个要给root用
//		if (node == sarsCov2MRCA) {
//			System.out.println(Arrays.toString(logHValue));
//		}

		// ===============================开始算Cn=====================================
		double[] logCValue = new double[arrayLength];
		// 下面还是的需要计算最大值
		/**
		 * 这里要特别地注意，见草稿纸，这里计算的值是为将来的parent服务的。 candidateDayIndex 的话parent会用
		 */
		// 对于index为0的情况，这个log值应该是负无穷才对(似然值极小)
		logCValue[0] = Double.NEGATIVE_INFINITY;

		// 对于每一个给定的tp去算Cn,tp的取值范围(possibleDayStartIndex,maxNumOfConsideredDays]
		for (int candidateDayIndex = maxNumOfConsideredDays; candidateDayIndex > possibleDayStartIndex; candidateDayIndex--) {

			int index = candidateDayIndex - possibleDayStartIndex;
			// 存储目前获得的CValue的最大值
			double onePositionCValue = -Double.MAX_VALUE;
			int onePositionTauValue = 0;

			// 一定要注意现在算的值是给Parent用的
			// tau就是枝长（时间）
			for (int tau = index; tau >= MIN_BRANCH_LENGTH_INDAYS; tau--) {
				double bn = logLikelihoodAccording2ObsMuts[tau];
				// 获得CValue
				double cValueOfCurrentDayIndex = bn + logHValue[index - tau];

				// 计算获取最大值，即为Cn，同时可以获得取最大值时的tau
				if (cValueOfCurrentDayIndex > onePositionCValue) {
					onePositionCValue = cValueOfCurrentDayIndex;
					onePositionTauValue = tau;
				}
			}

			logCValue[index] = onePositionCValue;

			// 存储在给定tp的情况下，能对应最大的CValue的tau值(时间枝长)
			maxCValueCorrespondingTau[index] = onePositionTauValue;
		}

		node.logCValueAndPp4computation = logCValue;
		node.logHValue4computaiton = logHValue;
		node.maxCValueCorrespondingTau = maxCValueCorrespondingTau;
	}

	protected void onlyInitialTabulatedMaxLogLikelihood(Node4Likelihood node, int maxNumOfConsideredDaysInOneClade) {

		// 跳过不需要初始化的（叶子，collapsed node）和已经初始化过的，多线程时internalNodes2concurrence列表里的。
		if (shouldOneNodeNotInitializeTabulatedMaxLogLikelihood.apply(node)) {
			// This is the terminal node: 1) indeed, it is a leaf. 2) the node is collapse.
			// 3) the node is decide for concurrence.
//			log.trace("This is nodeID {}, date index is {} ", node.getID(), node.getDayIndex());
			return;
		}

		int childCount = node.getChildCount();

		for (int i = 0; i < childCount; i++) {
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			onlyInitialTabulatedMaxLogLikelihood(childrenAt, maxNumOfConsideredDaysInOneClade);
		}

		// including indels
		int obsNumOfMuts = node.getMutations().size();

		// This is the Bn value
		// 传入实际观察到的这枝上的突变数，获得已经转换后的枝长（时间）的分布的似然值（取了Log），就是Bn
		double[] logLikelihoodAccording2ObsMuts = tabulatedLogL_GivenBranchLength.getLogLikelihood(obsNumOfMuts);

		// internal node
		// 开始内节点的Hn,Cn,tau的计算
		int possibleDayStartIndex = (int) node.getDoubleVariable();
		int arrayLength = maxNumOfConsideredDaysInOneClade - possibleDayStartIndex + 1;
		int[] maxCValueCorrespondingTau = new int[arrayLength];
		double[] logHValue = new double[arrayLength];
		// ============ 计算 H_{n}(t|C_{n})==================
		// 从接近root的地方开始。计算位于每一个可能的t时的Hn,Cn
		// candidateDayIndex就是t
		for (int candidateDayIndex = maxNumOfConsideredDaysInOneClade; candidateDayIndex >= possibleDayStartIndex; candidateDayIndex--) {

			double onePositionHValue = 0;
			// index是比预设的最小的可能开始的index多的天数, index是t对应的index
			int index = candidateDayIndex - possibleDayStartIndex;

			// 遍历每个子节点，计算Hn和Hn'
			for (int j = 0; j < childCount; j++) {
				Node4Likelihood child = EvolNodeUtil.getChildrenAt(node, j);
				int indexOfChild = 0;
				// 得到子节点的C_n ,也就是c value
				double[] childCValue = null;
				if (child.getChildCount() == 0 || shouldOneNodeNotInitializeTabulatedMaxLogLikelihood.apply(child)) {
					// 如果子节点是叶子，CValue可以直接算
					childCValue = getLeaveCValue(child, maxNumOfConsideredDaysInOneClade);
					// 要转换成子节点的index
					indexOfChild = candidateDayIndex - child.getDayIndex();
				} else {// 子节点是内节点
					childCValue = child.logCValueAndPp4computation;
					indexOfChild = candidateDayIndex - (int) child.getDoubleVariable();
				}

				// Hn=Cn的累乘，取了Log后这里就是累加

				onePositionHValue += childCValue[indexOfChild];
			}
			logHValue[index] = onePositionHValue;
		}

//			========================计算Hn结束=========================

		for (int j = 0; j < childCount; j++) {
			Node4Likelihood child = EvolNodeUtil.getChildrenAt(node, j);
			if (child.getChildCount() > 0) {
				// 一旦这个C Value计算完之后，就不需要了。需要将其赋空，因为后面存贮Pp用的也是这个变量。这样可以节省内存占用。
				child.logCValueAndPp4computation = null;
			}
		}

		// ===============================开始算Cn=====================================
		double[] logCValue = new double[arrayLength];
		// 下面还是的需要计算最大值
		/**
		 * 这里要特别地注意，见草稿纸，这里计算的值是为将来的parent服务的。 candidateDayIndex 的话parent会用
		 */
		// 对于index为0的情况，这个log值应该是负无穷才对(似然值极小)
		logCValue[0] = Double.NEGATIVE_INFINITY;

		// 对于每一个给定的tp去算Cn,tp的取值范围(possibleDayStartIndex,maxNumOfConsideredDays]
		for (int candidateDayIndex = maxNumOfConsideredDaysInOneClade; candidateDayIndex > possibleDayStartIndex; candidateDayIndex--) {

			int index = candidateDayIndex - possibleDayStartIndex;
			// 存储目前获得的CValue的最大值
			double onePositionCValue = -Double.MAX_VALUE;
			int onePositionTauValue = 0;

			// 一定要注意现在算的值是给Parent用的
			// tau就是枝长（时间）
			for (int tau = index; tau >= MIN_BRANCH_LENGTH_INDAYS; tau--) {
				double bn = logLikelihoodAccording2ObsMuts[tau];
				// 获得CValue
				double cValueOfCurrentDayIndex = bn + logHValue[index - tau];

				// 计算获取最大值，即为Cn，同时可以获得取最大值时的tau
				if (cValueOfCurrentDayIndex > onePositionCValue) {
					onePositionCValue = cValueOfCurrentDayIndex;
					onePositionTauValue = tau;
				}
			}

			logCValue[index] = onePositionCValue;

			// 存储在给定tp的情况下，能对应最大的CValue的tau值(时间枝长)
			maxCValueCorrespondingTau[index] = onePositionTauValue;
		}

		node.logCValueAndPp4computation = logCValue;
		node.logHValue4computaiton = logHValue;
		node.maxCValueCorrespondingTau = maxCValueCorrespondingTau;
	}

//	/**
//	 * 将似然值低于最大似然值100万倍的位置赋予相同的值,由阈值边界的最后一个数值决定，
//	 */
//	protected double[] assignValue4logHValue(double[] logHValue, int index, double onePositionHValue) {
//		
//		for(int i =index ;i < logHValue.length;i++) {
//			logHValue[i] =onePositionHValue;
//		}
//	return logHValue;
//	}

	/**
	 * 斜率是线性拟合得到的
	 * 
	 * @param logHValue
	 * @param index
	 * @param onePositionHValue
	 * @param maxLogHValueIndex
	 * @return
	 */
	protected double[] assignValue4logHValueByLinearRegression(double[] logHValue, int index, double onePositionHValue,
			int maxLogHValueIndex) {

		LinearRegression linearRegression = new LinearRegression();
		if (index - maxLogHValueIndex >= 9) {
			double[] x = new double[10];
			double[] y = new double[10];
			int i = 9;
			for (int j = index; j > index - 10; j--) {
				x[i] = j;
				y[i] = logHValue[j];
				i--;
			}
			linearRegression.fit(x, y);
		} else if (index - maxLogHValueIndex < 9 && index - maxLogHValueIndex > 1) {
			double[] x = new double[index - maxLogHValueIndex + 1];
			double[] y = new double[index - maxLogHValueIndex + 1];
			int i = index - maxLogHValueIndex;
			for (int j = index; j >= maxLogHValueIndex; j--) {
				x[i] = j;
				y[i] = logHValue[j];
				i--;
			}
			linearRegression.fit(x, y);
		}

		logHValue[index] = onePositionHValue;
		for (int i = index + 1; i < logHValue.length; i++) {
			logHValue[i] = linearRegression.predict(i);
		}

		return logHValue;
	}

	/**
	 * 将似然值低于最大似然值100万倍的位置赋予一个呈线性递减的值
	 */
	protected double[] assignValue4logHValue(double[] logHValue, int index, double onePositionHValue) {

		// index减一，就是阈值边界的最后一个位置
		int x = 1;
		// k就是斜率，由阈值边界的前后两个数值的差决定，应该是大于0的数
		double k;
		if (logHValue[index - x] > (-(1.0E99))) {
			k = logHValue[index - x] - onePositionHValue;
		} else {
			k = -1;
		}

		// 此时边界会出现一个极小值(-1.0E100)减一个正常的负值，所以循环找到边界前不为极小值的位置，并且可以
		// 使k<0。这时k就为这个位置减去边界后第一个数
		while (k <= 0) {
			x++;
			if (logHValue[index - x] > (-(1.0E99))) {
				k = logHValue[index - x] - onePositionHValue;
			} else {
				k = -1;
			}
		}

		// 从index开始对logHValue进行线性赋值
		logHValue[index] = onePositionHValue;
		for (int i = index + 1; i < logHValue.length; i++) {
			logHValue[i] = logHValue[i - 1] - k;
		}

		return logHValue;
	}

	/**
	 * 
	 * 获取叶子节点的Cn
	 * 
	 * @title getLeaveCValue
	 * @createdDate
	 * @lastModifiedDate 2021-05-31 19:31
	 * @author
	 * @since 1.7
	 * 
	 * @param child
	 * @return
	 * @return double[]
	 */
	private double[] getLeaveCValue(Node4Likelihood child) {
		// present time is most recent time according to leaves
		double[] cValueFromPresentTime = tabulatedLogL_GivenBranchLength.getLogLikelihood(child.getMutations().size());

		/**
		 * 对于叶子来说，这个可能的位点从自己本身开始
		 */
		int possibleDayStartIndex = child.getDayIndex();
		int childArrayLen = maxNumOfConsideredDays - possibleDayStartIndex + 1;
		double[] childCValue = new double[childArrayLen];

		// log.trace("Child id is {} , day index is {}", child.getID() , dayIndex);
		for (int i = maxNumOfConsideredDays; i >= possibleDayStartIndex; i--) {
			childCValue[i - possibleDayStartIndex] = cValueFromPresentTime[i - possibleDayStartIndex];
		}
		return childCValue;
	}

	private double[] getLeaveCValue(Node4Likelihood child, int maxNumOfConsideredDaysInOneClade) {
		// present time is most recent time according to leaves
		double[] cValueFromPresentTime = tabulatedLogL_GivenBranchLength.getLogLikelihood(child.getMutations().size());

		/**
		 * 对于叶子来说，这个可能的位点从自己本身开始
		 */
		int possibleDayStartIndex = child.getDayIndex();
		int childArrayLen = maxNumOfConsideredDaysInOneClade - possibleDayStartIndex + 1;
		double[] childCValue = new double[childArrayLen];

		// log.trace("Child id is {} , day index is {}", child.getID() , dayIndex);
		for (int i = maxNumOfConsideredDaysInOneClade; i >= possibleDayStartIndex; i--) {
			childCValue[i - possibleDayStartIndex] = cValueFromPresentTime[i - possibleDayStartIndex];
		}
		return childCValue;
	}

	/**
	 * 局部推断时间需要一个只得到总的 likelihood 值的方法，并且日期还是要推断出来的。
	 * 
	 * 区间估计不需要。
	 * 
	 * @param optional
	 * @param root
	 * 
	 * @return 根本的似然值
	 */
	public Node4Likelihood onlyCalculateLikelihoodOfRootAndResolveDate(Node4Likelihood root,
			Optional<LocalDate> rootDate) {

		prepareData4computation(root, rootDate);
		onlyInitialTabulatedMaxLogLikelihood(sarsCov2MRCA);
		onlySetEstimatedDate(sarsCov2MRCA, rootDate);
		return root;
	}

	/**
	 * 只赋予时间，不赋予置信区间
	 * 
	 * @param root
	 * @param fixedRootDateC
	 * @return
	 */
	protected Node4Likelihood onlySetEstimatedDate(Node4Likelihood root, Optional<LocalDate> fixedRootDateC) {

		double maxLogLL = 0;

		double[] logHValues = root.logHValue4computaiton;

		// 获取使似然值最大的差值index
		int maxIndex = 0;
		int bestDayIndex = 0;

		int rootPossibleStartIndex = (int) root.getDoubleVariable();
		// 实际的dayIndex
		if (fixedRootDateC.isPresent()) {
			LocalDate localDate = fixedRootDateC.get();
			long dayIndex = ChronoUnit.DAYS.between(localDate, mostRecentCollectionDate);
			bestDayIndex = (int) dayIndex;
			maxIndex = bestDayIndex - rootPossibleStartIndex;
			if (maxIndex < 0) {
				/**
				 * 这种情况是由于：
				 * 
				 * <pre>
				 *          |-----
				 *      |---|
				 *  ----|   |--------
				 *      |
				 *      |---|----
				 *          |
				 *          |----
				 * 
				 * 
				 * </pre>
				 * 
				 * 我们每个枝长需要有一天的时间，所以会有一个 可能的起始 index(也就是poosibleStartIndex)。 有可能这个固定的根节点的时间晚于
				 * 可能其实的index。
				 */
				maxIndex = 0;
				log.log(Level.WARNING,
						"The fiexd date to mostRecentCollectionDate is {0}, rootPossibleStartIndex is {1}. We need to assign bestDayIndex to rootPossibleStartIndex",
						new Object[] { bestDayIndex, rootPossibleStartIndex });
			}
			log.log(Level.FINEST,
					"======================================Tracing back With fixed root date=============== \n bestDayIndex {0} , maxIndex {1} .",
					new Object[] { bestDayIndex, maxIndex });
		} else {
			maxIndex = getMaxIndex(logHValues);
			bestDayIndex = rootPossibleStartIndex + maxIndex;
		}
		maxLogLL = logHValues[maxIndex];
		log.log(Level.FINEST,
				"================================================Tracing back ========================= \n This max log likelihood is {0} .",
				maxLogLL);
		root.setDayIndex(bestDayIndex);
		root.setLocalDate(getDateAccording2dayIndex(bestDayIndex));

//		if (!fixedRootDateC.isPresent()) {
//			log.info(
//					"The max index of logHValues is {} , while max index of logHPrimeValues is {}, leftConfBound {} rightConfBound {} .",
//					maxIndex, getMaxIndex(probalities), confidentInterval.getLeft() + rootPossibleStartIndex,
//					confidentInterval.getRight() + rootPossibleStartIndex);
//			log.info("The max log likelihood is {} . root date is {}.", logHValues[maxIndex], root.getLocalDate());
//			log.info("!!!!!!!!!!!!!!!!!!!!! The range is {}, up length: {} ; down length {}",
//					confidentInterval.getRight() - confidentInterval.getLeft(),
//					root.getConfidenceIntervalUpwardOffset(), root.getConfidenceIntervalDownwardOffset());
//		} else {
//			log.debug("Root date is {}", root.getLocalDate());
//		}

		// 下面的赋值为null，第一个先不删除
		// root.logHValue4computaiton = null;
		root.logCPrimeValue4computation = null;
		root.maxCValueCorrespondingTau = null;

		/**
		 * 这里要注意：每次回溯的时候，对于currentNode来说， 除了root, 设置的是它的child的dayIndex。 只有root是获取最大
		 * logHValue4computaiton 的下标而得到的。
		 * 
		 * 所以在下面 trackBack函数中，对于每个currentNode来说这个这个 dayIndex可以说是已经得到了。
		 */
		// 前序遍历的回溯，推断每个内节点的时间
		trackBackToAssignDate(root);

		return root;
	}

	/**
	 * 这里同onlySetEstimatedDate类似，但是把internalNodes2concurrence中的内节点分别作为root去推断时间
	 * 所以等后面trace back时需要将这几个内节点当作叶子节点处理，在trackBackToAssignDate2方法中将这些 内节点作为了叶子节点
	 */
	protected Node4Likelihood onlySetEstimatedDate2(Node4Likelihood root, Optional<LocalDate> fixedRootDateC) {

		double maxLogLL = 0;

		double[] logHValues = root.logHValue4computaiton;

		// 获取使似然值最大的差值index
		int maxIndex = 0;
		int bestDayIndex = 0;

		int rootPossibleStartIndex = (int) root.getDoubleVariable();
		// 实际的dayIndex
		if (fixedRootDateC.isPresent()) {
			LocalDate localDate = fixedRootDateC.get();
			long dayIndex = ChronoUnit.DAYS.between(localDate, mostRecentCollectionDate);
			bestDayIndex = (int) dayIndex;
			maxIndex = bestDayIndex - rootPossibleStartIndex;
			if (maxIndex < 0) {
				maxIndex = 0;
				log.log(Level.WARNING,
						"The fiexd date to mostRecentCollectionDate is {0}, rootPossibleStartIndex is {1}. We need to assign bestDayIndex to rootPossibleStartIndex",
						new Object[] { bestDayIndex, rootPossibleStartIndex });
			}
			log.log(Level.FINEST,
					"======================================Tracing back With fixed root date=============== \n bestDayIndex {0} , maxIndex {1} .",
					new Object[] { bestDayIndex, maxIndex });
		} else {
			maxIndex = getMaxIndex(logHValues);
			bestDayIndex = rootPossibleStartIndex + maxIndex;
		}
		maxLogLL = logHValues[maxIndex];
		log.log(Level.FINEST,
				"================================================Tracing back ========================= \n This max log likelihood is {0} .",
				maxLogLL);
		root.setDayIndex(bestDayIndex);
		root.setLocalDate(getDateAccording2dayIndex(bestDayIndex));

		root.logCPrimeValue4computation = null;
		root.maxCValueCorrespondingTau = null;

		trackBackToAssignDate2(root);

		return root;
	}

	protected void trackBackToAssignDate(Node4Likelihood node) {
		if (!shouldOneNodeTrackBack.apply(node)) {
			// 当不需要回溯的时候不用再递归了。
			// 因为不一定叶子才不再需要递归
			return;
		}
		int childCount = node.getChildCount();

		int parentDayIndex = node.getDayIndex();
		for (int i = 0; i < childCount; i++) {// 开始根据已知时间的parent，推断子节点的时间
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			if (childrenAt.getChildCount() > 0) {
				// 如果是叶子就不用管，内节点才需要推断时间
				int possibleDayStartIndex = (int) childrenAt.getDoubleVariable();
				// 存储的是在给定tp的情况下，能对应最大的CValue的tau值(时间枝长)，index为tp(但这里做了内存缩减，所以index其实是减了一个possibleDayStartIndex)
				int[] maxCValueCorrespondingTau = childrenAt.maxCValueCorrespondingTau;
				int indexOfMaxCValueCorrespondingTau = parentDayIndex - possibleDayStartIndex;
				int branchLength = maxCValueCorrespondingTau[indexOfMaxCValueCorrespondingTau];
				// 确定了当前节点的点估计时间
				childrenAt.setDayIndex(parentDayIndex - branchLength);

				int childSuitableDayIndex = childrenAt.getDayIndex();
				childrenAt.setLocalDate(getDateAccording2dayIndex(childSuitableDayIndex));

				childrenAt.maxCValueCorrespondingTau = null;
				childrenAt.logHValue4computaiton = null;
				childrenAt.logCPrimeValue4computation = null;
				childrenAt.logCValueAndPp4computation = null;
			}

		}

		for (int i = 0; i < childCount; i++) {
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			trackBackToAssignDate(childrenAt);
		}
	}

	/**
	 * 解释同onlySetEstimatedDate2
	 * 
	 * @param node
	 */
	protected void trackBackToAssignDate2(Node4Likelihood node) {
		if (!shouldOneNodeTrackBack.apply(node)) {
			// 当不需要回溯的时候不用再递归了。
			// 因为不一定叶子才不再需要递归
			return;
		}
		int childCount = node.getChildCount();

		int parentDayIndex = node.getDayIndex();
		for (int i = 0; i < childCount; i++) {// 开始根据已知时间的parent，推断子节点的时间
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			if (childrenAt.getChildCount() > 0 && shouldOneNodeTrackBack.apply(childrenAt)) {
				// 如果是叶子就不用管，内节点才需要推断时间
				int possibleDayStartIndex = (int) childrenAt.getDoubleVariable();
				// 存储的是在给定tp的情况下，能对应最大的CValue的tau值(时间枝长)，index为tp(但这里做了内存缩减，所以index其实是减了一个possibleDayStartIndex)
				int[] maxCValueCorrespondingTau = childrenAt.maxCValueCorrespondingTau;
				int indexOfMaxCValueCorrespondingTau = parentDayIndex - possibleDayStartIndex;
				int branchLength = maxCValueCorrespondingTau[indexOfMaxCValueCorrespondingTau];
				// 确定了当前节点的点估计时间
				childrenAt.setDayIndex(parentDayIndex - branchLength);

				int childSuitableDayIndex = childrenAt.getDayIndex();
				childrenAt.setLocalDate(getDateAccording2dayIndex(childSuitableDayIndex));

				childrenAt.maxCValueCorrespondingTau = null;
				childrenAt.logHValue4computaiton = null;
				childrenAt.logCPrimeValue4computation = null;
				childrenAt.logCValueAndPp4computation = null;
			}

		}

		for (int i = 0; i < childCount; i++) {
			Node4Likelihood childrenAt = EvolNodeUtil.getChildrenAt(node, i);
			trackBackToAssignDate2(childrenAt);
		}
	}
}