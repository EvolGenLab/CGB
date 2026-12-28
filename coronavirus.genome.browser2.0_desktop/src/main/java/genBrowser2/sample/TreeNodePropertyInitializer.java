package genBrowser2.sample;

import org.apache.commons.lang3.mutable.MutableInt;

import egps.module.ncov.model.structure.CGBID;
import genBrowser2.model.minimalism.MinimalismNode;
import genBrowser2.model.minimalism.OperationUtil;
import genBrowser2.server.ByteInformationDecoder;

public class TreeNodePropertyInitializer {
	
	DirectGridBasedTreeGenerater directGridBasedTreeGenerater;
	
	protected int rootDateIndex = 0;
	protected double longestDepth4time;
	protected double longestDepth4mutation;
	
	protected double reciprocalTotalLeavesOfGlobalTree = 0;
	protected int globalLeafIndex4Painting = 0;

	public TreeNodePropertyInitializer(DirectGridBasedTreeGenerater directGridBasedTreeGenerater) {
		super();
		this.directGridBasedTreeGenerater = directGridBasedTreeGenerater;
	}

	
	/**
	 * 这个方法是刚启动服务的时候会调用，传入的root一定要是全局树的root 我们会在启动服务的时候调用一次这个方法
	 * 
	 * @param root
	 */
	public void checkInitialization(MinimalismNode root) {
		
		initializeBranchLengthOfTime(root);
		
		// 初始化节点size
		OperationUtil.initializeSize(root);

		initializeCGBIDs(root);

	}
	
	private int initializeCGBIDs(MinimalismNode node) {
		CGBID cgbid = new CGBID();
		MinimalismNode[] children = node.children;
		if (children == null) {
			int leafIndex = directGridBasedTreeGenerater.byteInformationParser.getLeafIndex(node);
			cgbid.setFirstID(leafIndex);
			node.cgbid = cgbid;
			return leafIndex;
		} else {
			int firstMinChildID = Integer.MAX_VALUE;
			int secondMinChildID = Integer.MAX_VALUE;
			for (MinimalismNode child : children) {
				int childID = initializeCGBIDs(child);

				if (childID < firstMinChildID) {
					secondMinChildID = firstMinChildID;
					firstMinChildID = childID;
				} else if (childID < secondMinChildID) {
					secondMinChildID = childID;
				}
			}

			cgbid.setFirstID(firstMinChildID);
			cgbid.setSecondID(secondMinChildID);
			node.cgbid = cgbid;

			return firstMinChildID;
		}
	}
	

	/**
	 * This method should be called when the node mutations property is assigned.
	 * Error if this method is invoked simultaneous with {@link #checkInitialization(MinimalismNode)}
	 * @param root
	 */
	public void initializeBranchLengthOfMutation(MinimalismNode root) {
		obtainLongestDepth(root, 0.0);
		
		longestDepth4mutation = 1.0 / longestDepth4mutation;
		globalLeafIndex4Painting = 0;
		iterateTree2CalculateNodePosition4branchMutaiton(root, 0);
	}


	private void obtainLongestDepth(MinimalismNode node, double d) {
		MinimalismNode[] children = node.children;
		
		double cumulatedLineageDepth = d + node.getMutations().size();
		if (children == null) {
			if (cumulatedLineageDepth > longestDepth4mutation) {
				longestDepth4mutation = cumulatedLineageDepth;
			}
		}else {
			for (MinimalismNode minimalismNode : children) {
				obtainLongestDepth(minimalismNode, cumulatedLineageDepth);
			}
		}
		
	}


	protected void initializeBranchLengthOfTime(MinimalismNode root) {
		MutableInt totalSize = new MutableInt();

		ByteInformationDecoder byteInformationParser = directGridBasedTreeGenerater.byteInformationParser;
		
		byteInformationParser.getResult().fastIterateTree(node -> {
			if (node.children == null) {
				totalSize.increment();

				int dateIndexCurrentTo20191201 = byteInformationParser.getDateIndexCurrentTo20191201(node);
				if (dateIndexCurrentTo20191201 > longestDepth4time) {
					longestDepth4time = dateIndexCurrentTo20191201;
				}
			}
		});
		this.rootDateIndex = byteInformationParser.getDateIndexCurrentTo20191201(root);


		if (totalSize.intValue() < 2) {
			throw new IllegalArgumentException("The total size is less than 2, please check your interface file.");
		}
		longestDepth4time = 1.0 / longestDepth4time;
		reciprocalTotalLeavesOfGlobalTree = 1.0 / ( totalSize.intValue() - 1);
		iterateTree2CalculateNodePosition(root);
	}

	private double iterateTree2CalculateNodePosition(MinimalismNode node) {
		MinimalismNode[] children = node.children;

		int cumulativeLineageDepth = directGridBasedTreeGenerater.byteInformationParser.getDateIndexCurrentTo20191201(node) - rootDateIndex;

		double ret = 0;

		double xx = cumulativeLineageDepth * longestDepth4time;
		if (children == null) {
			double yy = globalLeafIndex4Painting * reciprocalTotalLeavesOfGlobalTree;
			ret = yy;
			node.setxPercentage4branchTime(xx);
			node.setyPercentage4branchTime(yy);
			globalLeafIndex4Painting++;

		} else {
			int length = children.length;
			double firstValue = 0, secondValue = 0;
			for (int i = 0; i < length; i++) {
				MinimalismNode child = children[i];
				double childRet = iterateTree2CalculateNodePosition(child);

				if (firstValue == 0) {
					firstValue = childRet;
				}
				secondValue = childRet;
			}
			if (length == 1) {
				ret = firstValue;
			} else {
				ret = 0.5 * (firstValue + secondValue);
			}

			double yy = ret;
			node.setxPercentage4branchTime(xx);
			node.setyPercentage4branchTime(yy);

		}

		return ret;
	}
	
	private double iterateTree2CalculateNodePosition4branchMutaiton(MinimalismNode node, int d) {
		MinimalismNode[] children = node.children;
		
		int cumulativeLineageDepth = d + node.getMutations().size();

		double ret = 0;

		double xx = cumulativeLineageDepth * longestDepth4mutation;
		if (children == null) {
			double yy = globalLeafIndex4Painting * reciprocalTotalLeavesOfGlobalTree;
			ret = yy;
			node.setxPercentage4branchMutation(xx);
			node.setyPercentage4branchMutation(yy);
			globalLeafIndex4Painting++;

		} else {
			int length = children.length;
			double firstValue = 0, secondValue = 0;
			for (int i = 0; i < length; i++) {
				MinimalismNode child = children[i];
				double childRet = iterateTree2CalculateNodePosition4branchMutaiton(child, cumulativeLineageDepth);

				if (firstValue == 0) {
					firstValue = childRet;
				}
				secondValue = childRet;
			}
			if (length == 1) {
				ret = firstValue;
			} else {
				ret = 0.5 * (firstValue + secondValue);
			}

			double yy = ret;
			node.setxPercentage4branchMutation(xx);
			node.setyPercentage4branchMutation(yy);

		}
		
//		System.out.printf("Node: %s x is %f y is %f.\n", node.cgbid.toString(), node.getxPercentage4branchMutation(), node.getyPercentage4branchMutation());

		return ret;
		
		
	}
}
