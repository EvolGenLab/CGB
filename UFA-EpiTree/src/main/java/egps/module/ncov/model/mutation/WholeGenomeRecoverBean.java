package egps.module.ncov.model.mutation;

import java.util.List;

import egps.module.evoltree.mutation.IMutation;
import egps.module.parsimonytree.StateAfterMutation;

public class WholeGenomeRecoverBean {
	
	private final String refGenome;
	
	/**
	 * 相对于参考基因组来说Root的状态，如果元素为0就是两者都一样。
	 */
	private final List<StateAfterMutation> rootStateAfterMutationsAccording2refGenome;
	
	private final List<IMutation> refGenome2rootMutations;

	
	
	public WholeGenomeRecoverBean(String refGenome, 
			List<StateAfterMutation> rootStateAfterMutationsAccording2refGenome,
			List<IMutation> refGenome2rootMutations) {
		this.refGenome = refGenome;
		this.rootStateAfterMutationsAccording2refGenome = rootStateAfterMutationsAccording2refGenome;
		this.refGenome2rootMutations = refGenome2rootMutations;
	}

	/**
	 * @return the {@link #refGenome2rootMutations}
	 */
	public List<IMutation> getRefGenome2rootMutations() {
		return refGenome2rootMutations;
	}

	public String getRefGenome() {
		return refGenome;
	}
	
	public List<StateAfterMutation> getRootStateAfterMutationsAccording2refGenome() {
		return rootStateAfterMutationsAccording2refGenome;
	}

}
