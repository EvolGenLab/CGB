package genBrowser2.sample;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Set;

import egps.module.ncov.model.structure.IOEncapsulator;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.server.ByteInformationDecoder;

public class FilterConditionLeafSpecificKeeper implements FilterCondition {

	private final ByteInformationDecoder byteInformationParser;

	// 是否进行了性别过滤
	private boolean sexFilter = false;
	// 是否进行了年龄过滤
	private boolean ageFilter = false;
	// 是否进行了日期过滤
	private boolean dateFilter = false;
	// 是否进行了国家过滤
	private boolean countryFilter = false;

	// 性别过滤相关,可选状态为M,F,U,MF,MU,FU,MFU
	// String sexSelectlString = "MFU";
	// 注意这里的unknown用的是 ' '，还是直接用 ByteInformationDecoder.BLANK变量好
	private char[] sexNotSelectedChars;

	// 日期过滤相关
	private int dateStartIncludeTo20191201;
	private int dateEndIncludeTo20191201;

	// 年龄过滤相关
	private int ageStartInclude;
	private int ageEndInclude;

	// 国家过滤相关
	private Set<Integer> keptCountryCodes;

	public FilterConditionLeafSpecificKeeper(ByteInformationDecoder byteInformationParser) {
		this.byteInformationParser = byteInformationParser;
	}

	@Override
	public boolean keepNode(MinimalismNode node) {

		if (node.children != null) {
			throw new InputMismatchException("The import node is not a leaf.");
		}

		if (sexFilter) {
			char leafSexual = byteInformationParser.getLeafSexual(node);
			for (char filterChar : sexNotSelectedChars) {
				if (leafSexual == filterChar) {
					// 一旦节点包含要去掉的类型就直接退出。
					return false;
				}
			}
		}

		if (ageFilter) {
			/**
			 * 没有年龄信息的外接电将会被过滤，因为他们会返回-1
			 */
			double leafAge = byteInformationParser.getLeafAge(node);
			if (leafAge < ageStartInclude || leafAge > ageEndInclude) {
				return false;
			}
		}

		if (dateFilter) {
			int dateIndexCurrentTo20191201 = byteInformationParser.getDateIndexCurrentTo20191201(node);
			if (dateIndexCurrentTo20191201 < dateStartIncludeTo20191201
					|| dateIndexCurrentTo20191201 > dateEndIncludeTo20191201) {
				return false;
			}
		}

		if (countryFilter) {
			int leafCountryCode = byteInformationParser.getLeafCountryCode(node);
			if (!keptCountryCodes.contains(leafCountryCode)) {
				return false;
			}
		}

		return true;
	}

	/**
	 * The input char is UMF while in program is ' ' , 'M' and 'F' .
	 * 
	 * @param sexualNeed2keep
	 */
	public void setSexFilter(String sexualNeed2keep) {
		// 注意这里保存的是需要去掉的项目
		// 总共为FMU
		Set<Character> totalSexual = new HashSet<>();
		totalSexual.add(ByteInformationDecoder.BLANK_CHAR);
		totalSexual.add('M');
		totalSexual.add('F');

		int length = sexualNeed2keep.length();
		for (int i = 0; i < length; i++) {
			char charAt = sexualNeed2keep.charAt(i);
			if (charAt == 'U') {
				totalSexual.remove(ByteInformationDecoder.BLANK_CHAR);
			}else {
				totalSexual.remove(charAt);
			}
		}

		int index = 0;
		sexNotSelectedChars = new char[totalSexual.size()];

		for (Character character : totalSexual) {
			sexNotSelectedChars[index] = character;
			index++;
		}

		sexFilter = true;
	}

	public void setAgeFilter(int startInclude, int endInclude) {
		ageStartInclude = startInclude;
		ageEndInclude = endInclude;

		ageFilter = true;
	}

	public void setDateFilter(String start, String end) {
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

		LocalDate startDate = LocalDate.parse(start, formatter);
		LocalDate endDate = LocalDate.parse(end, formatter);

		dateStartIncludeTo20191201 = IOEncapsulator.getDaysAccording2referencedDate(startDate);
		dateEndIncludeTo20191201 = IOEncapsulator.getDaysAccording2referencedDate(endDate);
		dateFilter = true;
	}

	public void setContryFilter(List<Integer> countryCodeList) {
		keptCountryCodes = new HashSet<>(countryCodeList);
		countryFilter = true;
	}

	public void clear() {
		sexFilter = false;
		ageFilter = false;
		dateFilter = false;
		countryFilter = false;
	}
}