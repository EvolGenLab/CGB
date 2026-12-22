package egps.module.ncov.analysis.datastrut;

import java.util.Objects;

/** 
 *  
 * @title TypeState
 * @createdDate 2020-10-17 15:49
 * @lastModifiedDate 2020-10-17 15:49
 * @author "yudalang"
 * @since 1.7
 *   
 */
public class NuclAndAAState4OnePosition {
	/**存放核苷酸状态，使用了String,因为可能有Insertion. Insertion is a string!*/
	String nucl;
	/**存放氨基酸状态， amino acid*/
	String aa;
	
	
	@Override
	public String toString() {
		return "Nucl is: "+nucl +"; AA is: "+String.valueOf(aa);
	}
	/**
	 * @return the {@link #nucl}
	 */
	public String getNucl() {
		return nucl;
	}
	/**
	 * @param nucl the {@link #nucl} to set
	 */
	public void setNucl(String nucl) {
		this.nucl = nucl;
	}
	

	/**
	 * @return the {@link #aa}
	 */
	public String getAa() {
		return aa;
	}
	/**
	 * @param aa the {@link #aa} to set
	 */
	public void setAa(String aa) {
		this.aa = aa;
	}
	@Override
	public int hashCode() {
		return Objects.hash(aa, nucl);
	}
	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof NuclAndAAState4OnePosition)) {
			return false;
		}
		NuclAndAAState4OnePosition other = (NuclAndAAState4OnePosition) obj;
		return Objects.equals(aa, other.aa) && Objects.equals(nucl, other.nucl);
	}
	
	
	
}
