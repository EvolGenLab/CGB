package egps.module.ncov.model.mutation;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.InputMismatchException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import egps.module.evoldistoperator.util.QuickDistUtil;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.model.structure.CGBID;
import egps.module.ncov.model.structure.FinalNodeStatesConsumer;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.module.parsimonytree.StateAfterMutation;

public class StateAfterMutationOperator {

	private static StringBuilder sBuilder1 = new StringBuilder();
	private static StringBuilder sBuilder2 = new StringBuilder();

	public static List<StateAfterMutation> deepCloneListOfStateAfterMutation(
			List<StateAfterMutation> listOfStateAfterMutations) {
		List<StateAfterMutation> ret = new ArrayList<>();

		for (StateAfterMutation stateAfterMutation : listOfStateAfterMutations) {
			ret.add(stateAfterMutation.clone());
		}
		return ret;
	}

	/**
	 * 比较两个States列表代表的数组是否相等。
	 * 
	 * @param actlistOfStateAfterMutations
	 * @param expectStateAfterMutations
	 * @param refGenomeSequence
	 * @return
	 */
	public static boolean compareTwoListOfStateAfterMutations(List<StateAfterMutation> actlistOfStateAfterMutations,
			List<StateAfterMutation> expectStateAfterMutations, String refGenomeSequence) {

		List<StateAfterMutation> act = MutationOperator.deepCloneListOfStateAfterMutation(actlistOfStateAfterMutations);
		List<StateAfterMutation> exp = MutationOperator.deepCloneListOfStateAfterMutation(expectStateAfterMutations);

		completeTwoListOfStateAfterMutations(act, exp, refGenomeSequence);

		Collections.sort(act);
		Collections.sort(exp);

		Iterator<StateAfterMutation> actIterator = act.iterator();
		Iterator<StateAfterMutation> expIterator = exp.iterator();

		boolean equals = true;

		while (actIterator.hasNext()) {
			StateAfterMutation actNextState = actIterator.next();
			StateAfterMutation expNextState = expIterator.next();

			if (QuickDistUtil.judgeTwoAllelesIdentities(actNextState.getStringOfOneStateAfterMutation(),
					expNextState.getStringOfOneStateAfterMutation())) {

			} else {
				equals = false;
				break;
			}
		}

		if (equals) {

		} else {

			System.out.println("Error for two list: First line is actual, next is expectation.");
			System.out.println(act);
			System.out.println(exp);

			Map<Integer, StateAfterMutation> position2stateMap = new HashMap<>();
			for (StateAfterMutation stateAfterMutation : act) {
				position2stateMap.put(stateAfterMutation.getPosition(), stateAfterMutation);
			}

			for (StateAfterMutation stateAfterMutation : exp) {
				StateAfterMutation stateAfterMutation2 = position2stateMap.get(stateAfterMutation.getPosition());

				Objects.requireNonNull(stateAfterMutation2, "Internal error");
				if (!stateAfterMutation2.fuzzyEquals(stateAfterMutation)) {
					System.out.println(stateAfterMutation.getPosition());
				}
			}
		}
		return equals;

	}

//  yudalang 20221019, old way to compare the two states list. we concatenate the variant states to a long string.
//	public static boolean compareTwoListOfStateAfterMutations(List<StateAfterMutation> actlistOfStateAfterMutations,
//			List<StateAfterMutation> expectStateAfterMutations, String refGenomeSequence) {
//		
//		List<StateAfterMutation> act = MutationOperator.deepCloneListOfStateAfterMutation(actlistOfStateAfterMutations);
//		List<StateAfterMutation> exp = MutationOperator.deepCloneListOfStateAfterMutation(expectStateAfterMutations);
//		
//		completeTwoListOfStateAfterMutations(act, exp, refGenomeSequence);
//		
//		Collections.sort(act);
//		Collections.sort(exp);
//		
//		sBuilder1.setLength(0);
//		sBuilder2.setLength(0);
//		
//		for (StateAfterMutation twoTuple2 : act) {
//			sBuilder1.append(twoTuple2.getStringOfOneStateAfterMutation());
//		}
//		for (StateAfterMutation twoTuple2 : exp) {
//			sBuilder2.append(twoTuple2.getStringOfOneStateAfterMutation());
//		}
//		
//		boolean equals = QuickDistUtil.judgeTwoAllelesIdentities(sBuilder1.toString(), sBuilder2.toString());
//		if (equals) {
//			
//		} else {
//			
//			System.out.println("Error for two list: First line is actual, next is expectation.");
//			System.out.println(act);
//			System.out.println(exp);
//			
//			Map<Integer, StateAfterMutation> position2stateMap = new HashMap<>();
//			for (StateAfterMutation stateAfterMutation : act) {
//				position2stateMap.put(stateAfterMutation.getPosition(), stateAfterMutation);
//			}
//			
//			for (StateAfterMutation stateAfterMutation : exp) {
//				StateAfterMutation stateAfterMutation2 = position2stateMap.get(stateAfterMutation.getPosition());
//				
//				Objects.requireNonNull(stateAfterMutation2, "Internal error");
//				if (!stateAfterMutation2.fuzzyEquals(stateAfterMutation)) {
//					System.out.println(stateAfterMutation.getPosition());
//				}
//			}
//		}
//		return equals;
//		
//	}

	public static void completeTwoListOfStateAfterMutations(List<StateAfterMutation> list1,
			List<StateAfterMutation> list2, String refGenome) {
		HashSet<Integer> hashSet1 = new HashSet<>();
		for (StateAfterMutation twoTuple2 : list1) {
			hashSet1.add(twoTuple2.getPosition());
		}
		HashSet<Integer> hashSet2 = new HashSet<>();
		for (StateAfterMutation twoTuple2 : list2) {
			hashSet2.add(twoTuple2.getPosition());
		}

		HashSet<Integer> hashSet2Shadow = new HashSet<>(hashSet2);

		hashSet2Shadow.removeAll(hashSet1);
		for (Integer integer : hashSet2Shadow) {
			list1.add(new StateAfterMutation(refGenome.charAt(integer - 1), integer));
		}

		hashSet1.removeAll(hashSet2);
		for (Integer integer : hashSet1) {
			list2.add(new StateAfterMutation(refGenome.charAt(integer - 1), integer));
		}

	}

//	public static String list2sequence(List<StateAfterMutation> stateAfterMutations) {
//
//		String refGenomeSequence = new BasicNeedDataObtainer().getRefGenomeSequence();
//
//		return list2sequence(stateAfterMutations, refGenomeSequence);
//
//	}

	public static String list2sequence(List<StateAfterMutation> stateAfterMutations, String refGenomeSequence) {

		Map<Integer, StateAfterMutation> map = new HashMap<>();
		for (StateAfterMutation stateAfterMutation : stateAfterMutations) {
			map.put(stateAfterMutation.getPosition(), stateAfterMutation);
		}

		sBuilder1.setLength(0);
		int length = refGenomeSequence.length();

		for (int i = 0; i < length; i++) {
			StateAfterMutation stateAfterMutation = map.get(i + 1);

			if (stateAfterMutation == null) {
				sBuilder1.append(refGenomeSequence.charAt(i));
			} else {
				String stringOfOneStateAfterMutation = stateAfterMutation.getStringOfOneStateAfterMutation();

				int length2 = stringOfOneStateAfterMutation.length();
				for (int j = 0; j < length2; j++) {
					char charAt = stringOfOneStateAfterMutation.charAt(j);
					if (charAt != '-') {
						sBuilder1.append(charAt);
					}
				}
			}
		}
		return sBuilder1.toString();
	}

	public static String list2alignedSequence(List<StateAfterMutation> stateAfterMutations, String refGenomeSequence,
			int startPos, int endPos) {

		Map<Integer, StateAfterMutation> map = new HashMap<>();
		for (StateAfterMutation stateAfterMutation : stateAfterMutations) {
			map.put(stateAfterMutation.getPosition(), stateAfterMutation);
		}

		sBuilder1.setLength(0);
		int length = refGenomeSequence.length();
		for (int i = 0; i < length; i++) {
			StateAfterMutation stateAfterMutation = map.get(i + 1);

			if (i < startPos || i > endPos) {
				sBuilder1.append(refGenomeSequence.charAt(i));
			} else {
				if (stateAfterMutation == null) {
					sBuilder1.append(refGenomeSequence.charAt(i));
				} else {
					String stringOfOneStateAfterMutation = stateAfterMutation.getStringOfOneStateAfterMutation();
					sBuilder1.append(stringOfOneStateAfterMutation);
				}
			}
		}
		return sBuilder1.toString();
	}

	public static String stateList2AbbrString(List<StateAfterMutation> list) {

		sBuilder1.setLength(0);
		for (StateAfterMutation mutation : list) {
			sBuilder1.append(mutation.toString()).append(",");
		}

		int index = sBuilder1.length() - 1;
		if (index > -1) {
			sBuilder1.deleteCharAt(index);
		}
		return sBuilder1.toString();
	}

	public static String stateList2FullString(List<StateAfterMutation> list) {

		sBuilder1.setLength(0);
		for (StateAfterMutation mutation : list) {
			sBuilder1.append(mutation.getStringOfOneStateAfterMutation()).append(mutation.getPosition()).append(",");
		}

		int index = sBuilder1.length() - 1;
		if (index > -1) {
			sBuilder1.deleteCharAt(index);
		}
		return sBuilder1.toString();
	}

	static Pattern pattern = Pattern.compile("[0-9]");

	/**
	 * 用 CTG28251 来表示插入。 而不是： C28251TG
	 * 
	 * @param str
	 * @return
	 */
	public static StateAfterMutation parseState(String str) {
		String upperCase = str.toUpperCase();
		Matcher matcher = pattern.matcher(upperCase);

		if (matcher.find()) {
			int start = matcher.start();
			String states = upperCase.substring(0, start);
			int pos = Integer.parseInt(upperCase.substring(start));

			StateAfterMutation ret = new StateAfterMutation(states.charAt(0), pos);
			if (states.length() > 1) {
				ret.setInsertionState(states.substring(1));
			}
			return ret;
		} else {
			throw new InputMismatchException();
		}

	}

// yudalang20221012: 可惜还是算了，因为状态的话还是用全部在position之前比较好。
//	private final static int char0indexMinus1 = '0' - 1;
//	private final static int char9indexPlus1 = '9' + 1;
//
//	/**
//	 * 
//	 * <pre>
//	 * States restore format，状态存储格式。就是将参考基因组不同的地方标记出来，然后借助于参考基因组又可以反向得到原来的序列。我们定义三种突变的表示方式为：
//	 * 类型	 格式	例子	 注备
//	 * SNV	Derived allele(A/T/C/G)+Position	T5, G23403	
//	 * Insertion	Ancestral allele + Position+Insert string	A23405GTT	
//	 * Deletion	‘-’ + Position	-5,-6,-7,-28271	当然转化为突变要合并
//	 * </pre>
//	 * 
//	 * @param str
//	 * @return
//	 */
//	public static StateAfterMutation parseStringOfstateStorageFormat2state(String str) {
//		if (str == null || str.length() < 2) {
//			throw new IllegalArgumentException("Please check your input string format, your input is: ".concat(str));
//		}
//
//		String s = str.toUpperCase();
//
//		int lastDigitIndexPlusOne = 0;
//
//		int length = s.length();
//		int ret = length - 1;
//		while (ret > -1) {
//			char charAt = s.charAt(ret);
//			if (charAt > char0indexMinus1 && charAt < char9indexPlus1) {
//				lastDigitIndexPlusOne = ret + 1;
//				break;
//			}
//			ret--;
//		}
//
//		StateAfterMutation state = null;
//		char insituState = s.charAt(0);
//		if (length == lastDigitIndexPlusOne) {
//			// No insertion
//			int pos = Integer.parseInt(s.substring(1));
//			state = new StateAfterMutation(insituState, pos);
//		} else {
//
//			int pos = Integer.parseInt(s.substring(1, lastDigitIndexPlusOne));
//			state = new StateAfterMutation(insituState, pos);
//			state.setInsertionState(s.substring(lastDigitIndexPlusOne));
//		}
//
//		return state;
//
//	}

	public static Optional<StateAfterMutation> getStateOfSpecificPosition(List<StateAfterMutation> value, int pos) {
		StateAfterMutation ret = null;
		for (StateAfterMutation stateAfterMutation : value) {
			if (pos == stateAfterMutation.getPosition()) {

				ret = stateAfterMutation;
				break;
			}
		}
		return Optional.ofNullable(ret);
	}

	public static List<StateAfterMutation> parseStatesFromCommaSplitString(String input) {
		List<StateAfterMutation> ret = new ArrayList<>();
		input = input.replaceAll(" ", "");
		if (input.isEmpty()) {
			return ret;
		}
		String[] splits = input.split(",");
		for (String string : splits) {
			StateAfterMutation parseState = parseState(string);
			ret.add(parseState);
		}

		return ret;
	}

	public static Map<CGBID, List<StateAfterMutation>> getCGBID2listOfStateMutation(GraphicsNode originalRoot,
			boolean onlyLeaf) {

		Map<CGBID, List<StateAfterMutation>> ret = new HashMap<>(1 << 21);
		WholeGenomeRecover0304 wholeGenomeRecover0304 = new WholeGenomeRecover0304();
		
		FinalNodeStatesConsumer consumer = null;
		
		if (onlyLeaf) {
			consumer = new FinalNodeStatesConsumer() {
				@Override
				public void accept(Node4BasicNCov19 currNode, List<IMutation> cumulatedMutations,
						List<StateAfterMutation> states) {
					if (currNode.getChildCount() == 0 && currNode.getLocalDate() != null) {
						ret.put(currNode.getCGBIDInstance(), states);
					}
					
				}
			};
		}else {
			consumer = new FinalNodeStatesConsumer() {
				@Override
				public void accept(Node4BasicNCov19 currNode, List<IMutation> cumulatedMutations,
						List<StateAfterMutation> states) {
					if (currNode.getLocalDate() != null) {
						ret.put(currNode.getCGBIDInstance(), states);
					}

				}
			};
		}
		
		
		try {
			wholeGenomeRecover0304.memorySaveIterateWholeTree2doSomeThing(originalRoot, consumer);
		} catch (ParseException e) {
			// yudalang:理论上这里的解析是不应该出现问题的
			throw new InternalError(e);
		}
		return ret;
	}

	public static String getSequence(List<StateAfterMutation> stateList,int startPos,int endPos,String reference) {
		Map<Integer, StateAfterMutation> pos2statesMap = new HashMap<>();
		
		pos2statesMap.clear();
		StringBuilder seq=new StringBuilder();
		for (StateAfterMutation state : stateList) {
			pos2statesMap.put(state.getPosition(), state);
		}
			

		for(int i=startPos;i<=endPos;i++) {
			if(pos2statesMap.containsKey(i)) {
				seq.append(pos2statesMap.get(i).getStringOfOneStateAfterMutation());
			}else {
				seq.append(reference.charAt(i - 1));
			}
		}
			
		return seq.toString();
	
	}
	
}
