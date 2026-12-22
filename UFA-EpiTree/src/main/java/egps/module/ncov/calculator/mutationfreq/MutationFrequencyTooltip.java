package egps.module.ncov.calculator.mutationfreq;

import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.analysis.datastrut.MutItem;
import egps.module.ncov.analysis.datastrut.NuclAndAAState4OnePosition;
import egps.module.ncov.calculator.submitter.SubmitterInfo;
import egps.module.ncov.calculator.translation.CDS2ProteinTranslator;
import egps.module.ncov.calculator.translation.ResultOfAminoAcidChange;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.FormatPrintUtil;

/**
 * 
 * 该方法主要用于生成和获取mutation freq bar的tooltip所需要的相关信息
 * 
 * @title MutationFrequencyTooltip
 * @createdDate 2020-11-06 16:10
 * @lastModifiedDate 2020-11-06 16:10
 * @author ydl,yjn
 * @since 1.7
 *
 */
public class MutationFrequencyTooltip {

	final MutationFreqByDateCalculator mutationFreqByDateCalculator;
	static final DecimalFormat df = new DecimalFormat("#.####");
	static final DecimalFormat df4position = SarsCov2ViewerController.HUMAN_DECIMAL_INTEGER_FORMAT;

	private GraphicsNode rootNode;
	private Map<Integer, List<String>> allMutationTypesForOnePosition;

	private SarsCov2ViewerController controller;
	private double[] mutationCountsOfEachPosition;

	private final StringBuilder sBuilder = new StringBuilder(2048);

	public MutationFrequencyTooltip(Map<CGBID, List<StateAfterMutation>> map) {
		mutationFreqByDateCalculator = new MutationFreqByDateCalculator(map, 5);
	}

	/**
	 * 
	 * 传入一个位置，获取mutation freq bar的tooltip的顶部的突变相关显示信息
	 * 
	 * @title getTooltipString
	 * @createdDate 2020-11-06 16:08
	 * @lastModifiedDate 2020-11-06 16:08
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param pos 1-based alignment position!
	 * @return
	 * @return String
	 */
	public String getTooltipMutInfo(int pos) {
		String format = df.format(mutationCountsOfEachPosition[pos - 1]);

		String string = getAllMutationTypesForOnePosition(pos);
		// sBuilder 被getAllMutationTypesForOnePosition所使用，要注意。
		sBuilder.setLength(0);
		List<String> mutationList = allMutationTypesForOnePosition.get(pos);
		if (string != null) {
			if (string.contains(",")) {
				sBuilder.append("Derived alleles freq (");
			} else {
				sBuilder.append("Derived allele freq (");
			}
			sBuilder.append(df4position.format(pos));
			sBuilder.append(string);
		}
		sBuilder.append(") in the tree or subtree: ").append(format);

		sBuilder.append("<br>");

		getAAMutationString(allMutationTypesForOnePosition.get(pos), pos, sBuilder);

		return sBuilder.toString();
	}

	/**
	 * 
	 * 传入一个位置，获取mutation freq bar的tooltip的底部的提交者相关信息
	 *  
	 * @title getTooltipSubmitterInfo
	 * @createdDate 2020-11-06 19:38
	 * @lastModifiedDate 2020-11-06 19:38
	 * @author yjn
	 * @since 1.7
	 *   
	 * @param pos
	 * @return
	 * @return String
	 */
	public String getTooltipSubmitterInfo(int pos) {
		StringBuilder s = new StringBuilder(2048);
		List<String> mutationList = allMutationTypesForOnePosition.get(pos);
		for (String mut : mutationList) {
			if(controller.getFinishReadSubmitterFile()) {
				if(controller.getMutation2SubmitterInfMap().getMutation2SubmitterInfMap().get(pos + mut) != null) {
					SubmitterInfo submitterInfo = controller.getMutation2SubmitterInfMap().getMutation2SubmitterInfMap()
							.get(pos + mut);
					s.append("<b>").append(pos + mut).append(": ").append("</b>");
//					s.append("<b><font face=\"黑体\">").append(pos + mut).append(": ").append("</font></b>");
					s.append("First discovered by ").append(submitterInfo.getSubmitter()).append(". ");
					s.append("The high-quality genome (").append(submitterInfo.getLeafName()).append(") with ");
					s.append(pos + mut).append(" was submitted on ").append(submitterInfo.getSubmitDate()).append(".");
					s.append("<br>");
				}
			}
			
		}
		return s.toString();
	}

	/**
	 * 
	 * 获取氨基酸突变信息
	 * 
	 * @title getAAMutationString
	 * @createdDate
	 * @lastModifiedDate 2020-11-06 16:09
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @param mutedAlleles
	 * @param position
	 * @param sb
	 * @return void
	 */
	private void getAAMutationString(List<String> mutedAlleles, int position, StringBuilder sb) {
		// 移到了后面，因为有时候没有氨基酸突变，这个就不用显示
//		sb.append("Amino acid mutations: ");

		CDS2ProteinTranslator cds2proteinTanslator = controller.getCds2proteinTanslator();

		ResultOfAminoAcidChange aminoAcidChange = cds2proteinTanslator.getAminoAcidChange(position, mutedAlleles);

		if (aminoAcidChange.isProteinCode()) {

			List<MutItem> listOfAncestorAndCurrentNeclAA = aminoAcidChange.getListOfAncestorAndCurrentNeclAA();

			List<TwoTuple<String, String>> inputStringPairs = new ArrayList<>();

			for (MutItem mutItem : listOfAncestorAndCurrentNeclAA) {

				String ss = mutItem.getAncestralState().getAa() + mutItem.getAaPosInCDS();

				boolean isDiff = false;

				List<NuclAndAAState4OnePosition> derivedStates = mutItem.getDerivedStates();
				Set<String> mutatedAA = new HashSet<>();
				for (NuclAndAAState4OnePosition nuclAndAAState4OnePosition : derivedStates) {

					if (!mutItem.getAncestralState().getAa().equals(nuclAndAAState4OnePosition.getAa())) {
						mutatedAA.add(nuclAndAAState4OnePosition.getAa());
						isDiff = true;
					}
				}

				if (isDiff) {

					for (String mutatedA : mutatedAA) {
						ss += (mutatedA + "/");
					}
					inputStringPairs.add(new TwoTuple<String, String>(mutItem.getGeneName() + ": ",
							ss.substring(0, ss.length() - 1)));
				}

			}

			List<String> formatTwoStringPairs = FormatPrintUtil.formatTwoStringPairs(inputStringPairs);

			for (String string : formatTwoStringPairs) {
				if (string.equals(formatTwoStringPairs.get(0))) {// 有氨基酸突变才显示"Amino acid mutations: "
					sb.append("Amino acid mutations: ");
				}
				sb.append(string).append(", ");
				sb.deleteCharAt(sb.length() - 2);
				sBuilder.append("<br>");
			}

		}

	}

	/**
	 * 
	 * 获取某一位置的时间对应的突变频率数据，供mutation frequency bar的tooltip的折线图使用。（该方法返回的就是折线图的横纵坐标）
	 * 
	 * @title getPloygonPlotData
	 * @createdDate
	 * @lastModifiedDate 2020-10-10 17:10
	 * @author
	 * 
	 * @param pos
	 * @return
	 * @return MutationFrequencyValuesByDate
	 */
	public MutationFrequencyValuesByDate getPloygonPlotData(int pos) {
		if (controller == null) {
			System.err.println(getClass() + " Error you should invoke this way only in Junit test!");
			return null;
		}
		//进行该步骤前需要先setRoot
		mutationFreqByDateCalculator.setData(rootNode, controller.getTreeLayoutProperties().getLeavesMarginDate());
//		List<String> yearMouthStrings = mutationFreqByDateCalculator.getYearMouthStrings();
		List<String> yearMouthStrings = mutationFreqByDateCalculator.getSplitingDates4GivenIntervalInString();
		// 提供折线图的横坐标日期
		String[] array = yearMouthStrings.toArray(new String[1]);
		// ret.first为日期对应的突变频率信息，纵坐标
		Map<String, List<LocalDate>> mutatedState2DateMap = mutationFreqByDateCalculator.getMutatedLeavesDateWithoutOG(pos);
		double[] ret = mutationFreqByDateCalculator.getOnePositionMutationFrequencyByDate(mutatedState2DateMap);

		double sumFreq = mutationFreqByDateCalculator.calculateSumFreq(mutatedState2DateMap);
		if (sumFreq != mutationCountsOfEachPosition[pos - 1]) {
			System.err.println("calculated bar plot mutation freq is " + sumFreq + ". While total calculated is "
					+ mutationCountsOfEachPosition[pos - 1] + "  " + getClass());
		}

		return new MutationFrequencyValuesByDate(array, ret);
	}

	/**
	 * 
	 * 调用此方法前必须先调用getPloygonPlotData()方法，因为mutationFreqByDateCalculator在getPloygonPlotData()中被setData
	 * 
	 * @title getYearMouthDate4LinePlot
	 * @createdDate
	 * @lastModifiedDate 2020-10-12 16:42
	 * @author
	 * @since 1.7
	 * 
	 * @return
	 * @return List<Date>
	 */
	public List<LocalDate> getYearMouthDate4LinePlot() {
		return mutationFreqByDateCalculator.getSplitingDate4GivenInterval();
	}

	public void setRootNode(GraphicsNode parentNode) {
		this.rootNode = parentNode;
	}

	public void setController(SarsCov2ViewerController controller) {
		this.controller = controller;

	}

	public void setMutationFrequencyOfEachPosition(double[] mutationCountsOfEachPosition) {
		this.mutationCountsOfEachPosition = mutationCountsOfEachPosition;
	}

	public void setAllMutationTypesForOnePosition(Map<Integer, List<String>> allMutationTypesForOnePosition) {
		this.allMutationTypesForOnePosition = allMutationTypesForOnePosition;
	}

	/**
	 * 
	 * 获得一个位置的所有衍生状态的String(各状态间用逗号分隔)
	 * 
	 * @title getAllMutationTypesForOnePosition
	 * @createdDate
	 * @lastModifiedDate
	 * @author
	 * @since 1.7
	 * 
	 * @param pos
	 * @return
	 * @return String
	 */
	public String getAllMutationTypesForOnePosition(int pos) {
		List<String> list = allMutationTypesForOnePosition.get(pos);
		if (list == null) {
			list = Collections.emptyList();
		}
		return getFormatedDrivedAlleles(list);
	}

	/**
	 * 
	 * 传入某一位置的所有衍生状态列表，输出成逗号连接的String
	 * 
	 * @title getFormatedDrivedAlleles
	 * @createdDate
	 * @lastModifiedDate
	 * @author
	 * @since 1.7
	 * 
	 * @param value
	 * @return
	 * @return String
	 */
	private String getFormatedDrivedAlleles(Collection<String> value) {
		sBuilder.setLength(0);
		for (String string : value) {
			sBuilder.append(string).append(" , ");
		}
		sBuilder.delete(sBuilder.length() - 3, sBuilder.length());

		return sBuilder.toString();
	}

}
