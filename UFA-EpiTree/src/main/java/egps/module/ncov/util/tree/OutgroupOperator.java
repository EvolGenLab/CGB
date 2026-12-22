package egps.module.ncov.util.tree;

import java.awt.BasicStroke;
import java.util.InputMismatchException;
import java.util.Objects;

import org.apache.commons.lang3.tuple.Pair;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.gui.tree.DrawUtil;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.ncov.model.tree.TreeDrawUnit;
import egps.module.ncov.model.tree.TreeLayoutProperties;

/**
 * 我们在nwk格式的文件里面的进化树是有两个外群的，但是在CGB软件里面可视化的进化树是只有一个外群的。
 * 
 * 我们称前面一棵树为 rootFromNwkString 后面一棵树为 rootFromVisulize.
 * 没有外群的树成为  sarsCov2MRCA.
 *
 * @author yudalang
 */
public class OutgroupOperator {
	
	public static final String OUTGROUP_CLADE_STRING = "RaTG13|GX-P1E";
	
	/**
	 * Input root and get outgroup root! iF not root return null
	 * 
	 * 这里输入的值的 rootFromVisulize , 其它的目的没有必要
	 *
	 * @param rootFromVisulize
	 * @return
	 */
	public static GraphicsNode getOutgroupNode(GraphicsNode rootFromVisulize) {
		GraphicsNode outgroupNode = null;
		int childCount = rootFromVisulize.getChildCount();
		for (int i = 0; i < childCount; i++) {
			GraphicsNode childAt = (GraphicsNode) rootFromVisulize.getChildAt(i);
			boolean ifMeetOutgroupPrefix = childAt.isOutgroup();
			if (ifMeetOutgroupPrefix) {
				outgroupNode = childAt;
				break;
			}
		}
		return outgroupNode;
	}
	/**
	 * Input root and get outgroup root! iF not root return null
	 * 
	 * 这里输入的值的 rootFromVisulize , 其它的目的没有必要
	 * 如果输入的节点已经是个全局树的内节点，那么直接就返回结果
	 *
	 * @param rootFromVisulize
	 * @return
	 */
	public static GraphicsNode getInnerTreeRoot(GraphicsNode rootFromVisulize) {
		
		
		//rootFromVisulize
		GraphicsNode[] childrenArray = EvolNodeUtil.getChildrenArray(rootFromVisulize);
		
		boolean isAllChildrenIsNotOutgroup = true;
		for (GraphicsNode child : childrenArray) {
			if (child.isOutgroup()) {
				isAllChildrenIsNotOutgroup = false;
			}
		}
		if (isAllChildrenIsNotOutgroup) {
			return rootFromVisulize;
		}
		
		
		GraphicsNode outgroupNode = null;
		for (GraphicsNode child : childrenArray) {
			boolean ifMeetOutgroupPrefix = child.isOutgroup();
			if (!ifMeetOutgroupPrefix) {
				outgroupNode = child;
				break;
			}
		}
		return outgroupNode;
	}

	/**
	 * 通过传入叶子节点的名字，判断改叶子节点是不是外群。
	 * 
	 * @param name
	 * @return
	 */
	public static boolean ifMeetOutgroupPrefix(String name) {
		if (name == null || name.length() < 8) {
			return false;
		}
		String outgroupNamePrefix = TreeLayoutProperties.OUTGROUP_NAME_PREFIX;

		String substring = name.substring(0, outgroupNamePrefix.length());
		return Objects.equals(substring, outgroupNamePrefix);
	}
	
	/**
	 * 
	 * 注意：不要传入 rootFromVisulize
	 * 这里传入的根是 rootFromNwkString
	 * 
	 * @title removeOutgroupBranchIfNeeded
	 * @createdDate 2021-02-28 10:02
	 * @lastModifiedDate 2021-02-28 10:02
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param rootFromNwkString
	 * @return 
	 * @return GraphicsNode
	 */
	@SuppressWarnings("unchecked")
	public static <T extends Node4BasicNCov19> T getSARSCov2MRCA(T rootFromNwkString) {
		// 如果已经传入一个内节点，那么就应该直接返回
		
//		System.out.println("Debug, input node date: " + rootFromNwkString.getLocalDate() + "\t" + rootFromNwkString.getCGBID());
		if (rootFromNwkString.getLocalDate() != null) {
			return rootFromNwkString;
		}

		EvolNode firstChild = rootFromNwkString.getFirstChild();
		EvolNode lastChild = rootFromNwkString.getLastChild();

		boolean whetherFirstChildHasOutgroup = false;
		// Judge if first child of root has two children, and two children is outgroup.
		EvolNode candidateOutgroup = firstChild.getFirstChild();
		if (candidateOutgroup != null && ifMeetOutgroupPrefix(candidateOutgroup.getName())) {
//			System.out.println("Debug, input node date: " + candidateOutgroup + "\t" + ((Node4BasicNCov19) candidateOutgroup).getCGBID());
			
			if (firstChild.getLastChild() != null && ifMeetOutgroupPrefix(firstChild.getLastChild().getName())) {
//				System.out.println("Debug, input node date: " + firstChild.getLastChild() + "\t" + ((Node4BasicNCov19) firstChild.getLastChild()).getCGBID());
				
				whetherFirstChildHasOutgroup = true;
			} else {
				String s = "The root node should only have two children, and one of them has two outgroups!";
				throw new IllegalArgumentException(s);
			}
		}
		
		if (whetherFirstChildHasOutgroup) {
			return (T) lastChild;
		} else {
			return (T) firstChild;
		}
	}
	
	/**
	 * 注意：不要传入 rootFromVisulize
	 * 这里传入的根是 rootFromNwkString
	 * 
	 * @param <T>
	 * @param rootFromNwkString
	 * @return
	 */
	public static <T extends Node4BasicNCov19> T removeOutgroupBranchIfNeeded(T rootFromNwkString) {
		T sarsCov2MRCA = getSARSCov2MRCA(rootFromNwkString);
		// 一定要有这一步才行
		sarsCov2MRCA.removeAllParent();
		return sarsCov2MRCA;
	}
	
	/**
	 * 本方法的目的是传入 rootFromNwkString 或者 sarsCov2MRCA 。
	 * 传出 sarsCov2MRCA 和 outgroupClade 名称。
	 * 
	 * <pre>
	 * 如果传入的 root :
	 * 1. 包含外群信息
	 *     1.1 正确地包含外群
	 *                       |----- outgroup1
	 *               |-------|
	 *               |       |---- outgroup2
	 *            ---|
	 *               |------ 内群 MRCA
	 *               
	 *      2.2 外群信息有问题
	 *          有以下的一些常见情况：
	 *          1) outgroup1 和 outgroup2不是sibling的关系，还是隔了一袋
	 *          2） outgroup不是以 "Outgroup_" 作为前缀
	 *          3）顶上的根节点不是两个分叉，这个应该是最典型的，因为外群或者方法选择不当会导致这样的现象。
	 * 
	 * 2. 不包含外群信息
	 *    直接传入的就是内节点，这样时候还是人工生成我们定值的外节点吧。
	 *    RaTG13|GX-P1E
	 *    
	 *    不满足1.1即为不包含外群信息
	 * 
	 * </pre>
	 * 
	 * @param node
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public static <T extends Node4BasicNCov19> Pair<T, String> initializeOutgroupInformation(T node) {
		T sarsCov2MRCA = null;
		String outgroupCladeName = null;
		int childCount = node.getChildCount();

		T outgroupClade = null;
		if (childCount == 2) {
			T firstChild = (T) node.getFirstChild();
			T lastChild = (T) node.getLastChild();

			boolean firstChildIsOutgroup = false, lastChildIsOutgroup = false;

			if (firstChild.getChildCount() > 0) {
				if (OutgroupOperator.ifMeetOutgroupPrefix(firstChild.getFirstChild().getName())) {
					if (OutgroupOperator.ifMeetOutgroupPrefix(firstChild.getLastChild().getName())) {
						firstChildIsOutgroup = true;
					}
				}
			}

			if (lastChild.getChildCount() > 0) {
				if (OutgroupOperator.ifMeetOutgroupPrefix(lastChild.getFirstChild().getName())) {
					if (OutgroupOperator.ifMeetOutgroupPrefix(lastChild.getLastChild().getName())) {
						lastChildIsOutgroup = true;
					}
				}
			}

			if (firstChildIsOutgroup) {
				if (lastChildIsOutgroup) {
					// Error
					// 两个都True就error了
					throw new InputMismatchException("Sorry, two subclades are detected as outgroup, please check your format.");
				} else {
					outgroupClade = firstChild;
					lastChild.removeAllParent();
					sarsCov2MRCA = lastChild;
				}
			} else {
				if (lastChildIsOutgroup) {
					outgroupClade = lastChild;
					firstChild.removeAllParent();
					sarsCov2MRCA = firstChild;
				} else {
					// 两个都False也Error
					System.err.println("Warning; we can not detect the outgroup, so we consider the root is already the root exclude outgroup.");
					sarsCov2MRCA = node;
				}
			}

		}

		if (outgroupClade == null) {
			outgroupCladeName = OUTGROUP_CLADE_STRING;
			sarsCov2MRCA = node;
		}else {
			outgroupCladeName = outgroupClade.getChildAt(0).getName() + "|" + outgroupClade.getChildAt(1).getName();
		}
		return Pair.of(sarsCov2MRCA, outgroupCladeName);
	}
	
	
	private static GraphicsNode addTheOutgroup(GraphicsNode sarsCov2MRCA, String name) {

		double maxLengthOfRoot2Leaf = TreePropertyCalculator.getMaxLengthOfRoot2LeafNoOutgroup(sarsCov2MRCA).first;
		
		if (maxLengthOfRoot2Leaf <= 0) {
			System.err.println("Warnings: the maxLengthOfRoot2Leaf is <= 0 . So we calculate again. " + OutgroupOperator.class.getName()) ;
		}
		
		double extLen = TreeLayoutProperties.MAIN_VIRUS_ROOT_PERCENTIGE * maxLengthOfRoot2Leaf;
		sarsCov2MRCA.setRealBranchLength(extLen);

		BasicStroke bStroke = DrawUtil.getLineStroke(1);
		sarsCov2MRCA.getDrawUnit().setbStroke(bStroke);

		GraphicsNode outgroup = new GraphicsNode(name);
		outgroup.setRealBranchLength(maxLengthOfRoot2Leaf + extLen);
		TreeDrawUnit horiLine = outgroup.getDrawUnit();
		horiLine.setbStroke(bStroke);
		outgroup.setIsOutgroup(true);

		GraphicsNode newRoot = new GraphicsNode();

		newRoot.addChild(outgroup);
		newRoot.addChild(sarsCov2MRCA);

		return newRoot;
	}
	
	/**
	 * 传入的节点是 sarsCov2MRCA 或者 rootFromVisulize
	 *
	 * @param targetOperation: 是否要增加外群
	 * @param root: 传出的是 root4visulize
	 */
	public static GraphicsNode dealWithOutgroup(boolean targetOperation, String outgroupProperty,
			GraphicsNode root) {

		GraphicsNode ret = root;
		int childCount = root.getChildCount();

		if (targetOperation) {
			// 增加外群
			if (childCount == 2) {
				GraphicsNode firstChild = (GraphicsNode) root.getFirstChild();
				GraphicsNode lastChild = (GraphicsNode) root.getLastChild();
				if (firstChild.isOutgroup() || lastChild.isOutgroup()) {
					// 这种情况下说明已经加过外群了
				} else {
					ret = addTheOutgroup(root, outgroupProperty);
				}
			} else {
				// 传入的节点有可能不是 sarsCov2MRCA
				ret = addTheOutgroup(root, outgroupProperty);
			}
		} else {
			// 去掉 外群
			if (childCount == 2) {
				GraphicsNode firstChild = (GraphicsNode) root.getFirstChild();
				GraphicsNode lastChild = (GraphicsNode) root.getLastChild();
				if (firstChild.isOutgroup()) {
					lastChild.removeAllParent();
					ret = lastChild;
				} else if (lastChild.isOutgroup()) {
					firstChild.removeAllParent();
					ret = firstChild;
				} else {
					// 原来本来就是没有外群的。
				}
			}
		}

		return ret;

	}
	

	/**
	 * 传入一个 sarsCov2MRCA ，然后变成 rootFromNwkString
	 * @param <T>
	 * @param sarsCov2MRCA
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public static <T extends Node4BasicNCov19> T addOutGroupBranch4sarsCovMRCA2getRoot4nwkString(T sarsCov2MRCA) {

		GraphicsNode ratg13 = new GraphicsNode("Outgroup_RaTG13");
		ratg13.setAccessionNumber("Outgroup_RaTG13");
		GraphicsNode gxp1e = new GraphicsNode("Outgroup_GX-P1E");
		gxp1e.setAccessionNumber("Outgroup_GX-P1E");
		GraphicsNode outgroupParent = new GraphicsNode();

		outgroupParent.addChild(ratg13);
		outgroupParent.addChild(gxp1e);

		GraphicsNode ret = new GraphicsNode();

		ret.addChild(sarsCov2MRCA);
		ret.addChild(outgroupParent);

		return (T) ret;
	}
	/**
	 * 传入一个 sarsCov2MRCA ，然后变成 rootFromNwkString
	 * @param <T>
	 * @param sarsCov2MRCA
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public static <T extends Node4BasicNCov19> T addOutGroupBranch4sarsCovMRCA2getRoot4visulize(T sarsCov2MRCA) {
		
		GraphicsNode outgroupParent = new GraphicsNode();
		outgroupParent.setIsOutgroup(true);
		outgroupParent.setAccessionNumber(OUTGROUP_CLADE_STRING);
		outgroupParent.setName(OUTGROUP_CLADE_STRING);
		
		GraphicsNode ret = new GraphicsNode();
		// 这个操作不需要
		//ret.setIsOutgroup(true);
		
		ret.addChild(outgroupParent);
		ret.addChild(sarsCov2MRCA);
		
		return (T) ret;
	}
}
