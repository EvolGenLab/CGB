/*
 * Hartigan1973.java
 *
 * Ref:
 * Hartigan, J. A. 1973. Minimum mutation fits to a given tree. Metrics 29:53-65.
 *
 */

package egps.bosscode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;

/**
 * VVs, VUs, VLs will be stored in the objects of Individual, node.getContent().
 * Copied and revised from the version under the directory of GeneFlow
 */
public class Hartigan1973 extends Object {
	protected Node root;
    protected List<Node> leafs;
    protected List<Node> allNodes;
    protected char[] leavesPossibleStatus;
    
    protected GenealogyAnalyzer ga = new GenealogyAnalyzer();
    protected HashSet<Character> tempCharSet = new HashSet<Character>(10);
    
	protected final char insdel = '-';
    
    public Hartigan1973() {
    }
    
    public Hartigan1973(Node root) {
    	setTree(root);
    }
    
    /** Creates new Hartigan1973
     */
    public Hartigan1973(Node root, List leafs) {
        this.root = root;
        this.leafs = leafs;
    }
    
    /**
     * true: every elements in "a" set has to exist in the set of b
     */
    public static boolean aBelongsB(char[] a, char[] b) {
        boolean belongs = true;
        int a_length = a.length;
        int b_length = b.length;
        for (int i = 0; i < a_length; i ++) {
            boolean found = false;
            char ai = a[i];
            for (int j = 0; j < b_length; j ++) {
                if (ai == b[j]) {
                    found = true;
                    break;
                }
            }
            if (! found) { // At least one value in a set is not in b set
                belongs = false;
                break;
            }
        }
        return belongs;
    }
    
    public char[] getLeafs_VU_UniqueStatus(List<Node> leafs) {
    	tempCharSet.clear();
    	int leafsSize = leafs.size();
    	for (int i = 0; i < leafsSize; i ++) {
    		Node leaf = leafs.get(i);
    		Individual individual = (Individual)(leaf.getContent());
    		tempCharSet.add(new Character(individual.VUs[0])); // There should be only one allele for one leaf.
    	}
    	
    	leavesPossibleStatus = new char[tempCharSet.size()];
    	Iterator<Character> iterator = tempCharSet.iterator();
    	for (int i = 0; i < leavesPossibleStatus.length; i ++) {
    		leavesPossibleStatus[i] = iterator.next().charValue();
    	}
    	return leavesPossibleStatus;
    }
    
    public void setLeafs_VU_UniqueStatus(char[] leavesPossibleStatus) {
    	this.leavesPossibleStatus = leavesPossibleStatus;
    }
    
    // The intersection of the sets of a and b
    protected char[] intersection(char[] a, char[] b) {
        int count = 0;
        int a_length = a.length;
        int b_length = b.length;
        for (int i = 0; i < a_length; i ++) {
            boolean found = false;
            char ai = a[i];
            for (int j = 0; j < b_length; j ++) {
                if (ai == b[j]) {
                    found = true;
                    break;
                }
            }
            if (found) count ++;
        }
        
        char[] intersection = new char[count];
        int index = 0;
        for (int i = 0; i < a_length; i ++) {
            boolean found = false;
            char ai = a[i];
            for (int j = 0; j < b_length; j ++) {
                if (ai == b[j]) {
                    found = true;
                    break;
                }
            }
            if (found) { // The value is in both of sets
            	intersection[index] = ai;
            	index ++;
            }
        }
        
        return intersection;
    }
    
    protected char[] merge(char[] a, char[] b) {
        int countOfDiff = 0; // How many elements of A cann't be found in B
        int a_length = a.length;
        int b_length = b.length;
        for (int i = 0; i < a_length; i ++) {
            boolean found = false;
            char ai = a[i];
            for (int j = 0; j < b_length; j ++) {
                if (ai == b[j]) {
                    found = true;
                    break;
                }
            }
            if (! found) { // a[i] is not in b set
            	countOfDiff ++;
            }
        }
        
        char[] merged = new char[b_length + countOfDiff];
        for (int j = 0; j < b_length; j ++) {
        	merged[j] = b[j];
        }
        int index = b_length;
        for (int i = 0; i < a_length; i ++) {
            boolean found = false;
            char ai = a[i];
            for (int j = 0; j < b_length; j ++) {
                if (ai == b[j]) {
                    found = true;
                    break;
                }
            }
            if (! found) { // a[i] is not in b set
            	merged[index] = ai;
            	index ++;
            }
        }
        
        return merged;
    }
    
    /*
     * Return the position of the first value
     */
    protected int indexOf(int[] values, int value) {
    	int index = -1;
    	int valuesLength = values.length;
    	for (int i = 0; i < valuesLength; i ++) {
    		if (values[i] == value) {
    			index = i;
    			break;
    		}
    	}
    	
    	return index;
    }
    
    /*
     * Return the position of the first value
     */
    protected int indexOf(char[] values, char value) {
    	int index = -1;
    	int valuesLength = values.length;
    	for (int i = 0; i < valuesLength; i ++) {
    		if (values[i] == value) {
    			index = i;
    			break;
    		}
    	}
    	
    	return index;
    }
    
    /*
     * Return the positions of all the values
     */
    protected int[] indicesOf(int[] values, int value) {
    	int count = 0;
    	int valuesLength = values.length;
    	for (int i = 0; i < valuesLength; i ++) {
    		if (values[i] == value) {
    			count ++;
    		}
    	}
    	
    	int[] indices = new int[count];
    	int index = 0;
    	for (int i = 0; i < valuesLength; i ++) {
    		if (values[i] == value) {
    			indices[index] = i;
    			index ++;
    		}
    	}
    	
    	return indices;
    }
    
    /*
     * Return the positions of all the values
     */
    protected int[] indicesOf(char[] values, char value) {
    	int count = 0;
    	int valuesLength = values.length;
    	for (int i = 0; i < valuesLength; i ++) {
    		if (values[i] == value) {
    			count ++;
    		}
    	}
    	
    	int[] indices = new int[count];
    	int index = 0;
    	for (int i = 0; i < valuesLength; i ++) {
    		if (values[i] == value) {
    			indices[index] = i;
    			index ++;
    		}
    	}
    	
    	return indices;
    }
    
    /**
     * To convert the character to the uppercase.
     */
    public void setLeafStatus(Node leaf, char[] status) {
    	int length = status.length;
    	for (int i = 0; i < length; i ++) {
    		status[i] = Character.toUpperCase( status[i] );
    	}
    	
    	Individual individual = (Individual)(leaf.getContent());
    	
    	individual.ancestors = new char[length];
    	// src, srcPos, dest, destPos, length
    	System.arraycopy(status, 0, individual.ancestors, 0, length);
    	
		individual.VUs = new char[length];
		System.arraycopy(status, 0, individual.VUs, 0, length);
		
		individual.VLs = new char[0];
		// Note: In these individual objects, parsimonyMutations will be initialized later, in initialAncestorStatus()
		// individual.parsimonyMutations = new ParsimonyMutationConditionalOnFatherStatus();
    }
    
    /**
     * To convert the character to the uppercase.
     */
    public void setLeafStatus(Node leaf, char c) {
    	c = Character.toUpperCase(c);
    	
    	Individual individual = (Individual)(leaf.getContent());
    	individual.ancestors = new char[1];
		individual.ancestors[0] = c;
		individual.VUs = new char[1];
		individual.VUs[0] = c;
		individual.VLs = new char[0];
		// Note: In these individual objects, parsimonyMutations will be initialized later, in initialAncestorStatus()
		// individual.parsimonyMutations = new ParsimonyMutationConditionalOnFatherStatus();
    }
    
    public void setLeafStatus(String leafName, char c) {
    	int leafsSize = leafs.size();
    	for (int i = 0; i < leafsSize; i ++) {
    		Node leaf = leafs.get(i);
    		if (leaf.getName().equalsIgnoreCase(leafName)) {
    			setLeafStatus(leaf, c);
    			break;
    		}
    	}
    }
    
    public void setLeafStatus(String leafName, char[] status) {
    	int leafsSize = leafs.size();
    	for (int i = 0; i < leafsSize; i ++) {
    		Node leaf = leafs.get(i);
    		if (leaf.getName().equalsIgnoreCase(leafName)) {
    			setLeafStatus(leaf, status);
    			break;
    		}
    	}
    }
    
    public void setTree(Node root) {
        this.root = root;
        
        ga.setGenealogy(root);
        List<Node> temp = ga.getLeaves();
        leafs = new ArrayList<Node>(temp.size());
        
        int tempSize = temp.size();
        for (int i = 0; i < tempSize; i ++) {
        	Node leaf = temp.get(i);
        	leafs.add(leaf);
        }
        
        List<Node> nodes = ga.getNodes();
        int nodesSize = nodes.size();
        for (int i = 0; i < nodesSize; i ++) {
        	Node node = nodes.get(i);
        	node.setContent(new Individual());
        }
        
        allNodes = new ArrayList<Node>(nodes);
    }
    
    /**
     * Before calling this method, the status of all leaves have to be initialized first.
     */
    public void initialAncestorStatus() {
        int nodesSize = allNodes.size();
        for (int i = 0; i < nodesSize; i ++) {
        	Node node = allNodes.get(i);
        	Individual oneIndividual = (Individual)(node.getContent());
        	oneIndividual.parsimonyMutations = new ParsimonyMutationConditionalOnFatherStatus();
        }
        
    	initialVU_VL(root);
		
		Individual individual = (Individual)(root.getContent());
		int length = individual.VUs.length;
		individual.ancestors = new char[length];
		for (int i = 0; i < length; i ++) {
			individual.ancestors[i] = individual.VUs[i];
		}
    	
    	initialVV(root);
    }
    
    /**
     * Given the root, the initialization will go through the whole tree, starting from the leafs.
     */
    protected void initialVU_VL(Node node) {
    	int childCount = node.getChildCount();
    	if (childCount == 0) return; // it's a leaf
    	
    	for (int i = 0; i < childCount; i ++) {
    		Node child = node.getChildAt(i);
    		initialVU_VL(child);
    	}
    	
    	// Calculate the number of times that value v occurred in the sets VU(B).
    	int kvLength = leavesPossibleStatus.length; // leavesPossibleStatus may include insdel and lowQS, but it's OK here.
    	int[] kv = new int[kvLength]; // Note: the default values in kv are 0.
    	
    	for (int i = 0; i < childCount; i ++) {
    		Node child = node.getChildAt(i);
    		Individual childIndividual = (Individual)(child.getContent());
    		char[] VUs = childIndividual.VUs;
    		int VUsLength = VUs.length;
			for (int j = 0; j < VUsLength; j ++) {
				char v = VUs[j];
				int indexOfV = indexOf(leavesPossibleStatus, v);
				
//				if (indexOfV == -1) {
//					System.out.println("v = " + v);
//					System.out.print("leavesPossibleStatus: ");
//					for (int k = 0; k < leavesPossibleStatus.length; k ++) {
//						System.out.print(leavesPossibleStatus[k] + " ");
//					}
//					System.out.println();
//				}
				
				kv[indexOfV] ++;
			}
    	}
    	
    	int numOfDiffStatus = 0;
    	for (int i = 0; i < kvLength; i ++) {
    		if (kv[i] > 0) numOfDiffStatus ++;
    	}
    	
    	int K = kv[0];
    	for (int i = 1; i < kvLength; i ++) {
    		if (kv[i] > K) K = kv[i];
    	}
    	
    	Individual individual = (Individual)(node.getContent());
    	
    	int[] indices_VUs = indicesOf(kv, K); // K > 0
    	int indices_VUsLength = indices_VUs.length;
    	
    	individual.VUs = new char[indices_VUsLength];
    	for (int i = 0; i < indices_VUsLength; i ++) {
    		individual.VUs[i] = leavesPossibleStatus[ indices_VUs[i] ];
    	}
    	
    	if (K > 1) {
    		int[] indices_VLs = indicesOf(kv, K - 1); // If K - 1 = 0, other characters shouldn't be taken here.
    		int indices_VLsLength = indices_VLs.length;
        	individual.VLs = new char[indices_VLsLength];
        	for (int i = 0; i < indices_VLsLength; i ++) {
        		individual.VLs[i] = leavesPossibleStatus[ indices_VLs[i] ];
        	}
    	}
    	else {
    		individual.VLs = new char[0];
    	}
    }
    
    // The VV of the node has been determined. Its children are needed to be done.
    protected void initialVV(Node node) {
    	int childCount = node.getChildCount();
    	if (childCount == 0) return; // it's a leaf
    	
    	Individual fatherIndividual = (Individual)(node.getContent()); // As a father
    	
    	for (int i = 0; i < childCount; i ++) {
            Node child = node.getChildAt(i); // If the child is a leaf, its ancestral status will also be determined.
            Individual childIndividual = (Individual)(child.getContent());
            
            // A stands for the father, and B stands for the child
            if (aBelongsB(fatherIndividual.ancestors, childIndividual.VUs)) { // fatherIndividual.ancestors is a subset of childIndividual.VUs
				childIndividual.ancestors = fatherIndividual.ancestors;
			}
			else {
				char[] vvB = merge(childIndividual.VUs, intersection(fatherIndividual.ancestors, childIndividual.VLs));
				childIndividual.ancestors = vvB;
			}
            
            // Set the possible mutations conditional on the father's status
            int fatherAncestorsSize = fatherIndividual.ancestors.length;
            for (int j = 0; j < fatherAncestorsSize; j ++) {
            	char[] father = new char[1];
            	father[0] = fatherIndividual.ancestors[j]; // VV(A)
            	
            	if (aBelongsB(father, childIndividual.VUs)) { // father is a subset of childIndividual.VUs
            		childIndividual.parsimonyMutations.addMutations(father, father);
    			}
    			else {
    				char[] vvB = merge(childIndividual.VUs, intersection(father, childIndividual.VLs));
    				childIndividual.parsimonyMutations.addMutations(vvB, father);
    			}
            }
			
			initialVV(child);
    	}
    }
    
    protected void sortLeaves(List<Node> refLeaves, String[] seqNames, String[] seqs) {
		
		int numOfLeaves = refLeaves.size();
		for (int i = 0; i < numOfLeaves; i ++) {
			String leafName = refLeaves.get(i).getName();
			
			boolean found = false;
			for (int j = 0; j < numOfLeaves; j ++) {
				if (seqNames[j].equalsIgnoreCase(leafName)) {
					
					if (i != j) {
						swapStrings(seqNames, i, j);
						swapStrings(seqs,     i, j);
					}
					
					found = true;
					break;
					
				}
			}
			
			if (! found) {
				throw new IllegalArgumentException("Error! Cannot find the following name in the sequences: " + leafName);
			}
		}
	}
    
    protected void swapStrings(String[] values, int i, int j) {
    	String T;
        T = values[i];
        values[i] = values[j];
        values[j] = T;
    }
    
    public static void main(String[] args) {
        int n = 6;
        String[] seqs = new String[n];
        seqs[0] = "A";
        seqs[1] = "-";
        seqs[2] = "A";
        seqs[3] = "A";
        seqs[4] = "-";
        seqs[5] = "-";
        
        String[] seqNames = {"s1", "s2", "s3", "s4", "s5", "s6"};
        
        for (int i = 0; i < seqs.length; i ++) {
            System.out.println(seqNames[i] + ": " + seqs[i]);
        }
        
        String treeString = "(((s1:0,s2:0):0,s3:0):0,((s5:0,s6:0):0,s4:0):0)";
        Node exampleRoot = TreeDecoder.decode(treeString);
        
        GenealogyAnalyzer ga = new GenealogyAnalyzer();
        ga.setGenealogy(exampleRoot, true);
        
        Hartigan1973 hartigan = new Hartigan1973();
        System.out.println("----Hartigan1973 object is created---");
        
        hartigan.setTree(exampleRoot);
        
        List<Node> leaves = ga.getLeaves();
        hartigan.sortLeaves(leaves, seqNames, seqs);
        
        int pos = 0;
        for (int j = 0; j < n; j ++) {
			Node leaf = leaves.get(j); // The list of nodes has been sorted by the order of names and sequences.
			char c = seqs[j].charAt(pos);
			
			hartigan.setLeafStatus(leaf, c); // The character will be converted to the uppercase.
		}
		
		char[] leavesPossibleStatus = {'-', 'A'};
		hartigan.setLeafs_VU_UniqueStatus(leavesPossibleStatus);
		hartigan.initialAncestorStatus();
        
		Node leaf01 = leaves.get(0);
		Node parentLeaf01 = leaf01.getParent();
		Individual individual01 = (Individual)(parentLeaf01.getContent());
		
		Node leaf06 = leaves.get(5);
		Node parentLeaf06 = leaf06.getParent();
		Individual individual06 = (Individual)(parentLeaf06.getContent());
		
		Node leaf05 = leaves.get(4);
		Node parentLeaf05 = leaf05.getParent();
		Individual individual05 = (Individual)(parentLeaf05.getContent());
		
    }
    
    /*
    public static void main(String[] args) {
        int n = 4;
        Sequence[] seqs = new Haplotype[n];
        seqs[0] = new Haplotype("c-aaa", "seq1");
        seqs[1] = new Haplotype("g-aaa", "seq2");
        seqs[2] = new Haplotype("t-aaa", "seq3");
        seqs[3] = new Haplotype("aaaaa", "seq4");
        for (int i = 0; i < seqs.length; i ++) {
            System.out.println(seqs[i].getName() + ": " + seqs[i].getSeq());
        }
        ExampleTree exampleTree = new ExampleTree(n);
        exampleTree.print();
        Hartigan1973 hartigan = new Hartigan1973(exampleTree, seqs);
        System.out.println("----Hartigan1973 object is created---");
        
        Branch b2 = exampleTree.getBranch("2");
        int siteIndex = 1;
        System.out.println("vv = ");
        char[] vv = hartigan.VV(exampleTree, b2, siteIndex, false);
        for (int j = 0; j < vv.length; j ++) {
        System.out.println("    " + vv[j]);
        }
        System.out.println("specified vv = ");
        vv = hartigan.VV(exampleTree, b2, siteIndex, 'A');
        for (int j = 0; j < vv.length; j ++) {
        System.out.println("    " + vv[j]);
        }
        
        int numNode = hartigan.getNumOfNodes(exampleTree);
        int internal = numNode - n;
        for (int i = 0; i < internal; i ++) {
            System.out.println("Node " + Integer.toString(i));
            String[] ancestor = hartigan.getAncestor(Integer.toString(i), 0, 4);
            for (int j = 0; j < ancestor.length; j ++) {
                System.out.println("    " + ancestor[j]);
            }
        }
        
        String[] ancestor = hartigan.getAncestor(Integer.toString(2), 0, 4, "T-AAA");
        System.out.println("new node 2");
        for (int j = 0; j < ancestor.length; j ++) {
            System.out.println("    " + ancestor[j]);
        }
        
        Branch b1 = exampleTree.getBranch("1");
        String str = new String(hartigan.VU(b1, 0, false));
        System.out.println("VU(1) = " + str);
        str = new String(hartigan.VL(b1, 0, false));
        System.out.println("VL(1) = " + str);
        str = new String(hartigan.VV(exampleTree, b1, 0, false));
        System.out.println("VV(1) = " + str);
    }
     */
}