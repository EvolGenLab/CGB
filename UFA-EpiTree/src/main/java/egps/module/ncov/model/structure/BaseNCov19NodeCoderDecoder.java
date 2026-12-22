package egps.module.ncov.model.structure;

import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.evoltree.treelightmodel.AbstractNodeCoderDecoder;
import egps.module.ncov.ConstantValues;
import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 
 * 专门针对这个Node的一个编码解码，只要写如何编码，如何解码的代码即可。
 * 
 * @title BaseNCov19NodeCoderDecoder
 * @createdDate 2021-03-04 09:45
 * @lastModifiedDate 2021-03-04 09:45
 * @author yudalang
 * @since 1.7
 *
 */
public abstract class BaseNCov19NodeCoderDecoder<T extends Node4BasicNCov19> extends AbstractNodeCoderDecoder<T> {

	protected static final char VerticalLine = '|';
	/**
	 * 也有可能这个是个Name indexes！
	 */
	protected static final int INDEX_NAME = 0;
	protected static final double GENOME_SIZE = NeededResource4SARSCov2.GENOME_SIZE;

	private final int char0indexMinus1 = '0' - 1;
	private final int char9indexPlus1 = '9' + 1;

	protected DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("MMddyy");
	protected DecimalFormat decimalFormat = new DecimalFormat("#.##");

	private ParserAssistant parserAssistant = new ParserAssistant();
	private boolean assignEmptyMutationsWithConstantValue = false;
	protected LocalDate[] localDatePool;

	protected final Class<T> clzToCreateNode;

	public BaseNCov19NodeCoderDecoder(Class<T> clzToCreateNode) {
		this.clzToCreateNode = clzToCreateNode;
	}

	public List<IMutation4Rec> assignMutation(String string) {
		if (string == null || string.isEmpty()) {
			if (assignEmptyMutationsWithConstantValue) {
				return ConstantValues.getEmptyMutations();
			} else {
				return new ArrayList<>();
			}
		}
		List<IMutation4Rec> ret = new ArrayList<>();

		int i = 0;
		int j = string.indexOf(VerticalLine, 0); // first substring

		while (j >= 0) {
			if (i == j) {
				throw new IllegalArgumentException("Please check you input mutation string.");
			} else {
				String substring = string.substring(i, j);
				IMutation4Rec parseOneMutation = parseOneMutation(substring);
				ret.add(parseOneMutation);
			}
			i = j + 1;
			j = string.indexOf(VerticalLine, i); // rest of substrings
		}
		IMutation4Rec parseOneMutation = parseOneMutation(string.substring(i)); // last substring
		ret.add(parseOneMutation);
		return ret;
	}

	private IMutation4Rec parseOneMutation(String strTemp) {
		return MutationOperator.parseMutation(strTemp, true);
	}

	public void setAssignEmptyMutationsWithConstantValue(boolean assignEmptyMutationsWithConstantValue) {
		this.assignEmptyMutationsWithConstantValue = assignEmptyMutationsWithConstantValue;
	}

	protected String codeStringForMutationInfor(List<IMutation4Rec> mutations) {
		StringBuilder sb = new StringBuilder();
		if (mutations != null) {
			int size = mutations.size();
			for (int i = 0; i < size; i++) {
				if (i != 0) {
					sb.append("|");
				}
				IMutation mutation = mutations.get(i);
				sb.append(mutation.getFullInformation());
			}
		} else {
			sb.append("");
		}

		return sb.toString();
	}

	protected String codeString4date(LocalDate date) {

		if (IOEncapsulator.isAccessionNumberFileExportWithFormatGreaterV2) {
			int daysAccording2referencedDate = IOEncapsulator.getDaysAccording2referencedDate(date);
			return String.valueOf(daysAccording2referencedDate);
		} else {
			return dateFormat.format(date);
		}
	}

	/**
	 * 
	 * 使用了LocalDatePool降内存
	 * 
	 * @title parseString2date
	 * @createdDate 2022-03-09 16:10
	 * @lastModifiedDate 2022-03-09 16:10
	 * @author ydl,yjn
	 * @since 1.7
	 * 
	 * @param str
	 * @return
	 * @return LocalDate
	 */
	protected LocalDate parseString2date(String str) {

//		==原来====
//		if (IOEncapsulator.isAccessionNumberFileExportWithFormatV2) {
//			int parseInt = Integer.parseInt(str);
//			return IOEncapsulator.getDateAccording2daysDiffWithReferencedDate(parseInt);
//		}else {
//			LocalDate date = LocalDate.parse(str, dateFormat);
//			return date;
//		}

//		====降内存修改后====
		int parseInt;
		if (IOEncapsulator.isAccessionNumberFileExportWithFormatGreaterV2) {
			parseInt = Integer.parseInt(str);

		} else {
			LocalDate date = LocalDate.parse(str, dateFormat);
			parseInt = IOEncapsulator.getDaysAccording2referencedDate(date);
		}

		return localDatePool[parseInt + IOEncapsulator.getAdjindex()];
	}
	/**
	 * @param s
	 * @return 0 : If input string is null; length is 0 and equals "-"!
	 */
	protected double getDouble(String s) {
		return parserAssistant.getDouble(s);
	}

	protected int getInteger(String s) {
		return parserAssistant.getInteger(s);
	}

	protected String doubleTransInteger(double num) {
		return parserAssistant.doubleTransInteger(num);
	}

	@Override
	public T createNode() {
		try {
			return clzToCreateNode.newInstance();
		} catch (InstantiationException | IllegalAccessException e) {
			e.printStackTrace();
		}

		throw new InternalError("Please tell the developers the error.");
	}

}
