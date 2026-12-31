package de.firetvstick2k2.rockyspeedbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
public class DesktopFrameTest {
    @Test public void phoneUsesNativePixelScaleHint(){
        assertEquals(75,DesktopFrame.initialScalePercent(960,2.5f));
        assertEquals(84,DesktopFrame.initialScalePercent(1080,3f));
        assertEquals(113,DesktopFrame.initialScalePercent(1440,3.5f));
    }
    @Test public void landscapeUsesLargerNativeScaleHint(){
        assertEquals(141,DesktopFrame.initialScalePercent(1800,2.5f));
    }
    @Test public void alreadyWideTabletUsesDefaultNativeScale(){
        assertEquals(0,DesktopFrame.initialScalePercent(2560,2f));
        assertEquals(0,DesktopFrame.initialScalePercent(3000,2f));
    }
    @Test public void narrowAndVeryDenseWindowsRemainBounded(){
        assertEquals(10,DesktopFrame.initialScalePercent(80,4f));
        assertEquals(500,DesktopFrame.initialScalePercent(8000,10f));
    }
    @Test public void unknownOrInvalidDimensionsUseEngineDefault(){
        assertEquals(0,DesktopFrame.initialScalePercent(0,2f));
        assertEquals(0,DesktopFrame.initialScalePercent(1000,Float.NaN));
        assertEquals(0,DesktopFrame.initialScalePercent(1000,0f));
    }
    @Test public void noDensityDoubleMultiplication(){
        assertEquals(75,DesktopFrame.initialScalePercent(960,2f));
        assertEquals(75,DesktopFrame.initialScalePercent(960,4f));
    }
}
