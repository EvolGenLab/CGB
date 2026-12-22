package egps.bosscode;

/**
 * Only keep the information for one site.
 */
public class Individual {
	public char[] VUs;
	public char[] VLs;
	public char[] ancestors; // VV, optimal values
	public ParsimonyMutationConditionalOnFatherStatus parsimonyMutations = new ParsimonyMutationConditionalOnFatherStatus();
}
