package egps.module.ncov.calculator.lineagetype;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.MutationOperator;

/**
 * 谱系分类层对象，每个谱系分类体系可能对应多层</br>
 * 属性：</br>
 * 每层涉及的突变List<mutation></br>
 * 每种type的名称和其对应的状态Map<String,List<MutationState>></br>
 * 
 * @author yjn
 *
 */
public class LineageClassifyLayer {
	List<IMutation> mutations = new ArrayList<>();// 该分类层涉及的突变类型
	int layerIndex;// 目前的层数
	HashMap<String, List<MutationState>> typeName2MutationStateMap = new HashMap<>();// 类型名对应状态
	HashMap<String, List<IMutation>> type2NeedMutation = new HashMap<>();// 类型名对应需要发生的突变

	LineageClassifyLayer(String lineageLayer) {
		String[] array = lineageLayer.split(" ");
		layerIndex = Integer.parseInt(array[0]);
		String mutation = array[1];// 涉及的突变的字符串
		String[] mutationArray = mutation.split(",");// 分隔成突变
		for (int i = 0; i < mutationArray.length; i++) {
			mutations.add(MutationOperator.parseMutation(mutationArray[i], true));

		}
		ArrayList<MutationState>[] states = new ArrayList[array.length];// 该type的状态
		ArrayList<IMutation>[] needMutation = new ArrayList[array.length];// 该type需要进行的突变
		for (int i = 2; i < array.length; i++) {
			String[] stateArray = array[i + 1].split(",");
			states[i] = new ArrayList<MutationState>();
			needMutation[i] = new ArrayList<>();
			for (int j = 0; j < stateArray.length; j++) {
				MutationState state = new MutationState(stateArray[j]);
				states[i].add(state);
				if (mutations.get(j).getDerivedState().equals(state.getState())) {// 状态和突变后一致则需要发生这种突变（#状态的数量和涉及的突变的数量是一致的#）
					needMutation[i].add(mutations.get(j));
				}
			}

			typeName2MutationStateMap.put(array[i], states[i]);
			type2NeedMutation.put(array[i], needMutation[i]);
			// System.out.println(needMutation);
			i++;
//			states.clear();
//			needMutation.clear();
		}
	}

	/**
	 * 返回这层分类涉及到的突变
	 * 
	 * @return
	 */
	public List<IMutation> getMutations() {
		return mutations;
	}

	public HashMap<String, List<MutationState>> getTypeName2MutationStateMap() {
		return typeName2MutationStateMap;
	}

	/**
	 * 通过每行信息的前面涉及的突变和每种类型最后的状态判断这种类型需要经过哪几个突变 返回类型名和对应产生这种类型需要发生的
	 * 突变，如果是原始型不需发生突变则List<Mutation>为空
	 * 
	 * @return
	 */
	public HashMap<String, List<IMutation>> getType2NeedMutation() {

		return type2NeedMutation;

	}
}
