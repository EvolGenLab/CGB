package genBrowser2.model.minimalism;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.model.structure.CGBID;
import egps.module.parsimonytree.StateAfterMutation;

public class MinimalismNode {
	/**
	 * 可通过 children == null 来判断是否是叶子。
	 */
	public MinimalismNode[] children;
	public byte[] information;
	public byte[] indexOfEachField;

	private double xPercentage4branchTime = 0;
	private double yPercentage4branchTime = 0;
	
	private double xPercentage4branchMutation = 0;
	private double yPercentage4branchMutation = 0;

	public int nodeSize = 0;
	/**
	 * 初始值设置成1
	 */
	public int nodeSize4filterOperation = 1;
	public boolean sampledFlag = false;
	// 对于内节点有可能这个点是折叠的
	public boolean isCollapsed = false;

	/**
	 * 当涉及到过滤的时候我们需要先来一步过滤的操作，这时为了不频繁生成对象，我们选用了两个变量来处理这个问题
	 */
	private boolean validateNode = true;
	public boolean validateNode4next = true;
	public double validateXPercentage = 0;
	public double validateYPercentage = 0;

	public CGBID cgbid;
	private List<StateAfterMutation> states = Collections.emptyList();
	/**
	 * 初始值不应该为null
	 */
	private List<IMutation4Rec> mutations = Collections.emptyList();
	/**
	 * 初始值不应该为null
	 */
	private List<NtAndAAMutation> aaMutations = Collections.emptyList();
	/**
	 * 初始值不应该为null
	 */
	private List<IMutation> necleotideCumulatedMuts = Collections.emptyList();
	/**
	 * 初始值不应该为null
	 */
	private List<NtAndAAMutation> aaCumulatedMuts = Collections.emptyList();

	public List<StateAfterMutation> getStates() {
		return states;
	}

	public void setStates(List<StateAfterMutation> states) {
		if (states == null) {
			this.states = Collections.emptyList();
		} else {
			this.states = states;
		}
	}

	public List<IMutation4Rec> getMutations() {
		return mutations;
	}

	public void setMutations(List<IMutation4Rec> mutations) {
		if (mutations == null) {
			this.mutations = Collections.emptyList();
		} else {
			this.mutations = mutations;
		}
	}

	public List<NtAndAAMutation> getAaMutations() {
		return aaMutations;
	}

	public void setAaMutations(List<NtAndAAMutation> aaMutations) {
		if (aaMutations == null) {
			this.aaMutations = Collections.emptyList();
		} else {
			this.aaMutations = aaMutations;
		}
	}

	public List<IMutation> getNecleotideCumulatedMuts() {
		return necleotideCumulatedMuts;
	}

	public void setNecleotideCumulatedMuts(List<IMutation> necleotideCumulatedMuts) {
		if (necleotideCumulatedMuts == null) {
			this.necleotideCumulatedMuts = Collections.emptyList();
		} else {
			this.necleotideCumulatedMuts = necleotideCumulatedMuts;
		}
	}

	public List<NtAndAAMutation> getAaCumulatedMuts() {
		return aaCumulatedMuts;
	}

	public void setAaCumulatedMuts(List<NtAndAAMutation> aaCumulatedMuts) {
		if (aaCumulatedMuts == null) {
			this.aaCumulatedMuts = Collections.emptyList();
		} else {
			this.aaCumulatedMuts = aaCumulatedMuts;
		}

	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + Arrays.hashCode(information);
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		return false;
	}
	
	public void setValidateNode(boolean validateNode) {
		this.validateNode = validateNode;
	}
	
	public boolean isValidateNode() {
		return validateNode;
	}

	public double getxPercentage4branchTime() {
		return xPercentage4branchTime;
	}

	public void setxPercentage4branchTime(double xPercentage4branchTime) {
		this.xPercentage4branchTime = xPercentage4branchTime;
	}

	public double getyPercentage4branchTime() {
		return yPercentage4branchTime;
	}

	public void setyPercentage4branchTime(double yPercentage4branchTime) {
		this.yPercentage4branchTime = yPercentage4branchTime;
	}

	public double getxPercentage4branchMutation() {
		return xPercentage4branchMutation;
	}

	public void setxPercentage4branchMutation(double xPercentage4branchMutation) {
		this.xPercentage4branchMutation = xPercentage4branchMutation;
	}

	public double getyPercentage4branchMutation() {
		return yPercentage4branchMutation;
	}

	public void setyPercentage4branchMutation(double yPercentage4branchMutation) {
		this.yPercentage4branchMutation = yPercentage4branchMutation;
	}
	
	
}
