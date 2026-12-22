package egps.bosscode;

import java.io.Serializable;

/**
 *  Basic class representing sequence
 */
public class Nucleotide implements Serializable {
    public static final String code="agctAGCT-.mrwsykMRWSYKvhdbVHDBnN";
    public static final String multiCode="vhdbVHDBnN";
    
    public static final char[][] bases={
        {'a','a'}, {'g','g'}, {'c','c'}, {'t','t'},
        {'a','a'}, {'g','g'}, {'c','c'}, {'t','t'},
        {'-','-'}, {'.','.'},
        {'a','c'}, {'a','g'}, {'a','t'}, {'c','g'}, {'c','t'}, {'g','t'},
        {'c','a'}, {'g','a'}, {'t','a'}, {'g','c'}, {'t','c'}, {'t','g'}
    };
    
    public static final char[][] multiBases={
        {'a','c','g'}, {'a','c','t'}, {'a','g','t'}, {'c','g','t'},
        {'a','c','g'}, {'a','c','t'}, {'a','g','t'}, {'c','g','t'},
        {'a','c','g','t'}, {'a','c','g','t'}
    };
    
    public static char[] unpack(char a) throws IllegalArgumentException {
        if (isInvalidCharacter(a)) throw new IllegalArgumentException("Invalid nucleotide character: " + a);
        
        int indexOfPos = multiCode.indexOf(a);
        
        if (indexOfPos != -1) {
        	return multiBases[ indexOfPos ];
        }
        else {
        	
        	indexOfPos = code.indexOf(a);
            if (indexOfPos != -1) {
                return bases[ indexOfPos ];
            }
            else {
                return null;
            }
        }
    }
    
//    public static final String[] multiBases={"acg", "act", "agt", "cgt", "acg", "act", "agt", "cgt", "acgt", "acgt"};
//    
//    public static char[] unpack(char a) throws IllegalArgumentException {
//        if (isInvalidCharacter(a)) throw new IllegalArgumentException("Invalid nucleotide character: " + a);
//        
//        if (multiCode.indexOf(a) != -1) {
//            String str = multiBases[multiCode.indexOf(a)];
//            char[] result = new char[str.length()];
//            for (int i = 0; i < result.length; i ++) result[i] = str.charAt(i);
//            return result;
//        }
//        else {
//            if (code.indexOf(a) != -1) {
//                return bases[code.indexOf(a)];
//            }
//            else {
//                return null;
//            }
//        }
//    }
    
    
    /**
     *	retrun the letter representing a ordered pair (a,b)
     */
//    public static char pack(char a, char b) {
//        a = Character.toLowerCase(a);
//        b = Character.toLowerCase(b);
//        
//        for(int i = 0; i < bases.length; i ++){
//            if( a == bases[i][0] && b == bases[i][1])
//                return code.charAt(i);
//        }
//        return 'n';
//    }
    
//    public static char pack(char a, char b, char c) {
//        a = Character.toLowerCase(a);
//        b = Character.toLowerCase(b);
//        c = Character.toLowerCase(c);
//        for (int i = 0; i < multiBases.length; i ++) {
//            String str = multiBases[i];
//            if ((str.indexOf(a) != -1) && (str.indexOf(b) != -1) && (str.indexOf(c) != -1)) {
//                return multiCode.charAt(i);
//            }
//        }
//        return 'n';
//    }
    
    public static boolean isAmbiguous(char a) {
        return (code.indexOf(a) > 10)? true : false;
    }
    
    public static boolean isValidCharacter(char a) {
        return (code.indexOf(a) != -1)? true : false;
    }
    
    public static boolean isInvalidCharacter(char a) {
        return (code.indexOf(a) == -1)? true : false;
    }
}
