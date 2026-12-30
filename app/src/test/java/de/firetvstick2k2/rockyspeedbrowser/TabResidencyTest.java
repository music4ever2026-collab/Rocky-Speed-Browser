package de.firetvstick2k2.rockyspeedbrowser;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;
public class TabResidencyTest {
    private long[] accesses(int n){long[] a=new long[n];for(int i=0;i<n;i++)a[i]=i;return a;}
    private boolean[] loaded(int n,int count){boolean[] a=new boolean[n];Arrays.fill(a,0,count,true);return a;}
    @Test public void lessThanTwelveLiveRenderersNeverEvicts(){
        assertEquals(-1,TabResidency.victim(accesses(100),loaded(100,11),99,-1));
    }
    @Test public void twelfthLiveRendererCausesOldestInactiveEvictionBeforeAnotherIsCreated(){
        assertEquals(0,TabResidency.victim(accesses(100),loaded(100,12),99,-1));
    }
    @Test public void activeAndProtectedTabsNeverChosen(){
        assertEquals(2,TabResidency.victim(accesses(20),loaded(20,12),0,1));
    }
    @Test public void ignoresUnloadedOlderAddressesAndRespectsRecency(){
        boolean[] live=loaded(100,13);live[0]=false;
        long[] order=accesses(100);order[1]=100;
        assertEquals(2,TabResidency.victim(order,live,99,-1));
        assertEquals(12,TabResidency.count(live));
    }
    @Test public void openingManyAddressesKeepsRendererCountBounded(){
        boolean[] live=new boolean[100];long[] order=new long[100];
        for(int i=0;i<100;i++){
            int old=TabResidency.victim(order,live,i,-1);
            if(old>=0)live[old]=false;
            live[i]=true;order[i]=i+1;
            assertTrue(TabResidency.count(live)<=12);assertTrue(live[i]);
        }
        assertEquals(12,TabResidency.count(live));
        assertFalse(live[0]);assertTrue(live[99]);
    }
}
