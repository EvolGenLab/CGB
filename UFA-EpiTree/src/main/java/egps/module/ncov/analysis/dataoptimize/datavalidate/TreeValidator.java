package egps.module.ncov.analysis.dataoptimize.datavalidate;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.List;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.analysis.treebuilder.TreeAppenderHelper;
import egps.module.ncov.model.mutation.StateAfterMutationOperator;
import egps.module.ncov.model.mutation.StatesDissector;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.valuable.CGBNodeUtil;

/**
 * 这个类主要是在加功能之后进行debug所用。检查一些必要的设置有没有问题。
 * 
 * @author yudalang,zjw,yjn
 *
 */
public class TreeValidator {

	private static Logger log = Logger.getLogger(TreeValidator.class.getName());

	public static void validate(Node4BasicNCov19 root) {
		Node4BasicNCov19 sarsCov2MRCA = OutgroupOperator.getSARSCov2MRCA(root);
		// yjn:先初始化一下CGBID，不然输出的如果是新生节点都找不到是谁
		IOEncapsulator.initializeCGBIDs(root);

		// 1. 日期为空的判断
		EvolNodeUtil.iterateByLevelTraverse(sarsCov2MRCA, node -> {

			if (node.getLocalDate() == null) {
				StringBuilder sBuilder = new StringBuilder();
				sBuilder.append("This is the node: ").append(node.getCGBID()).append("\t");
				sBuilder.append(node.getAccessionNumber());
				sBuilder.append("\n");
				String s = "Sorry some node after polishment, date is missing. If contains out group, it will have error!";
				sBuilder.append(s);
				InputMismatchException inputMismatchException = new InputMismatchException(sBuilder.toString());
				throw inputMismatchException;
			}
		});

		// 2.  查验是否存在有两个parent的节点
		EvolNodeUtil.iterateByLevelTraverse(root, node -> {
			if(node.getParentCount() > 1) {
				StringBuilder sBuilder = new StringBuilder();
				sBuilder.append(node.getCGBID()).append(" has two parents!!");
				throw new RuntimeException(sBuilder.toString());
			}
		});
		
		
		// 3. 一叉树的判断
		itreate2handle(root);
		EvolNodeUtil.iterateByLevelTraverse(root, node -> {

			int childCount = node.getChildCount();

			if (childCount == 1) {
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add("one child node generated! after handle()").add(node.getCGBID());
				System.err.println(sJoiner.toString());
				log.log(Level.INFO, sJoiner.toString());
			}
		});

	}

	/**
	 * <pre>
	 * 检查是否存在平行无突变路径。
	 * 
	 * 注意:
	 * 这个valide只能在运行完RoutainPolish_MergeParallelNoMutPathAndRearrangeTopology后调用。
	 * 因为嫁接、mergeScattered等等其他polish是会产生平行无突变路径的。现在在polish内部都没处理。
	 * </pre>
	 *  
	 * @title validateParallelNoMutPath
	 * @createdDate 2023-11-25 16:06
	 * @lastModifiedDate 2023-11-25 16:06
	 * @author yjn
	 * @since 1.7
	 *   
	 * @param root
	 * @return void
	 */
	public static void validateParallelNoMutPath(Node4BasicNCov19 root) {
		// 平行无突变路径的判定
		Node4BasicNCov19 mrca = OutgroupOperator.getSARSCov2MRCA(root);
		EvolNodeUtil.recursiveIterateTreeIF(mrca, node -> {
			List<Node4BasicNCov19> noMutInternalChildren = TreeAppenderHelper.checkNoMutInternalChild(node);

			if (noMutInternalChildren.size() > 1) {
				StringJoiner sJoiner = new StringJoiner("\t");
				sJoiner.add("Validator: Exiest parallel no mut path in the tree!").add(node.getCGBID());
				System.err.println(sJoiner.toString());
				log.log(Level.INFO, sJoiner.toString());
			}
		});
	}

	private static void itreate2handle(Node4BasicNCov19 node) {
		int childCount = node.getChildCount();

		if (childCount == 1) {
			Node4BasicNCov19 parent = EvolNodeUtil.getParent(node).get();
			parent.removeChild(node);
			Node4BasicNCov19 child = (Node4BasicNCov19) node.getChildAt(0);
			node.removeChild(child);
			child.getMutations().addAll(0, node.getMutations());
			
			parent.addChild(child);

			List<IMutation4Rec> parentCumMuts = CGBNodeUtil.getCumulativeMuts(parent);
			WholeGenomeRecover0304 wholeGenomeRecover = new WholeGenomeRecover0304();
			StatesDissector statesDissector = new StatesDissector();
			try {
				List<StateAfterMutation> parentStates = wholeGenomeRecover.processAllMutation(parentCumMuts);
				List<StateAfterMutation> childStates = wholeGenomeRecover.processMutationList(child.getMutations(),
						parentStates);
				List<IMutation4Rec> muts = statesDissector.inferMutationsOfTwoListsOfStateAfterMutationsStrictly(
						parentStates, childStates, wholeGenomeRecover.getRefGenomeSequence());
				child.setMutations(muts);
			} catch (ParseException e) {

				e.printStackTrace();
			}			
			
			node = child;

			StringJoiner sJoiner = new StringJoiner("\t");
			sJoiner.add("one child node generated! in itreate2handle()").add(node.getCGBID());
			sJoiner.add("The node become").add(((Node4BasicNCov19) child).getCGBID());
			System.err.println(sJoiner.toString());
			log.log(Level.INFO, sJoiner.toString());

		}

		//childCount = node.getChildCount();
		List<Node4BasicNCov19> childrenList = EvolNodeUtil.getChildren(node);
		childCount = childrenList.size();
		if (childCount > 1) {
			for(Node4BasicNCov19 child : childrenList) {
				itreate2handle(child);
			}
		}else if (childCount == 1) {
			itreate2handle(node);
		}

	}

}
