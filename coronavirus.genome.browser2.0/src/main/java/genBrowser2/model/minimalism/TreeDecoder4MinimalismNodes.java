package genBrowser2.model.minimalism;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.InputMismatchException;
import java.util.List;

import org.apache.commons.lang3.tuple.Pair;

import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.evoltree.treelightmodel.TreeDecoderByBytes;
import genBrowser2.gui.main.GenBrowser2MainFrame;
import genBrowser2.server.CGB2ParsedResult;
import genBrowser2.server.LeafRequiredElement;

/**
 * 持久树解析成全局树的细节。 因为我们是用byte编码成信息存在 MinimalismNode 里面的，所以还存在一个编码器和解码器（也就是
 * ByteInformationCoderDecoder）。
 * 这个类负责将存在information数组中的信息编码以及解码。编码以及解码的过程最好是放到一块，这样的话调试方便，因为编码方法可以和解码方法放一起。
 * 
 * 两个外群的leafIndex本来是-1和-2，这里在编码的时候将赋予0，因为我们这个是当做无符号字节来用的<br>
 * 两个外群的collection date在编码的时候也不赋予任何值，即在数组中对应的开始位置和结束位置都是同一个。
 * 
 * 那在获取数据的时候如何处理呢？如果发现数组中开始位置和结束位置都是同一个，那么就返回 < 0 的负值。
 * 
 * 下面举几个典型的例子，以外节点为例：
 * 
 * <pre>
 *  外节点：
 *  持久化树中的排列顺序：节点索引号:突变     :采样日期:病人性别:病人年龄:国家代码:省份代码或省份
 *  信息数组中的填充顺序：日期     :节点索引号:性别   :年龄    :国家   :省份   :最后放突变
 *  
 *  内节点：
 *  突变 : 推测日期        :置信区间下限偏移量 : 置信区间上移偏移量
 *  日期 : 置信区间下限偏移量:置信区间上移偏移量 : 突变
 * 
 * </pre>
 * 
 * 外群在持久树中的字符串： -1:::::: 信息数组 （没有内容）：[][][][][][][] 下标数组 ：{0,0,0,0,0,0}
 * 没错，应该就是六个零。
 * 
 * ——————————————————————————————————————————————————————————————————————————————————————————————————
 * 
 * 外节点信息如下，他没有突变，没有性别、年龄、省份信息： 1::10:::: 他的information为 ： [10][1][][][][]
 * informationArray 只有两个byte 他的IndexArray为 ： [1][2][2][2][2][2]
 * 
 * ——————————————————————————————————————————————————————————————————————————————————————————————————
 * 再来看一个例子 3:G20670A|G20679A:29:M:32:86:589 他的informationArray为
 * [29][3][M][32][86][589][G20670A|G20679A] [29][3][77][32][86][x x][_. . .] x
 * x是589对应的byte数组，_. . .是突变字符串 他的IndexArray为[1][2][3][4][5][7]
 *
 * ——————————————————————————————————————————————————————————————————————————————————————————————————
 * 调试的例子 12::45:M:63:86:2479 [45][12][M][63][86][x x][] [1][2][3][4][5][7]
 * 
 * ——————————————————————————————————————————————————————————————————————————————————————————————————
 * 
 * @author yudalang
 *
 */
public class TreeDecoder4MinimalismNodes extends TreeDecoderByBytes<EvolNode> {

	private final int INITIAL_BYTE_ARRAY_SIZE = 128;

	/**
	 * 用来临时存储一个字符串分割之后的起始位置
	 */
	private List<Pair<Integer, Integer>> oneFieldList = new ArrayList<>();

	private final int FORMAT_VERSION_LEAF_INDEX_IN_NWKLIKE_STRING_ORDER = 0;
	private final int FORMAT_VERSION_MUTATION_IN_NWKLIKE_STRING_ORDER = 1;
	private final int FORMAT_VERSION_COLLECTION_DATE_IN_NWKLIKE_STRING_ORDER = 2;
	private final int FORMAT_VERSION_PATIENT_SEXUAL_IN_NWKLIKE_STRING_ORDER = 3;
	private final int FORMAT_VERSION_PATIENT_AGE_IN_NWKLIKE_STRING_ORDER = 4;
	private final int FORMAT_VERSION_CONTRY_CODE_IN_NWKLIKE_STRING_ORDER = 5;
	private final int FORMAT_VERSION_PROVENCE_IN_NWKLIKE_STRING_ORDER = 6;

	private LeafRequiredElement[] leafIndex2leafRequiredElementMaps;
	private List<int[]> divisionIndex2divisionRegionInFileList;

	public TreeDecoder4MinimalismNodes() {

	}

	public void setLeafIndex2leafRequiredElementMaps(LeafRequiredElement[] leafIndex2leafRequiredElementMaps,
			List<int[]> divisionIndex2divisionRegionInFileList) {
		this.leafIndex2leafRequiredElementMaps = leafIndex2leafRequiredElementMaps;
		this.divisionIndex2divisionRegionInFileList = divisionIndex2divisionRegionInFileList;
	}

	public CGB2ParsedResult produceMinimalismNode() {
		return produceMinimalismNode(0, completeLine.length);
	}

	public CGB2ParsedResult produceMinimalismNode(int start, int end) {
		// 一个比较正常的NWK-like输入字符串应该是没有根节点的信息的
		// 对于现在我们自定义的CGB格式就是没有信息的
		// 如果有，我们也要提前处理一下，最好也提前处理一下
		MinimalismNode root = new MinimalismNode();

		/**
		 * 这里去掉两个外群的点，我们要重新得到两个index。 这个外群所在的子树有可能再左边也可能在右边，这里利用双指针法从两边开始搜索。 直到第一个找到为止。
		 * 
		 * 
		 * 
		 * 后面修正，根本不需要那么麻烦，其实那个过程是容易出错的。 我们直接认为这个文件的输出是外群的子树是编码在前面的
		 * 
		 * final int nonOutgroupStartInclusiveIndex =
		 * "((-1::::::,-2::::::):::,".length(); final int nonOutgroupEndIndexExclusive =
		 * completeLine.length - 4;
		 * 
		 * 后面再修正 上面的处理方案太不稳健了，和没有计算机基础的人写的不是一样？ 还是采用另一个的方案，自动去寻找在外群的子树，然后把它去掉。
		 * 那么这里如何去鉴别外群呢？
		 * 
		 * 还是通过日期吧，外群是没有日期属性的。 在这里的话就是0，无属性值就是没有值。
		 * 
		 * 
		 */
		iterateParseNextLevel(root, start, end);

		CGB2ParsedResult cgb2ParsedResult = new CGB2ParsedResult();
		cgb2ParsedResult.root = excludeOutgroupClade(root);

		// 这一行需要被回收
		completeLine = null;
		return cgb2ParsedResult;
	}

	private MinimalismNode excludeOutgroupClade(MinimalismNode root) {
		MinimalismNode[] children = root.children;
		if (children == null || children.length != 2) {

			System.out.println(getClass()
					+ "\tNote: when we exclude outgroup, the root is not a binary fork. Assume it already a inner root.");
			return root;
		}
		MinimalismNode firstChild = children[0];
		MinimalismNode lastChild = children[1];

		boolean firstChildIsOutgroupClade = isOutGroupClade(firstChild);
		boolean lastChildIsOutgroupClade = isOutGroupClade(lastChild);

		if (firstChildIsOutgroupClade) {
			if (lastChildIsOutgroupClade) {
				throw new InputMismatchException("Node a validate format file, the root should be a binary fork.");
			} else {
				root.children = null;
				return lastChild;
			}
		} else {
			if (lastChildIsOutgroupClade) {
				root.children = null;
				return firstChild;
			} else {
				// No outgroup clade
				System.out.println("Note: this root not has outgoup clade.");
				return root;
			}
		}

	}

	private boolean isOutGroupClade(MinimalismNode node) {
		MinimalismNode[] children = node.children;
		if (children == null || children.length != 2) {
			return false;
		}

		for (MinimalismNode child : children) {
			byte[] indexOfEachField = child.indexOfEachField;

			final int dateFieldStartIndex = 0;
			final int dateFieldEndIndex = indexOfEachField[0];
			/**
			 * 这边利用 collection date类判断，因为外节点没有日期。 注意不能用leaf
			 * index来判断，因为这个index外群是-1和-2，但是我们用的是无符号字节。 这将会导致-1和-2编码成0，但是0 是参考基因组。
			 */
			if (dateFieldEndIndex > dateFieldStartIndex) {
				return false;
			}
		}

		return true;
	}

	/**
	 * 返回一个node size属性。
	 * 
	 * @param parent
	 * @param startIndexInclusive
	 * @param endIndexExclusive
	 * @return
	 */
	private int iterateParseNextLevel(MinimalismNode parent, int startIndexInclusive, int endIndexExclusive) {
		byte firstChar = completeLine[startIndexInclusive];

		if (LEFT_BRACKET == firstChar) {
			// is an internal node

			// 向后得到最后一个 ) 有括号的index ========================
			int lastBracketIndex = endIndexExclusive;
			while (completeLine[--lastBracketIndex] != RIGHT_BRACKET) {
			}
			lastBracketIndex++;
			// 向后得到最后一个 ) 有括号的index ========================

			List<Pair<Integer, Integer>> childrenCoderList = new ArrayList<>();
			// 从这里开始
			int iterateIndex = startIndexInclusive + 1;

			while (iterateIndex < lastBracketIndex) {
				int nextComma = treeParseAssistant.getNextSplitComma(completeLine, iterateIndex, lastBracketIndex);
				if (nextComma == -1) {
					// 这个时候就是最后一个child
					nextComma = lastBracketIndex - 1;
				}
				childrenCoderList.add(Pair.of(iterateIndex, nextComma));
				iterateIndex = nextComma + 1;
			}

			int size = childrenCoderList.size();
			int nodeSize = 0;

			MinimalismNode[] children = new MinimalismNode[size];
			for (int i = 0; i < size; i++) {
				Pair<Integer, Integer> pair = childrenCoderList.get(i);
				MinimalismNode child = new MinimalismNode();

				nodeSize += iterateParseNextLevel(child, pair.getLeft(), pair.getRight());
				// 这里是关键的一步，追加完了之后就得到了 刻画成一棵树的结构。
				children[i] = child;
			}
			parent.children = children;

			// 处理节点信息：internalNodeParse.processInformation(completeLine, lastBracketIndex,
			// endIndexExclusive);
			// byte[] sizeArray = integerToByteArrayInterpreter.integer2byteArray(nodeSize);
			assignInternalNodeInformation(parent, lastBracketIndex, endIndexExclusive);

			return nodeSize;
		} else {
			// 特别注意这里不需要再create node了，因为上一层已经crate了
			// is an external node
//			leafNodeParse.processInformation(completeLine, startIndexInclusive, endIndexExclusive);
			assignLeafInformation(parent, startIndexInclusive, endIndexExclusive);

			return 1;
		}

	}

	private void increaseIndexArrayElement(byte[] indexArray, int index, byte val) {
		indexArray[index] = val;
	}

	private byte[] convert2byteArray4integer(Pair<Integer, Integer> pair) {

		int len = pair.getRight() - pair.getLeft();
		String valueOf = new String(completeLine, pair.getLeft(), len, StandardCharsets.US_ASCII);
		int parseInt = Integer.parseInt(valueOf);
		if (parseInt < 0) {
//			System.err.println(getClass() + "\thas integer: " + parseInt);
			parseInt = 0;
		}
		byte[] integer2byteArray = IntegerToByteArrayInterpreter.integer2byteArray(parseInt);
		return integer2byteArray;
	}

	private void convert2byteArray4province(Pair<Integer, Integer> pair, int leafIndex) {
		LeafRequiredElement leafRequiredElement = leafIndex2leafRequiredElementMaps[leafIndex];
		int len = pair.getRight() - pair.getLeft();

		if (isIntegerString(completeLine, pair.getLeft(), pair.getRight())) {
			String string = new String(completeLine, pair.getLeft(), len, StandardCharsets.US_ASCII);
			int parseInt = Integer.parseInt(string);
			int[] is = divisionIndex2divisionRegionInFileList.get(parseInt);

			leafRequiredElement.administrativeDivisionStart = is[0];
			leafRequiredElement.administrativeDivisionLength = is[1];
		} else {
			leafRequiredElement.administrativeDivisionStart = pair.getLeft();
			leafRequiredElement.administrativeDivisionLength = len;
		}

	}

	private boolean isIntegerString(byte[] copyOfRange, int start, int end) {
		for (int i = start; i < end; i++) {

			if (!Character.isDigit(copyOfRange[i])) {
				return false;
			}
		}
		return true;
	}

	private void assignInternalNodeInformation(MinimalismNode node, int startIndexInclusive, int endIndexExclusive) {
		// 如果想看看信息就打印一下
//		byte[] copyOfRange2 = Arrays.copyOfRange(completeLine, startIndexInclusive, endIndexExclusive);
//		System.out.println(new String(copyOfRange2));

		// 信息域的索引下标
		byte[] indexArray = new byte[3];
		int iterateIndex = startIndexInclusive;
		// 初始化化一个信息数组,初始容量为1024
		byte[] informationArrary = new byte[INITIAL_BYTE_ARRAY_SIZE];
		int indexOfEndArray = 0;

		List<Pair<Integer, Integer>> byteArraySplitter = byteArraySplitter(completeLine, iterateIndex,
				endIndexExclusive);
		// int size = byteArraySplitter.size();

		// 第一个元素放置 日期
		Pair<Integer, Integer> pair = byteArraySplitter.get(1);
		if (pair.getRight() > pair.getLeft()) {
			byte[] integer2byteArray = convert2byteArray4integer(pair);
			System.arraycopy(integer2byteArray, 0, informationArrary, indexOfEndArray, integer2byteArray.length);
			indexOfEndArray += integer2byteArray.length;
		}
		// 这里要注意：从第二个元素开始才会有这个index元素
		// indexArray 的第一个元素是
		increaseIndexArrayElement(indexArray, 0, (byte) indexOfEndArray);

		// 第二个元素放置 置信区间上限偏移量
		pair = byteArraySplitter.get(2);
		if (pair.getRight() > pair.getLeft()) {
			byte[] integer2byteArray = convert2byteArray4integer(pair);
			System.arraycopy(integer2byteArray, 0, informationArrary, indexOfEndArray, integer2byteArray.length);
			indexOfEndArray += integer2byteArray.length;
		}
		// indexArray 的第二个元素是
		increaseIndexArrayElement(indexArray, 1, (byte) indexOfEndArray);

		// 第三个元素放置 置信区间下限偏移量
		pair = byteArraySplitter.get(3);
		if (pair.getRight() > pair.getLeft()) {
			byte[] integer2byteArray = convert2byteArray4integer(pair);
			System.arraycopy(integer2byteArray, 0, informationArrary, indexOfEndArray, integer2byteArray.length);
			indexOfEndArray += integer2byteArray.length;
		}
		increaseIndexArrayElement(indexArray, 2, (byte) indexOfEndArray);

		// 最后一个元素的是突变
		// 用的最简单的方法，直接将字符串原来的样子直接存进去了
		// 后面取出来要用的话直接转成字符串
		pair = byteArraySplitter.get(0);
		if (pair.getRight() > pair.getLeft()) {
			int length = pair.getRight() - pair.getLeft();
			int newSize = indexOfEndArray + length;
			if (newSize > INITIAL_BYTE_ARRAY_SIZE) {
				informationArrary = Arrays.copyOf(informationArrary, newSize);
			}
			System.arraycopy(completeLine, pair.getLeft(), informationArrary, indexOfEndArray, length);
			indexOfEndArray += length;
		}

		// 最后的赋值操作
		if (indexOfEndArray == informationArrary.length) {
			node.information = informationArrary;
		} else {
			node.information = Arrays.copyOfRange(informationArrary, 0, indexOfEndArray);
		}
		node.indexOfEachField = indexArray;
	}

	private void assignLeafInformation(MinimalismNode node, int startIndexInclusive, int endIndexExclusive) {

//		byte[] copyOfRange2 = Arrays.copyOfRange(completeLine, startIndexInclusive, endIndexExclusive);
//		System.out.println(new String(copyOfRange2));

		byte[] indexArrayFirstValueIsStartIndexOfElementInInforArray = new byte[6];
		int iterateIndex = startIndexInclusive;
		// 信息数组: 设置一个初始的值
		byte[] informationArrary = new byte[1024];

		// 指示信息数组的长度
		int indexOfEndArray = 0;
		List<Pair<Integer, Integer>> byteArraySplitter = byteArraySplitter(completeLine, iterateIndex,
				endIndexExclusive);

		// 第一个元素放置 日期==========Start
		Pair<Integer, Integer> pair = byteArraySplitter.get(FORMAT_VERSION_COLLECTION_DATE_IN_NWKLIKE_STRING_ORDER);
		if (pair.getRight() > pair.getLeft()) {
			byte[] integer2byteArray = convert2byteArray4integer(pair);
			System.arraycopy(integer2byteArray, 0, informationArrary, indexOfEndArray, integer2byteArray.length);
			indexOfEndArray += integer2byteArray.length;
		}
		// 这里要注意：从第二个元素开始才会有这个index元素
		increaseIndexArrayElement(indexArrayFirstValueIsStartIndexOfElementInInforArray, 0, (byte) indexOfEndArray);
		// ==========End

		// 第二个元素放置 节点索引号==========Start
		pair = byteArraySplitter.get(FORMAT_VERSION_LEAF_INDEX_IN_NWKLIKE_STRING_ORDER);
		int leafIndex = 0;
		if (pair.getRight() > pair.getLeft()) {

			int len = pair.getRight() - pair.getLeft();
			String valueOf = new String(completeLine, pair.getLeft(), len, StandardCharsets.US_ASCII);
			leafIndex = Integer.parseInt(valueOf);

			if (leafIndex < 0) {
				leafIndex = 0;
			}

			byte[] integer2byteArray = IntegerToByteArrayInterpreter.integer2byteArray(leafIndex);

			System.arraycopy(integer2byteArray, 0, informationArrary, indexOfEndArray, integer2byteArray.length);
			indexOfEndArray += integer2byteArray.length;
		}
		increaseIndexArrayElement(indexArrayFirstValueIsStartIndexOfElementInInforArray, 1, (byte) indexOfEndArray);
		// ==========End

		// 第三个元素放置 性别==========Start
		pair = byteArraySplitter.get(FORMAT_VERSION_PATIENT_SEXUAL_IN_NWKLIKE_STRING_ORDER);
		if (pair.getRight() > pair.getLeft()) {
			int length = pair.getRight() - pair.getLeft();
			System.arraycopy(completeLine, pair.getLeft(), informationArrary, indexOfEndArray, length);
			indexOfEndArray += length;
		}
		increaseIndexArrayElement(indexArrayFirstValueIsStartIndexOfElementInInforArray, 2, (byte) indexOfEndArray);
		// ==========End

		// 第四个元素放置 年龄==========Start
		pair = byteArraySplitter.get(FORMAT_VERSION_PATIENT_AGE_IN_NWKLIKE_STRING_ORDER);
		if (pair.getRight() > pair.getLeft()) {
//			byte[] integer2byteArray = null;
//			try {
//				integer2byteArray = convert2byteArray4integer(pair);
//			} catch (NumberFormatException e) {
//				byte[] copyOfRange = Arrays.copyOfRange(completeLine, pair.getLeft(), pair.getRight());
//				integer2byteArray = copyOfRange;
//			}
			// 因为年龄有可能是个小数，所以我想还是直接存放成byte array，这样可以正常复原
			byte[] integer2byteArray = Arrays.copyOfRange(completeLine, pair.getLeft(), pair.getRight());
			System.arraycopy(integer2byteArray, 0, informationArrary, indexOfEndArray, integer2byteArray.length);
			indexOfEndArray += integer2byteArray.length;
		}
		increaseIndexArrayElement(indexArrayFirstValueIsStartIndexOfElementInInforArray, 3, (byte) indexOfEndArray);
		// ==========End

		// 第五个元素放置 国家==========Start
		pair = byteArraySplitter.get(FORMAT_VERSION_CONTRY_CODE_IN_NWKLIKE_STRING_ORDER);
		if (pair.getRight() > pair.getLeft()) {
			byte[] integer2byteArray = convert2byteArray4integer(pair);
			System.arraycopy(integer2byteArray, 0, informationArrary, indexOfEndArray, integer2byteArray.length);
			indexOfEndArray += integer2byteArray.length;
		}
//		else {
//			System.err.println("Has sequence not have contry information.");
//			byte[] copyOfRange2 = Arrays.copyOfRange(completeLine, startIndexInclusive, endIndexExclusive);
//			System.err.println(new String(copyOfRange2));
//		}
		increaseIndexArrayElement(indexArrayFirstValueIsStartIndexOfElementInInforArray, 4, (byte) indexOfEndArray);
		// ==========End

		// 第六个元素放置 省份==========Start
		// 重要：省份信息不存入主信息数组，而是通过其他方法 （result.leafRequiredElementInformationArray）单独处理。
		pair = byteArraySplitter.get(FORMAT_VERSION_PROVENCE_IN_NWKLIKE_STRING_ORDER);

		if (pair.getRight() > pair.getLeft()) {
			convert2byteArray4province(pair, leafIndex);
		}
		// 有很多序列没有省份信息，所以这个时候就不处理。
		// ==========End
		//突变已经是最后一个元素了，收尾不用用结束，会超出去
		increaseIndexArrayElement(indexArrayFirstValueIsStartIndexOfElementInInforArray, 5, (byte) indexOfEndArray);
//		// 第七个元素放置 突变==========Start

		// 最后一个元素的是突变
		// 用的最简单的方法，直接将字符串原来的样子直接存进去了
		// 后面取出来要用的话直接转成字符串
		pair = byteArraySplitter.get(FORMAT_VERSION_MUTATION_IN_NWKLIKE_STRING_ORDER);
		if (pair.getRight() > pair.getLeft()) {
			int length = pair.getRight() - pair.getLeft();
			int newSize = indexOfEndArray + length;
			if (newSize > INITIAL_BYTE_ARRAY_SIZE) {
				informationArrary = Arrays.copyOf(informationArrary, newSize);
			}
			System.arraycopy(completeLine, pair.getLeft(), informationArrary, indexOfEndArray, length);
			indexOfEndArray += length;
		}
//		increaseIndexArrayElement(indexArrayFirstValueIsStartIndexOfElementInInforArray, 5, (byte) indexOfEndArray);
		
		// 最后的信息赋值操作
		if (indexOfEndArray == informationArrary.length) {
			node.information = informationArrary;
		} else {
			node.information = Arrays.copyOfRange(informationArrary, 0, indexOfEndArray);
		}
		node.indexOfEachField = indexArrayFirstValueIsStartIndexOfElementInInforArray;

		if (GenBrowser2MainFrame.isDebug) {

			if (indexArrayFirstValueIsStartIndexOfElementInInforArray.length != 6) {
				throw new InternalError("Sorry the index array has error.");
			}
			if (indexArrayFirstValueIsStartIndexOfElementInInforArray[5] > indexOfEndArray) {
				throw new InternalError("the last index array greater than endIndex");
			}

//			if (indexArrayFirstValueIsStartIndexOfElement2InInforArray[5] == indexOfEndArray) {
//				byte[] copyOfRange2 = Arrays.copyOfRange(completeLine, startIndexInclusive, endIndexExclusive);
//				System.out.println(new String(copyOfRange2));
//				System.out.println(Arrays.toString(node.information));
//				System.out.println(Arrays.toString(node.indexOfEachField));
//			}

			int size = byteArraySplitter.size();
			if (size != 7) {
				throw new InternalError("Sorry the byte array splitter has error.");
			}

			for (Pair<Integer, Integer> entry : byteArraySplitter) {
				if (entry.getRight() < entry.getLeft()) {
					throw new InternalError("Sorry the byte array splitter has error.");
				}
			}
		}
	}

	/**
	 * 
	 * <pre>
	 * 例如我们有如下的编码信息:
	 * 
	 * [] [] | [] | [] [] []| [] []
	 * 0  1    2    3  4  5   6  7
	 * 一个[]代表一个字节。
	 * 那么输入的应该是两个这样的数组：
	 * 
	 * 信息数组: 刚好编码的8个字节，如上图所示
	 * 索引下标数组: 2  3  6
	 * 
	 * </pre>
	 * 
	 * @param completeLine      : 输入信息数组
	 * @param iterateIndex      : 起始位点，包括
	 * @param endIndexExclusive : 终止位点，不包括
	 * @return
	 * @return : 要输出的信息数组 || 返回一个信息域分割的索引下标
	 * 
	 */
	List<Pair<Integer, Integer>> byteArraySplitter(byte[] completeLine, int iterateIndex, int endIndexExclusive) {

		oneFieldList.clear();
		int endIndex = endIndexExclusive + 1;
		while (iterateIndex < endIndex) {
			int nextColon = treeParseAssistant.indexOfTargetByteInArray(COLON, completeLine, iterateIndex,
					endIndexExclusive);
			if (nextColon == -1) {
				// 这个时候就是最后一个child
				nextColon = endIndexExclusive;
			}

			oneFieldList.add(Pair.of(iterateIndex, nextColon));

			iterateIndex = nextColon + 1;
		}

		return oneFieldList;
	}

}
