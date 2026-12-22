package egps.module.ncov.calculator.translation;

import java.util.List;

import egps.common.model.datatransfer.TwoTuple;

/** 
 * 记录一些cds的情况
 *  
 * @title CDSRecord
 * @createdDate 2020-10-18 10:11
 * @lastModifiedDate 2020-10-18 10:11
 * @author "yudalang"
 * @since 1.7
 *   
 */
public class CDSRecord {

	
	String name;
	
	List<TwoTuple<Integer, Integer>> regionOfCDS;

	/**
	 * @return the {@link #name}
	 */
	public String getName() {
		return name;
	}

	/**
	 * @param name the {@link #name} to set
	 */
	public void setName(String name) {
		this.name = name;
	}

	/**
	 * @return the {@link #regionOfCDS}
	 */
	public List<TwoTuple<Integer, Integer>> getRegionOfCDS() {
		return regionOfCDS;
	}

	/**
	 * @param regionOfCDS the {@link #regionOfCDS} to set
	 */
	public void setRegionOfCDS(List<TwoTuple<Integer, Integer>> regionOfCDS) {
		this.regionOfCDS = regionOfCDS;
	}
	
	
}
