package egps.valuable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import egps.common.model.datatransfer.TwoTuple;

public class FormatPrintUtil {

	private FormatPrintUtil() {

	}

	/**
	 * 下面是使用示例：
	 * 
	 * <pre>
	 * List<String> inputStrings = Arrays.asList("a", "b", "c", "d", "e");
	 * 
	 * Function<String, String> func = e -> {
	 * 	return "|" + e + "56456456|";
	 * };
	 * 
	 * List<String> formatListOfStrings = FormatPrintUtil.formatListOfStrings(inputStrings, 2, func);
	 * 
	 * for (String string : formatListOfStrings) {
	 * 	System.out.println(string);
	 * }
	 * </pre>
	 * 
	 * @title formatListOfStrings
	 * @createdDate 2020-10-27 10:57
	 * @lastModifiedDate 2020-10-27 10:57
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param <T>
	 * @param input
	 * @param size  : 要划分的数量
	 * @param func
	 * 
	 * @return List<String>
	 */
	public static <T> List<String> formatListOfStrings(List<T> input, int size, Function<T, String> func) {

		if (size < 1) {
			throw new IllegalArgumentException(size + " should greater than 0!");
		}
		List<String> retList = new ArrayList<>();

		StringBuilder sBuilder = new StringBuilder();
		int index = 1;
		for (T ele : input) {

			String apply = func.apply(ele);
			sBuilder.append(apply).append(", ");

			if (index % size == 0) {
				retList.add(sBuilder.substring(0, sBuilder.length() - 2));
				sBuilder.setLength(0);
			}

			index++;
		}

		if (sBuilder.length() > 2) {
			retList.add(sBuilder.substring(0, sBuilder.length() - 2));
		}

		return retList;
	}

	/**
	 * 
	 * Usage:
	 * 
	 * <pre>
	 * List<TwoTuple<String, String>> inputStringPairs = new ArrayList<>();
		inputStringPairs.add(new TwoTuple<String, String>("Orf1ab: ", "abc1"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf1ab: ", "abc2"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf1ab: ", "abc3"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf1ab: ", "abc4"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf1a: ", "abc4"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf4: ", "abc4"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf5: ", "abc4"));
		
		List<String> formatTwoStringPairs = formatTwoStringPairs(inputStringPairs);
		
		for (String string : formatTwoStringPairs) {
			System.out.println(string);
		}
		Than we get:
		
		Orf1a: abc4
	Orf4: abc4
	Orf1ab: abc1 , abc2 , abc3 , abc4
	Orf5: abc4
	 * </pre>
	 * 
	 * @title formatTwoStringPairs
	 * @createdDate 2020-10-28 15:52
	 * @lastModifiedDate 2020-10-28 15:52
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param inputStringPairs
	 * @return List<String>
	 */
	public static List<String> formatTwoStringPairs(List<TwoTuple<String, String>> inputStringPairs) {
		Map<String, StringBuilder> map = new HashMap<>();

		for (TwoTuple<String, String> twoTuple : inputStringPairs) {
			StringBuilder sb = map.get(twoTuple.first);
			if (sb == null) {

				StringBuilder stringBuilder = new StringBuilder(twoTuple.second);
				map.put(twoTuple.first, stringBuilder);
			} else {
				sb.append(" , ").append(twoTuple.second);
			}

		}

		List<String> list = new ArrayList<>();
		map.forEach((a, b) -> {

			b.insert(0, a);
			list.add(b.toString());
		});

		return list;
	}

	public static List<String> formatTwoStringPairsWithFirstDiff(List<TwoTuple<String, String>> inputStringPairs,
			int firstLineCount, int otherLineCount) {
		Map<String, List<String>> map = new HashMap<>();
		StringBuilder stringBuilder = new StringBuilder();

		for (TwoTuple<String, String> twoTuple : inputStringPairs) {
			List<String> list = map.get(twoTuple.first);
			if (list == null) {
				List<String> aList = new ArrayList<>();
				aList.add(twoTuple.second);
				map.put(twoTuple.first, aList);
			} else {
				list.add(twoTuple.second);
			}
		}

		List<String> list = new ArrayList<>();
		
		map.forEach((a,b) ->{
			stringBuilder.setLength(0);
			
			stringBuilder.append(a);
			
			int size = b.size();
			
			if (size > firstLineCount) {
				// This is the first line
				stringBuilder.append(b.get(0));
				for (int i = 1; i < firstLineCount; i++) {
					stringBuilder.append(", ").append(b.get(i));
				}
				list.add(stringBuilder.toString());
				
				// not first line
				stringBuilder.setLength(0);
				for (int i = firstLineCount; i < size; i++) {
					stringBuilder.append(b.get(i)).append(", ");
					
					if ( (i - firstLineCount + 1) % otherLineCount == 0) {
						list.add(stringBuilder.deleteCharAt(stringBuilder.length() - 2).toString());
						stringBuilder.setLength(0);
					}
				}
				
				if (stringBuilder.length()>2) {
					list.add(stringBuilder.deleteCharAt(stringBuilder.length() - 2).toString());
				}
			}else {
				stringBuilder.append(b.get(0));
				for (int i = 1; i < size; i++) {
					stringBuilder.append(", ").append(b.get(i));
				}
				list.add(stringBuilder.toString());
			}
		});

		return list;
	}

	public static void main(String[] args) {
		List<TwoTuple<String, String>> inputStringPairs = new ArrayList<>();
		inputStringPairs.add(new TwoTuple<String, String>("Orf1ab: ", "abc1"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf1ab: ", "abc2"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf1ab: ", "abc3"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf1ab: ", "abc4"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf1a: ", "abc4"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf4: ", "abc4"));
		inputStringPairs.add(new TwoTuple<String, String>("Orf5: ", "abc4"));

		List<String> formatTwoStringPairs = formatTwoStringPairsWithFirstDiff(inputStringPairs,1,2);

		for (String string : formatTwoStringPairs) {
			System.out.println(string);
		}
	}

	/**
	 * 
	 * Patient Gender: Female/Male/Unknown
	 * 
	 * @title getGenderFormally
	 * @createdDate 2020-10-28 16:44
	 * @lastModifiedDate 2020-10-28 16:44
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param sexual
	 * @return
	 * @return String
	 */
	public static String getGenderFormally(char sexual) {
		String ret = "Unknown";

		if (sexual == 'M') {
			ret = "Male";

		} else if (sexual == 'F') {
			ret = "Female";
		}
		// else is whitespace
		// Character.isWhitespace(node.getSexual())

		return ret;
	}
}
