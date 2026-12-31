package de.firetvstick2k2.rockyspeedbrowser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class BrowserSessionTest {
    @Test public void preservesOrderAndActivePageIncludingBlankTabs(){
        BrowserSession s=new BrowserSession(Arrays.asList(
            new BrowserSession.Page("https://example.org/a","Eins"),
            new BrowserSession.Page("",""),
            new BrowserSession.Page("http://example.org/b?q=1#c","Drei")
        ),2);
        assertEquals(3,s.pages.size());assertEquals(2,s.selected);
        assertEquals("https://example.org/a",s.pages.get(0).url);
        assertEquals("Neuer Tab",s.pages.get(1).title);assertTrue(s.pages.get(1).url.isEmpty());
        assertEquals("http://example.org/b?q=1#c",s.pages.get(2).url);
    }
    @Test public void limitsTabsAndClampsActiveIndex(){
        List<BrowserSession.Page> input=new ArrayList<>();
        for(int i=0;i<BrowserPolicy.MAX_TABS+30;i++)input.add(new BrowserSession.Page("https://example.org/"+i,"Tab "+i));
        BrowserSession s=new BrowserSession(input,BrowserPolicy.MAX_TABS+29);
        assertEquals(BrowserPolicy.MAX_TABS,s.pages.size());
        assertEquals(BrowserPolicy.MAX_TABS-1,s.selected);
        assertEquals(0,new BrowserSession(input,-10).selected);
        input.clear();assertEquals(BrowserPolicy.MAX_TABS,s.pages.size());
    }
    @Test public void noSavedSessionDoesNotInventNavigation(){
        BrowserSession s=new BrowserSession(Collections.emptyList(),10);
        assertTrue(s.pages.isEmpty());assertEquals(-1,s.selected);
        assertEquals(-1,new BrowserSession(null,0).selected);
    }
    @Test public void invalidRestoredUrlsBecomeBlankAndKeepOtherPositions(){
        for(String bad:new String[]{"javascript:alert(1)","file:///tmp/x","intent://x","https://u:p@example.org","https://example.org:99999","https://example.org/"+"x".repeat(9000),null}){
            BrowserSession s=new BrowserSession(Arrays.asList(new BrowserSession.Page(bad,"bad"),new BrowserSession.Page("https://example.org","safe")),1);
            assertEquals("",s.pages.get(0).url);assertEquals("https://example.org",s.pages.get(1).url);assertEquals(1,s.selected);
        }
    }
    @Test public void titleIsBoundedAndDoesNotSplitSurrogatePair(){
        BrowserSession.Page p=new BrowserSession.Page("https://example.org","x".repeat(159)+"😀");
        assertEquals(159,p.title.length());
        assertEquals("Tab",new BrowserSession.Page("https://example.org",null).title);
    }
    @Test public void onlyHttpOrHttpsHomeAddressesAreAccepted(){
        assertEquals("https://example.org",BrowserSession.homeInput(" example.org "));
        assertEquals("http://example.org:8080/a",BrowserSession.homeInput("http://example.org:8080/a"));
        assertEquals("https://example.org/a",BrowserSession.homeInput("https://example.org/a"));
        for(String bad:new String[]{null,"","Google Suche","javascript:alert(1)","file:///x","ftp://example.org","//example.org","https://user:pass@example.org","https://example.org:0"})assertNull(bad,BrowserSession.homeInput(bad));
    }
    @Test public void modeChangeAltersSnapshotEvenWhenUrlAndTitleSame(){
        BrowserSession a=new BrowserSession(Arrays.asList(new BrowserSession.Page("https://example.org","A",true)),0);
        BrowserSession b=new BrowserSession(Arrays.asList(new BrowserSession.Page("https://example.org","A",false)),0);
        assertNotEquals(a,b);assertTrue(a.pages.get(0).desktop);
        assertFalse(new BrowserSession.Page("https://example.org","A").desktop);
    }
    @Test public void unchangedSnapshotIsEqualButSelectionAndUrlChangesAreNot(){
        BrowserSession.Page a=new BrowserSession.Page("https://example.org","A"),b=new BrowserSession.Page("","B");
        BrowserSession s=new BrowserSession(Arrays.asList(a,b),0);
        assertEquals(s,new BrowserSession(Arrays.asList(new BrowserSession.Page("https://example.org","A"),new BrowserSession.Page("","")),0));
        assertNotEquals(s,new BrowserSession(Arrays.asList(a,b),1));
        assertNotEquals(s,new BrowserSession(Arrays.asList(new BrowserSession.Page("https://example.org/other","A"),b),0));
    }
}
