package egps.bosscode;

import java.io.File;
import java.io.FileReader;
import java.io.LineNumberReader;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map.Entry;
import java.util.Set;
import java.util.StringTokenizer;

import org.apache.commons.io.FileUtils;
import org.apache.commons.math3.stat.regression.SimpleRegression;

import cern.jet.random.engine.MersenneTwister64;
import egps.common.util.EGPSTimeUtil;
import egps.module.evoltree.treelightmodel.EvolNode;
import egps.module.msaoperator.alignment.sequence.SequenceI;
import egps.module.msaoperator.io.seqFormat.parser.EGPSFastaReader;
import egps.module.msaoperator.io.seqFormat.parser.FastaParser;
import egps.module.ncov.model.ncov19.VirusStrain;
import egps.module.ncov.util.tree.OutgroupOperator;

public class MainAnalysis {
	public static boolean DEBUG = false;
	public static boolean DETAILED = false;

	// Mongolia/3623/2020, Mongolia/3622/2020
	// 黑名单，一些可能有问题的序列，需要被移除，不包括在我们的树中
	public static String[] blackListOfViralStrains = { "EPI_ISL_447904", "EPI_ISL_626568", "EPI_ISL_626567",
			"EPI_ISL_750369" };

	public static final int numOfPossibleAncestralNodes = 100;
	public static final int minNumOfRecFlagPerBranch = 2; // To exclude the possible multiple hits and to infer the
															// recombination

	public static final int minSpanInKb = 0;
	public static final int maxSpanInKb = 20; // 20k

	public static final String referenceGenomeID = "NC_045512"; // The earlier version is MN908947, Wuhan-Hu-1
	public static final int referenceGenomeSize = 29903; // 29,903 bp

	public static final String version = "v1.1";

	public static int startPosOfConsideredRegionInRefGenome = 100; // 1-based, inclusive
	public static int endPosOfConsideredRegionInRefGenome = 29800; // 1-based, inclusive

	protected double lowestBoundOfLogL = TabulatedMaxLogLs.lowestBoundOfLogL;

	// yudlang增加的可以读入的所需文件。
	public static File[] alignmentFiles;
	public static File dataInfoFile;
	public static File refGenomeFile;
	public static File rerootedTreeFile;
	// 这个是输出路径，用户可以指定输出路径
	public static File outputDir;

	public int firstSymbolASCII = 48; // 0
	public int N_SymbolASCII = 77; // N
	public int a_SymbolASCII = 97; // a

	public int maxNumOfAlleles = a_SymbolASCII - firstSymbolASCII - 1;

	protected int numOfOutgroups = 2;

	protected int numOfMinDiffDaysBetweenTwoStrains = 90;

	protected int numOfMaxDayRangeForAmbiguousSite = 30;

	protected double sigLevel = 0.95;

	protected HCoV19_GeneFactory hCoV19_GeneFactory = null;

	protected SequenceI refGenome = null; // No indels

	protected String[] alignedRefGenomes = null;
	protected String[] alignedMRCA_Genomes = null;

	protected List<SequenceI> earlySamples = new ArrayList<SequenceI>(200);

	protected final char indel = '-';
	protected final char N_site = 'N';

	protected static Node root = null;
	protected static Node root_hcov19 = null;

	protected GenealogyAnalyzer ga = new GenealogyAnalyzer();

	protected ReadVirusStrainsInfo virusStrainsInfo = new ReadVirusStrainsInfo();

	protected CalculateLikelihood calculateLikelihood = null;

	protected SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
	protected SimpleDateFormat detailedDateFormat = new SimpleDateFormat("yyyy.MM.dd HH:mm:ss");

	protected HashSet<Character> hashSet = new HashSet<Character>(6);
	protected List<String> listOfAlleles = new ArrayList<String>(10);

	protected List<Node> listOfLeavesWithAmbiguousSites = new ArrayList<Node>(100);
	protected HashMap<Character, Integer> charFreqCounter = new HashMap<Character, Integer>(10);

	protected HashMap<String, Integer> insertionFreqCounter = new HashMap<String, Integer>(10);
	protected HashMap<String, Integer> countryCounter = new HashMap<String, Integer>(20);

	protected HashMap<Character, Set<Character>> ambiguousSiteMap;

	/////////////////////////////////////////////
	// YDL: 就是从meta-info文件里面得到的
	protected Date presentTime = null; // The most recent collection date will be set as the present time.

	/**
	 * String earliestConsideredDateString转换成Date后
	 */
	protected Date earliestConsideredDate = null;//
	protected Date earlySampleDate = null;
	protected Date zeroTimePoint = null;

	/**
	 * 极大似然估计时的最早起始时间
	 */
	protected String earliestConsideredDateString = "01-10-2019"; // dd-MM-yyyy
	protected String earlySampleDateString = "31-01-2020"; // dd-MM-yyyy
	protected String zeroTimePointString = "01-12-2019"; // dd-MM-yyyy

	protected int maxNumOfConsideredDays = -1;// presentTime - earliestConsideredDateString

	protected int minBranchLengthInDays = 1;

	protected double[] bufferedMaxLogLs_newExposure;

	protected int[] bufferedEstBranchLengthOfNode_newExposure;

	protected double[] bufferedLogEq3Values_newExposure;

	protected double[] marginalProbabilities;

	protected double[] bufferedMaxLogLs_temp;
	protected double[] zeroProbabilities_temp;
	protected int[] zeroBranchLength_temp;

	protected DecimalFormat fiveDecimal = new DecimalFormat("0.00000");

	protected ClassOfAverageAndSummation classOfSummation_newExposure = null;

	protected TabulatedLogL_GivenBranchLength tabulatedLogL_GivenBranchLength = null;

	protected MersenneTwister64 random = new MersenneTwister64(Calendar.getInstance().getTime());

	public MainAnalysis() {

		ambiguousSiteMap = new HashMap<Character, Set<Character>>();

		ambiguousSiteMap.put('Y', new HashSet<>(Arrays.asList('C', 'T')));
		ambiguousSiteMap.put('R', new HashSet<>(Arrays.asList('A', 'G')));
		ambiguousSiteMap.put('W', new HashSet<>(Arrays.asList('A', 'T')));
		ambiguousSiteMap.put('S', new HashSet<>(Arrays.asList('G', 'C')));
		ambiguousSiteMap.put('K', new HashSet<>(Arrays.asList('T', 'G')));
		ambiguousSiteMap.put('M', new HashSet<>(Arrays.asList('A', 'C')));
		ambiguousSiteMap.put('D', new HashSet<>(Arrays.asList('A', 'G', 'T')));
		ambiguousSiteMap.put('V', new HashSet<>(Arrays.asList('A', 'G', 'C')));
		ambiguousSiteMap.put('H', new HashSet<>(Arrays.asList('A', 'T', 'C')));
		ambiguousSiteMap.put('B', new HashSet<>(Arrays.asList('T', 'G', 'C')));

		try {
			earliestConsideredDate = dateFormat.parse(earliestConsideredDateString);
			earlySampleDate = dateFormat.parse(earlySampleDateString);
			zeroTimePoint = dateFormat.parse(zeroTimePointString);

		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	protected void calculateMutRate4Genes(Node root_hcov19, HCoV19_GeneFactory hCoV19_GeneFactory) {

		List<Node> leaves = getLeafs(root_hcov19);

		List<Gene> listOfGenes = hCoV19_GeneFactory.getGeneList();

		int zeroPoint = getDiffDays(zeroTimePoint, presentTime); // 300 days before the present. It won't change the
																	// slope

		int numOfLeaves = leaves.size();

		int numOfGenes = listOfGenes.size();
		for (int geneIndex = 0; geneIndex < numOfGenes; geneIndex++) {
			Gene gene = listOfGenes.get(geneIndex);

			SimpleRegression regression = new SimpleRegression();

			for (int leafIndex = 0; leafIndex < numOfLeaves; leafIndex++) {
				Node leaf = leaves.get(leafIndex);
				int lineageSpecificMuts = countCuvMuts4OneGene(leaf, root_hcov19, gene);
				double xDays = zeroPoint - leaf.getDayIndex();

				regression.addData(xDays, lineageSpecificMuts);
			}

			double geneLength = gene.getLength();

			double mutRatePerDayPerGene = regression.getSlope();
			double mutRatePerSitePerYear = mutRatePerDayPerGene / geneLength * 365.0;

			gene.mutRatePerDayPerGene = mutRatePerDayPerGene;
			gene.mutRatePerSitePerYear = mutRatePerSitePerYear;

			System.out.println("Gene " + gene.name + " mutRatePerDayPerGene " + mutRatePerDayPerGene
					+ " mutRatePerSitePerYear " + mutRatePerSitePerYear);
		}
	}

	protected int countCuvMuts4OneGene(Node node, Node root_hcov19, Gene gene) {

		int lineageSpecificMuts = 0; // ignore the rec flagged.

		while (node != root_hcov19) {
			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int size = listOfMuts.size();

			for (int mutIndex = 0; mutIndex < size; mutIndex++) {
				Mutation mut = listOfMuts.get(mutIndex);
				if (!mut.isRecFlag()) {
					if (gene.contains(mut)) { // Because of overlapping genes, one mutation could be contained by two
												// genes.
						lineageSpecificMuts++;
					}
				}
			}

			node = node.getParent();
		}

		return lineageSpecificMuts;
	}

	protected double convertMutRatePerSitePerYear(double mutRatePerDayPerGenome) {
		double consideredLength = endPosOfConsideredRegionInRefGenome - startPosOfConsideredRegionInRefGenome + 1;
		double mutRatePerSitePerYear = mutRatePerDayPerGenome / consideredLength * 365.0;

		return mutRatePerSitePerYear;
	}

	protected int[] getDistributionOfInternalBranchLength() {

		int[] distribution = new int[200];

		getDistributionOfInternalBranchLength(root_hcov19, distribution);

		return distribution;
	}

	protected void getDistributionOfInternalBranchLength(Node node, int[] distribution) {

		int childCount = node.getChildCount();

		if (node != root_hcov19 && childCount > 0) {

			Node parent = node.getParent();
			int length = parent.getDayIndex() - node.getDayIndex();

			length = (length < distribution.length ? length : distribution.length - 1);

			distribution[length]++;
		}

		for (int i = 0; i < childCount; i++) {
			getDistributionOfInternalBranchLength(node.getChildAt(i), distribution);
		}
	}

	public boolean isBifurcating(Node node) {

		boolean bifurcating = true;

		int childCount = node.getChildCount();
		if (childCount > 2) {
			bifurcating = false;
		} else {
			for (int i = 0; i < childCount; i++) {

				if (!isBifurcating(node.getChildAt(i))) {
					bifurcating = false;
					break;
				}
			}
		}

		return bifurcating;
	}

	protected boolean isLeaf(Node node) {
		return (node.getChildCount() == 0);
	}

	protected void collapseInternalBranchWithoutMutations(Node node) {
		int numOfChildren = node.getChildCount();
		double numOfMuts = getNumOfMutsInOneBranch(node, true); // including recFlagOnes
		numOfChildren = node.getChildCount(); // to update the number of children

		if (numOfChildren > 0 && numOfMuts == 0 && node != root_hcov19) {

			Node parent = node.getParent();

			parent.removeChild(node);
			node.removeAllParent();

			for (int i = numOfChildren - 1; i >= 0; i--) {
				Node grandChild = node.getChildAt(i);

				grandChild.removeParent(node);
				node.removeChild(grandChild);

				parent.addChild(grandChild);
			}

			// The number of children may change after the collapse. So make sure it is the
			// updated one
			for (int i = 0; i < parent.getChildCount(); i++) {
				collapseInternalBranchWithoutMutations(parent.getChildAt(i));
			}
		} else {
			// The number of children may change after the collapse. So make sure it is the
			// updated one
			for (int i = 0; i < node.getChildCount(); i++) {
				collapseInternalBranchWithoutMutations(node.getChildAt(i));
			}
		}

	}

	protected Node clusterOfIdenticalSequences(List<Node> chosenLeafs) {
		int numOfChosenLeafs = chosenLeafs.size();
		if (numOfChosenLeafs <= 1)
			throw new IllegalArgumentException("The size of chosenLeafs must be more than or equal to 2.");

		// From the past to the present.
		QSort.QuickSort(chosenLeafs, 0, chosenLeafs.size() - 1);

		return clusterOfIdenticalSequencesInOneRegion(chosenLeafs);
	}

	protected Node clusterOfIdenticalSequencesInOneRegion(List<Node> sortedChosenLeafs) { // From the past to the
																							// present.

		int numOfChosenLeafs = -1;
		while ((numOfChosenLeafs = sortedChosenLeafs.size()) > 1) {

			List<Node> tempLeafs = new ArrayList<Node>(numOfChosenLeafs / 2 + 1);

			// To consider two lineages at one time
			for (int i = numOfChosenLeafs - 1; i > 0; i -= 2) {
				Node leaf01 = sortedChosenLeafs.get(i);
				Node leaf02 = sortedChosenLeafs.get(i - 1);

				Node parent = new DefaultNode();

				parent.addChild(leaf01);
				parent.addChild(leaf02);
				parent.setSize(leaf01.getSize() + leaf02.getSize());

				tempLeafs.add(parent);
			}

			if (numOfChosenLeafs % 2 == 1)
				tempLeafs.add(sortedChosenLeafs.get(0));

			sortedChosenLeafs = tempLeafs;
		}

		Node clusterRoot = sortedChosenLeafs.get(0);

		return clusterRoot;
	}

	/**
	 * Please note that the outgroups cannot be deleted.
	 * 
	 * @param seqName
	 */
	protected void deleteOneNode(Node targetNode) {
		if (isOutgroup(targetNode.getName()))
			throw new IllegalArgumentException("The outgroups cannot be deleted.");

		Node parent = targetNode.getParent();

		parent.removeChild(targetNode);
		targetNode.removeParent(parent);

		int remainedChildren = parent.getChildCount();

		if (remainedChildren == 1) {
			Node sisterLeaf = parent.getChildAt(0);

			parent.removeChild(sisterLeaf);
			sisterLeaf.removeParent(parent);

			Node grandparent = parent.getParent();

			grandparent.removeChild(parent);
			parent.removeParent(grandparent);

			grandparent.addChild(sisterLeaf);

			List<Mutation> listOfMuts_parent = (List<Mutation>) (parent.getBranch().getUserObject());

			List<Mutation> listOfMuts_sisterLeaf = (List<Mutation>) (sisterLeaf.getBranch().getUserObject());
			listOfMuts_sisterLeaf.addAll(listOfMuts_parent);
		}
	}

	protected Node getLeaf(List<Node> leaves, String seqName) {
		Node targetLeaf = null;
		int numOfLeaves = leaves.size();

		for (int i = 0; i < numOfLeaves; i++) {
			Node leaf = leaves.get(i);
			if (leaf.getName().equalsIgnoreCase(seqName)) {
				targetLeaf = leaf;
				break;
			}
		}

		return targetLeaf;
	}

	/**
	 * In the file, the first sequence will be the lead identifier. To see whether
	 * the pair is in the list, no need to compare the two sequences with the
	 * others.
	 * 
	 * IMPORTANT WARNING: Sequences EPI_ISL_402119 and EPI_ISL_406970 are exactly
	 * identical IMPORTANT WARNING: Sequences EPI_ISL_402119 and EPI_ISL_407313 are
	 * exactly identical
	 * 
	 * @param RAxML_output_fileName
	 */
	protected List<IdenticalSequences> lookForIdenticalSequences(String RAxML_output_fileName) {

		File RAxML_output_file = new File(RAxML_output_fileName);

		String line = null;
		int lineIndex = 0;

		List<IdenticalSequences> listOfIdenticalSequences = new ArrayList<IdenticalSequences>(100);
		listOfIdenticalSequences.add(new IdenticalSequences());

		try {
			FileReader fileReader = new FileReader(RAxML_output_file);
			LineNumberReader in = new LineNumberReader(fileReader);

			while ((line = in.readLine()) != null) {
				lineIndex++;

				line = line.trim();
				if (line.length() > 0) {

					if (line.indexOf("IMPORTANT WARNING:") == 0 && line.indexOf("Sequences") != -1
							&& line.indexOf("exactly identical") != -1) {
						StringTokenizer tokenizer = new StringTokenizer(line);
						tokenizer.nextToken(); // IMPORTANT
						tokenizer.nextToken(); // WARNING:
						tokenizer.nextToken(); // Sequences

						String accessionNumber01_leadIdentifier = tokenizer.nextToken();
						tokenizer.nextToken(); // and
						String accessionNumber02 = tokenizer.nextToken();

						int numOfIdenticalSequences = listOfIdenticalSequences.size();

						boolean added = false;
						for (int i = 0; i < numOfIdenticalSequences; i++) {
							IdenticalSequences identicalSequences = listOfIdenticalSequences.get(i);
							if (identicalSequences.isIdentical(accessionNumber01_leadIdentifier)) {
								added = identicalSequences.addNewIdenticalPair(accessionNumber01_leadIdentifier,
										accessionNumber02);
								break;
							}
						}

						if (!added) {
							IdenticalSequences identicalSequences = new IdenticalSequences();
							identicalSequences.addNewIdenticalPair(accessionNumber01_leadIdentifier, accessionNumber02);

							listOfIdenticalSequences.add(identicalSequences);
						}
					}

				}
			}

			fileReader.close();

		} catch (Exception e) {
			throw new IllegalAccessError(e.getMessage() + ": Please check Line" + lineIndex + ": " + line);
		}

		int numOfIdenticalSequences = listOfIdenticalSequences.size();

		System.out.println();
		for (int i = 0; i < numOfIdenticalSequences; i++) {
			IdenticalSequences identicalSequences = listOfIdenticalSequences.get(i);
			System.out.println(identicalSequences.toString());
		}

		return listOfIdenticalSequences;
	}

	public int getLengthOfConsideredGenome() {
		int length = endPosOfConsideredRegionInRefGenome - startPosOfConsideredRegionInRefGenome + 1;

		return length;
	}

	protected void clearBufferedMaxLogLs() {
		// src, srcPos, dest, destPos, length
		System.arraycopy(bufferedMaxLogLs_temp, 0, bufferedMaxLogLs_newExposure, 0, maxNumOfConsideredDays);

		System.arraycopy(zeroBranchLength_temp, 0, bufferedEstBranchLengthOfNode_newExposure, 0,
				maxNumOfConsideredDays);

		System.arraycopy(bufferedMaxLogLs_temp, 0, bufferedLogEq3Values_newExposure, 0, maxNumOfConsideredDays);

		System.arraycopy(zeroProbabilities_temp, 0, marginalProbabilities, 0, maxNumOfConsideredDays);
	}

	protected void clearTabulatedMaxLogLs(Node node) {
		int numOfChildren = node.getChildCount();

		node.getTabulatedMaxLogLs().clear();
		for (int i = 0; i < numOfChildren; i++) {
			clearTabulatedMaxLogLs(node.getChildAt(i));
		}
	}

	// In the 5' end of sequence, the start position is different. Therefore,
	protected int getPosOfFirstNucleotide(String seq) {
		int length = seq.length();

		int firstNucleotidePos = -1;
		for (int i = 0; i < length; i++) {

			char c = Character.toUpperCase(seq.charAt(i));
			if (c != indel && c != N_site) {
				firstNucleotidePos = i;
				break;
			}

		}

		return firstNucleotidePos;
	}

	/**
	 * In the 5' end of alignment, the first nucleotide position is different.
	 * Therefore, it returns the alignment position for each sequence.
	 * 
	 * Positions are 0-based.
	 */
	protected int[] getListAlignPosOfFirstNucleotide(List<String> sequences) {
		int sampleSize = sequences.size();
		int[] positions = new int[sampleSize];

		for (int i = 0; i < sampleSize; i++) {
			positions[i] = getPosOfFirstNucleotide(sequences.get(i));
		}

		return positions;
	}

	/**
	 * In the 3' end of alignment, the last nucleotide position is different.
	 * Therefore, it returns the alignment position for each sequence.
	 * 
	 * Positions are 0-based.
	 */
	protected int getPosOfLastNucleotide(String seq) {
		int length = seq.length();

		int lastNucleotidePos = -1;
		for (int i = length - 1; i >= 0; i--) {

			char c = Character.toUpperCase(seq.charAt(i));
			if (c != indel && c != N_site) {
				lastNucleotidePos = i;
				break;
			}

		}

		return lastNucleotidePos;
	}

	protected int[] getListPosOfLastNucleotide(List<String> sequences) {
		int sampleSize = sequences.size();
		int[] positions = new int[sampleSize];

		for (int i = 0; i < sampleSize; i++) {
			positions[i] = getPosOfLastNucleotide(sequences.get(i));
		}

		return positions;
	}

	protected String getReferenceGenome(List<String> seqNames, List<String> sequences) {
		return getAlignedGenome(seqNames, sequences, referenceGenomeID);
	}

	protected String getAlignedGenome(List<String> seqNames, List<String> sequences, String genomeName) {

		int numOfSequences = sequences.size();

		String outgroupGenome = null;

		for (int i = 0; i < numOfSequences; i++) {
			String seqName = seqNames.get(i);
			if (seqName.equalsIgnoreCase(genomeName)) {
				outgroupGenome = sequences.get(i);
				break;
			}
		}

		return outgroupGenome;
	}

	protected int getNumOfOutgroups(List<String> seqNames) {

		int numOfOutgroups = 0;

		for (int i = 0; i < seqNames.size(); i++) {
			String name = seqNames.get(i);

			if (isOutgroup(name)) {
				numOfOutgroups++;
			}
		}

		return numOfOutgroups;
	}

	protected Node readTree() throws Exception {
		String line = FileUtils.readFileToString(rerootedTreeFile);
		EvolNode decode = new egps.module.evoltree.treelightmodel.TreeDecoderLessMemory().decode(line);
		return evolNode2ThisNode(decode);
	}

	private Node evolNode2ThisNode(EvolNode evolNode) {
		Node ret = new DefaultNode();

		String name = evolNode.getName();
		if (name != null) {
			ret.setName(name);
		}
		ret.getBranch().setLength(evolNode.getLength());

		int childCount = evolNode.getChildCount();
		for (int i = 0; i < childCount; i++) {
			EvolNode child = evolNode.getChildAt(i);
			Node tt = evolNode2ThisNode(child);
			ret.addChild(tt);
		}

		return ret;
	}

	protected boolean associateVirusStrainWithLeaf(Node node, ReadVirusStrainsInfo virusStrainsInfo) {

		int numOfChildren = node.getChildCount();

		boolean successful = true;

		if (numOfChildren == 0) {
			String leafName = node.getName();
			if (!isOutgroup(leafName)) {

				VirusStrain virusStrain = virusStrainsInfo.getVirusStrain(leafName);

				if (virusStrain == null) {
					// throw new IllegalArgumentException(leafName + " cannot be found in the " +
					// dataInfoFileName);
					System.out.println(leafName + " cannot be found in the " + dataInfoFile);

					successful = false;
				} else {

					node.setVirusStrain(virusStrain);
					
					node.setDate( EGPSTimeUtil.localDate2Date(virusStrain.getCollectionDate()) );

					node.setNameID(virusStrain.index);

					int dayIndex = getDiffDays(node.getDate(), presentTime);
					node.setDayIndex(dayIndex);
				}
			}
		} else {

			for (int i = 0; i < numOfChildren; i++) {
				boolean good = associateVirusStrainWithLeaf(node.getChildAt(i), virusStrainsInfo);
				if (!good) {
					successful = false;
				}
			}
		}

		return successful;
	}

	protected void initialNodeID(Node node) {
		int numOfChildren = node.getChildCount();

		if (numOfChildren > 0) {
			int minChildID = Integer.MAX_VALUE;

			for (int i = 0; i < numOfChildren; i++) {
				Node child = node.getChildAt(i);
				initialNodeID(child);

				int childID = child.getNameID();
				minChildID = (minChildID < childID ? minChildID : childID);
			}

			node.setNameID(minChildID);
		}
	}

	/**
	 * Before calling this, initialNodeID(root_hcov19) first.
	 * 
	 * If it's a leaf, return CGB34 If it's an internal node, return CGB23.45
	 * 
	 * @title getID4CGB
	 * @createdDate 2021-01-17 14:45
	 * @lastModifiedDate 2021-01-17 14:45
	 * @author evolgen
	 * 
	 * @param internalNode
	 * @return
	 * @return String
	 */
	public String getID4CGB(Node node) {
		int numOfChildren = node.getChildCount();

		String id4CGB = null;
		if (numOfChildren > 1) {
			int firstMinChildID = Integer.MAX_VALUE;
			int secondMinChildID = Integer.MAX_VALUE;

			for (int i = 0; i < numOfChildren; i++) {
				Node child = node.getChildAt(i);

				int childID = child.getNameID();

				if (childID < firstMinChildID) {
					secondMinChildID = firstMinChildID;
					firstMinChildID = childID;
				} else if (childID < secondMinChildID) {
					secondMinChildID = childID;
				}
			}

			id4CGB = "CGB" + firstMinChildID + "." + secondMinChildID;
		} else { // should be a leaf
			id4CGB = "CGB" + node.getNameID();
		}

		return id4CGB;
	}

	protected void mergeZeroBranchInDays(Node node) {

		Date nodeDate = node.getDate();

		if (node.getChildCount() > 0 && nodeDate != null) {

			boolean foundZeroBranch = false;

			do {
				foundZeroBranch = false;

				for (int i = node.getChildCount() - 1; i >= 0; i--) {
					Node child = node.getChildAt(i);

					if (nodeDate.equals(child.getDate()) && child.getChildCount() > 0) {
						int numOfMuts = getNumOfMutsInOneBranch(child, true);
						if (numOfMuts > 0) {
							int numOfSNPs_recFlags = getNumOfSNPsInOneBranch(child, true);
							int numOfSNPs_noRecFlags = getNumOfSNPsInOneBranch(child, false);
							System.out.println("Error! NumOfMuts = " + numOfMuts + " ************* ");
							System.out.println("Error! numOfSNPs_recFlags = " + numOfSNPs_recFlags + " ************* ");
							System.out.println(
									"Error! numOfSNPs_noRecFlags = " + numOfSNPs_noRecFlags + " ************* ");
							System.out.println("Error in mergeZeroBranchInDays: node.getSize() = " + node.getSize()
									+ " " + dateFormat.format(nodeDate) + " ************* ");

							System.out.println("child.getSize() = " + child.getSize() + " child.getChildCount() = "
									+ child.getChildCount());

							List<Mutation> listOfMuts = (List<Mutation>) (child.getBranch().getUserObject());

							int size = listOfMuts.size();
							for (int mutIndex = 0; mutIndex < size; mutIndex++) {
								Mutation mut = listOfMuts.get(mutIndex);
								mut.print();
							}

							System.out.println();

							throw new IllegalArgumentException("Error in mergeZeroBranchInDays");
						}

						foundZeroBranch = true;

						System.out.println("mergeZeroBranchInDays: child.getSize() = " + child.getSize()
								+ " child.getChildCount() = " + child.getChildCount());

						node.removeChild(child);
						child.removeParent(node);

						// The number of children is always changing.
						for (int grandIndex = child.getChildCount() - 1; grandIndex >= 0; grandIndex--) {
							Node grandChild = child.getChildAt(grandIndex);

							child.removeChild(grandChild);
							grandChild.removeParent(child);

							node.addChild(grandChild);
						}
					}

				}
			} while (foundZeroBranch);

			if (node.getDayIndex() > node.getParent().getDayIndex()) {
				if (node.getParent() != null) {
					if (node.getParent().getDate() != null) {
						System.out.println("Parent date: " + dateFormat.format(node.getParent().getDate()));
						System.out.println("Child date: " + dateFormat.format(node.getDate()));

						throw new IllegalArgumentException("Error in mergeZeroBranchInDays");
					}
				}

			}

			for (int i = 0; i < node.getChildCount(); i++) {
				Node child = node.getChildAt(i);
				mergeZeroBranchInDays(child);
			}
		}
	}

	protected void swapNode(Node node) {

		int numOfChildren = node.getChildCount();

		List<Node> listOfChildren = new ArrayList<Node>(10);
		for (int i = 0; i < numOfChildren; i++) {
			Node child = node.getChildAt(i);
			listOfChildren.add(child);
		}

		node.removeAllChild();
		for (int i = 0; i < numOfChildren; i++) {
			Node child = listOfChildren.get(i);
			child.removeParent(node);
		}

		Node childWithMinSize = null;
		while (!listOfChildren.isEmpty()) {
			for (int i = 0; i < listOfChildren.size(); i++) {
				Node child = listOfChildren.get(i);
				if (childWithMinSize == null) {
					childWithMinSize = child;
				} else if (childWithMinSize.getSize() > child.getSize()) {
					childWithMinSize = child;
				}
			}

			listOfChildren.remove(childWithMinSize);
			node.addChild(childWithMinSize);

			childWithMinSize = null;
		}

		for (int i = 0; i < numOfChildren; i++) {
			Node child = node.getChildAt(i);
			swapNode(child);
		}
	}

	protected int calculateTimeOfMostRecentCommomAncestor(Node root_hcov19, double mutRatePerDay, int maxSNPs) {
		List<Node> leaves = getLeafs(root_hcov19);
		int numOfLeaves = leaves.size();

		int[] dayIndice = new int[numOfLeaves];
		int[] numOfSNPs = new int[numOfLeaves];

		boolean[] included = new boolean[numOfLeaves];

		int earliestCollectionDateIndex = 0;
		int numOfIgnored = 0;
		for (int i = 0; i < numOfLeaves; i++) {

			Node leaf = leaves.get(i);
			dayIndice[i] = leaf.getDayIndex();
			earliestCollectionDateIndex = (earliestCollectionDateIndex > dayIndice[i] ? earliestCollectionDateIndex
					: dayIndice[i]);

			numOfSNPs[i] = leaf.getNumOfMuts();

			Node ancestor = leaf.getParent();
			while (ancestor != root_hcov19) {
				numOfSNPs[i] += ancestor.getNumOfMuts();
				ancestor = ancestor.getParent();
			}

			included[i] = (numOfSNPs[i] < maxSNPs);

			if (!included[i]) {
				// String isolate = leaf.getVirusStrain().isolate;
				// Date collectionDate = leaf.getDate();

				numOfIgnored++;
				// System.out.println("***Ignored! " + "numOfSNPs[i] = " + numOfSNPs[i] + " i =
				// " + i + " " + leaf.getName() + " " + isolate + " " +
				// dateFormat.format(collectionDate));
			}
		}
		System.out.println("***maxSNPs = " + maxSNPs + " numOfIgnored = " + numOfIgnored
				+ " earliestCollectionDateIndex = " + earliestCollectionDateIndex);

		// double[] logLs = new double[maxNumOfConsideredDays -
		// earliestCollectionDateIndex];

		double maxLogL = -Double.MAX_VALUE;
		int estTmrcaIndex = -1;
		for (int tmrcaIndex = maxNumOfConsideredDays; tmrcaIndex > earliestCollectionDateIndex; tmrcaIndex--) {

			double logL = 0;
			for (int i = 0; i < numOfLeaves; i++) {

				if (included[i]) {
					logL += calculateLikelihood.getLogLikelihood(tmrcaIndex - dayIndice[i], mutRatePerDay,
							numOfSNPs[i]);
				}
			}

			if (maxLogL < logL) {
				maxLogL = logL;
				estTmrcaIndex = tmrcaIndex;
			}

		}

		return estTmrcaIndex;
	}

	protected void releaseUncessaryRecFlags(int minNumOfRecFlagPerBranch, Node node) {
		List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

		int size = listOfMuts.size();

		int leftBound = Integer.MAX_VALUE;
		int rightBound = 0;

		int numOfFlags = 0;
		for (int mutIndex = 0; mutIndex < size; mutIndex++) {
			Mutation mut = listOfMuts.get(mutIndex);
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

		if (numOfFlags >= minNumOfRecFlagPerBranch && spanInKb >= minSpanInKb && spanInKb <= maxSpanInKb) {
			// do nothing
			// 大于这个值就认为都是重组的，没有必要回复过去了！
		} else {
			for (int mutIndex = 0; mutIndex < size; mutIndex++) {
				Mutation mut = listOfMuts.get(mutIndex);
				if (mut.isRecFlag()) {
					mut.setRecFlag(false);
				}
			}
		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			Node child = node.getChildAt(i);
			releaseUncessaryRecFlags(minNumOfRecFlagPerBranch, child);
		}
	}

	protected void countBranchSpecificFreqOfRecFlags() {
		int maxCount = 20;

		int[] frequencies = new int[maxCount + 1];
		int[] spanCount = new int[maxCount + 1];

		countBranchSpecificFreqOfRecFlags(root_hcov19, maxCount, frequencies, spanCount);

		System.out.println();
		for (int i = 0; i < frequencies.length; i++) {
			System.out.println("numOfRecFlags = " + i + " freq = " + frequencies[i] + " spanInKb = " + i + " count = "
					+ spanCount[i]);
		}
		System.out.println();
	}

	protected void countBranchSpecificFreqOfRecFlags(Node node, int maxCount, int[] frequencies, int[] spanCount) {

		List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

		int size = listOfMuts.size();

		int leftBound = Integer.MAX_VALUE;
		int rightBound = 0;

		int numOfFlags = 0;
		for (int mutIndex = 0; mutIndex < size; mutIndex++) {
			Mutation mut = listOfMuts.get(mutIndex);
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

		int spanInKb = (rightBound - leftBound + 1) / 1000;

		if (numOfFlags > maxCount)
			numOfFlags = maxCount;
		if (spanInKb > maxCount)
			spanInKb = maxCount;

		if (size > 0) {
			frequencies[numOfFlags]++;
		}

		if (numOfFlags > 1) {
			spanCount[spanInKb]++;
		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			Node child = node.getChildAt(i);
			countBranchSpecificFreqOfRecFlags(child, maxCount, frequencies, spanCount);
		}
	}

	protected void checkNames(List<String> seqNames, List<Node> leaves) {
		int sizeOfSeqNames = seqNames.size();
		int sizeOfLeaves = leaves.size();

		for (int i = 0; i < sizeOfSeqNames; i++) {
			String seqName = seqNames.get(i);
			boolean found = false;
			for (int j = 0; j < sizeOfLeaves; j++) {
				Node leaf = leaves.get(j);
				if (leaf.getName().equalsIgnoreCase(seqName)) {
					found = true;
					break;
				}
			}

			if (!found) {
				System.out.println("Error! " + seqName + " cannot be found in the tree");
			}
		}

		for (int i = 0; i < sizeOfLeaves; i++) {
			Node leaf = leaves.get(i);
			boolean found = false;
			for (int j = 0; j < sizeOfSeqNames; j++) {
				String seqName = seqNames.get(j);
				if (leaf.getName().equalsIgnoreCase(seqName)) {
					found = true;
					break;
				}
			}

			if (!found) {
				System.out.println("Error! " + leaf.getName() + " cannot be found in the alignment");
			}
		}

	}

//	protected void minorAdjustTreeTopology(int sampleSize, int startAlignPos, int endAlignPos, List<Node> leaves,
//			List<Node> allNodes, List<String> seqNames, List<SequenceI> sequences, boolean[] outgoupMarks,
//			int[] listPosOfFirstNucleotide, int[] listPosOfLastNucleotide, List<Mutation> tempListOfMutations) {
//		Hartigan1973 hartigan1973 = new Hartigan1973();
//		hartigan1973.setTree(root);
//
//		int numOfLeaves = leaves.size();
//		int numOfNodes = allNodes.size();
//		for (int alignPos = startAlignPos; alignPos <= endAlignPos; alignPos++) {
//
//			// The outgroup is ignored.
//			boolean polymorphicSite = isPolymorphicSite(seqNames, sequences, outgoupMarks, alignPos, sampleSize, listPosOfFirstNucleotide, listPosOfLastNucleotide);
//
//			if (polymorphicSite) {
//				// The mutation position is 0-based, and presented as the align position. This
//				// is to handel insdels, and the position will be converted to the reference
//				// genome position later.
//				
//				handlingPolymorphicSite(refPos, numOfLeaves, leaves, numOfNodes, allNodes, positionConvertors, data_Sequences, hartigan1973, fastAccessIndice, listPosOfFirstNucleotidesForDataSet, listPosOfLastNucleotidesForDataSet, tempListOfMutations);
//			}
//		}
//
//		mergeDeletionsAndInserations(root);
//
//		inferN_allele_viaBackMuts(root_hcov19);
//
//		// Collapse internal branches with 0-mutation
//		collapseInternalBranchWithoutMutations(root_hcov19);
//
//		clusterBrothersWithSameMuts(root_hcov19);
//
//		// When building tree, the program usually does not take insdels into
//		// consideration. Therefore,
//		// two sequences shared one indel may not belong to one cluster in the input
//		// tree.
//		neighboredFalseBackInsdels(root_hcov19);
//
//		neighboredFalseBackInsertions(root_hcov19);
//
//		// neighboredSameMut(root_hcov19);
//
//		clearMutations(root_hcov19);
//	}

	protected void inferAmbiguousNucleotide(Node node) {

		if (node != root_hcov19) {
			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int sizeOfList = listOfMuts.size();

			for (int mutIndex = sizeOfList - 1; mutIndex >= 0; mutIndex--) {
				Mutation targetMut = listOfMuts.get(mutIndex);

				String ancestralAllele = targetMut.ancestralAllele;
				String derivedAllele = targetMut.derivedAllele;

				if (ancestralAllele.length() == 1 && derivedAllele.length() == 1) {
					boolean notMutation = false;

					char ancestralChar = ancestralAllele.charAt(0);
					char derivedChar = derivedAllele.charAt(0);

					boolean ambiguousAncestralAllele = Nucleotide.isAmbiguous(ancestralChar);
					boolean ambiguousDerivedAllele = Nucleotide.isAmbiguous(derivedChar);

					if (ambiguousAncestralAllele && ambiguousDerivedAllele) { // R -> Y
						// Both alleles are ambiguous..... Not considered as a mutation in this case
						notMutation = true;
					} else if (ambiguousAncestralAllele && (!ambiguousDerivedAllele)) { // R(A/G) -> A or Y(C/T) -> A

						char[] unpackedChars = Nucleotide.unpack(ancestralChar); // lower cases

						// R(A/G) -> A, not a mutation
						// Y(C/T) -> A, it's a mutation
						boolean found = false;
						for (int i = 0; i < unpackedChars.length; i++) {
							if (unpackedChars[i] == Character.toLowerCase(derivedChar)) {
								found = true;
								break;
							}
						}

						if (found) {
							notMutation = true;
						}
					} else if ((!ambiguousAncestralAllele) && ambiguousDerivedAllele) {

						char[] unpackedChars = Nucleotide.unpack(derivedChar); // lower cases

						// A -> R(A/G), not a mutation
						// A -> Y(C/T), it's a mutation
						boolean found = false;
						for (int i = 0; i < unpackedChars.length; i++) {
							if (unpackedChars[i] == Character.toLowerCase(ancestralChar)) {
								found = true;
								break;
							}
						}

						if (found) {
							notMutation = true;
						} else {

							if (node.getSize() == 1) { // it's a leaf

								if (unpackedChars.length > 0) {
									char chosenDerivedChar = Character.toUpperCase(unpackedChars[0]);
									if (ancestralChar != chosenDerivedChar) {
										// To double-check
										targetMut.setInfoOfMutation(targetMut.getPosition(), ancestralChar,
												chosenDerivedChar);
									}
								}
							}
						}
					}

					if (notMutation) {
						listOfMuts.remove(mutIndex);
					}
				}
			}
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			inferAmbiguousNucleotide(node.getChildAt(i));
		}
	}

	protected void inferN_allele_viaBackMuts(Node node) {
		if (node != root_hcov19) {
			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int sizeOfList = listOfMuts.size();

			for (int mutIndex = 0; mutIndex < sizeOfList; mutIndex++) {

				Mutation targetMut = listOfMuts.get(mutIndex);
				if (targetMut.isInsertion()) {

					if (targetMut.derivedAllele.indexOf("N") != -1) {

						int targetPos = targetMut.getPosition();
						boolean foundBackMut = false;

						Node parent = node.getParent();
						while (parent != root_hcov19 && (!foundBackMut)) {

							List<Mutation> listOfParentMuts = (List<Mutation>) (parent.getBranch().getUserObject());
							int sizeOfParentList = listOfParentMuts.size();

							for (int mutParentIndex = 0; mutParentIndex < sizeOfParentList; mutParentIndex++) {
								Mutation mut = listOfParentMuts.get(mutParentIndex);

								if (mut.getPosition() == targetPos && mut.isDeletion()) {

									foundBackMut = true;

									if (mut.ancestralAllele.indexOf("N") == -1
											&& mut.ancestralAllele.length() == targetMut.derivedAllele.length()) {
										targetMut.derivedAllele = mut.ancestralAllele;

										break;
									}

								}
							}

							parent = parent.getParent();
						}

					}

				}
			}
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			inferN_allele_viaBackMuts(node.getChildAt(i));
		}
	}

	protected void checkTwoParentCase(Node node) {
		if (node.getParentCount() > 1) {
			System.out.println("*********node.getParentCount() = " + node.getParentCount());
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			checkTwoParentCase(node.getChildAt(i));
		}
	}

//	protected void mergeZeroBranchLengthAccordingToTree(Node node, double threshold4ZeroBranch, int[] results4MergeZeroBranchLengthAccordingToTree) {
//		int numOfChildren = node.getChildCount();
//
//		double branchLength = node.getBranch().getLength();
//
//		if (numOfChildren > 0 && branchLength < threshold4ZeroBranch && node != root_hcov19 && node != root) {
//
//			results4MergeZeroBranchLengthAccordingToTree[0]++;
//			// System.out.println("Removed a zero branch: node.size = " + node.getSize() + "
//			// length = " + branchLength);
//
//			Node parent = node.getParent();
//			parent.removeChild(node);
//
//			List<Node> listOfChildren = new ArrayList<>(numOfChildren);
//			for (int i = numOfChildren - 1; i >= 0; i--) {
//				Node grandChild = node.getChildAt(i);
//
//				node.removeChild(grandChild);
//				parent.addChild(grandChild);
//
//				listOfChildren.add(grandChild);
//			}
//
//			for (int i = 0; i < numOfChildren; i++) {
//				Node child = listOfChildren.get(i);
//				mergeZeroBranchLengthAccordingToTree(child, threshold4ZeroBranch, results4MergeZeroBranchLengthAccordingToTree);
//			}
//		} else {
//			List<Node> listOfChildren = new ArrayList<>(numOfChildren);
//			for (int i = 0; i < node.getChildCount(); i++) {
//				listOfChildren.add(node.getChildAt(i));
//			}
//
//			// The child could be removed, so the order of children may get changed here. So it's not correct to use the function of getChildAt().
//			for (int i = 0; i < listOfChildren.size(); i++) {
//				mergeZeroBranchLengthAccordingToTree(listOfChildren.get(i), threshold4ZeroBranch, results4MergeZeroBranchLengthAccordingToTree);
//			}
//		}
//
//	}

	protected void mergeZeroBranchLengthAccordingToTree(Node node, double threshold4ZeroBranch,
			int[] results4MergeZeroBranchLengthAccordingToTree) {
		int numOfGrandChildren = node.getChildCount();

		List<Node> listOfGrandChildren = new ArrayList<>(numOfGrandChildren);
		for (int i = 0; i < numOfGrandChildren; i++) {
			listOfGrandChildren.add(node.getChildAt(i));
		}

		double branchLength = node.getBranch().getLength();

		if (numOfGrandChildren > 0 && branchLength < threshold4ZeroBranch && node != root_hcov19 && node != root) {

			int numOfZeroChild = 0;
			int numOfNonZeroChild = 0;

			for (int i = 0; i < numOfGrandChildren; i++) {
				Node grandChild = node.getChildAt(i);
				double grandChildBranchLength = grandChild.getBranch().getLength();

				if (grandChildBranchLength < threshold4ZeroBranch) {
					numOfZeroChild++;
				} else {
					numOfNonZeroChild++;
				}
			}

			if (numOfNonZeroChild == 0) {
				// All grand child is 0 in branch length.

				Node parent = node.getParent();
				int numOfChildrenOfParent = parent.getChildCount();

				int numOfZeroSisterOfNode = 0;
				for (int i = 0; i < numOfChildrenOfParent; i++) {
					Node sisterOfNode = parent.getChildAt(i);
					double sisterOfNodeBranchLength = sisterOfNode.getBranch().getLength();

					if (sisterOfNodeBranchLength < threshold4ZeroBranch) {
						numOfZeroSisterOfNode++;
					}
				}

				if (numOfZeroSisterOfNode == numOfChildrenOfParent) {

					results4MergeZeroBranchLengthAccordingToTree[0]++;

					parent.removeChild(node);

					for (int i = numOfGrandChildren - 1; i >= 0; i--) {
						Node grandChild = node.getChildAt(i);

						node.removeChild(grandChild);
						parent.addChild(grandChild);
					}
				}

			} else {
				if ((numOfZeroChild == 0) || (numOfZeroChild == 1 && numOfNonZeroChild > 0)) {

					results4MergeZeroBranchLengthAccordingToTree[0]++;
					// System.out.println("Removed a zero branch: node.size = " + node.getSize() + "
					// length = " + branchLength);

					Node parent = node.getParent();
					parent.removeChild(node);

					List<Node> listOfGrandChild = new ArrayList<>(numOfGrandChildren);
					for (int i = numOfGrandChildren - 1; i >= 0; i--) {
						Node grandChild = node.getChildAt(i);

						node.removeChild(grandChild);
						parent.addChild(grandChild);

						listOfGrandChild.add(grandChild);
					}

				} else {
					results4MergeZeroBranchLengthAccordingToTree[0]++;
					Node parent = node.getParent();

					for (int i = numOfGrandChildren - 1; i >= 0; i--) {
						Node grandChild = node.getChildAt(i);
						double grandChildBranchLength = grandChild.getBranch().getLength();

						if (grandChildBranchLength >= threshold4ZeroBranch) {
							// Non-zero branch

							node.removeChild(grandChild);
							parent.addChild(grandChild);
						}
					}

				}
			}

		}

		for (int i = 0; i < numOfGrandChildren; i++) {
			mergeZeroBranchLengthAccordingToTree(listOfGrandChildren.get(i), threshold4ZeroBranch,
					results4MergeZeroBranchLengthAccordingToTree);
		}

	}

	protected void countNonZeroBranchAccordingToTree(Node node, double threshold4ZeroBranch,
			int[] results4MergeZeroBranchLengthAccordingToTree) {
		int numOfChildren = node.getChildCount();

		double branchLength = node.getBranch().getLength();
		if (numOfChildren > 0 && branchLength < threshold4ZeroBranch && node != root_hcov19) {

		} else {
			if (node != root_hcov19) {
				results4MergeZeroBranchLengthAccordingToTree[1]++;
			}

		}

		for (int i = 0; i < node.getChildCount(); i++) {
			countNonZeroBranchAccordingToTree(node.getChildAt(i), threshold4ZeroBranch,
					results4MergeZeroBranchLengthAccordingToTree);
		}
	}

	protected void countKeptBranchAccordingToTree(Node node, int[] results4MergeZeroBranchLengthAccordingToTree) {
		// int numOfChildren = node.getChildCount();

		if (node != root_hcov19) {
			results4MergeZeroBranchLengthAccordingToTree[2]++;
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			countKeptBranchAccordingToTree(node.getChildAt(i), results4MergeZeroBranchLengthAccordingToTree);
		}
	}

	protected void recordNodesWithSplitMoreThan(Node node, int minNumOfChildren,
			List<Integer> listOnNodeWithSplitMoreThanTen) {
		int numOfChildren = node.getChildCount();

		if (numOfChildren >= minNumOfChildren) {
			listOnNodeWithSplitMoreThanTen.add(numOfChildren);
		}

		for (int i = 0; i < numOfChildren; i++) {
			recordNodesWithSplitMoreThan(node.getChildAt(i), minNumOfChildren, listOnNodeWithSplitMoreThanTen);
		}
	}

	protected void summaryMajorSplits() {
		int minNumOfChildrenRecorded = 10;
		List<Integer> listOnNodeWithSplitMoreThanTen = new ArrayList<Integer>(1000);
		recordNodesWithSplitMoreThan(root_hcov19, minNumOfChildrenRecorded, listOnNodeWithSplitMoreThanTen);

		int[] recordedNumOfSplits = new int[listOnNodeWithSplitMoreThanTen.size()];
		for (int i = 0; i < listOnNodeWithSplitMoreThanTen.size(); i++)
			recordedNumOfSplits[i] = listOnNodeWithSplitMoreThanTen.get(i);
		QSort.sort(recordedNumOfSplits);

		System.out.print("Nodes with more than " + minNumOfChildrenRecorded + " split: ");
		for (int i = recordedNumOfSplits.length - 1; i >= 0; i--) {
			System.out.print(recordedNumOfSplits[i] + " ");
		}
		System.out.println();
	}

	protected boolean removeStrain(String viralStrain, List<String> seqNames, List<String> sequences) {
		boolean found = false;
		int numOfSeqs = seqNames.size();

		for (int i = 0; i < numOfSeqs; i++) {
			String name = seqNames.get(i);

			if (name.equalsIgnoreCase(viralStrain)) {
				seqNames.remove(i);
				sequences.remove(i);

				found = true;
				break;
			}
		}

		if (found) {
			List<Node> leaves = ga.getLeaves();

			Node targetLeaf = getLeaf(leaves, viralStrain);
			deleteOneNode(targetLeaf);
		}

		return found;
	}

	protected int[][] getFastAccessIndice(List<Node> leaves, int numOfAlignmentFiles, List<String>[] data_SeqNames) {
		int numOfLeaves = leaves.size();

		int[][] fastAccessIndice = new int[numOfLeaves][];

		boolean error = false;
		for (int leafIndex = 0; leafIndex < numOfLeaves; leafIndex++) {
			Node leaf = leaves.get(leafIndex);
			String leafName = leaf.getName();

			int[] indice = new int[2]; // dataIndex, localIndex
			indice[0] = -1;

			for (int dataIndex = 0; dataIndex < numOfAlignmentFiles; dataIndex++) {

				boolean found = false;
				List<String> seqNames = data_SeqNames[dataIndex];
				for (int i = 0; i < seqNames.size(); i++) {
					if (leafName.equals(seqNames.get(i))) {
						indice[0] = dataIndex;
						indice[1] = i;

						found = true;
						break;
					}
				}

				if (found)
					break;
			}

			if (indice[0] == -1) {
				System.out.println("Error! " + leafName + " cannot be found in the alignment files.");
				error = true;
			}

			fastAccessIndice[leafIndex] = indice;
		}

		if (error) {
			throw new IllegalArgumentException(
					"Error! A number of lineages in the tree cannot be found in the alignment files.");
		}

		return fastAccessIndice;
	}

	public void analysis() {

		Date currentDate = Calendar.getInstance().getTime();
		System.out.println("Program was started at " + detailedDateFormat.format(currentDate));

		long startTime = Calendar.getInstance().getTimeInMillis();

		try {
			int numOfAlignmentFiles = alignmentFiles.length;

			@SuppressWarnings("unchecked")
			List<String>[] data_Sequences = new LinkedList[numOfAlignmentFiles];
			@SuppressWarnings("unchecked")
			List<String>[] data_SeqNames = new LinkedList[numOfAlignmentFiles];

			int[] alignLengths = new int[numOfAlignmentFiles];
			int[] sampleSizes = new int[numOfAlignmentFiles];

			FastaParser fastaRefGenomeParser = new FastaParser(refGenomeFile);

			fastaRefGenomeParser.parse();

			refGenome = fastaRefGenomeParser.getSeqElements().getSequenceI(0);

			for (int dataIndex = 0; dataIndex < numOfAlignmentFiles; dataIndex++) {
				File alignmentFile = alignmentFiles[dataIndex];

				LinkedHashMap<String, String> readFastaDNASequence = EGPSFastaReader.readFastaDNASequence(alignmentFile,
						false, false);

				List<String> sequences = new LinkedList<>();
				List<String> seqNames = new LinkedList<>();

				Set<Entry<String, String>> entrySet = readFastaDNASequence.entrySet();

				for (Entry<String, String> entry : entrySet) {
					seqNames.add(entry.getKey());
					sequences.add(entry.getValue());
				}
				data_Sequences[dataIndex] = sequences;
				data_SeqNames[dataIndex] = seqNames;

				int alignLength = sequences.get(0).length();
				int sampleSize = sequences.size();

				alignLengths[dataIndex] = alignLength;
				sampleSizes[dataIndex] = sampleSize;
			}

			virusStrainsInfo.setFile(dataInfoFile);
			virusStrainsInfo.loadVirusStrainsInfo();

			alignedRefGenomes = new String[numOfAlignmentFiles];
			alignedMRCA_Genomes = new String[numOfAlignmentFiles];
			for (int dataIndex = 0; dataIndex < numOfAlignmentFiles; dataIndex++) {
				alignedRefGenomes[dataIndex] = getReferenceGenome(data_SeqNames[dataIndex], data_Sequences[dataIndex]);
				alignedMRCA_Genomes[dataIndex] = alignedRefGenomes[dataIndex]; // In this case, the reference sequence
																				// is the same with the ancestral
																				// sequence.

				if (alignedRefGenomes[dataIndex] == null) {
					throw new IllegalArgumentException("Error! The reference genome " + referenceGenomeID
							+ " cannot be found in the alignment: " + alignmentFiles[dataIndex]);
				}
			}

			Node root = readTree();
			ga.setGenealogy(root, true);

			setTree(root);

			for (int i = 0; i < blackListOfViralStrains.length; i++) {
				String strainToBeRemoved = blackListOfViralStrains[i];

				for (int dataIndex = 0; dataIndex < numOfAlignmentFiles; dataIndex++) {

					if (removeStrain(strainToBeRemoved, data_SeqNames[dataIndex], data_Sequences[dataIndex])) {
						System.out.println(
								"Note: " + strainToBeRemoved + " was removed from the alignment and the tree....");
						break;
					}
				}
			}

			double zeroBranchFactor = 5;
			// double threshold4ZeroBranch = 1.0d / (double) (zeroBranchFactor *
			// (endPosOfConsideredRegionInRefGenome - startPosOfConsideredRegionInRefGenome
			// + 1));
			double threshold4ZeroBranch = 1.0d / (double) zeroBranchFactor; // The branch length is given as the number
																			// of nucleotide difference
			System.out.println("zeroBranchFactor = " + zeroBranchFactor);

			System.out.println("threshold4ZeroBranch = " + threshold4ZeroBranch);
			int[] results4MergeZeroBranchLengthAccordingToTree = new int[3]; // removed, NonZeroInternalNodesPlusLeafs,
																				// kept

			int premoved = -1;
			while (premoved != results4MergeZeroBranchLengthAccordingToTree[0]) {
				premoved = results4MergeZeroBranchLengthAccordingToTree[0];

				mergeZeroBranchLengthAccordingToTree(root_hcov19, threshold4ZeroBranch,
						results4MergeZeroBranchLengthAccordingToTree);

				System.out.println("premoved = " + premoved + " currentRemoved zero branches = "
						+ results4MergeZeroBranchLengthAccordingToTree[0]);
			}

			countNonZeroBranchAccordingToTree(root_hcov19, threshold4ZeroBranch,
					results4MergeZeroBranchLengthAccordingToTree);
			countKeptBranchAccordingToTree(root_hcov19, results4MergeZeroBranchLengthAccordingToTree);

			int numOfRemovedZeroBranches = results4MergeZeroBranchLengthAccordingToTree[0];
			int numOfNonZeroInternalNodesPlusLeafs = results4MergeZeroBranchLengthAccordingToTree[1];
			int numOfKeptBranches = results4MergeZeroBranchLengthAccordingToTree[2];
			System.out.println();
			System.out.println("numOfRemovedZeroInternalBranches = " + numOfRemovedZeroBranches
					+ " numOfNonZeroInternalNodesPlusLeafs = " + numOfNonZeroInternalNodesPlusLeafs
					+ " numOfKeptBranches = " + numOfKeptBranches);

			summaryMajorSplits();

			System.out.println("The tree has been inputed, and root.size = " + root.getSize() + " root_hcov19.size = "
					+ root_hcov19.getSize());
			System.out.println();

			
			presentTime = EGPSTimeUtil.localDate2Date(virusStrainsInfo.getMostRecentCollectionDate());
			maxNumOfConsideredDays = getDiffDays(earliestConsideredDate, presentTime);
			bufferedMaxLogLs_newExposure = new double[maxNumOfConsideredDays];

			bufferedEstBranchLengthOfNode_newExposure = new int[maxNumOfConsideredDays];

			bufferedLogEq3Values_newExposure = new double[maxNumOfConsideredDays];

			marginalProbabilities = new double[maxNumOfConsideredDays];

			bufferedMaxLogLs_temp = new double[maxNumOfConsideredDays];
			for (int i = 0; i < maxNumOfConsideredDays; i++)
				bufferedMaxLogLs_temp[i] = lowestBoundOfLogL;

			zeroBranchLength_temp = new int[maxNumOfConsideredDays];
			zeroProbabilities_temp = new double[maxNumOfConsideredDays];
			for (int i = 0; i < maxNumOfConsideredDays; i++) {
				zeroProbabilities_temp[i] = 0;
				zeroBranchLength_temp[i] = 0;
			}

			classOfSummation_newExposure = new ClassOfAverageAndSummation(maxNumOfConsideredDays);

			/////////////////////////////////////////////
			// Finished to input the data
			/////////////////////////////////////////////

			boolean successful = associateVirusStrainWithLeaf(root_hcov19, virusStrainsInfo);
			if (!successful) {
				throw new IllegalArgumentException("Some seq information cannot be found in the " + dataInfoFile);
			}

			initialNodeID(root_hcov19);
			String CGB4Root = getID4CGB(root_hcov19);
			System.out.println("Example: CGB4Root = " + CGB4Root);

			hCoV19_GeneFactory = new HCoV19_GeneFactory();

			PositionConvertor[] positionConvertors = new PositionConvertor[numOfAlignmentFiles];
			for (int dataIndex = 0; dataIndex < numOfAlignmentFiles; dataIndex++) {
				PositionConvertor positionConvertor = new PositionConvertor();
				positionConvertor.setData(new StringBuffer(alignedRefGenomes[dataIndex]));
				positionConvertors[dataIndex] = positionConvertor;
			}

			int refGenomeLength = positionConvertors[0].convertAlignPos2RefGenomePos(alignLengths[0] - 1) + 1;
			System.out.println("referenceGenome: " + referenceGenomeID
					+ " | The length of ref genome in the alignment: " + refGenomeLength);

			if (refGenomeLength != referenceGenomeSize) {
				System.out.println();
				throw new IllegalArgumentException("Error! refGenomeLength is " + refGenomeLength + ", not equal to "
						+ referenceGenomeSize + ". Please use the complete alignment.");
			}

			// startAlignPos: 0-based, inclusive
			int[] startAlignPositions = new int[numOfAlignmentFiles];
			// endAlignPos: 0-based, inclusive
			int[] endAlignPositions = new int[numOfAlignmentFiles];

			int[][] listPosOfFirstNucleotidesForDataSet = new int[numOfAlignmentFiles][];
			int[][] listPosOfLastNucleotidesForDataSet = new int[numOfAlignmentFiles][];

			for (int dataIndex = 0; dataIndex < numOfAlignmentFiles; dataIndex++) {
				PositionConvertor positionConvertor = positionConvertors[dataIndex];

				int startAlignPos = positionConvertor
						.convertRefGenomePos2AlignPos(startPosOfConsideredRegionInRefGenome - 1);
				int endAlignPos = positionConvertor
						.convertRefGenomePos2AlignPos(endPosOfConsideredRegionInRefGenome - 1);

				startAlignPositions[dataIndex] = startAlignPos;
				endAlignPositions[dataIndex] = endAlignPos;

				int[] listPosOfFirstNucleotide = getListAlignPosOfFirstNucleotide(data_Sequences[dataIndex]);
				int[] listPosOfLastNucleotide = getListPosOfLastNucleotide(data_Sequences[dataIndex]);

				listPosOfFirstNucleotidesForDataSet[dataIndex] = listPosOfFirstNucleotide;
				listPosOfLastNucleotidesForDataSet[dataIndex] = listPosOfLastNucleotide;
			}

			List<Mutation> tempListOfMutations = new ArrayList<Mutation>(1000);

			List<Node> leaves = getLeafs(root_hcov19); // Not including the two outgroups
			List<Node> allNodes = getAllNodes(root_hcov19);

			Node refViralLeaf = getLeaf(leaves, referenceGenomeID);
			while (refViralLeaf.getParent() != null) {
				double branchLength = refViralLeaf.getBranch().getLength();
				System.out.println("branchLength = " + branchLength + " size = " + refViralLeaf.getSize());

				refViralLeaf = refViralLeaf.getParent();
			}

			int[][] fastAccessIndice = getFastAccessIndice(leaves, numOfAlignmentFiles, data_SeqNames);

			minorAdjustTreeTopology(positionConvertors, data_Sequences, listPosOfFirstNucleotidesForDataSet,
					listPosOfLastNucleotidesForDataSet, fastAccessIndice, leaves, allNodes, tempListOfMutations);

			// =================使用Hartigan1973的方法进行突变推断==================
			Hartigan1973 hartigan1973 = new Hartigan1973();
			hartigan1973.setTree(root_hcov19);

			allNodes = getAllNodes(root_hcov19);

			int numOfLeaves = leaves.size();
			int numOfNodes = allNodes.size();

			// startPosOfConsideredRegionInRefGenome = 100; // 1-based, inclusive
			// endPosOfConsideredRegionInRefGenome = 29800; // 1-based, inclusive
			for (int refPos = startPosOfConsideredRegionInRefGenome
					- 1; refPos < endPosOfConsideredRegionInRefGenome; refPos++) {
				// 对每一个位点进行推断
				analysisOneRefPos(refPos, refPos + 1, numOfLeaves, leaves, numOfNodes, allNodes, positionConvertors,
						data_Sequences, hartigan1973, fastAccessIndice, listPosOfFirstNucleotidesForDataSet,
						listPosOfLastNucleotidesForDataSet, tempListOfMutations);
			}

			// =================deletion和inseration的合并=========================
			mergeDeletionsAndInserations(root_hcov19);

			System.out.println("mergeDeletionsAndInserations was finished");

			// ====================模糊碱基的推断======================
			inferAmbiguousNucleotide(root_hcov19);

			System.out.println("inferAmbiguousNucleotide was finished");

			// ======================添加重组标签==========================
			// Mark recFlag.
			preMarkRecFlag();

			releaseUncessaryRecFlags(minNumOfRecFlagPerBranch, root_hcov19);

			System.out.println("releaseUncessaryRecFlags was finished");

			// 信息输出
			printMutations();

			// 信息输出
			countBranchSpecificFreqOfRecFlags();

			// In the current version, I recorded all mutations, including indels, and with
			// or without flags.
			recordNumOfMuts(root_hcov19);

			summaryMutations(root_hcov19);

			// To clear the memory
			for (int dataIndex = 0; dataIndex < numOfAlignmentFiles; dataIndex++) {
				data_Sequences[dataIndex] = null;
			}
			System.gc();

			ga.setGenealogy(root, true); // Since the tree has been changed, it rebuilds the size of nodes

			double mutRatePerDayPerGenome = estimateMutRate(root_hcov19);
			System.out.println("mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);

			// ==============开始极大似然估计，使用的是TreeTime的方法================

			// 新建一个计算似然值的方法
			calculateLikelihood = new CalculateLikelihood();
			calculateLikelihood.setParameters(maxNumOfConsideredDays, mutRatePerDayPerGenome);

			// 计算该部分所用时间
			long presentTime = Calendar.getInstance().getTimeInMillis();
			long cost = presentTime - startTime;
			int takenMin = (int) (cost / 60000);
			System.out.println("The partial analysis took " + takenMin + " mins.");

			// 新建一个估计极大似然值过程中要用到的存储表格类
			tabulatedLogL_GivenBranchLength = new TabulatedLogL_GivenBranchLength(maxNumOfConsideredDays,
					mutRatePerDayPerGenome, calculateLikelihood);

			clearTabulatedMaxLogLs(root_hcov19);

			ga.setGenealogy(root, true);

			currentDate = Calendar.getInstance().getTime();
			System.out.println("initialTabulatedMaxLogLs_MultiSplit() " + " " + detailedDateFormat.format(currentDate));

			initialTabulatedMaxLogLs_MultiSplit(root_hcov19);

			/////////////////////////////////////////////////////
			currentDate = Calendar.getInstance().getTime();
			System.out.println("circle-01 " + detailedDateFormat.format(currentDate));

			presetEstimatedDate_MultiSplit(root_hcov19);
			bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
			summaryMajorSplits();

			System.out.println("circle-01 was finished");

			/////////////////////////////////////////////////////
			currentDate = Calendar.getInstance().getTime();
			System.out.println("circle-02 " + detailedDateFormat.format(currentDate));

			presetEstimatedDate_MultiSplit(root_hcov19);
			bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
			summaryMajorSplits();

			System.out.println("circle-02 was finished");

			/////////////////////////////////////////////////////
			currentDate = Calendar.getInstance().getTime();
			System.out.println("circle-03 " + detailedDateFormat.format(currentDate));

			presetEstimatedDate_MultiSplit(root_hcov19);
			bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
			summaryMajorSplits();

			System.out.println("circle-03 was finished");

			/////////////////////////////////////////////////////
			presetEstimatedDate_MultiSplit(root_hcov19);
			bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
			summaryMajorSplits();

			System.out.println("circle-04 was finished");
			/////////////////////////////////////////////////////
			ga.setGenealogy(root, true);

			clearTabulatedMaxLogLs(root_hcov19);

			initialTabulatedMaxLogLs(root_hcov19);

			// setEstimatedDate(root_hcov19, mutRatePerDayPerGenome);  // skip time inference here; it is inferred later by DetachLeavesAndNodesQuicklyCLI -infer

			// =============天数为0的枝进行合并==============
			mergeZeroBranchInDays(root_hcov19);

			swapNode(root_hcov19);

			double logL_tree = calculateLogL4Tree(root_hcov19, mutRatePerDayPerGenome);

			int numOfMuts_final = getNumOfMutsInTheTree(root_hcov19);
			double treeLength = getTreeLengthInDays(root_hcov19);

			double avgMutRate01 = numOfMuts_final / treeLength;
			System.out.println("numOfMuts " + numOfMuts_final + " treeLength " + treeLength + " " + avgMutRate01
					+ " per day per genome");

			double mutRatePerSitePerYear_temp = convertMutRatePerSitePerYear(avgMutRate01);
			System.out.println("mutRatePerSitePerYear_temp = " + mutRatePerSitePerYear_temp);

			System.out.println("logL_tree " + logL_tree);
			System.out.println();

			// ==============计算每个基因的突变速率=============
			calculateMutRate4Genes(root_hcov19, hCoV19_GeneFactory);

			List<Node> nodes_hcov19 = getAllNodes(root_hcov19);

			// 将突变速率转换成PerSitePerYear
			double mutRatePerSitePerYear = convertMutRatePerSitePerYear(mutRatePerDayPerGenome);
			System.out.println("Recorded: mutRatePerSitePerYear = " + mutRatePerSitePerYear
					+ " mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);

			// ===============生成接口文件======================
			CreateStandardDataFiles createStandardDataFiles = new CreateStandardDataFiles();
			createStandardDataFiles.setRoot(root, root_hcov19, nodes_hcov19);
			createStandardDataFiles.setHCoV19_GeneFactory(hCoV19_GeneFactory);
			createStandardDataFiles.setAnalyzedRegion(startPosOfConsideredRegionInRefGenome,
					endPosOfConsideredRegionInRefGenome);
			createStandardDataFiles.setGenomeWideMutRate(mutRatePerSitePerYear);

			createStandardDataFiles.create();

			hCoV19_GeneFactory.print();

			presentTime = Calendar.getInstance().getTimeInMillis();
			cost = presentTime - startTime;
			takenMin = (int) (cost / 60000);
			System.out.println("The analysis took " + takenMin + " mins.");

		} catch (Exception e) {
			e.printStackTrace();
			throw new IllegalArgumentException(e.getMessage());
		}
	}

	protected void minorAdjustTreeTopology(PositionConvertor[] positionConvertors, List<String>[] data_Sequences,
			int[][] listPosOfFirstNucleotidesForDataSet, int[][] listPosOfLastNucleotidesForDataSet,
			int[][] fastAccessIndice, List<Node> leaves, List<Node> allNodes, List<Mutation> tempListOfMutations) {

		Hartigan1973 hartigan1973 = new Hartigan1973();
		hartigan1973.setTree(root_hcov19);

		int numOfLeaves = leaves.size();
		int numOfNodes = allNodes.size();

		// startPosOfConsideredRegionInRefGenome = 100; // 1-based, inclusive
		// endPosOfConsideredRegionInRefGenome = 29800; // 1-based, inclusive
		for (int refPos = startPosOfConsideredRegionInRefGenome
				- 1; refPos < endPosOfConsideredRegionInRefGenome; refPos++) {

			analysisOneRefPos(refPos, refPos + 1, numOfLeaves, leaves, numOfNodes, allNodes, positionConvertors,
					data_Sequences, hartigan1973, fastAccessIndice, listPosOfFirstNucleotidesForDataSet,
					listPosOfLastNucleotidesForDataSet, tempListOfMutations);
		}

		mergeDeletionsAndInserations(root_hcov19);

		inferAmbiguousNucleotide(root_hcov19);

		inferN_allele_viaBackMuts(root_hcov19);

		// When building tree, the program usually does not take insdels into
		// consideration. Therefore, two sequences shared one indel may not belong to
		// one cluster in the input tree.
		neighboredFalseBackInsdels(root_hcov19);
		// It should always be called after neighboredFalseBackInsdels();
		removeBackMutsOnSameBranch(root_hcov19);

		neighboredFalseBackInsertions(root_hcov19);

		clusterBrothersWithSameMuts(root_hcov19);

		recordNumOfMuts(root_hcov19);

		splitLargePolytomyWithZeroMutationByCountry(root_hcov19);
		clusterZeroMutWithNonZeroMutByCountryAndProvince(root_hcov19);

		clearMutations(root_hcov19);

		System.out.println();
		System.out.println("Finished to minor adjust tree topology.");
		System.out.println();
	}

	/**
	 * Revised.
	 * 
	 * @title clusterBrothersWithSameMuts
	 * @lastModifiedDate 2021-01-06 15:15
	 * @author evolgen
	 * 
	 * @param node
	 * @return void
	 */
	protected void clusterBrothersWithSameMuts(Node node) {

		List<Node> listOfChosenChildren = new ArrayList<Node>(node.getChildCount());

		for (int iIndex = 0; iIndex < node.getChildCount() - 1; iIndex++) {
			Node childI = node.getChildAt(iIndex);

			listOfChosenChildren.clear();
			listOfChosenChildren.add(childI);

			for (int jIndex = iIndex + 1; jIndex < node.getChildCount(); jIndex++) {
				Node childJ = node.getChildAt(jIndex);

				if (sharedSameMutations(childI, childJ)) {
					listOfChosenChildren.add(childJ);
				}
			} // End of the second loop

			if (listOfChosenChildren.size() >= 2) {
				if (node.getChildCount() == listOfChosenChildren.size()) {

					DefaultBranch branch01 = (DefaultBranch) (listOfChosenChildren.get(0).getBranch());
					ArrayList<Mutation> listedMuts01 = (ArrayList<Mutation>) (branch01.getUserObject());

					for (int mutIndex01 = listedMuts01.size() - 1; mutIndex01 >= 0; mutIndex01--) {

						Mutation mut01 = listedMuts01.get(mutIndex01);
						int pos01 = mut01.getPosition();

						boolean foundInAllChildren = true;

						for (int nodeIndex = 1; nodeIndex < listOfChosenChildren.size(); nodeIndex++) {

							Node brother = listOfChosenChildren.get(nodeIndex);

							DefaultBranch branch02 = (DefaultBranch) (brother.getBranch());
							ArrayList<Mutation> listedMuts02 = (ArrayList<Mutation>) (branch02.getUserObject());

							boolean found = false;
							// Note: listedMutsChild.size() could change during the loop, so it cannot be
							// set as a constant value.
							for (int j = listedMuts02.size() - 1; j >= 0; j--) {

								Mutation mut02 = listedMuts02.get(j);
								if (pos01 == mut02.getPosition()) {

									if (isSameMutation(mut01, mut02)) {
										found = true;
										break;
									}
								}
							}

							if (!found) {
								foundInAllChildren = false;
								break;
							}
						}

						if (foundInAllChildren) {

							for (int nodeIndex = 0; nodeIndex < listOfChosenChildren.size(); nodeIndex++) {

								Node brother = listOfChosenChildren.get(nodeIndex);

								DefaultBranch branch02 = (DefaultBranch) (brother.getBranch());
								ArrayList<Mutation> listedMuts02 = (ArrayList<Mutation>) (branch02.getUserObject());

								// Note: listedMutsChild.size() could change during the loop, so it cannot be
								// set as a constant value.
								for (int j = listedMuts02.size() - 1; j >= 0; j--) {

									Mutation mut02 = listedMuts02.get(j);
									if (pos01 == mut02.getPosition()) {

										if (isSameMutation(mut01, mut02)) {
											listedMuts02.remove(j);

											break;
										}
									}
								}
							}

							appendMut(node, mut01);
						}
					}

				} else {

					Node midNode = new DefaultNode();
					int midNodeSize = 0;

					for (int i = listOfChosenChildren.size() - 1; i >= 0; i--) {
						Node chosenChild = listOfChosenChildren.get(i);

						midNodeSize += chosenChild.getSize();

						node.removeChild(chosenChild);
						midNode.addChild(chosenChild);
					}

					midNode.setSize(midNodeSize);

					node.addChild(midNode);

					// System.out.println(listOfChosenChildren.size() + " brothers with same
					// mutations were clustered. node size01 = " + node.getSize() + " midNode.size =
					// " + midNode.getSize());

					DefaultBranch branch01 = (DefaultBranch) (listOfChosenChildren.get(0).getBranch());
					ArrayList<Mutation> listedMuts01 = (ArrayList<Mutation>) (branch01.getUserObject());

					for (int mutIndex01 = listedMuts01.size() - 1; mutIndex01 >= 0; mutIndex01--) {

						Mutation mut01 = listedMuts01.get(mutIndex01);
						int pos01 = mut01.getPosition();

						boolean foundInAllChildren = true;

						for (int nodeIndex = 1; nodeIndex < listOfChosenChildren.size(); nodeIndex++) {

							Node brother = listOfChosenChildren.get(nodeIndex);

							DefaultBranch branch02 = (DefaultBranch) (brother.getBranch());
							ArrayList<Mutation> listedMuts02 = (ArrayList<Mutation>) (branch02.getUserObject());

							boolean found = false;
							// Note: listedMutsChild.size() could change during the loop, so it cannot be
							// set as a constant value.
							for (int j = listedMuts02.size() - 1; j >= 0; j--) {

								Mutation mut02 = listedMuts02.get(j);
								if (pos01 == mut02.getPosition()) {

									if (isSameMutation(mut01, mut02)) {
										found = true;
										break;
									}
								}
							}

							if (!found) {
								foundInAllChildren = false;
								break;
							}
						}

						if (foundInAllChildren) {

							for (int nodeIndex = 0; nodeIndex < listOfChosenChildren.size(); nodeIndex++) {

								Node brother = listOfChosenChildren.get(nodeIndex);

								DefaultBranch branch02 = (DefaultBranch) (brother.getBranch());
								ArrayList<Mutation> listedMuts02 = (ArrayList<Mutation>) (branch02.getUserObject());

								// Note: listedMutsChild.size() could change during the loop, so it cannot be
								// set as a constant value.
								for (int j = listedMuts02.size() - 1; j >= 0; j--) {

									Mutation mut02 = listedMuts02.get(j);
									if (pos01 == mut02.getPosition()) {

										if (isSameMutation(mut01, mut02)) {
											listedMuts02.remove(j);

											break;
										}
									}
								}
							}

							appendMut(midNode, mut01);
						}
					}
				}
			}

		} // End of the first loop

		for (int i = 0; i < node.getChildCount(); i++) {
			Node child = node.getChildAt(i);
			clusterBrothersWithSameMuts(child);
		}
	}

	protected boolean sharedSameMutations(Node node01, Node node02) {

		boolean shared = false;

		DefaultBranch branch01 = (DefaultBranch) (node01.getBranch());
		ArrayList<Mutation> listedMuts01 = (ArrayList<Mutation>) (branch01.getUserObject());

		DefaultBranch branch02 = (DefaultBranch) (node02.getBranch());
		ArrayList<Mutation> listedMuts02 = (ArrayList<Mutation>) (branch02.getUserObject());

		int numOfMuts01 = listedMuts01.size();
		int numOfMuts02 = listedMuts02.size();

		for (int i = 0; i < numOfMuts01; i++) {

			if (!shared) {
				Mutation mut01 = listedMuts01.get(i);
				int pos01 = mut01.getPosition();

				for (int j = 0; j < numOfMuts02; j++) {
					Mutation mut02 = listedMuts02.get(j);
					if (pos01 == mut02.getPosition()) {

						if (isSameMutation(mut01, mut02)) {
							shared = true;
							break;
						}
					}

				}
			}

		}

		return shared;
	}

	protected boolean isSameMutation(Mutation mut01, Mutation mut02) {

		boolean sameMut = false;

		if (mut01.getPosition() == mut02.getPosition()) {

			if (mut01.derivedAllele.equals(mut02.derivedAllele)
					&& mut01.ancestralAllele.equals(mut02.ancestralAllele)) {
				sameMut = true;
			}
		}

		return sameMut;
	}

	protected void summaryMutations(Node root_hcov19) {
		int numOfMuts = getNumOfMutsInTheTree(root_hcov19);

		int numOfSNPs = getNumOfSNPsInTheTree(root_hcov19);
		int numOfIndels = getNumOfIndelsInTheTree(root_hcov19);

		int numOfSNPs_all = getNumOfSNPsInTheTree(root_hcov19, true);
		int numOfIndels_all = getNumOfIndelsInTheTree(root_hcov19, true);

		int numOfBranchesWithNoMuts = getNumOfBranchesWithNoMuts(root_hcov19);
		int numOfBranchesWithNoRecFlagSNPs = getNumOfBranchesWithNoRecFlagSNPs(root_hcov19);

		int stepSize = 1000;
		int[] unRecFlagged = new int[referenceGenomeSize / stepSize + 1];
		int[] recFlagged = new int[referenceGenomeSize / stepSize + 1];

		int[] unRecFlaggedInSNPs = new int[referenceGenomeSize / stepSize + 1];
		int[] recFlaggedInSNPs = new int[referenceGenomeSize / stepSize + 1];

		countRatioOfFlags(root_hcov19, unRecFlagged, recFlagged, stepSize);
		countRatioOfFlagsInSNPs(root_hcov19, unRecFlaggedInSNPs, recFlaggedInSNPs, stepSize);

		System.out.println();
		System.out.println("numOfMuts = " + numOfMuts);
		System.out.println(
				"numOfSNPs (with no recFlag) = " + numOfSNPs + " numOfIndels (with no recFlag) = " + numOfIndels);
		System.out.println("numOfSNPs_all = " + numOfSNPs_all + " numOfIndels_all = " + numOfIndels_all);
		System.out.println("numOfBranchesWithNoMuts = " + numOfBranchesWithNoMuts);
		System.out.println("numOfBranchesWithNoRecFlagSNPs = " + numOfBranchesWithNoRecFlagSNPs);
		System.out.println();

		DecimalFormat decimal = new DecimalFormat("#.###");
		for (int i = 0; i < unRecFlagged.length; i++) {
			int pos = i * stepSize;
			double ratio = unRecFlagged[i] / (double) (unRecFlagged[i] + recFlagged[i]);
			System.out.print("genomePos " + pos + " unRecFlagged " + unRecFlagged[i] + " recFlagged " + recFlagged[i]
					+ " ratio " + decimal.format(ratio));

			double ratioInSNPs = unRecFlaggedInSNPs[i] / (double) (unRecFlaggedInSNPs[i] + recFlaggedInSNPs[i]);
			System.out.println(" | unRecFlaggedInSNPs " + unRecFlaggedInSNPs[i] + " recFlaggedInSNPs "
					+ recFlaggedInSNPs[i] + " ratioInSNPs " + decimal.format(ratioInSNPs));
		}
		System.out.println();

		List<Node> leafs = getLeafs(root_hcov19);

		int[] monthlyUnFlagedSNPsIn2020 = new int[12];
		int[] monthlyFlagedSNPsIn2020 = new int[12];

		double spaceOfRatio = 0.05;
		double[] viralFreqOfDiffRatios = new double[21];

		Calendar calendar = Calendar.getInstance();

		for (int i = 0; i < leafs.size(); i++) {
			Node leaf = leafs.get(i);
			int[] fourTypeOfFlags = new int[4];
			countFlagsInTheLineage(leaf, fourTypeOfFlags);

			int total = fourTypeOfFlags[0] + fourTypeOfFlags[1];
			if (total > 0) {
				double ratioForSNPs = fourTypeOfFlags[0] / (double) total;
				int index = (int) (ratioForSNPs / spaceOfRatio);

				viralFreqOfDiffRatios[index]++;
			}

			
			Date collectionDate = EGPSTimeUtil.localDate2Date(leaf.getVirusStrain().getCollectionDate());
			calendar.setTime(collectionDate);

			if (calendar.get(Calendar.YEAR) == 2020) {
				int month = calendar.get(Calendar.MONTH);
				monthlyUnFlagedSNPsIn2020[month] += fourTypeOfFlags[0];
				monthlyFlagedSNPsIn2020[month] += fourTypeOfFlags[1];
			}
		}

		for (int i = 0; i < viralFreqOfDiffRatios.length; i++) {
			double ratio = i * spaceOfRatio;
			System.out.println("ratio of unFlagedSNPs = " + decimal.format(ratio) + " counted virus strains = "
					+ viralFreqOfDiffRatios[i]);
		}
		System.out.println();

		for (int i = 0; i < monthlyUnFlagedSNPsIn2020.length; i++) {
			double total = monthlyUnFlagedSNPsIn2020[i] + monthlyFlagedSNPsIn2020[i];

			if (total > 0) {
				double ratio = monthlyUnFlagedSNPsIn2020[i] / total;
				System.out.println("Month " + i + " UnFlagedSNPs " + monthlyUnFlagedSNPsIn2020[i] + " FlagedSNPs "
						+ monthlyFlagedSNPsIn2020[i] + " ratio = " + decimal.format(ratio));
			}
		}
		System.out.println();
	}

	protected void countFlagsInTheLineage(Node node, int[] fourTypeOfFlags) {
		if (node != root_hcov19) {
			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int size = listOfMuts.size();

			for (int mutIndex = 0; mutIndex < size; mutIndex++) {
				Mutation mut = listOfMuts.get(mutIndex);

				if (!mut.isIndel()) { // SNPs
					if (!mut.isRecFlag()) {
						fourTypeOfFlags[0]++;
					} else {
						fourTypeOfFlags[1]++;
					}
				} else { // Indels
					if (!mut.isRecFlag()) {
						fourTypeOfFlags[2]++;
					} else {
						fourTypeOfFlags[3]++;
					}
				}
			}

			countFlagsInTheLineage(node.getParent(), fourTypeOfFlags);
		}
	}

	protected void countRatioOfFlags(Node node, int[] unRecFlagged, int[] recFlagged, int stepSize) {

		if (node != root_hcov19) {

			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int size = listOfMuts.size();

			for (int mutIndex = 0; mutIndex < size; mutIndex++) {
				Mutation mut = listOfMuts.get(mutIndex);
				int index = mut.pos / stepSize;
				if (mut.isRecFlag()) {
					recFlagged[index]++;
				} else {
					unRecFlagged[index]++;
				}
			}
		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			countRatioOfFlags(node.getChildAt(i), unRecFlagged, recFlagged, stepSize);
		}
	}

	protected void countRatioOfFlagsInSNPs(Node node, int[] unRecFlagged, int[] recFlagged, int stepSize) {

		if (node != root_hcov19) {

			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int size = listOfMuts.size();

			for (int mutIndex = 0; mutIndex < size; mutIndex++) {
				Mutation mut = listOfMuts.get(mutIndex);
				if (!mut.isIndel()) {
					int index = mut.pos / stepSize;
					if (mut.isRecFlag()) {
						recFlagged[index]++;
					} else {
						unRecFlagged[index]++;
					}
				}
			}
		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			countRatioOfFlagsInSNPs(node.getChildAt(i), unRecFlagged, recFlagged, stepSize);
		}
	}

	protected double calculateLogL4Tree(Node node, double mutRatePerDayPerGenome) {
		double logL = 0;

		int childCount = node.getChildCount();

		for (int i = 0; i < childCount; i++) {
			logL += calculateLogL4Tree(node.getChildAt(i), mutRatePerDayPerGenome);
		}

		if (node != root_hcov19) {

			Node parent = node.getParent();

			int branchLengthInDays = parent.getDayIndex() - node.getDayIndex();

			int obsNumOfMuts = node.getNumOfMuts();

			logL += calculateLikelihood.getLogLikelihood(branchLengthInDays, mutRatePerDayPerGenome, obsNumOfMuts);
		}

		return logL;
	}

	protected int getIndexOfMaxLogL4Root(Node root_hcov19) {
		TabulatedMaxLogLs tabulatedMaxLogLs = root_hcov19.getTabulatedMaxLogLs();

		double maxLogL = -Double.MAX_VALUE;
		int estDayIndexOfNode = -1;

		for (int dayIndexOfNode = maxNumOfConsideredDays - 1; dayIndexOfNode >= 0; dayIndexOfNode++) {
			double logL = tabulatedMaxLogLs.getMaxLogL_newExposure(dayIndexOfNode);
			if (maxLogL < logL) {
				maxLogL = logL;
				estDayIndexOfNode = dayIndexOfNode;
			}
		}

		return estDayIndexOfNode;
	}

	protected void setEstimatedDate(Node node, double mutRatePerDayPerGenome) {

		int childCount = node.getChildCount();

		clearBufferedMaxLogLs();

		if (childCount == 0) {
			// do nothing
		} else if (node == root_hcov19) {

			TabulatedMaxLogLs tabulatedMaxLogLs = node.getTabulatedMaxLogLs();

			double maxLogL = -Double.MAX_VALUE;
			int estDayIndexOfRoot = -1;
			for (int dayIndexOfRoot = maxNumOfConsideredDays - 1; dayIndexOfRoot >= 0; dayIndexOfRoot--) {
				double logL = tabulatedMaxLogLs.getMaxLogL_newExposure(dayIndexOfRoot);

				if (logL <= lowestBoundOfLogL)
					break;

				if (maxLogL < logL) {
					maxLogL = logL;
					estDayIndexOfRoot = dayIndexOfRoot;
				}
			}

			Date estDateOfRoot = getDate(estDayIndexOfRoot);

			node.setDate(estDateOfRoot);
			node.setDayIndex(estDayIndexOfRoot);
			node.setMaxLogL(maxLogL);

			setConfidenceInterval(node);

			System.out.println();
			System.out.println("dayIndex = " + estDayIndexOfRoot + " date = " + dateFormat.format(estDateOfRoot));
			System.out.println("maxLogL at the root_hcov19 = " + maxLogL);
			System.out.println("The range of dayIndex = " + node.getLeftBoundOfEstDayIndex() + " - "
					+ node.getRightBoundOfEstDayIndex());
			System.out.println(
					"The range of estimated date = " + dateFormat.format(getDate(node.getLeftBoundOfEstDayIndex()))
							+ " - " + dateFormat.format(getDate(node.getRightBoundOfEstDayIndex())));
			System.out.println();

			for (int i = 0; i < childCount; i++) {
				setEstimatedDate(node.getChildAt(i), mutRatePerDayPerGenome);
			}
		} else {

			Node parentNode = node.getParent();
			int estDayIndexOfParent = parentNode.getDayIndex();

			TabulatedMaxLogLs tabulatedMaxLogLs = node.getTabulatedMaxLogLs();

			int obsNumOfMuts = node.getNumOfMuts();
			double[] logLs_givenBranchLength_newExposure = tabulatedLogL_GivenBranchLength.getLogLs(obsNumOfMuts);

			int estNodeDayIndex = -1;
			double maxLogL = -Double.MAX_VALUE;

			int branchLengthOfNode = tabulatedMaxLogLs.getEstBranchLengthOfNode_newExposure(estDayIndexOfParent);
			estNodeDayIndex = estDayIndexOfParent - branchLengthOfNode;
			maxLogL = tabulatedMaxLogLs.getMaxLogL_newExposure(estDayIndexOfParent);

			Date estDateOfNode = getDate(estNodeDayIndex);

			node.setDate(estDateOfNode);
			node.setDayIndex(estNodeDayIndex);
			node.setMaxLogL(maxLogL);

			Node parent = node.getParent();
			TabulatedMaxLogLs parentTabulatedMaxLogLs = parent.getTabulatedMaxLogLs();
			// See Equation 5
			double[] logValues = new double[maxNumOfConsideredDays];
			for (int dayIndexOfNode = 0; dayIndexOfNode < maxNumOfConsideredDays; dayIndexOfNode++) {

				double log_H_n_tCn = 0;
				for (int childIndex = 0; childIndex < childCount; childIndex++) {
					Node child = node.getChildAt(childIndex);
					TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

					log_H_n_tCn += childTabulatedMaxLogLs.getMaxLogL_newExposure(dayIndexOfNode);
				}

				int arrayLength = maxNumOfConsideredDays - dayIndexOfNode;
				for (int localBranchLengthOfNode = minBranchLengthInDays; localBranchLengthOfNode < arrayLength; localBranchLengthOfNode++) {

					int dayIndexOfParent = dayIndexOfNode + localBranchLengthOfNode;

					double P_p_tPlusTau = parentTabulatedMaxLogLs.getMarginalProbability(dayIndexOfParent);
					double log_P_p_tPlusTau = lowestBoundOfLogL;
					if (P_p_tPlusTau > 0) {
						log_P_p_tPlusTau = Math.log(P_p_tPlusTau);
					}

					double log_b_Tau = logLs_givenBranchLength_newExposure[localBranchLengthOfNode];
					double log_Cn_tPlusTau = tabulatedMaxLogLs.getLogEq3Value_newExposure(dayIndexOfParent);

					double integrationPart = log_b_Tau + log_P_p_tPlusTau - log_Cn_tPlusTau;

					classOfSummation_newExposure.setValue(localBranchLengthOfNode, integrationPart);
				}

				double logIntegration = classOfSummation_newExposure.getSum_Log(minBranchLengthInDays, arrayLength);
				double logP = log_H_n_tCn + logIntegration;
				logValues[dayIndexOfNode] = logP;
			}

			normalizeProbabilities(logValues, marginalProbabilities);

			tabulatedMaxLogLs.setMarginalProbabilities(marginalProbabilities);

			setConfidenceInterval(node);

			for (int i = 0; i < childCount; i++) {
				setEstimatedDate(node.getChildAt(i), mutRatePerDayPerGenome);
			}
		}
	}

	protected double getTreeLengthInDays(Node node) {
		double treeLength = 0;

		int childCount = node.getChildCount();

		for (int i = 0; i < childCount; i++) {
			treeLength += getTreeLengthInDays(node.getChildAt(i));
		}

		if (node != root_hcov19) {

			Node parent = node.getParent();

			Date parentDate = parent.getDate();
			Date childDate = node.getDate();

			if (childDate.before(parentDate)) {
				int childDateIndex = node.getDayIndex();
				int parentDateIndex = parent.getDayIndex();
				System.out.println("parentDateIndex " + parentDateIndex + " childDateIndex " + childDateIndex);

				double logL_child_newExposure = node.getTabulatedMaxLogLs().getMaxLogL_newExposure(childDateIndex);
				double logL_parent_newExposure = parent.getTabulatedMaxLogLs().getMaxLogL_newExposure(parentDateIndex);

				System.out.println("logL_child " + logL_child_newExposure);
				System.out.println("logL_parent " + logL_parent_newExposure);

				System.out.println("parentDateIndex " + parentDateIndex + " childDateIndex " + childDateIndex);

				if (node.getSize() == 1) {
					System.out.println("Node.size " + node.getSize() + " " + node.getName() + " parentDate "
							+ dateFormat.format(parentDate) + " childDate " + dateFormat.format(childDate));
				} else {
					System.out.println("Node.size " + node.getSize() + " parentDate " + dateFormat.format(parentDate)
							+ " childDate " + dateFormat.format(childDate));
				}
			}

			treeLength += getDiffDays(parentDate, childDate);
		}

		return treeLength;
	}

	protected void bipartitionMultiSplit(Node node, double mutRatePerDayPerGenome) {

		int numOfChildren = node.getChildCount();
		if (numOfChildren > 5) {

			presetEstimatedDate_MultiSplit(root_hcov19);

			double globalMaxLogL = root_hcov19.getMaxLogL();

			int estFirstPartionSize = 0;

			int highBound = 0;

			List<Node> listOfChildren = new ArrayList<Node>(numOfChildren);
			for (int i = 0; i < numOfChildren; i++) {
				listOfChildren.add(node.getChildAt(i));
			}
			int dayIndex = node.getDayIndex();
			sortNodesByLikelihood(listOfChildren, dayIndex);

			int[] distance2LocalMaxLogL = new int[numOfChildren];
			for (int i = 0; i < numOfChildren; i++) {
				Node child = listOfChildren.get(i);
				distance2LocalMaxLogL[i] = dayIndex - child.getTabulatedMaxLogLs().getMaxLogL_index_newExposure();

				if (distance2LocalMaxLogL[i] > 0)
					highBound = i;
			}

			if (numOfChildren / 2 > highBound)
				highBound = numOfChildren / 2;

			if (highBound >= 2) {

				int currentFirstPartionSize = highBound + 1;

				node.removeAllChild();

				Node midNode = new DefaultNode();
				midNode.setNumOfMuts(0);

				List<Node> listOfFirstPartion = listOfChildren.subList(0, currentFirstPartionSize);

				List<Node> listOfSecondPartion = listOfChildren.subList(currentFirstPartionSize, numOfChildren);

				bipartitionMultiSplit(node, midNode, listOfFirstPartion, listOfSecondPartion);

				presetEstimatedDate_MultiSplit(root_hcov19);

				// double logL = calculateLogL4Tree(root_hcov19, mutRatePerDayPerGenome);
				double logL = root_hcov19.getMaxLogL();

				// Note: The likelihoood surface seems not to be unimodel, so it's necessary to
				// search the whole parameter space.
				if (globalMaxLogL < logL) {
					// System.out.println("node.size " + node.getSize() + " numOfChildren " +
					// numOfChildren + " currentFirstPartionSize " + currentFirstPartionSize + "
					// globalMaxLogL " + globalMaxLogL + " newLogL " + logL);

					globalMaxLogL = logL;
					estFirstPartionSize = currentFirstPartionSize;
				} else {
					// the second trial
					if (highBound >= 4) {

						currentFirstPartionSize = highBound / 2;

						midNode.removeAllChild();
						node.removeAllChild();

						listOfFirstPartion = listOfChildren.subList(0, currentFirstPartionSize);

						listOfSecondPartion = listOfChildren.subList(currentFirstPartionSize, numOfChildren);

						bipartitionMultiSplit(node, midNode, listOfFirstPartion, listOfSecondPartion);

						presetEstimatedDate_MultiSplit(root_hcov19);

						// logL = calculateLogL4Tree(root_hcov19, mutRatePerDayPerGenome);
						logL = root_hcov19.getMaxLogL();

						// Note: The likelihoood surface seems not to be unimodel, so it's necessary to
						// search the whole parameter space.
						if (globalMaxLogL < logL) {
							// System.out.println("node.size " + node.getSize() + " numOfChildren " +
							// numOfChildren + " currentFirstPartionSize " + currentFirstPartionSize + "
							// globalMaxLogL " + globalMaxLogL + " newLogL " + logL);

							globalMaxLogL = logL;
							estFirstPartionSize = currentFirstPartionSize;
						}
					}
				}

				if (estFirstPartionSize == 0) {

					midNode.removeAllChild();
					node.removeAllChild();

					for (int i = 0; i < numOfChildren; i++) {
						node.addChild(listOfChildren.get(i));
					}

					initialTabulatedMaxLogLs_backward(node);
				}

//				Date currentDate = Calendar.getInstance().getTime();
//				System.out.println("bipartitionMultiSplit: NumOfSplits " + numOfChildren + " node.size " + node.getSize() + " " + detailedDateFormat.format(currentDate) + " estFirstPartionSize " + estFirstPartionSize);
			}

		}

		for (int i = 0; i < node.getChildCount(); i++) {
			bipartitionMultiSplit(node.getChildAt(i), mutRatePerDayPerGenome);
		}
	}

	protected void bipartitionMultiSplit(Node parent, Node midNode, List<Node> listOfFirstPartion,
			List<Node> listOfSecondPartion) {
		int childCountOfMidNode = listOfFirstPartion.size();

		parent.removeAllChild();
		midNode.removeAllChild();

		parent.addChild(midNode);
		for (int i = 0; i < listOfSecondPartion.size(); i++) {
			parent.addChild(listOfSecondPartion.get(i));
		}

		int midNodeSize = 0;
		for (int i = 0; i < childCountOfMidNode; i++) {
			Node childI = listOfFirstPartion.get(i);
			midNode.addChild(childI);

			midNodeSize += childI.getSize();
		}
		midNode.setSize(midNodeSize);

		int obsNumOfMutsOfMidNode = 0;

		double[] logLs_givenBranchLength_newExposure = tabulatedLogL_GivenBranchLength.getLogLs(obsNumOfMutsOfMidNode);

		double golbalMaxLogL_newExposure = -Double.MAX_VALUE;

		int golbalMaxLogL_index_newExposure = -1;

		for (int dayIndexOfParent = maxNumOfConsideredDays - 1; dayIndexOfParent >= 0; dayIndexOfParent--) {

			double maxLogL_newExposure = -Double.MAX_VALUE;
			int estBranchLengthOfNode_newExposure = 0;

			for (int branchLengthOfNode = minBranchLengthInDays; branchLengthOfNode <= dayIndexOfParent; branchLengthOfNode++) {

				int nodeDayIndex = dayIndexOfParent - branchLengthOfNode;

				double logL_children = 0;

				for (int childIndex = 0; childIndex < childCountOfMidNode; childIndex++) {
					Node child = midNode.getChildAt(childIndex);
					TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

					logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(nodeDayIndex);

					if (logL_children <= lowestBoundOfLogL)
						break;
				}

				double logL_newExposure = logLs_givenBranchLength_newExposure[branchLengthOfNode] + logL_children;

				if (maxLogL_newExposure < logL_newExposure) {
					maxLogL_newExposure = logL_newExposure;
					estBranchLengthOfNode_newExposure = branchLengthOfNode;
				}
			}

			if (golbalMaxLogL_newExposure < maxLogL_newExposure) {
				golbalMaxLogL_newExposure = maxLogL_newExposure;
				golbalMaxLogL_index_newExposure = dayIndexOfParent;
			}

			bufferedMaxLogLs_newExposure[dayIndexOfParent] = maxLogL_newExposure;

			bufferedEstBranchLengthOfNode_newExposure[dayIndexOfParent] = estBranchLengthOfNode_newExposure;

			if (maxLogL_newExposure <= lowestBoundOfLogL)
				break;
		}

		midNode.getTabulatedMaxLogLs().setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

		midNode.getTabulatedMaxLogLs().setMaxLogL_index(golbalMaxLogL_index_newExposure);

		midNode.getTabulatedMaxLogLs().setEstBranchLengthOfNode(bufferedEstBranchLengthOfNode_newExposure);

		clearBufferedMaxLogLs();

		if (parent == root_hcov19) {

			double maxLogL = -Double.MAX_VALUE;
			int estDayIndex_Parent = -1;

			int childCount = parent.getChildCount();
			for (int dayIndexOfRoot = maxNumOfConsideredDays - 1; dayIndexOfRoot >= 0; dayIndexOfRoot--) {

				double logL_children = 0;

				for (int childIndex = 0; childIndex < childCount; childIndex++) {
					Node child = parent.getChildAt(childIndex);
					TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

					logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(dayIndexOfRoot);

					if (logL_children <= lowestBoundOfLogL)
						break;
				}

				if (maxLogL < logL_children) {
					maxLogL = logL_children;
					estDayIndex_Parent = dayIndexOfRoot;
				}

				bufferedMaxLogLs_newExposure[dayIndexOfRoot] = logL_children;

				if (logL_children <= lowestBoundOfLogL)
					break;
			}

			parent.getTabulatedMaxLogLs().setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

			parent.getTabulatedMaxLogLs().setMaxLogL_index(estDayIndex_Parent);

			root_hcov19.setMaxLogL(maxLogL);
			root_hcov19.setDayIndex(estDayIndex_Parent);
			root_hcov19.setDate(getDate(estDayIndex_Parent));
		} else {
			// logLs_givenBranchLength has been set already. So we don't need to calculate
			// and set them again.
			TabulatedMaxLogLs parentTabulatedMaxLogLs = parent.getTabulatedMaxLogLs();

			int obsNumOfParentalMuts = parent.getNumOfMuts();
			double[] logLs_givenBranchLength_parent_newExposure = tabulatedLogL_GivenBranchLength
					.getLogLs(obsNumOfParentalMuts);

			golbalMaxLogL_newExposure = -Double.MAX_VALUE;

			golbalMaxLogL_index_newExposure = -1;

			int childCount = parent.getChildCount();
			for (int dayIndexOfParent = maxNumOfConsideredDays - 1; dayIndexOfParent >= 0; dayIndexOfParent--) {

				double maxLogL_newExposure = -Double.MAX_VALUE;

				int estBranchLengthOfNode_newExposure = 0;

				for (int branchLengthOfNode = minBranchLengthInDays; branchLengthOfNode <= dayIndexOfParent; branchLengthOfNode++) {

					int nodeDayIndex = dayIndexOfParent - branchLengthOfNode;

					double logL_children = 0;

					for (int childIndex = 0; childIndex < childCount; childIndex++) {
						Node child = parent.getChildAt(childIndex);
						TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

						logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(nodeDayIndex);

						if (logL_children <= lowestBoundOfLogL)
							break;
					}

					double logL_newExposure = logLs_givenBranchLength_parent_newExposure[branchLengthOfNode]
							+ logL_children;

					if (maxLogL_newExposure < logL_newExposure) {
						maxLogL_newExposure = logL_newExposure;
						estBranchLengthOfNode_newExposure = branchLengthOfNode;
					}
				}

				if (golbalMaxLogL_newExposure < maxLogL_newExposure) {
					golbalMaxLogL_newExposure = maxLogL_newExposure;
					golbalMaxLogL_index_newExposure = dayIndexOfParent;
				}

				bufferedMaxLogLs_newExposure[dayIndexOfParent] = maxLogL_newExposure;

				bufferedEstBranchLengthOfNode_newExposure[dayIndexOfParent] = estBranchLengthOfNode_newExposure;

				if (maxLogL_newExposure <= lowestBoundOfLogL)
					break;
			}

			parentTabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

			parentTabulatedMaxLogLs.setEstBranchLengthOfNode(bufferedEstBranchLengthOfNode_newExposure);

			parentTabulatedMaxLogLs.setMaxLogL_index(golbalMaxLogL_index_newExposure);

			initialTabulatedMaxLogLs_backward(parent.getParent());
		}
	}

	protected double estimateMutRate(Node root_hcov19) {

		SimpleRegression regression = new SimpleRegression();

		List<Node> leaves = getLeafs(root_hcov19);
		int numOfLeaves = leaves.size();

		int zeroPoint = getDiffDays(zeroTimePoint, presentTime); // 500 days before the present. It won't change the
																	// slope

		for (int i = 0; i < numOfLeaves; i++) {

			Node leaf = leaves.get(i);

			double xDays = zeroPoint - leaf.getDayIndex();

			double lineageSpecificMuts = 0;
			Node node = leaf;
			while (node != root_hcov19) {
				lineageSpecificMuts += node.getNumOfMuts();
				node = node.getParent();
			}

			regression.addData(xDays, lineageSpecificMuts);
		}

		double mutRatePerDayPerGenome = regression.getSlope();
		double mutRatePerSitePerYear = convertMutRatePerSitePerYear(mutRatePerDayPerGenome);

		System.out.println();
		System.out.println("mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);
		System.out.println("mutRatePerSitePerYear = " + mutRatePerSitePerYear);

		return mutRatePerDayPerGenome;
	}

//	protected double estimateMutRate(Node root_hcov19) {
//
//		List<Node> leaves = getLeafs(root_hcov19);
//		int numOfLeaves = leaves.size();
//
//		// From the past to the present.
//		QSort.QuickSort(leaves, 0, leaves.size() - 1);
//
//		// To check whether it's well sorted.
////		System.out.println();
////		for (int i = 0; i < numOfLeaves; i ++) {
////			Node leaf = leaves.get(i);
////			
////			VirusStrain virusStrain = leaf.getVirusStrain();
////			System.out.println(virusStrain.toString());
////		}
//
//		/////////////////////// to estimate the mutation rate ///////////////////////
//
//		double numOfTotalCountedDays = 0;
//		double numOfTotalCountedMutations = 0;
//
//		double totalSignals = 0;
//		double totalNoises = 0;
//
//		// The outgroup is excluded.
//		for (int i = 0; i < numOfLeaves - 1; i++) {
//			Node shorterLeaf = leaves.get(i);
//			VirusStrain shorterLeafVirusStrain = shorterLeaf.getVirusStrain();
//
//			for (int j = i + 1; j < numOfLeaves; j++) {
//				Node longerLeaf = leaves.get(j);
//				VirusStrain longerLeafVirusStrain = longerLeaf.getVirusStrain();
//
//				if (shorterLeafVirusStrain.collectionDate.before(longerLeafVirusStrain.collectionDate)) {
//
//					int numOfDiffDays = shorterLeaf.getDayIndex() - longerLeaf.getDayIndex();
//
//					if (numOfDiffDays >= numOfMinDiffDaysBetweenTwoStrains) {
//
//						List<Node> ancestors01 = getAncestors(shorterLeaf);
//						List<Node> ancestors02 = getAncestors(longerLeaf);
//
//						int[] signalAndNoise = getNumOfCumulateMutations(shorterLeaf, longerLeaf, ancestors01, ancestors02);
//
////						if (signalAndNoise[0] > maxNumOfMuts4LongBranches || signalAndNoise[1] > maxNumOfMuts4ShortBranches) {
////							// ignored.
////						} else {
////							int numOfCumulativeMutations = signalAndNoise[0] - signalAndNoise[1];
////
////							numOfTotalCountedDays += numOfDiffDays;
////							numOfTotalCountedMutations += numOfCumulativeMutations;
////
////							totalSignals += signalAndNoise[0];
////							totalNoises += signalAndNoise[1];
////						}
//						
//						
//						int numOfCumulativeMutations = signalAndNoise[0] - signalAndNoise[1];
//
//						numOfTotalCountedDays += numOfDiffDays;
//						numOfTotalCountedMutations += numOfCumulativeMutations;
//
//						totalSignals += signalAndNoise[0];
//						totalNoises += signalAndNoise[1];
//						
//						if (numOfTotalCountedMutations < 0) {
//							System.out.print("");
//						}
//						
//
////						String str = shorterLeaf.getName() + " " + dateFormat.format(shorterLeafVirusStrain.collectionDate) + " - ";
////						str += longerLeaf.getName() + " " + dateFormat.format(longerLeafVirusStrain.collectionDate) + " numOfDiffDays = " + numOfDiffDays + " signal " + signalAndNoise[0] + " noise " + signalAndNoise[1];
////						
////						System.out.println(str);
//					}
//				}
//			}
//		}
//
//		double mutRatePerDayPerGenome = numOfTotalCountedMutations / numOfTotalCountedDays;
//
//		double mutRatePerSitePerYear = convertMutRatePerSitePerYear(mutRatePerDayPerGenome);
//
//		System.out.println("numOfTotalCountedDays = " + numOfTotalCountedDays);
//		System.out.println("numOfTotalCountedMutations = " + numOfTotalCountedMutations);
//		System.out.println();
//		System.out.println("mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);
//		System.out.println("mutRatePerSitePerYear = " + mutRatePerSitePerYear);
//		System.out.println();
//		System.out.println("totalSignals = " + totalSignals);
//		System.out.println("totalNoises  = " + totalNoises);
//		System.out.println();
//
//		return mutRatePerDayPerGenome;
//	}

	protected void presetEstimatedDate_MultiSplit(Node node) {

		int childCount = node.getChildCount();

		if (childCount == 0) {
			// do nothing
		} else if (node == root_hcov19) {

			TabulatedMaxLogLs tabulatedMaxLogLs = node.getTabulatedMaxLogLs();

			double maxLogL = -Double.MAX_VALUE;
			int estDayIndexOfRoot = -1;
			for (int dayIndexOfRoot = maxNumOfConsideredDays - 1; dayIndexOfRoot >= 0; dayIndexOfRoot--) {
				double logL = tabulatedMaxLogLs.getMaxLogL_newExposure(dayIndexOfRoot);
				if (maxLogL < logL) {
					maxLogL = logL;
					estDayIndexOfRoot = dayIndexOfRoot;
				}

				if (logL < lowestBoundOfLogL)
					break;
			}

			Date estDateOfRoot = getDate(estDayIndexOfRoot);

			node.setDate(estDateOfRoot);
			node.setDayIndex(estDayIndexOfRoot);
			node.setMaxLogL(maxLogL);

		} else {
			Node parentNode = node.getParent();
			int estDayIndexOfParent = parentNode.getDayIndex();

			TabulatedMaxLogLs tabulatedMaxLogLs = node.getTabulatedMaxLogLs();

			int estNodeDayIndex = -1;
			double maxLogL = -Double.MAX_VALUE;

			int branchLengthOfNode = tabulatedMaxLogLs.getEstBranchLengthOfNode_newExposure(estDayIndexOfParent);
			estNodeDayIndex = estDayIndexOfParent - branchLengthOfNode;
			maxLogL = tabulatedMaxLogLs.getMaxLogL_newExposure(estDayIndexOfParent);

			Date estDateOfNode = getDate(estNodeDayIndex);

			node.setDate(estDateOfNode);
			node.setDayIndex(estNodeDayIndex);
			node.setMaxLogL(maxLogL);
		}

		for (int i = 0; i < childCount; i++) {
			presetEstimatedDate_MultiSplit(node.getChildAt(i));
		}
	}

	protected void setConfidenceInterval(Node node) {

		TabulatedMaxLogLs tabulatedMaxLogLs = node.getTabulatedMaxLogLs();

		double[] probabilities = tabulatedMaxLogLs.getMarginalProbabilities();
		int length = probabilities.length;

		int dateIndex = node.getDayIndex();

		double cuvP = probabilities[dateIndex];
		int leftBoundIndex = dateIndex + 1;
		int rightBoundIndex = dateIndex - 1;

		while (leftBoundIndex < length && rightBoundIndex >= 0) {

			double leftBoundValue = probabilities[leftBoundIndex];
			double rightBoundValue = probabilities[rightBoundIndex];

			if (leftBoundValue < rightBoundValue) {
				cuvP += rightBoundValue;
				rightBoundIndex--;
			} else {
				cuvP += leftBoundValue;
				leftBoundIndex++;
			}

			if (cuvP >= sigLevel) { // sigLevel = 0.95;
				break;
			}
		}

		if (cuvP < sigLevel) {
			if (leftBoundIndex < length) {
				while (leftBoundIndex < length) {
					cuvP += probabilities[leftBoundIndex];
					leftBoundIndex++;

					if (cuvP >= sigLevel) {
						break;
					}
				}
			} else {
				while (rightBoundIndex >= 0) {
					cuvP += probabilities[rightBoundIndex];
					rightBoundIndex--;

					if (cuvP >= sigLevel) {
						break;
					}
				}
			}
		}

		node.setRightBoundOfEstDayIndex(rightBoundIndex); // more recent
		node.setLeftBoundOfEstDayIndex(leftBoundIndex); // more days from the present
	}

	public Date getDate(int dayIndex) {
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(presentTime);

		dayIndex *= -1;

		calendar.add(Calendar.DAY_OF_YEAR, dayIndex);

		return calendar.getTime();
	}

	/**
	 * 
	 * Two back mutations could be found in a single branch after calling this
	 * function. This is because a "back mutation" identified in the parent node is
	 * cloned to sister-child nodes. It doesn't need to be examined here, to
	 * accelerate the process. However, please make sure to remove these back
	 * mutations after calling the neighboredFalseBackInsdels(node);
	 * 
	 * @title neighboredFalseBackInsdels
	 * @createdDate 2020-11-05 12:56
	 * @lastModifiedDate 2020-11-05 12:56
	 * @author evolgen
	 * 
	 * @param node
	 * @return void
	 */
	protected void neighboredFalseBackInsdels(Node node) {
		int numOfChildren = node.getChildCount();

		if (numOfChildren > 0 && node != root_hcov19) {

			for (int childIndexI = 0; childIndexI < numOfChildren; childIndexI++) {
				Node child = node.getChildAt(childIndexI);

				if (sharedBackMutations(node, child)) {

					DefaultBranch branchParent = (DefaultBranch) (node.getBranch());
					ArrayList<Mutation> listedMutsParent = (ArrayList<Mutation>) (branchParent.getUserObject());

					DefaultBranch branchChild = (DefaultBranch) (child.getBranch());
					ArrayList<Mutation> listedMutsChild = (ArrayList<Mutation>) (branchChild.getUserObject());

					for (int i = listedMutsParent.size() - 1; i >= 0; i--) {

						Mutation mutParent = listedMutsParent.get(i);
						int pos01 = mutParent.getPosition();

						// Note: listedMutsChild.size() could change during the loop, so it cannot be
						// set as a constant value.
						for (int j = listedMutsChild.size() - 1; j >= 0; j--) {

							Mutation mutChild = listedMutsChild.get(j);
							if (pos01 == mutChild.getPosition()) {

								if (isBackMuts(mutParent, mutChild)) {

									listedMutsParent.remove(i);
									listedMutsChild.remove(j);

									for (int k = 0; k < numOfChildren; k++) {
										if (childIndexI != k) {
											Node otherChild = node.getChildAt(k);
											appendMut(otherChild, mutParent.clone());
										}
									}

									break;
								}
							}

						}

					}
				}
			}

		}

		for (int i = 0; i < numOfChildren; i++) {
			Node child = node.getChildAt(i);
			neighboredFalseBackInsdels(child);
		}

	}

	protected void removeBackMutsOnSameBranch(Node node) {

		if (node != root_hcov19) {
			DefaultBranch branch = (DefaultBranch) (node.getBranch());
			ArrayList<Mutation> listedMuts = (ArrayList<Mutation>) (branch.getUserObject());

			for (int i = listedMuts.size() - 1; i > 0; i--) {

				Mutation mut01 = listedMuts.get(i);
				int pos01 = mut01.getPosition();

				for (int j = i - 1; j >= 0; j--) {

					Mutation mut02 = listedMuts.get(j);
					if (pos01 == mut02.getPosition()) {

						if (isBackMuts(mut01, mut02)) {

							listedMuts.remove(i);
							listedMuts.remove(j);

							i--;

							break;
						}
					}

				}

			}
		}

		int numOfChildren = node.getChildCount();

		for (int i = 0; i < numOfChildren; i++) {
			Node child = node.getChildAt(i);
			removeBackMutsOnSameBranch(child);
		}
	}

	protected void neighboredSameMut(Node node) {
		if (node != root_hcov19) {
			Node parent = node.getParent();

			int numOfChildren4Parent = parent.getChildCount();

			List<Node> listOfNodesWithSameMuts = new ArrayList<>(10);

			for (int childIndexI = 0; childIndexI < numOfChildren4Parent; childIndexI++) {
				Node brotherOfNode = parent.getChildAt(childIndexI);

				if (brotherOfNode != node) {

					int numOfChildren4Brother = brotherOfNode.getChildCount();
					for (int childIndexJ = 0; childIndexJ < numOfChildren4Brother; childIndexJ++) {
						Node grandChild = brotherOfNode.getChildAt(childIndexJ);

						if (sharedSameMutations(node, grandChild)) {
							listOfNodesWithSameMuts.add(grandChild);
						}
					}
				}
			}

			if (listOfNodesWithSameMuts.size() > 0) {

				Node midNode = new DefaultNode();

				parent.removeChild(node);
				parent.addChild(midNode);

				node.removeAllParent();

				midNode.addChild(node);

				for (int i = 0; i < listOfNodesWithSameMuts.size(); i++) {
					Node target = listOfNodesWithSameMuts.get(i);

					deleteOneNode(target);

					midNode.addChild(target);
				}

//				System.out.println("neighboredSameMut: listOfNodesWithSameMuts.size = " + listOfNodesWithSameMuts.size());
//				
//				if (node.getChildCount() == 0) {
//					System.out.println(node.getName());
//				}
//				for (int i = 0; i < listOfNodesWithSameMuts.size(); i ++) {
//					Node target = listOfNodesWithSameMuts.get(i);
//					if (target.getChildCount() == 0) {
//						System.out.println(target.getName());
//					}
//				}
//				System.out.println();
			}
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			Node child = node.getChildAt(i);
			neighboredSameMut(child);
		}

	}

	protected boolean sharedBackMutations(Node node01, Node node02) {

		boolean shared = false;

		DefaultBranch branch01 = (DefaultBranch) (node01.getBranch());
		ArrayList<Mutation> listedMuts01 = (ArrayList<Mutation>) (branch01.getUserObject());

		DefaultBranch branch02 = (DefaultBranch) (node02.getBranch());
		ArrayList<Mutation> listedMuts02 = (ArrayList<Mutation>) (branch02.getUserObject());

		int numOfMuts01 = listedMuts01.size();
		int numOfMuts02 = listedMuts02.size();

		for (int i = 0; i < numOfMuts01; i++) {

			if (!shared) {
				Mutation mut01 = listedMuts01.get(i);

				for (int j = 0; j < numOfMuts02; j++) {
					Mutation mut02 = listedMuts02.get(j);

					if (isBackMuts(mut01, mut02)) {
						shared = true;
						break;
					}

				}
			}

		}

		return shared;
	}

	protected boolean isBackMuts(Mutation mut01, Mutation mut02) {

		boolean backMuts = false;

		if (mut01.getPosition() == mut02.getPosition()) {
			if (mut01.ancestralAllele.equalsIgnoreCase(mut02.derivedAllele)) {
				if (mut01.derivedAllele.equalsIgnoreCase(mut02.ancestralAllele)) {
					backMuts = true;
				}
			}
		}

		return backMuts;
	}

	protected String getMajorCountry() {
		String majorCountry = null;

		if (countryCounter.size() > 0) {
			Set<String> keySet = countryCounter.keySet();
			Iterator<String> iterator = keySet.iterator();

			int maxFreq = 0;

			while (iterator.hasNext()) {
				String chosenCountry = iterator.next();
				Integer freq = countryCounter.get(chosenCountry);

				if (freq > maxFreq) {
					majorCountry = chosenCountry;
					maxFreq = freq;
				}
			}
		}

		return majorCountry;
	}

	/**
	 * Return null if failed to obtain the unique country and province information
	 * 
	 * @title getUniqueCountryAndProvince
	 * @createdDate 2020-12-15 17:11
	 * @lastModifiedDate 2020-12-15 17:11
	 * @author evolgen
	 * 
	 * @param node
	 * @return
	 * @return String[]
	 */
	protected String[] getUniqueCountryAndProvince(Node node) {
		String[] results = null;

		if (node.getChildCount() == 0) {
			VirusStrain virusStrain = node.getVirusStrain();

			String country = virusStrain.country;
			String province = virusStrain.region;

			if (country != null && province != null) {
				results = new String[2];

				results[0] = country;
				results[1] = province;
			}
		} else {
			List<Node> leafs = getLeafs(node);

			int numOfLeafs = leafs.size();
			for (int i = 0; i < numOfLeafs; i++) {

				Node leaf = leafs.get(i);
				VirusStrain virusStrain = leaf.getVirusStrain();

				String country = virusStrain.country;
				String province = virusStrain.region;

				if (results == null) {
					if (country != null && province != null) {
						results = new String[2];

						results[0] = country;
						results[1] = province;
					}
				} else {
					if (country != null && province != null) {

						if (!country.equals(results[0])) {
							results = null;
							break;
						}

						// country.equals( results[0] )

						if (!isSameProvince(province, results[1])) {
							results = null;
							break;
						}
					}
				}
			}
		}

		return results;
	}

	protected void clusterZeroMutWithNonZeroMutByCountryAndProvince(Node node) {
		int numOfOriginalChildren = node.getChildCount();

		if (numOfOriginalChildren > 2 && node != root_hcov19) {

			for (int childIndexI = numOfOriginalChildren - 1; childIndexI >= 0; childIndexI--) {
				Node child = node.getChildAt(childIndexI);
				int numOfMuts = child.getNumOfMuts();

				if (numOfMuts == 0) {
					boolean allZeroMutOfGrandChildren = true;

					// If child is a leaf, allZeroMutOfGrandChildren will remain to be true.
					int numOfGrandChildren = child.getChildCount();
					for (int grandChildIndexI = 0; grandChildIndexI < numOfGrandChildren; grandChildIndexI++) {

						Node grandChild = child.getChildAt(grandChildIndexI);
						if (grandChild.getNumOfMuts() > 0) {
							allZeroMutOfGrandChildren = false;
							break;
						}
					}

					if (allZeroMutOfGrandChildren) {

						String[] uniqueCountryAndProvince = getUniqueCountryAndProvince(child);
						if (uniqueCountryAndProvince != null) {
							String targetCountry = uniqueCountryAndProvince[0];
							String targetProvince = uniqueCountryAndProvince[1];

							boolean found = false;
							for (int childIndexJ = node.getChildCount() - 1; childIndexJ > childIndexI; childIndexJ--) {
								Node childJ = node.getChildAt(childIndexJ);
								int numOfMuts02 = childJ.getNumOfMuts();

								if (numOfMuts02 > 0) {
									String[] uniqueCountryAndProvinceJ = getUniqueCountryAndProvince(childJ);

									if (uniqueCountryAndProvinceJ != null) {

										if (targetCountry.equals(uniqueCountryAndProvinceJ[0])
												&& isSameProvince(targetProvince, uniqueCountryAndProvinceJ[1])) {
											node.removeChild(childIndexJ);
											node.removeChild(childIndexI); // childIndexJ > childIndexI

											Node midNode = new DefaultNode();
											midNode.addChild(child);
											midNode.addChild(childJ);

											node.addChild(midNode);

											midNode.setSize(child.getSize() + childJ.getSize());

											System.out.println(
													"clusterZeroMutWithNonZeroMutByCountryAndProvince: targetCountry "
															+ targetCountry + " targetProvince " + targetProvince + " "
															+ childIndexI + " " + childIndexJ + " size "
															+ child.getSize() + " " + childJ.getSize()
															+ " numOfOriginalChildren " + numOfOriginalChildren);

											found = true;
											break;
										}
									}

								}
							}

							if (!found) {
								for (int childIndexJ = childIndexI - 1; childIndexJ >= 0; childIndexJ--) {
									Node childJ = node.getChildAt(childIndexJ);
									int numOfMuts02 = childJ.getNumOfMuts();

									if (numOfMuts02 > 0) {
										String[] uniqueCountryAndProvinceJ = getUniqueCountryAndProvince(childJ);
										if (uniqueCountryAndProvinceJ != null) {

											if (targetCountry.equals(uniqueCountryAndProvinceJ[0])
													&& isSameProvince(targetProvince, uniqueCountryAndProvinceJ[1])) {
												node.removeChild(childIndexI); // childIndexI > childIndexJ
												node.removeChild(childIndexJ);

												Node midNode = new DefaultNode();
												midNode.addChild(child);
												midNode.addChild(childJ);

												node.addChild(midNode);

												midNode.setSize(child.getSize() + childJ.getSize());

												childIndexI--;

												System.out.println(
														"clusterZeroMutWithNonZeroMutByCountryAndProvince: targetCountry "
																+ targetCountry + " targetProvince " + targetProvince
																+ " " + childIndexI + " " + childIndexJ + " size "
																+ child.getSize() + " " + childJ.getSize()
																+ " numOfOriginalChildren " + numOfOriginalChildren);

												break;
											}

										}
									}
								}
							}

						}

					}
				}
			}
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			Node child = node.getChildAt(i);
			clusterZeroMutWithNonZeroMutByCountryAndProvince(child);
		}
	}

//	protected void splitLargePolytomyByCountry(Node node) {
//		int numOfOriginalChildren = node.getChildCount();
//		
//		if (numOfOriginalChildren > 2 && node != root_hcov19) {
//			
//			List<String> listOfCountries = new ArrayList<String>(numOfOriginalChildren);
//			for (int childIndexI = 0; childIndexI < numOfOriginalChildren; childIndexI++) {
//				
//				Node child = node.getChildAt(childIndexI);
//				
//				if (child.getChildCount() == 0) {
//					String country = child.getVirusStrain().country;
//					listOfCountries.add(country);
//				}
//				else {
//					List<Node> leafs = getLeafs(child);
//					
//					countryCounter.clear();
//					
//					int numOfLeafs = leafs.size();
//					for (int i = 0; i < numOfLeafs; i ++) {
//						
//						Node leaf = leafs.get(i);
//						if (leaf.getVirusStrain().country != null) {
//							recordOneCountry(leaf.getVirusStrain().country, countryCounter);
//						}
//					}
//					
//					String majorCountry = getMajorCountry();
//					listOfCountries.add(majorCountry);
//				}
//			}
//			
//			countryCounter.clear();
//			for (int i = 0; i < listOfCountries.size(); i ++) {
//				recordOneCountry(listOfCountries.get(i), countryCounter);
//			}
//			
//			if (countryCounter.size() > 1) {
//				Set<String> keySet = countryCounter.keySet();
//				Iterator<String> iterator = keySet.iterator();
//				
//				while (iterator.hasNext()) {
//					String chosenCountry = iterator.next();
//					Integer freq = countryCounter.get( chosenCountry );
//					
//					if (freq > 1) {
//						
//						System.out.println("splitLargePolytomyByCountry: numOfCountries " + countryCounter.size() + " " + chosenCountry + " freq " + freq + " node.size " + node.getSize());
//						
//						List<Node> subLeaves = new ArrayList<Node>(freq);
//						
//						int cladeSize = 0;
//						
//						int numOfUpdatedChildren = node.getChildCount();
//						for (int childIndexI = numOfUpdatedChildren - 1; childIndexI >= 0; childIndexI --) {
//							
//							String viralCountry = listOfCountries.get(childIndexI);
//							if ( viralCountry != null && viralCountry.equalsIgnoreCase(chosenCountry) ) {
//								Node child = node.getChildAt(childIndexI);
//								
//								subLeaves.add(child);
//								node.removeChild(childIndexI);
//								
//								listOfCountries.remove(childIndexI);
//								
//								cladeSize += child.getSize();
//							}
//						}
//						
//						Node clade = new DefaultNode();
//						node.addChild(clade);
//						
//						listOfCountries.add(chosenCountry);
//						
//						for (int i = 0; i < subLeaves.size(); i ++) {
//							clade.addChild( subLeaves.get(i) );
//						}
//						
//						clade.setSize( cladeSize );
//					}
//				}
//			}
//			
//		}
//		
//		for (int i = 0; i < node.getChildCount(); i++) {
//			Node child = node.getChildAt(i);
//			splitLargePolytomyByCountry(child);
//		}
//	}

	/**
	 * If all children have no mutations, these children would be clustered
	 * according to country information.
	 * 
	 * @title splitLargePolytomyWithZeroMutationByCountry
	 * @createdDate 2020-12-15 16:31
	 * @lastModifiedDate 2020-12-15 16:31
	 * @author evolgen
	 * 
	 * @param node
	 * @return void
	 */
	protected void splitLargePolytomyWithZeroMutationByCountry(Node node) {
		int numOfOriginalChildren = node.getChildCount();

		if (numOfOriginalChildren > 2 && node != root_hcov19) {

			boolean allZeroMut = true;
			for (int childIndexI = 0; childIndexI < numOfOriginalChildren; childIndexI++) {

				Node child = node.getChildAt(childIndexI);
				if (child.getNumOfMuts() > 0) {
					allZeroMut = false;
					break;
				}
			}

			if (allZeroMut) { // All child branches have 0-mutation.

				countryCounter.clear();
				for (int childIndexI = 0; childIndexI < numOfOriginalChildren; childIndexI++) {

					Node child = node.getChildAt(childIndexI);

					if (child.getChildCount() == 0) {
						if (child.getVirusStrain().country != null) {
							recordOneCountry(child.getVirusStrain().country, countryCounter);
						}

					}
				}

				if (countryCounter.size() > 1) {
					Set<String> keySet = countryCounter.keySet();
					Iterator<String> iterator = keySet.iterator();

					while (iterator.hasNext()) {
						String chosenCountry = iterator.next();
						Integer freq = countryCounter.get(chosenCountry);

						if (freq > 1) {

							System.out.println("splitLargePolytomyWithZeroMutationByCountry: numOfCountries "
									+ countryCounter.size() + " " + chosenCountry + " freq " + freq + " node.size "
									+ node.getSize());

							List<Node> subLeaves = new ArrayList<Node>(freq);

							int cladeSize = 0;

							int numOfUpdatedChildren = node.getChildCount();
							for (int childIndexI = numOfUpdatedChildren - 1; childIndexI >= 0; childIndexI--) {

								Node child = node.getChildAt(childIndexI);
								if (child.getChildCount() == 0) {
									String viralCountry = child.getVirusStrain().country;
									if (viralCountry != null && viralCountry.equalsIgnoreCase(chosenCountry)) {

										subLeaves.add(child);
										node.removeChild(childIndexI);

										cladeSize += child.getSize();
									}
								}
							}

							Node clade = new DefaultNode();
							node.addChild(clade);

							for (int i = 0; i < subLeaves.size(); i++) {
								clade.addChild(subLeaves.get(i));
							}

							clade.setSize(cladeSize);
						}
					}
				}

			}

		}

		for (int i = 0; i < node.getChildCount(); i++) {
			Node child = node.getChildAt(i);
			splitLargePolytomyWithZeroMutationByCountry(child);
		}
	}

	protected boolean isSameProvince(String province01, String province02) {
		if (province01 == null)
			return false;
		if (province02 == null)
			return false;

		int length01 = province01.length();
		int length02 = province02.length();

		if (length01 == 0 || length02 == 0)
			return false;

		if (length01 == length02) {
			return province01.equalsIgnoreCase(province02);
		} else if (length01 > length02) {

			int index = province01.indexOf(province02);
			return (index != -1);

		} else {
			// Province: Beijing
			// Province: Beijing/Beijing
			int index = province02.indexOf(province01);
			return (index != -1);
		}
	}

	protected void neighboredFalseBackInsertions(Node node) {
		int numOfChildren = node.getChildCount();

		if (numOfChildren > 0 && node != root_hcov19) {

			for (int childIndexI = 0; childIndexI < numOfChildren; childIndexI++) {
				Node child = node.getChildAt(childIndexI);

				if (sharedBackInsertions(node, child)) {

					List<Node> otherChildren = new ArrayList<Node>(numOfChildren - 1);
					for (int childIndexJ = 0; childIndexJ < numOfChildren; childIndexJ++) {
						if (childIndexI != childIndexJ) {
							Node otherChild = node.getChildAt(childIndexJ);
							otherChildren.add(otherChild);
						}
					}

					DefaultBranch branchParent = (DefaultBranch) (node.getBranch());
					ArrayList<Mutation> listedMutsParent = (ArrayList<Mutation>) (branchParent.getUserObject());

					DefaultBranch branchChild = (DefaultBranch) (child.getBranch());
					ArrayList<Mutation> listedMutsChild = (ArrayList<Mutation>) (branchChild.getUserObject());

					int numOfMutsParent = listedMutsParent.size();

					for (int i = numOfMutsParent - 1; i >= 0; i--) {

						Mutation mutParent = listedMutsParent.get(i);
						int pos01 = mutParent.getPosition();

						// Note: listedMutsChild.size() could change during the loop, so it cannot be
						// set as a constant value.
						for (int j = listedMutsChild.size() - 1; j >= 0; j--) {

							Mutation mutChild = listedMutsChild.get(j);
							if (pos01 == mutChild.getPosition()) {

								if (isBackInsertions(mutParent, mutChild)) {

									listedMutsParent.remove(i);
									mutChild.ancestralAllele = mutParent.ancestralAllele;

									for (int k = 0; k < otherChildren.size(); k++) {
										Node otherChild = otherChildren.get(k);
										appendMut(otherChild, mutParent.clone());
									}

									break;
								}
							}

						}

					}
				}
			}

		}

		for (int i = 0; i < numOfChildren; i++) {
			Node child = node.getChildAt(i);
			neighboredFalseBackInsertions(child);
		}

	}

	protected boolean sharedBackInsertions(Node nodeParent, Node nodeChild) {

		boolean shared = false;

		DefaultBranch branchParent = (DefaultBranch) (nodeParent.getBranch());
		ArrayList<Mutation> listedMutsParent = (ArrayList<Mutation>) (branchParent.getUserObject());

		DefaultBranch branchChild = (DefaultBranch) (nodeChild.getBranch());
		ArrayList<Mutation> listedMutsChild = (ArrayList<Mutation>) (branchChild.getUserObject());

		int numOfMutsParent = listedMutsParent.size();
		int numOfMutsChild = listedMutsChild.size();

		for (int i = 0; i < numOfMutsParent; i++) {

			if (!shared) {
				Mutation mutParent = listedMutsParent.get(i);
				int posParent = mutParent.getPosition();

				for (int j = 0; j < numOfMutsChild; j++) {
					Mutation mutChild = listedMutsChild.get(j);
					if (posParent == mutChild.getPosition()) {

						if (isBackInsertions(mutParent, mutChild)) {
							shared = true;
							break;
						}
					}

				}
			}

		}

		return shared;
	}

	protected boolean isBackInsertions(Mutation mutParent, Mutation mutChild) {

		boolean backInsertions = false;

		if (mutParent.getPosition() == mutChild.getPosition()) {

			if (mutParent.isIndel() && mutChild.isIndel()) {

				if (mutParent.derivedAllele.equals("-") && mutChild.ancestralAllele.equals("-")) {
					backInsertions = true;
				}
			}
		}

		return backInsertions;
	}

	protected void normalizeProbabilities(double[] logValues, double[] probabilities) {
		int length = probabilities.length;

		classOfSummation_newExposure.setValues(logValues, length);
		double logSum = classOfSummation_newExposure.getSum_Log(0, length);

		for (int i = 0; i < length; i++) {
			double substracted = logValues[i] - logSum;
			probabilities[i] = Math.exp(substracted);
		}
	}

	protected void initialTabulatedMaxLogLs(Node node) {

		int childCount = node.getChildCount();

		for (int i = 0; i < childCount; i++) {
			initialTabulatedMaxLogLs(node.getChildAt(i));
		}

		int obsNumOfMuts = node.getNumOfMuts(); // including indels

		clearBufferedMaxLogLs();

		TabulatedMaxLogLs tabulatedMaxLogLs = node.getTabulatedMaxLogLs();

		if (childCount == 0) {

			int collectionDateIndex = node.getDayIndex();

			double[] logLs_givenBranchLength_newExposure = tabulatedLogL_GivenBranchLength.getLogLs(obsNumOfMuts);

			int validedNumOfDays = maxNumOfConsideredDays - collectionDateIndex - minBranchLengthInDays;

			// src, srcPos, dest, destPos, length
			System.arraycopy(logLs_givenBranchLength_newExposure, minBranchLengthInDays, bufferedMaxLogLs_newExposure,
					collectionDateIndex + minBranchLengthInDays, validedNumOfDays);

			int golbalMaxLogL_index_newExposure = getMaxIndex(collectionDateIndex + minBranchLengthInDays,
					maxNumOfConsideredDays, bufferedMaxLogLs_newExposure);

			for (int dayIndexOfParent = collectionDateIndex; dayIndexOfParent < maxNumOfConsideredDays; dayIndexOfParent++) {

				bufferedLogEq3Values_newExposure[dayIndexOfParent] = bufferedMaxLogLs_newExposure[dayIndexOfParent]; // See
																														// the
																														// Equation
																														// 3
																														// in
																														// Sagulenko
																														// et
																														// al
																														// (2018),
																														// Virus
																														// Evolution

			}

			tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

			tabulatedMaxLogLs.setLogEq3Values(bufferedLogEq3Values_newExposure);

			tabulatedMaxLogLs.setMaxLogL_index(golbalMaxLogL_index_newExposure);

		} else {

			if (node == root_hcov19) {

				double maxLogL = -Double.MAX_VALUE;
				int estDayIndexOfNode = -1;

				for (int dayIndexOfRoot = maxNumOfConsideredDays - 1; dayIndexOfRoot >= 0; dayIndexOfRoot--) {

					double logL_children = 0;
					double log_Cn_prime = 0;

					for (int childIndex = 0; childIndex < childCount; childIndex++) {
						Node child = node.getChildAt(childIndex);
						TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

						logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(dayIndexOfRoot);
						log_Cn_prime += childTabulatedMaxLogLs.getLogEq3Value_newExposure(dayIndexOfRoot);

						if (logL_children <= lowestBoundOfLogL)
							break;
					}

					bufferedMaxLogLs_newExposure[dayIndexOfRoot] = logL_children;

					bufferedLogEq3Values_newExposure[dayIndexOfRoot] = log_Cn_prime;

					if (maxLogL < logL_children) {
						maxLogL = logL_children;
						estDayIndexOfNode = dayIndexOfRoot;
					}

					if (logL_children <= lowestBoundOfLogL)
						break;
				}

				tabulatedMaxLogLs.setLogEq3Values(bufferedLogEq3Values_newExposure);

				normalizeProbabilities(bufferedLogEq3Values_newExposure, marginalProbabilities);

				tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

				tabulatedMaxLogLs.setMarginalProbabilities(marginalProbabilities);

				tabulatedMaxLogLs.setMaxLogL_index(estDayIndexOfNode);

				root_hcov19.setMaxLogL(maxLogL);
				root_hcov19.setDayIndex(estDayIndexOfNode);
				root_hcov19.setDate(getDate(estDayIndexOfNode));

			} else {
				double[] logLs_givenBranchLength_newExposure = tabulatedLogL_GivenBranchLength.getLogLs(obsNumOfMuts);

				double golbalMaxLogL_newExposure = -Double.MAX_VALUE;

				int golbalMaxLogL_index_newExposure = -1;

				for (int dayIndexOfParent = maxNumOfConsideredDays - 1; dayIndexOfParent >= 0; dayIndexOfParent--) {

					double maxLogL_newExposure = -Double.MAX_VALUE;

					int estBranchLengthOfNode_newExposure = 0;

					for (int branchLengthOfNode = minBranchLengthInDays; branchLengthOfNode <= dayIndexOfParent; branchLengthOfNode++) {

						int nodeDayIndex = dayIndexOfParent - branchLengthOfNode;

						double logL_children = 0;

						for (int childIndex = 0; childIndex < childCount; childIndex++) {
							Node child = node.getChildAt(childIndex);

							TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

							logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(nodeDayIndex);

							if (logL_children <= lowestBoundOfLogL)
								break;
						}

						double logL_newExposure = logLs_givenBranchLength_newExposure[branchLengthOfNode]
								+ logL_children;

						classOfSummation_newExposure.setValue(branchLengthOfNode, logL_newExposure);

						if (maxLogL_newExposure < logL_newExposure) {
							maxLogL_newExposure = logL_newExposure;
							estBranchLengthOfNode_newExposure = branchLengthOfNode;
						}
					}

					if (golbalMaxLogL_newExposure < maxLogL_newExposure) {
						golbalMaxLogL_newExposure = maxLogL_newExposure;
						golbalMaxLogL_index_newExposure = dayIndexOfParent;
					}

					bufferedMaxLogLs_newExposure[dayIndexOfParent] = maxLogL_newExposure;

					bufferedEstBranchLengthOfNode_newExposure[dayIndexOfParent] = estBranchLengthOfNode_newExposure;

					bufferedLogEq3Values_newExposure[dayIndexOfParent] = classOfSummation_newExposure
							.getSum_Log(minBranchLengthInDays, dayIndexOfParent + 1);

					if (maxLogL_newExposure <= lowestBoundOfLogL)
						break;
				}

				tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

				tabulatedMaxLogLs.setEstBranchLengthOfNode(bufferedEstBranchLengthOfNode_newExposure);

				tabulatedMaxLogLs.setLogEq3Values(bufferedLogEq3Values_newExposure);

				tabulatedMaxLogLs.setMaxLogL_index(golbalMaxLogL_index_newExposure);
			}
		}
	}

	protected void initialTabulatedMaxLogLs_backward(Node node) {

		int childCount = node.getChildCount();

		TabulatedMaxLogLs tabulatedMaxLogLs = node.getTabulatedMaxLogLs();
		int obsNumOfMuts = node.getNumOfMuts(); // including indels

		clearBufferedMaxLogLs();

		if (childCount == 0) {
			int collectionDateIndex = node.getDayIndex();

			double[] logLs_givenBranchLength_newExposure = tabulatedLogL_GivenBranchLength.getLogLs(obsNumOfMuts);

			int validedNumOfDays = maxNumOfConsideredDays - collectionDateIndex - minBranchLengthInDays;
			// src, srcPos, dest, destPos, length

			System.arraycopy(logLs_givenBranchLength_newExposure, minBranchLengthInDays, bufferedMaxLogLs_newExposure,
					collectionDateIndex + minBranchLengthInDays, validedNumOfDays);

			int golbalMaxLogL_index_newExposure = getMaxIndex(collectionDateIndex + minBranchLengthInDays,
					maxNumOfConsideredDays, bufferedMaxLogLs_newExposure);

			tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

			tabulatedMaxLogLs.setMaxLogL_index(golbalMaxLogL_index_newExposure);

		} else {

			if (node == root_hcov19) {

				double maxLogL = -Double.MAX_VALUE;
				int estDayIndexOfNode = -1;

				for (int dayIndexOfRoot = maxNumOfConsideredDays - 1; dayIndexOfRoot >= 0; dayIndexOfRoot--) {

					double logL_children = 0;

					for (int childIndex = 0; childIndex < childCount; childIndex++) {
						Node child = node.getChildAt(childIndex);
						TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

						logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(dayIndexOfRoot);

						if (logL_children <= lowestBoundOfLogL)
							break;

					}

					bufferedMaxLogLs_newExposure[dayIndexOfRoot] = logL_children;

					if (maxLogL < logL_children) {
						maxLogL = logL_children;
						estDayIndexOfNode = dayIndexOfRoot;
					}

					if (logL_children <= lowestBoundOfLogL)
						break;
				}

				tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

				tabulatedMaxLogLs.setMaxLogL_index(estDayIndexOfNode);

				root_hcov19.setMaxLogL(maxLogL);
				root_hcov19.setDayIndex(estDayIndexOfNode);
				root_hcov19.setDate(getDate(estDayIndexOfNode));

			} else {

				double[] logLs_givenBranchLength_newExposure = tabulatedLogL_GivenBranchLength.getLogLs(obsNumOfMuts);

				double golbalMaxLogL_newExposure = -Double.MAX_VALUE;

				int golbalMaxLogL_index_newExposure = -1;

				for (int dayIndexOfParent = maxNumOfConsideredDays - 1; dayIndexOfParent >= 0; dayIndexOfParent--) {

					double maxLogL_newExposure = -Double.MAX_VALUE;

					int estBranchLengthOfNode_newExposure = 0;

					for (int branchLengthOfNode = minBranchLengthInDays; branchLengthOfNode <= dayIndexOfParent; branchLengthOfNode++) {

						int nodeDayIndex = dayIndexOfParent - branchLengthOfNode;

						double logL_children = 0;

						for (int childIndex = 0; childIndex < childCount; childIndex++) {
							Node child = node.getChildAt(childIndex);
							TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

							logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(nodeDayIndex);

							if (logL_children <= lowestBoundOfLogL)
								break;

						}

						double logL_newExposure = logLs_givenBranchLength_newExposure[branchLengthOfNode]
								+ logL_children;

						if (maxLogL_newExposure < logL_newExposure) {
							maxLogL_newExposure = logL_newExposure;
							estBranchLengthOfNode_newExposure = branchLengthOfNode;
						}
					}

					if (golbalMaxLogL_newExposure < maxLogL_newExposure) {
						golbalMaxLogL_newExposure = maxLogL_newExposure;
						golbalMaxLogL_index_newExposure = dayIndexOfParent;
					}

					bufferedMaxLogLs_newExposure[dayIndexOfParent] = maxLogL_newExposure;

					bufferedEstBranchLengthOfNode_newExposure[dayIndexOfParent] = estBranchLengthOfNode_newExposure;

					if (maxLogL_newExposure <= lowestBoundOfLogL)
						break;

				}

				tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

				tabulatedMaxLogLs.setEstBranchLengthOfNode(bufferedEstBranchLengthOfNode_newExposure);

				tabulatedMaxLogLs.setMaxLogL_index(golbalMaxLogL_index_newExposure);

			}
		}

		if (node != root_hcov19 && node != root) {

			initialTabulatedMaxLogLs_backward(node.getParent());
		}

	}

	protected int getMaxIndex(double[] values) {
		return getMaxIndex(0, values.length, values);
	}

	protected int getMaxIndex(int startIndex, int endIndex, double[] values) {
		double max = -Double.MAX_VALUE;
		int maxIndex = -1;

		for (int i = startIndex; i < endIndex; i++) {
			double value = values[i];
			if (max < value) {
				max = value;
				maxIndex = i;
			}
		}

		return maxIndex;
	}

	protected void initialTabulatedMaxLogLs_MultiSplit(Node node) {

		int childCount = node.getChildCount();

		for (int i = 0; i < childCount; i++) {
			initialTabulatedMaxLogLs_MultiSplit(node.getChildAt(i));
		}

		TabulatedMaxLogLs tabulatedMaxLogLs = node.getTabulatedMaxLogLs();

		int obsNumOfMuts = node.getNumOfMuts(); // including indels

		clearBufferedMaxLogLs();

		if (obsNumOfMuts > 100) {
			printMutations(obsNumOfMuts, node);
		}

		if (childCount == 0) {
			int collectionDateIndex = node.getDayIndex();

			double[] logLs_givenBranchLength_newExposure = tabulatedLogL_GivenBranchLength.getLogLs(obsNumOfMuts);

			int validedNumOfDays = maxNumOfConsideredDays - collectionDateIndex - minBranchLengthInDays;
			// src, srcPos, dest, destPos, length
			System.arraycopy(logLs_givenBranchLength_newExposure, minBranchLengthInDays, bufferedMaxLogLs_newExposure,
					collectionDateIndex + minBranchLengthInDays, validedNumOfDays);

			int golbalMaxLogL_index_newExposure = getMaxIndex(collectionDateIndex + minBranchLengthInDays,
					maxNumOfConsideredDays, bufferedMaxLogLs_newExposure);

			tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

			tabulatedMaxLogLs.setMaxLogL_index(golbalMaxLogL_index_newExposure);
		} else {

			if (node == root_hcov19) {

				double maxLogL = -Double.MAX_VALUE;
				int estDayIndexOfNode = -1;

				for (int dayIndexOfRoot = maxNumOfConsideredDays - 1; dayIndexOfRoot >= 0; dayIndexOfRoot--) {

					double logL_children = 0;

					for (int childIndex = 0; childIndex < childCount; childIndex++) {
						Node child = node.getChildAt(childIndex);
						TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

						logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(dayIndexOfRoot);

						if (logL_children <= lowestBoundOfLogL)
							break;

					}

					bufferedMaxLogLs_newExposure[dayIndexOfRoot] = logL_children;

					if (maxLogL < logL_children) {
						maxLogL = logL_children;
						estDayIndexOfNode = dayIndexOfRoot;
					}

					if (logL_children <= lowestBoundOfLogL)
						break;
				}

				tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

				tabulatedMaxLogLs.setMaxLogL_index(estDayIndexOfNode);

				root_hcov19.setMaxLogL(maxLogL);
				root_hcov19.setDayIndex(estDayIndexOfNode);
				root_hcov19.setDate(getDate(estDayIndexOfNode));
			} else {

				double[] logLs_givenBranchLength_newExposure = tabulatedLogL_GivenBranchLength.getLogLs(obsNumOfMuts);

				double golbalMaxLogL_newExposure = -Double.MAX_VALUE;

				int golbalMaxLogL_index_newExposure = -1;

				for (int dayIndexOfParent = maxNumOfConsideredDays - 1; dayIndexOfParent >= 0; dayIndexOfParent--) {

					double maxLogL_newExposure = -Double.MAX_VALUE;

					int estBranchLengthOfNode_newExposure = 0;

					for (int branchLengthOfNode = minBranchLengthInDays; branchLengthOfNode <= dayIndexOfParent; branchLengthOfNode++) {

						int nodeDayIndex = dayIndexOfParent - branchLengthOfNode;

						double logL_children = 0;

						for (int childIndex = 0; childIndex < childCount; childIndex++) {
							Node child = node.getChildAt(childIndex);
							TabulatedMaxLogLs childTabulatedMaxLogLs = child.getTabulatedMaxLogLs();

							logL_children += childTabulatedMaxLogLs.getMaxLogL_newExposure(nodeDayIndex);

							if (logL_children <= lowestBoundOfLogL)
								break;

						}

						double logL_newExposure = logLs_givenBranchLength_newExposure[branchLengthOfNode]
								+ logL_children;

						if (maxLogL_newExposure < logL_newExposure) {
							maxLogL_newExposure = logL_newExposure;
							estBranchLengthOfNode_newExposure = branchLengthOfNode;
						}

					}

					if (golbalMaxLogL_newExposure < maxLogL_newExposure) {
						golbalMaxLogL_newExposure = maxLogL_newExposure;
						golbalMaxLogL_index_newExposure = dayIndexOfParent;
					}

					bufferedMaxLogLs_newExposure[dayIndexOfParent] = maxLogL_newExposure;

					bufferedEstBranchLengthOfNode_newExposure[dayIndexOfParent] = estBranchLengthOfNode_newExposure;

					if (maxLogL_newExposure <= lowestBoundOfLogL)
						break;

				}

				tabulatedMaxLogLs.setFullTabulatedMaxLogLs(bufferedMaxLogLs_newExposure);

				tabulatedMaxLogLs.setEstBranchLengthOfNode(bufferedEstBranchLengthOfNode_newExposure);

				tabulatedMaxLogLs.setMaxLogL_index(golbalMaxLogL_index_newExposure);

			}
		}
	}

	/**
	 * Count how many days between startDate and endDate.
	 * 
	 * @param startDate, inclusive
	 * @param endDate,   exclusive
	 * @return
	 */
	protected int getDiffDays(Date startDate, Date endDate) {
		if (endDate.before(startDate)) {
			System.out.println(dateFormat.format(startDate) + " " + dateFormat.format(endDate));

			throw new IllegalArgumentException();
		}

		Calendar startDateCalendar = Calendar.getInstance();
		startDateCalendar.setTime(startDate);

		Calendar endDateCalendar = Calendar.getInstance();
		endDateCalendar.setTime(endDate);

		int startYear = startDateCalendar.get(Calendar.YEAR);
		int endYear = endDateCalendar.get(Calendar.YEAR);

		int startDay = startDateCalendar.get(Calendar.DAY_OF_YEAR);
		int endDay = endDateCalendar.get(Calendar.DAY_OF_YEAR);

		int diffDays = -1;

		if (startYear == endYear) {

			diffDays = endDay - startDay;

		} else {

			if (endYear - startYear == 1) {

				diffDays = startDateCalendar.getActualMaximum(Calendar.DAY_OF_YEAR) - startDay;
				diffDays += endDay;

			} else {

				diffDays = startDateCalendar.getActualMaximum(Calendar.DAY_OF_YEAR) - startDay;

				Calendar midDateCalendar = Calendar.getInstance();
				midDateCalendar.setTime(startDate);
				for (int year = startYear + 1; year < endYear; year++) {
					midDateCalendar.add(Calendar.DAY_OF_YEAR, 1);
					diffDays += midDateCalendar.getActualMaximum(Calendar.DAY_OF_YEAR);
				}

				diffDays += endDay;

			}
		}

		return diffDays;
	}

	/**
	 * Only count single point mutations
	 * 
	 * @param node
	 * @return
	 */
	protected int getNumOfSNPsInTheTree(Node node) {

		return getNumOfSNPsInTheTree(node, false);
	}

	protected int getNumOfSNPsInTheTree(Node node, boolean includingRecFlagOnes) {
		int numOfSNPs = 0; // only count single point mutations

		if (node != root_hcov19) {
			numOfSNPs += getNumOfSNPsInOneBranch(node, includingRecFlagOnes);
		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			numOfSNPs += getNumOfSNPsInTheTree(node.getChildAt(i), includingRecFlagOnes);
		}

		return numOfSNPs;
	}

	protected int getNumOfMutsInTheTree(Node node) {
		int numOfMuts = 0;

		if (node != root_hcov19) {
			numOfMuts += node.getNumOfMuts();
		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			numOfMuts += getNumOfMutsInTheTree(node.getChildAt(i));
		}

		return numOfMuts;
	}

	protected int getNumOfBranchesWithNoMuts(Node node) {
		int numOfZeroBranches = 0;

		if (node != root_hcov19) {

			if (getNumOfMutsInOneBranch(node) == 0) {
				numOfZeroBranches++;
			}

		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			numOfZeroBranches += getNumOfBranchesWithNoMuts(node.getChildAt(i));
		}

		return numOfZeroBranches;
	}

	protected int getNumOfBranchesWithNoRecFlagSNPs(Node node) {
		int numOfZeroBranches = 0;

		if (node != root_hcov19) {

			if (getNumOfMutsInOneBranch(node, false) == 0) {
				numOfZeroBranches++;
			}

		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			numOfZeroBranches += getNumOfBranchesWithNoRecFlagSNPs(node.getChildAt(i));
		}

		return numOfZeroBranches;
	}

	public static int getNumOfIndelsInTheTree(Node node) {

		return getNumOfIndelsInTheTree(node, false);
	}

	public static int getNumOfIndelsInTheTree(Node node, boolean includingRecFlagOnes) {
		int numOfIndels = 0; // only count single point mutations

		if (node != root_hcov19) {
			numOfIndels += getNumOfIndelsInOneBranch(node, includingRecFlagOnes);
		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			numOfIndels += getNumOfIndelsInTheTree(node.getChildAt(i), includingRecFlagOnes);
		}

		return numOfIndels;
	}

	/**
	 * Only count single point mutations
	 * 
	 * @param node
	 * @return
	 */
	public static int getNumOfSNPsInOneBranch(Node node) {

		return getNumOfSNPsInOneBranch(node, false);
	}

	public static int getNumOfSNPsInOneBranch(Node node, boolean includingRecFlagOnes) {

		int numOfSNPs = 0; // only count single point mutations

		if (node != root_hcov19) {

			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int sizeOfList = listOfMuts.size();

			if (includingRecFlagOnes) {
				for (int mutIndex = 0; mutIndex < sizeOfList; mutIndex++) {

					Mutation mut = listOfMuts.get(mutIndex);
					if (!mut.isIndel()) {
						numOfSNPs++;
					}
				}
			} else {
				for (int mutIndex = 0; mutIndex < sizeOfList; mutIndex++) {

					Mutation mut = listOfMuts.get(mutIndex);
					if ((!mut.isIndel()) && (!mut.isRecFlag())) {
						numOfSNPs++;
					}
				}
			}

		}

		return numOfSNPs;
	}

	public static int getNumOfIndelsInOneBranch(Node node) {

		return getNumOfIndelsInOneBranch(node, false);
	}

	public static int getNumOfIndelsInOneBranch(Node node, boolean includingRecFlagOnes) {

		int numOfIndels = 0; // only count indels

		if (node != root_hcov19) {

			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int sizeOfList = listOfMuts.size();

			if (includingRecFlagOnes) {

				for (int mutIndex = 0; mutIndex < sizeOfList; mutIndex++) {

					Mutation mut = listOfMuts.get(mutIndex);
					if (mut.isIndel()) {
						numOfIndels++;
					}
				}
			} else {
				for (int mutIndex = 0; mutIndex < sizeOfList; mutIndex++) {

					Mutation mut = listOfMuts.get(mutIndex);
					if (mut.isIndel() && (!mut.isRecFlag())) {
						numOfIndels++;
					}
				}
			}

		}

		return numOfIndels;
	}

	/**
	 * Count single point mutations and indels
	 * 
	 * @param node
	 * @return
	 */
	public static int getNumOfMutsInOneBranch(Node node) {

		return getNumOfMutsInOneBranch(node, false);
	}

	public static int getNumOfMutsInOneBranch(Node node, boolean includingRecFlagOnes) {

		int numOfMuts = 0;

		if (node != root_hcov19) {

			List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

			int size = listOfMuts.size();

			if (includingRecFlagOnes) {
				numOfMuts = size;
			} else {
				for (int mutIndex = 0; mutIndex < size; mutIndex++) {
					Mutation mut = listOfMuts.get(mutIndex);
					if (!mut.isRecFlag()) {
						numOfMuts++;
					}
				}
			}

		}

		return numOfMuts;
	}

	public Node getRoot4Hcov19() {
		if (root.getChildCount() != 2)
			throw new IllegalArgumentException(
					"Error! The root has to be bifurcating, and now the number of root children is "
							+ root.getChildCount());
// yudalang: 下面的代码有bug
//		Node child01 = root.getChildAt(0);
//		Node child02 = root.getChildAt(1);
//
//		Node root_hcov19 = null;
//
//		if (child01.getSize() == numOfOutgroups || child02.getSize() == numOfOutgroups) {
//
//			if (child01.getSize() == numOfOutgroups) {
//				root_hcov19 = child02;
//			} else {
//				root_hcov19 = child01;
//			}
//		} else {
//
//			Node cladeWithOneOutgroup = null;
//
//			if (child01.getSize() == numOfOutgroups - 1) {
//				// Single outgroup, and the number of outgroup should be 2
//				cladeWithOneOutgroup = child02;
//			} else {
//				if (child02.getSize() == numOfOutgroups - 1) {
//					// Single outgroup, and the number of outgroup should be 2
//					cladeWithOneOutgroup = child01;
//				} else {
//					throw new IllegalArgumentException(
//							"Fatal error! Please confirm whether the number of outgroups is less than or equal to 2.");
//				}
//			}
//
//			Node grandChild01 = cladeWithOneOutgroup.getChildAt(0);
//			Node grandChild02 = cladeWithOneOutgroup.getChildAt(1);
//
//			root_hcov19 = grandChild01;
//
//			if (grandChild01.getSize() == 1) {
//				root_hcov19 = grandChild02;
//			}
//		}
//
//		System.out.println("root_hcov19.getSize() = " + root_hcov19.getSize());
//		System.out.println("root.getSize() = " + root.getSize());
//		System.out.println("numOfOutgroups = " + numOfOutgroups);
//		System.out.println("child01.getSize() = " + child01.getSize() + " child02.getSize() = " + child02.getSize());
//
//		if (root_hcov19.getSize() != root.getSize() - numOfOutgroups) {
//			throw new IllegalArgumentException(
//					"Error! Please check whether the outgroups have been named and used properly.");
//		}

		//
		Node firstChild = root.getChildAt(0);
		Node lastChild = root.getChildAt(1);

		boolean whetherFirstChildHasOutgroup = false;
		// Judge if first child of root has two children, and two children is outgroup.
		Node candidateOutgroup = firstChild.getChildAt(0);
		if (candidateOutgroup != null && OutgroupOperator.ifMeetOutgroupPrefix(candidateOutgroup.getName())) {
			Node lastNode2 = firstChild.getChildAt(1);
			if (lastNode2 != null && OutgroupOperator.ifMeetOutgroupPrefix(lastNode2.getName())) {
				whetherFirstChildHasOutgroup = true;
			} else {
				String s = "The root node should only have two children, and one of them has two outgroups!";
				throw new IllegalArgumentException(s);
			}
		}

		if (whetherFirstChildHasOutgroup) {
			return lastChild;
		} else {
			return firstChild;
		}

	}

	/**
	 * To check whether the two lineages are partially overlapped with lineages that
	 * were analyzed before.
	 * 
	 * @param ancestors01
	 * @param ancestors02
	 * @return
	 */
	protected boolean isAvailable(List<Node> ancestors01, List<Node> ancestors02) {

		boolean available = true;

		for (int index01 = ancestors01.size() - 1,
				index02 = ancestors02.size() - 1; index01 >= 0; index01--, index02--) {

			if (ancestors01.get(index01) != ancestors02.get(index02)) {

				for (; index01 >= 0; index01--) {
					Node lineage01 = ancestors01.get(index01);
					if (lineage01.getBranch().isUsed()) {
						available = false;
						break;
					}
				}

				if (available) {
					for (; index02 >= 0; index02--) {
						Node lineage02 = ancestors02.get(index02);
						if (lineage02.getBranch().isUsed()) {
							available = false;
							break;
						}
					}
				}

				break;
			}
		}

		return available;
	}

	protected int[] getNumOfCumulateMutations(Node shorterLeaf, Node longerLeaf, List<Node> shorterAncestors,
			List<Node> longerAncestors) {

		if (shorterAncestors.get(shorterAncestors.size() - 1) != longerAncestors.get(longerAncestors.size() - 1))
			throw new IllegalArgumentException();

		int[] results = new int[2]; // signal - noise

		// There are no necessary to stop the for-loop here. If the two ancestors are
		// indeed obtained from the two leaves,
		// it will stop when reaching the most recent common ancestor.
		for (int index01 = shorterAncestors.size() - 1, index02 = longerAncestors.size() - 1;; index01--, index02--) {

			// The first two ancestors must be the same (i.e. the root).
			if (shorterAncestors.get(index01) != longerAncestors.get(index02)) {

				int numOfMutation_shorterLeaf = 0;
				for (; index01 >= 0; index01--) {
					Node lineage01 = shorterAncestors.get(index01);

					int numOfMuts = lineage01.getNumOfMuts();

					numOfMutation_shorterLeaf += numOfMuts;
				}

				int numOfMutation_longerLeaf = 0;
				for (; index02 >= 0; index02--) {
					Node lineage02 = longerAncestors.get(index02);

					int numOfMuts = lineage02.getNumOfMuts();

					numOfMutation_longerLeaf += numOfMuts;
				}

				// cumulateMutations += numOfMutation_longerLeaf - numOfMutation_shorterLeaf; //
				// It could be negative. However, the most should be positive

				int signal = numOfMutation_longerLeaf;
				int noise = numOfMutation_shorterLeaf;

				results[0] = signal;
				results[1] = noise;

				break;
			}
		}

		return results;
	}

	protected Node getMostRecentCommonAncestor(Node leaf01, Node leaf02) {
		List<Node> ancestors01 = getAncestors(leaf01);
		List<Node> ancestors02 = getAncestors(leaf02);

		Node mrca = null;

		// There are no necessary to stop the for-loop here.
		for (int index01 = ancestors01.size() - 1, index02 = ancestors02.size() - 1;; index01--, index02--) {

			if (ancestors01.get(index01) != ancestors02.get(index02)) {
				mrca = ancestors01.get(index01 - 1);
				break;
			}
		}

		return mrca;
	}

	protected List<Node> getAncestors(Node leaf) {
		List<Node> ancestors = new ArrayList<Node>(numOfPossibleAncestralNodes);

		ancestors.add(leaf);

		getAncestors(leaf, ancestors);

		return ancestors;
	}

	protected void getAncestors(Node node, List<Node> ancestors) {

		Node parent = node.getParent();
		if (parent != null) {
			ancestors.add(parent);

			getAncestors(parent, ancestors);
		}
	}

	protected boolean isOutgroup(String name) {
		if (name == null)
			return false;

		name = name.toLowerCase().trim();

		boolean is_outgroup = (name.indexOf("outgroup") != -1);

		return is_outgroup;
	}

	protected void searchSpecificMutation(Node node) {
		if (node.getParent() != null) {

			DefaultBranch branch = (DefaultBranch) (node.getBranch());
			ArrayList<Mutation> listedMuts = (ArrayList<Mutation>) (branch.getUserObject());

			if (node.getChildCount() == 0 && node.getName().equals("EPI_ISL_418082")) {

				for (int currentMutIndex = listedMuts.size() - 1; currentMutIndex >= 0; currentMutIndex--) {

					// Mutation currentMut = listedMuts.get(currentMutIndex);
				}
			}
		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			searchSpecificMutation(node.getChildAt(i));
		}
	}

	protected void mergeDeletionsAndInserations(Node node) {

		// Still 0-based, in the position of alignment.
		if (node.getParent() != null) {

			DefaultBranch branch = (DefaultBranch) (node.getBranch());
			ArrayList<Mutation> listedMuts = (ArrayList<Mutation>) (branch.getUserObject());

			QSortMutations.sort(listedMuts);

			for (int currentMutIndex = listedMuts.size() - 1; currentMutIndex > 0; currentMutIndex--) {

				Mutation currentMut = listedMuts.get(currentMutIndex);

				if (currentMut.isIndel()) {
					boolean merged = false;

					for (int k = currentMutIndex - 1; k >= 0; k--) {
						Mutation preMut = listedMuts.get(k);
						if (preMut.isIndel()) {

							merged = preMut.appendIndelAtThreePrimeEnd(currentMut);

							if (merged)
								break;
						}
					}
					if (merged) {
						listedMuts.remove(currentMutIndex);
					}
				}
			}

		}

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			mergeDeletionsAndInserations(node.getChildAt(i));
		}

	}

//	protected void convertMutPositions2RefGenomePositions(Node node) {
//
//		// Still 0-based, in the position of alignment.
//
//		if (node.getParent() != null) {
//			DefaultBranch branch = (DefaultBranch) (node.getBranch());
//			ArrayList<Mutation> listedMuts = (ArrayList<Mutation>) (branch.getUserObject());
//
//			// 在转换后，T29775-|-29775T:
//			// 从纯粹的语法上看，这是两个不同的突变，T29775-指在29775这个位置有个缺失突变，但是-29775T是指在29775位置后面，29776之前产生了个插入。很有意思，这个其实是个序列比对的错误
//			for (int i = listedMuts.size() - 1; i >= 1; i--) {
//				Mutation mut01 = listedMuts.get(i - 1);
//				Mutation mut02 = listedMuts.get(i);
//
//				if (mut01.pos + 1 == mut02.pos && mut01.isIndel() && mut02.isIndel()) {
//					if (mut01.ancestralAllele.equals(mut02.derivedAllele)
//							&& mut01.derivedAllele.equals(mut02.ancestralAllele)) {
//						listedMuts.remove(i);
//						listedMuts.remove(i - 1);
//
//						i--;
//					}
//				}
//			}
//
//			int numOfMuts = listedMuts.size();
//
//			// The mutations were ordered according to the align position.
//			for (int i = 0; i < numOfMuts; i++) {
//				Mutation oneMutation = listedMuts.get(i);
//				int alignPos = oneMutation.pos;
//
//				int refGenomePos = positionConvertor.convertAlignPos2RefGenomePos(alignPos);
//
//				// the position is 0-based.
//				oneMutation.pos = refGenomePos;
//			}
//
//		}
//
//		int numOfChildren = node.getChildCount();
//		for (int i = 0; i < numOfChildren; i++) {
//			convertMutPositions2RefGenomePositions(node.getChildAt(i));
//		}
//	}

	protected char getNucleotideOfFirstValidSequences(List<SequenceI> sequences, int alignPos,
			int[] listPosOfFirstNucleotide, int[] listPosOfLastNucleotide) {

		char c_valid = 0;
		int numOfSeqs = sequences.size(); // Only for one data set

		for (int i = 0; i < numOfSeqs; i++) {

			if (listPosOfFirstNucleotide[i] <= alignPos && alignPos <= listPosOfLastNucleotide[i]) {
				char c = Character.toUpperCase(sequences.get(i).getCharAt(alignPos));

				if (c != N_site) {
					c_valid = c;
					break;
				}
			}

		}

		return c_valid;
	}

	// When the sample size for each data set is large enough, it can be judged one
	// by one.
	protected boolean isPolymorphicSite(int refPos, PositionConvertor[] positionConvertors,
			List<SequenceI>[] data_Sequences, int[][] listPosOfFirstNucleotidesForDataSet,
			int[][] listPosOfLastNucleotidesForDataSet) {

		int numOfDataSets = positionConvertors.length;

		boolean polymorphicSite = false;
		for (int dataIndex = 0; dataIndex < numOfDataSets; dataIndex++) {

			PositionConvertor positionConvertor = positionConvertors[dataIndex];

			int alignPos = positionConvertor.convertRefGenomePos2AlignPos(refPos);
			int[] listPosOfFirstNucleotide = listPosOfFirstNucleotidesForDataSet[dataIndex];
			int[] listPosOfLastNucleotide = listPosOfLastNucleotidesForDataSet[dataIndex];

			polymorphicSite = isPolymorphicSiteInOneDataSet(data_Sequences[dataIndex], alignPos,
					listPosOfFirstNucleotide, listPosOfLastNucleotide);

			if (polymorphicSite)
				break;
		}

		return polymorphicSite;
	}

	// When the sample size for each data set is large enough, it can be judged one
	// by one.
	protected boolean isPolymorphicSiteInOneDataSet(List<SequenceI> sequences, int alignPos,
			int[] listPosOfFirstNucleotide, int[] listPosOfLastNucleotide) {
		// The outgroup sequence is ignored.
		// c_firstValid != N_site
		char c_firstValid = getNucleotideOfFirstValidSequences(sequences, alignPos, listPosOfFirstNucleotide,
				listPosOfLastNucleotide);

		boolean polymorphicSite = false;
		int numOfSeqs = sequences.size(); // Only for one data set

		for (int i = 0; i < numOfSeqs; i++) {

			if (listPosOfFirstNucleotide[i] <= alignPos && alignPos <= listPosOfLastNucleotide[i]) {
				char c = Character.toUpperCase(sequences.get(i).getCharAt(alignPos));

				if (c != c_firstValid && c != N_site) {

					polymorphicSite = true;
					break;
				}
			}

		}

		return polymorphicSite;
	}

	// The outgroup is ignored.
//	protected boolean isSNP_Site(List<SequenceI> sequences, boolean[] outgoupMarks, int alignPos, int numOfSeqs, int[] listPosOfFirstNucleotide, int[] listPosOfLastNucleotide) {
//		// The outgroup sequence is ignored.
//		// c_firstValid != N_site
//		char c_firstValid = getNucleotideOfFirstValidSequences(sequences, outgoupMarks, alignPos, numOfSeqs, listPosOfFirstNucleotide, listPosOfLastNucleotide);
//
//		boolean SNP_Site = false;
//
//		for (int i = 0; i < numOfSeqs; i++) {
//
//			if (!outgoupMarks[i]) {
//				if (listPosOfFirstNucleotide[i] <= alignPos && alignPos <= listPosOfLastNucleotide[i]) {
//					char c = Character.toUpperCase(sequences.get(i).getCharAt(alignPos));
//
//					if (c != c_firstValid && c != indel && c != N_site) {
//						SNP_Site = true;
//						break;
//					}
//				}
//			}
//
//		}
//
//		return SNP_Site;
//	}

//	protected boolean isIndelSite(List<SequenceI> sequences, boolean[] outgoupMarks, int alignPos, int numOfSeqs, int[] listPosOfFirstNucleotide, int[] listPosOfLastNucleotide) {
//		// The outgroup sequence is ignored.
//		// c_firstValid != N_site
//		char c_firstValid = getNucleotideOfFirstValidSequences(sequences, outgoupMarks, alignPos, numOfSeqs, listPosOfFirstNucleotide, listPosOfLastNucleotide);
//
//		boolean indelSite = false;
//
//		if (c_firstValid != indel) {
//			for (int i = 0; i < numOfSeqs; i++) {
//
//				if (!outgoupMarks[i]) {
//					if (listPosOfFirstNucleotide[i] <= alignPos && alignPos <= listPosOfLastNucleotide[i]) {
//						char c = Character.toUpperCase(sequences.get(i).getCharAt(alignPos));
//
//						if (c == indel) {
//							indelSite = true;
//							break;
//						}
//					}
//				}
//			}
//		} else {
//			for (int i = 0; i < numOfSeqs; i++) {
//
//				if (!outgoupMarks[i]) {
//					if (listPosOfFirstNucleotide[i] <= alignPos && alignPos <= listPosOfLastNucleotide[i]) {
//						char c = Character.toUpperCase(sequences.get(i).getCharAt(alignPos));
//
//						if (c != c_firstValid) { // c_firstValid is an indel
//							indelSite = true;
//							break;
//						}
//					}
//				}
//			}
//		}
//
//		return indelSite;
//	}

	protected void setTree(Node root) {
		MainAnalysis.root = root;

		System.out.println("root.size in setTree = " + root.getSize());
		ga.setGenealogy(root, true);

		MainAnalysis.root_hcov19 = getRoot4Hcov19();
	}

	protected List<Node> getLeafs(Node root) {
		int numOfLeaves = root.getSize();
		List<Node> leaves = new ArrayList<Node>(numOfLeaves);

		ga.setGenealogy(root, true);

		List<Node> tempLeaves = ga.getLeaves();
		for (int i = 0; i < tempLeaves.size(); i++)
			leaves.add(tempLeaves.get(i));

		return leaves;
	}

	protected List<Node> getAllNodes(Node root) {
		int numOfLeaves = root.getSize();
		List<Node> nodes = new ArrayList<Node>(2 * numOfLeaves - 1); // The maximum number of nodes

		ga.setGenealogy(root, true);

		List<Node> tempNodes02 = ga.getNodes();
		for (int i = 0; i < tempNodes02.size(); i++)
			nodes.add(tempNodes02.get(i));

		return nodes;
	}

	/**
	 * the nodes which should be coalesced first -> the nodes which should be
	 * coalesced later
	 * 
	 */
	protected void sortNodesByLikelihood(List<Node> nodes, int dayIndex) {

		sortNodesByLikelihood(nodes, 0, nodes.size() - 1, dayIndex);
	}

	/**
	 * the nodes which should be coalesced first -> the nodes which should be
	 * coalesced later
	 * 
	 * @param nodes
	 * @param lo0
	 * @param hi0
	 * @param dayIndex
	 */
	protected void sortNodesByLikelihood(List<Node> nodes, int lo0, int hi0, int dayIndex) {
		int lo = lo0;
		int hi = hi0;
		Node mid;

		if (hi0 > lo0) {
			/*
			 * Arbitrarily establishing partition element as the midpoint of the array.
			 *
			 * Note: mid may not be equal to a[ ( lo0 + hi0 ) / 2 ] after a few step because
			 * the value could be changed by swap function.
			 */
			mid = nodes.get((lo0 + hi0) / 2);
			// loop through the array until indices cross
			while (lo <= hi) {
				/*
				 * find the first element that is greater than or equal to the partition element
				 * starting from the left Index.
				 */
				while ((lo < hi0) && (before(nodes.get(lo), mid, dayIndex)))
					++lo;
				/*
				 * find an element that is smaller than or equal to the partition element
				 * starting from the right Index.
				 */
				while ((hi > lo0) && (after(nodes.get(hi), mid, dayIndex)))
					--hi;
				// if the indexes have not crossed, swap
				if (lo <= hi) {
					swap(nodes, lo, hi);

					++lo;
					--hi;
				}
			}

			/*
			 * If the right index has not reached the left side of array must now sort the
			 * left partition.
			 */
			if (lo0 < hi)
				sortNodesByLikelihood(nodes, lo0, hi, dayIndex);

			/*
			 * If the left index has not reached the right side of array must now sort the
			 * right partition.
			 */
			if (lo < hi0)
				sortNodesByLikelihood(nodes, lo, hi0, dayIndex);
		}
	}

	protected boolean favorSmallerDateIndex(Node node, int dayIndex) {

		TabulatedMaxLogLs logLs = node.getTabulatedMaxLogLs();

		double logL_dayIndexMinusOne = logLs.getMaxLogL_newExposure(dayIndex - 1);
		double logL_dayIndex = logLs.getMaxLogL_newExposure(dayIndex);

		boolean favored = (logL_dayIndexMinusOne > logL_dayIndex);

		return favored;
	}

	protected boolean favorLargerDateIndex(Node node, int dayIndex) {
		TabulatedMaxLogLs logLs = node.getTabulatedMaxLogLs();

		double logL_dayIndex = logLs.getMaxLogL_newExposure(dayIndex);
		double logL_dayIndexPlusOne = logLs.getMaxLogL_newExposure(dayIndex + 1);

		boolean favored = (logL_dayIndexPlusOne > logL_dayIndex);

		return favored;
	}

	protected boolean before(Node a, Node b, int dayIndex) {
		if (a == b)
			return false;

		TabulatedMaxLogLs logLs_a = a.getTabulatedMaxLogLs();
		TabulatedMaxLogLs logLs_b = b.getTabulatedMaxLogLs();

		boolean aIsBeforeB = false;

		int maxLogL_index_a = logLs_a.getMaxLogL_index_newExposure();
		int maxLogL_index_b = logLs_b.getMaxLogL_index_newExposure();

		if (maxLogL_index_a < maxLogL_index_b) {
			aIsBeforeB = true;
		} else if (maxLogL_index_a == maxLogL_index_b) {

			double increaseOfLogL_a = logLs_a.getMaxLogL_newExposure(maxLogL_index_a)
					- logLs_a.getMaxLogL_newExposure(dayIndex);
			double increaseOfLogL_b = logLs_b.getMaxLogL_newExposure(maxLogL_index_b)
					- logLs_b.getMaxLogL_newExposure(dayIndex);

			if (dayIndex < maxLogL_index_a) {

				aIsBeforeB = (increaseOfLogL_a < increaseOfLogL_b);

			} else {
				aIsBeforeB = (increaseOfLogL_a > increaseOfLogL_b);

			}
		}

		return aIsBeforeB;
	}

	protected boolean after(Node a, Node b, int dayIndex) {
		if (a == b)
			return false;

		TabulatedMaxLogLs logLs_a = a.getTabulatedMaxLogLs();
		TabulatedMaxLogLs logLs_b = b.getTabulatedMaxLogLs();

		boolean aIsAfterB = false;

		int maxLogL_index_a = logLs_a.getMaxLogL_index_newExposure();
		int maxLogL_index_b = logLs_b.getMaxLogL_index_newExposure();

		if (maxLogL_index_b < maxLogL_index_a) {
			aIsAfterB = true;
		} else if (maxLogL_index_b == maxLogL_index_a) {

			double increaseOfLogL_a = logLs_a.getMaxLogL_newExposure(maxLogL_index_a)
					- logLs_a.getMaxLogL_newExposure(dayIndex);
			double increaseOfLogL_b = logLs_b.getMaxLogL_newExposure(maxLogL_index_b)
					- logLs_b.getMaxLogL_newExposure(dayIndex);

			if (dayIndex < maxLogL_index_a) {

				aIsAfterB = (increaseOfLogL_a > increaseOfLogL_b);

			} else {
				aIsAfterB = (increaseOfLogL_a < increaseOfLogL_b);
			}
		}

		return aIsAfterB;
	}

	protected void swap(List<Node> nodes, int i, int j) {
		Node T;
		T = nodes.get(i);
		nodes.set(i, nodes.get(j));
		nodes.set(j, T);
	}

	protected void swapSeqNames(List<String> seqNames, int i, int j) {
		String T;
		T = seqNames.get(i);
		seqNames.set(i, seqNames.get(j));
		seqNames.set(j, T);
	}

	protected void swapSeqs(List<SequenceI> sequences, int i, int j) {
		SequenceI T;
		T = sequences.get(i);
		sequences.set(i, sequences.get(j));
		sequences.set(j, T);
	}

	protected void swapValues(int[] values, int i, int j) {
		int T = values[i];
		values[i] = values[j];
		values[j] = T;
	}

	protected void sortLeaves(List<Node> refLeaves, List<String> seqNames, List<SequenceI> sequences,
			int[] listPosOfFirstNucleotide, int[] listPosOfLastNucleotide) {

		System.out.println("refLeaves.length = " + refLeaves.size() + " seqNames.size() = " + seqNames.size());

		int numOfLeaves = refLeaves.size();
		for (int i = 0; i < numOfLeaves; i++) {
			String leafName = refLeaves.get(i).getName();

			boolean found = false;
			for (int j = i; j < seqNames.size(); j++) {
				if (seqNames.get(j).equalsIgnoreCase(leafName)) {

					if (i != j) {
						swapSeqNames(seqNames, i, j);
						swapSeqs(sequences, i, j);

						swapValues(listPosOfFirstNucleotide, i, j);
						swapValues(listPosOfLastNucleotide, i, j);
					}

					found = true;
					break;

				}
			}

			if (!found) {
				System.out.println("refLeaves.length = " + refLeaves.size() + " seqNames.size() = " + seqNames.size());

				throw new IllegalArgumentException(
						"Error! Cannot find the following name in the sequences: " + leafName);
			}
		}

		for (int i = 0; i < numOfLeaves; i++) {
			String leafName = refLeaves.get(i).getName();

			if (!leafName.equals(seqNames.get(i))) {
				System.out.println("refLeaves.length = " + refLeaves.size() + " seqNames.size() = " + seqNames.size()
						+ " leafName = " + leafName + " seqName = " + seqNames.get(i));

				throw new IllegalArgumentException(
						"Error! Cannot find the following name in the sequences: " + leafName);
			}
		}
	}

	protected String getNamesOfDecesents(Node node) {

		int childCount = node.getChildCount();

		if (childCount == 0)
			return node.getName();

		String names = "";
		for (int i = 0; i < childCount; i++) {
			names += getNamesOfDecesents(node.getChildAt(i)) + " ";
		}

		return names;
	}

	protected char getSymbol4Allele(String allele, List<String> listOfAlleles) {
		int numOfAlleles = listOfAlleles.size();

		char symbol = 0;
		for (int i = 0; i < numOfAlleles; i++) {
			if (listOfAlleles.get(i).equals(allele)) {

				symbol = (char) (firstSymbolASCII + i);
				break;
			}
		}

		return symbol;
	}

	protected char getSymbol4Allele(int indexOfAllele) {
		// indel: - or 45
		// N: 78
		char symbol = (char) (firstSymbolASCII + indexOfAllele);

		return symbol;
	}

	protected String getAlleleGivenSymbol(char symbol, List<String> listOfAlleles) {
		if (symbol == indel)
			return "-";
		if (symbol == N_site)
			return "N";

		// (int)zeroChar = 48
		int index = (int) symbol - firstSymbolASCII;

		if (index < 0) {
			System.out.println("index = " + index + " symbol " + symbol + " firstSymbolASCII " + firstSymbolASCII);

			int size = listOfAlleles.size();
			for (int i = 0; i < size; i++) {
				System.out.println("i = " + i + " " + listOfAlleles.get(i));
			}
			System.out.println();
		}

		return listOfAlleles.get(index);
	}

	protected String replaceAll​(String target, String matcher, String replacement) {

		int matcherLength = matcher.length();

		int index = -1;
		while ((index = target.indexOf(matcher)) != -1) {

			target = target.substring(0, index) + replacement + target.substring(index + matcherLength);

		}

		return target;
	}

	/**
	 * fromIndex - the index from which to start the search.
	 * 
	 * @title replaceAll​
	 * @createdDate 2020-11-03 17:39
	 * @lastModifiedDate 2020-11-03 17:39
	 * @author evolgen
	 * 
	 * @param target
	 * @param fromIndex
	 * @param matcher
	 * @param replacement
	 * @return
	 * @return String
	 */
	protected String replaceAll​(String target, int fromIndex, String matcher, String replacement) {

		int matcherLength = matcher.length();

		int index = -1;
		while ((index = target.indexOf(matcher, fromIndex)) != -1) {

			target = target.substring(0, index) + replacement + target.substring(index + matcherLength);

		}

		return target;
	}

	/**
	 * Return the index of allele
	 * 
	 * @title addAllele
	 * @createdDate 2020-10-24 14:48
	 * @lastModifiedDate 2020-10-24 14:48
	 * @author evolgen
	 * 
	 * @param listOfAlleles
	 * @param allele
	 * @return
	 * @return int
	 */
	protected int addAllele(List<String> listOfAlleles, String allele) {
		int size = listOfAlleles.size();

		int indexOfAllele = -1;
		for (int i = 0; i < size; i++) {
			String oneExistedAllele = listOfAlleles.get(i);

			if (allele.equals(oneExistedAllele)) {
				indexOfAllele = i;
				break;
			} else {
				int lengthOfExistedAllele = oneExistedAllele.length();
				// Since allele != oneExistedAllele, and their distance is 0, there must be one
				// allele to have N
				if (lengthOfExistedAllele == allele.length()
						&& getDistanceBetweenTwoEqualLengthAlleles(lengthOfExistedAllele, oneExistedAllele,
								allele) == 0) {

					int numOfAmbiguousSites_listed = getNumOfAmbiguousSites(lengthOfExistedAllele, oneExistedAllele);
					int numOfAmbiguousSites_new = getNumOfAmbiguousSites(lengthOfExistedAllele, allele);

					if (numOfAmbiguousSites_listed > numOfAmbiguousSites_new) {
						// To replace the old ambiguous allele with the new one, that is less ambiguous
						listOfAlleles.set(i, allele);
					}

					indexOfAllele = i;
					break;
				}
			}
		}

		if (indexOfAllele == -1) {

			if (listOfAlleles.size() == N_SymbolASCII - firstSymbolASCII) {
				listOfAlleles.add("N"); // To skip this "N" allele
			}

			listOfAlleles.add(allele);
			indexOfAllele = listOfAlleles.size() - 1;
		}

		return indexOfAllele;
	}

	protected int getNumOfAmbiguousSites(int alleleLength, String allele) {

		int numOfAmbiguousSites = 0;
		for (int i = 0; i < alleleLength; i++) {
			char nucl01 = allele.charAt(i);

			if (Nucleotide.isAmbiguous(nucl01)) {
				numOfAmbiguousSites++;
			}
		}

		return numOfAmbiguousSites;
	}

	/**
	 * If
	 * 
	 * @title getDistanceBetweenTwoAlleles
	 * @createdDate 2020-11-22 11:24
	 * @lastModifiedDate 2020-11-22 11:24
	 * @author evolgen
	 * 
	 * @param allele01
	 * @param allele02
	 * @return
	 * @return int
	 */
	protected int getDistanceBetweenTwoAlleles(String allele01, String allele02) {

		int alleleLength01 = allele01.length();
		int alleleLength02 = allele02.length();

		int dist = 0;
		if (alleleLength01 != alleleLength02) {
			dist = 1;
		} else {
			// alleleLength01 == alleleLength02
			for (int i = 0; i < alleleLength01; i++) {
				char c01 = allele01.charAt(i);
				char c02 = allele02.charAt(i);

				if (isDifferentNucleotide(c01, c02)) {
					dist = 1;
					break;
				}
			}
		}

		return dist;
	}

	/**
	 * The length of the two alleles has to be equal with each other.
	 * 
	 * @title getDistanceBetweenTwoEqualLengthAlleles
	 * @createdDate 2020-11-22 11:23
	 * @lastModifiedDate 2020-11-22 11:23
	 * @author evolgen
	 * 
	 * @param alleleLength
	 * @param allele01
	 * @param allele02
	 * @return
	 * @return int
	 */
	protected int getDistanceBetweenTwoEqualLengthAlleles(int alleleLength, String allele01, String allele02) {
		int dist = 0;

		// alleleLength01 == alleleLength02
		for (int i = 0; i < alleleLength; i++) {
			char c01 = allele01.charAt(i);
			char c02 = allele02.charAt(i);

			if (isDifferentNucleotide(c01, c02)) {
				dist = 1;
				break;
			}
		}

		return dist;
	}

	/**
	 * 
	 * If nucl01 is the same with nucl02, return false if both of nucl01 and nucl02
	 * are ambiguous, return false
	 * 
	 * @title isDifferentNucleotide
	 * @createdDate 2020-11-22 11:05
	 * @lastModifiedDate 2020-11-22 11:05
	 * @author evolgen
	 * 
	 * @param nucl01
	 * @param nucl02
	 * @return
	 * @return boolean
	 */
	protected boolean isDifferentNucleotide(char nucl01, char nucl02) {
		boolean different = true;

		if (nucl01 == nucl02) {
			different = false;
		} else {
			nucl01 = Character.toLowerCase(nucl01);
			nucl02 = Character.toLowerCase(nucl02);

			boolean ambigious01 = Nucleotide.isAmbiguous(nucl01);
			boolean ambigious02 = Nucleotide.isAmbiguous(nucl02);

			if (ambigious01) {
				if (ambigious02) { // For example, Y & W; Y & N
					different = false;
				} else { // For example, Y & A
					char[] unpacked01 = Nucleotide.unpack(nucl01);
					int length = unpacked01.length;
					for (int i = 0; i < length; i++) {
						if (unpacked01[i] == nucl02) { // nucl02 is in the lower case
							different = false;
							break;
						}
					}
				}
			} else {
				if (ambigious02) { // For example, A & W; A & N
					char[] unpacked02 = Nucleotide.unpack(nucl02);
					int length = unpacked02.length;
					for (int i = 0; i < length; i++) {
						if (unpacked02[i] == nucl01) { // nucl01 is in the lower case
							different = false;
							break;
						}
					}
				}

				// For the fourth case, do nothing. For example, A & T is different
			}
		}

		return different;
	}

	/**
	 * 
	 * 当没有insertion的时候，即单个位点的突变，那么考虑简并碱基。 当有insertion的时候，不考虑简并碱基。
	 * 
	 * @title getAlleles
	 * @createdDate 2020-10-24 15:42
	 * @lastModifiedDate 2020-10-24 15:42
	 * @author evolgen
	 * 
	 * @param refPos
	 * @param refPosPlusOne
	 * @param numOfLeaves
	 * @param leaves
	 * @param numOfNodes
	 * @param allNodes
	 * @param positionConvertors
	 * @param data_Sequences
	 * @param hartigan1973
	 * @param fastAccessIndice
	 * @param listPosOfFirstNucleotidesForDataSet
	 * @param listPosOfLastNucleotidesForDataSet
	 * @param listOfMutations
	 * @return void
	 */
	protected void analysisOneRefPos(int refPos, int refPosPlusOne, int numOfLeaves, List<Node> leaves, int numOfNodes,
			List<Node> allNodes, PositionConvertor[] positionConvertors, List<String>[] data_Sequences,
			Hartigan1973 hartigan1973, int[][] fastAccessIndice, int[][] listPosOfFirstNucleotidesForDataSet,
			int[][] listPosOfLastNucleotidesForDataSet, List<Mutation> listOfMutations) {

		int numOfAlignmentFiles = positionConvertors.length;
		int[] startAlignPos = new int[numOfAlignmentFiles]; // inclusive
		int[] endAlignPos = new int[numOfAlignmentFiles]; // exclusive

		int maxAlleleLength = -1;
		for (int dataIndex = 0; dataIndex < numOfAlignmentFiles; dataIndex++) {

			int alignPos01 = positionConvertors[dataIndex].convertRefGenomePos2AlignPos(refPos);
			int alignPos02 = positionConvertors[dataIndex].convertRefGenomePos2AlignPos(refPosPlusOne);

			startAlignPos[dataIndex] = alignPos01;
			endAlignPos[dataIndex] = alignPos02;

			int alleleLength = alignPos02 - alignPos01;
			maxAlleleLength = (maxAlleleLength > alleleLength ? maxAlleleLength : alleleLength);
		}

		if (maxAlleleLength == 1) { // 当没有insertion的时候，即单个位点的突变，那么考虑简并碱基。
			analysisOneRefPos_SNP(startAlignPos, refPos, numOfLeaves, leaves, data_Sequences, hartigan1973,
					fastAccessIndice, listPosOfFirstNucleotidesForDataSet, listPosOfLastNucleotidesForDataSet,
					listOfMutations);
		} else {
			analysisOneRefPos_insertion(startAlignPos, endAlignPos, refPos, refPosPlusOne, numOfLeaves, leaves,
					data_Sequences, hartigan1973, fastAccessIndice, listPosOfFirstNucleotidesForDataSet,
					listPosOfLastNucleotidesForDataSet, listOfMutations);
		}

	}

	protected void analysisOneRefPos_SNP(int[] listOfAlignPos, int refPos, int numOfLeaves, List<Node> leaves,
			List<String>[] data_Sequences, Hartigan1973 hartigan1973, int[][] fastAccessIndice,
			int[][] listPosOfFirstNucleotidesForDataSet, int[][] listPosOfLastNucleotidesForDataSet,
			List<Mutation> listOfMutations) {

		hashSet.clear();
		listOfAlleles.clear();

		listOfLeavesWithAmbiguousSites.clear();

		boolean containingMissingDataAtTwoEnds = false;

		for (int leafIndex = 0; leafIndex < numOfLeaves; leafIndex++) {
			Node leaf = leaves.get(leafIndex); // The list of nodes has been sorted by the order of names and sequences.

			int[] fastAccessIndex = fastAccessIndice[leafIndex];
			int dataIndex = fastAccessIndex[0];
			int seqIndex = fastAccessIndex[1];

			int localAlignPos = listOfAlignPos[dataIndex];

			List<String> sequences = data_Sequences[dataIndex];

			char allele = sequences.get(seqIndex).charAt(localAlignPos);
			allele = Character.toUpperCase(allele);

			int[] listPosOfFirstNucleotide = listPosOfFirstNucleotidesForDataSet[dataIndex];
			int[] listPosOfLastNucleotide = listPosOfLastNucleotidesForDataSet[dataIndex];

			if (allele == indel && (localAlignPos < listPosOfFirstNucleotide[seqIndex]
					|| listPosOfLastNucleotide[seqIndex] < localAlignPos)) { // Positions are 0-based.
				allele = N_site; // This is a missing site.
				hartigan1973.setLeafStatus(leaf, allele); // The character will be converted to the uppercase.

				leaf.setNucleotideStatus(allele); // It will be reset again. The allele is in upper case.

				containingMissingDataAtTwoEnds = true;
			} else {
				hartigan1973.setLeafStatus(leaf, allele); // The character will be converted to the uppercase.

				leaf.setNucleotideStatus(allele); // It will be reset again. The allele is in upper case.

				if (Nucleotide.isAmbiguous(allele)) {
					listOfLeavesWithAmbiguousSites.add(leaf);
				}
			}

			hashSet.add(new Character(allele));
		}

		// 处理模糊碱基
		desolveAmbiguousSites(refPos, listOfLeavesWithAmbiguousSites, hartigan1973);

		int numOfAlleles = hashSet.size();

		if (numOfAlleles > 1) {
			char[] leavesPossibleStatus = new char[numOfAlleles];
			Iterator<Character> iterator = hashSet.iterator();
			for (int i = 0; i < numOfAlleles; i++) {
				leavesPossibleStatus[i] = iterator.next().charValue();
			}

			hartigan1973.setLeafs_VU_UniqueStatus(leavesPossibleStatus);
			hartigan1973.initialAncestorStatus();

			listOfMutations.clear();

			assignMut(root_hcov19, refPos, listOfMutations, containingMissingDataAtTwoEnds);
		}

	}

	protected void updateInsertionFreqCounter(Node ancestralNode, Node leaf, String ambiguousInsertion,
			int insertionLength, int minDayIndex, int maxDayIndex) {
		List<Node> sistersIncludingItself = getLeafs(ancestralNode);

		int numOfSisters = sistersIncludingItself.size();

		for (int i = 0; i < numOfSisters; i++) {
			Node sister = sistersIncludingItself.get(i);

			int sisterDayIndex = sister.getDayIndex();

			if ((!sister.isAmbiguousInsertion()) && sister != leaf && minDayIndex < sisterDayIndex
					&& sisterDayIndex < maxDayIndex) {
				// Insertion will not be the null allele due to the 5' and 3' unsequenced ends
				String sisterInsertion = sister.getInsertionAllele();

				if (sisterInsertion != null && sisterInsertion.length() == insertionLength) {

					if (insertionLength == 1) {
						if (!sisterInsertion.equals("-")) { // It is used to solve an ambiguous site, so it cannot be a
															// gap
							recordOneInsertion(sisterInsertion, insertionFreqCounter);
						}
					} else { // sisterInsertion would not be "------" because it has been handled.
						recordOneInsertion(sisterInsertion, insertionFreqCounter);
					}
				}
			}
		}
	}

	protected void desolveAmbiguousInsertions(int refPos, List<Node> listOfLeavesWithAmbiguousSites) {

		int sizeOfLeaves = listOfLeavesWithAmbiguousSites.size();
		for (int leafIndex = 0; leafIndex < sizeOfLeaves; leafIndex++) {
			Node leaf = listOfLeavesWithAmbiguousSites.get(leafIndex);

			insertionFreqCounter.clear();

			int centralDayIndex = leaf.getDayIndex();
			int minDayIndex = centralDayIndex - numOfMaxDayRangeForAmbiguousSite;
			int maxDayIndex = centralDayIndex + numOfMaxDayRangeForAmbiguousSite;

			String ambiguousInsertion = leaf.getInsertionAllele();
			int insertionLength = ambiguousInsertion.length();

			Node ancestralNode = leaf;
			while (insertionFreqCounter.isEmpty()) {
				ancestralNode = ancestralNode.getParent();

				if (ancestralNode != root) {
					updateInsertionFreqCounter(ancestralNode, leaf, ambiguousInsertion, insertionLength, minDayIndex,
							maxDayIndex);
				} else {
					break;
				}
			}

			if (!insertionFreqCounter.isEmpty()) {
				Set<String> keySet = insertionFreqCounter.keySet();
				Iterator<String> iterator = keySet.iterator();

				String candidate = null;
				int maxFreq = 0;

				while (iterator.hasNext()) {
					String allele = iterator.next();
					Integer freq = insertionFreqCounter.get(allele);

					if (freq > maxFreq) {
						candidate = allele;
						maxFreq = freq;
					}
				}

				boolean ambiguousInsertionYN = isAmbiguousInsertion(candidate);
				leaf.setInsertionAllele(candidate, ambiguousInsertionYN);

				System.out.println((refPos + 1) + " " + leaf.getName() + " insertion " + ambiguousInsertion + " new "
						+ candidate + " maxFreq " + maxFreq);
			}
		}
	}

	protected void desolveAmbiguousSites(int refPos, List<Node> listOfLeavesWithAmbiguousSites,
			Hartigan1973 hartigan1973) {

		char statusOfRefGenome = Character.toUpperCase(refGenome.getCharAt(refPos));

		int sizeOfLeaves = listOfLeavesWithAmbiguousSites.size();
		for (int leafIndex = 0; leafIndex < sizeOfLeaves; leafIndex++) {
			Node leaf = listOfLeavesWithAmbiguousSites.get(leafIndex);

			desolveAmbiguousSites(refPos, statusOfRefGenome, leaf, hartigan1973);
		}
	}

	protected void recordOneNucleartide(char nucleartide, HashMap<Character, Integer> charFreqCounter) {
		if (!charFreqCounter.containsKey(nucleartide)) {
			charFreqCounter.put(nucleartide, 1);
		} else {
			Integer freq = charFreqCounter.get(nucleartide);
			freq++;
			charFreqCounter.put(nucleartide, freq);
		}
	}

	protected void recordOneCountry(String country, HashMap<String, Integer> countryCounter) {
		if (!countryCounter.containsKey(country)) {
			countryCounter.put(country, 1);
		} else {
			Integer freq = countryCounter.get(country);
			freq++;
			countryCounter.put(country, freq);
		}
	}

	protected void recordOneInsertion(String allele, HashMap<String, Integer> insertionFreqCounter) {
		if (!insertionFreqCounter.containsKey(allele)) {
			insertionFreqCounter.put(allele, 1);
		} else {
			Integer freq = insertionFreqCounter.get(allele);
			freq++;
			insertionFreqCounter.put(allele, freq);
		}
	}

	/**
	 * Assuming the target nucleotide site is N
	 * 
	 * @title updateCharFreqCounter
	 * @createdDate 2020-11-26 11:57
	 * @lastModifiedDate 2020-11-26 11:57
	 * @author evolgen
	 * 
	 * @param ancestralNode
	 * @param leaf
	 * @return void
	 */
	protected void updateCharFreqCounter(Node ancestralNode, Node leaf, int minDayIndex, int maxDayIndex) {
		List<Node> sistersIncludingItself = getLeafs(ancestralNode);

		int size = sistersIncludingItself.size();
		for (int i = 0; i < size; i++) {
			Node sister = sistersIncludingItself.get(i);

			int sisterDayIndex = sister.getDayIndex();

			if (sister != leaf && minDayIndex < sisterDayIndex && sisterDayIndex < maxDayIndex) {
				char nuclStatus_upperCase = sister.getNucleotideStatus();

				if (nuclStatus_upperCase != indel && !Nucleotide.isAmbiguous(nuclStatus_upperCase)) {
					recordOneNucleartide(nuclStatus_upperCase, charFreqCounter);
				}
			}
		}
	}

	protected void updateCharFreqCounter(Node ancestralNode, Node leaf, Set<Character> unpackedSet_upperCase,
			int minDayIndex, int maxDayIndex) {
		List<Node> sistersIncludingItself = getLeafs(ancestralNode);

		int size = sistersIncludingItself.size();
		for (int i = 0; i < size; i++) {
			Node sister = sistersIncludingItself.get(i);

			int sisterDayIndex = sister.getDayIndex();

			if (sister != leaf && minDayIndex < sisterDayIndex && sisterDayIndex < maxDayIndex) {
				char nuclStatus_upperCase = sister.getNucleotideStatus();

				if (nuclStatus_upperCase != indel && unpackedSet_upperCase.contains(nuclStatus_upperCase)) {
					recordOneNucleartide(nuclStatus_upperCase, charFreqCounter);
				}
			}
		}
	}

	/**
	 * Try to desolve ambiguous sites by using neighboring lineages. When it is
	 * desolved, the new nucleotide is printed out.
	 * 
	 * @title desolveAmbiguousSites
	 * @createdDate 2020-11-24 11:37
	 * @lastModifiedDate 2020-11-24 11:37
	 * @author evolgen
	 * 
	 * @param refPos
	 * @param statusOfRefGenome
	 * @param leaf
	 * @param hartigan1973
	 * @return void
	 */
	protected void desolveAmbiguousSites(int refPos, char statusOfRefGenome, Node leaf, Hartigan1973 hartigan1973) {

		charFreqCounter.clear();

		int centralDayIndex = leaf.getDayIndex();
		int minDayIndex = centralDayIndex - numOfMaxDayRangeForAmbiguousSite;
		int maxDayIndex = centralDayIndex + numOfMaxDayRangeForAmbiguousSite;

		char currentNucleartide = leaf.getNucleotideStatus();

		Node ancestralNode = leaf;
		if (currentNucleartide == N_site) {

			while (charFreqCounter.isEmpty()) {
				ancestralNode = ancestralNode.getParent();

				if (ancestralNode != root) {
					updateCharFreqCounter(ancestralNode, leaf, minDayIndex, maxDayIndex);
				} else {
					break;
				}
			}
		} else {
			Set<Character> unpackedSet_upperCase = ambiguousSiteMap.get(currentNucleartide);

			while (charFreqCounter.isEmpty()) {
				ancestralNode = ancestralNode.getParent();

				if (ancestralNode != root) {
					updateCharFreqCounter(ancestralNode, leaf, unpackedSet_upperCase, minDayIndex, maxDayIndex);
				} else {
					break;
				}
			}
		}

		if (!charFreqCounter.isEmpty()) {
			Set<Character> keySet = charFreqCounter.keySet();
			Iterator<Character> iterator = keySet.iterator();

			Character candidate = null;
			int maxFreq = 0;
			int maxFreqCount = 0;

			while (iterator.hasNext()) {
				Character nucleotide = iterator.next();
				Integer freq = charFreqCounter.get(nucleotide);

				if (freq > maxFreq) {
					candidate = nucleotide;
					maxFreq = freq;
					maxFreqCount = 0;
				}

				if (freq == maxFreq) {
					maxFreqCount++;
				}
			}

			if (maxFreqCount > 1) {
				ancestralNode = ancestralNode.getParent();
				candidate = getCandidateNucleotide(ancestralNode, leaf, hartigan1973, candidate, minDayIndex,
						maxDayIndex);
			}

			leaf.setNucleotideStatus(candidate);
			hartigan1973.setLeafStatus(leaf, candidate);

			if (candidate == statusOfRefGenome) {
				System.out.println((refPos + 1) + " " + leaf.getName() + " nucleotide " + currentNucleartide + " new "
						+ candidate + " maxFreq " + maxFreq + " refGenomeStatus " + statusOfRefGenome);
			} else {
				System.out.println((refPos + 1) + " " + leaf.getName() + " nucleotide " + currentNucleartide + " new "
						+ candidate + " maxFreq " + maxFreq + " refGenomeStatus " + statusOfRefGenome
						+ " **** Please double-check this site ****");
			}
		}
	}

	protected char getCandidateNucleotide(Node ancestralNode, Node leaf, Hartigan1973 hartigan1973,
			char formerCandidate, int minDayIndex, int maxDayIndex) {

		if (ancestralNode != root) {
			charFreqCounter.clear();
			char currentNucleartide = leaf.getNucleotideStatus();

			if (currentNucleartide == N_site) {
				updateCharFreqCounter(ancestralNode, leaf, minDayIndex, maxDayIndex);
			} else {
				Set<Character> unpackedSet_upperCase = ambiguousSiteMap.get(currentNucleartide);
				updateCharFreqCounter(ancestralNode, leaf, unpackedSet_upperCase, minDayIndex, maxDayIndex);
			}

			if (!charFreqCounter.isEmpty()) {
				Set<Character> keySet = charFreqCounter.keySet();
				Iterator<Character> iterator = keySet.iterator();

				Character candidate = null;
				int maxFreq = 0;

				while (iterator.hasNext()) {
					Character nucleotide = iterator.next();
					Integer freq = charFreqCounter.get(nucleotide);

					if (freq > maxFreq) {
						candidate = nucleotide;
						maxFreq = freq;
					}
				}

				leaf.setNucleotideStatus(candidate);
				hartigan1973.setLeafStatus(leaf, candidate);

				formerCandidate = candidate;
			}
		}

		return formerCandidate;
	}

	protected boolean isAmbiguousInsertion(String allele) {
		boolean ambiguousInsertion = false;

		if (allele != null) {
			int length = allele.length();
			for (int i = 0; i < length; i++) {
				if (Nucleotide.isAmbiguous(allele.charAt(i))) {
					ambiguousInsertion = true;
					break;
				}
			}
		} else { // allele is null because it's the 5' or 3' unsequenced ends
			ambiguousInsertion = true;
		}

		return ambiguousInsertion;
	}

	protected void analysisOneRefPos_insertion(int[] startAlignPos, int[] endAlignPos, int refPos, int refPosPlusOne,
			int numOfLeaves, List<Node> leaves, List<String>[] data_Sequences, Hartigan1973 hartigan1973,
			int[][] fastAccessIndice, int[][] listPosOfFirstNucleotidesForDataSet,
			int[][] listPosOfLastNucleotidesForDataSet, List<Mutation> listOfMutations) {

		hashSet.clear();
		listOfAlleles.clear();

		listOfLeavesWithAmbiguousSites.clear();

		boolean containingMissingDataAtTwoEnds = false;

		for (int leafIndex = 0; leafIndex < numOfLeaves; leafIndex++) {

			Node leaf = leaves.get(leafIndex); // The list of nodes has been sorted by the order of names and sequences.

			int[] fastAccessIndex = fastAccessIndice[leafIndex];
			int dataIndex = fastAccessIndex[0];
			int seqIndex = fastAccessIndex[1];

			int localAlignPos = startAlignPos[dataIndex];

			List<String> sequences = data_Sequences[dataIndex];
			String allele = sequences.get(seqIndex).substring(localAlignPos, endAlignPos[dataIndex]).toUpperCase();

			// int fromIndex = 1, the first character will be ignored
			allele = replaceAll​(allele, 1, "-", "");

			int[] listPosOfFirstNucleotide = listPosOfFirstNucleotidesForDataSet[dataIndex];
			int[] listPosOfLastNucleotide = listPosOfLastNucleotidesForDataSet[dataIndex];

			if (localAlignPos < listPosOfFirstNucleotide[seqIndex]
					|| listPosOfLastNucleotide[seqIndex] < localAlignPos) { // Positions are 0-based.
				leaf.setInsertionAllele(null, true); // ambiguousInsertion
			} else {
				boolean ambiguousInsertion = isAmbiguousInsertion(allele);
				leaf.setInsertionAllele(allele, ambiguousInsertion);

				if (ambiguousInsertion) {
					listOfLeavesWithAmbiguousSites.add(leaf);
				}
			}
		}

		desolveAmbiguousInsertions(refPos, listOfLeavesWithAmbiguousSites);

		for (int leafIndex = 0; leafIndex < numOfLeaves; leafIndex++) {

			Node leaf = leaves.get(leafIndex); // The list of nodes has been sorted by the order of names and sequences.

			String insertionAllele = leaf.getInsertionAllele();

			if (insertionAllele == null) {

				insertionAllele = "N"; // This is a missing site.
				containingMissingDataAtTwoEnds = true;

				// Note: the symbol is not from the order of the list
				char symbol = N_site;
				hartigan1973.setLeafStatus(leaf, symbol); // The character will be converted to the uppercase.

				hashSet.add(symbol);
			} else {

				int alleleIndex = addAllele(listOfAlleles, insertionAllele);

				char symbol = getSymbol4Allele(alleleIndex);

				hartigan1973.setLeafStatus(leaf, symbol); // The character will be converted to the uppercase.

				hashSet.add(symbol);

			}
		}

		int numOfAlleles = hashSet.size();

		if (numOfAlleles >= maxNumOfAlleles) {
			System.out.println(
					"********************************************************************************************************");
			System.out.println("Warning! refPos = “ + (refPos + 1) + ” numOfAlleles = " + numOfAlleles
					+ " maxNumOfAlleles = " + maxNumOfAlleles);
			System.out.println(
					"********************************************************************************************************");
		}

		if (numOfAlleles > 1) {
			char[] leavesPossibleStatus = new char[numOfAlleles];
			Iterator<Character> iterator = hashSet.iterator();
			for (int i = 0; i < numOfAlleles; i++) {
				leavesPossibleStatus[i] = iterator.next().charValue();
			}

			hartigan1973.setLeafs_VU_UniqueStatus(leavesPossibleStatus);
			hartigan1973.initialAncestorStatus();

			listOfMutations.clear();

			assignInsertion(root_hcov19, refPos, refPosPlusOne, listOfMutations, listOfAlleles,
					containingMissingDataAtTwoEnds);
		}
	}

	protected void assignInsertion(Node node, int refPos, int refPosPlusOne, List<Mutation> listOfMutations,
			List<String> listOfAlleles, boolean containingMissingDataAtTwoEnds) {
		Node parent = node.getParent();

		if (node != root_hcov19) {

			char ancestralAlleleChar = parent.getNucleotideStatus();

			Individual individual = (Individual) (node.getContent());
			char currentAlleleChar = getStatus(individual, ancestralAlleleChar);

			if (containingMissingDataAtTwoEnds) {
				// The N site will not be implemented by the software (as the missing data)
				if (currentAlleleChar == N_site && ancestralAlleleChar != indel) {
					currentAlleleChar = ancestralAlleleChar;
				}
			} else {
				if (currentAlleleChar == N_site) {
					currentAlleleChar = ancestralAlleleChar;
				}
			}

			node.setNucleotideStatus(currentAlleleChar);

			if (isMutation_insertion(ancestralAlleleChar, currentAlleleChar)) {

				String ancestralAllele = getAlleleGivenSymbol(ancestralAlleleChar, listOfAlleles);
				String currentAllele = getAlleleGivenSymbol(currentAlleleChar, listOfAlleles);

				if (Mutation.isInsertionMutated(ancestralAllele, currentAllele)) {
					Mutation mutObj = new Mutation(refPos, ancestralAllele, currentAllele);
					mutObj.setMutSize(node.getSize());
					mutObj.setMutCarriers(getNamesOfDecesents(node));

					appendMut(node, mutObj);

					listOfMutations.add(mutObj);
				}

			}

		} else {
			char ancestor = Character.toUpperCase(refGenome.getCharAt(refPos));

			char[] charArray = new char[1];
			charArray[0] = ancestor;

			String alleleAncestor = new String(charArray);
			char ancestorSymbol = getSymbol4Allele(alleleAncestor, listOfAlleles);

			root_hcov19.setNucleotideStatus(ancestorSymbol);
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			assignInsertion(node.getChildAt(i), refPos, refPosPlusOne, listOfMutations, listOfAlleles,
					containingMissingDataAtTwoEnds);
		}
	}

	/**
	 * 
	 * @param node
	 * @param alignPos
	 * @param listOfMutations
	 * @return
	 */
	protected void assignMut(Node node, int refPos, List<Mutation> listOfMutations,
			boolean containingMissingDataAtTwoEnds) {
		Node parent = node.getParent();

		if (node != root_hcov19) {

			char ancestralAlleleChar = parent.getNucleotideStatus();

			Individual individual = (Individual) (node.getContent());
			char currentAlleleChar = getStatus(individual, ancestralAlleleChar);

			if (containingMissingDataAtTwoEnds) {
				// The N site will not be implemented by the software (as the missing data)
				if (currentAlleleChar == N_site && ancestralAlleleChar != indel) {
					currentAlleleChar = ancestralAlleleChar;
				}
			} else {

				boolean ambigious_ancestralAlleleChar = Nucleotide.isAmbiguous(ancestralAlleleChar);
				boolean ambigious_currentAlleleChar = Nucleotide.isAmbiguous(currentAlleleChar);

				if (ambigious_ancestralAlleleChar) {

					if (!ambigious_currentAlleleChar) {
						boolean differentNucleotide = isDifferentNucleotide(ancestralAlleleChar, currentAlleleChar);
						if (!differentNucleotide) {
							ancestralAlleleChar = currentAlleleChar;
							parent.setNucleotideStatus(ancestralAlleleChar);
						}
					}
				} else { // ancestralAllele is not ambigious
					if (ambigious_currentAlleleChar) { // currentAllele is ambigious
						boolean differentNucleotide = isDifferentNucleotide(ancestralAlleleChar, currentAlleleChar);
						if (!differentNucleotide) {
							currentAlleleChar = ancestralAlleleChar;
						}
					}
				}
			}

			node.setNucleotideStatus(currentAlleleChar);

			if (isMutation_SNP(ancestralAlleleChar, currentAlleleChar)) {

				Mutation mutObj = new Mutation(refPos, ancestralAlleleChar, currentAlleleChar);
				mutObj.setMutSize(node.getSize());
				mutObj.setMutCarriers(getNamesOfDecesents(node));

				appendMut(node, mutObj);

				listOfMutations.add(mutObj);
			}
		} else {
			char ancestor = Character.toUpperCase(refGenome.getCharAt(refPos)); // No indels

			root_hcov19.setNucleotideStatus(ancestor);
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			assignMut(node.getChildAt(i), refPos, listOfMutations, containingMissingDataAtTwoEnds);
		}
	}

	protected int max(int[] values) {
		int max = -Integer.MAX_VALUE;

		int length = values.length;
		for (int i = 0; i < length; i++) {
			max = (max > values[i] ? max : values[i]);
		}

		return max;
	}

	protected int min(int[] values) {
		int min = Integer.MAX_VALUE;

		int length = values.length;
		for (int i = 0; i < length; i++) {
			min = (min < values[i] ? min : values[i]);
		}

		return min;
	}

	protected void debug01(Node node) {
		int childCount = node.getChildCount();

		if (node.getSize() == 2) {

			String line = "";
			for (int i = 0; i < childCount; i++) {
				Node child = node.getChildAt(i);

				Individual individualChild = (Individual) (child.getContent());
				char[] ancestors = individualChild.ancestors;

				line += child.getName() + " ";
				for (int j = 0; j < ancestors.length; j++) {
					line += ancestors[j];
					if (j < ancestors.length - 1)
						line += "/";
				}
				line += " ";
			}

			line += "| ";

			Individual individual = (Individual) (node.getContent());
			char[] ancestors = individual.ancestors;

			for (int j = 0; j < ancestors.length; j++) {
				line += ancestors[j];
				if (j < ancestors.length - 1)
					line += "/";
			}

			System.out.println(line);
		}

		for (int i = 0; i < childCount; i++) {
			Node child = node.getChildAt(i);

			debug01(child);
		}
	}

	protected void printMutations() {
		HashSet<Integer> setOfPositions = new HashSet<Integer>(10000);

		recordPosOfMuts(root_hcov19, setOfPositions);

		int[] refPositions = new int[setOfPositions.size()];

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
			getMutsGivenPos(refPos, root_hcov19, listOfMutsGivenPos);

			for (int i = 0; i < listOfMutsGivenPos.size(); i++) {
				Mutation mut = listOfMutsGivenPos.get(i);

				System.out.print(mut.toString() + " " + mut.getMutSize() + " " + mut.isRecFlag());
				if (i < listOfMutsGivenPos.size() - 1) {
					System.out.print(" | ");
				}
			}

			System.out.println();
		}
	}

	protected void printMutations(int obsNumOfMuts, Node node) {
		try {
			String nodeName = node.getName();
			if (nodeName != null) {
				System.out.println(
						"***obsNumOfMuts = " + obsNumOfMuts + " node.size = " + node.getSize() + " name = " + nodeName);
			} else {
				System.out.println("***obsNumOfMuts = " + obsNumOfMuts + " node.size = " + node.getSize());
			}

			List<Mutation> listOfMutsOfOneBranch = (List<Mutation>) (node.getBranch().getUserObject());
			for (int i = 0; i < listOfMutsOfOneBranch.size(); i++) {
				System.out.print(listOfMutsOfOneBranch.get(i).toString() + " ");
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	protected void recordNumOfMuts(Node node) {

		int numOfMuts = getNumOfMutsInOneBranch(node, false); // all mutations, but not including the flagged ones.

		node.setNumOfMuts(numOfMuts);

		int numOfChildren = node.getChildCount();
		for (int i = 0; i < numOfChildren; i++) {
			recordNumOfMuts(node.getChildAt(i));
		}
	}

	// Mark recFlag.
	protected void preMarkRecFlag() {
		// 存储有突变的位置
		HashSet<Integer> setOfPositions = new HashSet<Integer>(10000);

		recordPosOfMuts(root_hcov19, setOfPositions);

		// 该位置所有的突变的列表
		List<Mutation> listOfMutsGivenPos = new ArrayList<Mutation>(1000);

		Iterator<Integer> iterator = setOfPositions.iterator();
		while (iterator.hasNext()) {
			int refPos = iterator.next();

			listOfMutsGivenPos.clear();
			getMutsGivenPos(refPos, root_hcov19, listOfMutsGivenPos);

			Mutation firstDocMutFromRoot = listOfMutsGivenPos.get(0);

			// It has been checked and is the same as Character.toUpperCase(
			// refGenome.getCharAt(refPos) )
			String rootAllele = firstDocMutFromRoot.ancestralAllele;// get the state of this pos in root

			preMarkRecFlag(refPos, rootAllele, listOfMutsGivenPos);
		}

	}

	/**
	 * These mutations have to have the same position.
	 * 
	 * @param listOfMutations
	 */
	protected void preMarkRecFlag(int alignPos, String rootAllele, List<Mutation> listOfMutations) {
		// 存储size最大，最后要将标签去掉的突变
		List<Mutation> originalMuts = new ArrayList<Mutation>(5);

		int numOfMuts = listOfMutations.size();

		for (int i = 0; i < numOfMuts; i++) {
			Mutation mut = listOfMutations.get(i);
			mut.setRecFlag(true);

			if (mut.derivedAllele.equals(rootAllele)) {
				// It won't be kept
			} else {
				boolean found = false;
				for (int j = 0; j < originalMuts.size(); j++) {
					Mutation kept = originalMuts.get(j);

					if (kept.ancestralAllele.equals(mut.ancestralAllele)
							&& kept.derivedAllele.equals(mut.derivedAllele)) {

						found = true;

						if (kept.getMutSize() < mut.getMutSize()) {
							originalMuts.set(j, mut);
						}

						break;
					}
				}

				if (!found) {

					if (mut.ancestralAllele.equals(rootAllele)) {
						originalMuts.add(mut);
					} else {

						for (int j = 0; j < originalMuts.size(); j++) {
							Mutation kept = originalMuts.get(j);

							if (kept.derivedAllele.equals(mut.ancestralAllele)) {
								originalMuts.add(mut);
								break;
							}
						}

					}
				}
			}
		}

		for (int j = 0; j < originalMuts.size(); j++) {
			Mutation kept = originalMuts.get(j);
			kept.setRecFlag(false);

//			kept.print();
		}

	}

	/**
	 * Get position of mutation in a tree with "node" as root,and put the position
	 * in HashSet "setOfPositions"
	 * 
	 * @param node
	 * @param setOfPositions
	 */
	protected void recordPosOfMuts(Node node, HashSet<Integer> setOfPositions) {

		List<Mutation> listOfMuts = (List<Mutation>) (node.getBranch().getUserObject());

		int numOfMuts = listOfMuts.size();
		for (int mutIndex = 0; mutIndex < numOfMuts; mutIndex++) {

			Mutation mut = listOfMuts.get(mutIndex);
			setOfPositions.add(new Integer(mut.pos));
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			recordPosOfMuts(node.getChildAt(i), setOfPositions);
		}
	}

	/**
	 * Get all mutations of the position “pos” in a tree with "node" as root. Then
	 * put all these mutations into the list "listOfMutsGivenPos"
	 * 
	 * @param pos
	 * @param node
	 * @param listOfMutsGivenPos
	 */
	protected void getMutsGivenPos(int pos, Node node, List<Mutation> listOfMutsGivenPos) {

		List<Mutation> listOfMutsOfOneBranch = (List<Mutation>) (node.getBranch().getUserObject());

		int numOfMuts = listOfMutsOfOneBranch.size();
		for (int mutIndex = 0; mutIndex < numOfMuts; mutIndex++) {

			Mutation mut = listOfMutsOfOneBranch.get(mutIndex);
			if (mut.pos == pos) {
				listOfMutsGivenPos.add(mut);
			}
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			getMutsGivenPos(pos, node.getChildAt(i), listOfMutsGivenPos);
		}

	}

	protected void clearMutations(Node node) {
		List<Mutation> listOfMutsOfOneBranch = (List<Mutation>) (node.getBranch().getUserObject());
		listOfMutsOfOneBranch.clear();

		node.setNumOfMuts(0);

		for (int i = 0; i < node.getChildCount(); i++) {
			clearMutations(node.getChildAt(i));
		}
	}

	protected char getStatus(Individual individual) {
		char[] status = individual.ancestors;

		boolean includingIndel = false;
		int numOfNonAmbiguousSites = countNonAmbiguousSites(status, includingIndel);

		if (numOfNonAmbiguousSites >= 1) {
			return getFirstNonAmbiguousSite(status);
		}

		return status[0];
	}

	protected char getStatus(Individual individual, char ancestorStatus) {
		char[] status = individual.ancestors;
		char target = status[0];

		if (status.length > 1) {

			ancestorStatus = Character.toUpperCase(ancestorStatus);

			if (ancestorStatus != indel) {
				boolean includingIndel = false;
				int numOfNonAmbiguousSitesAndNonIndel = countNonAmbiguousSites(status, includingIndel);

				if (numOfNonAmbiguousSitesAndNonIndel == 1) {
					target = getFirstNonIndelAndNonAmbiguousSite(status);
				} else {
					if (numOfNonAmbiguousSitesAndNonIndel > 1) {

						boolean found = false;
						int length = status.length;

						for (int i = 0; i < length; i++) {
							char c = Character.toUpperCase(status[i]);

							if (c == ancestorStatus) {
								if (c == 'A' || c == 'T' || c == 'C' || c == 'G') {
									target = c;
									found = true;

									break;
								}
							}

						}

						if (!found)
							target = getFirstNonIndelAndNonAmbiguousSite(status);
					} else { // numOfNonAmbiguousSitesAndNonIndel == 0

						// Try to get a non-indel site
						int length = status.length;
						for (int i = 0; i < length; i++) {
							char c = Character.toUpperCase(status[i]);

							if (c != indel) {
								target = c;

								break;
							}
						}
					}
				}
			} else { // ancestorStatus is an indel

				boolean foundIndel = true;
				int length = status.length;

				for (int i = 0; i < length; i++) {
					char c = Character.toUpperCase(status[i]);

					if (c == indel) {
						target = c;
						foundIndel = true;

						break;
					}

				}

				if (!foundIndel) {

					boolean includingIndel = false;
					int numOfNonAmbiguousSitesAndNonIndel = countNonAmbiguousSites(status, includingIndel);

					if (numOfNonAmbiguousSitesAndNonIndel == 1) {
						target = getFirstNonIndelAndNonAmbiguousSite(status);
					} else {
						if (numOfNonAmbiguousSitesAndNonIndel > 1) {

							length = status.length;

							for (int i = 0; i < length; i++) { // ancestorStatus is an indel
								char c = Character.toUpperCase(status[i]);

								if (c == 'A' || c == 'T' || c == 'C' || c == 'G') {
									target = c;

									break;
								}
							}
						}
					}
				}
			}
		}

		return target;
	}

	// Only for the root
	protected char getStatus(Individual individual, char ancestorStatus01, char ancestorStatus02) {

		if (ancestorStatus01 == ancestorStatus02)
			return getStatus(individual, ancestorStatus01);

		// Use the one that is not indel to infer the ancestral allele
		if (ancestorStatus01 != indel && ancestorStatus02 == indel)
			return getStatus(individual, ancestorStatus01);
		if (ancestorStatus01 == indel && ancestorStatus02 != indel)
			return getStatus(individual, ancestorStatus02);

		// Now, ancestorStatus01 and ancestorStatus02 are nucleotides, and not equal
		// with each other
		char[] status = individual.ancestors;
		char target = status[0];

		if (status.length > 1) {

			ancestorStatus01 = Character.toUpperCase(ancestorStatus01);
			ancestorStatus02 = Character.toUpperCase(ancestorStatus02);

			boolean includingIndel = false;
			int numOfNonAmbiguousSitesAndNonIndel = countNonAmbiguousSites(status, includingIndel);

			if (numOfNonAmbiguousSitesAndNonIndel == 1) {
				target = getFirstNonIndelAndNonAmbiguousSite(status);
			} else {
				if (numOfNonAmbiguousSitesAndNonIndel > 1) {

					boolean found = false;
					int length = status.length;

					for (int i = 0; i < length; i++) {
						char c = Character.toUpperCase(status[i]);

						if (c == ancestorStatus01) {
							if (c == 'A' || c == 'T' || c == 'C' || c == 'G') {
								target = c;
								found = true;

								break;
							}
						}
					}

					if (!found) {
						for (int i = 0; i < length; i++) {
							char c = Character.toUpperCase(status[i]);

							if (c == ancestorStatus02) {
								if (c == 'A' || c == 'T' || c == 'C' || c == 'G') {
									target = c;
									found = true;

									break;
								}
							}
						}
					}

					if (!found)
						target = getFirstNonIndelAndNonAmbiguousSite(status);
				} else { // numOfNonAmbiguousSitesAndNonIndel == 0

					// Try to get a non-indel site
					int length = status.length;
					for (int i = 0; i < length; i++) {
						char c = Character.toUpperCase(status[i]);

						if (c != indel) {
							target = c;

							break;
						}
					}
				}
			}
		}

		return target;
	}

	protected int countNonAmbiguousSites(char[] status, boolean includingIndel) {
		int length = status.length;

		int count = 0;

		if (includingIndel) {
			for (int i = 0; i < length; i++) {
				char c = Character.toUpperCase(status[i]);

				if (c == '-' || c == 'A' || c == 'T' || c == 'C' || c == 'G') {
					count++;
				}
			}
		} else {
			for (int i = 0; i < length; i++) {
				char c = Character.toUpperCase(status[i]);

				if (c == 'A' || c == 'T' || c == 'C' || c == 'G') {
					count++;
				}
			}
		}

		return count;
	}

	protected char getFirstNonIndelAndNonAmbiguousSite(char[] status) {
		int length = status.length;

		char target = 0;
		for (int i = 0; i < length; i++) {
			char c = Character.toUpperCase(status[i]);

			if (c == 'A' || c == 'T' || c == 'C' || c == 'G') {
				target = status[i];
				break;
			}
		}

		return target;
	}

	protected char getFirstNonAmbiguousSite(char[] status) {
		int length = status.length;

		char target = 0;
		for (int i = 0; i < length; i++) {
			char c = Character.toUpperCase(status[i]);

			if (c == '-' || c == 'A' || c == 'T' || c == 'C' || c == 'G') {
				target = status[i];
				break;
			}
		}

		return target;
	}

	protected boolean isMutation_insertion(char ancestralAllele, char derivedAllele) {

		boolean isMut = false;

		if (ancestralAllele != 'N' && derivedAllele != 'N' && ancestralAllele != derivedAllele) {

			isMut = true;

		}

		return isMut;
	}

	protected boolean isMutation_SNP(char ancestralAllele, char derivedAllele) {

		boolean isMut = false;

		if (ancestralAllele != 'N' && derivedAllele != 'N' && ancestralAllele != derivedAllele) {

			boolean ambiguousAncestralAllele = Nucleotide.isAmbiguous(ancestralAllele);
			boolean ambiguousDerivedAllele = Nucleotide.isAmbiguous(derivedAllele);

			if (ambiguousAncestralAllele && ambiguousDerivedAllele) { // R -> Y
				// Both alleles are ambiguous..... Not considered as a mutation in this case
			} else if (ambiguousAncestralAllele && (!ambiguousDerivedAllele)) { // R(A/G) -> A or Y(C/T) -> A

				char[] unpackedChars = Nucleotide.unpack(ancestralAllele); // lower cases

				// R(A/G) -> A, not a mutation
				// Y(C/T) -> A, it's a mutation
				boolean found = false;
				for (int i = 0; i < unpackedChars.length; i++) {
					if (unpackedChars[i] == Character.toLowerCase(derivedAllele)) {
						found = true;
						break;
					}
				}

				if (!found) {
					isMut = true;
				}
			} else if ((!ambiguousAncestralAllele) && ambiguousDerivedAllele) {

				char[] unpackedChars = Nucleotide.unpack(derivedAllele); // lower cases

				// A -> R(A/G), not a mutation
				// A -> Y(C/T), it's a mutation
				boolean found = false;
				for (int i = 0; i < unpackedChars.length; i++) {
					if (unpackedChars[i] == Character.toLowerCase(ancestralAllele)) {
						found = true;
						break;
					}
				}

				if (!found) {
					isMut = true;
				}
			} else { // (! ambiguousAncestralAllele) && (! ambiguousDerivedAllele)
				isMut = true;
			}
		} else {
			if (ancestralAllele == 'N' && derivedAllele == indel) {
				isMut = true;
			} else {
				if (ancestralAllele == indel && derivedAllele == 'N') {
					isMut = true;
				}
			}
		}

		return isMut;
	}

	protected void appendMut(Node node, Mutation mut) {
		DefaultBranch branch = (DefaultBranch) (node.getBranch());
		ArrayList<Mutation> listedMuts = (ArrayList<Mutation>) (branch.getUserObject());

		mut.setMutSize(node.getSize());
		mut.setMutCarriers(getNamesOfDecesents(node));

		listedMuts.add(mut);
	}

	public static void main(String[] args) {
		// 请用新的赋值方式！此处仅仅为开发调试用。

		MainAnalysis mainAnalysis = new MainAnalysis();

//		String dir = "C:\\李海鹏\\SARS-CoV-2\\10x1000testData\\";
//		String  dataInfoFileName = "10x1000out.first.total-infor.txt";
//		String      treeFileName = "out_rerooted_tree_1_8.nwk";
//		String refGenomeFileName = "NC_045512.genome.fasta";
//		String[] alignmentFileNames = {"data1.fas", "data2.fas", "data3.fas", "data4.fas", "data5.fas", "data6.fas", "data7.fas", "data8.fas"};

//		String dir = "C:\\李海鹏\\SARS-CoV-2\\fullData_4w\\";
//		String  dataInfoFileName = "all-info-end.txt";
//		String      treeFileName = "4w.rerooted.nwk";
//		String refGenomeFileName = "NC_045512.genome.fasta";
//		String[] alignmentFileNames = {"4w.fas.revised"};

		String dir = "C:\\李海鹏\\SARS-CoV-2\\fullData01\\";
		String dataInfoFileName = "pass-quality-info.txt";
		String treeFileName = "out.test1104.nwkFile.nwk.rerooted.nwk";
		String refGenomeFileName = "NC_045512.genome.fasta";
		String[] alignmentFileNames = { "ncov_align_noOutgroups.fas" };

//		String dir = "C:\\李海鹏\\SARS-CoV-2\\8万多条序列\\";
//		String dataInfoFileName = "8w.total-infor.txt";
//		String treeFileName = "8w.nwkFile.nwk";
//		String refGenomeFileName = "NC_045512.genome.fasta";
//		String[] alignmentFileNames = { "1-mafft.fas", "2-mafft.fas", "3-mafft.fas", "4-mafft.fas", "5-mafft.fas", "6-mafft.fas", "7-mafft.fas", "8-mafft.fas", "9-mafft.fas", "10-mafft.fas", "11-mafft.fas", "12-mafft.fas", "13-mafft.fas", "14-mafft.fas", "15-mafft.fas", "16-mafft.fas" };

		MainAnalysis.alignmentFiles = new File[alignmentFileNames.length];
		for (int i = 0; i < alignmentFileNames.length; i++) {
			MainAnalysis.alignmentFiles[i] = new File(dir + alignmentFileNames[i]);
		}

		MainAnalysis.dataInfoFile = new File(dir + dataInfoFileName);
		MainAnalysis.refGenomeFile = new File(dir + refGenomeFileName);
		MainAnalysis.rerootedTreeFile = new File(dir + treeFileName);

		// 这个是输出路径，用户可以指定输出路径
		MainAnalysis.outputDir = new File(dir);

		mainAnalysis.analysis();
	}
}
