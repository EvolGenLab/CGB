package egps.bosscode;

import java.util.Date;

import egps.module.ncov.model.ncov19.VirusStrain;

/**
 * Nodes are  building blocks for trees, which can be either
 * species tree or coalescent tree.  A tree alwasy have
 * a root, regardless how the tree is drawn. The essential properties
 * of a node in a tree are (1) its parent (2) its child (3) its Node
 * length (the length of the Node leading to the parent).
 *
 * For coalescent tree, it is important to know at what states of the
 * coalescent the node's Node start and end.
 */
public class DefaultNode implements Node, Cloneable,java.io.Serializable  {
    private Node child[];
    private Node parent[];
    
    private int nextChild=0, nextParent=0;
    private String name;
    private Branch[] branch;
    private int size;
    private int[] sizes; // For structured populations
    
    private int numOfMuts = 0;
    
    private int eventNumber;
    private static int nextID;
    private final int ID;
    private int  mark=0;
    protected int nameID; // EPI_ISL_606348	..... 3: The last value is the name ID
    
    protected char nucleotideStatus = 0;
    
    protected String insertionAllele = null;
    protected boolean ambiguousInsertion = false;
    
    private VirusStrain virusStrain;
    private Date date;
    private int dayIndex = -1;
    
    private double maxLogL;
    
    private int  leftBoundOfDayIndex = -1;
    private int rightBoundOfDayIndex = -1;
    
    private TabulatedMaxLogLs tabulatedMaxLogLs = new TabulatedMaxLogLs();

	private Object content;
    
    /**
     *   Defaultconstructor
     */
    public DefaultNode()  {
        // most Nodes have two children and one parent
        child = new Node[2];
        parent= new Node[1];
        branch= new Branch[1];
        branch[0] = new DefaultBranch();
        ID = nextID++;
        nameID = -1;
    }
    
    
    
    public char getNucleotideStatus() {
    	return nucleotideStatus;
    }
    
    public void setNucleotideStatus(char nucleotideStatus) {
    	this.nucleotideStatus = nucleotideStatus;
    }
    
    public Date getDate() {
		return date;
	}

	public void setDate(Date date) {
		this.date = date;
	}
    
    /**
     *	 shadow clone a node
     */
    public Node getClone()  {
        DefaultNode newNode = new DefaultNode();
        
        newNode.getBranch().setLength( getBranch().getLength() );
        
        newNode.getBranch().setName( getBranch().getName() );
        newNode.getBranch().setSize( getBranch().getSize() );
        newNode.getBranch().setWeight( getBranch().getWeight() );
        newNode.getBranch().setUserObject( getBranch().getUserObject() );
        
        newNode.setContent( getContent() );
        newNode.setEventNumber( getEventNumber() );
        newNode.setMark( getMark() );
        newNode.setName( getName() );
        newNode.setNameID( getNameID() );
        newNode.setSize( getSize() );
        newNode.setSizes( getSizes() );
        newNode.setVirusStrain( getVirusStrain());
        
        return newNode;
    }
    
    public DefaultNode(String name)  {
        this();
        setName(name);
    }
    
    /**
     *   Add a child to the end of children list.
     */
    public void addChild(Node a)  {
            if( nextChild == child.length) child=growNodeArray(child);
            child[nextChild++]=a;
            a.addParent(this);
    }
    
    /**
     *	    set the ith child to be a. Adding child
     *	    always result in proper link between parent and child, i.e.
     *      both links from parent (this) to child and from child to
     *	    parent are installed.
     */
    public boolean setChildAt(int k, Node a)  { 
        if(k == nextChild )  {
            addChild(a);
            return true;
        }
        
        if(indexOf(child,a) >= 0) return false;
        
        Node b= child[k];
        child[k] = a;
        b.removeParent(this); // the Node being replaced has no this parent
        a.addParent(this);
        return true;
    }
    
    /**
     *	    return the number of children
     */
    public int getChildCount()  {
        return nextChild;
    }
    
   /*
    *	    remove a child
    */
    public boolean removeChild(Node a)  {
        if( remove(child, a))  {
            nextChild--;
            a.removeParent(this);
            return true;
        }
        
        return false;
    }
    
    /**
     *	Remove k-th child
     *
     * Remove break both down-link and up-link from this Node to the one
     * being removed.
     */
    public Node removeChild(int k)  {
        int n = getChildCount();
        if( k< 0 || k >= n ) return null;
        
        Node a = child[k];
        for(int i=k; i<n-1; i++) child[i]=child[i+1];
        child[n-1] = null;
        nextChild--;
        
        a.removeParent(this);
        return a;
    }
    
    /**
     *	 Remove all childrens
     */
    public void removeAllChild()  {
        for(int i=nextChild-1; i>=0; i--)  {
            if( child[i] != null )  {
                child[i].removeParent(this);
                child[i]=null;
            }
        }
        
        nextChild=0;
    }
    
    /**
     *	    get the index of  a node
     */
    public int indexOfChild(Node a)  {
        return indexOf(child, a);
    }
    
    /**
     *	get child at index k
     */
    public Node getChildAt(int k)  {
        return child[k];
    }
    
    public int getParentCount()  {
        return nextParent;
    }
    
    public int indexOfParent(Node a)  {
        return indexOf(parent, a);
    }
    
    /**
     *	set the parent of this Node. It is importnat to note
     *	that this method ONLY establish the up-link, ie, from this
     *	Node to parent, but down-link is not established, i.e.
     *	this Node may not be the child of its parent.
     *       Therefore, this method is intended to be used
     *	internally.
     *
     */
    public void removeAllParent()  {
        for(int i=nextParent-1; i>=0;i--)  {
            Node a=parent[i];
            parent[i]=null;
            nextParent--;
            a.removeChild(this);
        }
    }
    
    public void addParent(Node a)  {
            if( nextParent == parent.length)  {
                parent=growNodeArray(parent);
                Branch[] tmp= branch;
                branch = new DefaultBranch[parent.length];
                System.arraycopy(tmp, 0, branch, 0, tmp.length);
                branch[parent.length-1]=new DefaultBranch();
            }
            
            parent[nextParent++]=a;
    }
    
    public void setParent(Node a)  {
        setParentAt(0, a);
    }
    
    public Node getParent()  {
        return parent[0];
    }
    
    /**
set parent will not try to make the current Node as
child of the parent, which should be initiated from
add or setchild.
     */
    public boolean setParentAt(int k, Node a)  {
        if(k < nextParent )  {
            if( indexOf( parent, a) >= 0) return false; // do not allow duplicate parent
            Node b= parent[k];
            b.removeChild(this); // the Node being replaced has
            parent[k]= a;
        }
        
        else  {
            addParent(a);
        }
        
        return true;
    }
    
    public boolean removeParent(Node a)  {
        if( remove(parent, a) )  {
            nextParent--;
            return a.removeChild(this);
        }
        
        return false;
    }
    
    public Node removeParent(int k)  {
        if( k < 0 || k >= getParentCount() ) return null;
        Node a=remove(parent, k);
        if( a!=null)  {
            nextParent--;
            a.removeChild(this);
        }
        
        return a;
    }
    
    /**
     *	    return the parent
     */
    public Node getParentAt(int k)  {
        return parent[k];
    }
    
    /**
     *	    set the node's name
     */
    public void setName(String name)  {
        this.name = name;
    }
    
    /**
     *	    get the node's name
     */
    public String getName()  {
        return name;
    }
    
    public String toString()  {
    	return "";
    }
    
    public void clear()  {
        removeAllChild();
        removeAllParent();
        setName(null);
        setVirusStrain(null);
        setMark(0);
        setEventNumber(0);
    }
    
    public void fastClear()  {
        for(int i=getChildCount(); i-->0;) child[i]=null;
        for(int i=getParentCount(); i-->0;) parent[i]=null;
        nextChild=0;
        nextParent=0;
        setEventNumber(0);
        setName(null);
        setSize(0);
        //setUserObject(null);
        //setMark(0);
        
    }
    
    public void setVirusStrain( VirusStrain ob)  {
    	virusStrain = ob;
    }
    
    public VirusStrain getVirusStrain()  {
        return virusStrain;
    }
    
    public void setContent( Object obj)  {
        content = obj;
    }
    
    public Object  getContent()  {
        return content;
    }
    
    // these two methods should be  used in replace of start and end
    
    public void setEventNumber(int number)  {
        eventNumber=number;
    }
    
    public int  getEventNumber()  {
        return eventNumber;
    }
    
    public int getID()  {
        return ID;
    }
    
    
    public void setMark(int mark)  {
        this.mark=mark;
    }
    
    public int  getMark()  {
        return mark;
    }
    
    /**
     *	return true if it is an ancestral Node of given Node a
     */
    public boolean isAncestorOf(Node a)  {
        if( a == null) return false;
        if( a == this) return true;
        
        while( a.getParentCount() > 0)  {
            if( a.getParentAt(0) == this) return true;
            a = a.getParentAt(0);
        }
        
        return false;
    }
    
    public Branch getBranch(int k)  {
        return branch[k];
    }
    
    public Branch getBranch()  {
        return branch[0];
    }
    
    public int getSize()  {
        return size;
    }
    
    public int[] getSizes()  {
        return sizes;
    }
    
    public void setSize(int k)  {
        size=k;
    }
    
    public void setSizes(int[] ks)  {
        sizes = ks;
    }
    
    /**
     *	grow a Node array by one
     */
    public static Node[] growNodeArray(Node[] a)  {
        Node[] tmp = a;
        a= new Node[a.length+1];
        System.arraycopy(tmp,0, a,0, tmp.length);
        return a;
    }
    
    /**
remove a node from a node array
     */
    public static boolean remove(Node[] a, Node b)  {
        if( b == null ) return false;
        for(int i=0; i<a.length; i++)  {
            if( a[i]==b)  {
                for(int k=i; k<a.length-1; k++) a[k]=a[k+1];
                a[a.length-1]=null;
                return true;
            }
        }
        
        return false;
    }
    
    /**
remove kth node
     */
    public static Node remove(Node[] a, int k)  {
        if( k <0 || k >= a.length || a[k]==null) return null;
        Node b=a[k];
        for(int i=k; i<a.length-1; i++) a[i]=a[i+1];
        a[a.length-1]=null;
        return b;
    }
    
    public static int indexOf(Node[] a, Node b)  {
        for(int i=a.length; i-->0;) if( a[i] == b) return i;
        return -1;
    }
    
    public int getNameID() {
        return nameID;
    }
    
    public void setNameID(int ID) {
        this.nameID = ID;
    }

	@Override
	public TabulatedMaxLogLs getTabulatedMaxLogLs() {
		
		return tabulatedMaxLogLs;
	}

	@Override
	public void setTabulatedMaxLogLs(TabulatedMaxLogLs tabulatedMaxLogLs) {
		
		this.tabulatedMaxLogLs = tabulatedMaxLogLs;
	}

	@Override
	public int getDayIndex() {
		return dayIndex;
	}

	@Override
	public void setDayIndex(int dayIndex) {
		this.dayIndex = dayIndex;
	}

	@Override
	public void setLeftBoundOfEstDayIndex(int dayIndex) {
		this.leftBoundOfDayIndex = dayIndex;
	}

	@Override
	public void setRightBoundOfEstDayIndex(int dayIndex) {
		this.rightBoundOfDayIndex = dayIndex;
	}

	@Override
	public int getLeftBoundOfEstDayIndex() {
		return leftBoundOfDayIndex;
	}

	@Override
	public int getRightBoundOfEstDayIndex() {
		return rightBoundOfDayIndex;
	}

	@Override
	public double getMaxLogL() {
		return maxLogL;
	}

	@Override
	public void setMaxLogL(double maxLogL) {
		this.maxLogL = maxLogL;
	}

	@Override
	public int getNumOfMuts() {
		return numOfMuts;
	}

	@Override
	public void setNumOfMuts(int muts) {
		this.numOfMuts = muts;
	}
	
	@Override
	public String getInsertionAllele() {
		return insertionAllele;
	}
	
	@Override
	public void setInsertionAllele(String allele, boolean ambiguousInsertion) {
		this.insertionAllele = allele;
		
		this.ambiguousInsertion = ambiguousInsertion;
	}
	
	@Override
	public boolean isAmbiguousInsertion() {
		return ambiguousInsertion;
	}
}

