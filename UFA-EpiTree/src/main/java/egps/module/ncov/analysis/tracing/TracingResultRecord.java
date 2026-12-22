package egps.module.ncov.analysis.tracing;

import java.util.ArrayList;
import java.util.List;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.Node4BasicNCov19;

/**
 * 
 *一个有着更多属性的Tracing结果的record。也是CGB1.0在使用一个Tracing结果record类。
 *  
 * @title TracingResultRecord
 * @createdDate 
 * @lastModifiedDate 2023-03-29 20:22
 * @author
 * @since 1.7
 *
 */
public class TracingResultRecord extends SimpleTracingResultRecord{	
	
	List<IMutation4Rec> target2queryMutations = new ArrayList<>();
	
	/** 临时的变量，可以后续赋值为空*/
	Node4BasicNCov19 nodeInTree;
	/**
	 * 赋值为空时可以，对这个变量进行赋值
	 */
	private CGBID targetNodeID;
	
	public int dateDiffCandidateMinusAdjustQuery;
	
	@Override
	public String toString() {
		return query + " | " + target + " | " + mismatch + " | " + getMutation();
	}
	
	
	/**
	 * @return the mutation
	 */
	public String getMutation() {
		return target2queryMutations.toString();
	}
	/**
	 * @return the nodeInTree
	 */
	public Node4BasicNCov19 getNodeInTree() {
		return nodeInTree;
	}
	/**
	 * @param nodeInTree the nodeInTree to set
	 */
	public void setNodeInTree(Node4BasicNCov19 nodeInTree) {
		this.nodeInTree = nodeInTree;
	}
	
	public CGBID getTargetNodeID() {
		return this.targetNodeID;
	}
	
	public void setTargetNodeID(CGBID targetNodeID) {
		this.targetNodeID = targetNodeID;
	}
	public List<IMutation4Rec> getTarget2queryMutations() {
		return target2queryMutations;
	}
	
}
