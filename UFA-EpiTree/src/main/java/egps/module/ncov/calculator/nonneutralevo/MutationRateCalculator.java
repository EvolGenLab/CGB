package egps.module.ncov.calculator.nonneutralevo;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.mutable.MutableLong;
import org.apache.commons.math3.distribution.PoissonDistribution;
import org.apache.commons.math3.stat.regression.SimpleRegression;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.Tuple;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeLayoutProperties;

/**
 * 存放计算突变速率的相关信息的方法的类
 * 
 * @author yjn
 *
 */
public class MutationRateCalculator {

	boolean debug = false;
	private SarsCov2ViewerController controller;
	/**
	 * 存放全局的树的位置对应的突变数的map
	 */
	private Map<Integer, Integer> position2countMap4globalTree;
	private Map<Integer, Integer> position2countMap4currentTree;
	private double dayCount4currentTree;
	private double dayCount4globalTree;
	private final double msPerYear = 1000 * 3600 * 24 * 1L;

	public MutationRateCalculator(SarsCov2ViewerController controller) {
		this.controller = controller;

	}

//	/**
//	 * 传入要计算的树的根节点，区间的起始位置和终止位置
//	 * @param root
//	 * @param regionStart
//	 * @param regionEnd
//	 */
//	public double MutationRateCalculat(GraphicsNode root,int regionStart,int regionEnd) {
//		double mutationRate=0;
//		int regionLength=regionEnd-regionStart;
//		
//
//	
//		return mutationRate;
//	}
//	
//	
//	
//	/**
//	 * 产生突变速率分析表格中的每一条记录
//	 * @return
//	 */
//	public MutationRateRecord generateMutationRateRecord() {
//		MutationRateRecord record=new MutationRateRecord();
//		
//		return record;
//	}
//	

	/**
	 * 计算global tree的position2countMap（位置对应的突变数map）和TreeDayLength
	 */
	public void set4GlobalTree() {
		// 全局mutation的属性
		GraphicsNode root = controller.getOriginalRootNode();
		position2countMap4globalTree = new HashMap<>(8192);

		Tuple<Integer> tuple = new Tuple<Integer>(null);
		tuple.setElement(0);

		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			List<IMutation4Rec> mutation = node.getMutations();
			if (mutation != null) {
				for (IMutation temp : mutation) {
					IMutation4Rec mm = (IMutation4Rec) temp;
					if (!mm.isRecFlag()) {
						tuple.setElement(tuple.getElement() + 1);
						int pos = mm.getPosition();
						Integer integer = position2countMap4globalTree.get(pos);
						if (integer == null) {
							position2countMap4globalTree.put(pos, 1);
						} else {
							position2countMap4globalTree.put(pos, ++integer);
						}
					}

				}
			}
		});
		dayCount4globalTree = getTreeDayLength(root);

		if (debug) {
			System.out.println("除去重组后剩下的：" + tuple.getElement());
			System.out.println("daylength" + dayCount4globalTree);
		}

	}

	/**
	 * 计算current tree的position2countMap（位置对应的突变数map）和TreeDayLength
	 */
	protected void set4CurrentTree() {
		// 获取当前的树的根
//		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();
//		GraphicsNode root = treeLayoutProperties.getRoot();

		// ============================设定一个内节点为根，用于分析
		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();
		GraphicsNode globalRoot = treeLayoutProperties.getRoot();
		List<GraphicsNode> temp = new ArrayList<GraphicsNode>();

		TreeOperationUtil.recursiveIterateTreeIF(globalRoot, node -> {
			if (node.getCGBID() != null) {
				String idString = node.getCGBID();
				if (idString.equals("CGB45225.51119")) {
					temp.add(node);
				}
			}
		});

		GraphicsNode root;
		if (temp.size() == 0) {
			System.out.println("not find");
			root = globalRoot;
		} else {
			root = temp.get(0);
		}

		// ================================

		// 计算新的position2countMap4currentTree
		position2countMap4currentTree = new HashMap<>(8192);
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			List<IMutation4Rec> mutation = node.getMutations();
			if (mutation != null) {
				for (IMutation gg : mutation) {
					IMutation4Rec mm = (IMutation4Rec) gg;
					if (!mm.isRecFlag()) {
						int pos = mm.getPosition();
						Integer integer = position2countMap4currentTree.get(pos);
						if (integer == null) {
							position2countMap4currentTree.put(pos, 1);
						} else {
							position2countMap4currentTree.put(pos, ++integer);
						}
					}
				}
			}
		});

		// 计算TreeDayLength
		dayCount4currentTree = getTreeDayLength(root);
	}

	/**
	 * 传入树的根，返回这颗树的累计时间（day）
	 * 
	 * @param root
	 * @return
	 */
	protected double getTreeDayLength(GraphicsNode root) {

		MutableLong tuple = new MutableLong();
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (!(node.getLocalDate() == null || node.getParentCount() == 0
					|| ((GraphicsNode) node.getParent()).getLocalDate() == null
					|| ((GraphicsNode) node.getParent()).getLocalDate() == null)) {

				LocalDate parentDate = ((GraphicsNode) node.getParent()).getLocalDate();
				LocalDate date = node.getLocalDate();

				long between = ChronoUnit.DAYS.between(parentDate, date);
				tuple.add(between);

			}

		});
		return tuple.longValue();
	}

	private static final LocalDate referencedTime = LocalDate.of(2019, 12, 1);

	public int day2CertainDay(GraphicsNode node) {

		LocalDate date = node.getLocalDate();

		long between = ChronoUnit.DAYS.between(referencedTime, date);
		return (int) between;
	}

	/**
	 * 
	 * 新的回归的方式计算全局树的突变速率
	 * 
	 * @title mutationRate4GlobalTree
	 * @createdDate 2020-12-21 15:34
	 * @lastModifiedDate 2020-12-21 15:34
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param regionStart
	 * @param regionEnd
	 * @return void
	 */
	public double mutationRate4GlobalTree(int regionStart, int regionEnd) {
		SimpleRegression regression = new SimpleRegression();
		GraphicsNode root = controller.getOriginalRootNode();
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getChildCount() == 0 && !node.isOutgroup()) {
				int day = day2CertainDay(node);
				int lineageSpecificMuts = 0;
				List<IMutation> mutList = NodeMutationOperator.getAllMutationsFromRoot(node);
				for (IMutation temp : mutList) {
					IMutation4Rec mut = (IMutation4Rec) temp;
					if (!mut.isRecFlag() && mut.getPosition() >= regionStart && mut.getPosition() <= regionEnd) {
						lineageSpecificMuts++;
					}
				}
				regression.addData(day, lineageSpecificMuts);
				System.out.println(day + "\t" + lineageSpecificMuts);
			}
		});

		int geneLength = regionEnd - regionStart + 1;
		double mutRatePerDayPerGenome = regression.getSlope();
		double mutRatePerSitePerYear = mutRatePerDayPerGenome / geneLength * 365.0;
		return mutRatePerSitePerYear;
	}

	/**
	 * 
	 * 新的回归的方式计算当前树的突变速率
	 * 
	 * @title mutationRate4CurrentTree
	 * @createdDate 2020-12-21 15:37
	 * @lastModifiedDate 2020-12-21 15:37
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public double mutationRate4CurrentTree(int regionStart, int regionEnd) {
		// =============计算传入的某个内节点下的子树，分析用
//		System.out.println(regionStart+"\t"+regionEnd);
		SimpleRegression regression = new SimpleRegression();

		// 获取某一内节点
		TreeLayoutProperties treeLayoutProperties = controller.getTreeLayoutProperties();
		GraphicsNode globalRoot = treeLayoutProperties.getRoot();
		List<GraphicsNode> temp = new ArrayList<GraphicsNode>();

		TreeOperationUtil.recursiveIterateTreeIF(globalRoot, node -> {
			if (node.getCGBID() != null) {
				String idString = node.getCGBID();
				if (idString.equals("CGB38716.43146")) {
					temp.add(node);
				}
			}
		});

		GraphicsNode root;
		if (temp.size() == 0) {
			System.out.println("not find");
			root = globalRoot;
		} else {
			root = temp.get(0);
		}

		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getChildCount() == 0 && !node.isOutgroup()) {
				int day = day2CertainDay(node);
				int lineageSpecificMuts = 0;
				List<IMutation4Rec> mutList = NodeMutationOperator.getAllMutationsFromInternalNode(root, node);
				for (IMutation m : mutList) {
					IMutation4Rec mut = (IMutation4Rec) m;
					if (!mut.isRecFlag() && mut.getPosition() >= regionStart && mut.getPosition() <= regionEnd) {
						lineageSpecificMuts++;
					}
				}
//				System.out.println(day+"\t"+lineageSpecificMuts);
				regression.addData(day, lineageSpecificMuts);
			}
		});

		System.out.println();

		// ===========面板应使用的，传入的是根节点
//		SimpleRegression regression = new SimpleRegression();
//		GraphicsNode root=controller.getTreeLayoutProperties().getRoot();
//		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
//			if(node.getChildCount()==0&&!node.isOutgroup()) {
//				int day=day2root(controller.getTreeLayoutProperties().getRoot(), node);
//				int lineageSpecificMuts = 0;
//				List<Mutation> mutList=MutationOperator.getAllMutationsFromRoot(node);
//				for(Mutation mut:mutList) {
//					if(!mut.isRecFlag()&&mut.getPosition()>=regionStart&&mut.getPosition()<=regionEnd) {
//						lineageSpecificMuts++;
//					}
//				}
//				regression.addData(day, lineageSpecificMuts);
//			}
//		});
//		

		// ========
		int geneLength = regionEnd - regionStart + 1;
		double mutRatePerDayPerGenome = regression.getSlope();
		double mutRatePerSitePerYear = mutRatePerDayPerGenome / geneLength * 365.0;
		return mutRatePerSitePerYear;
	}

//	/**
//	 * 传入已经赋值好位置的List<MutationRateRecord>,计算当前树和全局树的mutation rate 一个新版本的计算方式
//	 * 
//	 * @param records
//	 */
//	public void calculateMutationRat4allRecords(List<MutationRateRecord> records, boolean isLess) {
//		GraphicsNode root=controller.getTreeLayoutProperties().getRoot();
//		dayCount4currentTree = getTreeDayLength(root);
//		// 计算每条record的两个mutation rate
//		for (MutationRateRecord mutationRateRecord : records) {
//			int regionStart = mutationRateRecord.getRegionStart();
//			int regionEnd = mutationRateRecord.getRegionEnd();
//			int length = regionEnd - regionStart + 1;
//
//			double global = mutationRate4GlobalTree(regionStart, regionEnd);
//			double current = mutationRate4CurrentTree(regionStart, regionEnd);
//
//			mutationRateRecord.setMutationRate4CurrentTree(current);
//			mutationRateRecord.setMutationRate4GlobalTree(global);
//
//			// 计算p-value
//
////			System.out.println("k:"+(int) (current * dayCount4currentTree * length/365));
////			long startTime = System.currentTimeMillis();    //获取开始时间
////			System.out.println("mutcount"+global * dayCount4currentTree * length / 365);
//
//			if (global * dayCount4currentTree * length / 365 >0) {
//				PoissonDistribution poissonDistribution = new PoissonDistribution(
//						global * dayCount4currentTree * length / 365);
//
//				double cumulativeProbability = poissonDistribution
//						.cumulativeProbability((int) (current * dayCount4currentTree * length / 365));
//
////			long endTime = System.currentTimeMillis();    //获取结束时间
////			System.out.println("PoissonDistribution运行时间：" + (endTime - startTime) + "ms");  
//				if (isLess) {
//					mutationRateRecord.setPvalue(cumulativeProbability);
//
//					// 设置显著性
//					if (cumulativeProbability < 0.05) {
//						mutationRateRecord.setSignificance("Yes");
//					} else {
//						mutationRateRecord.setSignificance("No");
//					}
//				} else {
//					mutationRateRecord.setPvalue(1 - cumulativeProbability);
//
//					// 设置显著性
//					if ((1 - cumulativeProbability) < 0.05) {
//						mutationRateRecord.setSignificance("Yes");
//					} else {
//						mutationRateRecord.setSignificance("No");
//					}
//				}
//			}
////			mutationRateRecord.setPvalue(getP_slowEvol(global * dayCount4currentTree * length/365, (int) (current * dayCount4currentTree * length/365)));
////			System.out.println("PoissonDistribution的p"+cumulativeProbability);
////			startTime = System.currentTimeMillis();    //获取开始时间
////			System.out.println("getP_slowEvol的p:"+getP_slowEvol(global * dayCount4currentTree * length/365, (int) (current * dayCount4currentTree * length/365)));
////			endTime = System.currentTimeMillis();    //获取结束时间
////			System.out.println("getP_slowEvol运行时间：" + (endTime - startTime) + "ms");  
//		}
//	}

	/**
	 * 传入已经赋值好位置的List<MutationRateRecord>,计算当前树和全局树的mutation rate
	 * 
	 * @param records
	 */
	public void calculateMutationRat4allRecords(List<MutationRateRecord> records, boolean isLess) {
		// 更新current tree计算mutation rate需要的信息
		set4CurrentTree();
		// 计算每条record的两个mutation rate
		for (MutationRateRecord mutationRateRecord : records) {
			int regionStart = mutationRateRecord.getRegionStart();
			int regionEnd = mutationRateRecord.getRegionEnd();
			int length = regionEnd - regionStart + 1;
			int globalCount = 0, currentCount = 0;

			for (int i = regionStart; i <= regionEnd; i++) {
				Integer integer = position2countMap4globalTree.get(i);
				if (integer != null) {
					globalCount += integer;
				}

				Integer integer1 = position2countMap4currentTree.get(i);
				if (integer1 != null) {
					currentCount += integer1;
				}
			}

			double global = globalCount * 365.0 / length / dayCount4globalTree;
			double current = currentCount * 365.0 / length / dayCount4currentTree;

			// ====分析时用到的数据输出
//			System.out.println(regionStart+"\t"+regionEnd+"\t"+currentCount+"\t"+dayCount4currentTree);

			mutationRateRecord.setMutationRate4CurrentTree(current);
			mutationRateRecord.setMutationRate4GlobalTree(global);

			// 计算p-value

//			System.out.println("k:"+(int) (current * dayCount4currentTree * length/365));
//			long startTime = System.currentTimeMillis();    //获取开始时间
			if (global * dayCount4currentTree * length / 365 != 0) {
				PoissonDistribution poissonDistribution = new PoissonDistribution(
						global * dayCount4currentTree * length / 365);

				double cumulativeProbability = poissonDistribution
						.cumulativeProbability((int) (current * dayCount4currentTree * length / 365));

//			long endTime = System.currentTimeMillis();    //获取结束时间
//			System.out.println("PoissonDistribution运行时间：" + (endTime - startTime) + "ms");  
				if (isLess) {
					mutationRateRecord.setPvalue(cumulativeProbability);

					// 设置显著性
					if (cumulativeProbability < 0.05) {
						mutationRateRecord.setSignificance("Yes");
					} else {
						mutationRateRecord.setSignificance("No");
					}
				} else {
					mutationRateRecord.setPvalue(1 - cumulativeProbability);

					// 设置显著性
					if ((1 - cumulativeProbability) < 0.05) {
						mutationRateRecord.setSignificance("Yes");
					} else {
						mutationRateRecord.setSignificance("No");
					}
				}
			}
//			mutationRateRecord.setPvalue(getP_slowEvol(global * dayCount4currentTree * length/365, (int) (current * dayCount4currentTree * length/365)));
//			System.out.println("PoissonDistribution的p"+cumulativeProbability);
//			startTime = System.currentTimeMillis();    //获取开始时间
//			System.out.println("getP_slowEvol的p:"+getP_slowEvol(global * dayCount4currentTree * length/365, (int) (current * dayCount4currentTree * length/365)));
//			endTime = System.currentTimeMillis();    //获取结束时间
//			System.out.println("getP_slowEvol运行时间：" + (endTime - startTime) + "ms");  
		}
	}

	protected double getP_slowEvol(double expectedNumOfMutations, int obsNumOfMutations) {
		double logNeutralRate = Math.log(expectedNumOfMutations);
		double cuvP = 0;
		for (int k = 0; k <= obsNumOfMutations; k++) {
			double temp = k * logNeutralRate - expectedNumOfMutations - getFactorialLog(k);
			cuvP += Math.exp(temp);
		}

		return cuvP;
	}

	protected double getFactorialLog(int k) {
		double factorialLog = 0;
		for (int i = 1; i < k + 1; i++) {
			factorialLog = factorialLog + Math.log(i);
		}
		return factorialLog;
	}

}
