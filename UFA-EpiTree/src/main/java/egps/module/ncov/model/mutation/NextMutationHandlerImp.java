package egps.module.ncov.model.mutation;

import java.text.ParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.tuple.Triple;

import egps.common.model.EvolutionaryProperties;
import egps.module.evoltree.mutation.IMutation;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 20221016我们重新写了解析的代码
 * 
 * @author yudalang
 *
 */
public class NextMutationHandlerImp {

	public Triple<MutationHandler, MutationHandler, MutationHandler> getMutationHandler(
			WholeGenomeRecover0304 recover) {

		return Triple.of(new DeletionHandler221016(recover), new InsertionHandler221016(recover),
				new SNPHandler221016(recover));
	}
}

class DeletionHandler221016 extends MutationHandler {

	public DeletionHandler221016(WholeGenomeRecover0304 recover) {
		super(recover);
	}

	@Override
	public void processMutation(IMutation mutation, List<StateAfterMutation> states) throws ParseException {
		String ancestralState = mutation.getAncestralState();
		int lengthOfAncestralState = ancestralState.length();

		int g1 = 0;
		int g2 = mutation.getPosition();

		while (g1 < lengthOfAncestralState) {
			Optional<StateAfterMutation> currState = isMutationOnTheListOfSateAfterMutation(g2, states);
			StateAfterMutation novelState = null;
			if (currState.isPresent()) {
				novelState = currState.get();
				String stringOfOneStateAfterMutation = novelState.getStringOfOneStateAfterMutation();

				int length = stringOfOneStateAfterMutation.length();
				for (int i = 0; i < length; i++) {
					if (stringOfOneStateAfterMutation.charAt(i) != ancestralState.charAt(g1 + i)) {
						mutationAncestralStateNotMatchCurrentStateError(mutation, g1, g2, novelState);
					}
				}
				g1 += length;
				// 插入状态无论时什么都直接赋值为""
				novelState.setInsertionState("");
			} else {
				novelState = getStateSameAsReferenceGenome(g2).clone();
				if (novelState.getInsutePlaceState() != ancestralState.charAt(g1)) {
					mutationAncestralStateNotMatchCurrentStateError(mutation, g1, g2, novelState);
				}
				states.add(novelState);
				g1++;
			}
			g2++;

			novelState.setInsutePlaceState(EvolutionaryProperties.GAP_CHAR);

		}

	}

}

class InsertionHandler221016 extends MutationHandler {

	public InsertionHandler221016(WholeGenomeRecover0304 recover) {
		super(recover);
	}

	@Override
	public void processMutation(IMutation mutation, List<StateAfterMutation> states) throws ParseException {
		int g2 = mutation.getPosition();
		int lastPositionInsertLength = mutation.getLastPositionInsertLength();
		String derivedState = mutation.getDerivedState();
		int occupiedPosition = derivedState.length() - lastPositionInsertLength;

		int g1 = 0;
		StateAfterMutation novelState = null;
		while (g1 < occupiedPosition) {
			Optional<StateAfterMutation> currState = isMutationOnTheListOfSateAfterMutation(g2, states);

			if (currState.isPresent()) {
				novelState = currState.get();
				if (novelState.getInsutePlaceState() != EvolutionaryProperties.GAP_CHAR) {
					thowInsertionError(mutation, g2, g1, novelState);
				}
				novelState.setInsutePlaceState(derivedState.charAt(g1));
				g1++;
				g2++;
			} else {
				thowInsertionError(mutation, g2, g1, null);
			}

			if (g1 < occupiedPosition && detectIfStateCanBeRemove(novelState)) {
				states.remove(novelState);
			}
		}

		if (lastPositionInsertLength > 0) {
			novelState.setInsertionState(derivedState.substring(g1));
		}else {
			// 因为之前的判定条件是 if (g1 < occupiedPosition && detectIfStateCanBeRemove(novelState))
			// 所以在处理最后一个位点的时候如果没有插入，那里是不会执行“可删除操作的”
			// 所以在这里我们需要来处理一下
			if (detectIfStateCanBeRemove(novelState)) {
				states.remove(novelState);
			}
		}
	}

	public void thowInsertionError(IMutation mutation, int g2, int g1, StateAfterMutation currState)
			throws ParseException {
		// yudalang: while this is rare happens, so I use + to concatenate strings
		StringBuilder sBuilder = new StringBuilder();
		sBuilder.append("When parse mutation:").append(mutation.getFullInformation()).append("\tfor current state is ")
				.append(currState);
		sBuilder.append("\tfor current state is ").append(g2).append("\t").append(g1);
		throw new ParseException(sBuilder.toString(), g2 + g1);
	}

}

class SNPHandler221016 extends MutationHandler {

	public SNPHandler221016(WholeGenomeRecover0304 recover) {
		super(recover);
	}

	@Override
	public void processMutation(IMutation mutation, List<StateAfterMutation> states) throws ParseException {
		int g2 = mutation.getPosition();

		Optional<StateAfterMutation> currState = isMutationOnTheListOfSateAfterMutation(g2, states);

		StateAfterMutation novelState = null;
		if (currState.isPresent()) {
			novelState = currState.get();
		} else {
			novelState = getStateSameAsReferenceGenome(g2).clone();
			states.add(novelState);
		}

		if (Objects.equals(novelState.getStringOfOneStateAfterMutation(), mutation.getAncestralState())) {
			String derivedState = mutation.getDerivedState();
			novelState.setInsutePlaceState(derivedState.charAt(0));
			if (derivedState.length() > 1) {
				novelState.setInsertionState(derivedState.substring(1));
			} else {
				novelState.setInsertionState("");
			}
		} else {
			mutationAncestralStateNotMatchCurrentStateError(mutation, 0, g2, novelState);
		}

		if (detectIfStateCanBeRemove(novelState)) {
			states.remove(novelState);
		}
	}

}