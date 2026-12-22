package egps.module.ncov.analysis.treebuilder;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.commons.io.FileUtils;


public class TreeAppender4SarsCov2ByTracingSummary {

	final static String type1_1_1 = "type1.1.1";;

	final static String type1_1_2 = "type1.1.2";
	
	final static String type1_2_1 = "type1.2.1";
	final static String type1_2_2 = "type1.2.2";
	
	final static String type2_1_1 = "type2.1.1";
	final static String type2_1_2 = "type2.1.2";
	final static String type2_1_3 = "type2.1.3";

	final static String type2_2_1 = "type2.2.1";
	final static String type2_2_2 = "type2.2.2";
	final static String type2_2_3 = "type2.2.3";
	
	final static String type_special_appendByDirectSplit = "type_special_appendByDirectSplit";
	final static String type_special_cannotInferAmbiguousNucleotide = "type_special_descardByCannotInferNecleotide";
	final static String type_special_waitForMoreSimilarySequence = "type_special_waitForMoreSimilarySequence";
	final static String type_special_tooManyAmbiguousNucleotide = "type_special_tooManyAmbiguousNecleotide";
	final static String type_special_tooManyMutationsInOneBranch = "type_special_tooManyMutationsInOneBranch";
	final static String type_special_metaInformationNotFound = "type_special_metaInformationNotFound";
	final static String type_special_statesInformationNotFound = "type_special_statesInformationNotFound";
	final static String type_special_submissionDateIsBeforeCollectionDate = "type_special_submissionDateIsBeforeCollectionDate";
	final static String type_special_duplicatedSequenceAccordingToAccessionNumber = "type_special_duplicatedSequenceAccordingToAccessionNumber";
	final static String type_special_tooManyMutationsCompared2RefGenome = "type_special_tooManyMutationsCompared2RefGenome";
	final static String type_special_tooLongDeletion = "type_special_tooLongDeletion";
	final static String type_special_tooLongInsertion = "type_special_tooLongInsertion";
	
	Map<String, Integer> type2countMap = new HashMap<>();
	List<String> error2appendingNodeList = new ArrayList<>();
//	Map<String, List<String>> type2queriesMap4debug = new HashMap<>(10000);

	private boolean isOneSequenceDenovoAppending = true;

	/**
	 * 
	 * 
	 * @title record
	 * @createdDate 2021-01-12 10:21
	 * @lastModifiedDate 2021-01-12 10:21
	 * @author yudalang
	 * @since 1.7
	 * 
	 * @param typeNameString
	 * @param bestTracingResult
	 * @param isOneSequenceDenovoAppending
	 * @return boolean : is first time to add record.
	 */
	public void record(String typeNameString, RecordOfMinMismatchPair bestTracingResult, String query) {

		if (isOneSequenceDenovoAppending) {
			Integer integer = type2countMap.get(typeNameString);
			if (integer == null) {
				type2countMap.put(typeNameString, 1);
			} else {
				type2countMap.put(typeNameString, ++integer);
			}

			isOneSequenceDenovoAppending = false;

//			List<String> list = type2queriesMap4debug.get(typeNameString);
//			String typeInformation = query.concat( bestTracingResult.toString() );
//			if (list == null) {
//				List<String> aList = new ArrayList<>();
//				aList.add(typeInformation);
//				type2queriesMap4debug.put(typeNameString, aList);
//			} else {
//				list.add(typeInformation);
//			}
		}

	}

	//记录没有添加到树上的样本
	public void error2appendingRecord(String query) {
		if (isOneSequenceDenovoAppending) {
			error2appendingNodeList.add(query);
			isOneSequenceDenovoAppending = false;
		}
	}
	
	public void printInformation(boolean details) {

		int totalSize = 0;
		LinkedList<Entry<String, Integer>> linkedList = new LinkedList<>(type2countMap.entrySet());

		linkedList.sort(new Comparator<Entry<String, Integer>>() {
			@Override
			public int compare(Entry<String, Integer> o1, Entry<String, Integer> o2) {
				return o1.getKey().compareTo(o2.getKey());
			}
		});

		for (Entry<String, Integer> entry : linkedList) {
			System.out.println(entry);
			totalSize += entry.getValue();
		}
		System.out.println("Total append size is : " + totalSize);

//		//将没有添加到树上的样本输出到文件当中
//		try {
//			FileUtils.writeLines(new File("error2appendingNode.txt"), error2appendingNodeList);
//		} catch (IOException e) {
//			
//			e.printStackTrace();
//		}
		
		if (details) {
//			List<String> outputList = new LinkedList<>();
//			outputList.add("####Now we print the appending details:");
//			Set<Entry<String, List<String>>> entrySet = type2queriesMap4debug.entrySet();
//			for (Entry<String, List<String>> entry : entrySet) {
//				outputList.add("## " + entry.getKey());
//				for (String entry2 : entry.getValue()) {
//					outputList.add(entry2);
//				}
//			}
//			
//			try {
//				FileUtils.writeLines(new File("type_summary.txt"), outputList,true);
//			} catch (IOException e) {
//				e.printStackTrace();
//			}
		}

	}

	public void refreshAppendingProcedure() {
		isOneSequenceDenovoAppending = true;

	}

	public void addAnotherSummary(TreeAppender4SarsCov2ByTracingSummary another) {
		Map<String, Integer> type2countMap2 = another.type2countMap;

		for (Entry<String, Integer> entry : type2countMap2.entrySet()) {
			Integer integer = type2countMap.get(entry.getKey());

			if (integer == null) {
				type2countMap.put(entry.getKey(), entry.getValue());
			} else {
				int newValue = integer.intValue() + entry.getValue().intValue();
				type2countMap.put(entry.getKey(), new Integer(newValue));
			}
		}
//		Map<String, List<String>> type2queriesMap4debug2 = another.type2queriesMap4debug;
//		
//		for (Entry<String, List<String>> entry : type2queriesMap4debug2.entrySet()) {
//			List<String> otherValues = type2queriesMap4debug.get(entry.getKey());
//			
//			if (otherValues == null) {
//				type2queriesMap4debug.put(entry.getKey(), entry.getValue());
//			} else {
//				otherValues.addAll(entry.getValue());
//			}
//		}
	}

}
