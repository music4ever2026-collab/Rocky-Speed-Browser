package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public class GeckoTabStateTest {
    @Test public void normalTabMetadataRoundTrips(){
        List<GeckoTabState.Page> pages=List.of(new GeckoTabState.Page("https://github.com/example/project/actions",true),
                new GeckoTabState.Page("https://www.gmx.de/",false),new GeckoTabState.Page("about:blank",true));
        GeckoTabState.Snapshot restored=GeckoTabState.decode(GeckoTabState.encode(pages,1));
        assertEquals(3,restored.pages.size());assertEquals(1,restored.selected);
        assertEquals(pages.get(0).uri,restored.pages.get(0).uri);assertTrue(restored.pages.get(0).desktop);
        assertEquals(pages.get(1).uri,restored.pages.get(1).uri);assertFalse(restored.pages.get(1).desktop);
        assertEquals("about:blank",restored.pages.get(2).uri);assertTrue(restored.pages.get(2).desktop);
    }
    @Test public void sensitiveUrlsBecomeBlankWithoutLosingMode(){
        for(String url:List.of("https://accounts.google.com/","https://passwords.google.com/",
                "https://example.com/oauth/callback","https://example.com/login","https://example.com/path?token=secret",
                "https://example.com/path#secret","https://user:pass@example.com/","https://example.com/a%2Fb",
                "https://example.com/a;token=secret","https://example.com/a=secret","http://example.com","intent://example.com",
                "about:license","file:///tmp/file","https://example.com/a\tb")){
            GeckoTabState.Page p=new GeckoTabState.Page(url,true);
            assertEquals("about:blank",p.uri);assertTrue(p.desktop);
        }
    }
    @Test public void restoreValidatesEvenUntrustedSavedRows(){
        GeckoTabState.Snapshot s=GeckoTabState.decode("v1\n2\nD\thttps://example.com/?token=x\nM\tjavascript:alert(1)\nD\thttps://github.com/foo/bar");
        assertEquals(2,s.selected);assertEquals(3,s.pages.size());assertEquals("about:blank",s.pages.get(0).uri);
        assertEquals("about:blank",s.pages.get(1).uri);assertEquals("https://github.com/foo/bar",s.pages.get(2).uri);
    }
    @Test public void malformedStateFallsBackSafely(){
        assertTrue(GeckoTabState.decode(null).pages.isEmpty());assertTrue(GeckoTabState.decode("v2\n0\nD\thttps://example.com").pages.isEmpty());
        GeckoTabState.Snapshot s=GeckoTabState.decode("v1\n999\nX\thttps://example.com\nD\t");
        assertEquals(0,s.selected);assertEquals(2,s.pages.size());assertEquals("about:blank",s.pages.get(0).uri);
        assertFalse(s.pages.get(0).desktop);assertTrue(s.pages.get(1).desktop);
    }
    @Test public void countAndSelectedAreBounded(){
        List<GeckoTabState.Page> pages=new ArrayList<>();
        for(int i=0;i<20;i++)pages.add(new GeckoTabState.Page("https://example.com/"+i,i%2==0));
        GeckoTabState.Snapshot s=GeckoTabState.decode(GeckoTabState.encode(pages,100));
        assertEquals(GeckoTabState.MAX_TABS,s.pages.size());assertEquals(0,s.selected);
        assertEquals("https://example.com/7",s.pages.get(7).uri);
        StringBuilder malformed=new StringBuilder("v1\n0");for(int i=0;i<20;i++)malformed.append("\nM\tabout:blank");
        assertEquals(8,GeckoTabState.decode(malformed.toString()).pages.size());
    }
    @Test public void oversizedAndEmptyAreNotRestored(){
        assertTrue(GeckoTabState.decode("x".repeat(20000)).pages.isEmpty());
        assertTrue(GeckoTabState.decode(GeckoTabState.encode(List.of(),0)).pages.isEmpty());
        assertEquals("about:blank",GeckoTabState.safeUri("https://example.com/"+"x".repeat(1900)));
    }
}
