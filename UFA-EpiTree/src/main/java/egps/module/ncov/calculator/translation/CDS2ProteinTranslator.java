package egps.module.ncov.calculator.translation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import egps.common.model.datatransfer.TwoTuple;
import egps.module.geneticcodes.GeneticCode;
import egps.module.geneticcodes.codeTables.TheBacterialPlantPlastidCode;
import egps.module.ncov.analysis.datastrut.MutItem;
import egps.module.ncov.analysis.datastrut.NuclAndAAState4OnePosition;
import egps.readonlydata.BasicNeedDataObtainer;

/**
 * 用于根据配置文件转换核酸序列于蛋白质序列。
 * 如何使用请查看单元测试。
 * 
 * @title CDS2proteinTrans
 * @createdDate 2020-10-17 16:12
 * @lastModifiedDate 2020-10-17 16:12
 * @author "yudalang"
 * @since 1.7
 * 
 */
public class CDS2ProteinTranslator {

	private final BasicNeedDataObtainer basicNeedDataObtainer = new BasicNeedDataObtainer();
	//存放CDS区域的信息
	private final List<CDSRecord> cdsRecords = basicNeedDataObtainer.getCDSRecords();
	// 获取密码子表
	private final GeneticCode geneticCode = new TheBacterialPlantPlastidCode();
	private final Map<Float, String> getAnster = basicNeedDataObtainer.getAncestorStates();

	
	public CDS2ProteinTranslator() {
		
	}
	
	
	public Map<Float, String> getGetAnster() {
		return getAnster;
	}


	/**
	 * <pre>
	 * 传入一个位置和突变后的状态列表，获取突变前后的氨基酸和核苷酸状态的相关信息。
	 *  返回一个ResultOfAminoAcidChange对象，包括：基因名，突变前的状态（氨基酸和核苷酸），突变后的状态（氨基酸和核苷酸）
	 *  
	 *  这里代表的是一条CDS上的变化。 因为一个位置的突变例如 A8T，可能会改变两个CDS
	 *  所以要
	 *  
	 *  </pre>
	 *  
	 * 注意： 这里的 突变前的氨基酸有可能和突变后的一样。
	 * 
	 * @title getAminoAcidChange
	 * @createdDate 
	 * @lastModifiedDate 2020-10-19 11:32
	 * @author 
	 * @since 1.7
	 *   
	 * @param position
	 * @param mutations
	 * @return ResultOfAminoAcidChange
	 */
	public ResultOfAminoAcidChange getAminoAcidChange(int position, List<String> mutations) {

		//存放相关结果信息的一个列表，因为一个位置可能对应多个CDS，所以需要使用List
		List<MutItem> resultOfAminoAcidChange = new ArrayList<>();
		//isProCode用于判断该位置是否位于编码区
		Boolean isProCode = Boolean.valueOf(false);

		//判断每个CDS，看包不包括该position
		for (CDSRecord cdsRecord : cdsRecords) {
			List<TwoTuple<Integer, Integer>> regionsOfCDS = cdsRecord.getRegionOfCDS();
			for (TwoTuple<Integer, Integer> region : regionsOfCDS) {
				if (position >= region.first && position <= region.second) {//该position在该CDS区域内
					isProCode = Boolean.valueOf(true);
					//计算获得resultOfAminoAcidChange
					dealWithProtein(cdsRecord.getName(), position, region.first, region.second, mutations,
							resultOfAminoAcidChange);
				}
			}

		}
		//如果该位置不在任何一个CDS区域
		if (!isProCode) {
			NuclAndAAState4OnePosition typeState = new NuclAndAAState4OnePosition();
			//因为不在CDS，所以只需要设置核苷酸状态，不需要设置氨基酸状态
			typeState.setNucl(getAnster.get(new Float(position)));
			List<NuclAndAAState4OnePosition> derived = new ArrayList<NuclAndAAState4OnePosition>();
			for (String dd : mutations) {
				NuclAndAAState4OnePosition tt = new NuclAndAAState4OnePosition();
				tt.setNucl(dd);
				derived.add(tt);
			}
			
			MutItem mutItem = new MutItem();
			mutItem.setAncestralState(typeState);
			mutItem.setDerivedStates(derived);
			resultOfAminoAcidChange.add(mutItem);
		}

		ResultOfAminoAcidChange ret = new ResultOfAminoAcidChange();
		ret.isProteinCode = isProCode;
		ret.listOfAncestorAndCurrentNeclAA = resultOfAminoAcidChange;
		return ret;

	}

	/**
	 * 注意： 一个gene有对应多个cds的区间。例如orf1ab的一个shift的区域。 所以这个方法，有可能要进入两次。但是gene这个参数是一样的。
	 * 结果会存入传入的resultOfAminoAcidChange列表中。
	 * @title dealWithProtein
	 * @createdDate 2020-10-18 11:55
	 * @lastModifiedDate 2020-10-18 11:55
	 * @author "yudalang"
	 * @since 1.7
	 * 
	 * @param gene
	 * @param position
	 * @param cdsStart
	 * @param cdsEnd
	 * @param mutations
	 * @param resultOfAminoAcidChange
	 * @return void
	 */
	private void dealWithProtein(String gene, int position, int cdsStart, int cdsEnd, List<String> mutations,
			List<MutItem> resultOfAminoAcidChange) {
		NuclAndAAState4OnePosition ancestor = new NuclAndAAState4OnePosition();
		ancestor.setNucl(getAnster.get(new Float(position)));
		List<NuclAndAAState4OnePosition> direviedStates = new ArrayList<>();

		char[] oldCodon = new char[3];
		List<char[]> newCodons = new ArrayList<>();
		
		int index = (position - cdsStart) % 3;
		if (index == 0) {
			// 整除了，是密码子的第一位
			oldCodon[0] = getAnster.get(new Float(position)).charAt(0);
			oldCodon[1] = getAnster.get(new Float(position + 1)).charAt(0);
			oldCodon[2] = getAnster.get(new Float(position + 2)).charAt(0);

			for (String mm : mutations) {
				char[] newCodon = new char[3];
				newCodon[0] = mm.charAt(0);
				newCodon[1] = oldCodon[1];
				newCodon[2] = oldCodon[2];
				newCodons.add(newCodon);
			}
			
		} else if (index == 1) {
			// 是密码子的第二位
			oldCodon[0] = getAnster.get(new Float(position - 1)).charAt(0);
			oldCodon[1] = getAnster.get(new Float(position)).charAt(0);
			oldCodon[2] = getAnster.get(new Float(position + 1)).charAt(0);

			for (String mm : mutations) {
				char[] newCodon = new char[3];
				newCodon[0] = oldCodon[0];
				newCodon[1] = mm.charAt(0);
				newCodon[2] = oldCodon[2];
				newCodons.add(newCodon);
			}

		} else {// 是密码子的第三位
			oldCodon[0] = getAnster.get(new Float(position - 2)).charAt(0);
			oldCodon[1] = getAnster.get(new Float(position - 1)).charAt(0);
			oldCodon[2] = getAnster.get(new Float(position)).charAt(0);

			for (String mm : mutations) {
				char[] newCodon = new char[3];
				newCodon[0] = oldCodon[0];
				newCodon[1] = oldCodon[1];
				newCodon[2] = mm.charAt(0);
				newCodons.add(newCodon);
			}
		}

		// 获取突变前后的新旧密码子对应的氨基酸
		// 旧的一般都是正常的，就一定有值
		Character oldCharacter = geneticCode.getAminoAcid(oldCodon).get();
		int size = mutations.size();
		final String GAP_AA = "-";
		for (int i = 0; i < size; i++) {
			char[] cs = newCodons.get(i);
			Optional<Character> newCharacter = geneticCode.getAminoAcid(cs);
			
			NuclAndAAState4OnePosition oneDerivedState = new NuclAndAAState4OnePosition();
			oneDerivedState.setNucl(mutations.get(i));
			
			if (newCharacter.isPresent()) {
				oneDerivedState.setAa(String.valueOf(newCharacter.get()));
			}else {
				oneDerivedState.setAa(GAP_AA);
			}
			
			direviedStates.add(oneDerivedState);
		}
		ancestor.setAa(String.valueOf(oldCharacter));
		
		MutItem currMutItem = new MutItem();
		currMutItem.setGeneName(gene);
		currMutItem.setAncestralState(ancestor);
		currMutItem.setDerivedStates(direviedStates);
		
		for (MutItem t : resultOfAminoAcidChange) {
			if (t.getAncestralState().equals(currMutItem.getAncestralState())) {
				List<NuclAndAAState4OnePosition> these = t.getDerivedStates();
				List<NuclAndAAState4OnePosition> others = currMutItem.getDerivedStates();
				int size2 = these.size();
				boolean allEquals = true;
				for (int i = 0; i < size2; i++) {
					NuclAndAAState4OnePosition a = these.get(i);
					NuclAndAAState4OnePosition b = others.get(i);
					if (!a.equals(b)) {
						allEquals = false;
						break;
					}
				}
				
				if (allEquals) {
					return;
				}
				
			}
		}
		
		currMutItem.setAaPosInCDS(getCodonLocationInCDS(position, cdsStart));
		resultOfAminoAcidChange.add(currMutItem);
	}
	
	public int getCodonLocationInCDS(int posInGenome,int cdsStart) {
		int ret = (int) (posInGenome - cdsStart ) / 3;
		ret ++;
		return ret;
	}

}
