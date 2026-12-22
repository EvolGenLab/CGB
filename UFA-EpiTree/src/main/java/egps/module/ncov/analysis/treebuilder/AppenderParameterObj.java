package egps.module.ncov.analysis.treebuilder;

import java.util.List;

import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 等后面的参数再增加的时候就要运用这个类了
 * @author yudalang
 *
 */
public class AppenderParameterObj {

	Node4AppendTree queryNode;
	
	List<IMutation4Rec> refGenome2queryListOfMutations;
	
	RecordOfMinMismatchPair bestTracingResult;

	List<StateAfterMutation> refGenome2queryListOfStateAfterMutations;

	int numberOfAmbiguousNucleotides;

}
