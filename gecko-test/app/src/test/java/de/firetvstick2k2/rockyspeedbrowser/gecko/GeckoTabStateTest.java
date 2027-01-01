package de.firetvstick2k2.rockyspeedbrowser.gecko;

import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public class GeckoTabStateTest {
    @Test public void privateAndPopupTabsNeverEnterSnapshot(){
        List<GeckoTabState.LivePage> live=List.of(
                new GeckoTabState.LivePage("https://normal.example/a",false,false,false),
                new GeckoTabState.LivePage("https://private.example/private",true,true,false),
                new GeckoTabState.LivePage("https://popup.example/",false,false,true),
                new GeckoTabState.LivePage("https://private-popup.example/",true,true,true),
                new GeckoTabState.LivePage("https://normal.example/b",true,false,false));
        GeckoTabState.Snapshot s=GeckoTabState.capture(live,4);
        String encoded=GeckoTabState.encode(s.pages,s.selected);
        assertEquals(2,s.pages.size());assertEquals(1,s.selected);
        assertEquals("https://normal.example/b",s.pages.get(1).uri);
        assertFalse(encoded.contains("private"));assertFalse(encoded.contains("popup"));
    }
    @Test public void noPrivateRestoreEvenWhenOnlyPrivateTabsRemain(){
        GeckoTabState.Snapshot s=GeckoTabState.capture(List.of(
                new GeckoTabState.LivePage("https://example.org/private",true,true,false),
                new GeckoTabState.LivePage("https://example.org/popup",false,true,true)),1);
        assertTrue(s.pages.isEmpty());
        assertTrue(GeckoTabState.decode(GeckoTabState.encode(s.pages,s.selected)).pages.isEmpty());
    }
    @Test public void invalidSelectedPrivateFallsBackToFirstNormal(){
        GeckoTabState.Snapshot s=GeckoTabState.capture(List.of(
                new GeckoTabState.LivePage("https://example.org/secret",true,true,false),
                new GeckoTabState.LivePage("https://example.org/public",false,false,false)),0);
        assertEquals(0,s.selected);assertEquals(1,s.pages.size());
        assertEquals("https://example.org/public",s.pages.get(0).uri);
    }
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
        for(int i=0;i<GeckoTabState.MAX_TABS+5;i++)pages.add(new GeckoTabState.Page("https://example.com/"+i,i%2==0));
        GeckoTabState.Snapshot s=GeckoTabState.decode(GeckoTabState.encode(pages,100));
        assertEquals(GeckoTabState.MAX_TABS,s.pages.size());assertEquals(0,s.selected);
        assertEquals("https://example.com/7",s.pages.get(7).uri);
        StringBuilder malformed=new StringBuilder("v1\n0");for(int i=0;i<GeckoTabState.MAX_TABS+5;i++)malformed.append("\nM\tabout:blank");
        assertEquals(GeckoTabState.MAX_TABS,GeckoTabState.decode(malformed.toString()).pages.size());
    }
    @Test public void oversizedAndEmptyAreNotRestored(){
        assertTrue(GeckoTabState.decode("x".repeat(GeckoTabState.MAX_TABS*2052+65)).pages.isEmpty());
        assertTrue(GeckoTabState.decode(GeckoTabState.encode(List.of(),0)).pages.isEmpty());
        assertEquals("about:blank",GeckoTabState.safeUri("https://example.com/"+"x".repeat(1900)));
    }
    @Test public void metadataAndResidentLimitsAreDifferent(){
        assertTrue(GeckoTabState.canCreate(30,7));
        assertFalse(GeckoTabState.canCreate(31,8));
        assertFalse(GeckoTabState.canCreate(32,1));
        assertFalse(GeckoTabState.canCreate(0,1));
    }
    @Test public void parkedActivationRequiresFreeResidentSlot(){
        assertTrue(GeckoTabState.canActivate(7,true));
        assertFalse(GeckoTabState.canActivate(8,true));
        assertTrue(GeckoTabState.canActivate(8,false));
        assertFalse(GeckoTabState.canActivate(9,false));
    }
    @Test public void parkingOnlyTrustedIndependentInactivePage(){
        String u="https://example.org/docs";
        assertTrue(GeckoTabState.canPark(u,true,true,true,false));
        assertTrue(GeckoTabState.canPark("about:blank",true,true,true,false));
        assertFalse(GeckoTabState.canPark(u,false,true,true,false));
        assertFalse(GeckoTabState.canPark(u,true,false,true,false));
        assertFalse(GeckoTabState.canPark(u,true,true,false,false));
        assertFalse(GeckoTabState.canPark(u,true,true,true,true));
        assertFalse(GeckoTabState.canPark("https://example.org/login",true,true,true,false));
        assertFalse(GeckoTabState.canPark(u+"?token=x",true,true,true,false));
    }
}
