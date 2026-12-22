/*
 * TreeCoder.java
 *
 * (((T1,T4),(T17,(T16,(T15,(T18,T20))))),((T19,(((T11,(T14,(T2,T13,(T21,T22)))),(T5,T9)),(T7,T8,T10))),(T6,(T3,T12))));
 *
 * Created on February 11, 2004, 4:46 PM
 */

package egps.bosscode;

import java.text.DecimalFormat;

/**
 *
 * @author  haipeng
 */
public class TreeCoder implements java.io.Serializable, Cloneable {
    public static DecimalFormat decimal = null;
    
    /** Creates a new instance of TreeCoder */
    public TreeCoder() {
    }
    
    public static String code(Node root) {
        return code(root, false);
    }
    
    public static String code(Node node, boolean mutation) {
        if (node.getChildCount() == 0) {
            String name = node.getName();
            if (name == null) name = "NoName";
            String str = name + ":";
            if (decimal == null) {
                str += node.getBranch().getLength();
            }
            else {
                str += decimal.format(node.getBranch().getLength());
            }
            
            if (mutation) {
                str += ":" + Integer.toString( MainAnalysis.getNumOfMutsInOneBranch(node) );
            }
            return str;
        }
        
        String code = "(";
        for (int i = 0; i < node.getChildCount(); i ++) {
            code += code(node.getChildAt(i), mutation);
            if (i < node.getChildCount() - 1) code += ",";
        }
        code += "):";
        if (decimal == null) {
            code += node.getBranch().getLength();
        }
        else {
            code += decimal.format(node.getBranch().getLength());
        }
        if (mutation) code += ":" + Integer.toString( MainAnalysis.getNumOfMutsInOneBranch(node) );
        
        return code;
    }
}
