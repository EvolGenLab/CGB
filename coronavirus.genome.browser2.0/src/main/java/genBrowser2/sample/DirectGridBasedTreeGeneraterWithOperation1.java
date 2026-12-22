package genBrowser2.sample;

import java.util.List;
import java.util.function.Consumer;

import org.apache.commons.lang3.tuple.Pair;

import egps.module.ncov.util.tree.NodeSearcher;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.model.minimalism.OperationUtil;
import genBrowser2.server.ByteInformationDecoder;

/**
 * 添加非过滤操作的其它操作。因为只有提前的节点标记过程：搜索到或者被选中的节点需要提前被抽出来。
 * 
 * @author yudalang
 *
 */
public class DirectGridBasedTreeGeneraterWithOperation1 extends DirectGridBasedTreeGenerater {

	protected final CombinedUserOperationsStructureUsedInProgram opts = new CombinedUserOperationsStructureUsedInProgram(
			byteInformationParser);

	protected boolean hasSearchRecord = false;
	protected NodeSearcher nodeSearcher = new NodeSearcher();

	public DirectGridBasedTreeGeneraterWithOperation1(ByteInformationDecoder byteInformationParser) {
		super(byteInformationParser);
	}

	protected boolean doSearchProcess(MinimalismNode node) {

		boolean hasSearched = false;

		if (nodeSearcher.nodeSpecificCGB(node.cgbid)) {
			hasSearched = true;
		}

		if (!hasSearched) {
			hasSearched = nodeSearcher.nodeSpecificNucleotideAndAAMutaions(node.getMutations(), node.getAaMutations());
		}

		if (!hasSearched) {
			hasSearched = nodeSearcher.nodeSpecificCumulatedMuts(node.getNecleotideCumulatedMuts(),
					node.getAaCumulatedMuts());
		}

		if (!hasSearched && node.children == null) {
			String leafAccessionNumberString = byteInformationParser.getLeafAccessionNumberString(node);
			String leafIsolateName = byteInformationParser.getLeafIsolateName(node);
			String leafProvinceString = byteInformationParser.getLeafProvinceString(node);
			hasSearched = nodeSearcher.leafNodeSpecificConstrain(leafAccessionNumberString, leafIsolateName,
					leafProvinceString);
		}

		if (hasSearched) {
			searchedCGBIDs.add(node.cgbid);
		}

		return hasSearched;
	}

	@Override
	protected SampleNode notSampleNodeButDirectCloneRootAndGetAgeAndDateRange(MinimalismNode novelRoot)
			throws Exception {
		// 和父类的区别在于这里有可能有节点的搜索过程,所以需要搜索节点,给 searchedNodes变量赋值
		configNodeSearcher();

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

			if (hasSearchRecord) {
				boolean doSearchProcess = doSearchProcess(node);
				//yudalang: 这个子代选中也会逐层走
				if (nodeSearcher.hasUserDescendentsSelectedOperations() && !doSearchProcess) {
					if (nodeSearcher.getUserDescendentsSelectedNodes().contains(node.cgbid)) {
						searchedCGBIDs.add(node.cgbid);
					}
				}
			}

		};
		OperationUtil.fastIterateTree(novelRoot, comsumer);

		asignMinMaxValues();

		return generateNodeWithOneForkNode(novelRoot);
	}

	@Override
	protected SampleNode sampleNodeAfterPreparation(MinimalismNode root, MinimalismNode novelRoot) throws Exception {
		// 先配置搜索选项
		configNodeSearcher();

		// 1. 先重新计算节点x,y的百分比
		if (root == novelRoot) {
			byteInformationParser.getResult().fastIterateTree(node -> {
				node.validateXPercentage = getXPercentage(node);
				node.validateYPercentage = getYPercentage(node);
			});
		} else {
			reCalculateNodeLocations(novelRoot);
		}

		// 2. 提前打上抽样标签
		iteration2markSampleFlagAHeadOfTime(novelRoot);

		// 3. 遍历要抽样的目标节点，对每个节点计算格子的两个下标，标记节点并连通整棵树
		iterateTree2markNodes(novelRoot);
		// 最后产生这个棵树
		SampleNode generateNodeWithOneForkNode = generateNodeWithOneForkNode(novelRoot);

		return generateNodeWithOneForkNode;
	}

	protected void configNodeSearcher() throws Exception {
		List<Pair<String, Boolean>> searchCriterionList = opts.searchCriterionList;

		// 这个 searchCriterionList 数量不一定大于0，因为会有选中的标记节点信息
		if (searchCriterionList.isEmpty()) {
			hasSearchRecord = false;
			// 现在只可能是 自节点选中
		} else {
			hasSearchRecord = true;
			String left = searchCriterionList.get(0).getLeft();

			searchedCGBIDs.clear();
			nodeSearcher.clear();
			nodeSearcher.configCondition(left);
		}
	}

	/**
	 * 
	 * @param node
	 */
	protected void iteration2markSampleFlagAHeadOfTime(MinimalismNode node) {
		MinimalismNode[] children = node.children;

		boolean shouldKeepAdvanced = false;
		if (hasSearchRecord) {
			shouldKeepAdvanced = doSearchProcess(node);
		}

		/**
		 * 应该先搜索DescendentSelectedOperations更合理。 因为有时候一个节点会同时被两种方式选中，所以应该是先处理自带选中
		 */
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

		if (children != null) {

			for (MinimalismNode minimalismNode : children) {
				iteration2markSampleFlagAHeadOfTime(minimalismNode);
			}
		}

	}

	/**
	 * fixbug1: 折叠的节点的子节点还会被赋予sampleFlag标签
	 * 
	 * @param node
	 * @return
	 */
	protected boolean iterateTree2markNodes(MinimalismNode node) {
		boolean ret = false;

		MinimalismNode[] children = node.children;
		int x = (int) (node.validateXPercentage * width), y = (int) (node.validateYPercentage * height);

		if (isLeaf(node)) {
			if (node.sampledFlag) {
				// 预先已经打过标签了
				ret = true;
			} else {
				if (fulledSizeVisualArray[y][x]) {
					// not mark the node
				} else {
					node.sampledFlag = true;
					fulledSizeVisualArray[y][x] = true;
					ret = true;
				}
			}
		} else {
			boolean isSelected = false;
			for (MinimalismNode child : children) {
				if (shouldRecursive(child)) {
					boolean childRet = iterateTree2markNodes(child);

					if (childRet) {
						isSelected = true;
					}
				}
			}

			if (node.sampledFlag) {
				ret = true;
			} else {
				// 下面第一次标记
				// yjn-20250516,为了在抽样树中不产生内节点类型的叶子，对于这种没有后代节点被抽出的内节点不抽出。
//				if (fulledSizeVisualArray[y][x]) {
//					// not mark the node
//				} else {
					// mark the node , also is the node to retained.
//					fulledSizeVisualArray[y][x] = true;
//					isSelected = true;
//				}

				if (isSelected) {
					ret = true;
					node.sampledFlag = true;
				}
			}
		}

		return ret;

	}

	/**
	 * 如果存在折叠的节点，那么isLeaf的判定方式需要考虑到colleapse的属性
	 * 
	 * @param node
	 * @return
	 */
	protected boolean isLeaf(MinimalismNode node) {
		return node.children == null;
	}

	/**
	 * 在递归的时候，返回是否需要递归子节点。 当前的情况下对子节点不挑剔
	 * 
	 * @param child
	 * @return
	 */
	protected boolean shouldRecursive(MinimalismNode child) {
		return true;
	}

	public CombinedUserOperationsStructureUsedInProgram getUserOperations() {
		return opts;
	}

	@Override
	public void clear() {
		super.clear();
		opts.clear();
		hasSearchRecord = false;
	}
}
