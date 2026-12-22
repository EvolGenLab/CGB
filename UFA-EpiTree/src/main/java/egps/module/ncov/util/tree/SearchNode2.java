package egps.module.ncov.util.tree;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.lang3.mutable.MutableBoolean;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.translation.EvolTreeBasedNode2NodeAAChangeCalculator;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.gui.tree.TreeOperationUtil;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 这个类用于根据给定条件搜索节点，并设置标记状态</br>
 * 可以根据name,accession number和核酸突变以及氨基酸突变进行搜索</br>
 * ';'代表OR,'+'代表AND（AND在mutation中会用到）
 * 
 * @title SearchNode2
 * @createdDate 2020-11-03 16:02
 * @lastModifiedDate 2020-11-03 16:02
 * @author yjn
 * @since 1.7
 * 
 */
public class SearchNode2 {

	private GraphicsNode originalRoot;
	private EvolTreeBasedNode2NodeAAChangeCalculator evolTreeBasedNode2NodeAAChangeCalculator;

	private SarsCov2ViewerController controller;

	private static Logger log = Logger.getLogger(SearchNode2.class.getName());

	public SearchNode2(GraphicsNode originalRoot) {
		this.originalRoot = originalRoot;
	}

	public void setController(SarsCov2ViewerController controller) {
		this.controller = controller;
	}

	/**
	 * 
	 * 传入一个root和要搜索的字符串，选中root下符合条件的节点。
	 * 
	 * @title searchNode
	 * @createdDate 2020-11-03 19:04
	 * @lastModifiedDate 2020-11-03 19:04
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param text
	 * @param root
	 * @return boolean
	 */
	public boolean searchNode(String text, GraphicsNode root) {

		MutableBoolean hasSearchedBoolean = new MutableBoolean(false);
//		long startTime = System.currentTimeMillis(); // 获取开始时间

		List<String> orList = orSeperate(text);
//		List<String> reUseAndList=new ArrayList<String>();
		Map<String, List<String>> or2AndMap = new HashMap<String, List<String>>();
		for (String orString : orList) {
			List<String> andList = andSeperate(orString);
			or2AndMap.put(orString, andList);
		}

		TreeOperationUtil.recursiveIterateTreeIF(root, node -> {
			boolean nodeselected = false;
			if (!node.isOutgroup() && node.getParentCount() != 0) {// 不是外群
				boolean isLeaf = (node.getChildCount() == 0);

				for (Map.Entry<String, List<String>> entry : or2AndMap.entrySet()) {// orString中只要有一个满足，就可以设置为selected
					if (nodeselected) {// 已经选中了不用继续判断这个点了
						break;
					} else {// 还没选中
						List<String> andList = entry.getValue();
						boolean andJudge = true;
						for (String andString : andList) {
							try {
								// 循环andList中的每个条件，都符合那么这个Node才符合
								if (isLeaf) {
									andJudge = andJudge && isSatisfy4Leaf(andString, node);
								} else {
									andJudge = andJudge && isSatisfy4Internal(andString, node);
								}
							} catch (ParseException e) {
								log.severe(e.getMessage());
								log.log(Level.SEVERE, "Node {0} has problem to infer node states.", node.getCGBID());
								andJudge = false;
							}
							if (!andJudge) {
								// 如果and条件中有一个不符合的，那么就可以跳出andList的循环了
								break;
							}
						}

						if (andJudge) {
							nodeselected = true;
							hasSearchedBoolean.setTrue();
							node.getDrawUnit().setNodeSelected(true);
						}
					}
				}

			}

		});

//		long endTime = System.currentTimeMillis(); // 获取结束时间
//    	System.out.println("运行时间：" + (endTime - startTime) + "ms");

		return hasSearchedBoolean.booleanValue();
	}

	/**
	 * 
	 * 传入一个节点和一个字符串，判断该节点的Procvince是否包含text
	 * 
	 * @title isProvince
	 * @createdDate 2020-12-20 13.10
	 * @lastModifiedDate 2020-12-20 13.10
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param text
	 * @param node
	 * @return
	 * @return boolean
	 */
	private static boolean isProvince(String text, GraphicsNode node) {
		boolean isProvince = false;
		String provinceString = node.getProvince();

		if (provinceString != null && provinceString.contains(text)) {
			isProvince = true;
		}

		return isProvince;
	}

	private static boolean isNodeID(String text, GraphicsNode node) {
		boolean isNodeID = false;
		

		//这里还是得用getCGBID().equals()， 不能用splitCGBIDString和新的equal方法，因为text不一定是CGBID
		if (node.getCGBID().equals(text) ) {
			isNodeID = true;
		} else {
			String concat = "ID".concat(String.valueOf(node.getID()));

			if (concat.equals(text)) {
				isNodeID = true;
			}
		}

		return isNodeID;
	}

	/**
	 * 
	 * 传入一个节点和一个字符串，判断该节点的名字是否包含text
	 * 
	 * @title isName
	 * @createdDate 2020-11-03 16:44
	 * @lastModifiedDate 2020-11-03 16:44
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param text
	 * @param node
	 * @return
	 * @return boolean
	 */
	private static boolean isName(String text, GraphicsNode node) {
		boolean isName = false;
		String nameString = node.getName();
		if (text.length() == 0) {
			if (nameString == null || nameString.length() == 0) {
				isName = true;
			}

		} else {
			if (nameString.contains(text)) {
				isName = true;
			}

		}
		return isName;
	}

	/**
	 * 
	 * 传入一个节点和一个字符串，判断该节点的AccessionNum是否包含text
	 * 
	 * @title isAccessionNum
	 * @createdDate 2020-11-03 16:46
	 * @lastModifiedDate 2020-11-03 16:46
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param text
	 * @param node
	 * @return
	 * @return boolean
	 */
	private static boolean isAccessionNum(String text, GraphicsNode node) {
		boolean isAccessionNum = false;
		String accessionNum = node.getAccessionNumber();

		// yudalang，当过滤之后，内节点会成为叶子。
		if (accessionNum == null) {
			return isAccessionNum;
		}
		if (text.length() == 0) {
			if (accessionNum == null || accessionNum.length() == 0) {
				isAccessionNum = true;
			}

		} else {
			if (accessionNum.contains(text)) {
				isAccessionNum = true;
			}

		}
		return isAccessionNum;
	}

	/**
	 * 
	 * 传入一个节点和一个字符串，判断该节点的氨基酸突变是否包含text
	 * 
	 * @title isAAMutation
	 * @createdDate 2020-11-03 16:49
	 * @lastModifiedDate 2020-11-03 16:49
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param text
	 * @param node
	 * @return
	 * @return boolean
	 * @throws ParseException
	 */
	private boolean isAAMutation(String text, GraphicsNode node) throws ParseException {
		boolean isAAMutation = false;
		if (node.getParentCount() != 0) {
//			List<IMutation> allMutationsFromRoot = MutationOperator
//					.getAllMutationsFromRoot((GraphicsNode) node.getParent());
//			MutationOperator.eraseMutations(allMutationsFromRoot);
//			List<IMutation> branMutations = new ArrayList<IMutation>();
//
//			List<IMutation4Rec> mm = node.getMutations();
//			if (mm != null) {
//				for (IMutation m : mm) {
//					branMutations.add(m);
//				}
//			}
//
//			List<NtAndAAMutation> aaMutations = getNode2NodeAAChangeCalculator()
//					.node2NodeAAChangeCalculatorUseTwoMutationList(allMutationsFromRoot, branMutations);

			GraphicsNode parent = (GraphicsNode) node.getParent();
			CGBID parentID = parent.getCGBIDInstance();
			Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations = controller
					.getNodeID2ListOfStateAfterMutations();

			List<StateAfterMutation> parentL = nodeID2ListOfStateAfterMutations.get(parentID);
			if (parent.getLocalDate() == null) {
				return isAAMutation;
			}

			if (parentL == null) {
				log.severe("This is an internal error, please contact developers.");
				return isAAMutation;
			}
			List<StateAfterMutation> parentLiStateAfterMutations = MutationOperator
					.deepCloneListOfStateAfterMutation(parentL);

			List<IMutation> branMutations = new ArrayList<>();

			List<IMutation4Rec> mm = node.getMutations();
			if (mm != null) {
				for (IMutation m : mm) {
					branMutations.add(m);
				}
			}

			List<NtAndAAMutation> aaMutations = getNode2NodeAAChangeCalculator()
					.node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList(parentLiStateAfterMutations,
							branMutations);

			for (NtAndAAMutation aa : aaMutations) {
				if (aa.getAAmut().equals(text)) {
					isAAMutation = true;
					break;
				}
			}

		}

		return isAAMutation;
	}

	private EvolTreeBasedNode2NodeAAChangeCalculator getNode2NodeAAChangeCalculator() {
		if (evolTreeBasedNode2NodeAAChangeCalculator == null) {
			evolTreeBasedNode2NodeAAChangeCalculator = new EvolTreeBasedNode2NodeAAChangeCalculator();
		}
		return evolTreeBasedNode2NodeAAChangeCalculator;
	}

	/**
	 * 
	 * 传入一个节点和一个字符串，判断该节点的核酸突变是否包含text
	 * 
	 * @title isMutation
	 * @createdDate 2020-11-03 17:22
	 * @lastModifiedDate 2020-11-03 17:22
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param text
	 * @param node
	 * @return
	 * @return boolean
	 */
	private boolean isMutation(String text, GraphicsNode node) {

		boolean isMutation = false;
		if (node.getMutations() != null) {
			for (IMutation mut : node.getMutations()) {
				if (mut.getFullInformation().contains(text)) {
					isMutation = true;
					break;
				}
			}
		}
		return isMutation;
	}

	/**
	 * 
	 * 传入一个node和一个text，判断这个text是否满足node的名字、accession num、核酸突变或氨基酸突变之一。适用于叶子是否被选中的判断。
	 * 
	 * @title isSatisfy
	 * @createdDate 2020-11-03 17:23
	 * @lastModifiedDate 2020-11-03 17:23
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param text
	 * @param node
	 * @return
	 * @return boolean
	 * @throws ParseException
	 */
	private boolean isSatisfy4Leaf(String text, GraphicsNode node) throws ParseException {
		boolean isSatisfy = false;
		isSatisfy = isName(text, node) || isAccessionNum(text, node) || isAAMutation(text, node)
				|| isMutation(text, node) || isProvince(text, node) || isNodeID(text, node);
		return isSatisfy;
	}

	/**
	 * 
	 * 传入一个node和一个text，判断这个text是否满足核酸突变或氨基酸突变之一。适用于内节点是否被选中的判断。
	 * 
	 * @title isSatisfy4Internal
	 * @createdDate 2020-11-03 18:53
	 * @lastModifiedDate 2020-11-03 18:53
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param text
	 * @param node
	 * @return
	 * @return boolean
	 * @throws ParseException
	 */
	private boolean isSatisfy4Internal(String text, GraphicsNode node) throws ParseException {
		boolean isSatisfy = false;
		isSatisfy = isAAMutation(text, node) || isMutation(text, node) || isNodeID(text, node);
		return isSatisfy;
	}

	/**
	 * 完成搜索条件字符串text的或分隔，将每个分开查询的条件字符传放入List:orText
	 * 
	 * @param text
	 * @return
	 */
	private List<String> orSeperate(String text) {
		List<String> orText = new ArrayList<String>();
		String newText = "";
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) != ';') {
				newText = newText + text.charAt(i);
			} else {
				orText.add(newText);
//				System.out.println(newText);
				newText = "";

			}

		}
		orText.add(newText);
//		System.out.println(newText);
		return orText;
	}

	/**
	 * 完成搜索条件字符串text的或分隔，将每个分开查询的条件字符传放入List:andText
	 * 
	 * @param text
	 * @return
	 */
	private List<String> andSeperate(String text) {
		List<String> andText = new ArrayList<String>();
		andText.clear();
		String newText = "";
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) != '+') {
				newText = newText + text.charAt(i);
			} else {
				andText.add(newText);
				newText = "";
			}
		}
		andText.add(newText);
		return andText;
	}

}
