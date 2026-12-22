package egps.module.ncov.analysis.datastrut;

import java.util.List;

/** 
 * 存储突变的信息，这个突变的信息可能会改变氨基酸。
 * 
 * 这里代表的是一条CDS上的变化。 因为一个位置的突变例如 A8T，可能会改变两个CDS
 *  
 * @title ThreeItem
 * @createdDate 2020-10-18 19:16
 * @lastModifiedDate 2020-10-18 19:16
 * @author "yudalang"
 * @since 1.7
 *   
 */
public class MutItem {
	
	/**
	 * 氨基酸在CDS上的位置
	 */
	Integer aaPosInCDS;

	/**
	 * 突变信息
	 */
	String geneName;
	/**
	 * 突变信息
	 */
	NuclAndAAState4OnePosition ancestralState;
	/**
	 * 突变信息
	 */
	List<NuclAndAAState4OnePosition> derivedStates;
	
	
	
	/**
	 * @return the {@link #geneName}
	 */
	public String getGeneName() {
		return geneName;
	}
	/**
	 * @param geneName the {@link #geneName} to set
	 */
	public void setGeneName(String geneName) {
		this.geneName = geneName;
	}
	/**
	 * @return the {@link #ancestralState}
	 */
	public NuclAndAAState4OnePosition getAncestralState() {
		return ancestralState;
	}
	/**
	 * @param ancestralState the {@link #ancestralState} to set
	 */
	public void setAncestralState(NuclAndAAState4OnePosition ancestralState) {
		this.ancestralState = ancestralState;
	}
	/**
	 * @return the {@link #derivedStates}
	 */
	public List<NuclAndAAState4OnePosition> getDerivedStates() {
		return derivedStates;
	}
	/**
	 * @param derivedStates the {@link #derivedStates} to set
	 */
	public void setDerivedStates(List<NuclAndAAState4OnePosition> derivedStates) {
		this.derivedStates = derivedStates;
	}
	/**
	 * @return the {@link #aaPosInCDS}
	 */
	public Integer getAaPosInCDS() {
		return aaPosInCDS;
	}
	/**
	 * @param aaPosInCDS the {@link #aaPosInCDS} to set
	 */
	public void setAaPosInCDS(Integer aaPosInCDS) {
		this.aaPosInCDS = aaPosInCDS;
	}
	
	
	
}
