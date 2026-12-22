package egps.module.ncov.model.mutation;

import java.text.ParseException;
import java.util.List;
import java.util.Optional;

import egps.module.evoltree.mutation.IMutation;
import egps.module.parsimonytree.StateAfterMutation;

/**
 * 
 * 注意两种特殊情况: 1. GTT11283GTC 2. G25699GCCC, GCCC25699GNNNNNNNNN, N可以是任何序列。
 * 
 * @title SNPMutationHandler
 * @createdDate 2021-01-28 10:12
 * @lastModifiedDate 2021-01-28 10:12
 * @author yudalang
 * @since 1.7
 *
 */
public class SNPMutationHandler extends MutationHandler {


	public SNPMutationHandler(WholeGenomeRecover0304 recover) {
		super(recover);
	}

	@Override
	public void processMutation(IMutation mutation, List<StateAfterMutation> listOfStateAfterMutations)
			throws ParseException {


		Optional<StateAfterMutation> mutationOnTheListOfSateAfterMutation = isMutationOnTheListOfSateAfterMutation(
				mutation.getPosition(), listOfStateAfterMutations);

		String destination = mutation.getDerivedState();
		if (mutationOnTheListOfSateAfterMutation.isPresent()) {
			// 当前位置已经在列表中存在
			StateAfterMutation stateAfterMutation = mutationOnTheListOfSateAfterMutation.get();

			if (!stateAfterMutation.getStringOfOneStateAfterMutation().equals(mutation.getAncestralState())) {

				String msg = "Error happened: current StateAfterMutation's state is "
						+ stateAfterMutation.getStringOfOneStateAfterMutation()
						+ " .While new added Mutation's ancester state is " + mutation.getAncestralState() + "  Pos: "
						+ mutation.getPosition();

				throw new ParseException(msg, 0);
			}
			stateAfterMutation.setInsutePlaceState(destination.charAt(0));
			if (destination.length() > 1) {
				stateAfterMutation.setInsertionState(destination.substring(1));
			} else {
				stateAfterMutation.setInsertionState("");
			}

			boolean detectIfStateCanBeRemove = detectIfStateCanBeRemove(stateAfterMutation);
			if (detectIfStateCanBeRemove) {
				listOfStateAfterMutations.remove(stateAfterMutation);
			}
		} else {
			String origin = mutation.getAncestralState();

			int ancestralAlleleLen = origin.length();
			if (ancestralAlleleLen > 1) {
				if (destination.length() == ancestralAlleleLen) {
					int position = mutation.getPosition();

					for (int i = 0; i < ancestralAlleleLen; i++) {
						char ancestral = origin.charAt(i);
						char derived = destination.charAt(i);

						if (ancestral != derived) {
							StateAfterMutation stateAfterMutation = new StateAfterMutation(derived, position + i);
							listOfStateAfterMutations.add(stateAfterMutation);
						}

					}
				} else {
					throw new ParseException("Sorry, this is an Indel, not SNP! " + mutation.getFullInformation(), 0);
				}
			} else {
				StateAfterMutation stateAfterMutation = new StateAfterMutation(destination.charAt(0),
						mutation.getPosition());

				if (destination.length() > 1) {
					stateAfterMutation.setInsertionState(destination.substring(1));
				}

				listOfStateAfterMutations.add(stateAfterMutation);
			}

		}

	}

}
