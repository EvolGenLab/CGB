package egps.bosscode;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.text.ParseException;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.apache.commons.math3.stat.regression.SimpleRegression;

import egps.common.util.EGPSTimeUtil;
import egps.common.util.EGPSUtil;
import egps.module.msaoperator.alignment.sequence.Sequence;
import egps.module.msaoperator.io.seqFormat.parser.FastaParser;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.tree.GraphicsNode;
import egps.readonlydata.BasicNeedDataObtainer;
import egps.valuable.CGBNodeUtil;

/**
 * It only takes one back mutation into consideration for one branch. If there
 * are multiple back mutations on one branch, you need to run this program
 * multiple times, basing on new outcomes.
 * 
 * @title BackMutRemover
 * @createdDate 2021-01-21 15:23
 * @lastModifiedDate 2021-01-21 15:23
 * @author evolgen
 *
 */
public class BackMutRemover extends MainAnalysisBasedOnExistedResults {
//	public static File appendDirectlyMainDataFile = new File("C:\\李海鹏\\SARS-CoV-2\\数据接口文件\\文章数据\\mainDataFile.txt");
//	public static File appendDirectlyAccessionNumberFile = new File("C:\\李海鹏\\SARS-CoV-2\\数据接口文件\\文章数据\\accessionNumbers.txt");
//	public static File                   informationFile = new File("C:\\李海鹏\\SARS-CoV-2\\数据接口文件\\文章数据\\total-infor-sort.txt");

	public static File appendDirectlyMainDataFile = new File(
			"/Users/yudalang/Desktop/TempFiles/macPC_debug/data20210131/xinfadi_trancing_modify/direct_mainDataFile.txt");
	public static File appendDirectlyAccessionNumberFile = new File(
			"/Users/yudalang/Desktop/TempFiles/macPC_debug/data20210131/xinfadi_trancing_modify/direct_accessionNumbers.txt");
	public static File informationFile = new File(
			"/Users/yudalang/mainEclipseWorkSpace/Coronavirus-genome-browser/coronavirus.genome.browser/totalDoc/currentDATA/lastInforFile/20210215/total-infor-sort.txt");

//	public static File appendDirectlyMainDataFile = new File("totalDoc/currentDATA/appendTest0125/append_based_on_10turn/append_20210107_mainDataFile.txt");
//	public static File appendDirectlyAccessionNumberFile = new File("totalDoc/currentDATA/appendTest0125/append_based_on_10turn/append_20210107_accessionNumbers.txt");
//	public static File                   informationFile = new File("totalDoc/currentDATA/lastInforFile/addIndex/total-infor-sort.txt");

	public static boolean toPartitionMultiSplit = true;
	public static boolean fixedMutationRate = false;
	public static boolean shouldCreateStandardFiles = true;

	protected void run() {
		isRefining = true;

//		outputDir = new File("C:\\李海鹏\\SARS-CoV-2\\数据接口文件\\test");
//		File outputFile = new File("C:\\李海鹏\\SARS-CoV-2\\数据接口文件\\test\\mutRateForRegression.txt");
//		refGenomeFile = new File("C:\\李海鹏\\SARS-CoV-2\\fullData01\\NC_045512.genome.fasta");

		outputDir = new File("/Users/yudalang/Desktop/TempFiles/macPC_debug/data20210131/xinfadi_trancing_modify");
		File outputFile = new File(
				"/Users/yudalang/Desktop/TempFiles/macPC_debug/data20210131/xinfadi_trancing_modify/mutRateForRegression.txt");

		refGenomeFile = new File("config/bioData/sarsCov2/NC_045512.fasta");

		FastaParser fastaRefGenomeParser = new FastaParser(refGenomeFile);
		try {
			fastaRefGenomeParser.parse();
		} catch (Exception e1) {
			e1.printStackTrace();
		}
		refGenome = fastaRefGenomeParser.getSeqElements().getSequenceI(0);

		virusStrainsInfo.setFile(informationFile);
		virusStrainsInfo.loadVirusStrainsInfo();

		presentTime = EGPSTimeUtil.localDate2Date(virusStrainsInfo.getMostRecentCollectionDate());

		NCov19Data data = null;
		try {
			data = IOEncapsulator.parseSarscovFromDataFile(appendDirectlyMainDataFile,
					appendDirectlyAccessionNumberFile);
		} catch (Exception e) {
			e.printStackTrace();
		}
		GraphicsNode graphicsRootNode1 = data.getGraphicsRootNode();

		Node root = CGBNodeUtil.convertGraphicsNode2analysisNode(graphicsRootNode1);

		GenealogyAnalyzer ga = new GenealogyAnalyzer();

		ga.setGenealogy(root, true);
		System.out.println("root size = " + root.getSize());

		setTree(root);

		boolean successful = associateVirusStrainWithLeaf(root_hcov19, virusStrainsInfo);
		if (!successful) {
			throw new IllegalArgumentException("Some seq information cannot be found in the " + dataInfoFile);
		}

		initialNodeID(root_hcov19);
		String CGB4Root = getID4CGB(root_hcov19);
		System.out.println("Example: CGB4Root = " + CGB4Root);

		List<Node> leaves = ga.getLeavesOfDescendants(root_hcov19);

		// To remove back mutations, if possible
		analysis(root, informationFile, outputDir);

		setMutSize(root_hcov19);

		preMarkRecFlag();

		releaseUncessaryRecFlags(minNumOfRecFlagPerBranch, root_hcov19);

		// In the current version, I recorded all mutations, including indels, and with
		// or without flags.
		recordNumOfMuts(root_hcov19);

		estimateMutRate(root_hcov19, outputFile);

		calculateMutRate4Genes(root_hcov19, new HCoV19_GeneFactory());
	}

	protected void checkMutationToBeShortened(Node node) {
		List<Mutation> listOfMutations = node.getBranch().getUserObject();

		for (int i = 0; i < listOfMutations.size(); i++) {
			shortenMut(listOfMutations.get(i));
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			checkMutationToBeShortened(node.getChildAt(i));
		}
	}

	protected void checkDeletionAndInsertionOnSameBranch(Node node) {

		List<Mutation> listOfMutations = node.getBranch().getUserObject();

		boolean insertion = false;
		boolean deletion = false;

		for (int i = 0; i < listOfMutations.size(); i++) {
			Mutation mut = listOfMutations.get(i);

			if (mut.ancestralAllele.length() > mut.derivedAllele.length()) {
				deletion = true;
			} else if (mut.ancestralAllele.length() < mut.derivedAllele.length()) {
				insertion = true;
			}
		}

		if (deletion && insertion) {
			String log = "";
			for (int i = 0; i < listOfMutations.size(); i++) {
				Mutation mut = listOfMutations.get(i);

				if (mut.ancestralAllele.length() != mut.derivedAllele.length()) {
					log += mut + " ";
				}
			}
			System.out.println(log);
		}

		for (int i = 0; i < node.getChildCount(); i++) {
			checkDeletionAndInsertionOnSameBranch(node.getChildAt(i));
		}
	}

	/**
	 * 这个功能一定小心使用：比如CCTCAA13542CCTCA这个是指插入序列在插入之后又突变了，所以仅仅打印出来需要修改的突变。之后人工改变
	 * 
	 * 
	 * @title shortenMut
	 * @createdDate 2021-01-21 16:44
	 * @lastModifiedDate 2021-01-21 16:44
	 * @author evolgen
	 * 
	 * @param mut
	 * @return void
	 */
	protected void shortenMut(Mutation mut) {

		if (mut.ancestralAllele.length() != mut.derivedAllele.length() && mut.ancestralAllele.length() > 1) {

			int posOfMut = mut.getPosition();

			boolean identicalWithRefGenome = true;
			for (int i = 0; i < mut.ancestralAllele.length(); i++) {
				int posOfNuclSite = posOfMut + i;
				char refChar = Character.toUpperCase(refGenome.getCharAt(posOfNuclSite));

				if (refChar != mut.ancestralAllele.charAt(i)) {
					identicalWithRefGenome = false;
					break;
				}
			}

			if (identicalWithRefGenome) {

				int maxShortenedLength = (mut.ancestralAllele.length() < mut.derivedAllele.length()
						? mut.ancestralAllele.length()
						: mut.derivedAllele.length());

				int shortenedLength = 0;
				for (int i = 0; i < maxShortenedLength; i++) {

					if (mut.ancestralAllele.charAt(i) == mut.derivedAllele.charAt(i)) {
						shortenedLength++;
					} else {
						break;
					}
				}

				if (shortenedLength > 0) {
					String log = "May need to be shortened: original " + mut;

					System.out.println(log);
				}
			}
		}
	}

	// exclusive
	protected int get3PrimeEdge(Mutation mut) {
		int maxLength = (mut.ancestralAllele.length() > mut.derivedAllele.length() ? mut.ancestralAllele.length()
				: mut.derivedAllele.length());

		int edge = mut.getPosition() + maxLength;

		return edge;
	}

	public void analysis(Node root, File dataInfoFile, File outputDir) {
		BackMutRemover.outputDir = outputDir;

		String refGenomeSequence = new BasicNeedDataObtainer().getRefGenomeSequence();
		refGenome = new Sequence(referenceGenomeID, refGenomeSequence);

		virusStrainsInfo.setFile(dataInfoFile);
		virusStrainsInfo.loadVirusStrainsInfo();

		System.out.println("virusStrainsInfo.size = " + virusStrainsInfo.getNumOfStrains());

		try {
			earliestConsideredDate = dateFormat.parse(earliestConsideredDateString);
		} catch (ParseException e) {
			e.printStackTrace();
		}

		presentTime = EGPSTimeUtil.localDate2Date(virusStrainsInfo.getMostRecentCollectionDate());
		maxNumOfConsideredDays = getDiffDays(earliestConsideredDate, presentTime);

		setTree(root);

		boolean successful = associateVirusStrainWithLeaf(root_hcov19, virusStrainsInfo);
		if (!successful) {
			throw new IllegalArgumentException("Some seq information cannot be found in the " + dataInfoFile);
		}

		setMutSize(root_hcov19);

		initialNodeID(root_hcov19);
		String CGB4Root = getID4CGB(root_hcov19);
		System.out.println("Example: CGB4Root = " + CGB4Root);

		Date currentDate = Calendar.getInstance().getTime();
		System.out.println("BackMutRemover was started at " + detailedDateFormat.format(currentDate));

		checkMutationToBeShortened(root_hcov19);
		checkDeletionAndInsertionOnSameBranch(root_hcov19);

		hCoV19_GeneFactory = new HCoV19_GeneFactory();

//		try {
		setMutSize(root_hcov19);

		preMarkRecFlag();

		releaseUncessaryRecFlags(minNumOfRecFlagPerBranch, root_hcov19);

		// In the current version, I recorded all mutations, including indels, and with
		// or without flags.
		recordNumOfMuts(root_hcov19);

		summaryMutations(root_hcov19);

		// 虞达浪，先swap一下，让所有节点尽量和输出的一致，这样两个打重组标签的过程就会尽量一致。
		swapNode(root_hcov19);
//			double mutRatePerDayPerGenome = estimateMutRate(root_hcov19, new File(outputDir, "forRegression.txt"));
		// fixed one value.
		double mutRatePerDayPerGenome = 0.0553;
//			double mutRatePerDayPerGenome = 0.06 ;
		if (!fixedMutationRate) {
			mutRatePerDayPerGenome = estimateMutRate(root_hcov19);
		}

		System.out.println("mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);

		calculateMutRate4Genes(root_hcov19, hCoV19_GeneFactory);

		/////////////////////////////////////////////////////////////////////////
		// to infer the date of internal node
		/////////////////////////////////////////////////////////////////////////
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

		calculateLikelihood = new CalculateLikelihood();
		calculateLikelihood.setParameters(maxNumOfConsideredDays, mutRatePerDayPerGenome);

		tabulatedLogL_GivenBranchLength = new TabulatedLogL_GivenBranchLength(maxNumOfConsideredDays,
				mutRatePerDayPerGenome, calculateLikelihood);

		classOfSummation_newExposure = new ClassOfAverageAndSummation(maxNumOfConsideredDays);

		if (toPartitionMultiSplit) {

			Date currentDate01 = Calendar.getInstance().getTime();
			System.out.println("PartitionMultiSplit was started at " + detailedDateFormat.format(currentDate01));

			clearTabulatedMaxLogLs(root_hcov19);

			initialTabulatedMaxLogLs(root_hcov19);

			presetEstimatedDate_MultiSplit(root_hcov19);
			bipartitionMultiSplit(root_hcov19, mutRatePerDayPerGenome);
			summaryMajorSplits();

			Date currentDate02 = Calendar.getInstance().getTime();
			System.out.println("PartitionMultiSplit was finished at " + detailedDateFormat.format(currentDate02));
		}

		ga.setGenealogy(root, true);

		clearTabulatedMaxLogLs(root_hcov19);

		initialTabulatedMaxLogLs(root_hcov19);

		setEstimatedDate(root_hcov19, mutRatePerDayPerGenome);

		//完全不知道这个是干嘛的！！！！！
		mergeZeroBranchInDays(root_hcov19);
		///////////////////////////////////////////////////////////////////////////
		// Finished to infer the date
		///////////////////////////////////////////////////////////////////////////

		swapNode(root_hcov19);

		List<Node> nodes_hcov19 = getAllNodes(root_hcov19);

		double mutRatePerSitePerYear = convertMutRatePerSitePerYear(mutRatePerDayPerGenome);

		if (shouldCreateStandardFiles) {

			CreateStandardDataFilesLessMemory2proNWK createStandardDataFiles = new CreateStandardDataFilesLessMemory2proNWK();
			createStandardDataFiles.setRoot(root, root_hcov19, nodes_hcov19);
			createStandardDataFiles.setHCoV19_GeneFactory(hCoV19_GeneFactory);
			createStandardDataFiles.setAnalyzedRegion(startPosOfConsideredRegionInRefGenome,
					endPosOfConsideredRegionInRefGenome);
			createStandardDataFiles.setGenomeWideMutRate(mutRatePerSitePerYear);

			createStandardDataFiles.create();
		}

		hCoV19_GeneFactory.print();

		System.out.println();
		System.out.println("Recorded: mutRatePerSitePerYear = " + mutRatePerSitePerYear + " mutRatePerDayPerGenome = "
				+ mutRatePerDayPerGenome);
		System.out.println(
				"Root dayIndex = " + root_hcov19.getDayIndex() + " date = " + dateFormat.format(root_hcov19.getDate()));
		System.out.println();

//		} catch (Exception e) {
//			e.printStackTrace();
//			throw new IllegalArgumentException(e.getMessage());
//		}

	}

	protected boolean isB117(Node node, String B117_CGB_ID) {
		String CGB4Node = getID4CGB(node);

		return CGB4Node.equals(B117_CGB_ID);
	}

	// B117: CGB75056.84017
	//
//	protected double estimateMutRate(Node root_hcov19, File outputFile) {
//		
//		String B117_CGB_ID = "CGB75056.84017";
//		int numOfB117Progenies = 0;
//
//		SimpleRegression regression = new SimpleRegression();
//
//		String newLine = System.lineSeparator();
//		try {
//			List<Node> leaves = getLeafs(root_hcov19);
//			int numOfLeaves = leaves.size();
//
//			int zeroPoint = getDiffDays(zeroTimePoint, presentTime); // 300 days before the present. It won't change the slope
//
//			FileOutputStream out = new FileOutputStream(outputFile);
//			for (int i = 0; i < numOfLeaves; i++) {
//
//				Node leaf = leaves.get(i);
//
//				double xDays = zeroPoint - leaf.getDayIndex();
//				
//				boolean isB117Progenies = false;
//
//				double lineageSpecificMuts = 0;
//				Node node = leaf;
//				while (node != root_hcov19) {
//					lineageSpecificMuts += node.getNumOfMuts();
//					node = node.getParent();
//					
//					if (isB117(node, B117_CGB_ID)) {
//						isB117Progenies = true;
//						break;
//					}
//				}
//
//				if (isB117Progenies) {
//					numOfB117Progenies ++;
//				}
//				else {
//					regression.addData(xDays, lineageSpecificMuts);
//
//					String line =leaf.getName()+"\t"+xDays + "\t" + lineageSpecificMuts + newLine;
//					out.write(line.getBytes());
//				}
//				
//			}
//
//			out.close();
//		} catch (Exception e) {
//			e.printStackTrace();
//		}
//
//		double mutRatePerDayPerGenome = regression.getSlope();
//		double mutRatePerSitePerYear = convertMutRatePerSitePerYear(mutRatePerDayPerGenome);
//
//		System.out.println();
//		System.out.println("mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);
//		System.out.println("mutRatePerSitePerYear = " + mutRatePerSitePerYear);
//		System.out.println("numOfB117Progenies (excluded) = " + numOfB117Progenies);
//
//		return mutRatePerDayPerGenome;
//	}

	protected double estimateMutRate(Node root_hcov19, File outputFile) {

		SimpleRegression regression = new SimpleRegression();

		String newLine = System.lineSeparator();
		try {
			List<Node> leaves = getLeafs(root_hcov19);
			int numOfLeaves = leaves.size();

			int zeroPoint = getDiffDays(zeroTimePoint, presentTime); // 300 days before the present. It won't change the
																		// slope

			FileOutputStream out = new FileOutputStream(outputFile);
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

				String line = xDays + " " + lineageSpecificMuts + newLine;
				out.write(line.getBytes());
			}

			out.close();
		} catch (Exception e) {
			e.printStackTrace();
		}

		double mutRatePerDayPerGenome = regression.getSlope();

		System.out.println();
		System.out.println("regression.getIntercept() is " + regression.getIntercept() + " , expected -15.");
		System.out.println("mutRatePerDayPerGenome = " + mutRatePerDayPerGenome);

		return mutRatePerDayPerGenome;
	}


	public Node justDoRemoveProcedure(Node root) {

		ga.setGenealogy(root, true);
		setTree(root);


		System.out.println("Checking back mutations 01");
		////////////////////////////////////////////////////////
		checkBackMut(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the checking for back mutations");
		System.out.println("countCase01 = " + countCase01 + " countCase02 = " + countCase02 + " countCase03 = "
				+ countCase03 + " countCase04 = " + countCase04);
		System.out.println();

		System.out.println("Checking back mutations 02");
		////////////////////////////////////////////////////////
		checkBackMut(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the checking for back mutations");
		System.out.println("countCase01 = " + countCase01 + " countCase02 = " + countCase02 + " countCase03 = "
				+ countCase03 + " countCase04 = " + countCase04);
		System.out.println();

		System.out.println("Checking back mutations 03");
		////////////////////////////////////////////////////////
		checkBackMut(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the checking for back mutations");
		System.out.println("countCase01 = " + countCase01 + " countCase02 = " + countCase02 + " countCase03 = "
				+ countCase03 + " countCase04 = " + countCase04);
		System.out.println();

		System.out.println("Checking back mutations 04");
		////////////////////////////////////////////////////////
		checkBackMut(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the checking for back mutations");
		System.out.println("countCase01 = " + countCase01 + " countCase02 = " + countCase02 + " countCase03 = "
				+ countCase03 + " countCase04 = " + countCase04);
		System.out.println();

		System.out.println("Searching neighboring mutations 01");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();

		System.out.println("Searching neighboring mutations 02");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();

		System.out.println("Searching neighboring mutations 03");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();

		System.out.println("Searching neighboring mutations 04");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();

		System.out.println("Searching neighboring mutations 05");
		////////////////////////////////////////////////////////
		mergeNeighbors(root_hcov19);
		////////////////////////////////////////////////////////
		System.out.println("Finished the searching for neighbor mutations");
		System.out.println();

		// 最终要传出一个 root包括外群的root

		return root;
	}

	public static void main(String[] args) {

		System.out.println("This is version 2020.12.17.10.13");

		try {
			PrintStream ps = new PrintStream(new FileOutputStream(
					"/Users/yudalang/Desktop/TempFiles/macPC_debug/data20210131/xinfadi_trancing_modify/backMutRemove.out.txt"));
			System.setOut(ps);
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}

		long currentTimeMillis = System.currentTimeMillis();
		BackMutRemover backMutRemover = new BackMutRemover();

		backMutRemover.run();

//		SarsCov2Data data = null;
//		try {
//			data = Sarscov2IOEncapsulator.parseSarscovFromWebUrl(NeededResource4SARSCov2.MAIN_DATA_FILE_ZIPURL,
//					NeededResource4SARSCov2.ACCESSIONNUMBERS_ZIPURL, null);
//		} catch (Exception e) {
//			e.printStackTrace();
//		}
//				
//		Node root = backMutRemover.graphicsNode2analysisNode(data.getGraphicsRootNode());
//		backMutRemover.justDoRemoveProcedure(root);

		EGPSUtil.printTimeSinceStart(currentTimeMillis);

	}
}
