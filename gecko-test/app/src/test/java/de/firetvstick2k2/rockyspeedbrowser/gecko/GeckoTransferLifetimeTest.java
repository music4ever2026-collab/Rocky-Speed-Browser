package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeckoTransferLifetimeTest {
    @Test public void waitForForegroundThenStartExactlyOnce(){
        GeckoTransferLifetime l=new GeckoTransferLifetime();
        assertTrue(l.waiting());assertTrue(l.outstanding());
        assertTrue(l.begin());assertFalse(l.waiting());assertFalse(l.begin());assertTrue(l.outstanding());
        assertTrue(l.finish());assertFalse(l.outstanding());assertFalse(l.begin());assertFalse(l.finish());
    }
    @Test public void cancelBeforeForegroundNeverStartsCopy(){
        GeckoTransferLifetime l=new GeckoTransferLifetime();
        assertTrue(l.finishWaiting());assertFalse(l.outstanding());assertFalse(l.begin());
        assertFalse(l.finishWaiting());assertFalse(l.finish());
    }
    @Test public void runningCancellationKeepsSlotUntilCleanup(){
        GeckoTransferLifetime l=new GeckoTransferLifetime();
        assertTrue(l.begin());assertFalse(l.finishWaiting());
        assertTrue(l.outstanding());assertTrue(l.finish());assertFalse(l.outstanding());
    }
    @Test public void restoredCompleteRowDoesNotOccupyForegroundSlot(){
        GeckoTransferLifetime l=new GeckoTransferLifetime();
        assertTrue(l.finish());assertFalse(l.waiting());assertFalse(l.outstanding());assertFalse(l.begin());
    }
    @Test public void transfersHaveIndependentLifetimes(){
        GeckoTransferLifetime a=new GeckoTransferLifetime(),b=new GeckoTransferLifetime();
        assertTrue(a.begin());assertTrue(b.begin());assertTrue(a.finish());assertFalse(a.outstanding());assertTrue(b.outstanding());
        assertTrue(b.finish());assertFalse(b.outstanding());
    }
}
