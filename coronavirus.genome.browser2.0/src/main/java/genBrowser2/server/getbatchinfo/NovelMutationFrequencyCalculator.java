package genBrowser2.server.getbatchinfo;

import java.util.List;

import egps.module.ncov.calculator.mutationfreq.MutaionFrequency;
import egps.module.parsimonytree.StateAfterMutation;
import genBrowser2.model.minimalism.MinimalismNode;

public class NovelMutationFrequencyCalculator extends MutaionFrequency {

	public double[] calculateWholeGenomeLocusFrequency(List<MinimalismNode> leaves) {
		
		double[] mutationCountsOfEachPosition = new double[totalLength];
		
		
		for (MinimalismNode node : leaves) {
			List<StateAfterMutation> list = node.getStates();
			if (list == null || list.isEmpty()) {
				continue;
			}
			
			for (StateAfterMutation stateAfterMutation : list) {
				int position = stateAfterMutation.getPosition();
				int zeroBasedPostion = position - 1;
				mutationCountsOfEachPosition[zeroBasedPostion] = mutationCountsOfEachPosition[zeroBasedPostion] + 1;
			}

		}
		
		
		int otuCount = leaves.size();

		
		for (int i = 0; i < totalLength; i++) {
			double count = mutationCountsOfEachPosition[i];
			mutationCountsOfEachPosition[i] = count / otuCount;
		}
		
		return mutationCountsOfEachPosition;
	}

}
