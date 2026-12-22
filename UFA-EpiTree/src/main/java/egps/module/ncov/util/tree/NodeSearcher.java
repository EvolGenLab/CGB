package egps.module.ncov.util.tree;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;

import egps.common.io.WebReaderUtil;
import egps.common.util.EGPSStringUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.pangolin2cgb.VOC2Pango;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.model.structure.CGBID;
import egps.plugin.unified.NeededResource4SARSCov2;

/**
 * 根据用户输入的搜索词条，搜索满足条件的节点。
 * 
 * @createdDate 2020-11-03 16:02
 * @lastModifiedDate 2022-03-23 16:02
 * @author yudalang,yjn
 * 
 */
public class NodeSearcher {

	final String CUMULATED_MUTS_PREFIX = "AccMut=";
	final String PANGO_NAME_PREFIX = "Pango=";
//	final String pango2CGBFilePath = "E:\\sibs读研\\课题组\\新型冠状病毒相关课题\\成型课题\\cgb2.0\\从pangolin到CGB\\实操\\命令行运行\\多线程+讨论后新策略\\pango2cgb_0.75_multThread.txt";
	final String pango2CGBFilePath = "https://ngdc.cncb.ac.cn/ncov/apis/data-latest/pango2cgb.zip";

	/**
	 * 存储CGBID的搜索条件
	 */
	private List<CGBID> cgbIDElementOptional = null;

	/**
	 * 存储核苷酸和氨基酸突变的搜索条件, 搜索单个节点
	 */
	private List<List<IMutation>> branchMutationOptional = null;
	/**
	 * 搜索谱系累积突变是否符合标准，也就是是否包含了所有突变
	 */
	private List<List<IMutation>> mutationOptional4Lineage = null;

	/**
	 * 第一个元素 存储叶子信息的搜索条件（包括Name,Accession number,省份信息）, 第二个元素 存储是否是精确匹配
	 */
	private List<Pair<String, Boolean>> leafContainsStrOptional = null;

	private static Logger log = Logger.getLogger(NodeSearcher.class.getName());

	private boolean hasUserDescendentsSelectedOperations = false;
	private Set<CGBID> userDescendentsSelectedNodes = new HashSet<>();
	private Map<String, List<String>> pango2CGBIDMap;

	/**
	 * 注意这里的累积突变是包括了核苷酸和氨基酸的突变
	 * 
	 * @param cumulatedMuts: 不要传入null, 可以用 Collections.empty()代替
	 * @return
	 */
	public boolean nodeSpecificCumulatedMuts(List<? extends IMutation> cumulatedNuclMuts,
			List<NtAndAAMutation> cumulatedAAMuts) {
		return mutationSearchWorkCode(mutationOptional4Lineage, cumulatedNuclMuts, cumulatedAAMuts);
	}

	public boolean hasBranchMutationsSearchConfiguration() {
		return branchMutationOptional != null;
	}

	public boolean hasCumulatedMutationsSearchConfiguration() {
		return mutationOptional4Lineage != null;
	}

	/**
	 * 传入核苷酸和氨基酸的突变
	 * 
	 * @param mutations: 不要传入null, 可以用 Collections.empty()代替
	 * @return
	 */
	public boolean nodeSpecificNucleotideAndAAMutaions(List<? extends IMutation> nuclMutations,
			List<NtAndAAMutation> aaMutations) {
		return mutationSearchWorkCode(branchMutationOptional, nuclMutations, aaMutations);
	}

	private boolean mutationSearchWorkCode(List<List<IMutation>> muts4search, List<? extends IMutation> nuclMutations,
			List<NtAndAAMutation> aaMutations) {
		if (muts4search == null) {
			return false;
		}
		for (List<IMutation> muts : muts4search) {
			int size = muts.size();
			for (IMutation iMutation : nuclMutations) {
				if (muts.contains(iMutation)) {
					size--;
				}
			}
			if (size == 0) {
				return true;
			}
			for (NtAndAAMutation iMutation : aaMutations) {

				for (IMutation ntAndAAMutation : muts) {
					if (ntAndAAMutation.getPosition() == iMutation.getCDSPosition()
							&& ntAndAAMutation.getAncestralState().equals(iMutation.getAAOrigin())
							&& ntAndAAMutation.getDerivedState().equals(iMutation.getAADestination())) {
						size--;
						break;
					}
				}

			}
			if (size == 0) {
				return true;
			}
		}
		return false;
	}

	public boolean nodeSpecificCGB(CGBID cgbid) {
		if (cgbIDElementOptional == null) {
			return false;
		}
		for (CGBID pair : cgbIDElementOptional) {
			if (cgbid.getFirstID() == pair.getFirstID() && cgbid.getSecondID() == pair.getSecondID()) {
				return true;
			}
		}

		return false;
	}

	/**
	 * 传入叶子结点的相关属性
	 * 
	 * @param accestionNum
	 * @param isolate
	 * @param province
	 * @return
	 */
	public boolean leafNodeSpecificConstrain(String accestionNum, String isolate, String province) {
		if (leafContainsStrOptional == null) {
			return false;
		}

		for (Pair<String, Boolean> cons : leafContainsStrOptional) {
			String left = cons.getLeft();
			if (cons.getRight()) {
				if (left.equals(accestionNum) || left.equals(isolate) || left.equals(province)) {
					return true;
				}
			} else {
				if (accestionNum.contains(left) || isolate.contains(left) || province.contains(left)) {
					return true;
				}
			}
		}
		return false;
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
	 */
//	private boolean searchNode(String text, GraphicsNode root) {
////		long startTime = System.currentTimeMillis(); // 获取开始时间
//
//		// 第一步: 解析生成四组搜索的条件，设置各个Optional属性
//		configCondition(text);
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

	public void configCondition(String text) throws Exception {
		String trim = text.trim();

		if (trim.isEmpty()) {
			// 应该加一下这个空的说明
			// throw new IllegalArgumentException("Please input the search content.");
			// 没有任何搜索条件
			return;
		}

		String[] splits = EGPSStringUtil.split(trim, ';');

		final int NOT_CONTAINS = -1;

		for (String string : splits) {
			// 如果以text以“;”收尾会导致最后一个是“”，导致所有节点选中，故要去除“”
			if (string.isEmpty()) {
				continue;
			}

			if (string.charAt(0) == NeededResource4SARSCov2.DESCENDENT_SELECTION_CHAR) {
				CGBID build = CGBID.build(string.substring(1));
				userDescendentsSelectedNodes.add(build);
				continue;
			}

			int indexOfPlusSymbol = string.indexOf('+');
			boolean canBeSplitByPlusSymbol = indexOfPlusSymbol == NOT_CONTAINS;

			// ======== 第一条件: CGB ID=============
			if (string.contains("CGB")) { // 这里需要使用contains，因为可能有“A28271-+CGB1.3这种情况”
				if (canBeSplitByPlusSymbol) {
					// 没有 + 操作符号
					if (cgbIDElementOptional == null) {
						cgbIDElementOptional = new ArrayList<>();
					}

					CGBID splitCGBIDString = CGBID.build(string);
					cgbIDElementOptional.add(splitCGBIDString);
					continue;
				} else {
					// 有 + 操作符
					throw new IllegalArgumentException("The input string shaped like CGBID+something is  meaningless.");
				}

			}

			// =======2. 进行pango名称搜索================
			int indexOfLineageSymbol = string.indexOf(PANGO_NAME_PREFIX);
			if (indexOfLineageSymbol != NOT_CONTAINS) {// 满足Pango=
				// 如果有Pango=前缀则需要去除
				String pangoName = string.substring(PANGO_NAME_PREFIX.length());
				if (canBeSplitByPlusSymbol) {
					// 没有 + 操作符号

					// 支持对VOC名称的查询。判定查询的是不是VOC，是的话转成pango名称
					for (VOC2Pango VOC : VOC2Pango.values()) {
						if (VOC.name().equalsIgnoreCase(pangoName)) {
							pangoName = VOC.getPango();
							break;
						}
					}

					List<String> cGBList = getPango2CGBIDMap().get(pangoName);
					if (cGBList == null) {
						throw new IllegalArgumentException("Cannot find Pango:" + pangoName);
					} else if (cGBList.size() == 0) {
						throw new IllegalArgumentException("Cannot find any nodes with Pango=" + pangoName);
					} else {
						if (cgbIDElementOptional == null) {
							cgbIDElementOptional = new ArrayList<>();
						}
						for (String cgb : cGBList) {
							try {
								CGBID splitCGBIDString = CGBID.build(cgb);
								cgbIDElementOptional.add(splitCGBIDString);
							} catch (Exception e) {
								throw new IllegalArgumentException(
										"Something wrong happended when parsing " + cgb + " for " + pangoName + ".");
							}

						}
					}

				} else {
					throw new IllegalArgumentException(
							"The input string shaped like Pango=***+something is  meaningless.");
				}

			}

			// =============3. 核酸突变======================
			List<IMutation> mutationConstrains = new ArrayList<>();
			boolean isAllMutation = true;

			indexOfLineageSymbol = string.indexOf(CUMULATED_MUTS_PREFIX);
			if (indexOfLineageSymbol != NOT_CONTAINS) {
				// 如果有AccMut=前缀则需要去除
				string = string.substring(CUMULATED_MUTS_PREFIX.length());
			}

			if (canBeSplitByPlusSymbol) {
				// 没有 + 操作符号
				// 这里把搜索String转换成了IMutation，这样可以防止在和节点比较时把节点的突变信息生成大量String
				// yudalang: bugFix,这里我们需要使用 try-catch来捕获所有异常。出现异常时说明这个字符串不是突变
				IMutation mutation = null;
				if (string.charAt(0) != '"' && string.charAt(string.length() - 1) != '"') {
					// 精确搜索时带有双引号的就不用解析突变了，直接到第四步解析叶子的操作符
					mutation = MutationOperator.isMutationString(string);
				}

				if (mutation != null) {
					mutationConstrains.add(mutation);
				}
			} else {
				// 有 + 操作符
				String[] subSplits = EGPSStringUtil.split(string, '+');

				for (String string2 : subSplits) {

					IMutation mutation = MutationOperator.isMutationString(string2);
					if (mutation != null) {
						mutationConstrains.add(mutation);
					}
				}
				// 突变+（节点名称/AccNum/省份）的情况应该报无意义提示，而不是给出只满足突变的节点
				// 所有的sub item数量应该等于突变数量，否则就是上面的无意义情况
				if (mutationConstrains.size() != subSplits.length) {
					isAllMutation = false;
				}

			}

			if (!mutationConstrains.isEmpty() && isAllMutation) {

				if (indexOfLineageSymbol == NOT_CONTAINS) {
					// is branch mutations
					if (branchMutationOptional == null) {
						branchMutationOptional = new ArrayList<>();
					}
					branchMutationOptional.add(mutationConstrains);
				} else {
					// is linage cumulated mutations
					if (mutationOptional4Lineage == null) {
						mutationOptional4Lineage = new ArrayList<>();
					}

					mutationOptional4Lineage.add(mutationConstrains);
				}
				continue;
			} else if (!mutationConstrains.isEmpty() && !isAllMutation) {
				throw new IllegalArgumentException("The input string \"" + string + "\" is  meaningless.");
			}

			// =================4. 针对叶子的操作符======================
			if (canBeSplitByPlusSymbol) {
				// 没有 + 操作符号
				if (leafContainsStrOptional == null) {
					leafContainsStrOptional = new ArrayList<>();
				}

				if (string.charAt(0) == '"' && string.charAt(string.length() - 1) == '"') {
					string = string.substring(1, string.length() - 1);
					leafContainsStrOptional.add(Pair.of(string, true));
				} else {
					leafContainsStrOptional.add(Pair.of(string, false));
				}
			} else {
				// 有 + 操作符号
				throw new IllegalArgumentException("The input string \"" + string + "\" is  meaningless.");
			}
		}

		hasUserDescendentsSelectedOperations = !userDescendentsSelectedNodes.isEmpty();
	}

	/**
	 * Do not forget to invoke method.
	 */
	public void clear() {
		cgbIDElementOptional = null;
		branchMutationOptional = null;
		mutationOptional4Lineage = null;
		leafContainsStrOptional = null;

		userDescendentsSelectedNodes.clear();
	}

	public boolean hasUserDescendentsSelectedOperations() {
		return hasUserDescendentsSelectedOperations;
	}

	public Set<CGBID> getUserDescendentsSelectedNodes() {
		return userDescendentsSelectedNodes;
	}

	private Map<String, List<String>> getPango2CGBIDMap() {
		if (pango2CGBIDMap == null || pango2CGBIDMap.isEmpty()) {
			pango2CGBIDMap = new HashMap<String, List<String>>();

			// 本地文件读取
//			List<String> lines;
//			try {
//				lines = FileUtils.readLines(new File(pango2CGBFilePath));
//				for (String s : lines) {
//					String[] split = s.split("\t");
//					if (split.length > 1) {
//						List<String> cGBList = new ArrayList<String>();
//						String[] CGBs = split[1].split(";");
//						cGBList = Arrays.asList(CGBs);
//						pango2CGBIDMap.put(split[0], cGBList);
//					} else {
//						pango2CGBIDMap.put(split[0], new ArrayList<String>());
//					}
//
//				}
//			} catch (IOException e) {
//				throw new IllegalArgumentException("Some wrong in pango2CGB file parse,please tell the developer.");
//			}

			// 从网络读取文件
			List<String> zippedContentFromUrl;
			try {
				zippedContentFromUrl = WebReaderUtil.getZippedContentFromUrl(pango2CGBFilePath);
				for (String s : zippedContentFromUrl) {
					String[] split = s.split("\t");
					if (split.length > 1) {
						List<String> cGBList = new ArrayList<String>();
						String[] CGBs = split[1].split(";");
						cGBList = Arrays.asList(CGBs);
						pango2CGBIDMap.put(split[0], cGBList);
					} else {
						pango2CGBIDMap.put(split[0], new ArrayList<String>());
					}
				}
			} catch (IOException e) {
				throw new IllegalArgumentException("Some wrong in pango2CGB file parse,please tell the developer.");
			}

		}

		return pango2CGBIDMap;

	}
}
