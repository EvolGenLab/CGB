package genBrowser2.sample;

import java.awt.Dimension;
import java.util.HashSet;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.tuple.Pair;

import egps.module.ncov.model.structure.CGBID;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.model.minimalism.OperationUtil;
import genBrowser2.server.ByteInformationDecoder;

/**
 * 
 * 当用户操作包含了 过滤和折叠，则调用此类产生新的抽样树。
 * 
 * 20211119, 当数量少的时候直接返回所有的结果还没有处理。
 * 
 * @author yudalang
 *
 */
public class DirectGridBasedTreeGeneraterWithFullOperations extends DirectGridBasedTreeGeneraterWithOperation1 {

	protected double longestLineageLen = 0;
	/**
	 * 注意这个变量有两个用途，第一个用来存储有多少叶子的数量。 第二是用来作为一个y坐标位置的临时变量
	 */
	protected double numOfLeafs = 0;
	protected double oneLeafHeightUnitLength = 0;
	protected double reciprocalValue4X = 0;
	private double xMin;

	protected Set<CGBID> searchedCGBIDsHash = new HashSet<>();

	private boolean isReturedBecauseLeafNumberLessThanCriterion = false;

	public DirectGridBasedTreeGeneraterWithFullOperations(ByteInformationDecoder byteInformationParser) {
		super(byteInformationParser);
	}

	@Override
	protected SampleNode sampleTreeWorkProcess(MinimalismNode root, MinimalismNode novelRoot, Dimension dim)
			throws Exception {
		return doSampleProcess(root, novelRoot, dim);
	}

	@Override
	protected SampleNode sampleNodeAfterPreparation(MinimalismNode root, MinimalismNode novelRoot) throws Exception {
		isReturedBecauseLeafNumberLessThanCriterion = false;

		filterDataWithoutSampling(novelRoot);

		if (isReturedBecauseLeafNumberLessThanCriterion) {
			return generateNodeWithOneForkNode(novelRoot);
		}

		// 3. 提前打上抽样标签，不要忘记处理折叠
		iteration2markSampleFlagAHeadOfTime4Validae(novelRoot);

		// 4. 遍历要抽样的目标节点，对每个节点计算格子的两个下标，标记节点并连通整棵树
		// 这个方法来自于父类，父类的两个方法 shouldRecursive 和 isLeaf 被该类重写了
		iterateTree2markNodes(novelRoot);

		// 5.最后产生这个棵树
		SampleNode generateNodeWithOneForkNode = generateNodeWithOneForkNode(novelRoot);

		return generateNodeWithOneForkNode;
	}

	/**
	 * 
	 * <p>
	 * Title: filterDataWithoutSampling
	 * </p>
	 * <p>
	 * Description:
	 * 需要过滤的情况下，这个方法会给保留的节点打上validate标签。调用此方法时，可以根据validate标签对过滤树进行一些操作。
	 * </p>
	 * 
	 * @param novelRoot
	 * @return
	 * @throws Exception
	 * @see genBrowser2.sample.DirectGridBasedTreeGenerater#filterDataWithoutSampling(genBrowser2.model.minimalism.MinimalismNode)
	 *
	 */
	@Override
	public MinimalismNode filterDataWithoutSampling(MinimalismNode novelRoot) throws Exception {
		// 1. 先标记节点的有效性，生成连通的有效子树。 注意在这一步会有多次的过滤
		markValidaty(novelRoot);

		numOfLeafs = 0;
		longestLineageLen = 0;
		// 0. 额外增加一个步骤来初始化 nodeSize4filterOperation这个属性
		initializeNodeSize4filterOperation(novelRoot, true);

		// 2. 节点的坐标都重新计算
		fastIterateTreeWithCollapse2prepareStatics(novelRoot);

		if (judgeIsNoNodesLeft(numOfLeafs, novelRoot)) {
			throw new InputMismatchException(
					"Sorry, no nodes left after all filter records.\nPlease check your parameters.");
		} else if (numOfLeafs < NO_NEEDTO_SAMPLE_CRITERION) {
			isReturedBecauseLeafNumberLessThanCriterion = true;
			return notSampleNodeButDirectCloneRootAndGetAgeAndDateRang4FullOperations(novelRoot);
		}
		oneLeafHeightUnitLength = 1.0 / (numOfLeafs - 1);

		xMin = getXPercentage(novelRoot);
		reciprocalValue4X = 1.0 / (longestLineageLen - xMin);

		numOfLeafs = 0;
		iterateTree2assignLocation(novelRoot);
		return novelRoot;
	}

	/**
	 * 如何判定没有叶子节点留下。
	 * 
	 * 
	 * 特殊情况1：如果输入字符串"CGB1.3"，在点击过滤按钮，那么此时应该报出异常。
	 * 
	 * @param numOfLeafs2
	 * @param novelRoot
	 * @return
	 */
	private boolean judgeIsNoNodesLeft(double numOfLeafs2, MinimalismNode novelRoot) {
		if (!novelRoot.isValidateNode()) {
			return true;
		}

		if (numOfLeafs2 == 0) {
			return true;
		} else if (numOfLeafs2 == 1) {
			MinimalismNode[] children = novelRoot.children;

			boolean hasValidateChildren = false;
			for (MinimalismNode minimalismNode : children) {
				if (minimalismNode.isValidateNode()) {
					hasValidateChildren = true;
					break;
				}
			}
			if (!hasValidateChildren) {
				throw new IllegalArgumentException("Only the root node CGB1.3 left, the tree is meaningless.");
			}
			// In this case should return false.
			return false;
		}
		return false;
	}

	private int initializeNodeSize4filterOperation(MinimalismNode node, boolean isNodeInTree) {
		MinimalismNode[] children = node.children;

		if (!isNodeInTree) {
			node.nodeSize4filterOperation = 0;
			if (children != null) {
				for (MinimalismNode minimalismNode : children) {
					initializeNodeSize4filterOperation(minimalismNode, false);
				}
			}
			return 0;

		} else {
			if (children == null) {
				// 因为这个size初始值就是1，所以这里就不设置了
				return 1;
			} else {
				int ret = 0;
				for (MinimalismNode minimalismNode : children) {

					if (minimalismNode.isValidateNode()) {
						ret += initializeNodeSize4filterOperation(minimalismNode, true);
					} else {
						// 20250303—_yjn:当前节点被过滤掉了，没有validate标签也不能不遍历，因为上一次操作可能留下了nodeSize4filterOperation,要重新赋值。
						initializeNodeSize4filterOperation(minimalismNode, false);
					}
				}

				if (ret == 0) {
					ret = 1;
				}
				node.nodeSize4filterOperation = ret;
				return ret;
			}
		}

	}

	public MinimalismNode notSampleNodeButDirectCloneRootAndGetAgeAndDateRang4FullOperations(MinimalismNode novelRoot)
			throws Exception {
		// 和直接父类的区别在于，这里不需要再搜索了，而是直接返回搜索结果进行
		// 结果就在 searchedCGBIDs 这个变量里面

		Consumer<MinimalismNode> comsumer = node -> {
			if (!shouldRecursive(node)) {
				return;
			}

			node.sampledFlag = true;
			if (node.children == null) {
				double leafAge = byteInformationParser.getLeafAge(node);
				if (leafAge >= 0) {
					if (leafAge > ageMax.intValue()) {
						ageMax.setValue(leafAge);
					} else if (leafAge < ageMin.intValue()) {
						ageMin.setValue(leafAge);
					}
				}
				int dateIndexCurrentTo20191201 = byteInformationParser.getDateIndexCurrentTo20191201(node);
				if (dateIndexCurrentTo20191201 > dateMax.intValue()) {
					dateMax.setValue(dateIndexCurrentTo20191201);
				} else if (dateIndexCurrentTo20191201 < dateMin.intValue()) {
					dateMin.setValue(dateIndexCurrentTo20191201);
				}
			}
		};
		OperationUtil.fastIterateTree(novelRoot, comsumer);

		asignMinMaxValues();

		return novelRoot;
	}

	@Override
	protected int getNodeSize(MinimalismNode node) {

//		if (node.isCollapsed) {
//			//如果被折叠了的话此时size应该为1
//			return 1;
//		}else {
//			return node.nodeSize4filterOperation;
//		}

		// 这里不能像上面那样处理，具体可视化产生的问题应该由客户端进行一些调整。
		return node.nodeSize4filterOperation;
	}

	@Override
	protected int getNodeNumOfChildren(MinimalismNode node) {
		MinimalismNode[] children = node.children;

		if (children == null) {
			return 0;
		} else {
			int ret = 0;
			for (MinimalismNode minimalismNode : children) {
				if (minimalismNode.isValidateNode()) {
					ret++;
				}
			}

			return ret;
		}
	}

	@Override
	protected boolean isLeaf(MinimalismNode node) {

		if (node.isCollapsed) {
			return true;
		}

		int nodeNumOfChildren = getNodeNumOfChildren(node);

		return 0 == nodeNumOfChildren;

	}

	@Override
	protected boolean shouldRecursive(MinimalismNode child) {
		return child.isValidateNode();
	}

	private double iterateTree2assignLocation(MinimalismNode node) {
		node.validateXPercentage = (getXPercentage(node) - xMin) * reciprocalValue4X;

		if (isLeaf(node)) {
			node.validateYPercentage = numOfLeafs;
			numOfLeafs += oneLeafHeightUnitLength;
		} else {
			MinimalismNode[] children = node.children;
			int childCount = children.length;
			double firstValue = 0;
			double lastValue = 0;
			for (int i = 0; i < childCount; i++) {
				MinimalismNode child = children[i];
				if (child.isValidateNode()) {
					double childVal = iterateTree2assignLocation(child);
					if (firstValue == 0) {
						firstValue = childVal;
					}
					lastValue = childVal;
				}
			}
			node.validateYPercentage = 0.5 * (firstValue + lastValue);
		}

		return node.validateYPercentage;
	}

	private void fastIterateTreeWithCollapse2prepareStatics(MinimalismNode node) {
		MinimalismNode[] children = node.children;

		if (isLeaf(node)) {
			double xPercentage = getXPercentage(node);
			if (xPercentage > longestLineageLen) {
				longestLineageLen = xPercentage;
			}
			numOfLeafs++;
		} else {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {
				MinimalismNode child = children[i];

				if (child.isValidateNode()) {
					fastIterateTreeWithCollapse2prepareStatics(child);
				}
			}
		}
	}

	private BiConsumer<MinimalismNode, Boolean> assignValidateNode4Next2ValidatePropertie = (node, isleaf) -> {

		node.setValidateNode(node.validateNode4next);
		node.validateNode4next = false;
	};

	private Function<MinimalismNode, Boolean> assignCollapsedPropertie4node = node -> {
		if (opts.userCollapsedInternalNodes.contains(node.cgbid)) {

			OperationUtil.fastIterateTree(node, tNode -> {
				tNode.setValidateNode(false);
			});
			node.isCollapsed = true;
			// 子节点应该是NotValidate
			node.setValidateNode(true);

			return false;
		}
		return true;
	};

	private BiConsumer<MinimalismNode, Boolean> justSearchAllOverNodes = (node, isLeaf) -> {
		if (node.isValidateNode()) {
			// In the search node process if the node meet the command, it will be added the
			// the list
			boolean doSearchProcess = doSearchProcess(node);
			if (nodeSearcher.hasUserDescendentsSelectedOperations() && !doSearchProcess) {
				if (nodeSearcher.getUserDescendentsSelectedNodes().contains(node.cgbid)) {
					searchedCGBIDs.add(node.cgbid);
				}
			}
		}
	};

	private void markValidaty(MinimalismNode novelRoot) throws Exception {
		// 首先查看是否有针对外节点属性的过滤操作
		if (opts.hasUserLeafSpecificFilterOperations) {
			iteration2markValidaty4leafSpecificFilter(novelRoot);

			MutableInt count = new MutableInt();
			OperationUtil.fastIterateTree(novelRoot, node -> {
				if (node.children == null) {
					if (node.isValidateNode()) {
						count.increment();
					}
				}
			});

			if (count.intValue() < 1) {
				throw new InputMismatchException(
						"Sorry, no nodes left after leaf specific filter recordes.\nPlease check age/date/country/gender.");
			}
		} else {
			// 如没有进行叶子节点对应的过滤操作，那么每个节点的validate属性应该是true
			OperationUtil.fastIterateTree(novelRoot, node -> {
				node.setValidateNode(true);
			});
		}
		// 先标记好需要折叠的节点
		if (opts.hasCollapsedOperations) {
			OperationUtil.fastIterateTreeWithReturnValue(novelRoot, assignCollapsedPropertie4node);
		}

		List<Pair<String, Boolean>> searchCriterionList = opts.searchCriterionList;
		for (Pair<String, Boolean> pair : searchCriterionList) {
			String left = pair.getLeft();
			searchedCGBIDs.clear();
			nodeSearcher.clear();
			nodeSearcher.configCondition(left);

			if (pair.getRight()) {
				iteration2markValidaty4Filter(novelRoot);

				OperationUtil.fastIterateTreeWithCollapse(novelRoot, assignValidateNode4Next2ValidatePropertie);
			} else {
				// 不过滤也要搜索
				// justSearchAllOverNodes 这里的搜索需要注意
				OperationUtil.fastIterateTreeWithCollapse(novelRoot, justSearchAllOverNodes);
			}
			hasSearchRecord = true;
		}

		// 只保留最后一次搜索的结果
		if (hasSearchRecord) {
			searchedCGBIDsHash.clear();
			searchedCGBIDsHash.addAll(searchedCGBIDs);
		}

	}

	/**
	 * 在执行这个方法之前, 节点的validateNode属性本来应该是false，否则就是一个bug
	 * 
	 * @param node
	 */
	private boolean iteration2markValidaty4leafSpecificFilter(MinimalismNode node) {
		MinimalismNode[] children = node.children;

		boolean ret = false;

		if (children == null) {
			if (opts.leafSpecificKeepCondition.keepNode(node)) {
				node.setValidateNode(true);
				ret = true;
			}

		} else {
			for (MinimalismNode minimalismNode : children) {
				boolean temp = iteration2markValidaty4leafSpecificFilter(minimalismNode);
				if (temp) {
					ret = true;
				}
			}

			if (ret) {
				node.setValidateNode(true);
			}
		}

		return ret;
	}

	Function<MinimalismNode, Boolean> assignValidatePropertyForDescendent = n -> {
		if (n.isValidateNode()) {
			n.validateNode4next = true;
			return true;
		}
		return false;
	};

	/**
	 * 这一步会对节点的 isCollapsed 属性进行赋值
	 * 
	 * @param node
	 * @return
	 */
	private boolean iteration2markValidaty4Filter(MinimalismNode node) {

		MinimalismNode[] children = node.children;

		boolean shouldKeepInAdvanced = doSearchProcess(node);

		if (children == null) {
			// 叶子只有两种标记选项，第一个是搜索；第二个是子节点的选中
			if (!shouldKeepInAdvanced && opts.userSelfSelectedNodes.contains(node.cgbid)) {
				shouldKeepInAdvanced = true;
			}
		} else {
			if (node.isCollapsed) {
				shouldKeepInAdvanced = true;
			} else {
				// 内节点则有多种标记选项，第一个是搜索；第二个是子节点的选中、子节点选中
				/**
				 * 应该先搜索DescendentSelectedOperations更合理。 因为有时候一个节点会有两种标记的结果：
				 * 例如，既能够被搜索到，又是被用户选中的节点。
				 * <p>
				 * 之前的代码是这样的：<br>
				 * if (!shouldKeepInAdvanced && opts.hasUserDescendentsSelectedOperations) {
				 * </p>
				 */
				if (nodeSearcher.hasUserDescendentsSelectedOperations()) {
					if (nodeSearcher.getUserDescendentsSelectedNodes().contains(node.cgbid)) {
						OperationUtil.fastIterateTreeWithReturnValue(node, assignValidatePropertyForDescendent);
						return true;
					}
				}

				if (!shouldKeepInAdvanced && opts.hasUserSelfSelectedOperations) {
					if (opts.userSelfSelectedNodes.contains(node.cgbid)) {
						shouldKeepInAdvanced = true;
					}
				}

				// 没有折叠，没有自带选中才进入子节点递归
				for (MinimalismNode child : children) {
					if (child.isValidateNode()) {
						boolean temp = iteration2markValidaty4Filter(child);
						if (temp) {
							shouldKeepInAdvanced = true;
						}
					}
				}
			}

		}
		if (shouldKeepInAdvanced) {
			node.validateNode4next = true;
		}

		return shouldKeepInAdvanced;
	}

	/**
	 * 提前对一些一定要抽出来的节点进行标记
	 * 
	 * @param node
	 */
	protected void iteration2markSampleFlagAHeadOfTime4Validae(MinimalismNode node) {
		MinimalismNode[] children = node.children;

		if (node.isCollapsed) {
			// 如果是折叠的节点，那么无论如何都要把它抽出来。
			node.sampledFlag = true;
		} else {
			boolean shouldKeepAdvanced = false;
			if (hasSearchRecord && searchedCGBIDsHash.contains(node.cgbid)) {
				shouldKeepAdvanced = true;
			}

			if (!shouldKeepAdvanced && nodeSearcher.hasUserDescendentsSelectedOperations()) {
				if (nodeSearcher.getUserDescendentsSelectedNodes().contains(node.cgbid)) {
					shouldKeepAdvanced = true;
				}
			}

			if (!shouldKeepAdvanced && opts.hasUserSelfSelectedOperations) {
				if (opts.userSelfSelectedNodes.contains(node.cgbid)) {
					shouldKeepAdvanced = true;
				}
			}

			if (shouldKeepAdvanced) {
				int x = (int) (node.validateXPercentage * width), y = (int) (node.validateYPercentage * height);

				if (fulledSizeVisualArray[y][x]) {
					// 表示这个格子已经被占用了, 就算这个点是要提前筛选出来的，我们也只是可视化一个点
				} else {
					fulledSizeVisualArray[y][x] = true;
					node.sampledFlag = true;
				}
			}
		}

		if (!isLeaf(node)) {
			for (MinimalismNode child : children) {
				if (child.isValidateNode()) {
					iteration2markSampleFlagAHeadOfTime4Validae(child);
				}
			}
		}

	}

	@Override
	public void clear() {
		super.clear();
		searchedCGBIDsHash.clear();
	}

}
