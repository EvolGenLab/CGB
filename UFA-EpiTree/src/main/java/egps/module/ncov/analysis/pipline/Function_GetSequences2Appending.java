package egps.module.ncov.analysis.pipline;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;

import egps.module.evoltree.EvolNodeUtil;
import egps.module.ncov.model.structure.IOEncapsulator;
import egps.module.ncov.model.structure.NCov19Data;
import egps.module.ncov.model.structure.Node4BasicNCov19;
import egps.module.ncov.util.tree.OutgroupOperator;

public class Function_GetSequences2Appending {

	/**
	 * 得到第一组叶子除去第二组叶子之后的序列号。
	 * 
	 * @param args
	 * @throws Exception
	 */
	public static void main(String[] args) throws Exception {

		if (args.length < 4) {
			System.err.println(
					"Usage: java -jar needed.jar egps.module.ncov.analysis.pipline.Function_GetSequences2Appending main1 acc1 main2 acc2");
			return;
		}

		NCov19Data leaves1 = IOEncapsulator.parseSarscovFromDataFile(new File(args[0]), new File(args[1]));

		Node4BasicNCov19 root1 = OutgroupOperator.removeOutgroupBranchIfNeeded(leaves1.getRootNode());

		NCov19Data leaves2 = IOEncapsulator.parseSarscovFromDataFile(new File(args[2]), new File(args[3]));

		Node4BasicNCov19 root2 = OutgroupOperator.removeOutgroupBranchIfNeeded(leaves2.getRootNode());

		List<Node4BasicNCov19> leafNodes1 = EvolNodeUtil.getLeaves(root1);
		List<Node4BasicNCov19> leafNodes2 = EvolNodeUtil.getLeaves(root2);

		Map<String, LocalDate> accession2localDateMap = new HashMap<>(1000000);
		Set<String> leafNames1 = new HashSet<>(1000000);
		for (Node4BasicNCov19 node : leafNodes1) {
			leafNames1.add(node.getAccessionNumber());
			accession2localDateMap.put(node.getAccessionNumber(), node.getLocalDate());
		}
		Set<String> leafNames2 = new HashSet<>(1000000);
		for (Node4BasicNCov19 node : leafNodes2) {
			leafNames2.add(node.getAccessionNumber());
		}

		boolean removeAll = leafNames1.removeAll(leafNames2);

		FileUtils.writeLines(new File("app1.txt"), leafNames1);

//		reExportLeaves(accession2localDateMap, leafNames1);

	}

	/**
	 * 
	 * @MethodName: exportInforFile
	 * @Description: 生成本次添加的序列的infor文件
	 * @author zjw
	 * @param accession2virusStrainMap
	 * @param leafNames
	 * @throws IOException void
	 * @date 2025-04-27 10:33:53
	 */
	public static void exportInforFile(Map<String, String> accession2virusStrainMap, Set<String> leafNames)
			throws IOException {

		List<String> outStrings = new LinkedList<>();
		for (String s : leafNames) {
			Objects.requireNonNull(accession2virusStrainMap.containsKey(s));
			outStrings.add(accession2virusStrainMap.get(s));
		}

		FileUtils.writeLines(new File("inforFile4currentAppend.txt"), outStrings);
		outStrings.clear();		
	}

	public static void reExportLeaves(Map<String, LocalDate> accession2localDateMap, Set<String> leafNames1,
			boolean withDate) throws IOException {

		List<Pair<String, LocalDate>> listOfPairs2retains = new ArrayList<>(leafNames1.size());
		for (String string : leafNames1) {

			Objects.requireNonNull(string);
			LocalDate localDate = accession2localDateMap.get(string);
			Objects.requireNonNull(localDate);
			Pair<String, LocalDate> of = Pair.of(string, localDate);
			listOfPairs2retains.add(of);
		}

		listOfPairs2retains.sort(new Comparator<Pair<String, LocalDate>>() {
			@Override
			public int compare(Pair<String, LocalDate> o1, Pair<String, LocalDate> o2) {
				return o1.getRight().compareTo(o2.getRight());
			}
		});

		List<String> outStrings = new LinkedList<>();

//		int numberOfRecords = 0;
//		int numOfOutputFile = 1;

		for (Pair<String, LocalDate> pair : listOfPairs2retains) {

			if (withDate) {
				outStrings.add(pair.getLeft() + "\t" + pair.getRight());
			} else {
				outStrings.add(pair.getLeft());
			}

//			numberOfRecords++;

//			if (numberOfRecords % 100000 == 0) {
//				FileUtils.writeLines(new File("need2app/appending_" + numOfOutputFile + ".txt"), outStrings);
//				outStrings.clear();
//				numOfOutputFile++;
//			}
		}

		// 最后一次不要忘了
		FileUtils.writeLines(new File("need2app/appending_all.txt"), outStrings);
		outStrings.clear();
	}

}
