package egps.bosscode;

public enum MutationType {

	TRANSVERTION,
	TRANSITION,
	
	SYSNONYMOUS,
	NON_SYSNONYMOUS,
	
	NONSENSE, // an amino acid to *
	   SENSE, // * to an amino acid (self defined)
	
	INSERTION, 
	DELETION;
}
