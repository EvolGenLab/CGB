package egps.module.ncov.calculator.translation;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.FileUtils;
import org.apache.commons.math3.stat.regression.SimpleRegression;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;

import egps.common.model.datatransfer.Tuple;
import egps.common.model.datatransfer.TwoTuple;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.geneticcodes.GeneticCode;
import egps.module.geneticcodes.codeTables.TheBacterialPlantPlastidCode;
import egps.module.ncov.calculator.nonneutralevo.AccessionNum2LeafAAmutMap;
import egps.module.ncov.calculator.nonneutralevo.NodeId2AAmutMap;
import egps.module.ncov.calculator.nonneutralevo.cdsName2AAmutRateMap;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.readonlydata.BasicNeedDataObtainer;

/**
 * 用于基于树的根据核苷酸突变计算从父节点到子节点发生的氨基酸突变
 * 
 * @title EvolTreeBasedNode2NodeAAChangeCalculator
 * @createdDate 2020-12-23 14:12
 * @lastModifiedDate 2020-12-23 14:12
 * @author yjn
 * @since 1.7
 * 
 */
public class EvolTreeBasedNode2NodeAAChangeCalculator {

	String refGenomeString;
	List<CDSRecord> cdsRecords;
	final long timeUnit = 1000 * 3600 * 24 * 1L;
	/**
	 * 这个参数默认为false,想要输出同义突变和非编码区信息时可修改为true。就会把L2L这种也输出。
	 */
	public boolean outputAllInfor = false;
	// 获取密码子表
	private final GeneticCode geneticCode = new TheBacterialPlantPlastidCode();

	// 将List<Mutation>转换成List<StateAfterMutation>要用到的
	WholeGenomeRecover0304 wholeTreeRecover;

	public EvolTreeBasedNode2NodeAAChangeCalculator() {
		BasicNeedDataObtainer basicNeedDataObtainer = new BasicNeedDataObtainer();
		refGenomeString = basicNeedDataObtainer.getRefGenomeSequence();
		cdsRecords = basicNeedDataObtainer.getCDSRecords();

		wholeTreeRecover = new WholeGenomeRecover0304();
	}

	public WholeGenomeRecover0304 getWholeTreeRecover() {
		return wholeTreeRecover;
	}

	/**
	 * 同一个codon的不同碱基的突变，属于同一个氨基酸突变, 要进行合并
	 * 
	 * 
	 * @title mergeAAmut
	 * @createdDate 2022-01-10 09:48
	 * @lastModifiedDate 2022-01-10 09:48
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 */
	public List<NtAndAAMutation> getMergeAAmut(List<NtAndAAMutation> aamut) {
		List<NtAndAAMutation> mergeAAMutations = new ArrayList<NtAndAAMutation>();
		// 存储每个cds对应的氨基酸突变列表
		Map<String, List<NtAndAAMutation>> cds2AAmutMap = new HashMap<String, List<NtAndAAMutation>>();
		for (NtAndAAMutation m : aamut) {
			String cds = m.getcDSName();
			int cdsPos = m.getCDSPosition();
			if (cds2AAmutMap.containsKey(cds)) {
				List<NtAndAAMutation> aaList = cds2AAmutMap.get(cds);
				boolean posContain = false;
				for (NtAndAAMutation mapExistM : aaList) {
					if (mapExistM.CDSPosition == cdsPos) {
						posContain = true;
						mapExistM.setAADestination(m.getAADestination());

					}
				}

				if (!posContain) {
					cds2AAmutMap.get(cds).add(m);
				}

			} else {
				List<NtAndAAMutation> aaList = new ArrayList<NtAndAAMutation>();
				aaList.add(m);
				cds2AAmutMap.put(cds, aaList);
			}
		}

		for (Map.Entry<String, List<NtAndAAMutation>> entry : cds2AAmutMap.entrySet()) {
			List<NtAndAAMutation> temp = entry.getValue();
			for (NtAndAAMutation m : temp) {
				mergeAAMutations.add(m);
			}
		}

		return mergeAAMutations;

	}

	/**
	 * 
	 * 传入一个节点，获得该节点的氨基酸突变
	 * 
	 * @title getAAmutOfNode
	 * @createdDate 2020-12-30 15:06
	 * @lastModifiedDate 2020-12-30 15:06
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param node
	 * @return
	 * @return List<AAMutation>
	 * @throws ParseException
	 */
	public List<NtAndAAMutation> getAAmutOfNode(GraphicsNode node) throws ParseException {
		List<NtAndAAMutation> aaMutations = new ArrayList<NtAndAAMutation>();

		List<IMutation> allMutationsFromRoot = NodeMutationOperator
				.getAllMutationsFromRoot((GraphicsNode) node.getParent());
		List<IMutation> branMutations = new ArrayList<>();

		List<IMutation4Rec> mm = node.getMutations();
		if (mm != null) {
			for (IMutation m : mm) {
				branMutations.add(m);
			}
		}
		aaMutations = node2NodeAAChangeCalculatorUseTwoMutationList(allMutationsFromRoot, branMutations);

		return aaMutations;
	}

	/**
	 * 
	 * 传入根到父节点的累计突变，和父节点到该节点的一枝上的突变，计算从父节点到该节点发生的氨基酸突变。
	 * 新写了这个方法，因为这个地方直接拿参考基因的状态去组成三联密码子判定氨基酸突变不合适。
	 * 
	 * @title node2NodeAAChangeCalculatorUseTwoMutationList
	 * @createdDate 2020-12-23 14:22
	 * @lastModifiedDate 2020-12-23 14:22
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param accumulatedAncestorMuationList
	 * @param branMutations
	 * @return
	 * @return List<AAMutation>
	 * @throws ParseException
	 */
	public List<NtAndAAMutation> node2NodeAAChangeCalculatorUseTwoMutationList(
			List<IMutation> accumulatedAncestorMuationList, List<IMutation> branMutations) throws ParseException {
		List<NtAndAAMutation> aaMutations = new ArrayList<NtAndAAMutation>();

		// 将List<Mutation>转化成List<StateAfterMutation>

		List<StateAfterMutation> ancestorStateAfterMuationList = new ArrayList<>();
		try {
			for (IMutation mm : accumulatedAncestorMuationList) {
				wholeTreeRecover.processOneMutation(mm, ancestorStateAfterMuationList);
			}
		} catch (ParseException e) {
			throw e;
		}

//		Collections.sort(ancestorStateAfterMuationList);
//		System.out.println(ancestorStateAfterMuationList);

		aaMutations = node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList(ancestorStateAfterMuationList,
				branMutations);

		return aaMutations;
	}

	/**
	 * <pre>
	 * 和node2NodeAAChangeCalculatorUseTwoMutationList()方法功能一样，只是传入参数不同
	 * 这个方法传入的是父节点的stateAfterMutation和从父节点到该节点这一枝上发生的突变
	 * 
	 * </pre>
	 * 
	 * @title node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList
	 * @createdDate 2020-12-23 14:26
	 * @lastModifiedDate 2020-12-23 14:26
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param ancestorStateAfterMuationList
	 * @param branMutations
	 * @return
	 * @return List<AAMutation>
	 * @throws ParseException
	 */
	public List<NtAndAAMutation> node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList(
			List<StateAfterMutation> ancestorStateAfterMuationList, List<IMutation> branMutations)
			throws ParseException {
		List<NtAndAAMutation> aaMutations = new ArrayList<NtAndAAMutation>();
		for (IMutation mut : branMutations) {
			int nuclePosition = mut.getPosition();
			boolean isNonCoding = true;
			for (CDSRecord cdsRecord : cdsRecords) {
				List<TwoTuple<Integer, Integer>> regionsOfCDS = cdsRecord.getRegionOfCDS();
				for (TwoTuple<Integer, Integer> region : regionsOfCDS) {
					if (nuclePosition >= region.first && nuclePosition <= region.second) {// 该position在该CDS区域内
						isNonCoding = false;
						// 计算氨基酸变化,并加入List<AAMutation>
						NtAndAAMutation aaMutation = calculateAAmutation(ancestorStateAfterMuationList,
								cdsRecord.getName(), region.first, region.second, mut);
						aaMutation.setNtPosition(nuclePosition);
						aaMutation.setNtOrigin(mut.getAncestralState());
						aaMutation.setNtDestination(mut.getDerivedState());
						if (outputAllInfor) {
							aaMutations.add(aaMutation);
						} else {
							if (!aaMutation.getAADestination().equals(aaMutation.getAAOrigin())) {
								// 发生了氨基酸的改变才加入列表
								aaMutations.add(aaMutation);

							}
						}
					}
				}

			}
			if (isNonCoding && outputAllInfor) {
				NtAndAAMutation aaMutation = new NtAndAAMutation();
				aaMutation.setAAOrigin(mut.getAncestralState());
				aaMutation.setAADestination(mut.getDerivedState());
				aaMutation.setNtOrigin(mut.getAncestralState());
				aaMutation.setNtDestination(mut.getDerivedState());
				aaMutation.setNtPosition(mut.getPosition());
				aaMutation.setCDSPosition(mut.getPosition());
				aaMutation.setcDSName("Non-coding");
				aaMutations.add(aaMutation);
			}
			// 一个突变处理完后就要更新突变后状态列表
			wholeTreeRecover.processOneMutation(mut, ancestorStateAfterMuationList);
		}

		return aaMutations;
	}

	/**
	 * 
	 * 实际完成单个核苷酸突变到氨基酸突变转换计算的函数
	 * 
	 * @title calculateAAmutation
	 * @createdDate 2020-12-23 18:48
	 * @lastModifiedDate 2020-12-23 18:48
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param ancestorStateAfterMuationList
	 * @param cdsName
	 * @param cdsStart
	 * @param cdsEnd
	 * @param mut
	 * @return
	 * @return AAMutation
	 */
	private NtAndAAMutation calculateAAmutation(List<StateAfterMutation> ancestorStateAfterMuationList, String cdsName,
			int cdsStart, int cdsEnd, IMutation mut) {
		NtAndAAMutation aaMutation = new NtAndAAMutation();
		int mutPosition = mut.getPosition();

		int index = (mutPosition - cdsStart) % 3;

		if (index == 0) {
//			System.out.println("index=0");
			// 整除了，是密码子的第一位
			aaMutation = calculateAAMutation4MutInFirstPositionInCodon(ancestorStateAfterMuationList, cdsName, cdsStart,
					cdsEnd, mut);

		} else if (index == 1) {
//			System.out.println("index=1");
			// 是密码子的第二位
			aaMutation = calculateAAMutation4MutInSecondPositionInCodon(ancestorStateAfterMuationList, cdsName,
					cdsStart, cdsEnd, mut);
		} else {// 是密码子的第三位
//			System.out.println("index=2");
			aaMutation = calculateAAMutation4MutInThirdPositionInCodon(ancestorStateAfterMuationList, cdsName, cdsStart,
					cdsEnd, mut);
		}

		// 设置氨基酸突变的位置信息
		aaMutation.setCDSPosition(getCodonLocationInCDS(mut.getPosition(), cdsStart));
		aaMutation.setcDSName(cdsName);

		return aaMutation;
	}

	private NtAndAAMutation calculateAAMutation4MutInFirstPositionInCodon(
			List<StateAfterMutation> ancestorStateAfterMuationList, String cdsName, int cdsStart, int cdsEnd,
			IMutation mut) {
		NtAndAAMutation aaMutation = new NtAndAAMutation();
		String aaOrigin = "";
		String aaDestination = "";

		// 获取核酸突变的相关信息
		int mutPosition = mut.getPosition();
		String ntDestination = mut.getDerivedState();
		String ntOrigin = mut.getAncestralState();

		// 这个密码子对应的3个位置父节点的状态，包括插入，可能长度不止3
		StringBuilder condonBefore = new StringBuilder();

		// 该位置的状态，可能带插入
		String firstSiteInCondonBefore = refGenomeString.charAt(mutPosition - 1) + "";

		// 存放后一位置(针对参考基因组)的状态，可能带有插入
		String secondSiteInCondon = refGenomeString.charAt(mutPosition) + "";

		// 存放后两位置的状态，可能带有插入
		String thirdSiteInCondon = refGenomeString.charAt(mutPosition + 1) + "";

		// 判断这三个位点先前是否突变过，若突变过则替换为突变后的状态
		for (StateAfterMutation state : ancestorStateAfterMuationList) {
			if (state.getPosition() == mutPosition) {
				firstSiteInCondonBefore = state.getStringOfOneStateAfterMutation();
			}
			if (state.getPosition() == mutPosition + 1) {
				secondSiteInCondon = state.getStringOfOneStateAfterMutation();
			}
			if (state.getPosition() == mutPosition + 2) {
				thirdSiteInCondon = state.getStringOfOneStateAfterMutation();
			}
		}

		condonBefore.append(firstSiteInCondonBefore).append(secondSiteInCondon).append(thirdSiteInCondon);

		if (ntDestination.equals("-")) {// 删除
			// 获取突变前的氨基酸状态

			// 开始计算突变后的氨基酸状态
			// 同时，突变后的一个‘-’实际代表多个‘-’,要进行一个转换
			if (ntOrigin.length() % 3 != 0) {
				aaOrigin = "";
				aaDestination = "FrameShiftMutation";
			} else {
				aaDestination = "-";
				// 如果是一串Deletion,可能涉及不止3个位点，得传入deletion的字符串进行转换
				aaOrigin = ntString2AAString(ntOrigin);
			}
		} else if (ntOrigin.equals("-")) {
			if (ntDestination.length() % 3 != 0) {
				aaOrigin = "";
				aaDestination = "FrameShiftMutation";
			} else {
				aaOrigin = "-";
				aaDestination = ntString2AAString(ntDestination);
			}

		} else {
			// 获取突变前的氨基酸状态
			aaOrigin = ntString2AAString(condonBefore.toString());
			// 开始计算突变后的氨基酸状态
			StringBuilder condonAfter = new StringBuilder();
			String firstSiteInCondonAfter = ntDestination;
			condonAfter.append(firstSiteInCondonAfter).append(secondSiteInCondon).append(thirdSiteInCondon);
			aaDestination = ntString2AAString(condonAfter.toString());
		}

//		System.out.println("aaBefore:" + aaOrigin);
//		System.out.println("aaAfter:" + aaDestination);

		aaMutation.setAAOrigin(aaOrigin);
		aaMutation.setAADestination(aaDestination);
		return aaMutation;
	}

	private NtAndAAMutation calculateAAMutation4MutInSecondPositionInCodon(
			List<StateAfterMutation> ancestorStateAfterMuationList, String cdsName, int cdsStart, int cdsEnd,
			IMutation mut) {
		NtAndAAMutation aaMutation = new NtAndAAMutation();
		String aaOrigin = "";
		String aaDestination = "";

		// 获取核酸突变的相关信息
		int mutPosition = mut.getPosition();
		String ntDestination = mut.getDerivedState();
		String ntOrigin = mut.getAncestralState();

		// 这个密码子对应的3个位置父节点的状态，包括插入，可能长度不止3
		StringBuilder condonBefore = new StringBuilder();

		// 存放前一位置(针对参考基因组)的状态，可能带有插入. charAt是0 index的，所以mutPos-1才是当前突变位点对应的index.
		String firstSiteInCondon = refGenomeString.charAt(mutPosition - 2) + "";

		// 该位置的状态，可能带插入
		String secondSiteInCondonBefore = refGenomeString.charAt(mutPosition - 1) + "";

		// 存放后一位置的状态，可能带有插入
		String thirdSiteInCondon = refGenomeString.charAt(mutPosition) + "";

		// 判断这三个位点先前是否突变过，若突变过则替换为突变后的状态
		for (StateAfterMutation state : ancestorStateAfterMuationList) {
			if (state.getPosition() == mutPosition - 1) {
				firstSiteInCondon = state.getStringOfOneStateAfterMutation();
			}
			if (state.getPosition() == mutPosition) {
				secondSiteInCondonBefore = state.getStringOfOneStateAfterMutation();
			}
			if (state.getPosition() == mutPosition + 1) {
				thirdSiteInCondon = state.getStringOfOneStateAfterMutation();
			}

		}

		condonBefore.append(firstSiteInCondon).append(secondSiteInCondonBefore).append(thirdSiteInCondon);

		if (ntDestination.equals("-")) {
			// 获取突变前的氨基酸状态
			// 如果是一串Deletion,可能涉及不止3个位点，得传入deletion的字符串进行转换

			// 注意： 这里deletion位于密码子的第二位，会引起前后合并问题,需要考虑进行合并处理

			// 开始计算突变后的氨基酸状态
			// 同时，突变后的一个‘-’实际代表多个‘-’,要进行一个转换
			if (ntOrigin.length() % 3 != 0) {
				aaDestination = "FrameShiftMutation";

				aaOrigin = "";
			} else {// 是3的整数倍的删除

				// 对于删除来说，结束后的第一个位点
				String oneSiteAfter4Deletion = refGenomeString.charAt(mutPosition - 1 + ntOrigin.length()) + "";
				// 对于删除来说，结束后的第二个位点
				String twoSiteAfter4Deletion = refGenomeString.charAt(mutPosition + ntOrigin.length()) + "";

				// 判断这两个位点先前是否突变过，若突变过则替换为突变后的状态
				for (StateAfterMutation state : ancestorStateAfterMuationList) {

					if (state.getPosition() == mutPosition + ntOrigin.length()) {
						oneSiteAfter4Deletion = state.getStringOfOneStateAfterMutation();
					}
					if (state.getPosition() == mutPosition + 1 + ntOrigin.length()) {
						twoSiteAfter4Deletion = state.getStringOfOneStateAfterMutation();
					}

				}

				// 删除序列翻译过来的aa
				String deleteNt = "";
				for (int i = 0; i < ntOrigin.length(); i++) {
					deleteNt = deleteNt + refGenomeString.charAt(mutPosition + 1 + i);
				}
				deleteNt = condonBefore + deleteNt;
				aaOrigin = ntString2AAString(deleteNt);

				// 删除导致的合并密码子的突变后状态
				String mergeStringAfterDeletion = firstSiteInCondon + oneSiteAfter4Deletion + twoSiteAfter4Deletion;
				aaDestination = ntString2AAString(mergeStringAfterDeletion);

			}
		} else if (ntOrigin.equals("-")) {// 插入,这里只处理ancestor是‘-’的插入，A1ATTT统一在影响ref单位点的类型中处理
			if (ntDestination.length() % 3 != 0) {
				aaOrigin = "";
				aaDestination = "FrameShiftMutation";
			} else {
				int lastPosInsertionLength = mut.getLastPositionInsertLength();
				// 对于插入来说，插入后的第一个位点
				String oneSiteAfter4Insertion = refGenomeString
						.charAt(mutPosition - 1 + ntDestination.length() - lastPosInsertionLength) + "";
				// 对于插入来说，插入后的第二个位点
				String twoSiteAfter4Insertion = refGenomeString
						.charAt(mutPosition + ntDestination.length() - lastPosInsertionLength) + "";

				// 判断这两个个位点先前是否突变过，若突变过则替换为突变后的状态
				for (StateAfterMutation state : ancestorStateAfterMuationList) {

					if (state.getPosition() == mutPosition + ntDestination.length()) {
						oneSiteAfter4Insertion = state.getStringOfOneStateAfterMutation();
					}
					if (state.getPosition() == mutPosition + 1 + ntDestination.length()) {
						twoSiteAfter4Insertion = state.getStringOfOneStateAfterMutation();
					}

				}

				// 注意： 这里insertion位于密码子的第二位，会引起前后密码子分割重接问题,需要考虑
				aaOrigin = ntString2AAString(firstSiteInCondon + oneSiteAfter4Insertion + twoSiteAfter4Insertion);

				String mergeStringAfterInsertion = firstSiteInCondon + ntDestination + oneSiteAfter4Insertion
						+ twoSiteAfter4Insertion;
				aaDestination = ntString2AAString(mergeStringAfterInsertion);
			}

		} else {// 影响ref单位点的核苷酸变异
			// 获取突变前的氨基酸状态
			aaOrigin = ntString2AAString(condonBefore.toString());
			// 开始计算突变后的氨基酸状态
			StringBuilder condonAfter = new StringBuilder();
			String secondSiteInCondonAfter = ntDestination;
			condonAfter.append(firstSiteInCondon).append(secondSiteInCondonAfter).append(thirdSiteInCondon);
			aaDestination = ntString2AAString(condonAfter.toString());

		}

//		System.out.println("aaBefore:" + aaOrigin);
//		System.out.println("aaAfter:" + aaDestination);

		aaMutation.setAAOrigin(aaOrigin);
		aaMutation.setAADestination(aaDestination);

		return aaMutation;
	}

	private NtAndAAMutation calculateAAMutation4MutInThirdPositionInCodon(
			List<StateAfterMutation> ancestorStateAfterMuationList, String cdsName, int cdsStart, int cdsEnd,
			IMutation mut) {
		NtAndAAMutation aaMutation = new NtAndAAMutation();
		String aaOrigin = "";
		String aaDestination = "";

		// 获取核酸突变的相关信息
		int mutPosition = mut.getPosition();
		String ntDestination = mut.getDerivedState();
		String ntOrigin = mut.getAncestralState();

		// 这个密码子对应的3个位置父节点的状态，包括插入，可能长度不止3
		StringBuilder condonBefore = new StringBuilder();

		// 存放前两位置(针对参考基因组)的状态，可能带有插入
		String firstSiteInCondon = refGenomeString.charAt(mutPosition - 3) + "";

		// 存放前一位置(针对参考基因组)的状态，可能带有插入
		String secondSiteInCondon = refGenomeString.charAt(mutPosition - 2) + "";

		// 该位置的状态，可能带插入
		String thirdSiteInCondonBefore = refGenomeString.charAt(mutPosition - 1) + "";

		// 判断这三个位点先前是否突变过，若突变过则替换为突变后的状态
		for (StateAfterMutation state : ancestorStateAfterMuationList) {
			if (state.getPosition() == mutPosition - 2) {
				firstSiteInCondon = state.getStringOfOneStateAfterMutation();
			}
			if (state.getPosition() == mutPosition - 1) {
				secondSiteInCondon = state.getStringOfOneStateAfterMutation();
			}
			if (state.getPosition() == mutPosition) {
				thirdSiteInCondonBefore = state.getStringOfOneStateAfterMutation();
			}

		}

		condonBefore.append(firstSiteInCondon).append(secondSiteInCondon).append(thirdSiteInCondonBefore);

		if (ntDestination.equals("-")) {// 删除
			// 获取突变前的氨基酸状态

			// 注意： 这里deletion位于密码子的第二位，会引起前后合并问题,需要考虑进行合并处理
			// 开始计算突变后的氨基酸状态
			// 同时，突变后的一个‘-’实际代表多个‘-’,要进行一个转换
			if (ntOrigin.length() % 3 != 0) {
				aaDestination = "FrameShiftMutation";

				aaOrigin = "";
			} else {
				// 对于删除来说，结束后的第一个位点
				String oneSiteAfter4Deletion = refGenomeString.charAt(mutPosition - 1 + ntOrigin.length()) + "";

				// 判断这个位点先前是否突变过，若突变过则替换为突变后的状态
				for (StateAfterMutation state : ancestorStateAfterMuationList) {

					if (state.getPosition() == mutPosition + ntOrigin.length()) {
						oneSiteAfter4Deletion = state.getStringOfOneStateAfterMutation();
					}

				}

				// 删除序列翻译过来的aa
				String deleteNt = "";
				for (int i = 0; i < ntOrigin.length(); i++) {
					deleteNt = deleteNt + refGenomeString.charAt(mutPosition + i);

				}

				deleteNt = condonBefore + deleteNt;
				aaOrigin = ntString2AAString(deleteNt);

				// 删除导致的合并密码子的突变后状态
				String mergeStringAfterDeletion = firstSiteInCondon + secondSiteInCondon + oneSiteAfter4Deletion;
				aaDestination = ntString2AAString(mergeStringAfterDeletion);
			}

		} else if (ntOrigin.equals("-")) {// 插入
			if (ntDestination.length() % 3 != 0) {
				aaOrigin = "";
				aaDestination = "FrameShiftMutation";
			} else {
				int insertionLength = mut.getLastPositionInsertLength();
				// 对于插入来说，结束后的第一个位点
				String oneSiteAfter4Insertion = refGenomeString
						.charAt(mutPosition - 1 + ntDestination.length() - insertionLength) + "";
				// 判断这个位点先前是否突变过，若突变过则替换为突变后的状态
				for (StateAfterMutation state : ancestorStateAfterMuationList) {

					if (state.getPosition() == mutPosition + ntDestination.length()) {
						oneSiteAfter4Insertion = state.getStringOfOneStateAfterMutation();
					}

				}

				// 注意： 这里insertion位于密码子的第三位，会引起前后密码子分割重接问题,需要考虑
				aaOrigin = ntString2AAString(firstSiteInCondon + secondSiteInCondon + oneSiteAfter4Insertion);

				String mergeStringAfterInsertion = firstSiteInCondon + secondSiteInCondon + ntDestination
						+ oneSiteAfter4Insertion;
				aaDestination = ntString2AAString(mergeStringAfterInsertion);

			}

		} else {// 所有影响单位点的核苷酸突变，也包括A1ATTT这种类型的插入
			// 获取突变前的氨基酸状态
			aaOrigin = ntString2AAString(condonBefore.toString());
			// 开始计算突变后的氨基酸状态
			StringBuilder condonAfter = new StringBuilder();
			String thirdSiteInCondonAfter = ntDestination;
			condonAfter.append(firstSiteInCondon).append(secondSiteInCondon).append(thirdSiteInCondonAfter);
			aaDestination = ntString2AAString(condonAfter.toString());

		}

//		System.out.println("aaBefore:" + aaOrigin);
//		System.out.println("aaAfter:" + aaDestination);

		aaMutation.setAAOrigin(aaOrigin);
		aaMutation.setAADestination(aaDestination);

		return aaMutation;
	}

	/**
	 * <pre>
	 *传入一个核酸序列，第一位要对应密码子第一位,将其转换成氨基酸序列
	 *  如果核酸序列长度不是3的整倍数，则输出"Frame_shift_mutation"
	 * </pre>
	 * 
	 * @title ntString2AAString
	 * @createdDate 2020-12-24 14:42
	 * @lastModifiedDate 2020-12-24 14:42
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param ntString
	 * @return
	 * @return String
	 */
	String ntString2AAString(String ntString) {
		String aaString = "";
		boolean isContainN = false;

//		ntString = ntString.replaceAll("-", "");
//		if (ntString.matches("[A,T,C,G]+")) {
//			isContainN = false;
//		} else {
//			isContainN = true;
//		}
		// 删掉所有的“-”,并判定带不带模糊碱基。这里使用循环比正则快
		String tempString = "";
		int size = ntString.length();
		for (int i = 0; i < size; i++) {
			char c = ntString.charAt(i);
			if (c != '-') {
				if (c != 'A' && c != 'T' && c != 'C' && c != 'G') {
					isContainN = true;
				}
				tempString += c;
			}
		}

		ntString = tempString;

		if (isFrameShiftMutation(ntString)) {// 发生移码突变
			aaString = "FrameShiftMutation";
		} else if (ntString.length() == 0) {// 整个的deletion
			aaString = "-";
		} else if (isContainN) {
			aaString = "ContainAmbiguousNucletides";
		} else {
			char[] tempCodon = new char[3];
			Character tempNewCharacter;
			for (int i = 0; i < ntString.length() - 2; i = i + 3) {
				tempCodon[0] = ntString.charAt(i);
				tempCodon[1] = ntString.charAt(i + 1);
				tempCodon[2] = ntString.charAt(i + 2);

				tempNewCharacter = geneticCode.getAminoAcid(tempCodon).get();
				aaString = aaString + tempNewCharacter;
			}
		}
		return aaString;
	}

	/**
	 * 
	 * 传入一个核酸序列，第一位要对应密码子第一位，通过长度是否为3的倍数判定翻译成氨基酸是否会产生移码突变
	 * 
	 * @title isFrameShiftMutation
	 * @createdDate 2020-12-24 14:32
	 * @lastModifiedDate 2020-12-24 14:32
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param nucleString
	 * @return
	 * @return boolean
	 */
	boolean isFrameShiftMutation(String nucleString) {
		boolean isFrameShiftMutation = false;
		if (nucleString.length() % 3 != 0) {
			isFrameShiftMutation = true;
		}
		return isFrameShiftMutation;
	}

	/**
	 * 
	 * 获取氨基酸突变在CDS的位置
	 * 
	 * @title getCodonLocationInCDS
	 * @createdDate 2020-12-23 16:52
	 * @lastModifiedDate 2020-12-23 16:52
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param posInGenome
	 * @param cdsStart
	 * @return
	 * @return int
	 */
	private int getCodonLocationInCDS(int posInGenome, int cdsStart) {
		int ret = (int) (posInGenome - cdsStart) / 3;
		ret++;
		return ret;
	}

	/**
	 * 
	 * 生成每个节点对应氨基酸突变的文件（包括内节点）
	 * 
	 * @title generateNodeID2AAmutationMapFile
	 * @createdDate 2021-01-01 13:41
	 * @lastModifiedDate 2021-01-01 13:41
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param root
	 * @return
	 * @return Map<Integer,List<AAMutation>>
	 */
	public NodeId2AAmutMap generateNodeID2AAmutationMapFile(GraphicsNode root) {
		NodeId2AAmutMap nodeId2AAmutMap = new NodeId2AAmutMap();

		Map<Integer, List<NtAndAAMutation>> map = new HashMap<Integer, List<NtAndAAMutation>>();
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getParent() != null && !node.isOutgroup()) {
				// System.out.println(node.getAccessionNumber());
				try {
					map.put(node.getID(), getAAmutOfNode(node));
				} catch (ParseException e) {
					e.printStackTrace();
				}

			}
		});

		nodeId2AAmutMap.setNodeID2AAmutMap(map);

		return nodeId2AAmutMap;
	}

	/**
	 * 
	 * 生成每个叶子对应累计氨基酸突变的文件（去除重复突变）
	 * 
	 * @title generateAccessionNum2AAmutationMapFile
	 * @createdDate 2021-01-01 13:42
	 * @lastModifiedDate 2021-01-01 13:42
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param root
	 * @return
	 * @return Map<String,List<AAMutation>>
	 */
	public Map<String, List<NtAndAAMutation>> generateAccessionNum2AAmutationMapFile(GraphicsNode root) {

		AccessionNum2LeafAAmutMap accessionNum2LeafAAmutMap = new AccessionNum2LeafAAmutMap();
		Map<String, List<NtAndAAMutation>> map = new HashMap<String, List<NtAndAAMutation>>();

		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getChildCount() == 0) {
				List<IMutation> allMutationsFromRoot = NodeMutationOperator.getAllMutationsFromRoot(node);
				List<IMutation> rootMutations = new ArrayList<>();
				List<NtAndAAMutation> aaMutations = null;
				try {
					aaMutations = node2NodeAAChangeCalculatorUseTwoMutationList(rootMutations, allMutationsFromRoot);
				} catch (ParseException e) {
					e.printStackTrace();
				}
				map.put(node.getAccessionNumber(), aaMutations);
				System.out.println(node.getAccessionNumber());
			}
		});

		accessionNum2LeafAAmutMap.setLeafAccessionNum2AAmutMap(map);

		String jsonString = JSON.toJSONString(accessionNum2LeafAAmutMap,
				SerializerFeature.DisableCircularReferenceDetect);
		File output = new File("totalDoc/currentDATA/aaMutAccelerate", "leafAccumulateAAmut.json");
		try {
			FileUtils.writeStringToFile(output, jsonString);
		} catch (IOException e) {

			e.printStackTrace();
		}
		return map;
	}

	/**
	 * 
	 * 计算氨基酸突变速率的方法，需要使用到leafAccumulateAAmut.json文件 结果输出到AAmutRate.json
	 * 
	 * @title calculateAAmutRate
	 * @createdDate 2021-01-15 13:31
	 * @lastModifiedDate 2021-01-15 13:31
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param root
	 * @return void
	 */
	public void calculateAAmutRate(GraphicsNode root) {
		// 获取CDS信息
		List<CDSRecord> cdsRecords;
		BasicNeedDataObtainer basicNeedDataObtainer = new BasicNeedDataObtainer();
		cdsRecords = basicNeedDataObtainer.getCDSRecords();

		// 获取叶子对应的氨基酸突变
		Map<String, List<NtAndAAMutation>> leaf2AccumulateAAmut = new HashMap<String, List<NtAndAAMutation>>();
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

		Tuple<AccessionNum2LeafAAmutMap> tuple = new Tuple<AccessionNum2LeafAAmutMap>(leaf2AAmut);

		// 存储每个CDS对应的突变速率
		Map<String, Double> CDS2AAmutRateMap = new HashMap<String, Double>();
		// 针对每一个CDS计算突变速率

		int globalLength = 0;
		for (CDSRecord cdsRecord : cdsRecords) {
			// 对每个基因做回归
			SimpleRegression regression = new SimpleRegression();
			String cdsName = cdsRecord.getName();
			int startNtPosition = cdsRecord.getRegionOfCDS().get(0).first;
			int endNtPosition = cdsRecord.getRegionOfCDS().get(0).second;

			TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
				if (node.getChildCount() == 0 && !node.isOutgroup()) {// 所有不是外群的叶子
					// 统计在对应CDS的氨基酸数
					int mutCount = 0;
					List<NtAndAAMutation> aaList = tuple.getElement().getLeafAccessionNum2AAmutMap()
							.get(node.getAccessionNumber());
					for (NtAndAAMutation mut : aaList) {
						if (mut.getcDSName().equalsIgnoreCase(cdsName)) {
							mutCount++;
						}
					}

					// 获取时长
					GraphicsNode temp = node;
					int time = 0;
					while (temp.getParentCount() != 0) {
						time = time + getTime2Parent(temp);
						temp = (GraphicsNode) temp.getParent();

					}
					// 添加回归数据
					regression.addData(time, mutCount);
					if (cdsName.equals("S")) {
						System.out.println(time + "\t" + mutCount);
					}
				}
			});
			int geneLength = (endNtPosition - startNtPosition + 1) / 3;
			globalLength = globalLength + geneLength;
			double mutRatePerDayPerGenome = regression.getSlope();
			double mutRatePerSitePerYear = mutRatePerDayPerGenome / geneLength * 365.0;
			CDS2AAmutRateMap.put(cdsName, mutRatePerSitePerYear);
			System.out.println(cdsName + "  " + mutRatePerSitePerYear);
		}

		// 计算Global的氨基酸突变速率
		SimpleRegression globalRegression = new SimpleRegression();
		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			if (node.getChildCount() == 0 && !node.isOutgroup()) {// 所有不是外群的叶子

				List<NtAndAAMutation> aaList = tuple.getElement().getLeafAccessionNum2AAmutMap()
						.get(node.getAccessionNumber());
				// 获取时长
				GraphicsNode temp = node;
				int time = 0;
				while (temp.getParentCount() != 0) {
					time = time + getTime2Parent(temp);
					temp = (GraphicsNode) temp.getParent();

				}
				// 添加回归数据
				globalRegression.addData(time, aaList.size());
			}
		});

		double mutRatePerDayPerGenome = globalRegression.getSlope();
		double mutRatePerSitePerYear = mutRatePerDayPerGenome / globalLength * 365.0;
		CDS2AAmutRateMap.put("Global", mutRatePerSitePerYear);
		System.out.println("Global" + "  " + mutRatePerSitePerYear);

		cdsName2AAmutRateMap aaMutRateMap = new cdsName2AAmutRateMap();
		aaMutRateMap.setCDS2aaMutRateMap(CDS2AAmutRateMap);
		String jsonString = JSON.toJSONString(aaMutRateMap, SerializerFeature.DisableCircularReferenceDetect);

		File output = new File("totalDoc/currentDATA/aaMutAccelerate", "AAmutRate.json");
		try {
			FileUtils.writeStringToFile(output, jsonString);
		} catch (IOException e) {
			e.printStackTrace();
		}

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

	public static void main(String[] args) throws Exception {
		// 一次性创建PrintStream输出流
//		try {
//			PrintStream ps = new PrintStream(new FileOutputStream("totalDoc/currentDATA/aaMutAccelerate/aamut.txt"));
//			System.setOut(ps);
//		} catch (FileNotFoundException e) {
//			e.printStackTrace();
//		}
		NCov19Data aTree = NeededResource4SARSCov2.getPhylogeneticTree();
		GraphicsNode rootNode = aTree.getGraphicsRootNode();

		EvolTreeBasedNode2NodeAAChangeCalculator evolTreeBasedNode2NodeAAChangeCalculator = new EvolTreeBasedNode2NodeAAChangeCalculator();
		// 生成aaMutAccelerate.json
		NodeId2AAmutMap nodeId2AAmutMap = evolTreeBasedNode2NodeAAChangeCalculator
				.generateNodeID2AAmutationMapFile(rootNode);
		String jsonString = JSON.toJSONString(nodeId2AAmutMap, SerializerFeature.DisableCircularReferenceDetect);
		File output = new File("E:\\sibs读研\\课题组\\新型冠状病毒\\cgb\\analysis results\\加速进化检测", "aaMutAccelerate.json");
		try {
			FileUtils.writeStringToFile(output, jsonString);
		} catch (IOException e) {

			e.printStackTrace();
		}

//		evolTreeBasedNode2NodeAAChangeCalculator.generateAccessionNum2AAmutationMapFile(rootNode);
//		evolTreeBasedNode2NodeAAChangeCalculator.calculateAAmutRate(rootNode); 
	}
}
