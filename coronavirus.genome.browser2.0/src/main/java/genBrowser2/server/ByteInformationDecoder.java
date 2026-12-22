package genBrowser2.server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import egps.module.ncov.model.entity.Country;
import egps.module.ncov.model.entity.CountryJsonOperator;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.IOEncapsulator;
import genBrowser2.model.minimalism.IntegerToByteArrayInterpreter;
import genBrowser2.model.minimalism.MinimalismNode;

/**
 * 可以参见 TreeDecoder4MinimalismNodes 类的说明，这里是具体的编码解码过程。
 * 
 * @author yudalang
 *
 */
public class ByteInformationDecoder {

	public static final char BLANK_CHAR = ' ';
	public static final int NO_AGE_INFORMATION_INDEX = -1;
	public static final int NO_CONFIDENCE_INTERVAL_INFORMATION_INDEX = -1;
	public final static byte DOT = '.';

	/**
	 * Missing value should lower than this value.
	 */
	public static final int MISSING_VALUE_UP_BOUND = 0;

	private final Map<Integer, String> countrymap;

	private CGB2ParsedResult result;

	private static ByteInformationDecoder byteInformationDecoder;

	private ByteInformationDecoder() {
		// 将国家从index转化为真实name的map
		CountryJsonOperator countryJsonOperator = new CountryJsonOperator();
		List<Country> allCountryCountries = null;
		try {
			allCountryCountries = countryJsonOperator.getAllCountryCountries();
		} catch (IOException e) {
			e.printStackTrace();
		}
		countrymap = new HashMap<Integer, String>();
		for (Country country : allCountryCountries) {
			countrymap.put(country.getDiallingCode(), country.getCountryName());
		}
	}

	public ByteInformationDecoder(CGB2ParsedResult result) {
		this();
		this.result = result;
		byteInformationDecoder = this;
	}

	public static ByteInformationDecoder getByteInformationDecoder() {
		return byteInformationDecoder;
	}

	/**
	 * 得到一个节点的日期信息，这个方法内外节点都适用。
	 * 
	 * @param node
	 * @return
	 */
	public LocalDate getDateFromNodeInformation(MinimalismNode node) {
		int dateDays = getDateIndexCurrentTo20191201(node);
		LocalDate date = IOEncapsulator.getDateAccording2daysDiffWithReferencedDate(dateDays);
		return date;
	}

	/**
	 * 不管是内节点还是外节点，信息数组的第一个元素都是收集日期。
	 * 
	 * @param node
	 * @return
	 */
	public int getDateIndexCurrentTo20191201(MinimalismNode node) {
		byte[] information = node.information;
		byte[] indexOfEachField = node.indexOfEachField;

		final int dateFieldStartIndex = 0;
		final int dateFieldEndIndex = indexOfEachField[0];

		int dateDays = IntegerToByteArrayInterpreter.byteArray2integer(information, dateFieldStartIndex,
				dateFieldEndIndex);
		return dateDays;
	}

	/**
	 * <pre>
	 * 日期：节点索引号：性别: 年龄：国家：省份 : 最后放突变
	 * </pre>
	 * 
	 * 第二个元素是节点索引号。 索引下标是 0 - 1
	 * 
	 * @param node
	 * @return
	 */
	public int getLeafIndex(MinimalismNode node) {
		byte[] indexOfEachField = node.indexOfEachField;
		byte[] information = node.information;

		if (node.children == null) {
			int byteArray2integer = IntegerToByteArrayInterpreter.byteArray2integer(information, indexOfEachField[0],
					indexOfEachField[1]);
			return byteArray2integer;
		} else {
			throw new IllegalArgumentException("This is not the leaf.");
		}

	}

	/**
	 * <pre>
	 * 日期：节点索引号：性别: 年龄：国家：省份 : 最后放突变
	 * </pre>
	 * 
	 * 第三个元素，索引下标是 1 - 2<br>
	 * 返回空白的' '，如果没有性别信息
	 * 
	 * @param node
	 * @return
	 */
	public char getLeafSexual(MinimalismNode node) {
		byte[] indexOfEachField = node.indexOfEachField;
		byte[] information = node.information;

		if (node.children == null) {

			int startIndex = indexOfEachField[1];
			int endIndex = indexOfEachField[2];

			if (endIndex == startIndex) {
				return BLANK_CHAR;
			} else {
				return (char) information[startIndex];
			}
		} else {
			throw new IllegalArgumentException("This is not the leaf.");
		}

	}

	/**
	 * <pre>
	 * 日期：节点索引号：性别: 年龄：国家：省份 : 最后放突变
	 * </pre>
	 * 
	 * 第四个元素是年龄，索引下标是 2 - 3
	 * 
	 * 返回-1，如果没有年龄信息
	 * 
	 * @param node
	 * @return
	 */
	public double getLeafAge(MinimalismNode node) {
		byte[] indexOfEachField = node.indexOfEachField;
		byte[] information = node.information;

		if (node.children != null) {
			throw new IllegalArgumentException("This is not the leaf.");
		}

		byte startInclusive = indexOfEachField[2];
		byte endExclusive = indexOfEachField[3];

		if (endExclusive == startInclusive) {
			return NO_AGE_INFORMATION_INDEX;
		}

		String string = new String(information, startInclusive, endExclusive - startInclusive,
				StandardCharsets.US_ASCII);
		return Double.parseDouble(string);

	}

	/**
	 * <pre>
	 * 日期：节点索引号：性别: 年龄：国家：省份 : 最后放突变
	 * </pre>
	 * 
	 * 第五个元素：国家，索引下标是 3 - 4
	 * 
	 * @param node
	 * @return
	 */
	public int getLeafCountryCode(MinimalismNode node) {
		byte[] indexOfEachField = node.indexOfEachField;
		byte[] information = node.information;

		if (node.children == null) {
			byte startInclusive = indexOfEachField[3];
			byte endExclusive = indexOfEachField[4];
			int byteArray2integer = IntegerToByteArrayInterpreter.byteArray2integer(information, startInclusive,
					endExclusive);
			return byteArray2integer;
		} else {
			throw new IllegalArgumentException("This is not the leaf.");
		}

	}

	/**
	 * 从节点中得到国家的字符串
	 * 
	 * @param node
	 * @return
	 */
	public String getLeafCountryString(int leafCountryCode) {
		String string = countrymap.get(leafCountryCode);
		if (string == null) {
			throw new InternalError("The contry code not found in the table, please tell the developers.");
		}
		return string;

	}

//	/**
//	 * <pre>
//	 * 日期：节点索引号：性别: 年龄：国家：省份 : 最后放突变
//	 * </pre>
//	 * 
//	 * 第六个元素省份，索引下标是 4 - 5<br>
//	 * 注意这里返回的还只是省份的index
//	 * 
//	 * @param node
//	 * @return
//	 */
//	private int getLeafProvinceCode(MinimalismNode node) {
//		byte[] indexOfEachField = node.indexOfEachField;
//		byte[] information = node.information;
//
//		if (node.children == null) {
//			int byteArray2integer = IntegerToByteArrayInterpreter.byteArray2integer(information, indexOfEachField[4],
//					indexOfEachField[5]);
//			return byteArray2integer;
//		} else {
//			throw new IllegalArgumentException("This is not the leaf.");
//		}
//
//	}

	/**
	 * 这个 Province 也是 division
	 * 
	 * @param node
	 * @return
	 */
	public String getLeafProvinceString(MinimalismNode node) {
		int leafIndex = getLeafIndex(node);
		return getLeafProvinceString(leafIndex);

	}

	public String getLeafProvinceString(int leafIndex) {
		LeafRequiredElement[] leafIndex2leafRequiredElementMaps = result.leafIndex2leafRequiredElementMaps;
		byte[] leafRequiredElementArray = result.leafRequiredElementInformationArray;

		LeafRequiredElement leafRequiredElement = leafIndex2leafRequiredElementMaps[leafIndex];

		int startIndex = leafRequiredElement.administrativeDivisionStart;
		int len = leafRequiredElement.administrativeDivisionLength;

		// 注意这里需要用UTF-8来解码，因为有些字符串是用其它方式编码的。
		return new String(leafRequiredElementArray, startIndex, len, StandardCharsets.UTF_8);
	}

	public String getLeafIsolateName(MinimalismNode node) {
		int leafIndex = getLeafIndex(node);
		return getLeafIsolateName(leafIndex);

	}

	public String getLeafIsolateName(int leafIndex) {
		LeafRequiredElement[] leafIndex2leafRequiredElementMaps = result.leafIndex2leafRequiredElementMaps;
		byte[] leafRequiredElementArray = result.leafRequiredElementInformationArray;

		LeafRequiredElement leafRequiredElement = leafIndex2leafRequiredElementMaps[leafIndex];

		int startIndex = leafRequiredElement.isolateNameStart;
		int len = leafRequiredElement.isolateNameLength;

		return new String(leafRequiredElementArray, startIndex, len, StandardCharsets.US_ASCII);

	}

	public String getLeafAccessionNumberString(MinimalismNode node) {
		int leafIndex = getLeafIndex(node);
		return getLeafAccessionNumberString(leafIndex);

	}

	public String getLeafAccessionNumberString(int leafIndex) {
		LeafRequiredElement[] leafIndex2leafRequiredElementMaps = result.leafIndex2leafRequiredElementMaps;
		byte[] leafRequiredElementArray = result.leafRequiredElementInformationArray;

		LeafRequiredElement leafRequiredElement = leafIndex2leafRequiredElementMaps[leafIndex];

		int startIndex = leafRequiredElement.accessionNumberStart;
		int len = leafRequiredElement.accessionNumberLength;

		return new String(leafRequiredElementArray, startIndex, len, StandardCharsets.US_ASCII);

	}

	/**
	 * <pre>
	 * 日期: 置信区间下限偏移量: 置信区间上移偏移量: 最后放突变
	 * </pre>
	 * 
	 * 第2个元素，索引下标是 0 - 1
	 * 
	 * @param node
	 * @return
	 */
	public int getInternalNodeFirstBound(MinimalismNode node) {
		byte[] indexOfEachField = node.indexOfEachField;
		byte[] information = node.information;

		if (node.children == null) {
			throw new IllegalArgumentException("This is not the internal node.");
		} else {

			byte startInclusive = indexOfEachField[0];
			byte endExclusive = indexOfEachField[1];
			
			if(startInclusive == endExclusive) {
				return NO_CONFIDENCE_INTERVAL_INFORMATION_INDEX;
			}
			
			int byteArray2integer = IntegerToByteArrayInterpreter.byteArray2integer(information, startInclusive,
					endExclusive);
			return byteArray2integer;
		}

	}

	/**
	 * <pre>
	 * 日期: 置信区间下限偏移量: 置信区间上移偏移量: 最后放突变
	 * </pre>
	 * 
	 * 第3个元素，索引下标是 1 - 2
	 * 
	 * @param node
	 * @return
	 */
	public int getInternalNodeLastBound(MinimalismNode node) {
		byte[] indexOfEachField = node.indexOfEachField;
		byte[] information = node.information;

		if (node.children == null) {
			throw new IllegalArgumentException("This is not the internal node.");
		} else {

			byte startInclusive = indexOfEachField[1];
			byte endExclusive = indexOfEachField[2];
			
			if(startInclusive == endExclusive) {
				return NO_CONFIDENCE_INTERVAL_INFORMATION_INDEX;
			}
			
			int byteArray2integer = IntegerToByteArrayInterpreter.byteArray2integer(information, startInclusive,
					endExclusive);
			return byteArray2integer;
		}

	}

	public CGB2ParsedResult getResult() {
		return result;
	}

	
	/**
	 * 
	 * 输入CGBID，获得感兴趣的节点
	 *  
	 * @title getInterestedNode
	 * @createdDate 2023-03-30 11:41
	 * @lastModifiedDate 2023-03-30 11:41
	 * @since 1.7
	 *   
	 * @param firstID
	 * @param secondID
	 * @param byteInformationParser
	 * @return
	 * @return MinimalismNode
	 */
	public MinimalismNode getInterestedNode(int firstID, int secondID) {

		Function<MinimalismNode, Boolean> action = node -> {
			CGBID cgbid = node.cgbid;
			if (firstID == cgbid.getFirstID() && secondID == cgbid.getSecondID()) {
				return true;
			}
			return false;
		};
		
		Optional<MinimalismNode> pickNodeByCGBID = result.fastIterateTree2getNode(action);

		if (!pickNodeByCGBID.isPresent()) {
			// Should handle this
			throw new InputMismatchException("Sorry, can not found the coresponding internal node of target CGBID.\t"
					+ firstID + "\t" + secondID);
		}

		return pickNodeByCGBID.get();
	}
}
