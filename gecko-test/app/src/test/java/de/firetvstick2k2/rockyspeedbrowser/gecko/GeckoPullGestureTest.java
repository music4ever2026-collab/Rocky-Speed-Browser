package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeckoPullGestureTest {
    @Test public void validPullFromTop(){
        GeckoPullGesture g=new GeckoPullGesture(1);
        long token=g.begin(10,20,100);g.detail(token,true);g.move(12,115);
        assertTrue(g.ready());assertTrue(g.finish(12,120,350));assertFalse(g.finish(12,120,400));
    }
    @Test public void unknownOrNegativeEngineResponse(){
        GeckoPullGesture g=new GeckoPullGesture(1);g.begin(0,0,0);
        assertFalse(g.finish(0,150,100));long token=g.begin(0,0,200);g.detail(token,false);
        assertFalse(g.finish(0,150,300));
    }
    @Test public void staleReplyNeverEnablesNextGesture(){
        GeckoPullGesture g=new GeckoPullGesture(1);long stale=g.begin(0,0,1);g.cancel();
        long next=g.begin(0,0,100);g.detail(stale,true);assertTrue(g.current(next));assertFalse(g.finish(0,200,200));
    }
    @Test public void diagonalUpwardOrCancelledAreRejected(){
        GeckoPullGesture g=new GeckoPullGesture(1);long a=g.begin(0,0,0);g.detail(a,true);g.move(90,20);assertFalse(g.finish(0,140,200));
        a=g.begin(0,0,0);g.detail(a,true);g.move(0,-25);assertFalse(g.finish(0,140,200));
        a=g.begin(0,0,0);g.detail(a,true);g.move(0,130);g.cancel();assertFalse(g.finish(0,130,200));
    }
    @Test public void densityAndDuration(){
        GeckoPullGesture g=new GeckoPullGesture(2);long a=g.begin(0,0,0);g.detail(a,true);assertFalse(g.finish(0,120,500));
        a=g.begin(0,0,0);g.detail(a,true);assertFalse(g.finish(0,200,2600));
    }
    @Test public void releaseBelowThresholdDoesNotReload(){
        GeckoPullGesture g=new GeckoPullGesture(1);long a=g.begin(0,0,0);g.detail(a,true);g.move(0,150);assertTrue(g.ready());assertFalse(g.finish(0,55,500));
    }
}
