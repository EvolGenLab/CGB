package egps.bosscode;

import java.util.List;

public class QSortMutations implements java.io.Serializable {
	
	public static void sort(List<Mutation> listOfMuts) {
		sort(listOfMuts, 0, listOfMuts.size() - 1);
    }
	
	public static void sort(List<Mutation> listOfMuts, int lo0, int hi0) {
        int lo = lo0;
        int hi = hi0;
        Mutation mid;
        
        if ( hi0 > lo0) {
          /* Arbitrarily establishing partition element as the midpoint of
           * the array.
           *
           * Note: mid may not be equal to a[ ( lo0 + hi0 ) / 2 ] after a few step because
           * the value could be changed by swap function.
           */
            mid = listOfMuts.get( ( lo0 + hi0 ) / 2 );
            // loop through the array until indices cross
            while( lo <= hi ) {
              /* find the first element that is greater than or equal to
               * the partition element starting from the left Index.
               */
                while( ( lo < hi0 ) && ( listOfMuts.get(lo).getPosition() < mid.getPosition() ) )
                    ++lo;
              /* find an element that is smaller than or equal to
               * the partition element starting from the right Index.
               */
                while( ( hi > lo0 ) && ( listOfMuts.get(hi).getPosition() > mid.getPosition() ) )
                    --hi;
                // if the indexes have not crossed, swap
                if( lo <= hi ) {
                    swap(listOfMuts, lo, hi);
                    
                    ++lo;
                    --hi;
                }
            }
            
          /* If the right index has not reached the left side of array
           * must now sort the left partition.
           */
            if( lo0 < hi )
            	sort( listOfMuts, lo0, hi );
            
          /* If the left index has not reached the right side of array
           * must now sort the right partition.
           */
            if( lo < hi0 )
            	sort( listOfMuts, lo, hi0 );
        }
    }
	
	private static final void swap(List<Mutation> listOfMuts, int i, int j) {
		Mutation T;
        T = listOfMuts.get(i);
        listOfMuts.set(i, listOfMuts.get(j));
        listOfMuts.set(j, T);
    }
}
