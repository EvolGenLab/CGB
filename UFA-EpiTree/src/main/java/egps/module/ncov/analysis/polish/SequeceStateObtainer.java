package egps.module.ncov.analysis.polish;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.InputMismatchException;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.LineIterator;

import egps.module.evoltree.mutation.MutationOperator;
import egps.module.ncov.analysis.datastrut.validate.OneLeafWithAllStates;
import egps.module.ncov.model.mutation.StateAfterMutationOperator;
import egps.module.parsimonytree.StateAfterMutation;
import egps.plugin.unified.NeededResource4SARSCov2;
import egps.readonlydata.BasicNeedDataObtainer;

/**
 * 从我们自定义的序列状态文件中获取叶子的最终状态。
 * 
 * @author yudalang
 *
 */
public class SequeceStateObtainer {

	private Map<Integer, StateAfterMutation> cacheOfStatesSameWithReferenceGenome = new HashMap<>(20000);
	private File finalLeafStatesFile;
	private String refGenome = new BasicNeedDataObtainer().getRefGenomeSequence();

	private Map<String, OneLeafWithAllStates> finalLeafStatesMap;

	/**
	 * 设置包含叶子节点状态的文件，该文件的格式为： 用tab键分割的tsv文件 第一列是序列名字
	 * 
	 * @param finalLeafStatesFile
	 */
	public void setFinalLeafStatesFile(File finalLeafStatesFile) {
		this.finalLeafStatesFile = finalLeafStatesFile;
	}

	/**
	 * 得到文件中相应序列对应的状态。包含的是目标的位置。
	 * 
	 * @param acces
	 * @param pos
	 * @return
	 * @throws IOException
	 */
	public Map<String, List<StateAfterMutation>> getSequenceStatesInSpecificPositions(List<String> acces,
			List<Integer> pos) throws IOException {

		if (finalLeafStatesFile == null) {
			throw new IllegalArgumentException("Sorry, please input the leaf states files.");
		}

		Map<String, OneLeafWithAllStates> finalLeafStatesMapOfInterest = getFinalLeafStatesMapOfInterest(
				finalLeafStatesFile, acces, false);
		return extractedTargetSequenceStatesOfInterest(pos, finalLeafStatesMapOfInterest);
	}

	/**
	 * 得到文件中相应序列对应的状态。包含的是目标的位置。
	 * 
	 * @param acces
	 * @param pos
	 * @return
	 * @throws IOException
	 */
	public Map<String, List<StateAfterMutation>> getSequenceStatesInSpecificPositionsWithWholeCache(List<String> acces,
			List<Integer> pos) throws IOException {

		if (finalLeafStatesFile == null) {
			throw new IllegalArgumentException("Sorry, please input the leaf states files.");
		}

		Map<String, OneLeafWithAllStates> finalLeafStatesMapOfInterest = getFinalLeafStatesMap();
		Map<String, OneLeafWithAllStates> ret = new HashMap<>();
		for (String accessionNumber : acces) {
			OneLeafWithAllStates oneLeafWithAllStates = finalLeafStatesMapOfInterest.get(accessionNumber);
			if (oneLeafWithAllStates == null) {
				throw new InputMismatchException("Sorry, can not find the target sequence states: " + accessionNumber);
			}
			ret.put(accessionNumber, oneLeafWithAllStates);
		}

		return extractedTargetSequenceStatesOfInterest(pos, ret);
	}

	public Map<String, List<StateAfterMutation>> extractedTargetSequenceStatesOfInterest(List<Integer> pos,
			Map<String, OneLeafWithAllStates> finalLeafStatesMapOfInterest) {
		Map<String, List<StateAfterMutation>> ret = new HashMap<>();

		for (Entry<String, OneLeafWithAllStates> entry : finalLeafStatesMapOfInterest.entrySet()) {
			HashSet<Integer> hashSet = new HashSet<>(pos);
			List<StateAfterMutation> states = new ArrayList<>();

			List<StateAfterMutation> allStates = entry.getValue().getAllStates();

			for (StateAfterMutation state : allStates) {
				if (hashSet.remove(state.getPosition())) {
					states.add(state);
				}
			}

			for (Integer integer : hashSet) {
				states.add(getStateSameAsReferenceGenome(integer));
			}

			Collections.sort(states);
			ret.put(entry.getKey(), states);

		}

		return ret;
	}

	/**
	 * 得到参考基因组的状态
	 * 
	 * @param position
	 * @return
	 */
	public StateAfterMutation getStateSameAsReferenceGenome(int position) {

		StateAfterMutation stateAfterMutation = cacheOfStatesSameWithReferenceGenome.get(position);
		if (stateAfterMutation == null) {

			stateAfterMutation = new StateAfterMutation(refGenome.charAt(position - 1), position);
			cacheOfStatesSameWithReferenceGenome.put(position, stateAfterMutation);
		}
		return stateAfterMutation;
	}

	/**
	 * 得到文件中相应序列对应的状态。
	 * 
	 * @param leafStatesFile
	 * @param seqsOfInterest
	 * @return
	 * @throws IOException
	 */
	private Map<String, OneLeafWithAllStates> getFinalLeafStatesMapOfInterest(File leafStatesFile,
			List<String> seqsOfInterest, boolean getAll) throws IOException {

		Set<String> leafNames = new HashSet<>(seqsOfInterest);
		Map<String, OneLeafWithAllStates> finalLeafStatesMap = new HashMap<>(1200000);

		LineIterator lineIterator = FileUtils.lineIterator(leafStatesFile);

		Logger log = Logger.getGlobal();
		while (lineIterator.hasNext()) {
			String next = lineIterator.nextLine();
			if (next.startsWith("#")) {
				continue;
			}

			String[] split1 = next.split("\t");
			String accNumber = split1[0];

			if (getAll || leafNames.remove(accNumber)) {
				String stateString = split1[1];
				OneLeafWithAllStates oneLeafWithAllStates = new OneLeafWithAllStates();
				oneLeafWithAllStates.setCountableFromOneBase(Integer.parseInt(split1[2]));
				oneLeafWithAllStates.setCountableToOneBase(Integer.parseInt(split1[3]));
				oneLeafWithAllStates.setAccessionNumber(accNumber);
				List<StateAfterMutation> realStates = new ArrayList<>();

				if (!stateString.isEmpty()) {
					String[] splits = stateString.split(",");
					for (String str : splits) {
						StateAfterMutation state = StateAfterMutationOperator.parseState(str);
						realStates.add(state);
					}
				}

				List<StateAfterMutation> memorySaveStates = MutationOperator
						.useStateAfterMutationFactoryClone(realStates);
				realStates = null;
				oneLeafWithAllStates.setAllStates(memorySaveStates);

				finalLeafStatesMap.put(accNumber, oneLeafWithAllStates);

//				log.log(Level.FINEST, "remain size is {0}", leafNames.size());
				
				if (!getAll && leafNames.isEmpty()) {
					break;
				}
			}
		}
		lineIterator.close();

		return finalLeafStatesMap;
	}

	public Map<String, OneLeafWithAllStates> getFinalLeafStatesMapOfInterestWithReference(File leafStatesFile,
			List<String> seqsOfInterest) throws IOException {

		Map<String, OneLeafWithAllStates> finalLeafStatesMap = getFinalLeafStatesMapOfInterest(leafStatesFile,
				seqsOfInterest, false);

		OneLeafWithAllStates oneLeafWithAllStates = new OneLeafWithAllStates();
		oneLeafWithAllStates.setAccessionNumber(NeededResource4SARSCov2.REFERENCE_GENOME_ID);
		oneLeafWithAllStates.setCountableFromOneBase(NeededResource4SARSCov2.analysisStartPos);
		oneLeafWithAllStates.setCountableToOneBase(NeededResource4SARSCov2.analysisEndPos);
		oneLeafWithAllStates.setAllStates(new LinkedList<>());
		finalLeafStatesMap.put(NeededResource4SARSCov2.REFERENCE_GENOME_ID, oneLeafWithAllStates);

		return finalLeafStatesMap;
	}

	/**
	 * 全部叶子的状态都是装进Map再返回。
	 * 
	 * @param file
	 * @return
	 * @throws IOException
	 */
	public Map<String, OneLeafWithAllStates> getFinalLeafStatesMap() throws IOException {

		if (finalLeafStatesMap == null) {
			finalLeafStatesMap = getFinalLeafStatesMapOfInterest(finalLeafStatesFile, Collections.emptyList(), true);

			OneLeafWithAllStates oneLeafWithAllStates = new OneLeafWithAllStates();
			oneLeafWithAllStates.setAccessionNumber(NeededResource4SARSCov2.REFERENCE_GENOME_ID);
			oneLeafWithAllStates.setCountableFromOneBase(NeededResource4SARSCov2.analysisStartPos);
			oneLeafWithAllStates.setCountableToOneBase(NeededResource4SARSCov2.analysisEndPos);
			oneLeafWithAllStates.setAllStates(new LinkedList<>());
			finalLeafStatesMap.put(NeededResource4SARSCov2.REFERENCE_GENOME_ID, oneLeafWithAllStates);

		}
		return finalLeafStatesMap;
	}

	public static void main(String[] args) throws IOException {
		long currentTimeMillis = System.currentTimeMillis();

		SequeceStateObtainer sequeceStateObtainer = new SequeceStateObtainer();
		File finalLeafStatesFile = new File(
				"/Users/yudalang/hugeDataRepo/sarsCov2fastaData/indexData/20220711/allLeafStates_20220711_adj1.txt");
		sequeceStateObtainer.setFinalLeafStatesFile(finalLeafStatesFile);

		Map<String, OneLeafWithAllStates> finalLeafStatesMap2 = sequeceStateObtainer.getFinalLeafStatesMap();

		System.out.println(finalLeafStatesMap2.get("fefef"));

		System.out.println("Take ms of\t" + (System.currentTimeMillis() - currentTimeMillis));
	}
}
