package de.firetvstick2k2.rockyspeedbrowser.gecko;
import org.junit.Test;
import static org.junit.Assert.*;
public class GeckoDownloadRateTest {
    @Test public void initialThenMeasured(){
        GeckoDownloadRate r=new GeckoDownloadRate();
        assertEquals("Tempo wird gemessen …",r.observe(1000,0,5000000));
        assertEquals("1,0 MB/s · Rest ca. 4 s",r.observe(2000,1000000,5000000));
        assertEquals("1,0 MB/s · Rest ca. 3 s",r.observe(3000,2000000,5000000));
    }
    @Test public void unknownTotalNeverInventsEta(){
        GeckoDownloadRate r=new GeckoDownloadRate();
        r.observe(0,0,-1);
        assertEquals("256 kB/s",r.observe(1000,256000,-1));
    }
    @Test public void stallSuppressesStaleEta(){
        GeckoDownloadRate r=new GeckoDownloadRate();
        r.observe(0,0,5000000);r.observe(1000,1000000,5000000);
        r.observe(2000,1000000,5000000);r.observe(3000,1000000,5000000);
        assertEquals("Momentan kein Fortschritt",r.observe(4000,1000000,5000000));
        assertTrue(r.observe(5000,2000000,5000000).contains("Rest ca."));
    }
    @Test public void gapsAndDecreasingCountersReset(){
        GeckoDownloadRate r=new GeckoDownloadRate();
        r.observe(0,100,1000000);
        assertEquals("Tempo wird gemessen …",r.observe(8000,200,1000000));
        assertEquals("Tempo wird gemessen …",r.observe(9000,10,1000000));
        assertEquals("Tempo wird gemessen …",r.observe(20,20,1000000));
    }
    @Test public void tooFrequentEventsDontAffectSamples(){
        GeckoDownloadRate r=new GeckoDownloadRate();
        r.observe(0,0,10000000);r.observe(200,10000,10000000);r.observe(500,20000,10000000);
        assertEquals("1,0 MB/s · Rest ca. 9 s",r.observe(1000,1000000,10000000));
        assertEquals("1,0 MB/s · Rest ca. 9 s",r.observe(1100,1500000,10000000));
    }
    @Test public void fullCounterDoesNotClaimCompletion(){
        GeckoDownloadRate r=new GeckoDownloadRate();
        r.observe(0,0,100);
        assertEquals("Abschluss ausstehend",r.observe(1000,100,100));
    }
}
