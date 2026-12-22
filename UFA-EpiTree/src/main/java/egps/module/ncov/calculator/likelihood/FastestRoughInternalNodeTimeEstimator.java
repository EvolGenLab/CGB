package egps.module.ncov.calculator.likelihood;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.ncov.model.structure.Node4BasicNCov19;

public class FastestRoughInternalNodeTimeEstimator extends InternalNodeTimeEstimator{

	protected FastestRoughInternalNodeTimeEstimator(LocalDate earliestDate) {
		super(earliestDate);
	}

	protected final Function<Node4BasicNCov19, Node4Likelihood> generateNewRoot = root -> {
		Node4Likelihood newroot = new Node4Likelihood();
		newroot.setID(root.getID());
		newroot.setAge(root.getAge());

		newroot.setConfidenceIntervalDownwardOffset(root.getConfidenceIntervalDownwardOffset());
		newroot.setConfidenceIntervalUpwardOffset(root.getConfidenceIntervalUpwardOffset());
		newroot.setCountryCode(root.getCountryCode());
		newroot.setCountryName(root.getCountryName());

		newroot.setLocalDate(root.getLocalDate());
		newroot.setMutations(root.getMutations());
		newroot.setName(root.getName());

		newroot.setProvince(root.getProvince());
		newroot.setLength(root.getLength());
		newroot.setAccessionNumber(root.getAccessionNumber());
		newroot.setSexual(root.getSexual());

		newroot.setCgbIDFirst(root.getCgbIDFirst());
		newroot.setCgbIDLast(root.getCgbIDLast());
		
		newroot.setSize(root.getSize());
		return newroot;
	};
	
	LocalDate mostRecentCollectionLocalDate;
	int[] bestBranchLengthByDaysAccordingToTheMutationCount;
	
	private Node4Likelihood mrca;
	private Node4Likelihood treeRoot;

	public static FastestRoughInternalNodeTimeEstimator getFakeEstimatorInstance(LocalDate earliestDate,LocalDate mostRecentCollectionDate) {
		FastestRoughInternalNodeTimeEstimator instance = new FastestRoughInternalNodeTimeEstimator(earliestDate);

		final int size = 100;

		final int daysOfOneMutationCount = 10;
		instance.bestBranchLengthByDaysAccordingToTheMutationCount = new int[size];

		instance.bestBranchLengthByDaysAccordingToTheMutationCount[0] = 1;
		for (int i = 1; i < size; i++) {
			instance.bestBranchLengthByDaysAccordingToTheMutationCount[i] = daysOfOneMutationCount * i;
		}

		instance.mostRecentCollectionLocalDate = mostRecentCollectionDate;

		return instance;
	}

	public Node4Likelihood InferTime(Node4Likelihood root) {
		
		long currentTime1 = System.currentTimeMillis(); 
		prepareData4computation(root, Optional.empty());		
		estimateTheTime(sarsCov2MRCA);
		long currentTime2 = System.currentTimeMillis();
		System.out.println("========================");
		System.out.println("FastestRoughInternalNodeTimeEstimator:");
		System.out.println(currentTime2-currentTime1+"ms");
		System.out.println("========================"+"\n"+"bestBranchLengthByDaysAccordingToTheMutationCount:");
		System.out.println(Arrays.toString(bestBranchLengthByDaysAccordingToTheMutationCount));
		return root;		
	}
	
	
	/**
	 * The mrca is a child of treeRoot, treeRoot may contain the outGroup
	 * 
	 * @param treeRoot
	 * @param mrca
	 */
	public void estimateTheTime(Node4Likelihood mrca) {
		this.mrca = mrca;

		iterateTheTreeToAssignDate(mrca);
	}

	private void iterateTheTreeToAssignDate(Node4Likelihood node) {

		
		
		int childCount = node.getChildCount();
		
		if (childCount == 0) {
			return;
		}
		
		int sumOfBestFittedDays = 0;
		for (int i = 0; i < childCount; i++) {
			Node4Likelihood childAt = (Node4Likelihood) node.getChildAt(i);
			iterateTheTreeToAssignDate(childAt);
			int dayIndex = childAt.getDayIndex();
			int bestBranchDays = bestBranchLengthByDaysAccordingToTheMutationCount[childAt.getMutations().size()];
			
			dayIndex += bestBranchDays;
			sumOfBestFittedDays += dayIndex;
			
		}
		
		
		sumOfBestFittedDays /= childCount;
		
		
		node.setDayIndex( sumOfBestFittedDays );
		int childSuitableDayIndex = node.getDayIndex();
		node.setLocalDate(getDateAccording2dayIndex(childSuitableDayIndex));

	}

	
	public Node4Likelihood convertBasicNode2likelihoodNode(Node4BasicNCov19 node) {

		Node4Likelihood convertNode = EvolNodeUtil.convertNode(node, generateNewRoot);

		return convertNode;
	}
	
}
