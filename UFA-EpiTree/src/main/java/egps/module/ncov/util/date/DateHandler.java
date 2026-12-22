package egps.module.ncov.util.date;

import java.util.HashMap;
import java.util.Map;

public class DateHandler {
	
	private Map<String, String> mouthAbbreviationMap;
	
	public DateHandler() {
		mouthAbbreviationMap = new HashMap<>(16, 1f);
		mouthAbbreviationMap.put("January", "Jan.");
		mouthAbbreviationMap.put("February", "Feb.");
		mouthAbbreviationMap.put("March", "Mar.");
		mouthAbbreviationMap.put("April", "Apr.");
		mouthAbbreviationMap.put("May", "May.");
		mouthAbbreviationMap.put("June", "Jun.");
		mouthAbbreviationMap.put("July", "Jul.");
		mouthAbbreviationMap.put("August", "Aug.");
		mouthAbbreviationMap.put("September", "Sept.");
		mouthAbbreviationMap.put("October", "Oct.");
		mouthAbbreviationMap.put("November", "Nov.");
		mouthAbbreviationMap.put("December", "Dec.");
	}

	public Map<String, String> getMouthAbbreviationMap() {
		return mouthAbbreviationMap;
	}

	public String getMouthNameAbbr(String name) {
		String string = mouthAbbreviationMap.get(name);
		if (string == null && !name.equalsIgnoreCase("no")) {
			System.err.println(getClass() + "  " + name);
		}

		return string;
	}
	
	
	/**
	 * 用法： 先用 {@link #getHumanReadableDataFormat()} format一下，然后把str导入这个方法！
	 * 
	 * @param str
	 * @return
	 */
	public String getMouthNameAbbrAndYearMouthDay(String str) {
		int indexOf = str.indexOf(" ");
		String substring = str.substring(0, indexOf);

		String mouthNameAbbr = getMouthNameAbbr(substring);
		return mouthNameAbbr + str.substring(indexOf);
	}

	/**
	 * 用法： 先用 {@link #getHumanReadableDataFormat()} format一下，然后把str导入这个方法！
	 * 没有Day
	 * 
	 * @param str
	 * @return
	 */
	public String getMouthNameAbbrAndYearMouth(String str) {
		int indexOf = str.indexOf(" ");
		String substring = str.substring(0, indexOf);

		String mouthNameAbbr = getMouthNameAbbr(substring);

		int indexOfComma = str.indexOf(",");
		return mouthNameAbbr + str.substring(indexOfComma + 1);
	}

}
