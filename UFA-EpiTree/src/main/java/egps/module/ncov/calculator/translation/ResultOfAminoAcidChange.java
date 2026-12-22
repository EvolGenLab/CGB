package egps.module.ncov.calculator.translation;

import java.util.List;

import egps.module.ncov.analysis.datastrut.MutItem;

/** 
 * 返回判定的结果
 *  
 * @title ResultOfAminoAcidChange
 * @createdDate 2020-10-18 11:41
 * @lastModifiedDate 2020-10-18 11:41
 * @author "yudalang"
 * @since 1.7
 *   
 */
public class ResultOfAminoAcidChange {
	
	public ResultOfAminoAcidChange() {
		
	}
	
	boolean isProteinCode;
	
	/**
	 * 三个连在一起的信息：基因名，之前的状态
	 * 这里代表的是一条CDS上的变化。 因为一个位置的突变例如 A8T，可能会改变两个CDS
	 */
	List<MutItem> listOfAncestorAndCurrentNeclAA;

	/**
	 * @return the {@link #isProteinCode}
	 */
	public boolean isProteinCode() {
		return isProteinCode;
	}

	/**
	 * @param isProteinCode the {@link #isProteinCode} to set
	 */
	public void setProteinCode(boolean isProteinCode) {
		this.isProteinCode = isProteinCode;
	}

	/**
	 * @return the {@link #listOfAncestorAndCurrentNeclAA}
	 */
	public List<MutItem> getListOfAncestorAndCurrentNeclAA() {
		return listOfAncestorAndCurrentNeclAA;
	}

	/**
	 * @param listOfAncestorAndCurrentNeclAA the {@link #listOfAncestorAndCurrentNeclAA} to set
	 */
	public void setListOfAncestorAndCurrentNeclAA(List<MutItem> listOfAncestorAndCurrentNeclAA) {
		this.listOfAncestorAndCurrentNeclAA = listOfAncestorAndCurrentNeclAA;
	}

}
