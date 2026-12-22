package egps.module.ncov.calculator.nonneutralevo;


import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.math3.distribution.PoissonDistribution;

import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.tree.GraphicsNode;

/**
 * 筛选长时间没发生突变的sample
 * 
 * @title CountLongTimeNoMutationSample
 * @createdDate 2020-12-11 11:11
 * @lastModifiedDate 2020-12-11 11:11
 * @author yjn
 * @since 1.7
 * 
 */
public class CountLongTimeNoMutationSample {

	int longTimeNoMutationSampleNum = 0;
	final long timeUnit = 1000 * 3600 * 24 * 1L;
	DateTimeFormatter sdf = DateTimeFormatter.ofPattern("yy/MM/dd");
	double mutationRate;
	int length = 29700;

	public CountLongTimeNoMutationSample(double mutationRate) {
		this.mutationRate = mutationRate;
	}

	/**
	 * 
	 * 筛选给定时间内没有发生突变的样本，需传入一个时间长度（单位为天）
	 * 
	 * @title countNoMutationSample
	 * @createdDate 2020-12-11 11:13
	 * @lastModifiedDate 2020-12-11 11:13
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	public List<LongTimeNoMutationRecord> countNoMutationSample(int noMutationTime, GraphicsNode root) {
		List<LongTimeNoMutationRecord> recordList = new ArrayList<>();

		List<Double> allPValue = new ArrayList<Double>();
		int count = 0;
		List<GraphicsNode> leaves = new ArrayList<GraphicsNode>();
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getChildCount() == 0) {
				leaves.add(node);
			}
		});
		for (GraphicsNode node : leaves) {
			if (!node.isOutgroup()) {// 如果不是外群，进行回溯
//				System.out.println("正在判断"+node.getAccessionNumber());
				int mutCount = 0;
				int time = 0;
				double pValue = 0;

				GraphicsNode temp = node;

				if (temp.getMutations() != null) {
					mutCount = temp.getMutations().size();
				}

				while (temp.getParentCount() != 0 && mutCount == 0) {
					time = time + getTime2Parent(temp);

					temp = (GraphicsNode) temp.getParent();

					if (temp.getMutations() != null) {
						mutCount = mutCount + temp.getMutations().size();
					}
				}

				if (time >= noMutationTime) {
					LocalDate localDate = node.getLocalDate();
//					Calendar calendar = Calendar.getInstance();
//					calendar.setTime(node.getDate());
//					calendar.add(calendar.DATE, -time);
//					Date startDate = calendar.getTime();

					LocalDate startDate = localDate.minusDays(time);

					PoissonDistribution poissonDistribution = new PoissonDistribution(
							mutationRate * time * length / 365);
					pValue = poissonDistribution.cumulativeProbability(0);

					// 设置recordList
					LongTimeNoMutationRecord record = new LongTimeNoMutationRecord();
					record.setAccessionNum(node.getAccessionNumber());
					record.setIsolate(node.getName());
					record.setCountryName(node.getCountryName());
					record.setProvince(node.getProvince());
					record.setSampleDate(node.getLocalDate());
					record.setStartDate(startDate);
					record.setTime(time);
					record.setpValue(pValue);

					if (pValue < 0.05) {
						recordList.add(record);
						allPValue.add(record.getpValue());
					}

					count++;

//					System.out.println(node.getAccessionNumber()+'\t'+node.getCountryName()+'\t'+node.getProvince()+'\t'+sdf.format(node.getDate())+'\t'+sdf.format(startDate)+'\t'+time+'\t'+pValue);
				}

			}

		}

		int length = allPValue.size();
		double[] p = new double[length];
		for (int i = 0; i < length; i++) {
			p[i] = allPValue.get(i);
		}
// 

		PValueCorrection pValueCorrection = new PValueCorrection();
		double[] q = pValueCorrection.pAdjust(p, "bh", leaves.size());
		for (int i = 0; i < length; i++) {
			recordList.get(i).setAdjustP(q[i]);
//		 System.out.println(p[i]+"\t"+q[i]+"\t"+recordList.get(i).getpValue()+"\t"+recordList.get(i).getAdjustP());
		}
//		System.out.println("count:"+count);

		List<LongTimeNoMutationRecord> adjustPSelectList = new ArrayList<>();
		for (LongTimeNoMutationRecord temp : recordList) {
			if (temp.getAdjustP() < 0.05) {
				adjustPSelectList.add(temp);
			}
		}

		return adjustPSelectList;
	}

	private int getTime2Parent(GraphicsNode node) {
		int time;
		if (node.getLocalDate() == null || node.getParentCount() == 0
				|| ((GraphicsNode) node.getParent()).getLocalDate() == null
				|| ((GraphicsNode) node.getParent()).getLocalDate() == null) {
			time = 0;
		} else {
			LocalDate parentDate = ((GraphicsNode) node.getParent()).getLocalDate();
			LocalDate date = node.getLocalDate();

			time = (int) ChronoUnit.DAYS.between(parentDate, date);
		}
		return time;
	}

}
