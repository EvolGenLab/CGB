package egps.module.ncov.model.structure;

import java.util.List;

import egps.module.evoltree.mutation.IMutation;
import egps.module.parsimonytree.StateAfterMutation;

@FunctionalInterface
public interface FinalNodeStatesConsumer {
	
	/**
	 * yudalang: 20221018
	 * 
	 * 这是一个功能性的接口，主要用于WholeGenomeRecover*这个类。它的存在可以使得用户只要编写当前节点node针对cumulatedMutations和states的处理方案即可。
	 * 其它遍历的细节都交之前写的处理程序。
	 * 
	 * 注意: 不能更改这里传入的cumulatedMutations和states两个变量。如果改掉的话，会出现意料不到的后果。
	 * 
	 * 举个具体的例子: 如果将states这个变量改掉，那么它是要被传入到下一个节点作为一个初始变量使用的。如果被更改，那么就会出现问题。
	 * 
	 * @param node
	 * @param cumulatedMutations
	 * @param states
	 */
	void accept(Node4BasicNCov19 node, List<IMutation> cumulatedMutations,List<StateAfterMutation> states);

}
