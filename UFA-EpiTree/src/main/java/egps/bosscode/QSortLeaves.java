package egps.bosscode;

import java.util.List;

/**
 * To sort leaves according to their name IDs.
 *  
 * @title QSortLeaves
 * @createdDate 2021-01-17 01:01
 * @lastModifiedDate 2021-01-17 01:01
 * @author evolgen
 *
 */
public class QSortLeaves {

	public static void sort(List<Node> leaves) {
		sort(leaves, 0, leaves.size() - 1);
    }
	
	public static void sort(List<Node> leaves, int lo0, int hi0) {
        int lo = lo0;
        int hi = hi0;
        Node mid;
        
        if ( hi0 > lo0) {
          /* Arbitrarily establishing partition element as the midpoint of
           * the array.
           *
           * Note: mid may not be equal to a[ ( lo0 + hi0 ) / 2 ] after a few step because
           * the value could be changed by swap function.
           */
            mid = leaves.get( ( lo0 + hi0 ) / 2 );
            // loop through the array until indices cross
            while( lo <= hi ) {
              /* find the first element that is greater than or equal to
               * the partition element starting from the left Index.
               */
                while( ( lo < hi0 ) && ( leaves.get(lo).getNameID() < mid.getNameID() ) )
                    ++lo;
              /* find an element that is smaller than or equal to
               * the partition element starting from the right Index.
               */
                while( ( hi > lo0 ) && ( leaves.get(hi).getNameID() > mid.getNameID() ) )
                    --hi;
                // if the indexes have not crossed, swap
                if( lo <= hi ) {
                    swap(leaves, lo, hi);
                    
                    ++lo;
                    --hi;
                }
            }
            
          /* If the right index has not reached the left side of array
           * must now sort the left partition.
           */
            if( lo0 < hi )
            	sort( leaves, lo0, hi );
            
          /* If the left index has not reached the right side of array
           * must now sort the right partition.
           */
            if( lo < hi0 )
            	sort( leaves, lo, hi0 );
        }
    }
	
	private static final void swap(List<Node> leaves, int i, int j) {
		Node T;
        T = leaves.get(i);
        leaves.set(i, leaves.get(j));
        leaves.set(j, T);
    }
}
