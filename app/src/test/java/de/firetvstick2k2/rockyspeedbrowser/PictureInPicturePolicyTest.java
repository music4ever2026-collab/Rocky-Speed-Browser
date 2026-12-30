package de.firetvstick2k2.rockyspeedbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
public class PictureInPicturePolicyTest {
    @Test public void onlySupportedActiveFullscreen(){assertTrue(PictureInPicturePolicy.eligible(true,true,true,false,false,"https://example.org/video"));assertFalse(PictureInPicturePolicy.eligible(false,true,true,false,false,"https://example.org/video"));assertFalse(PictureInPicturePolicy.eligible(true,false,true,false,false,"https://example.org/video"));assertFalse(PictureInPicturePolicy.eligible(true,true,false,false,false,"https://example.org/video"));}
    @Test public void strictHttpsOnly(){assertFalse(PictureInPicturePolicy.eligible(true,true,true,true,false,"https://example.org/video"));assertFalse(PictureInPicturePolicy.eligible(true,true,true,false,true,"https://example.org/video"));assertFalse(PictureInPicturePolicy.eligible(true,true,true,false,false,"http://example.org/video"));assertFalse(PictureInPicturePolicy.eligible(true,true,true,false,false,"file:///video"));}
    @Test public void noOrdinaryBackgroundPlayback(){assertFalse(PictureInPicturePolicy.keepPlayingOnPause(false,false,true));assertTrue(PictureInPicturePolicy.keepPlayingOnPause(true,false,true));assertTrue(PictureInPicturePolicy.keepPlayingOnPause(false,true,true));assertFalse(PictureInPicturePolicy.keepPlayingOnPause(true,true,false));}
}
