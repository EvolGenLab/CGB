package egps.module.ncov.calculator.recjudge;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import egps.bosscode.QSort;
import egps.module.evoltree.mutation.IMutation;
import egps.module.evoltree.mutation.IMutation4Rec;
import egps.module.ncov.io.sarscov2.Mutation;
import egps.module.ncov.model.structure.Node4BasicNCov19;

public class RecombinationJudge4Mut {

//	//和老师的一样的代码
//	public void preMarkRecFlag(GraphicsNode root) {
//		HashSet<Integer> setOfPositions = new HashSet<Integer>(10000);
//
//		recordPosOfMuts(root, setOfPositions);
//
//		List<Mutation> listOfMutsGivenPos = new ArrayList<Mutation>(1000);
//
//		Iterator<Integer> iterator = setOfPositions.iterator();
//		while (iterator.hasNext()) {
//			int alignPos = iterator.next();
//
//			listOfMutsGivenPos.clear();
//			getMutsGivenPos(alignPos, root, listOfMutsGivenPos);
//		
//			Mutation firstDocMutFromRoot = listOfMutsGivenPos.get(0);
//			String rootAllele = firstDocMutFromRoot.getOrigin();// get the state of this pos in root
//
//			preMarkRecFlag(alignPos, rootAllele, listOfMutsGivenPos);
//		}
//
//	}
//	

	protected void getMutsGivenPos(int pos, Node4BasicNCov19 node, List<IMutation> listOfMutsGivenPos) {

		List<IMutation4Rec> listOfMutsOfOneBranch = node.getMutations();

		int numOfMuts = listOfMutsOfOneBranch.size();
		for (int mutIndex = 0; mutIndex < numOfMuts; mutIndex++) {

			IMutation mut = listOfMutsOfOneBranch.get(mutIndex);
			if (mut.getPosition() == pos) {
				listOfMutsGivenPos.add(mut);
			}
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			getMutsGivenPos(pos, (Node4BasicNCov19) node.getChildAt(i), listOfMutsGivenPos);
		}

	}

	/**
	 * 节点的size的初始化
	 * 
	 * @param node
	 */
	public void initialSize(Node4BasicNCov19 root) {
		int childCount = root.getChildCount();
		if (childCount == 0)
			root.setSize(1);
		else {
			int size = 0;
			for (int i = 0; i < childCount; i++) {
				Node4BasicNCov19 child = (Node4BasicNCov19) root.getChildAt(i);
				initialSize(child);
				size += child.getSize();
			}
			root.setSize(size);
		}
		if (root.getMutations() != null) {
			List<IMutation4Rec> mutations = root.getMutations();
			for (int i = 0; i < mutations.size(); i++) {

				IMutation4Rec mm = (IMutation4Rec) mutations.get(i);
				mm.setMutationSize(root.getSize());
			}
		}
	}

	// 之前用的，不知道为什么存了个map更占空间的
	public void preMarkRecFlag(Node4BasicNCov19 root) {
		HashSet<Integer> setOfPositions = new HashSet<Integer>(10000);

		recordPosOfMuts(root, setOfPositions);

//		List<Mutation> listOfMutsGivenPos = new ArrayList<Mutation>(1000);
		Map<Integer, List<IMutation>> pos2MutMap = new HashMap<>(8192);
		Iterator<Integer> iterator = setOfPositions.iterator();
		while (iterator.hasNext()) {
			int alignPos = iterator.next();
			pos2MutMap.put(alignPos, new ArrayList<>(1000));
		}
		Iterator<Integer> iterator2 = setOfPositions.iterator();

		getMutsGivenPosMap(pos2MutMap, root);
		while (iterator2.hasNext()) {
			int alignPos = iterator2.next();
			for (Entry<Integer, List<IMutation>> entry : pos2MutMap.entrySet()) {
				if (alignPos == entry.getKey()) {
					IMutation firstDocMutFromRoot = entry.getValue().get(0);
					String rootAllele = firstDocMutFromRoot.getAncestralState();// get the state of this pos in root
					preMarkRecFlag(alignPos, rootAllele, entry.getValue());
				}
			}

		}

	}

	/**
	 * These mutations have to have the same position.
	 * 
	 * @param listOfMutations
	 */
	protected void preMarkRecFlag(int alignPos, String rootAllele, List<IMutation> listOfMutations) {
		// ydl: 我估计这个就是原始的真正突变，去除掉重组。没有看懂是根据什么来确定的！
		List<IMutation> originalMuts = new ArrayList<>(5);

		int numOfMuts = listOfMutations.size();

		for (int i = 0; i < numOfMuts; i++) {
			IMutation4Rec mut = (IMutation4Rec) listOfMutations.get(i);
			mut.setRecFlag(true);

			if (mut.getDerivedState().equals(rootAllele)) {
				// It won't be kept
				// ydl:
			} else {
				boolean found = false;
				for (int j = 0; j < originalMuts.size(); j++) {
					IMutation4Rec kept = (IMutation4Rec) originalMuts.get(j);

					if (kept.getAncestralState().equals(mut.getAncestralState())
							&& kept.getDerivedState().equals(mut.getDerivedState())) {

						found = true;

						if (kept.getMutationSize() < mut.getMutationSize()) {
							originalMuts.set(j, mut);
						}

						break;
					}
				}

				if (!found) {

					if (mut.getAncestralState().equals(rootAllele)) {
						originalMuts.add(mut);
					} else {

						for (int j = 0; j < originalMuts.size(); j++) {
							IMutation kept = originalMuts.get(j);

							if (kept.getDerivedState().equals(mut.getAncestralState())) {
								originalMuts.add(mut);
								break;
							}
						}

					}
				}
			}
		}

		// Repeat it again
		for (int i = 0; i < numOfMuts; i++) {
			IMutation4Rec mut = (IMutation4Rec) listOfMutations.get(i);

			if (mut.getDerivedState().equals(rootAllele)) {
				// It won't be kept
			} else {
				boolean found = false;
				for (int j = 0; j < originalMuts.size(); j++) {
					IMutation4Rec kept = (IMutation4Rec) originalMuts.get(j);

					if (kept.getAncestralState().equals(mut.getAncestralState())
							&& kept.getDerivedState().equals(mut.getDerivedState())) {

						found = true;

						if (kept.getMutationSize() < mut.getMutationSize()) {
							originalMuts.set(j, mut);
						}

						break;
					}
				}

				if (!found) {

					if (mut.getAncestralState().equals(rootAllele)) {
						originalMuts.add(mut);
					} else {

						for (int j = 0; j < originalMuts.size(); j++) {
							IMutation kept = originalMuts.get(j);

							if (kept.getDerivedState().equals(mut.getAncestralState())) {
								originalMuts.add(mut);
								break;
							}
						}

					}
				}
			}
		}
//		System.out.println("originalMuts.size() = " + originalMuts.size() + " numOfMuts = " + numOfMuts);

		for (int j = 0; j < originalMuts.size(); j++) {
			IMutation4Rec kept = (IMutation4Rec) originalMuts.get(j);
			kept.setRecFlag(false);

//				kept.print();
		}

	}

	/**
	 * Get position of mutation in a tree with "node" as root,and put the position
	 * in HashSet "setOfPositions"
	 * 
	 * @param node
	 * @param setOfPositions
	 */
	protected void recordPosOfMuts(Node4BasicNCov19 node, HashSet<Integer> setOfPositions) {

		List<IMutation4Rec> listOfMuts;
		if (node.getMutations() != null) {
			listOfMuts = node.getMutations();
			int numOfMuts = listOfMuts.size();

			for (int mutIndex = 0; mutIndex < numOfMuts; mutIndex++) {

				IMutation mut = listOfMuts.get(mutIndex);
				setOfPositions.add(new Integer(mut.getPosition()));
			}
		}
//		if (node.getMutation() != null) {
//			Mutation[] mutSet = node.getMutation();
//
//			int numOfMuts = mutSet.length;
//			for (int mutIndex = 0; mutIndex < numOfMuts; mutIndex++) {
//
//				Mutation mut = mutSet[mutIndex];
//				setOfPositions.add(new Integer(mut.getPosition()));
//			}
//		}

		for (int i = 0; i < node.getChildCount(); i++) {
			recordPosOfMuts((Node4BasicNCov19) node.getChildAt(i), setOfPositions);
		}
	}

	public void releaseUncessaryRecFlags(int minNumOfRecFlagPerBranch, Node4BasicNCov19 node) {

		List<IMutation4Rec> listOfMuts;
		if (node.getMutations() != null) {
			listOfMuts = node.getMutations();

			int size = listOfMuts.size();

			int leftBound = Integer.MAX_VALUE;
			int rightBound = 0;

			int numOfFlags = 0;
			for (int mutIndex = 0; mutIndex < size; mutIndex++) {
				IMutation4Rec mut = (IMutation4Rec) listOfMuts.get(mutIndex);
				if (mut.isRecFlag()) {
					numOfFlags++;
					int mutPos = mut.getPosition();

					if (mutPos < leftBound) {
						leftBound = mutPos;
					}

					if (rightBound < mutPos) {
						rightBound = mutPos;
					}
				}
			}
			// 变成了这样
			//
			// ---------^--^--^----
			// leftB rightB 就是这样
			// kb
			int spanInKb = (rightBound - leftBound + 1) / 1000;

			if (numOfFlags >= minNumOfRecFlagPerBranch && spanInKb >= 0 && spanInKb <= 20) {
				// do nothing
				// 大于这个值就认为都是重组的，没有必要回复过去了！
			} else {
				for (int mutIndex = 0; mutIndex < size; mutIndex++) {
					IMutation4Rec mut = (IMutation4Rec) listOfMuts.get(mutIndex);
					if (mut.isRecFlag()) {
						mut.setRecFlag(false);
					}
				}
			}

		}
		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			Node4BasicNCov19 child = (Node4BasicNCov19) node.getChildAt(i);
			releaseUncessaryRecFlags(minNumOfRecFlagPerBranch, child);
		}
	}

//	/**
//	 * Get all mutations of the position “pos” in a tree with "node" as root. Then
//	 * put all these mutations into the list "listOfMutsGivenPos"
//	 * 
//	 * @param pos
//	 * @param node
//	 * @param listOfMutsGivenPos
//	 */
//	protected void getMutsGivenPos(int pos, GraphicsNode node, List<Mutation> listOfMutsGivenPos) {
//		List<Mutation> listOfMutsOfOneBranch;
//		if (node.getMutation() != null) {
//			listOfMutsOfOneBranch = Arrays.asList(node.getMutation());
//			int numOfMuts = listOfMutsOfOneBranch.size();
//			for (int mutIndex = 0; mutIndex < numOfMuts; mutIndex++) {
//
//				Mutation mut = listOfMutsOfOneBranch.get(mutIndex);
//				if (mut.getPosition() == pos) {
//					listOfMutsGivenPos.add(mut);
//				}
//			}
//		}
//		for (int i = 0; i < node.getChildCount(); i++) {
//			getMutsGivenPos(pos, node.getChildAt(i), listOfMutsGivenPos);
//		}
//
//	}

	protected void getMutsGivenPosMap(Map<Integer, List<IMutation>> pos2MutList, Node4BasicNCov19 node) {
		List<IMutation4Rec> listOfMutsOfOneBranch;
		if (node.getMutations() != null) {
			listOfMutsOfOneBranch = node.getMutations();
			int numOfMuts = listOfMutsOfOneBranch.size();
			for (int mutIndex = 0; mutIndex < numOfMuts; mutIndex++) {

				IMutation mut = listOfMutsOfOneBranch.get(mutIndex);
				for (Entry<Integer, List<IMutation>> entry : pos2MutList.entrySet()) {
					if (mut.getPosition() == entry.getKey()) {
						entry.getValue().add(mut);
					}
				}
			}
		}
		for (int i = 0; i < node.getChildCount(); i++) {
			getMutsGivenPosMap(pos2MutList, (Node4BasicNCov19) node.getChildAt(i));
		}

	}

	public void printMutations(Node4BasicNCov19 root) {
		HashSet<Integer> setOfPositions = new HashSet<Integer>(10000);

		recordPosOfMuts(root, setOfPositions);
		int[] refPositions = new int[setOfPositions.size()];

		int rec = 0;

		int index = 0;
		Iterator<Integer> iterator = setOfPositions.iterator();
		while (iterator.hasNext()) {
			int refPos = iterator.next();
			refPositions[index] = refPos;
			index++;
		}

		QSort.sort(refPositions);
		List<Mutation> listOfMutsGivenPos = new ArrayList<Mutation>(100);

		for (int posIndex = 0; posIndex < refPositions.length; posIndex++) {
			int refPos = refPositions[posIndex];

			listOfMutsGivenPos.clear();
//			getMutsGivenPos(refPos, root, listOfMutsGivenPos);

			for (int i = 0; i < listOfMutsGivenPos.size(); i++) {
				Mutation mut = listOfMutsGivenPos.get(i);

				System.out.print(mut.toString() + " " + mut.getMutationSize() + " " + mut.isRecFlag());
				if (!mut.isRecFlag()) {
					rec++;
				}
				if (i < listOfMutsGivenPos.size() - 1) {
					System.out.print(" | ");
				}
			}

			System.out.println();

		}
		System.out.println();
		System.out.println(rec);
	}

	public static void main(String[] args) {

		// 一次性创建PrintStream输出流
		PrintStream ps;
		try {
			ps = new PrintStream(new FileOutputStream("D://c.txt"));
			System.setOut(ps);
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}
		BufferedReader c1;
		BufferedReader c2;
		try {
			c1 = new BufferedReader(new FileReader(new File("D:\\c1.txt")));
			c2 = new BufferedReader(new FileReader(new File("D:\\c2.txt")));
			String line1;
			String line2;
			try {

				while ((line1 = c1.readLine()) != null) {

					String[] aStrings = line1.split(" | ");

					List<String> a = Arrays.asList(aStrings);
					line2 = c2.readLine();
					String[] bStrings = line2.split(" | ");
					List<String> b = Arrays.asList(bStrings);
					if (aStrings.length != bStrings.length) {
//						System.out.println(aStrings+" "+bStrings);
					} else {
						int count = 0;
						if (!a.containsAll(b)) {
							int ca = 0;
							for (int i = 0; i < a.size(); i++) {
								if (!a.get(i).contains("...")) {
									ca++;
								}
							}
							int cb = 0;
							for (int i = 0; i < b.size(); i++) {
								if (!b.get(i).contains("...")) {
									cb++;
								}
							}
							if (ca == a.size() & cb == b.size()) {
								System.out.println(a.get(0) + " " + b.get(0));
							}
						}
					}
				}
			} catch (IOException e) {
				e.printStackTrace();
			}

		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}

	}
}
