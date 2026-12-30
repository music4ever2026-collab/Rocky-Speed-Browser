package de.firetvstick2k2.rockyspeedbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
public class PullRefreshGestureTest {
 private PullRefreshGesture g(){return new PullRefreshGesture(8,76);}
 @Test public void releaseOnlyAfterAdequateDownwardPull(){PullRefreshGesture g=g();g.begin(true,1,100,100,0);assertFalse(g.move(true,1,1,100,105,20));assertTrue(g.move(true,1,1,103,114,50));assertFalse(g.ready());assertTrue(g.move(true,1,1,104,181,160));assertTrue(g.ready());assertTrue(g.release(true,1,1,105,182,180));assertFalse(g.release(true,1,1,105,200,200));}
 @Test public void neverArmsFromScrollMidPage(){PullRefreshGesture g=g();g.begin(false,1,10,10,0);assertFalse(g.move(true,1,1,10,150,50));assertFalse(g.release(true,1,1,10,180,90));}
 @Test public void horizontalAndUpwardAreNotPulls(){PullRefreshGesture g=g();g.begin(true,1,100,100,0);assertFalse(g.move(true,1,1,125,108,40));assertFalse(g.move(true,1,1,125,200,100));g.begin(true,1,100,100,0);assertFalse(g.move(true,1,1,100,80,40));assertFalse(g.release(true,1,1,100,220,100));}
 @Test public void shortPullOrReleaseWithoutCaptureDoesNotRefresh(){PullRefreshGesture g=g();g.begin(true,1,100,100,0);assertTrue(g.move(true,1,1,100,120,40));assertFalse(g.release(true,1,1,100,150,100));g.begin(true,1,100,100,0);assertFalse(g.release(true,1,1,100,300,100));}
 @Test public void pinchOrTabSwitchCancels(){PullRefreshGesture g=g();g.begin(true,1,10,10,0);assertTrue(g.move(true,1,1,10,100,40));assertFalse(g.move(true,1,2,10,150,50));assertFalse(g.release(true,1,1,10,170,90));g.begin(true,1,10,10,0);assertTrue(g.move(true,1,1,10,100,40));assertFalse(g.release(true,2,1,10,170,90));}
 @Test public void cancellationAndLongPress(){PullRefreshGesture g=g();g.begin(true,1,10,10,0);assertFalse(g.move(true,1,1,10,100,600));g.begin(true,1,10,10,0);assertTrue(g.move(true,1,1,10,100,40));g.cancel();assertFalse(g.release(true,1,1,10,170,90));g.begin(true,1,10,10,0);assertTrue(g.move(true,1,1,10,100,40));assertFalse(g.release(false,1,1,10,170,90));}
 @Test public void reverseBeforeReleaseCancelsRefresh(){PullRefreshGesture g=g();g.begin(true,1,10,10,0);assertTrue(g.move(true,1,1,10,100,40));assertTrue(g.ready());assertTrue(g.move(true,1,1,12,30,70));assertFalse(g.release(true,1,1,12,30,90));}
}
