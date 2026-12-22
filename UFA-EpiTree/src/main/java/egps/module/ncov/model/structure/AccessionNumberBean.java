package egps.module.ncov.model.structure;

public class AccessionNumberBean implements Comparable<AccessionNumberBean>{
	
	Integer index;
	
	String accessionNumber;
	
	String isolateName;

	@Override
	public int compareTo(AccessionNumberBean o) {
		return this.index.compareTo(o.index);
	}
	

}
