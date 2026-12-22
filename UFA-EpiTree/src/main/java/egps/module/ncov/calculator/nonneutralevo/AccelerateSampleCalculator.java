package egps.module.ncov.calculator.nonneutralevo;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.FileUtils;
import org.apache.commons.math3.distribution.PoissonDistribution;

import com.alibaba.fastjson.JSON;

import egps.common.model.datatransfer.Tuple;
import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.translation.CDSRecord;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.util.tree.TreePropertyCalculator;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.readonlydata.BasicNeedDataObtainer;

/**
 * 氨基酸突变加速的计算类
 * 
 * @title AAmutAccelerateCalculator
 * @createdDate 2020-12-30 14:50
 * @lastModifiedDate 2020-12-30 14:50
 * @author yjn
 * @since 1.7
 * 
 */
public class AccelerateSampleCalculator {

	private SarsCov2ViewerController controller;
	final long timeUnit = 1000 * 3600 * 24 * 1L;
	DateTimeFormatter sdf = DateTimeFormatter.ofPattern("yy/MM/dd");
	List<CDSRecord> cdsRecords;
	DecimalFormat df1 = new DecimalFormat("0.####E0");
	/**
	 * 记录选择区域对应的核酸区间的起始
	 */
	int startRegion;
	/**
	 * 记录选择区域对应的核酸区间的结束
	 */
	int endRegion;
	double mutationRate;
	List<TwoTuple<String, String>> mutationRateValues;
	Map<String, List<NtAndAAMutation>> leaf2AccumulateAAmut;

	public AccelerateSampleCalculator(SarsCov2ViewerController controller) {
		this.controller = controller;
		BasicNeedDataObtainer basicNeedDataObtainer = new BasicNeedDataObtainer();
		cdsRecords = basicNeedDataObtainer.getCDSRecords();
		mutationRateValues = controller.getMutationRateValues();

	}

	public AccelerateSampleCalculator() {

	}

	private int getTime2Parent(GraphicsNode node) {
		int time;
		if (node.getLocalDate() == null || node.getLocalDate().equals(null) || node.getParentCount() == 0
				|| ((GraphicsNode) node.getParent()).getLocalDate() == null
				|| ((GraphicsNode) node.getParent()).getLocalDate() == null) {
			time = 0;
		} else {
			LocalDate parentDate = ((GraphicsNode) node.getParent()).getLocalDate();
			LocalDate date = node.getLocalDate();

			time = (int) (ChronoUnit.DAYS.between(parentDate, date));
		}
		return time;
	}

	private int getTime2Root(GraphicsNode node, GraphicsNode root) {
		int time;
		LocalDate rootDate = root.getLocalDate();
		LocalDate date = node.getLocalDate();
		time = (int) (ChronoUnit.DAYS.between(rootDate, date));
		return time;
	}

	/**
	 * <pre>
	 * 计算每一枝的平均突变数进行检测,是现在加速进化面板采用的方法
	 * timeThreshold为枝长筛选阈值，低于这个长度的枝不检测
	 * 该方法要用到aaMutAccelerate.json这个文件
	 * 
	 *如果不显示氨基酸的记录，就可以不使用这个json文件
	 * </pre>
	 * 
	 * @title detectAccelerateBranch
	 * @createdDate 2021-01-06 19:48
	 * @lastModifiedDate 2021-01-06 19:48
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param root
	 * @param CDSName
	 * @return
	 * @return List<AAmutAccelerateSampleRecord>
	 */
	public List<AccelerateSampleRecord> detectAccelerateBranch(int timeThreshold, GraphicsNode root, String CDSName) {

		// 获取mutationRate
		try {
			if (CDSName.equals("ORF1ab")) {
				double mutationRate4a = (double) df1.parse(mutationRateValues.get(1).second);
				double mutationRate4b = (double) df1.parse(mutationRateValues.get(2).second);
				mutationRate = (mutationRate4a * (13468 - 265) + mutationRate4b * (21555 - 13467)) / (21555 - 265);
			} else if (CDSName.equals("Global")) {
				mutationRate = (double) df1.parse(mutationRateValues.get(0).second);
			} else {
				for (TwoTuple<String, String> mutRateValue : mutationRateValues) {
					if (mutRateValue.first.equalsIgnoreCase(CDSName)) {
						mutationRate = (double) df1.parse(mutRateValue.second);
					}
				}
			}
		} catch (ParseException e2) {

			e2.printStackTrace();
		}

		// 获取选择的区间对应的核酸起止位置
		if (CDSName.equals("Global")) {
			startRegion = 100;
			endRegion = 29800;
		} else if (CDSName.equals("ORF1ab")) {
			for (CDSRecord cdsRecord : cdsRecords) {
				if (cdsRecord.getName().equals("ORF1a")) {
					startRegion = cdsRecord.getRegionOfCDS().get(0).first;
				}
				if (cdsRecord.getName().equals("ORF1b")) {
					endRegion = cdsRecord.getRegionOfCDS().get(0).second;
				}
			}
		} else {
			for (CDSRecord cdsRecord : cdsRecords) {
				if (cdsRecord.getName().equals(CDSName)) {
					startRegion = cdsRecord.getRegionOfCDS().get(0).first;
					endRegion = cdsRecord.getRegionOfCDS().get(0).second;
				}
			}
		}

		List<AccelerateSampleRecord> aaMutAccelerateSampleRecords = new ArrayList<AccelerateSampleRecord>();
		// 存下所有的p-value，以用于FDR校正
		List<Double> allPValue = new ArrayList<Double>();
		// FDR校正时用的n
		Tuple<Integer> pAdjustN = new Tuple<Integer>(0);

		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (!node.isOutgroup() && node.getParentCount() != 0 && node.getChildCount() != 0) {// 只检测内枝
//			if (!node.isOutgroup() && node.getParentCount() != 0) {//只要不是外群和root都检测
				// 时间
				int time = getTime2Parent(node);

				if (time > timeThreshold) {
					pAdjustN.setElement(pAdjustN.getElement() + 1);
				}
				// 核酸突变统计,给ntMutString赋值
				int ntCount = 0;
				String ntMutString = "[";
				if (node.getMutations() != null) {
					List<IMutation4Rec> mutations = node.getMutations();
					for (int i = 0; i < mutations.size(); i++) {
						if (mutations.get(i).getPosition() >= startRegion
								&& mutations.get(i).getPosition() <= endRegion) {
//							if(!mutations[i].isRecFlag()) {//如果要考虑重组标签
							ntCount++;
							ntMutString = ntMutString + mutations.get(i).getFullInformation() + ",";
//							}
						}
					}
					if (ntMutString.length() > 1) {
						ntMutString = ntMutString.substring(0, ntMutString.length() - 1) + "]";
					} else {
						ntMutString = "[]";
					}

					double ntPerday = 0;

					if (time != 0) {
						ntPerday = (double) ntCount / (double) time;

					}

					// 设置name信息,主要针对内节点
					String accessionNum = "";
					if (node.getChildCount() == 0) {
						accessionNum = node.getAccessionNumber();
					} else {
						GraphicsNode tmpNode = node;
						while (tmpNode.getChildCount() != 0) {
							tmpNode = (GraphicsNode) tmpNode.getFirstChild();
						}

						accessionNum += ("(" + tmpNode.getAccessionNumber() + ",");

						tmpNode = node;
						while (tmpNode.getChildCount() != 0) {
							tmpNode = (GraphicsNode) tmpNode.getLastChild();
						}

						accessionNum += tmpNode.getAccessionNumber() + ")";
					}

					// 给record赋值，只有有突变的，同时枝长满足时间阈值的才生成
					if (ntPerday != 0 && time > timeThreshold) {
						AccelerateSampleRecord aaMutAccelerateSampleRecord = new AccelerateSampleRecord();
						aaMutAccelerateSampleRecord.setAccessionNum(accessionNum);
						aaMutAccelerateSampleRecord.setNodeID(node.getCGBID());
						aaMutAccelerateSampleRecord.setIsolate(node.getName());
						aaMutAccelerateSampleRecord.setCountryName(node.getCountryName());
						aaMutAccelerateSampleRecord.setProvince(node.getProvince());
						aaMutAccelerateSampleRecord.setNtMutPerDay(ntPerday);

						aaMutAccelerateSampleRecord.setDaylength(time);

						aaMutAccelerateSampleRecord.setNtMutNum(ntCount);

						aaMutAccelerateSampleRecord.setNtMutString(ntMutString);
						aaMutAccelerateSampleRecord.setDescendantNum(TreePropertyCalculator.getLeafNumber(node));

//						Calendar calendar = Calendar.getInstance();
//						calendar.setTime(node.getDate());
//						Date endDate = calendar.getTime();
//						calendar.add(calendar.DATE, -time);
//						Date startDate = calendar.getTime();

						LocalDate localDate = node.getLocalDate();
						LocalDate minusDays = localDate.minusDays(time);

						aaMutAccelerateSampleRecord.setStartDate(minusDays);
						aaMutAccelerateSampleRecord.setEndDate(localDate);

						PoissonDistribution poissonDistribution = new PoissonDistribution(
								mutationRate * time * (endRegion - startRegion) / 365);
						double pValue = 1 - poissonDistribution.cumulativeProbability(ntCount);
						allPValue.add(pValue);
						aaMutAccelerateSampleRecord.setpValue(pValue);
						aaMutAccelerateSampleRecord.setAaMutPerDay(pValue);
						aaMutAccelerateSampleRecords.add(aaMutAccelerateSampleRecord);

					}

				}
			}

		});

		int length = allPValue.size();
		double[] p = new double[length];
		for (int i = 0; i < length; i++) {
			p[i] = allPValue.get(i);
		}
		System.out.println("branch num of branch length>10:" + pAdjustN.getElement());

		PValueCorrection pValueCorrection = new PValueCorrection();
		double[] q = pValueCorrection.pAdjust(p, "bh", pAdjustN.getElement());
//System.out.println("mutationRate:"+mutationRate);
//System.out.println("AccessionNum"+"\t"+"NtMutNum"+"\t"+"Daylength"+"\t"+"pValue"+"\t"+"AdjustP");
		for (int i = 0; i < length; i++) {
			aaMutAccelerateSampleRecords.get(i).setAdjustP(q[i]);
			AccelerateSampleRecord a = aaMutAccelerateSampleRecords.get(i);
//	 System.out.println(a.getAccessionNum()+"\t"+a.getNtMutNum()+"\t"+a.getDaylength()+"\t"+a.getpValue()+"\t"+a.getAdjustP());

		}

		Collections.sort(aaMutAccelerateSampleRecords);
//		judgeCorrectionBetweenGeneMut(root);

		return aaMutAccelerateSampleRecords;

	}

	/**
	 * 
	 * 使用氨基酸突变进行检测每枝有没有加速进化
	 * 
	 * @title detectAccelerateBranchWithAAmut
	 * @createdDate 2021-01-15 12:31
	 * @lastModifiedDate 2021-01-15 12:31
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param timeThreshold
	 * @param root
	 * @param CDSName
	 * @return
	 * @return List<AAmutAccelerateSampleRecord>
	 */
	public List<AccelerateSampleRecord> detectAccelerateBranchWithAAmut(int timeThreshold, GraphicsNode root,
			String CDSName) {

		// 从文件读取每枝带有的氨基酸突变
		Map<Integer, List<NtAndAAMutation>> nodeID2AAmutMap = new HashMap<Integer, List<NtAndAAMutation>>();
		NodeId2AAmutMap nodeId2AAmut = new NodeId2AAmutMap();
		File aaMutMap = new File("totalDoc/currentDATA/aaMutAccelerate/aaMutAccelerate.json");
		List<String> readLines;
		try {
			readLines = FileUtils.readLines(aaMutMap);
//			nodeID2AAmutMap = (Map<Integer,List<AAMutation>>) JSON.parse(readLines.get(0));
			nodeId2AAmut = JSON.parseObject(readLines.get(0), NodeId2AAmutMap.class);
			nodeID2AAmutMap = nodeId2AAmut.getNodeID2AAmutMap();
		} catch (IOException e1) {
			e1.printStackTrace();
		}

		// 从文件读取各CDS对应的氨基酸突变的速率
		Map<String, Double> CDS2aaMutRateMap = new HashMap<String, Double>();
		cdsName2AAmutRateMap aaMutRateMap = new cdsName2AAmutRateMap();
		File aaMutRate = new File("totalDoc/currentDATA/aaMutAccelerate/AAmutRate.json");
		List<String> readAAmutRate;
		try {
			readAAmutRate = FileUtils.readLines(aaMutRate);

			aaMutRateMap = JSON.parseObject(readAAmutRate.get(0), cdsName2AAmutRateMap.class);
			CDS2aaMutRateMap = aaMutRateMap.getCDS2aaMutRateMap();
		} catch (IOException e1) {
			e1.printStackTrace();
		}

		if (CDSName.equals("ORF1ab")) {
			double mutationRate4a = CDS2aaMutRateMap.get("ORF1a");
			double mutationRate4b = CDS2aaMutRateMap.get("ORF1b");
			mutationRate = (mutationRate4a * (13468 - 265) / 3 + mutationRate4b * (21555 - 13467) / 3)
					/ ((13468 - 265) / 3 + (21555 - 13467) / 3);
		} else {
			mutationRate = CDS2aaMutRateMap.get(CDSName);
		}

		// 获取选择的区间对应的核酸起止位置
		if (CDSName.equals("Global")) {
			startRegion = 100;
			endRegion = 29800;
		} else if (CDSName.equals("ORF1ab")) {
			for (CDSRecord cdsRecord : cdsRecords) {
				if (cdsRecord.getName().equals("ORF1a")) {
					startRegion = cdsRecord.getRegionOfCDS().get(0).first;
				}
				if (cdsRecord.getName().equals("ORF1b")) {
					endRegion = cdsRecord.getRegionOfCDS().get(0).second;
				}
			}
		} else {
			for (CDSRecord cdsRecord : cdsRecords) {
				if (cdsRecord.getName().equals(CDSName)) {
					startRegion = cdsRecord.getRegionOfCDS().get(0).first;
					endRegion = cdsRecord.getRegionOfCDS().get(0).second;
				}
			}
		}

		List<AccelerateSampleRecord> aaMutAccelerateSampleRecords = new ArrayList<AccelerateSampleRecord>();
		// 存下所有的p-value，以用于FDR校正
		List<Double> allPValue = new ArrayList<Double>();
		// FDR校正时用的n
		Tuple<Integer> pAdjustN = new Tuple<Integer>(0);

		Tuple<Map<Integer, List<NtAndAAMutation>>> AAmutMap = new Tuple<Map<Integer, List<NtAndAAMutation>>>(
				nodeID2AAmutMap);

		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {

			if (!node.isOutgroup() && node.getParentCount() != 0) {// 只要不是外群和root都检测
				// 时间
				int time = getTime2Parent(node);
				if (time > timeThreshold) {
					pAdjustN.setElement(pAdjustN.getElement() + 1);
				}
				// 核酸突变统计,给ntMutString赋值
				int ntCount = 0;
				String ntMutString = "[";
				if (node.getMutations() != null) {
					List<IMutation4Rec> mutations = node.getMutations();
					for (int i = 0; i < mutations.size(); i++) {
						if (mutations.get(i).getPosition() >= startRegion
								&& mutations.get(i).getPosition() <= endRegion) {
//							if(!mutations[i].isRecFlag()) {//如果要考虑重组标签
							ntCount++;
							ntMutString = ntMutString + mutations.get(i).getFullInformation() + ",";
//							}
						}
					}
					if (ntMutString.length() > 1) {
						ntMutString = ntMutString.substring(0, ntMutString.length() - 2) + "]";
					} else {
						ntMutString = "[]";
					}

					// 氨基酸突变统计
					List<NtAndAAMutation> aaMutInSelectedRegion = new ArrayList<NtAndAAMutation>();
					List<NtAndAAMutation> aaMutations = AAmutMap.getElement().get(node.getID());
					int aaCount = 0;
					for (NtAndAAMutation aamut : aaMutations) {
						if (aamut.getNtPosition() >= startRegion && aamut.getNtPosition() <= endRegion) {
							aaCount++;
							aaMutInSelectedRegion.add(aamut);
						}
					}

					double ntPerday = 0;
					double aaPerday = 0;

					if (time != 0) {
						ntPerday = (double) ntCount / (double) time;
						aaPerday = (double) aaCount / (double) time;
					}

					// 设置name信息,主要针对内节点
					String accessionNum = "";
					if (node.getChildCount() == 0) {
						accessionNum = node.getAccessionNumber();
					} else {
						GraphicsNode tmpNode = node;
						while (tmpNode.getChildCount() != 0) {
							tmpNode = (GraphicsNode) tmpNode.getFirstChild();
						}

						accessionNum += ("(" + tmpNode.getAccessionNumber() + ",");

						tmpNode = node;
						while (tmpNode.getChildCount() != 0) {
							tmpNode = (GraphicsNode) tmpNode.getLastChild();
						}

						accessionNum += tmpNode.getAccessionNumber() + ")";
					}

					// 给aaMutString赋值
					String aaMutString = "";

					Map<String, List<NtAndAAMutation>> cDS2AAmutaitonMap = new LinkedHashMap<String, List<NtAndAAMutation>>();
					for (NtAndAAMutation aaMut : aaMutInSelectedRegion) {
						if (cDS2AAmutaitonMap.containsKey(aaMut.getcDSName())) {
							cDS2AAmutaitonMap.get(aaMut.getcDSName()).add(aaMut);
						} else {
							List<NtAndAAMutation> aaMutationList = new ArrayList<NtAndAAMutation>();
							aaMutationList.add(aaMut);
							cDS2AAmutaitonMap.put(aaMut.getcDSName(), aaMutationList);
						}
					}
					for (Map.Entry<String, List<NtAndAAMutation>> entry : cDS2AAmutaitonMap.entrySet()) {

						aaMutString = aaMutString + "[" + entry.getKey() + ": ";
						for (NtAndAAMutation m : entry.getValue()) {
							aaMutString = aaMutString + m.getAAOrigin() + m.getCDSPosition() + m.getAADestination()
									+ ", ";
						}
						aaMutString = aaMutString.substring(0, aaMutString.length() - 2) + "]";

					}

					// 给record赋值，只有有突变的，同时枝长满足时间阈值的才生成
					if (aaPerday != 0 && time > timeThreshold) {
						AccelerateSampleRecord aaMutAccelerateSampleRecord = new AccelerateSampleRecord();
						aaMutAccelerateSampleRecord.setAccessionNum(accessionNum);
						aaMutAccelerateSampleRecord.setNodeID(node.getCGBID());
						aaMutAccelerateSampleRecord.setIsolate(node.getName());
						aaMutAccelerateSampleRecord.setCountryName(node.getCountryName());
						aaMutAccelerateSampleRecord.setProvince(node.getProvince());
						aaMutAccelerateSampleRecord.setNtMutPerDay(ntPerday);
						aaMutAccelerateSampleRecord.setAaMutPerDay(aaPerday);
						aaMutAccelerateSampleRecord.setDaylength(time);
						aaMutAccelerateSampleRecord.setAaMutNum(aaCount);
						aaMutAccelerateSampleRecord.setNtMutNum(ntCount);
						aaMutAccelerateSampleRecord.setAaMutString(aaMutString);
						aaMutAccelerateSampleRecord.setNtMutString(ntMutString);
						aaMutAccelerateSampleRecord.setDescendantNum(TreePropertyCalculator.getLeafNumber(node));

//						Calendar calendar = Calendar.getInstance();
//						calendar.setTime(node.getDate());
//						Date endDate = calendar.getTime();
//						calendar.add(calendar.DATE, -time);
//						Date startDate = calendar.getTime();
//						aaMutAccelerateSampleRecord.setStartDate(startDate);
//						aaMutAccelerateSampleRecord.setEndDate(endDate);

						LocalDate localDate = node.getLocalDate();
						LocalDate minusDays = localDate.minusDays(time);

						aaMutAccelerateSampleRecord.setStartDate(minusDays);
						aaMutAccelerateSampleRecord.setEndDate(localDate);

						PoissonDistribution poissonDistribution = new PoissonDistribution(
								mutationRate * time * ((endRegion - startRegion + 1) / 3) / 365);

						System.out
								.println("aamut num" + mutationRate * time * ((endRegion - startRegion + 1) / 3) / 365);
						System.out.println("aaCount" + aaCount);
						double pValue = 1 - poissonDistribution.cumulativeProbability(aaCount);
						allPValue.add(pValue);
						aaMutAccelerateSampleRecord.setpValue(pValue);
						aaMutAccelerateSampleRecord.setAaMutPerDay(pValue);
						aaMutAccelerateSampleRecords.add(aaMutAccelerateSampleRecord);

					}

				}
			}

		});

		int length = allPValue.size();
		double[] p = new double[length];
		for (int i = 0; i < length; i++) {
			p[i] = allPValue.get(i);
		}

		PValueCorrection pValueCorrection = new PValueCorrection();
		double[] q = pValueCorrection.pAdjust(p, "bh", pAdjustN.getElement());

		Collections.sort(aaMutAccelerateSampleRecords);

		return aaMutAccelerateSampleRecords;
	}

	/**
	 * 
	 * 一个写来单纯为了分析ORF1ab突变和S的突变有没有相关性的方法
	 * 
	 * @title judgeCorrectionBetweenGeneMut
	 * @createdDate 2021-01-06 16:37
	 * @lastModifiedDate 2021-01-06 16:37
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return void
	 */
	private void judgeCorrectionBetweenGeneMut(GraphicsNode root) {

//		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
//			int ORF1abCount=0;
//			int SCount=0;
//			int notORF1ab=0;
//			int time=(int) node.getDisplayedBranchLength();
//			if(node.getMutation()!=null) {
//				IMutation[] mutations=node.getMutation();
//				for(int i=0;i<mutations.length;i++) {
//					if (mutations[i].getPosition() >= startRegion && mutations[i].getPosition() <= endRegion) {
//						ORF1abCount++;
//					}else {
//						notORF1ab++;
//					}
//					if(mutations[i].getPosition() >= 21563 && mutations[i].getPosition() <= 25384) {
//						SCount++;
//					}
//				}
//			}
//			System.out.println((double)ORF1abCount/(double)time+"\t"+(double)SCount/(double)time+"\t"+(double)notORF1ab/(double)time);
//		});

//		======
		// 从文件获取每个叶子带有的氨基酸突变
		if (leaf2AccumulateAAmut == null) {
			leaf2AccumulateAAmut = new HashMap<String, List<NtAndAAMutation>>();
			AccessionNum2LeafAAmutMap leaf2AAmut = new AccessionNum2LeafAAmutMap();
			File aaMutMap = new File("totalDoc/currentDATA/aaMutAccelerate/leafAccumulateAAmut.json");
			List<String> readLines;
			try {
				readLines = FileUtils.readLines(aaMutMap);
				leaf2AAmut = JSON.parseObject(readLines.get(0), AccessionNum2LeafAAmutMap.class);
				leaf2AccumulateAAmut = leaf2AAmut.getLeafAccessionNum2AAmutMap();
			} catch (IOException e1) {
				e1.printStackTrace();
			}
		}

		List<GraphicsNode> leaves = new ArrayList<GraphicsNode>();
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getChildCount() == 0) {
				leaves.add(node);
			}
		});
		System.out.println("ORF1ab accumulated aa mut" + "\t" + "S nt mut per day" + "\t" + "Accession num");
		for (GraphicsNode node : leaves) {
			int ORF1abCount = 0;
			int ORF1abAACount = 0;
			int SCount = 0;
			int notORF1ab = 0;

			int time = 0;

			// 计算ORF1ab上积累的改变氨基酸的突变
			List<NtAndAAMutation> aaMutations4Node = leaf2AccumulateAAmut.get(node.getAccessionNumber());
			if (aaMutations4Node != null) {
				for (NtAndAAMutation ntAndAAMutation : aaMutations4Node) {
					if (ntAndAAMutation.getNtPosition() >= 266 && ntAndAAMutation.getNtPosition() <= 21555) {
						ORF1abAACount++;
					}
				}
			}
			GraphicsNode temp = node;
			while (temp.getParentCount() != 0) {// 计算全时间，不使用100天
				time = time + getTime2Parent(temp);
				temp = (GraphicsNode) temp.getParent();

			}

			if (node.getMutations() != null) {
				List<IMutation4Rec> mutations = node.getMutations();
				for (int i = 0; i < mutations.size(); i++) {
					if (mutations.get(i).getPosition() >= 266 && mutations.get(i).getPosition() <= 21555) {
						ORF1abCount++;
					} else {
						notORF1ab++;
					}
					if (mutations.get(i).getPosition() >= 21563 && mutations.get(i).getPosition() <= 25384) {
						SCount++;
					}
				}
			}
			System.out
					.println(ORF1abAACount + "\t" + (double) SCount / (double) time + "\t" + node.getAccessionNumber());
		}

	}

	public static void main(String[] args) throws Exception {
		// 一次性创建PrintStream输出流
		try {
			PrintStream ps = new PrintStream(
					new FileOutputStream("E:\\sibs读研\\课题组\\新型冠状病毒\\新冠新模块相关文件\\写paper\\0302\\S&ORF1ab\\temp.txt"));
			System.setOut(ps);
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}
		AccelerateSampleCalculator a = new AccelerateSampleCalculator();
		NCov19Data aTree = NeededResource4SARSCov2.getPhylogeneticTree();
		GraphicsNode root = aTree.getGraphicsRootNode();
		a.judgeCorrectionBetweenGeneMut(root);
	}
}
