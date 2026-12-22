package genBrowser2.server;

import static egps.module.ncov.model.structure.IOEncapsulator.indexOfDate;
import static egps.module.ncov.model.structure.IOEncapsulator.indexOfGenomeSize;
import static egps.module.ncov.model.structure.IOEncapsulator.indexOfLocationStartLine;
import static egps.module.ncov.model.structure.IOEncapsulator.indexOfMutationRate;
import static egps.module.ncov.model.structure.IOEncapsulator.indexOfTree;
import static egps.module.ncov.model.structure.IOEncapsulator.indexOfVersionInfor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import genBrowser2.model.minimalism.TreeDecoder4MinimalismNodes;

public class FastCGBDataParser {

	final byte LF = '\n';
	final byte TAB = '\t';

	byte[] leafRequiredElementArray;
	int currentIndexOfLeafRequiredElementArray = 0;

	private LeafRequiredElement[] leafIndex2leafRequiredElementMaps;

	int dataUpdateAfterRef = 0;
	String mutationStringBody;
	int constrainedFromLocation;
	int constrainedToLocation;

	TreeDecoder4MinimalismNodes decoder = new TreeDecoder4MinimalismNodes();

	Logger logger = Logger.getGlobal();

	public static final String headerStringOfAccFile = "Outgroup_GX-P1E	Outgroup_GX-P1E\nOutgroup_RaTG13	Outgroup_RaTG13\n\n";

	public void firstStep2parseAccessionNumberFileBytes(byte[] accessionFileByte) {
		int lengthOfaccessionFile = accessionFileByte.length;
		logger.log(Level.INFO, "Size of accessionFileByte is {0}", lengthOfaccessionFile);
		/**
		 * yudalang: 这里的 + 0.4 的系数是为了扩增 省份信息所需要的。有可能会不够，但是我这里取值是比较大的，所以应该是够了的。
		 */
		leafRequiredElementArray = new byte[(int) (lengthOfaccessionFile + 0.4 * lengthOfaccessionFile)];
		initializeAccessionFileRelatedProperties(accessionFileByte);
		accessionFileByte = null;
	}

	public CGB2ParsedResult secondStep2parseMainDataFileBytes(byte[] mainDataFileByte) {
		int lengthOfMainDataFile = mainDataFileByte.length;
		logger.log(Level.INFO, "Size of mainDataFileByte is {0}", lengthOfMainDataFile);

		int lineStartIndex = 0;
		int lineIndex = 0;

		int startIndexOfTree = 0, endIndexOfTree = 0;
		int startIndexOfMutationString = 0, endIndexOfMutationString = 0;

		List<int[]> divisionIndex2divisionRegionInFileList = new ArrayList<>(32768);

		for (int i = 0; i < lengthOfMainDataFile; i++) {
			byte curr = mainDataFileByte[i];
			// System.out.print((char) curr);
			if (curr == LF) {

				// System.out.println(new String(mainDataFileByte, lineStartIndex, i -
				// lineStartIndex, StandardCharsets.US_ASCII));
				// Start of handling process
				switch (lineIndex) {
				case indexOfVersionInfor:
					// Content: #SARS-CoV-2 format eGPS v2.0 // We need to get the version
					// information
					byte version = mainDataFileByte[i - 3];
					final byte zeroByte = '0';
					if (version - zeroByte != 3) {
//						String string = new String(mainDataFileByte, lineStartIndex, i - lineStartIndex,
//								StandardCharsets.US_ASCII);
						// System.out.println(string);
						// throw new InputMismatchException("The version is not match, please input the
						// version 3");
					}
					break;
				case indexOfDate:
					//
					final int dateStartInLine = "Updated on ".length() + lineStartIndex;
					int dateEndInLine = dateStartInLine + 1;
					while (dateEndInLine < i) {
						if (mainDataFileByte[dateEndInLine] == ':') {
							break;
						}
						dateEndInLine++;
					}
					String dayAfterRefString = new String(mainDataFileByte, dateStartInLine,
							dateEndInLine - dateStartInLine, StandardCharsets.US_ASCII);
					dataUpdateAfterRef = Integer.parseInt(dayAfterRefString);

					break;
				case indexOfGenomeSize:
					final byte F = 'f', R = 'r';
					final byte T = 't', O = 'o';
					int tmpIndex = 30 + lineStartIndex;
					int startIndexOfFrom = 0, startIndexOfTo = 0;
					int endIndexOfFrom = 0, endIndexOfTo = i;
					while (tmpIndex < endIndexOfTo) {
						if (mainDataFileByte[tmpIndex] == F && mainDataFileByte[tmpIndex + 1] == R) {
							// 加上5是因为 "from " 有五个字符
							startIndexOfFrom = tmpIndex + 5;
						} else if (mainDataFileByte[tmpIndex] == T && mainDataFileByte[tmpIndex + 1] == O) {
							// 加上3是因为 "to " 有3个字符
							startIndexOfTo = tmpIndex + 3;
							endIndexOfFrom = tmpIndex - 1;
							break;
						}
						tmpIndex++;
					}
					String s1 = new String(mainDataFileByte, startIndexOfFrom, endIndexOfFrom - startIndexOfFrom,
							StandardCharsets.US_ASCII);
					constrainedFromLocation = Integer.parseInt(s1);
					String s2 = new String(mainDataFileByte, startIndexOfTo, endIndexOfTo - startIndexOfTo,
							StandardCharsets.US_ASCII);
					constrainedToLocation = Integer.parseInt(s2);
					break;
				case indexOfMutationRate:
					startIndexOfMutationString = lineStartIndex;
					endIndexOfMutationString = i;
					break;
				case indexOfTree:
					startIndexOfTree = lineStartIndex;
					endIndexOfTree = i;
					break;
				case indexOfLocationStartLine:
					// First line of Province (division)
//					String string = new String(mainDataFileByte, lineStartIndex, i - lineStartIndex,
//							StandardCharsets.US_ASCII);
//					System.out.println(string);

					int startOfDivision = lineStartIndex;
					while (startOfDivision < i) {
						if (mainDataFileByte[startOfDivision] == '\t') {
							startOfDivision++;
							break;
						}
						startOfDivision++;
					}

					divisionIndex2divisionRegionInFileList.add(new int[] { startOfDivision, i - startOfDivision });

					break;
				default:
					// line of divisions
					startOfDivision = lineStartIndex;
					while (startOfDivision < i) {
						if (mainDataFileByte[startOfDivision] == '\t') {
							startOfDivision++;
							break;
						}
						startOfDivision++;
					}

					divisionIndex2divisionRegionInFileList.add(new int[] { startOfDivision, i - startOfDivision });
					break;
				}
				// End of handling process

				lineStartIndex = i + 1;
				lineIndex++;
			}
		}

		decoder.setLeafIndex2leafRequiredElementMaps(leafIndex2leafRequiredElementMaps,
				divisionIndex2divisionRegionInFileList);
		decoder.setCompleteLine(mainDataFileByte);
		CGB2ParsedResult produceMinimalismNode = decoder.produceMinimalismNode(startIndexOfTree, endIndexOfTree);
		this.mutationStringBody = new String(mainDataFileByte, startIndexOfMutationString,
				endIndexOfMutationString - startIndexOfMutationString, StandardCharsets.US_ASCII);

		// 合并数据信息数组
		for (LeafRequiredElement ele : leafIndex2leafRequiredElementMaps) {
			if (ele != null) {
				int administrativeDivisionStart = ele.administrativeDivisionStart;
				int administrativeDivisionLength = ele.administrativeDivisionLength;

				if (administrativeDivisionLength == 0) {
					continue;
				}

//				if (currentIndexOfLeafRequiredElementArray + administrativeDivisionLength > leafRequiredElementArray.length) {
//					System.err.println("Sorry");
//				}
				System.arraycopy(mainDataFileByte, administrativeDivisionStart, leafRequiredElementArray,
						currentIndexOfLeafRequiredElementArray, administrativeDivisionLength);
				ele.administrativeDivisionStart = currentIndexOfLeafRequiredElementArray;
				currentIndexOfLeafRequiredElementArray += administrativeDivisionLength;

//				String str = new String(leafRequiredElementArray, ele.administrativeDivisionStart,
//						administrativeDivisionLength, StandardCharsets.US_ASCII);
//				System.out.println(str);
			}
		}
		// don not forget to clear
		mainDataFileByte = null;
		divisionIndex2divisionRegionInFileList = null;

		byte[] rightSizeLeafRequiredElementArray = Arrays.copyOf(leafRequiredElementArray,
				currentIndexOfLeafRequiredElementArray);
		produceMinimalismNode.leafRequiredElementInformationArray = rightSizeLeafRequiredElementArray;
		produceMinimalismNode.leafIndex2leafRequiredElementMaps = leafIndex2leafRequiredElementMaps;

		leafIndex2leafRequiredElementMaps = null;
		leafRequiredElementArray = null;

		return produceMinimalismNode;
	}

//	private CGB2ParsedResult parseTreeFromAllBytes(byte[] mainDataFileByte, byte[] accessionFileByte) {
//		int lengthOfMainDataFile = mainDataFileByte.length;
//		int lengthOfaccessionFile = accessionFileByte.length;
//
//		logger.log(Level.INFO, "Size of mainDataFileByte is {0}", lengthOfMainDataFile);
//		logger.log(Level.INFO, "Size of accessionFileByte is {0}", lengthOfaccessionFile);
//
//		leafRequiredElementArray = new byte[(int) (lengthOfaccessionFile + 0.3 * lengthOfMainDataFile)];
//		initializeAccessionFileRelatedProperties(accessionFileByte);
//		accessionFileByte = null;
//
//		int lineStartIndex = 0;
//		int lineIndex = 0;
//
//		int startIndexOfTree = 0, endIndexOfTree = 0;
//		int startIndexOfMutationString = 0, endIndexOfMutationString = 0;
//
//		List<int[]> divisionIndex2divisionRegionInFileList = new ArrayList<>(32768);
//
//		for (int i = 0; i < lengthOfMainDataFile; i++) {
//			byte curr = mainDataFileByte[i];
//			// System.out.print((char) curr);
//			if (curr == LF) {
//
//				// System.out.println(new String(mainDataFileByte, lineStartIndex, i -
//				// lineStartIndex, StandardCharsets.US_ASCII));
//				// Start of handling process
//				switch (lineIndex) {
//				case indexOfVersionInfor:
//					// Content: #SARS-CoV-2 format eGPS v2.0 // We need to get the version
//					// information
//					byte version = mainDataFileByte[i - 3];
//					final byte zeroByte = '0';
//					if (version - zeroByte != 3) {
////						String string = new String(mainDataFileByte, lineStartIndex, i - lineStartIndex,
////								StandardCharsets.US_ASCII);
//						// System.out.println(string);
//						// throw new InputMismatchException("The version is not match, please input the
//						// version 3");
//					}
//					break;
//				case indexOfDate:
//					//
//					final int dateStartInLine = "Updated on ".length() + lineStartIndex;
//					int dateEndInLine = dateStartInLine + 1;
//					while (dateEndInLine < i) {
//						if (mainDataFileByte[dateEndInLine] == ':') {
//							break;
//						}
//						dateEndInLine++;
//					}
//					String dayAfterRefString = new String(mainDataFileByte, dateStartInLine,
//							dateEndInLine - dateStartInLine, StandardCharsets.US_ASCII);
//					dataUpdateAfterRef = Integer.parseInt(dayAfterRefString);
//
//					break;
//				case indexOfGenomeSize:
//					final byte F = 'f', R = 'r';
//					final byte T = 't', O = 'o';
//					int tmpIndex = 30 + lineStartIndex;
//					int startIndexOfFrom = 0, startIndexOfTo = 0;
//					int endIndexOfFrom = 0, endIndexOfTo = i;
//					while (tmpIndex < endIndexOfTo) {
//						if (mainDataFileByte[tmpIndex] == F && mainDataFileByte[tmpIndex + 1] == R) {
//							// 加上5是因为 "from " 有五个字符
//							startIndexOfFrom = tmpIndex + 5;
//						} else if (mainDataFileByte[tmpIndex] == T && mainDataFileByte[tmpIndex + 1] == O) {
//							// 加上3是因为 "to " 有3个字符
//							startIndexOfTo = tmpIndex + 3;
//							endIndexOfFrom = tmpIndex - 1;
//							break;
//						}
//						tmpIndex ++;
//					}
//					String s1 = new String(mainDataFileByte, startIndexOfFrom,
//							endIndexOfFrom - startIndexOfFrom, StandardCharsets.US_ASCII);
//					constrainedFromLocation = Integer.parseInt(s1);
//					String s2 = new String(mainDataFileByte, startIndexOfTo,
//							endIndexOfTo - startIndexOfTo, StandardCharsets.US_ASCII);
//					constrainedToLocation = Integer.parseInt(s2);
//					break;
//				case indexOfMutationRate:
//					startIndexOfMutationString = lineStartIndex;
//					endIndexOfMutationString = i;
//					break;
//				case indexOfTree:
//					startIndexOfTree = lineStartIndex;
//					endIndexOfTree = i;
//					break;
//				case indexOfLocationStartLine:
//					// First line of Province (division)
////					String string = new String(mainDataFileByte, lineStartIndex, i - lineStartIndex,
////							StandardCharsets.US_ASCII);
////					System.out.println(string);
//
//					int startOfDivision = lineStartIndex;
//					while (startOfDivision < i) {
//						if (mainDataFileByte[startOfDivision] == '\t') {
//							startOfDivision++;
//							break;
//						}
//						startOfDivision++;
//					}
//
//					divisionIndex2divisionRegionInFileList.add(new int[] { startOfDivision, i - startOfDivision });
//
//					break;
//				default:
//					// line of divisions
//					startOfDivision = lineStartIndex;
//					while (startOfDivision < i) {
//						if (mainDataFileByte[startOfDivision] == '\t') {
//							startOfDivision++;
//							break;
//						}
//						startOfDivision++;
//					}
//
//					divisionIndex2divisionRegionInFileList.add(new int[] { startOfDivision, i - startOfDivision });
//					break;
//				}
//				// End of handling process
//
//				lineStartIndex = i + 1;
//				lineIndex++;
//			}
//		}
//
//		decoder.setLeafIndex2leafRequiredElementMaps(leafIndex2leafRequiredElementMaps,
//				divisionIndex2divisionRegionInFileList);
//		decoder.setCompleteLine(mainDataFileByte);
//		CGB2ParsedResult produceMinimalismNode = decoder.produceMinimalismNode(startIndexOfTree, endIndexOfTree);
//		this.mutationStringBody = new String(mainDataFileByte, startIndexOfMutationString,
//				endIndexOfMutationString - startIndexOfMutationString, StandardCharsets.US_ASCII);
//
//		// 合并数据信息数组
//		for (LeafRequiredElement ele : leafIndex2leafRequiredElementMaps) {
//			if (ele != null) {
//				int administrativeDivisionStart = ele.administrativeDivisionStart;
//				int administrativeDivisionLength = ele.administrativeDivisionLength;
//
//				if (administrativeDivisionLength == 0) {
//					continue;
//				}
//
////				if (currentIndexOfLeafRequiredElementArray + administrativeDivisionLength > leafRequiredElementArray.length) {
////					System.err.println("Sorry");
////				}
//				System.arraycopy(mainDataFileByte, administrativeDivisionStart, leafRequiredElementArray,
//						currentIndexOfLeafRequiredElementArray, administrativeDivisionLength);
//				ele.administrativeDivisionStart = currentIndexOfLeafRequiredElementArray;
//				currentIndexOfLeafRequiredElementArray += administrativeDivisionLength;
//
////				String str = new String(leafRequiredElementArray, ele.administrativeDivisionStart,
////						administrativeDivisionLength, StandardCharsets.US_ASCII);
////				System.out.println(str);
//			}
//		}
//		// don not forget to clear
//		mainDataFileByte = null;
//		divisionIndex2divisionRegionInFileList = null;
//
//		byte[] rightSizeLeafRequiredElementArray = Arrays.copyOf(leafRequiredElementArray,
//				currentIndexOfLeafRequiredElementArray);
//		produceMinimalismNode.leafRequiredElementArray = rightSizeLeafRequiredElementArray;
//		produceMinimalismNode.leafIndex2leafRequiredElementMaps = leafIndex2leafRequiredElementMaps;
//
//		leafIndex2leafRequiredElementMaps = null;
//		leafRequiredElementArray = null;
//
//		return produceMinimalismNode;
//	}

	public CGB2ParsedResult parseTreeFromAllBytes(String mainDataFilePath, String accessionFilePath) throws Exception {

		byte[] mainDataFileByte = Files.readAllBytes(Paths.get(mainDataFilePath));
		byte[] accessionFileByte = Files.readAllBytes(Paths.get(accessionFilePath));

		firstStep2parseAccessionNumberFileBytes(accessionFileByte);
		return secondStep2parseMainDataFileBytes(mainDataFileByte);

	}

	private void initializeAccessionFileRelatedProperties(byte[] accessionFileByte) {
		int lengthOfMainDataFile;
		ArrayList<LeafRequiredElement> arrayList = new ArrayList<>(8388608);
		lengthOfMainDataFile = accessionFileByte.length;

		LeafRequiredElement currAccessionNumberIndex = new LeafRequiredElement();

		// 第一个，序号0，是空
		arrayList.add(null);
		int isolateNameStart = headerStringOfAccFile.length();
		int isolateNameEnd = 0;

		int accessionNumberStart = 0;
		int accessionNumberEnd = 0;

		for (int i = isolateNameStart; i < lengthOfMainDataFile; i++) {
			byte curr = accessionFileByte[i];

			if (curr == LF) {
				// index++;
				if (i == accessionNumberEnd + 1) {
					// this line is empty
					isolateNameStart = i + 1;
					accessionNumberEnd = i;
					arrayList.add(null);
					continue;
				}
				accessionNumberEnd = i;

				{
					int lenOfIsolateName = isolateNameEnd - isolateNameStart;
					currAccessionNumberIndex.isolateNameStart = currentIndexOfLeafRequiredElementArray;
					currAccessionNumberIndex.isolateNameLength = lenOfIsolateName;
					System.arraycopy(accessionFileByte, isolateNameStart, leafRequiredElementArray,
							currentIndexOfLeafRequiredElementArray, lenOfIsolateName);
					currentIndexOfLeafRequiredElementArray += lenOfIsolateName;
				}
				{
					int lenOfAccessionNum = accessionNumberEnd - accessionNumberStart;
					currAccessionNumberIndex.accessionNumberStart = currentIndexOfLeafRequiredElementArray;
					currAccessionNumberIndex.accessionNumberLength = lenOfAccessionNum;
					System.arraycopy(accessionFileByte, accessionNumberStart, leafRequiredElementArray,
							currentIndexOfLeafRequiredElementArray, lenOfAccessionNum);
					currentIndexOfLeafRequiredElementArray += lenOfAccessionNum;
				}

				arrayList.add(currAccessionNumberIndex);
				currAccessionNumberIndex = new LeafRequiredElement();
				isolateNameStart = i + 1;
			} else if (curr == TAB) {
				isolateNameEnd = i;
				accessionNumberStart = i + 1;
			}
		}

		leafIndex2leafRequiredElementMaps = arrayList.toArray(new LeafRequiredElement[0]);

		logger.log(Level.INFO, "all leaves including missing values are\t{0}",
				leafIndex2leafRequiredElementMaps.length);

	}

}
