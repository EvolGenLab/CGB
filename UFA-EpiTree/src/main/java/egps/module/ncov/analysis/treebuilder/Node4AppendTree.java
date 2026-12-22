package egps.module.ncov.analysis.treebuilder;

import java.util.ArrayList;
import java.util.List;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.model.mutation.NodeMutationOperator;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;

public class Node4AppendTree extends GraphicsNode {

	private List<IMutation4Rec> cumulatedMutations;

	private List<StateAfterMutation> listOfStateAfterMutations;

	public Node4AppendTree() {
		this.mutations = new ArrayList<>();
		this.cumulatedMutations = new ArrayList<>();
	}

	public void setCumulatedMutations(List<IMutation4Rec> cumulatedMutations) {
		this.cumulatedMutations = cumulatedMutations;
	}

	/**
	 * 
	 * 有保护的获取累积突变，即如果之前没有初始化过，那么会现算累积突变。 save参数用于控制现算的这个累积突变列表要不要存在节点里。
	 * 
	 * @title getCumulatedMutationsWithProtection
	 * @createdDate 2025-04-22 10:37
	 * @lastModifiedDate 2025-04-22 10:37
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param save
	 * @return
	 * @return List<IMutation4Rec>
	 */
	public List<IMutation4Rec> getCumulatedMutationsWithProtection(boolean save) {
		if (cumulatedMutations == null) {
			List<IMutation4Rec> accumulatedMuts = NodeMutationOperator.getAllMutationsFromRoot((Node4BasicNCov19) this);
			if (save) {
				cumulatedMutations = accumulatedMuts;
			}
			return accumulatedMuts;
		} else {
			return cumulatedMutations;
		}

	}

	/**
	 * 
	 * 直接获取累积突变，如果之前没有赋值过累积突变，那么会返回null
	 * 
	 * @title getCumulatedMutations
	 * @createdDate 2025-04-22 10:38
	 * @lastModifiedDate 2025-04-22 10:38
	 * @author yjn
	 * @since 1.7
	 * 
	 * @return
	 * @return List<IMutation4Rec>
	 */
	public List<IMutation4Rec> getCumulatedMutations() {
		return cumulatedMutations;

	}

	public void setListOfStateAfterMutations(List<StateAfterMutation> listOfStateAfterMutations) {
		this.listOfStateAfterMutations = listOfStateAfterMutations;
	}

	public List<StateAfterMutation> getListOfStateAfterMutations() {
		return listOfStateAfterMutations;
	}

	@Override
	public String toString() {
		return getCGBID() + "\t" + getID();
	}

}
