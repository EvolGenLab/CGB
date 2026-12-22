package egps.module.ncov.calculator.mutationfreq;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.genome.GenomeInformation;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;

public class MutaionFrequency {
	protected int totalLength = GenomeInformation.GENOME_SIZE;

	private double[] mutationCountsOfEachPosition;

	private MutationFrequencyTooltip mutationFrequencyTooltip;

	private Map<CGBID, List<StateAfterMutation>> nodeID2ListOfStateAfterMutations;

	public MutaionFrequency(Map<CGBID, List<StateAfterMutation>> map) {
		this.nodeID2ListOfStateAfterMutations = map;
		mutationFrequencyTooltip = new MutationFrequencyTooltip(map);

	}
	
	protected MutaionFrequency() {}

	/**
	 * finally就是说区别于按日期计算！
	 * 返回的是每个位置对应的总突变频率
	 * 这个数据主要用于画barplot
	 * 
	 * 同时还重新配置mutationFrequencyTooltip的一些属性
	 * @param parentNode
	 * @param refGenome
	 * @return
	 */
	public double[] caluculateFinallyMutationFrequency(GraphicsNode parentNode) {
		mutationCountsOfEachPosition = new double[totalLength];

		Map<Integer, Set<String>> position2mutationsMap = new HashMap<>(8196);

		List<GraphicsNode> leavesWithoutOutgroup = new ArrayList<GraphicsNode>(8196);
		recursiveIteration2getLeaves(parentNode, leavesWithoutOutgroup);

		
		for (GraphicsNode node : leavesWithoutOutgroup) {
			List<StateAfterMutation> list = nodeID2ListOfStateAfterMutations.get(node.getCGBIDInstance());
			if (list == null) {
				System.err.println("Internal error " + getClass() + "  " + node.getName() + "  " + node.getID());
				System.err.println("But you can still use this class, please tell developers.");
				list = new LinkedList<>();
			}
			for (StateAfterMutation stateAfterMutation : list) {
				int position = stateAfterMutation.getPosition();
				int zeroBasedPostion = position - 1;
				mutationCountsOfEachPosition[zeroBasedPostion] = mutationCountsOfEachPosition[zeroBasedPostion] + 1;

				String derivedAllele = stateAfterMutation.getStringOfOneStateAfterMutation();
				Set<String> set = position2mutationsMap.get(position);
				if (set == null) {
					HashSet<String> hashSet = new HashSet<>();
					hashSet.add(derivedAllele);
					position2mutationsMap.put(position, hashSet);
				} else {
					set.add(derivedAllele);
				}

			}

		}
		
		
		int otuCount = leavesWithoutOutgroup.size();

		
		for (int i = 0; i < totalLength; i++) {
			double count = mutationCountsOfEachPosition[i];
			mutationCountsOfEachPosition[i] = count / otuCount;
		}

		mutationFrequencyTooltip.setRootNode(parentNode);
		mutationFrequencyTooltip.setMutationFrequencyOfEachPosition(mutationCountsOfEachPosition);

		Map<Integer, List<String>> allMutationTypesForOnePosition = new HashMap<>(16392);

		for (Entry<Integer, Set<String>> entry : position2mutationsMap.entrySet()) {
			Integer key = entry.getKey();
			Set<String> value = entry.getValue();

//			sBuilder.append("ancestral allele: ").append(rootSeqStateAccording2position.getInsutePlaceState()).append(";");
//			sBuilder.append(" derived allele: ");

			allMutationTypesForOnePosition.put(key, new ArrayList<>(value));
		}

		mutationFrequencyTooltip.setAllMutationTypesForOnePosition(allMutationTypesForOnePosition);

		return mutationCountsOfEachPosition;
	}


//	private String mutationList2flatStr(List<Mutation> mutationTypeFromPosition, int position) {
//		sBuilder.setLength(0);
//		int size = mutationTypeFromPosition.size();
//
//		Mutation firstMutation = mutationTypeFromPosition.get(0);
//		Mutation lastMutation = mutationTypeFromPosition.get(size - 1);
//		String ancestralString = firstMutation.getAncestralState();
//		String currentString = lastMutation.getDerivedState();
//
//		int ancestralLength = ancestralString.length();
//		int currentLength = currentString.length();
//		if (ancestralLength == 1) {
//			if (currentLength == 1) {
//				sBuilder.append(ancestralString).append("->").append(currentString).append(": ");
//			} else {
//				sBuilder.append(ancestralString).append("->");
//
//				if (currentLength > 3) {
//					sBuilder.append(currentString.charAt(0)).append("...")
//							.append(currentString.charAt(currentLength - 1));
//				} else {
//					sBuilder.append(currentString);
//				}
//				sBuilder.append(": ");
//			}
//		} else {
//			int pp = firstMutation.getPosition();
//			char ancestralChar = ancestralString.charAt(position - pp);
//			sBuilder.append(ancestralChar);
//
//			if (currentLength == 1) {
//				sBuilder.append("->").append(currentString).append(": ");
//			} else {
//				sBuilder.append("->");
//				if (currentLength > 3) {
//					sBuilder.append(currentString.charAt(0)).append("...")
//							.append(currentString.charAt(currentLength - 1));
//				} else {
//					sBuilder.append(currentString);
//				}
//
//				sBuilder.append(currentString).append(": ");
//			}
//		}
//
//		for (Mutation mutation : mutationTypeFromPosition) {
//			sBuilder.append(mutation.toString()).append(",");
//		}
//		sBuilder.deleteCharAt(sBuilder.length() - 1);
//		return sBuilder.toString();
//	}

	private void recursiveIteration2getLeaves(GraphicsNode node, List<GraphicsNode> leaves) {
		int childCount = node.getChildCount();

		if (childCount == 0 && !node.isOutgroup()) {
			leaves.add(node);
		}

		for (int i = 0; i < childCount; i++) {
			recursiveIteration2getLeaves((GraphicsNode) node.getChildAt(i), leaves);
		}

	}

	public MutationFrequencyTooltip getMutationFrequencyTooltip() {
		return mutationFrequencyTooltip;
	}

}
