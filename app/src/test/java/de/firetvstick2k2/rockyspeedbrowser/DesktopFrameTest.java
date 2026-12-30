package de.firetvstick2k2.rockyspeedbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
public class DesktopFrameTest {
    @Test public void reported384CssPixelsBecome1280VirtualDp(){
        DesktopFrame f=DesktopFrame.fit(960,1650,2.5f);
        assertEquals(3200,f.width);assertEquals(1280,Math.round(f.width/2.5f));assertEquals(.3f,f.scale,.00001f);
        assertTrue(f.height*f.scale>=1650f-.01f);assertEquals(960f,f.width*f.scale,.01f);
    }
    @Test public void landscapeUsesUniformScaleAndFitsBothAxes(){
        DesktopFrame f=DesktopFrame.fit(1800,780,2.5f);
        assertEquals(3200,f.width);assertEquals(1800f,f.width*f.scale,.01f);
        assertTrue(f.height*f.scale>=780f-.01f);assertTrue(f.height*f.scale<781f);
    }
    @Test public void alreadyWideTabletDoesNotScaleUpOrDown(){
        DesktopFrame f=DesktopFrame.fit(2560,1500,2f);
        assertEquals(2560,f.width);assertEquals(1500,f.height);assertEquals(1f,f.scale,0f);
        DesktopFrame wider=DesktopFrame.fit(3000,1500,2f);assertEquals(3000,wider.width);assertEquals(1f,wider.scale,0f);
    }
    @Test public void veryNarrowOrDenseDisplayIsBounded(){
        for(int[] wh:new int[][]{{400,3000},{1440,3000},{1080,2400},{200,4000}}){
            DesktopFrame f=DesktopFrame.fit(wh[0],wh[1],4f);
            assertTrue(f.width>=wh[0]);assertTrue(f.width<=DesktopFrame.MAX_EDGE);
            assertTrue(f.height<=DesktopFrame.MAX_EDGE);
            assertTrue((long)f.width*f.height<=DesktopFrame.MAX_AREA);
            assertTrue(f.scale>0f&&f.scale<=1f);
            assertEquals(wh[0],f.width*f.scale,.01f);
        }
    }
    @Test public void hostNotLaidOutYetIsDeferred(){
        assertNull(DesktopFrame.fit(0,600,2f));assertNull(DesktopFrame.fit(600,0,2f));
    }
    @Test public void invalidDensityOrVeryLargeHostLeavesNativeDimensions(){
        DesktopFrame f=DesktopFrame.fit(1000,2000,Float.NaN);assertEquals(1f,f.scale,0f);
        f=DesktopFrame.fit(9000,9000,8f);assertEquals(9000,f.width);assertEquals(9000,f.height);assertEquals(1f,f.scale,0f);
    }
}
