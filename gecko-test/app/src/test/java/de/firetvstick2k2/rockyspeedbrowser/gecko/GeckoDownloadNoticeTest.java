package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public class GeckoDownloadNoticeTest {
    private static GeckoDownloadNotice.Entry entry(long bytes,long total,boolean copying){return new GeckoDownloadNotice.Entry(bytes,total,copying);}
    @Test public void determinateSingleProgress(){
        GeckoDownloadNotice n=GeckoDownloadNotice.aggregate(Collections.singletonList(entry(500_000,1_000_000,true)));
        assertEquals(1,n.count);assertFalse(n.indeterminate);assertEquals(50,n.percent);assertTrue(n.label().startsWith("50 %"));
    }
    @Test public void parallelDownloadsAreWeightedByBytesNotAverages(){
        GeckoDownloadNotice n=GeckoDownloadNotice.aggregate(Arrays.asList(entry(100,100,true),entry(0,900,true)));
        assertEquals(2,n.count);assertEquals(10,n.percent);assertEquals(1000,n.total);
    }
    @Test public void gigabyteTotalsDoNotOverflow(){
        long limit=GeckoDownloadPolicy.HARD_LIMIT;
        GeckoDownloadNotice n=GeckoDownloadNotice.aggregate(Arrays.asList(entry(limit/2,limit,true),entry(limit/2,limit,true)));
        assertEquals(50,n.percent);assertEquals(2*limit,n.total);
    }
    @Test public void unknownSizeAndFinishingStayIndeterminate(){
        assertTrue(GeckoDownloadNotice.aggregate(Arrays.asList(entry(2,-1,true),entry(1,3,true))).indeterminate);
        GeckoDownloadNotice n=GeckoDownloadNotice.aggregate(Collections.singletonList(entry(100,100,false)));
        assertTrue(n.indeterminate);assertFalse(n.label().contains("100 %"));
    }
    @Test public void neverClaimCompletionBeforePublication(){
        GeckoDownloadNotice n=GeckoDownloadNotice.aggregate(Collections.singletonList(entry(100,100,true)));
        assertEquals(99,n.percent);assertFalse(n.indeterminate);
    }
    @Test public void noPendingJobsAndInvalidLengths(){
        assertEquals(0,GeckoDownloadNotice.aggregate(Collections.emptyList()).count);
        assertTrue(GeckoDownloadNotice.aggregate(Collections.singletonList(entry(101,100,true))).indeterminate);
        assertTrue(GeckoDownloadNotice.aggregate(Collections.singletonList(entry(0,0,true))).indeterminate);
    }
}
