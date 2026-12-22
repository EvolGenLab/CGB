package egps.module.ncov.calculator.mutationfreq;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.readonlydata.BasicNeedDataObtainer;

public class MutationFreqByDateCalculator {
	boolean debug = false;
	/**
	 * 日期边界信息
	 */
	private MarginDateResult leavesMarginDate;

	/**
	 * 存储时间分段的分界时间点的List,setData()时会初始化为间隔为一的时间列表
	 */
	private List<LocalDate> splitingDates4GivenInterval;

	private GraphicsNode root;

	/**
	 * 存储出除去外群的所有叶子，通过 getLeavesWithoutOutgroup()初始化以及获取
	 */
	private List<GraphicsNode> leavesWithoutOutgroup;

	/**
	 * 存储出除去外群的所有叶子的日期,通过getTotalLeavesDateWithoutOG()初始化以及获取
	 */
	private List<LocalDate> totalLeavesDateWithoutOG;

	/**
	 * 叶子的索引号对应StateAfterMutation的List
	 */
	private Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations;

	private Map<IMutation4Rec, List<LocalDate>> mut2DateListMap;
	
	private static final DateTimeFormatter simpleDateFormat = DateTimeFormatter.ofPattern("yy/MM/dd");

	/**
	 * 时间分段时每段的长度
	 */
	private int splitRange;

	/**
	 * 存放每天内的样本数
	 */
	private double[] sampleCountEveryDay;

	/**
	 * 最早的时间和最晚的时间差
	 */
	int timeSpan;

	String refGenome;

	/**
	 * 在计算getMutatedState2Freq中会用到
	 */
	private List<LocalDate> splitedDateWithOneDayInterval;

	/**
	 * <pre>
	 * 构造函数，传入一个叶子对应突变后状态的map和进行时间划分的天数。
	 * 在new了一个MutationFreqByDateCalculator对象后，要记得setData()
	 * </pre>
	 * 
	 * @title MutationFreqByDateCalculator
	 * @createdDate
	 * @lastModifiedDate 2020-10-20 12:41
	 * @author
	 * @since 1.7
	 * 
	 * @param map
	 * @param day
	 */
	public MutationFreqByDateCalculator(Map<CGBID, List<StateAfterMutation>> map, int day) {
		this.nodeID2ListOfStateAfterMutations = map;
		splitRange = day;
	}

	public int getSplitRange() {
		return splitRange;
	}

	/**
	 * 
	 * 数据设置，在使用其他方法前，要先用此方法进行数据初始化设置
	 * 
	 * @title setData
	 * @createdDate
	 * @lastModifiedDate 2020-10-20 09:44
	 * @author
	 * @since 1.7
	 * 
	 * @param root
	 * @return void
	 */
	public void setData(GraphicsNode root) {
		leavesMarginDate = TreePropertyCalculator.getLeavesMarginDate(root);
		this.root = root;
		leavesWithoutOutgroup = getLeavesWithoutOutgroup();
		totalLeavesDateWithoutOG = getTotalLeavesDateWithoutOG();
		splitingDates4GivenInterval = splitingDatesWithGivenInterval(1);
		timeSpan = splitingDates4GivenInterval.size();
	}

	public void setData(GraphicsNode root, MarginDateResult leavesMarginDate) {
		this.leavesMarginDate = leavesMarginDate;
		this.root = root;
		leavesWithoutOutgroup = getLeavesWithoutOutgroup();
		totalLeavesDateWithoutOG = getTotalLeavesDateWithoutOG();
		splitingDates4GivenInterval = splitingDatesWithGivenInterval(1);
		timeSpan = splitingDates4GivenInterval.size();

	}

	/**
	 * 得到的叶子就是所有的叶子，不考虑collapse!
	 * 
	 * @return
	 */
	private List<GraphicsNode> getLeavesWithoutOutgroup() {
		if (leavesWithoutOutgroup == null) {
			leavesWithoutOutgroup = new ArrayList<>(16384);
			TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
				// node没有DataString
				// if (node.getChildCount() == 0 && !node.isOutgroup()) {
				// 上面的判定有点漏洞，就是命令行启动outgroup属性不会被赋值。
				if (node.getChildCount() == 0) {
					if (node.getLocalDate() != null) {
						leavesWithoutOutgroup.add(node);
					}
				}

			});
		}

		return leavesWithoutOutgroup;
	}

	/**
	 * 
	 * 获取所有除去外群外的叶子的对应的日期的List
	 * 
	 * @title getTotalLeavesDateWithoutOG
	 * @createdDate
	 * @lastModifiedDate 2020-10-10 19:10
	 * @author
	 * 
	 * @return
	 * @return List<Date>
	 */
	private List<LocalDate> getTotalLeavesDateWithoutOG() {
		if (totalLeavesDateWithoutOG == null) {
			List<GraphicsNode> leavesWithoutOutgroup = getLeavesWithoutOutgroup();
			Map<Integer, LocalDate> leafID2DateMap = leavesMarginDate.getLeafID2DateMap();
			totalLeavesDateWithoutOG = new ArrayList<>(leavesWithoutOutgroup.size());
			for (GraphicsNode nn : leavesWithoutOutgroup) {
				LocalDate date = leafID2DateMap.get(nn.getID());
				if (date != null) {
					/**
					 * 不管是： 1. 过滤之后之后内节点就会变成叶子。 2. Collapse之后变成叶子。
					 * 
					 * 不是真正的叶子都不会有日期
					 */
					totalLeavesDateWithoutOG.add(date);
				}
			}
		}
		return totalLeavesDateWithoutOG;
	}

	/**
	 * 
	 * 用于初始化或获取sampleCountEveryDay（每天的样本数的数组）。
	 * 
	 * @title getampleCountEveryday
	 * @createdDate 2020-10-20 10:49
	 * @lastModifiedDate 2020-10-20 10:49
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return double[]
	 */
	public double[] getsampleCountEveryday() {
		if (sampleCountEveryDay == null) {
			sampleCountEveryDay = getMutationCountWithTimeInterval(getTotalLeavesDateWithoutOG(),
					getSplitedDatesWithOneDayInterval());
		}
		return sampleCountEveryDay;
	}

//

	/**
	 * <pre>
	 * 获取要计算Mutation frequency的曲线的横坐标的日期的String ，返回"yy/MM/dd"格式的分段时间点。即获取splitingDates4GivenInterval的List<String>的形式
	 * 
	 * </pre>
	 * 
	 * @title getSplitingDates4GivenIntervalInString
	 * @createdDate 2020-10-20 11:05
	 * @lastModifiedDate 2020-10-20 11:05
	 * @author yjn
	 * @since 1.7
	 * 
	 * 
	 * @return
	 * @return List<String>
	 */
	public List<String> getSplitingDates4GivenIntervalInString() {
		ArrayList<String> dateIntervalInString = new ArrayList<String>();

		for (int i = 0; i < splitingDates4GivenInterval.size(); i++) {
			dateIntervalInString.add(simpleDateFormat.format(splitingDates4GivenInterval.get(i)));
		}

		return dateIntervalInString;
	}

	/**
	 * // * // * 获取要计算Mutation frequency的曲线的横坐标的日期的String // * // * @title
	 * getYearMouthStrings // * @createdDate // * @lastModifiedDate 2020-10-10 19:16
	 * // * @author // * // * @return // * @return List<String> //
	 */
//	public List<String> getYearMouthStrings() {
//		ArrayList<String> result = new ArrayList<String>();
//		SimpleDateFormat sdf = new SimpleDateFormat("MM/yy");// 格式化为年月
//
//		if (firstDayOfMouthDate == null) {
//
//			Date startDate = leavesMarginDate.getEarliestDate();
//			Date endDate = leavesMarginDate.getLatestDate();
//
//			firstDayOfMouthDate = new ArrayList<Date>();
//
//			Calendar min = Calendar.getInstance();
//			Calendar max = Calendar.getInstance();
//
//			min.setTime(startDate);
//			min.set(min.get(Calendar.YEAR), min.get(Calendar.MONTH), 1);
//
//			max.setTime(endDate);
//			max.set(max.get(Calendar.YEAR), max.get(Calendar.MONTH), 2);
//
//			Calendar curr = min;
//			while (curr.before(max)) {
//				result.add(sdf.format(curr.getTime()));
//				firstDayOfMouthDate.add(curr.getTime());
//				curr.add(Calendar.MONTH, 1);
//			}
//			curr.add(Calendar.MONTH, 1);
//			firstDayOfMouthDate.add(curr.getTime());
//		} else {
//			int size = firstDayOfMouthDate.size();
//			for (int i = 0; i < size - 1; i++) {
//				Date date = firstDayOfMouthDate.get(i);
//				result.add(sdf.format(date));
//			}
//		}
//
//		return result;
//	}
//	

	/**
	 * <pre>
	 * 按照给定的间隔划分时间
	 * 
	 * </pre>
	 * 
	 * @title splitingDatesWithGivenInterval
	 * @createdDate 2020-10-19 20:16
	 * @lastModifiedDate 2020-10-19 20:16
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param intervalRange
	 * @return
	 * @return List<Date>
	 */
	public List<LocalDate> splitingDatesWithGivenInterval(int intervalRange) {
		
		/*
		ArrayList<LocalDate> dateInterval = new ArrayList<>();
		// yudalang 20211010我感觉有逻辑错误，因为 dateInterval这个列表的最后两个会有问题。已经修改
		// 获取起止时间
		LocalDate startDate = leavesMarginDate.getEarliestDate();
		LocalDate endDate = leavesMarginDate.getLatestDate();

		LocalDate curr = LocalDate.ofEpochDay(startDate.toEpochDay());
		while (curr.isBefore(endDate)) {
			dateInterval.add(curr);

			// 时间段的划分
			curr = curr.plusDays(intervalRange);
		}
		// 时间段的划分
		dateInterval.add(curr);
		
		*/

		return MutationFreqUtil.splitingDatesWithGivenInterval(intervalRange, leavesMarginDate.getEarliestDate(), leavesMarginDate.getLatestDate());
	}

//	/**
//	 * 
//	 * 获取按照需要的时间进行划分，同时根据样本最低阈值调整时间间隔。
//	 * 
//	 * @title getAdjustTimeInterval
//	 * @createdDate 2020-10-19 20:38
//	 * @lastModifiedDate 2020-10-19 20:38
//	 * @author yjn
//	 * @since 1.7
//	 * 
//	 * @param intervalRange
//	 * @param sampleThreshold
//	 * @return
//	 * @return List<String>
//	 */
//	public List<Date> getAdjustTimeInterval(int intervalRange, int sampleThreshold) {
//		ArrayList<String> dateIntervalInString = new ArrayList<String>();
//		SimpleDateFormat sdf = new SimpleDateFormat("yy/MM/dd");// 格式化为年月
//
//		
//
//		if (splitingDates4GivenInterval == null) {
//			Date startDate = leavesMarginDate.getEarliestDate();
//			Date endDate = leavesMarginDate.getLatestDate();
//
//			splitingDates4GivenInterval = new ArrayList<Date>();
//
//			Calendar min = Calendar.getInstance();
//			Calendar max = Calendar.getInstance();
//
//			min.setTime(startDate);
//			min.set(min.get(Calendar.YEAR), min.get(Calendar.MONTH), min.get(Calendar.DATE));
//
//			max.setTime(endDate);
//			max.set(max.get(Calendar.YEAR), max.get(Calendar.MONTH), max.get(Calendar.DATE));
//
//			Calendar curr = min;
//			while (curr.before(max)) {
//				dateIntervalInString.add(sdf.format(curr.getTime()));
//				splitingDates4GivenInterval.add(curr.getTime());
//				// 时间段的划分
//				curr.add(Calendar.DATE, intervalRange);
//			}
//			// 时间段的划分
//			curr.add(Calendar.DATE, intervalRange);
//			dateIntervalInString.add(sdf.format(curr.getTime()));
//			splitingDates4GivenInterval.add(curr.getTime());
//		} else {
//			int size = splitingDates4GivenInterval.size();
//			for (int i = 0; i < size; i++) {
////			for (int i = 0; i < size - 1; i++) {
//				Date date = splitingDates4GivenInterval.get(i);
//				dateIntervalInString.add(sdf.format(date));
//			}
//		}
//		return splitingDates4GivenInterval;
//	}

	/**
	 * 
	 * 获取splitingDates4GivenInterval
	 * 
	 * @title getYearMouthDate4LinePlot
	 * @createdDate
	 * @lastModifiedDate 2020-10-10 20:20
	 * @author
	 * 
	 * @return
	 * @return List<Date>
	 */
	public List<LocalDate> getSplitingDate4GivenInterval() {
//		if (splitingDates4GivenInterval == null) {
//			getSplitingDates4GivenIntervalInString(splitRange);
//		}
		return splitingDates4GivenInterval;
	}

	/**
	 * 
	 * 返回样本的起始时间
	 * 
	 * @title getSampleStartDate
	 * @createdDate 2020-10-21 13:57
	 * @lastModifiedDate 2020-10-21 13:57
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return Date
	 */
	public LocalDate getSampleStartDate() {
		return splitingDates4GivenInterval.get(0);
	}

	/**
	 * <pre>
	 *传入的是一个日期的List，将该List内的日期按"timeIntervaList"内存储的时间段进行计数统计，返回一个数组。
	 * </pre>
	 * 
	 * @title getMutationCountWithMouth
	 * @createdDate
	 * @lastModifiedDate 2020-10-10 19:34
	 * @author
	 * 
	 * @param dateList
	 * @return
	 * @return double[]
	 */
	public double[] getMutationCountWithTimeInterval(List<LocalDate> dateList, List<LocalDate> timeIntervaList) {

		// 这里的target mouth就是每个月的第一天.

		Collections.sort(dateList);

		int inputDateSize = dateList.size();

		int numOfTimeSlot = timeIntervaList.size();
		LocalDate dateOfCurrentTargetTimeInterval = timeIntervaList.get(1);
		int indexOfCurrentTimeInterval = 1;

		double[] ret = new double[numOfTimeSlot - 1];

		for (int i = 0; i < inputDateSize; i++) {
			LocalDate date = dateList.get(i);
			if (date.isBefore(dateOfCurrentTargetTimeInterval)) {

				ret[indexOfCurrentTimeInterval - 1] = ret[indexOfCurrentTimeInterval - 1] + 1;
			} else {
				while (indexOfCurrentTimeInterval < numOfTimeSlot - 1) {
					indexOfCurrentTimeInterval++;
					dateOfCurrentTargetTimeInterval = timeIntervaList.get(indexOfCurrentTimeInterval);
					if (date.isBefore(dateOfCurrentTargetTimeInterval)) {
						ret[indexOfCurrentTimeInterval - 1] = ret[indexOfCurrentTimeInterval - 1] + 1;
						break;
					}
				}
			}
		}

		return ret;
	}

//	/**
//	 * 
//	 * 在统计时间区段内的突变数时，当区段内的样本数过少时，采用该方法对相邻区段进行合并
//	 * 
//	 * @title mergeTimeInterval
//	 * @createdDate 2020-10-14 13:37
//	 * @lastModifiedDate 2020-10-14 13:37
//	 * @author yjn
//	 * @since 1.7
//	 * 
//	 * @param ret
//	 * @return
//	 * @return double[]
//	 */
//	private double[] mergeTimeInterval(double[] ret) {
//		System.out.println("5天样本分布");
//		for (int i = 0; i < ret.length; i++) {
//			System.out.println(ret[i]);
//		}
//		List<Double> countList = new ArrayList<Double>();
//
//		int haveRemovedNum = 0;
//		// 过一遍已得的时间段内对应的样本数的数组，如果有值小于15的，就和前一个时间段进行合并
//		//
//		for (int i = 0; i < 10; i++) {
//			countList.add(ret[i]);
//		}
//
//		for (int i = 10; i < ret.length; i++) {
//			if (ret[i] > 15) {
//				countList.add(ret[i]);
//			} else {
////				if(i!=0) {
//				countList.set(countList.size() - 1, countList.get(countList.size() - 1) + ret[i]);
//				splitingDates4GivenInterval.remove(i - haveRemovedNum);
//				haveRemovedNum++;
////				}else {
////					countList.add(ret[0]+ret[1]);
////					splitingDates4GivenInterval.remove(1);
////					haveRemovedNum++;
////					i++;
////				}
//			}
//		}
//
//		double[] mutationCount4TimeInterval = new double[countList.size()];
//		for (int i = 0; i < countList.size(); i++) {
//			mutationCount4TimeInterval[i] = countList.get(i);
//		}
//		return mutationCount4TimeInterval;
//	}
//	

	/**
	 * <pre>
	 * 为了正选择方法加速，将原本计算每个位点都要遍历一次的获得叶子的list提出来
	 * 这样只要遍历一次，获得叶子存下来，然后作为参数传给getMutatedLeavesDateWithoutOG4Sel()方法即可
	 * 这样计算多个位点时，只需要获取一遍叶子
	 * </pre>
	 * 
	 * 
	 * @title getLeavesData4Sel
	 * @createdDate 2021-03-23 10:30
	 * @lastModifiedDate 2021-03-23 10:30
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return List<GraphicsNode>
	 */
	public List<GraphicsNode> getLeavesData4Sel() {
		List<GraphicsNode> leavesWithoutOutgroup = getLeavesWithoutOutgroup();

		// 使用TreePropertyCalculator中的getLeaves方法时，collapse的点会变成叶子计算
//		List<GraphicsNode> leavesWithoutOutgroup =TreePropertyCalculator.getLeavesWithoutOutgroup(root);
		return leavesWithoutOutgroup;
	}

	private String getRefGenome() {
		if (refGenome == null) {
			refGenome = new BasicNeedDataObtainer().getRefGenomeSequence();
		}
		return refGenome;
	}

	/**
	 * 
	 * 将原来的nodeID2ListOfMutation的Map换成直接存Mutaiton2ListOfDate,从而实现提速
	 * 
	 * @title initializeMut2ListOfDateMap
	 * @createdDate 2021-05-28 19:32
	 * @lastModifiedDate 2021-05-28 19:32
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param leavesWithoutOutgroup
	 * @return void
	 */
	private void initializeMut2ListOfDateMap(List<GraphicsNode> leavesWithoutOutgroup) {
		if (mut2DateListMap == null) {
			mut2DateListMap = new HashMap<IMutation4Rec, List<LocalDate>>();
			StatesDissector statesDissector = new StatesDissector();
			for (GraphicsNode nn : leavesWithoutOutgroup) {

				// 这个叶子节点的突变后状态列表
				List<StateAfterMutation> leafStateAfterMutations = nodeID2ListOfStateAfterMutations.get(nn.getCGBIDInstance());

				/**
				 * yudalang: 注意，过滤之后之后内节点就会变成叶子。这个时候就会造成 list为空！这个和collapse不同。 那个在循环的时候已经考虑到了。
				 */
				if (leafStateAfterMutations == null) {
					continue;
				}

				List<StateAfterMutation> rootStateAfterMutations = new ArrayList<StateAfterMutation>();
				List<IMutation4Rec> mutation = statesDissector.inferMutationsOfTwoListsOfStateAfterMutations(
						rootStateAfterMutations, leafStateAfterMutations, getRefGenome());

				for (IMutation4Rec m : mutation) {

					if (mut2DateListMap.containsKey(m)) {
						mut2DateListMap.get(m).add(nn.getLocalDate());
					} else {
						List<LocalDate> dateList = new ArrayList<>();
						dateList.add(nn.getLocalDate());
						mut2DateListMap.put(m, dateList);
					}
				}

			}
		}

	}

	/**
	 * <pre>
	 * 新加了这个方法，和getMutatedLeavesDateWithoutOG()方法的区别是，那个用于突变频率的变化图，这个用于正选择计算，这个将连续的del合并了
	 * 获取的是带有该位置的突变的样本对应的时间
	 * </pre>
	 * 
	 * @title getMutatedLeavesDateWithoutOG4Sel
	 * @createdDate 2021-03-05 13:55
	 * @lastModifiedDate 2021-03-05 13:55
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param position
	 * @return
	 * @return Map<String,List<Date>>
	 */
	public Map<IMutation4Rec, List<LocalDate>> getMutatedLeavesDateWithoutOG4Sel(int position,
			List<GraphicsNode> leavesWithoutOutgroup) {
		initializeMut2ListOfDateMap(leavesWithoutOutgroup);

		Map<IMutation4Rec, List<LocalDate>> mutatedState2dateMap = new HashMap<>();

		for (Entry<IMutation4Rec, List<LocalDate>> entry : mut2DateListMap.entrySet()) {
			if (entry.getKey().getPosition() == position) {
				mutatedState2dateMap.put(entry.getKey(), entry.getValue());
			}
		}

//		Map<Integer, Date> leafID2DateMap = leavesMarginDate.getLeafID2DateMap();
//
//		int leaveSize=leavesWithoutOutgroup.size();
//		for (GraphicsNode nn : leavesWithoutOutgroup) {
//
////			// 这个叶子节点的突变后状态列表
////			List<StateAfterMutation> leafStateAfterMutations = nodeID2ListOfStateAfterMutations.get(nn.getID());
////
////			List<StateAfterMutation> rootStateAfterMutations = new ArrayList<StateAfterMutation>();
//
////			/**
////			 * yudalang: 注意，过滤之后之后内节点就会变成叶子。这个时候就会造成 list为空！这个和collapse不同。 那个在循环的时候已经考虑到了。
////			 */
////			if (leafStateAfterMutations == null) {
////				continue;
////			}
////
////			// 通过把状态转换成突变，来实现del合并
////			List<IMutation4Rec> mutation = MutationOperator.inferMutationsOfTwoListsOfStateAfterMutations(
////					rootStateAfterMutations, leafStateAfterMutations, getRefGenome());
//
//			List<IMutation4Rec> mutation = nodeID2ListOfMutationsMap.get(nn.getID());
//
//			boolean isLeaf = nn.getChildCount() == 0 ? true : false;
//			for (IMutation4Rec mut : mutation) {
//
//				if (mut.getPosition() == position) {// 判断是否是该位置的突变
//
//					Date date = leafID2DateMap.get(nn.getID());
//					if (date != null) {
//
//						if (!mutatedState2dateMap.containsKey(mut)) {// 看已有map中是否有该突变了
//							List<Date> ret = new ArrayList<Date>(leaveSize);
//							ret.add(date);
//							mutatedState2dateMap.put(mut, ret);
//						} else {// 如果该map中已经有该突变了
//							mutatedState2dateMap.get(mut).add(date);
//						}
//					} else {
//						if (isLeaf) {
//							// 如果是叶子，但没有日期信息，则报内部错误提示
//							System.err.println(
//									getClass() + " internal error! In getMutatedLeavesDateWithoutOG()" + nn.getCGBID());
//						}
//					}
//				}
//			}
//
//		}
		return mutatedState2dateMap;

	}

	/**
	 * 
	 * 重写了这个方法，返回值更改为某一位置的突变后状态对应有该状态的叶子的时间组成的List的Map，区分了一个位置的不同的突变状态，以方便在计算选择系数时分开计算不同状态
	 * 
	 * @title getMutatedLeavesDateWithoutOG
	 * @createdDate 2020-10-16 10:08
	 * @lastModifiedDate 2020-10-16 10:08
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param position
	 * @return
	 * @return Map<String,List<Date>>
	 */
	public Map<String, List<LocalDate>> getMutatedLeavesDateWithoutOG(int position) {
		Map<String, List<LocalDate>> mutatedState2dateMap = new HashMap<>();

		List<GraphicsNode> leavesWithoutOutgroup = getLeavesWithoutOutgroup();

		Map<Integer, LocalDate> leafID2DateMap = leavesMarginDate.getLeafID2DateMap();

		for (GraphicsNode nn : leavesWithoutOutgroup) {

			List<StateAfterMutation> list = nodeID2ListOfStateAfterMutations.get(nn.getCGBIDInstance());
			/**
			 * yudalang: 注意，过滤之后之后内节点就会变成叶子。这个时候就会造成 list为空！这个和collapse不同。 那个在循环的时候已经考虑到了。
			 */
			if (list == null) {
				continue;
			}

			boolean isLeaf = nn.getChildCount() == 0 ? true : false;
			for (StateAfterMutation state : list) {
				String mutatedStateString = state.getInsutePlaceState() + state.getInsertionState();
				if (state.getPosition() == position) {// 判断是否是该位置的突变
					LocalDate date = leafID2DateMap.get(nn.getID());
					if (date != null) {
						if (!mutatedState2dateMap.containsKey(mutatedStateString)) {// 看已有map中是否有该突变后状态了
							List<LocalDate> ret = new ArrayList<>(leavesWithoutOutgroup.size());
							ret.add(date);
							mutatedState2dateMap.put(mutatedStateString, ret);
						} else {// 如果该map中已经有该突变了
							mutatedState2dateMap.get(mutatedStateString).add(date);
						}
					} else {
						if (isLeaf) {
							System.err.println(
									getClass() + " internal error! In getMutatedLeavesDateWithoutOG()" + nn.getID());
						}
					}
				}
			}

		}
		return mutatedState2dateMap;

	}

	/**
	 * 
	 * 传入一个突变状态对应带有该突变状态的叶子的时间的List的Map.计算总频率，并返回。
	 * 
	 * @title calculateSumFreq
	 * @createdDate 2020-10-21 20:17
	 * @lastModifiedDate 2020-10-21 20:17
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param mutatedSate2DateMap
	 * @return
	 * @return double
	 */
	public double calculateSumFreq(Map<String, List<LocalDate>> mutatedSate2DateMap) {
		double sumFreq = 0;

		// 获取对应的position的每天发生该位置突变的数量，存入double[] mutatedCountss
		List<LocalDate> mutatedDates = new ArrayList<>();

		for (Entry<String, List<LocalDate>> entry : mutatedSate2DateMap.entrySet()) {
			mutatedDates.addAll(entry.getValue());
		}

		// 计算总突变频率,要加上每一天的
		double totalcount = getTotalLeavesDateWithoutOG().size();
		int mutatedCount = mutatedDates.size();
		sumFreq = mutatedCount / totalcount;
		return sumFreq;
	}

	/**
	 * <pre>
	 *  需要传入突变状态对应带有该突变状态的叶子的时间列表的Map
	 * 根据 日期计算某一位置的突变频率
	 * 返回各个时间段对应的突变频率
	 * 这个方法和getMutatedState2Frequency()方法的区别是：该方法获得的结果不区分突变状态，为总的频率变化
	 * getMutatedState2Frequency()方法获得的是该位点不同的突变状态对应的突变频率变化。
	 * </pre>
	 * 
	 * @title getOnePositionMutationFrequencyByDate
	 * @createdDate
	 * @lastModifiedDate 2020-10-21 20:26
	 * @author yjn
	 * 
	 * @param mutatedSate2DateMap
	 * @return
	 * @return TwoTuple<double[],Double>
	 */
	public double[] getOnePositionMutationFrequencyByDate(Map<String, List<LocalDate>> mutatedSate2DateMap) {
		// 将叶子对应的日期按照每天进行计数统计
		double[] totalCountss = getsampleCountEveryday();

		// 获取对应的position的每天发生该位置突变的数量，存入double[] mutatedCountss
		List<LocalDate> mutatedDates = new ArrayList<>();

		for (Entry<String, List<LocalDate>> entry : mutatedSate2DateMap.entrySet()) {
			mutatedDates.addAll(entry.getValue());
		}

		double[] mutatedCountss = getMutationCountWithTimeInterval(mutatedDates, splitingDatesWithGivenInterval(1));

		// 以5天为单位进行合并，同时以step为1进行窗口滑动
		int pointSize = totalCountss.length;
		double[] adjustTotal = new double[pointSize - 4];
		double[] adjustMut = new double[pointSize - 4];

		int externalAddNum = 0;
		for (int i = 2; i < pointSize - 2; i++) {
			for (int j = i - 2; j < i + 3; j++) {
				adjustTotal[i - 2] = adjustTotal[i - 2] + totalCountss[j];
				adjustMut[i - 2] = adjustMut[i - 2] + mutatedCountss[j];
//				while(adjustTotal[i-2]<20&&i>(3+externalAddNum)&&i+3+externalAddNum<pointSize&&i>pointSize-10) {
//					adjustTotal[i-2]=adjustTotal[i-2]+totalCountss[i-3-externalAddNum]+totalCountss[i+3+externalAddNum];
//					adjustMut[i-2]=adjustMut[i-2]+totalCountss[i-3-externalAddNum]+totalCountss[i+3+externalAddNum];
//					externalAddNum++;
//				}
			}
		}

		// 存放频率
		double[] freq = new double[pointSize - 4];
		int length = adjustMut.length;
		for (int i = 0; i < length; i++) {

			freq[i] = adjustMut[i] / adjustTotal[i];
		}

		return freq;
	}

	private List<LocalDate> getSplitedDatesWithOneDayInterval() {
		if (splitedDateWithOneDayInterval == null) {
			splitedDateWithOneDayInterval = splitingDatesWithGivenInterval(1);
		}
		return splitedDateWithOneDayInterval;
	}

	/**
	 * <pre>
	 * 需要传入突变状态对应带有该突变状态的叶子的时间列表的Map.最后返回的为突变状态对应一个TwoTuple.
	 * 第一个值为第一次出现这个突变的时间，为中心对应的频率值的index。如果是第一第二天就出现，择还是取index=0.
	 * 第二个值为频率的变化
	 * 该方法用于选择系数的计算
	 * 
	 * </pre>
	 * 
	 * @title getMutatedState2Frequency
	 * @createdDate 2020-10-20 19:48
	 * @lastModifiedDate 2020-10-20 19:48
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param mutatedSate2DateMap
	 * @return
	 * @return Map<String,double[]>
	 */
	public Map<IMutation4Rec, TwoTuple<Integer, double[]>> getMutatedState2Frequency(
			Map<IMutation4Rec, List<LocalDate>> mutatedSate2DateMap) {
		Map<IMutation4Rec, TwoTuple<Integer, double[]>> mutatedState2FrequencyMap = new HashMap<IMutation4Rec, TwoTuple<Integer, double[]>>();

		// 将叶子对应的日期按照时间区段进行计数统计
		double[] totalCountss = getsampleCountEveryday();

		// 获取对应的position的每个时间区段发生该位置突变的数量，存入double[] mutatedCountss

		// 对于每一个突变后状态计算频率
		for (Entry<IMutation4Rec, List<LocalDate>> entry : mutatedSate2DateMap.entrySet()) {
			double[] mutatedCountss = getMutationCountWithTimeInterval(entry.getValue(),
					getSplitedDatesWithOneDayInterval());
			Integer mutateStartIndex = mutatedCountss.length - 5;
			boolean isStart = false;
			if (mutatedCountss[0] > 0 | mutatedCountss[1] > 0) {
				mutateStartIndex = 0;
				isStart = true;
			}

			// 以5天为单位进行合并，同时以step为1进行窗口滑动
			int daySize = totalCountss.length;
			double[] adjustTotal = new double[daySize - 4];
			double[] adjustMut = new double[daySize - 4];
			for (int i = 2; i < daySize - 2; i++) {
				if (mutatedCountss[i] > 0 & !isStart) {
					mutateStartIndex = i - 2;
					isStart = true;
				}
				for (int j = i - 2; j < i + 3; j++) {
					adjustTotal[i - 2] = adjustTotal[i - 2] + totalCountss[j];
					adjustMut[i - 2] = adjustMut[i - 2] + mutatedCountss[j];
				}
			}

			// 存放频率
			double[] freq = new double[daySize - 4];
			int length = adjustMut.length;
			for (int i = 0; i < length; i++) {

				freq[i] = adjustMut[i] / adjustTotal[i];
			}
			mutatedState2FrequencyMap.put(entry.getKey(), new TwoTuple<Integer, double[]>(mutateStartIndex, freq));
		}

		return mutatedState2FrequencyMap;
	}

	public GraphicsNode getRoot() {
		return root;
	}
}
