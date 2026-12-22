package egps.bosscode;

/*
 * GenealogyAnalyzer.java
 *
 * Created on February 19, 2004, 1:47 PM
 */
import java.util.ArrayList;
import java.util.List;

/**
 * @author  haipeng
 */
public class GenealogyAnalyzer implements Cloneable {
    public int INITIAL_MAX_SAMPLE_SIZE = 100000;
    
    protected Node root;
    protected List<Node> branchs;
    protected List<Node> leafs;
    protected double[] branchLengths = new double[INITIAL_MAX_SAMPLE_SIZE];
    
    protected double[][] alleleFreq;
    public static final int INITIAL_SIZE = 0;
    
    /** Creates a new instance of GenealogyAnalyzer */
    public GenealogyAnalyzer() {
        branchs = new ArrayList<Node>(INITIAL_MAX_SAMPLE_SIZE * 2);
        leafs = new ArrayList<Node>(INITIAL_MAX_SAMPLE_SIZE);
    }
    
    public GenealogyAnalyzer(Node root) {
        this();
        setGenealogy(root);
    }
    
    protected double an(int n) {
        double result = 0;
        for (int i = 1; i < n; i ++) result += (double) 1.0 / (double)i;
        return result;
    }
    
    protected void clear() {
        branchs.clear();
    }
    
    protected void clearBranchLengths() {
    	int length = branchLengths.length;
        for (int i = 0; i < length; i ++) branchLengths[i] = 0;
    }
    
    public Node copyTheTree() {
        Node newRoot = root.getClone();
        copyTheNode(newRoot, root);
        
        return newRoot;
    }
    
    protected void copyTheNode(Node newNode, Node oldNode) {
        for (int i = 0; i < oldNode.getChildCount(); i ++) {
            Node oldChild = oldNode.getChildAt(i);
            Node newChild = oldChild.getClone();
            newNode.addChild(newChild);
            
            copyTheNode(newChild, oldChild);
            
            // System.out.println(newNode + " -> " + newChild);
        }
    }
    
    /**
     * The list will be changed during the next call!
     *
     * If size == -1, all of nodes will be given.
     */
    
    protected int numOfNode = 0;
    
    public List<Node> getBranchsWithSize(int size) {
        branchs.clear();
        numOfNode = 0;
        
        getBranchsWithSize(getRoot(), branchs, size);
        
        return branchs;
    }
    
    /**
     * If size == -1, all nodes will be added into branchs.
     */
    protected void getBranchsWithSize(Node node, List<Node> branchs, int size) {
        if (node.getSize() == size)
            branchs.add(node);
        else
            if (size == -1) {
            	branchs.add(node);
            	numOfNode ++;
            }
        
        int childCount = node.getChildCount();
        
        for (int i = 0; i < childCount; i ++) {
            getBranchsWithSize(node.getChildAt(i), branchs, size);
        }
    }
    
    protected void getLeavesOfTree(Node node, List<Node> branchs) {
        int childCount = node.getChildCount();
        
        if (childCount == 0) branchs.add(node);
        
        for (int i = 0; i < childCount; i ++) {
            getLeavesOfTree(node.getChildAt(i), branchs);
        }
    }
    
    public List<Node> getLeaves() {
        leafs.clear();
        getLeavesOfTree(getRoot(), leafs);
        return leafs;
    }
    
    public List<Node> getLeavesOfDescendants(Node node) {
        leafs.clear();
        getLeavesOfTree(node, leafs);
        return leafs;
    }
    
    /**
     * The total tree length will be given if size == -1
     */
    public double getLengthOfBranchs(int size) {
        if (size <= 0) {
            return branchLengths[0];
        }
        else {
            return branchLengths[size];
        }
    }
    
    public double getLengthOfTree() {
        return getLengthOfBranchs(-1);
    }
    
    public int getNumOfMutations() {
        return getNumOfMutations(-1);
    }
    
    /**
     * The total mutations will be given if size == -1
     */    
    public int getNumOfMutations(int size) {
        return getNumOfMutations(getRoot(), size);
    }
    
    public int getNumOfMutations(Node root, int size) {
        int mut = 0;
        int childCount = root.getChildCount();
        if (childCount == 0) {
            // return 0;
        }
        else {
            for (int i = 0; i < childCount; i ++) {
                Node child = root.getChildAt(i);
                int childSize = child.getSize();
                if (childSize == size || size == -1) {
                    mut += MainAnalysis.getNumOfMutsInOneBranch(child, false); // Not include the ones with RecFlags
                }
                mut += getNumOfMutations(child, size);
            }
        }
        
        return mut;
    }
    
    public double getTheta() {
        int sampleSize = getSampleSize();
        int K = getNumOfMutations();
        double theta = K / an(sampleSize);
        return theta;
    }
    
    public double getTMRCA() {
        if (root.getChildCount() == 0) {
            return 0;
        }
        else {
            // the length of root should not be counted.
            // Sometimes, the length of the root could be non-zero, unless
            // the root is a real root for a completed tree
            Node child = root.getChildAt(0);
            double tmrca = child.getBranch().getLength() + getTMRCA(child);
            return tmrca;
        }
    }
    
    public double getTMRCA(Node node) {
        double tmrca = 0;
        if (node.getChildCount() != 0) {
            Node child = node.getChildAt(0);
            tmrca = child.getBranch().getLength() + getTMRCA(child);
        }
        
        return tmrca;
    }
    
    /**
     * The list will be changed during the next call!
     *
     * If size == -1, all of nodes will be given.
     */
    public List<Node> getNodesWithSize(int size) {
        return getBranchsWithSize(size);
    }
    
    public List<Node> getNodes() {
        return getBranchsWithSize(-1);
    }
    
    public double getPi() {
        double pi = 0;
        int sampleSize = getSampleSize();
        for (int i = 1; i < sampleSize; i ++) {
            pi += (sampleSize - i) * i * getNumOfMutations(i);
        }
        pi = pi * 2.0 / (double)(sampleSize * (sampleSize - 1));
        return pi;
    }
    
    public Node getRoot() {
        return root;
    }
    
    public int getSampleSize() {
        return root.getSize();
    }
    
    public void initialSize() {
        initialSize(getRoot());
    }
    
    protected void initialSize(Node node) {
    	int childCount = node.getChildCount();
        if (childCount == 0)
            node.setSize(1);
        else {
            int size = 0;
            for (int i = 0; i < childCount; i ++) {
                Node child = node.getChildAt(i);
                initialSize(child);
                size += child.getSize();
            }
            node.setSize(size);
        }
    }
    
    public void initialBranchLengths(int n) {
        if (n > INITIAL_MAX_SAMPLE_SIZE) {
        	INITIAL_MAX_SAMPLE_SIZE = n;
        	branchLengths = new double[n];
        }
    }
    
    public void setGenealogy(Node root) {
        setGenealogy(root, false);
    }
    
    public void setGenealogy(Node root, boolean initialSize) {
        this.root = root;
        clear();
        if (initialSize) initialSize();
        
        initialBranchLengths(root.getSize());
        updateBranchLength();
    }
    
    
    protected void updateBranchLength() {
        clearBranchLengths();
        Node root = getRoot();
        for (int i = 0; i < root.getChildCount(); i ++) {
            updateBranchLength(root.getChildAt(i));
        }
    }
    
    protected void updateBranchLength(Node node) {
        int size = node.getSize();
        if (size < getSampleSize()) {
            double length = node.getBranch().getLength();
            
            if (size == 132445) {
            	System.out.print("");
            	
            	int branchLengthsLength = branchLengths.length;
            	System.out.println("branchLengthsLength = " + branchLengthsLength);
            }
            
            branchLengths[size] += length;
            branchLengths[0] += length; // total tree length
        }
        
        for (int i = 0; i < node.getChildCount(); i ++) {
            updateBranchLength(node.getChildAt(i));
        }
    }
}
