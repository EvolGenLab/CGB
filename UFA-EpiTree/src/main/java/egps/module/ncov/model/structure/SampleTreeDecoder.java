package egps.module.ncov.model.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import egps.module.evoltree.treelightmodel.AbstractNodeCoderDecoder;
import egps.module.evoltree.treelightmodel.TreeParseAssistantByBytes;

/**
 * 解析生成抽样树的解析器
 * 
 * @title SampleTreeDecoder
 * @createdDate 2022-04-19 15:36
 * @lastModifiedDate 2022-04-19 15:36
 * @author yjn
 * @since 1.7
 * 
 */
public class SampleTreeDecoder<T extends Node4BasicNCov19> {

	final AbstractNodeCoderDecoder<T> leafNodeParse;
	final AbstractNodeCoderDecoder<T> internalNodeParse;
	static Logger globaLogger = Logger.getGlobal();
	private TreeParseAssistantByBytes treeParseAssistant = new TreeParseAssistantByBytes();

	// 常用字符
	final static char LEFT_BRACKET = '(';
	final static char RIGHT_BRACKET = ')';
	final static char COMMA = ',';
	final static char COLON = ':';

	// 随机数种子
	Random random = new Random(100);

	public SampleTreeDecoder(AbstractNodeCoderDecoder<T> p1, AbstractNodeCoderDecoder<T> p2) {
		leafNodeParse = p1;
		internalNodeParse = p2;
		FileHandler fileHandler;
		try {
			fileHandler = new FileHandler("C:\\Users\\yjn\\Desktop\\ParseLocalTreeTest\\log.txt");
			fileHandler.setFormatter(new SimpleFormatter());//新建一个格式类，让它指定
			globaLogger.addHandler(fileHandler);
			globaLogger.setUseParentHandlers(false);
			
		} catch (Exception e) {
			e.printStackTrace();
		}
		
	}

	/**
	 * TODO
	 * 
	 * @title sampleDecode
	 * @createdDate 2022-04-08 17:00
	 * @lastModifiedDate 2022-04-08 17:00
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param treeLine
	 * @param mustSampleCladeList
	 * @param sampleSize
	 * @param p1
	 * @param p2
	 * @return
	 * @return T
	 * @throws Exception
	 */
	public T sampleDecode(String treeLine, List<String> mustSampleCladeList, int sampleSize) throws Exception {
		treeLine = treeLine.trim();
		int lengthMinusOne = treeLine.length() - 1;
		char lastChar = treeLine.charAt(lengthMinusOne);
		if (lastChar == ';') {
			treeLine = treeLine.substring(0, lengthMinusOne);
		}
		// In case the line has blinks!
//		if (shouldRemoveAllBlanks) {
//			treeLine = replaceBlank(treeLine);
//		}
//		
//		//验证字符串格式
//		if (shouldValidate) {
//			checkTheValidationOfString(treeLine);
//		}

		// 生成root节点
		T root = createNode(treeLine, 0, treeLine.length());

		int cladeSize = countCladeSize(treeLine);
		// 迭代生成子节点
		iterateParseNextLevel(root, treeLine, 1, cladeSize, sampleSize);

		return root;
	}

	private T createNode(String totalString, int beginIndex, int endOfNodeIndex) {
//		AbstractNodeCoderDecoder<T> leafNodeParse= leafCoderDecoder;
//		AbstractNodeCoderDecoder<T> internalNodeParse = (AbstractNodeCoderDecoder<T>) new BasicInternalCoderDecoder<DefaultNode>();

		T createdNode = leafNodeParse.createNode();
		char firshChar = totalString.charAt(beginIndex);

		if (firshChar == '(') {
			// This is the internal node
			// for nwk string it is : (One,Two)0.4:54
			// System.out.println(getClass() + "This is internal\t" + NodeSarscov2.getID() +
			// "\t" + oneNodeString);
			int nextRelatedBracket = treeParseAssistant.nextRelatedBracketIndex(totalString, beginIndex);
			int indexOfRestStringStart = nextRelatedBracket + 1;

			// 理论上下面一定要成立！
			if (indexOfRestStringStart <= endOfNodeIndex) {
				// 注意：当等于的时候就是一个纯拓扑结构没有枝长的树，例如 "(One,(Two,Three))"
				// 否则就是（One,(Two,Three)):0.4:53。
				// parse here!
				internalNodeParse.parseNode(createdNode, totalString.substring(indexOfRestStringStart, endOfNodeIndex));
			} else {
				throw new IllegalArgumentException("Not a nwk like string!");
			}
		} else {
			// It is a leaf, with a name or without name
			leafNodeParse.parseNode(createdNode, totalString.substring(beginIndex, endOfNodeIndex));
			// System.out.println(getClass() + "This is leaf\t" + NodeSarscov2.getID() +
			// "\t" + oneNodeString);

		}

		return createdNode;
	}

	/**
	 * 
	 * 根据传入字符串获取clade的叶子节点数
	 * 
	 * @title countCladeSize
	 * @createdDate 2022-04-07 14:56
	 * @lastModifiedDate 2022-04-07 14:56
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param treeLine
	 * @return
	 * @return int
	 */
	public int countCladeSize(String treeLine) {
		int cladeSize = 0;
		int lineLength = treeLine.length();
		int lineIndex = 0;

		// 遍历树的字符串,找到统计叶子的数目
		while (lineIndex < lineLength) {
			char c = treeLine.charAt(lineIndex);
			// 如果为逗号或者前括号则后面为叶子
			if (c == ',' || c == '(') {
				if (treeLine.charAt(lineIndex + 1) != '(') {
					cladeSize++;
				}
			}
			lineIndex++;
		}

		return cladeSize;
	}

	/**
	 * The main method to iterate parse and assign nodes except root! It is a level
	 * first parsing process!
	 * 
	 * <pre>
	 * Here is the parsing scheme:
	 * 
	 *            |        root level
	 *         ........
	 *         |      |    level 1
	 *      ......    |                 <==>   ((One,Two),Three)         
	 *      |    |    |     level2 (only One and Two because Tree parsed in level1)
	 *      One  Two  Three
	 *      
	 *      
	 *  The first step is the root level! But it already create before invoke this method!
	 *  In next level: First element String is "(One,Two)"; and second is Three!
	 *  In level2: First element is "One"; next is "Two"! Don't need to deal with "Three".
	 *  
	 *  The while loop is for the elements in the same level or depth
	 *  The recursive way is for different level!
	 * 
	 * </pre>
	 * 
	 * @param parent      : import the parent node!
	 * @param totalString : rest of string for parsing!
	 * @throws Exception
	 */
	private void iterateParseNextLevel(T parent, String totalString, int beginIndex, int cladeSize, int sampleSize)
			throws Exception {

		int beginIndexInThisLevel = beginIndex;

		// 存放这个clade的叶子，然后从中抽样，完成add工作
		List<T> leavesList = new ArrayList<T>();
		// 一个叶子一个叶子解析，直到碰到右括号
		/**
		 * Note: the while loop here is to parse the tree in the same depth! Usually it
		 * will be 2, because it is a binary tree!
		 */
		while (true) {
			// 当前节点的字符串的结束index
			int endOfNodeIndex = getEndOfNodeIndex(totalString, beginIndexInThisLevel);

			// 父节点字符串的结束index
			char charAtEndOfParentString = totalString.charAt(endOfNodeIndex);

			// 判定当前子节点的size是否够划分到下一层抽样
			int childSize = countCladeSize(totalString.substring(beginIndexInThisLevel, endOfNodeIndex));
			int childSampleSize = (int) Math.round((childSize * 1.0 / cladeSize) * sampleSize);

			globaLogger.info("cladeSize:"+cladeSize);
			globaLogger.info("childSize:"+childSize);
			globaLogger.info("childSampleSize:"+childSampleSize);
			if (childSampleSize > 1 && childSize > 1) {// 仍然能够划分到下一层抽样

				// 添加该内节点到父节点下
				T child = createNode(totalString, beginIndexInThisLevel, endOfNodeIndex);
				parent.addChild(child);

				// 迭代解析child的子节点
				if (totalString.charAt(beginIndexInThisLevel) == LEFT_BRACKET) {
					iterateParseNextLevel(child, totalString, beginIndexInThisLevel + 1, childSize, childSampleSize);
				}

				beginIndexInThisLevel = endOfNodeIndex + 1;

			} else {// 必须在此层抽样

				// 原来的有点问题要改进，直接在这步解析组成CGD ID的叶子，同时如果sampleSize还有剩余就在同级的叶子里挑选

				// 字符串仍然可能还能迭代，但是已经不符合迭代抽样标准了
				// 要先找出现在的字符串totalString中的叶子节点的字符串
				int i = beginIndexInThisLevel;
				while (i < endOfNodeIndex) {
					char c = totalString.charAt(i);
					// 如果为逗号或者前括号则提取后面的叶子的index信息
					if (c == ',' || c == '(') {
						if (totalString.charAt(i + 1) != '(') {
							int nodeStartIndex = i + 1;
							int nodeEndIndex = getEndOfNodeIndex(totalString, nodeStartIndex);

							T leafNode = leafNodeParse.createNode();
							leafNodeParse.parseNode(leafNode, totalString.substring(nodeStartIndex, nodeEndIndex));
							leavesList.add(leafNode);

						}

					}
					i++;
				}

				
				// 找组成CGB ID的两个叶子解析出来，即找位于下一层级不同clade中index最小的两个
//				globaLogger.info("findNodeWithSmallestIndex start");
//				//去除这层的括号
//				String removeBracket = totalString.substring(1, totalString.length());
//				//获得这一层级的节点的字符串
//				List<String> nextLevelString =parseNextLevel(removeBracket);
//				for(String s:nextLevelString) {
//					parent.addChild(findNodeWithSmallestIndex(s));
//				}
//				beginIndexInThisLevel = endOfNodeIndex + 1;
//				globaLogger.info("findNodeWithSmallestIndex end");

			}

			if (charAtEndOfParentString == RIGHT_BRACKET) {// clade解析结束，跳出while循环
				// 这里应该没有什么用，但是我还是加了一下，就是显式地促使垃圾回收。
				totalString = null;

				break;
			}

		}

		// 在while结束后抽取叶子节点
		if (leavesList.size() != 0) {

			// 将组成CGB ID，也就是index最小的进行添加
			T samllestIndexLeaf = leavesList.get(0);
			for (T l : leavesList) {
				if (l.getName().equals("-1") || l.getName().equals("-2")) {// 如果是外群一定要添加
					parent.addChild(l);
				} else {
					if (Integer.valueOf(l.getName()) < Integer.valueOf(samllestIndexLeaf.getName())) {// 这时候的name填写是还是index
						samllestIndexLeaf = l;
					}
				}

			}

			// 将挑出的要组成内节点CGB ID的节点add到parent的子节点
			if (!samllestIndexLeaf.getName().equals("-1") && !samllestIndexLeaf.getName().equals("-2")) {// 不要重复添加外群
				parent.addChild(samllestIndexLeaf);
			}

//			// 对剩下的抽样份额进行抽样添加节点,这里目前还有问题，因为同层的叶子节点可能达不到sampleSize
//			for (int i = 1; i < sampleSize; i++) {
//
//				T selectedNode = leavesList.get(random.nextInt(sampleSize));
//
//				// 将挑出的节点add到parent的子节点
//				parent.addChild(selectedNode);
//			}

			// 对于早期和晚期的样本都抽出来
			// TODO
		}
	}
	
	private List<String> parseNextLevel(String parentString) {
		List<String> nextLevelNodeString=new ArrayList<String>();
		int beginIndexInThisLevel = 0;
		while (true) {
			int endOfNodeIndex = getEndOfNodeIndex(parentString, beginIndexInThisLevel);
			
			char charAtEndOfParentString = parentString.charAt(endOfNodeIndex);

			nextLevelNodeString.add(parentString.substring(beginIndexInThisLevel, endOfNodeIndex));
			beginIndexInThisLevel = endOfNodeIndex + 1;
			if (charAtEndOfParentString == RIGHT_BRACKET) {
				//这里应该没有什么用，但是我还是加了一下，就是显式地促使垃圾回收。
				parentString= null;
				break;
			}
		}
		return nextLevelNodeString;
	}

	private T findNodeWithSmallestIndex(String cladeString) {
		T leafNode = leafNodeParse.createNode();
		int lineLength = cladeString.length();
		globaLogger.config(cladeString);
		int lineIndex = 0;
		int smallestIndex = Integer.MAX_VALUE;
		String string4NodeWithSmallestIndex="";
		// 遍历树的字符串,找到两个nodeIndex在treeLine中的位置
		while (lineIndex < lineLength) {
			char c = cladeString.charAt(lineIndex);
			// 如果为逗号或者前括号则提取后面的叶子的index信息
			if (c == ',' || c == '(') {
				if (cladeString.charAt(lineIndex + 1) != '(') {
					int nodeIndexStart = lineIndex + 1;
					int nodeIndexEnd = lineIndex + 1;
					while (cladeString.charAt(nodeIndexEnd) != ':') {
						nodeIndexEnd++;
					}
					String nodeIndex = cladeString.substring(nodeIndexStart, nodeIndexEnd);
					int index = Integer.valueOf(nodeIndex);
					if (index < smallestIndex) {
						int endOfNode = getEndOfNodeIndex(cladeString, nodeIndexStart);
						string4NodeWithSmallestIndex = cladeString.substring(nodeIndexStart, endOfNode);
					}
				}
			}

			lineIndex++;
		}
		globaLogger.info("循环结束");
		if (!string4NodeWithSmallestIndex.equals("")) {
			leafNodeParse.parseNode(leafNode, string4NodeWithSmallestIndex);
		}
		return leafNode;
	}

	/**
	 * 这个或许也应该放到treeParseAssistant里面 TODO End of string index to parse! the string
	 * should represent a node information!
	 * 
	 * This used for creating node for each level!
	 * 
	 * For example: (One,Two) first element is One, next is Two One,
	 * 
	 * (Two,Three) first element is One,next is (Two,Three)
	 * 
	 * 
	 * @param line
	 * @param beginIndex
	 * @return
	 */
	private int getEndOfNodeIndex(String line, int beginIndex) {
		char beginCh = line.charAt(beginIndex);
		int endOfNodeIndex = beginIndex;
		if (beginCh == LEFT_BRACKET) {
			endOfNodeIndex = treeParseAssistant.nextRelatedBracketIndex(line, beginIndex);
		}
		int endOfComma = nextComma(line, endOfNodeIndex + 1);
		int endOfEndBracket = nextEndOfBracket(line, endOfNodeIndex + 1);
		if (endOfComma == -1 && endOfEndBracket == -1) {
			endOfNodeIndex = line.length();
		} else {
			if (endOfComma != -1 && endOfEndBracket == -1) {
				endOfNodeIndex = endOfComma;
			} else {
				if (endOfComma == -1 && endOfEndBracket != -1) {
					endOfNodeIndex = endOfEndBracket;
				} else {
					// endOfComma != -1 && endOfEndBracket != -1
					endOfNodeIndex = (endOfComma < endOfEndBracket ? endOfComma : endOfEndBracket);
				}
			}
		}
		return endOfNodeIndex;
	}

	/**
	 * 这个或许也应该放到treeParseAssistant里面 TODO
	 * 
	 * @param line
	 * @param beginIndex
	 * @return The index of next comma!
	 */
	private int nextComma(String line, int beginIndex) {
		return line.indexOf(COMMA, beginIndex);
	}

	/**
	 * 这个或许也应该放到treeParseAssistant里面 TODO
	 * 
	 * @title nextEndOfBracket
	 * @createdDate 2022-04-19 15:48
	 * @lastModifiedDate 2022-04-19 15:48
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param line
	 * @param beginIndex
	 * @return
	 * @return int
	 */
	private int nextEndOfBracket(String line, int beginIndex) {
		return line.indexOf(RIGHT_BRACKET, beginIndex);
	}

}
