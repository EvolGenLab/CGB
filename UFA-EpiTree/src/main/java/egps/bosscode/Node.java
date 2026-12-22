package egps.bosscode;

import java.util.Date;

import egps.module.ncov.model.ncov19.VirusStrain;

/** The interface define methods for type Node supports.
 *
 * Node in a Tree(or a graphics) has the following properties. (1) A Node may have
 * zero to many children Nodes (2) A Node may have zero to many parent Nodes
 * (3) Node can have branch associated with it.
 */

public interface Node{
	
	public String getInsertionAllele();
	public void setInsertionAllele(String allele, boolean ambiguousInsertion);
	public boolean isAmbiguousInsertion();
	
	public int getNumOfMuts();
	public void setNumOfMuts(int muts);
	
	public char getNucleotideStatus();
    public void setNucleotideStatus(char nucleotideStatus);
	
	public void setLeftBoundOfEstDayIndex(int dayIndex);
	public void setRightBoundOfEstDayIndex(int dayIndex);
	
	public int getLeftBoundOfEstDayIndex();
	public int getRightBoundOfEstDayIndex();
	
	public TabulatedMaxLogLs getTabulatedMaxLogLs();
	public void              setTabulatedMaxLogLs(TabulatedMaxLogLs tabulatedMaxLogLs);
	
	public int getDayIndex();
	public void setDayIndex(int dayIndex);
	
	public Date getDate();
	public void setDate(Date date);
	
	public double getMaxLogL();
	public void setMaxLogL(double maxLogL);
	
	public void        setVirusStrain(VirusStrain obj);
    public VirusStrain getVirusStrain();
    /**
     *	Mark is an integer user can set, it is also designed
     *	as a temperary variable, and its value should not be
     *	expected to persist.
     */
    public void   setMark(int k);
    public int    getMark();
    
    /**
        dealing with multiple paraents
     */
    public int  getParentCount();
    public Node getParentAt(int k);
    public void addParent(Node a);
    public boolean removeParent(Node a);
    public Node removeParent(int k);
    public boolean setParentAt(int k, Node a);
    public int indexOfParent(Node a);
    public void removeAllParent();
    
    /**
        Covenience methods
     */
    public void setParent(Node a);
    public Node getParent();
    public Branch getBranch();
    
    /**
        methods for dealing with child
     */
    public int  getChildCount();
    public Node getChildAt(int k);
    public Node removeChild(int k);
    public boolean removeChild(Node a);
    public int indexOfChild(Node a);
    public boolean setChildAt(int k,Node a);
    public void addChild(Node a);
    public void removeAllChild();
    
    
    public void setName(String name);
    public String getName();
    public int getNameID();
    public void setNameID(int ID);
    
    /**
        methods for dealing with branchs
     */
    public Branch getBranch(int k);
    public int    getSize();
    public void   setSize(int k);
    public int[] getSizes();        // For structured populations
    public void setSizes(int[] ks); // For structured populations
    
    /**
     *	Return the content
     */
    public void setContent(Object obj);
    public Object getContent();
    public int  getEventNumber();
    
    public void clear();
    public Node getClone();
}