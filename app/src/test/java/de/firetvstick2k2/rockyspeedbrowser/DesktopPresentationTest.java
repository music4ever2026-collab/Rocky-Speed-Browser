package de.firetvstick2k2.rockyspeedbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
public class DesktopPresentationTest {
    @Test public void actualEngineVersionPreserved(){
        String s=DesktopPresentation.desktopUserAgent("Mozilla/5.0 (Linux; Android 15; K; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/142.0.1.2 Mobile Safari/537.36");
        assertTrue(s.contains("Chrome/142.0.1.2"));assertTrue(s.contains("Version/4.0"));assertTrue(s.contains("X11; Linux x86_64"));assertFalse(s.contains("Mobile"));assertFalse(s.contains("Android 15"));
    }
    @Test public void alreadyDesktopUnchanged(){String ua="Mozilla/5.0 (X11; Linux x86_64) Chrome/142.0.1.2";assertEquals(ua,DesktopPresentation.desktopUserAgent(ua));}
}
