package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import static org.junit.Assert.*;

public class GeckoBookmarkLabelTest {
    @Test public void existingHostLabelsBecomeHumanNames(){
        assertEquals("Google",GeckoBookmarkLabel.display("www.google.com","https://www.google.com/"));
        assertEquals("GitHub",GeckoBookmarkLabel.display("github.com","https://github.com/example/project"));
        assertEquals("Uptodown",GeckoBookmarkLabel.display("https://en.uptodown.com/android","https://en.uptodown.com/android"));
        assertEquals("GMX",GeckoBookmarkLabel.display("gmx.de","https://gmx.de"));
    }
    @Test public void preserveCustomNamesAndPageTitles(){
        assertEquals("Mein Projekt",GeckoBookmarkLabel.display("Mein Projekt","https://github.com/example/project"));
        assertEquals("Rocky Speed Browser · Actions",GeckoBookmarkLabel.display("Rocky Speed Browser · Actions","https://github.com/example/project/actions"));
    }
    @Test public void invalidNamesNeverDisplayRawAddress(){
        assertEquals("Google",GeckoBookmarkLabel.display(null,"https://www.google.com"));
        assertEquals("Webseite",GeckoBookmarkLabel.display("192.168.4.1","https://192.168.4.1"));
        assertEquals("Webseite",GeckoBookmarkLabel.display("https://example.com",null));
        assertEquals("Example",GeckoBookmarkLabel.display("evil\nname","https://example.com"));
        assertEquals("Example",GeckoBookmarkLabel.display("Neuer Tab","https://example.com"));
    }
}
