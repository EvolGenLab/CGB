package genBrowser2.model.minimalism;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;

import genBrowser2.sample.SampleNode;

public class OperationUtil {

	private static Logger log = Logger.getLogger(OperationUtil.class.getName());

	/**
	 * 快速对树进行操作
	 * 
	 * @param node
	 * @param comsumer
	 */
	public static void fastIterateTree(MinimalismNode node, Consumer<MinimalismNode> comsumer) {

		comsumer.accept(node);

		MinimalismNode[] children = node.children;
		if (children != null) {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {
				fastIterateTree(children[i], comsumer);
			}
		}
	}
	public static void fastIterateTreeWithCollapse(MinimalismNode node, BiConsumer<MinimalismNode, Boolean> comsumer) {

		MinimalismNode[] children = node.children;
		boolean isLeaf = (children == null) || node.isCollapsed;

		comsumer.accept(node, isLeaf);

		if (!isLeaf) {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {
				fastIterateTreeWithCollapse(children[i], comsumer);
			}
		}
	}
	/**
	 * 
	 * @param node
	 * @param func: 这里的函数返回true之后才会继续遍历。
	 */
	public static void fastIterateTreeWithReturnValue(MinimalismNode node, Function<MinimalismNode, Boolean> func) {
		
		MinimalismNode[] children = node.children;
		
		Boolean apply = func.apply(node);
		
		if (apply && children != null) {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {
				fastIterateTreeWithReturnValue(children[i], func);
			}
		}
	}

//	public static int getLeafNumber(MinimalismNode root) {
//		MutableInt totalSize = new MutableInt();
//
//		OperationUtil.fastIterateTree(root, node -> {
//			if (node.children == null) {
//				totalSize.increment();
//			}
//		});
//
//		return totalSize.intValue();
//	}

	public static SampleNode convertNode(MinimalismNode node,
			Function<MinimalismNode, SampleNode> generateNewRootFunc) {

		SampleNode ret = generateNewRootFunc.apply(node);

		MinimalismNode[] children = node.children;
		if (children != null) {
			int childCount = children.length;
			for (int i = 0; i < childCount; i++) {
				SampleNode convertNode = convertNode(children[i], generateNewRootFunc);
				ret.addChild(convertNode);
			}
		}
		return ret;
	}

	public static void initializeSize(MinimalismNode root) {
		MinimalismNode[] children = root.children;

		if (children != null) {
			for (MinimalismNode minimalismNode : children) {
				initializeSize(minimalismNode);
			}
		}

		if (children == null) {
			root.nodeSize = 1;
		} else {
			int size = 0;
			for (MinimalismNode minimalismNode : children) {
				size += minimalismNode.nodeSize;
			}
			root.nodeSize = size;
		}

	}

}
