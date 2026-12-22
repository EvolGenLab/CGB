package egps.module.ncov.util.tree;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.tuple.Pair;

import com.sun.xml.internal.bind.v2.model.core.ID;

import egps.common.gui.dialog.SwingDialog;
import egps.common.util.EGPSStringUtil;
import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.Mutation0302;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.translation.EvolTreeBasedNode2NodeAAChangeCalculator;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.SarsCov2MainFrame;
import egps.valuable.CGBNodeUtil;

/**
 * 搜索节点选择节点的过程：
 * 
 * 详细的搜索逻辑请查看 腾讯文档。
 * 
 * @createdDate 2020-11-03 16:02
 * @lastModifiedDate 2022-03-23 16:02
 * @author yudalang,yjn
 * 
 */
public class SearchNode3 {

	private EvolTreeBasedNode2NodeAAChangeCalculator evolTreeBasedNode2NodeAAChangeCalculator;

	private SarsCov2ViewerController controller;

//	/**
//	 * 存储CGBID的搜索条件
//	 */
//	private List<Pair<Integer, Integer>> cgbIDElementOptional = null;
//
//	/**
//	 * 存储突变的搜索条件
//	 */
//	private List<List<IMutation>> mutationOptional = null;
//
//	/**
//	 * 和mutationOptional中的List<IMutation>一一对应，给出是针对lineage的搜索还是针对单个branch的搜索
//	 */
//	private List<Boolean> isMutationOptional4Lineage = null;
//	/**
//	 * 存储叶子信息的搜索条件（包括Name,Accession number,省份信息）
//	 */
//	private List<String> leafContainsStrOptional = null;

	protected NodeSearcher nodeSearcher = new NodeSearcher();

	// 累积突变搜索中需要用到
	WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
	StatesDissector statesDissector = new StatesDissector();
	List<StateAfterMutation> refGenomeStates = new ArrayList<StateAfterMutation>();

//	private static Logger log = Logger.getLogger(SearchNode3.class.getName());

	public void setController(SarsCov2ViewerController controller) {
		this.controller = controller;
	}

	/**
	 * 
	 * 传入一个root和要搜索的字符串，更具条件选中符合条件的节点。
	 * 
	 * <pre>
	 * 测试的字符串:
	 * 首先是最简单的CGBID: 
	 * 1) CGB35.120
	 * 2) CGB3707124
	 * 
	 * 然后是增加叶子结点的属性，例如 NC
	 * 
	 * 最后再加上突变，注意突变是何以组合搜索的。
	 * A28271-
	 * D614G
	 * 组合 A28271-+
	 * 还有不要忘记 A28271-+D614G
	 * 
	 * 
	 * </pre>
	 * 
	 * @title searchNode
	 * @createdDate 2020-11-03 19:04
	 * @author yudalang,yjn
	 * @since 1.7
	 * 
	 * @param text: 条件字符串
	 * @param root: 根节点
	 * @return boolean: 是否有搜索到节点符合条件
	 * @throws Exception
	 */
	public boolean searchNode(String text, GraphicsNode root) throws Exception {
		nodeSearcher.clear();

		// 第一步: 解析生成四组搜索的条件，设置各个Optional属性v
		nodeSearcher.configCondition(text);

		MutableBoolean hasNodeSearched = new MutableBoolean(false);
		GraphicsNode innerRoot = OutgroupOperator.getInnerTreeRoot(root);
		Consumer<GraphicsNode> searcherExecutor = node -> {
			// 如果搜到了就不用再进行后续条件的判定了
			boolean hasSearched = false;

			// 先搜索 CGBID和叶子的搜索
			if (nodeSearcher.nodeSpecificCGB(node.getCGBIDInstance())) {
				hasSearched = true;
			}

			if (!hasSearched && node.getChildCount() == 0) {
				hasSearched = nodeSearcher.leafNodeSpecificConstrain(node.getAccessionNumber(), node.getName(),
						node.getProvince());
			}

			// 针对branch的突变搜索
			if (!hasSearched && nodeSearcher.hasBranchMutationsSearchConfiguration()) {

				List<IMutation4Rec> mutations = node.getMutations();
				if (!mutations.isEmpty()) {
					// 获取这一支上的氨基酸突变
					GraphicsNode parent = (GraphicsNode) node.getParent();
					List<NtAndAAMutation> aaMutations = getAAMutations(parent, mutations);
					hasSearched = nodeSearcher.nodeSpecificNucleotideAndAAMutaions(mutations, aaMutations);
				}
			}

			// 累计突变搜索
			if (!hasSearched && nodeSearcher.hasCumulatedMutationsSearchConfiguration()) {
				List<StateAfterMutation> nodeStates = controller.getNodeID2ListOfStateAfterMutations()
						.get(node.getCGBIDInstance());

				List<IMutation4Rec> accumulatedMutations = statesDissector
						.inferMutationsOfTwoListsOfStateAfterMutations(refGenomeStates, nodeStates,
								wholeGenomeRecover.getRefGenomeSequence());

				// 获取lineage上的氨基酸突变
				List<NtAndAAMutation> aaMutations = getAAMutations(innerRoot, accumulatedMutations);
				hasSearched = nodeSearcher.nodeSpecificCumulatedMuts(accumulatedMutations, aaMutations);
			}

			if (hasSearched) {
				node.getDrawUnit().setNodeSelected(true);
				hasNodeSearched.setTrue();

			}
		};

		EvolNodeUtil.recursiveIterateTreeLF(innerRoot, searcherExecutor);

		return hasNodeSearched.getValue();
	}

//	
//	public boolean searchNode(String text, GraphicsNode root) {
////		long startTime = System.currentTimeMillis(); // 获取开始时间
//
//		// 第一步: 解析生成四组搜索的条件，设置各个Optional属性
//		configCondition(text);
//		
//		
//		GraphicsNode innerRoot = OutgroupOperator.getInnerTreeRoot(root);
//		MutableBoolean hasSearchedBoolean = new MutableBoolean(false);
//		// 先搜索 CGBID和叶子的搜索
//		EvolNodeUtil.recursiveIterateTreeLF(root, node -> {
//			if (cgbIDElementOptional != null) {
//				for (Pair<Integer, Integer> pair : cgbIDElementOptional) {
//					if (CGBNodeUtil.cgbIDequals(pair.getLeft(), pair.getRight(), node)) {
//						node.getDrawUnit().setNodeSelected(true);
//						hasSearchedBoolean.setTrue();
//						return;
//					}
//				}
//			}
//
//			if (leafContainsStrOptional != null && node.getChildCount() == 0) {
//				// 节点名称
//				String name = node.getName();
//				if (name != null && checkStringInLeafContainsOption(name)) {
//					node.getDrawUnit().setNodeSelected(true);
//					hasSearchedBoolean.setTrue();
//					return;
//				}
//				// acc
//				String accessionNumber = node.getAccessionNumber();
//				if (accessionNumber != null && checkStringInLeafContainsOption(accessionNumber)) {
//					node.getDrawUnit().setNodeSelected(true);
//					hasSearchedBoolean.setTrue();
//					return;
//				}
//				// 省份
//				String province = node.getProvince();
//				if (province != null && checkStringInLeafContainsOption(province)) {
//					node.getDrawUnit().setNodeSelected(true);
//					hasSearchedBoolean.setTrue();
//					return;
//				}
//			}
//
//		});
//
//		// 在搜索突变，注意已经设置为 selected状态的就可以不搜素
//		WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
//		StatesDissector statesDissector = new StatesDissector();
//
//		if (mutationOptional != null) {
//			EvolNodeUtil.recursiveIterateTreeLF(root, node -> {
//
//				TreeDrawUnit drawUnit = node.getDrawUnit();
//				if (drawUnit.isNodeSelected()) {
//					// 此时不需要判定
//					return;
//				}
//
//				// 判定氨基酸突变
//				if (node.getParentCount() == 0) {
//					// 根节点不可能有氨基酸
//					return;
//				}
//
//				GraphicsNode parent = (GraphicsNode) node.getParent();
//
//				if (parent.getLocalDate() == null) {
//					// 不能是 SARS-CoV-2 MRCA的节点
//					return;
//				}
//
//				// 判定核苷酸突变
//				List<IMutation4Rec> mutations = node.getMutations();
//				if (mutations.isEmpty()) {
//					// 这肯定不可能被选中
//					return;
//				}
//
//				List<StateAfterMutation> refGenomeStates = new ArrayList<StateAfterMutation>();
//				int mutationOptionalSize = mutationOptional.size();
//				if (mutationOptionalSize == isMutationOptional4Lineage.size()) {
//					for (int i = 0; i < mutationOptionalSize; i++) {
//						if (isMutationOptional4Lineage.get(i)) {// 是针对lineage的搜索
//
//							List<StateAfterMutation> nodeStates = controller.getNodeID2ListOfStateAfterMutations()
//									.get(node.getCGBIDInstance());
//
//							List<IMutation4Rec> accumulatedMutations = statesDissector
//									.inferMutationsOfTwoListsOfStateAfterMutations(refGenomeStates, nodeStates,
//											wholeGenomeRecover.getRefGenomeSequence());
//
//							// 获取lineage上的氨基酸突变
//							List<IMutation> aaMutations = getAAMutations(innerRoot, accumulatedMutations);
//							// 把核苷酸突变也放入，这个List里面存放了当前branch上的的核苷酸突变和氨基酸突变
//							aaMutations.addAll(accumulatedMutations);
//							List<IMutation> queryIMutations = mutationOptional.get(i);
//							if (aaMutations.containsAll(queryIMutations)) {
//								// 只要有一个满足即可
//								node.getDrawUnit().setNodeSelected(true);
//								hasSearchedBoolean.setTrue();
//								return;
//							}
//						} else {// 是针对branch的搜索
//
//							// 获取这一支上的氨基酸突变
//							List<IMutation> aaMutations = getAAMutations(parent, mutations);
//
//							// 把核苷酸突变也放入，这个List里面存放了当前branch上的的核苷酸突变和氨基酸突变
//							aaMutations.addAll(mutations);
//							List<IMutation> queryIMutations = mutationOptional.get(i);
//							if (aaMutations.containsAll(queryIMutations)) {
//								// 只要有一个满足即可
//								node.getDrawUnit().setNodeSelected(true);
//								hasSearchedBoolean.setTrue();
//								return;
//							}
//						}
//					}
//				} else {
//					System.err.println("Something error in the Search program.");
//
//				}
//
//			});
//		}
//
////		long endTime = System.currentTimeMillis(); // 获取结束时间
////    	System.out.println("运行时间：" + (endTime - startTime) + "ms");
//
//		// 赋空不要残留
//		cgbIDElementOptional = null;
//		mutationOptional = null;
//		isMutationOptional4Lineage = null;
//		leafContainsStrOptional = null;
//
//		return hasSearchedBoolean.booleanValue();
//	}
//	

	private List<NtAndAAMutation> getAAMutations(GraphicsNode parent, List<IMutation4Rec> mutations) {
		List<StateAfterMutation> parentLiStateAfterMutations = controller
				.getDeepClonedStatesOfNode(parent.getCGBIDInstance());

		List<IMutation> branMutations = new ArrayList<>(mutations);
		List<NtAndAAMutation> aaMutations = null;
		try {
			aaMutations = getNode2NodeAAChangeCalculator()
					.node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList(parentLiStateAfterMutations,
							branMutations);
		} catch (ParseException e) {
			e.printStackTrace();
			throw new IllegalArgumentException(e);
		}


		return aaMutations;
	}

	private EvolTreeBasedNode2NodeAAChangeCalculator getNode2NodeAAChangeCalculator() {
		if (evolTreeBasedNode2NodeAAChangeCalculator == null) {
			evolTreeBasedNode2NodeAAChangeCalculator = new EvolTreeBasedNode2NodeAAChangeCalculator();
		}
		return evolTreeBasedNode2NodeAAChangeCalculator;
	}

//	private boolean checkStringInLeafContainsOption(String str) {
//
//		for (String pair : leafContainsStrOptional) {
//			if (pair.charAt(0) == '"' && pair.charAt(pair.length() - 1) == '"') {
//				String modifiedString = pair.substring(1, pair.length() - 1);
//				if (modifiedString.equals(str)) {
//					return true;
//				}
//			} else {
//				if (str.contains(pair) && !str.equals("")) {// 需要加上!str.equals("")，否则搜索省份时如果不加引号会把空的都搜索出来
//					return true;
//				}
//			}
//		}
//		return false;
//	}
//
//	private void configCondition(String text) {
//		String trim = text.trim();
//
//		if (trim.isEmpty()) {
//			// 应该加一下这个空的说明
//			throw new IllegalArgumentException("Please input the search content.");
//		}
//
//		String[] splits = EGPSStringUtil.split(trim, ';');
//
//		for (String string : splits) {
//			// 如果以text以“；”收尾会导致最后一个是“”，导致所有节点选中，故要去除“”
//			if (!string.equals("")) {
//				int indexOfPlusSymbol = string.indexOf('+');
//
//				// 第一条件: CGB ID
//				if (string.contains("CGB")) { // 这里需要使用contains，因为可能有“A28271-+CGB1.3这种情况”
//					if (indexOfPlusSymbol == -1) {
//						// 没有 + 操作符号
//						if (cgbIDElementOptional == null) {
//							cgbIDElementOptional = new ArrayList<>();
//						}
//
//						Pair<Integer, Integer> splitCGBIDString = CGBNodeUtil.splitCGBIDString(string);
//						cgbIDElementOptional.add(splitCGBIDString);
//						continue;
//					} else {
//						// 有 + 操作符
//						throw new IllegalArgumentException(
//								"The input string shaped like CGBID+something is  meaningless.");
//					}
//
//				}
//
//				// 第二个条件核酸突变
//				List<IMutation> mutationConstrains = new ArrayList<>();
//				boolean isAllMutation = true;
//				int indexOfLineageSymbol = string.indexOf("AccMut=");
//				string = string.replaceAll("AccMut=", "");
//				if (indexOfPlusSymbol == -1) {
//					// 没有 + 操作符号
//					// 这里把搜索String转换成了IMutation，这样可以防止在和节点比较时把节点的突变信息生成大量String
//					IMutation mutation = MutationOperator.isMutationString(string);
//					if (mutation != null) {
//						mutationConstrains.add(mutation);
//					}
//				} else {
//					// 有 + 操作符
//					String[] subSplits = EGPSStringUtil.split(string, '+');
//
//					for (String string2 : subSplits) {
//						IMutation mutation = MutationOperator.isMutationString(string2);
//						if (mutation != null) {
//							mutationConstrains.add(mutation);
//						}
//					}
//
//					// 突变+（节点名称/AccNum/省份）的情况应该报无意义提示，而不是给出只满足突变的节点
//					if (mutationConstrains.size() != subSplits.length) {
//						isAllMutation = false;
//					}
//
//				}
//
//				if (!mutationConstrains.isEmpty() && isAllMutation) {
//					if (mutationOptional == null) {
//						mutationOptional = new ArrayList<>();
//						isMutationOptional4Lineage = new ArrayList<Boolean>();
//					}
//
//					mutationOptional.add(mutationConstrains);
//
//					if (indexOfLineageSymbol == -1) {
//						isMutationOptional4Lineage.add(false);
//					} else {
//						isMutationOptional4Lineage.add(true);
//					}
//					continue;
//				} else if (!mutationConstrains.isEmpty() && !isAllMutation) {
//					throw new IllegalArgumentException("The input string \"" + string + "\" is  meaningless.");
//				}
//
//				// 第三个条件是针对叶子的操作符
//				if (indexOfPlusSymbol == -1) {
//					// 没有 + 操作符号
//					if (leafContainsStrOptional == null) {
//						leafContainsStrOptional = new ArrayList<>();
//					}
//					leafContainsStrOptional.add(string);
//				} else {
//					// 有 + 操作符号
//					throw new IllegalArgumentException("The input string \"" + string + "\" is  meaningless.");
//				}
//
//			}
//
//		}
//	}

}
