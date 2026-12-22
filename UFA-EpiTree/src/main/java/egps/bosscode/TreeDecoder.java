package egps.bosscode;

/*
 * TreeReader.java
 */
import java.util.StringTokenizer;

/**
 * ((7:0.1582:1,(3:0.08635:2,(((1:0.00755:0,5:0.00755:0):2.0E-4:0,10:0.00775:0):0.00115:0,(4:0.0077:0,(8:0.00695:0,6:0.00695:0):7.5E-4:0):0.0012:0):0.07745:0):0.07185:0):0.2401:1,(9:0.0634:0,2:0.0634:2):0.3349:5):0.0:0
 *
 * @author  haipeng
 * @version
 */
public class TreeDecoder implements java.io.Serializable {
    protected DefaultNode[] nodes;
    protected DefaultBranch[] branchs;
    
    /** Creates new TreeReader */
    public TreeDecoder() {
    }
    
    protected static Node createNode(String oneNode) {
        Node node = new DefaultNode();
        
        char firstCh = oneNode.charAt(0);
        String name = null;
        if (firstCh == '(') {
            int nextRelatedBracket = nextRelatedBracket(oneNode, 0);
            if (nextRelatedBracket + 1 < oneNode.length()) {
                oneNode = oneNode.substring(nextRelatedBracket + 2); // Only the length and mutation information left.
            }
            else {
                oneNode = "";
            }
        }
        else { // That's a leaf, with a name or without name
            int index = oneNode.indexOf(":");
            String namePart = oneNode;
            if (index != -1) namePart = oneNode.substring(0, oneNode.indexOf(":"));
            
            namePart = namePart.trim();
            if (namePart.length() > 0) name = namePart;
            if (index == -1) {
                oneNode = "";
            }
            else {
                oneNode = oneNode.substring(oneNode.indexOf(":") + 1); // Only the length and mutation information left.
            }
        }
        oneNode = oneNode.replace(':', ' ');
        
        StringTokenizer tokenizer = new StringTokenizer(oneNode);
        if (tokenizer.hasMoreTokens()) {
            double length = getDoubleValue(tokenizer.nextToken());
            node.getBranch().setLength(length);
        }
        if (tokenizer.hasMoreTokens()) {
            int mut = getIntValue(tokenizer.nextToken());
            // node.getBranch().setNumOfSNPs(mut);
        }
        if (name != null) node.setName(name);
        
        return node;
    }
    
    public static Node decode(String line) {
    	line = line.trim();
    	
    	int semicolonIndex = line.indexOf(";");
    	
    	if (semicolonIndex == line.length() - 1) {
    		line = line.substring(0, semicolonIndex);
    	}
    	
        Node root = createNode(line);
        nextLevel(root, line);
        return root;
    }
    
    protected static void nextLevel(Node parent, String parentString) {
        int beginIndex = 1;
        while (true) {
            int endOfNode = endOfNode(parentString, beginIndex);
            String childString = parentString.substring(beginIndex, endOfNode);
            Node child = createNode(childString);
            parent.addChild(child);
            if (childString.charAt(0) == '(') nextLevel(child, childString);
            
            beginIndex = endOfNode + 1;
            if (parentString.charAt(endOfNode) == ')') break;
        }
    }
    
    // The character of returned index should not be included in the node.
    protected static int endOfNode(String line, int beginIndex) {
        char beginCh = line.charAt(beginIndex);
        int endOfNode = beginIndex;
        if (beginCh == '(') {
            endOfNode = nextRelatedBracket(line, beginIndex);
        }
        int endOfComma = nextComma(line, endOfNode + 1);
        int endOfEndBracket = nextEndOfBracket(line, endOfNode + 1);
        if (endOfComma == -1 && endOfEndBracket == -1) {
            endOfNode = line.length();
        }
        else {
            if (endOfComma != -1 && endOfEndBracket == -1) {
                endOfNode = endOfComma;
            }
            else {
                if (endOfComma == -1 && endOfEndBracket != -1) {
                    endOfNode = endOfEndBracket;
                }
                else { // endOfComma != -1 && endOfEndBracket != -1
                    endOfNode = (endOfComma < endOfEndBracket? endOfComma : endOfEndBracket);
                }
            }
        }
        return endOfNode;
    }
    
    public static double getDoubleValue(String word) throws IllegalArgumentException {
        try {
            return Double.parseDouble(word);
        }
        catch (NumberFormatException e) {
            throw new IllegalArgumentException("Wrong digit format for " + word);
        }
    }
    
    public static int getIntValue(String number) throws IllegalArgumentException {
        try {
            return Integer.parseInt(number);
        }
        catch (NumberFormatException e) {
            throw new IllegalArgumentException("Wrong digit format for " + number);
        }
    }
    
    protected static int valueCharByBracket(char c) {
        int value = 0;
        if (c == '(') {
            value = 1;
        }
        else {
            if (c == ')') {
                value = -1;
            }
        }
        return value;
    }
    
    protected static int nextRelatedBracket(String line, int beginIndex) throws IllegalArgumentException {
        char beginCh = line.charAt(beginIndex);
        int index = -1;
        if (beginCh == '(') {
            int value = 1; // Wait until it reaches 0.
            for (int i = beginIndex + 1; i < line.length(); i ++) {
                value += valueCharByBracket(line.charAt(i));
                if (value == 0) {
                    index = i;
                    break;
                }
            }
        }
        else {
            throw new IllegalArgumentException();
        }
        return index;
    }
    
    protected static int nextComma(String line, int beginIndex) {
        return line.indexOf(',', beginIndex);
    }
    
    protected static int nextEndOfBracket(String line, int beginIndex) {
        return line.indexOf(')', beginIndex);
    }
    
    /*
    public static void main (String[] args) {
    	GenealogyAnalyzer ga = new GenealogyAnalyzer();
        TreeDecoder decoder = new TreeDecoder();
        // Node root = decoder.decode("((7:0.1582:1,(3:0.08635:2,(((1:0.00755:0,5:0.00755:0):2.0E-4:0,10:0.00775:0):0.00115:0,(4:0.0077:0,(8:0.00695:0,6:0.00695:0):7.5E-4:0):0.0012:0):0.07745:0):0.07185:0):0.2401:1,(9:0.0634:0,2:0.0634:2):0.3349:5):0.0:0");
        // Node root = decoder.decode("((((CAS1_PIG:1.0,(CAS1_SHEEP:1.0,CAS1_BOVIN:1.0):1.0):1.0,CAS1_MOUSE:1.0):1.0,CAS1_RABIT:1.0):1.0,CAS1_HUMAN:1.0);");
        // Node root = decoder.decode("((((CAS1_PIG:1.0,(CAS1_SHEEP,CAS1_BOVIN)),CAS1_MOUSE:0.2:3),CAS1_RABIT),CAS1_HUMAN);");
        // Node root = decoder.decode("((((CAS1_PIG:1.0,(CAS1_SHEEP,CAS1_BOVIN,THREE)),CAS1_MOUSE),CAS1_RABIT),CAS1_HUMAN);");
        Node root = decoder.decode("((((((human:8.6,chimp:8.6):20.8,rhesus:29.4):64.5,mouse:93.9):10,(((dog:80.8,horse:80.8):1.6,microbat:82.4):1.6,cow:84):19.9):59.4,opossum:163.3):128.9,((chicken:102.8,zebrafinch:102.8):173.2,lizard:276):16.2):0");
        ga.setGenealogy(root, true);
        
        System.out.println(TreeCoder.code(root, false));
    }
    */
}
