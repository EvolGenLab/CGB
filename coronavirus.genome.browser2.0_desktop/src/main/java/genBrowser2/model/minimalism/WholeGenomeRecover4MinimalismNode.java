package genBrowser2.model.minimalism;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.calculator.translation.EvolTreeBasedNode2NodeAAChangeCalculator;
import egps.module.ncov.calculator.translation.NtAndAAMutation;
import egps.module.ncov.model.mutation.StateAfterMutationOperator;
import egps.module.ncov.model.mutation.WholeGenomeRecover0304;
import egps.module.parsimonytree.StateAfterMutation;

public class WholeGenomeRecover4MinimalismNode extends WholeGenomeRecover0304 {

	// private Logger log = Logger.getGlobal();
	private static final byte VeriticalLineByte = '|';

	private HashMap<StateAfterMutation, StateAfterMutation> stateAfterMutationFactory = new HashMap<StateAfterMutation, StateAfterMutation>(
			1 << 24);

	EvolTreeBasedNode2NodeAAChangeCalculator aaChangeCalculator = new EvolTreeBasedNode2NodeAAChangeCalculator();

	public void iterateTree2getStatesMap(MinimalismNode rootNotIncludeOutgroup) {

		try {
			memorySaveForwardIterateTree(rootNotIncludeOutgroup, new ArrayList<>(), new ArrayList<>());
		} catch (ParseException e) {
			e.printStackTrace();
		}

	}

	/**
	 * 
	 * 该方法通过StateAfterMutation的部分享元，来降低内存消耗
	 * 
	 * @title useStateAfterMutationFactoryClone
	 * @createdDate 2021-08-17 18:38
	 * @lastModifiedDate 2021-08-17 18:38
	 * @author yjn
	 * @since 1.7
	 * 
	 * @param states
	 * @return
	 * @return List<StateAfterMutation>
	 */
	private List<StateAfterMutation> useStateAfterMutationFactoryClone(List<StateAfterMutation> states) {
		List<StateAfterMutation> fromFactory = new ArrayList<>();

		for (StateAfterMutation sm : states) {
			StateAfterMutation getState = stateAfterMutationFactory.get(sm);
			if (getState != null) {
				fromFactory.add(getState);
			} else {
				stateAfterMutationFactory.put(sm, sm);
				fromFactory.add(sm);
			}
		}

		return fromFactory;

	}

	private void memorySaveForwardIterateTree(MinimalismNode node, List<IMutation> cumulatedMutations,
			List<StateAfterMutation> states) throws ParseException {

		List<StateAfterMutation> deepCloneListOfStateAfterMutation = null;
		List<IMutation> cumulatedMutationsNew = null;

		// Start Of Operation ========== Start Of Operation

		byte[] indexOfEachField = node.indexOfEachField;
		byte[] information = node.information;

		byte lastIndex = indexOfEachField[indexOfEachField.length - 1];
		int to = information.length;

		List<IMutation4Rec> mutations = null;
		if (lastIndex == to) {
			// 没有突变
			deepCloneListOfStateAfterMutation = states;
			cumulatedMutationsNew = cumulatedMutations;
		} else {
			List<StateAfterMutation> deepCloneListOfStateAfterMutation_temp = MutationOperator
					.deepCloneListOfStateAfterMutation(states);
			cumulatedMutationsNew = new ArrayList<>(cumulatedMutations);

			mutations = obtainMutations(information, lastIndex, to);

			for (IMutation m : mutations) {
				cumulatedMutationsNew.add(m);
				try {
					processOneMutation(m, deepCloneListOfStateAfterMutation_temp);
				} catch (ParseException e) {
					String valueOf = String.valueOf(node.hashCode());
					System.err.println(valueOf.concat(" has parse exception."));
					throw e;
				}
			}

			// 采用局部享元，降低内存消耗
			deepCloneListOfStateAfterMutation = useStateAfterMutationFactoryClone(
					deepCloneListOfStateAfterMutation_temp);
			deepCloneListOfStateAfterMutation_temp = null;

		}
		// End Of Operation ========== End Of Operation

		/**
		 * 这里就可以做一些事情
		 */

		node.setMutations(mutations);
		node.setStates(deepCloneListOfStateAfterMutation);
		if (mutations != null) {

			List<NtAndAAMutation> aaMutations = getAAMutations(
					StateAfterMutationOperator.deepCloneListOfStateAfterMutation(states), mutations);
			node.setAaMutations(aaMutations);
		}

		// yudalang: 真的又是一个血淋淋的教训啊，要把新的值赋值过去
		// node.setNecleotideCumulatedMuts(cumulatedMutations);
		node.setNecleotideCumulatedMuts(cumulatedMutationsNew);

		MinimalismNode[] children = node.children;

		if (children != null) {
			for (MinimalismNode child : children) {
				memorySaveForwardIterateTree(child, cumulatedMutationsNew, deepCloneListOfStateAfterMutation);
			}
		}
	}

	private List<NtAndAAMutation> getAAMutations(List<StateAfterMutation> parentLiStateAfterMutations,
			List<IMutation4Rec> mutations) throws ParseException {

		List<IMutation> branMutations = new ArrayList<>(mutations);
		List<NtAndAAMutation> aaMutations = aaChangeCalculator
				.node2NodeAAChangeCalculatorUseStateAfterMutationsAndMutationList(parentLiStateAfterMutations,
						branMutations);

//		for (NtAndAAMutation iMutation : aaMutations) {
//			Mutation0302 mut = new Mutation0302(iMutation.getCDSPosition(), iMutation.getAAOrigin(),
//					iMutation.getAADestination());
//			ret.add(mut);
//		}

		return aaMutations;
	}

	private List<IMutation4Rec> obtainMutations(byte[] information, byte fromIndexEnclusive, int toIndexExclusive) {
		int charOfVerticalLine = fromIndexEnclusive;
		int prev = charOfVerticalLine;

		List<IMutation4Rec> mutations = new ArrayList<>();
		do {

//			StringBuilder sbuilder = new StringBuilder();
//			String string = new String(information, lastIndex, to - lastIndex, StandardCharsets.US_ASCII);
//			sbuilder.append(string).append("\n");
//			sbuilder.append("Current is: ")
//					.append(new String(information, charOfVerticalLine, 1, StandardCharsets.US_ASCII));
//			sbuilder.append("\tPrevious is: ").append(new String(information, prev, 1, StandardCharsets.US_ASCII));
//
//			log.config(sbuilder.toString());

			if (information[charOfVerticalLine] == VeriticalLineByte) {
				String mutatString = new String(information, prev, charOfVerticalLine - prev,
						StandardCharsets.US_ASCII);

				IMutation4Rec parseMutation = MutationOperator.parseMutation(mutatString, true);
				mutations.add(parseMutation);
				// | 这占一个符号，所以pre要 加1 ; 但是
				prev = charOfVerticalLine + 1;
			}
			charOfVerticalLine++;
		} while (charOfVerticalLine < toIndexExclusive);

		// 最后还有一次不要忘记
		String mutatString = new String(information, prev, charOfVerticalLine - prev, StandardCharsets.US_ASCII);
//		log.config(mutatString);
		IMutation4Rec parseMutation = MutationOperator.parseMutation(mutatString, true);
		mutations.add(parseMutation);

		return mutations;
	}

	/**
	 * <pre>
	 * 简单但是费内存的遍历
	 */
//	private void forwardIterateTree(MinimalismNode node, List<IMutation> cumulatedMutations,
//			List<StateAfterMutation> states) throws ParseException {
//
//		// 复制两个主要的变量
//		List<StateAfterMutation> deepCloneListOfStateAfterMutation = MutationOperator
//				.deepCloneListOfStateAfterMutation(states);
//		ArrayList<IMutation> cumulatedMutationsNew = new ArrayList<>(cumulatedMutations);
//
//		// Start======== 得到这个节点的突变!!!!!!!!!! ========Start
//		byte[] indexOfEachField = node.indexOfEachField;
//		byte[] information = node.information;
//
//		byte lastIndex = indexOfEachField[indexOfEachField.length - 1];
//		int to = information.length;
//
//		List<IMutation4Rec> mutations = null;
//		if (lastIndex == to) {
//			// 没有突变
//		} else {
//			mutations = obtainMutations(information, lastIndex, to);
//		}
//		// End======== 得到这个节点的突变!!!!!!!!!! ========End
//
//		if (mutations != null) {
//			for (IMutation m : mutations) {
//				cumulatedMutationsNew.add(m);
//				try {
//					processOneMutation(m, deepCloneListOfStateAfterMutation);
//				} catch (ParseException e) {
//
//					String valueOf = String.valueOf(node.hashCode());
//					System.err.println(valueOf.concat(" has parse exception."));
//					throw e;
//				}
//			}
//		}
//
//		/**
//		 * 这里就可以做一些事情
//		 */
//
//		node2statesMap.put(node, deepCloneListOfStateAfterMutation);
//
//		MinimalismNode[] children = node.children;
//
//		if (children != null) {
//			for (MinimalismNode child : children) {
//				forwardIterateTree(child, cumulatedMutations, deepCloneListOfStateAfterMutation);
//			}
//		}
//
//	}
	/**
	 * </pre>
	 */

}
